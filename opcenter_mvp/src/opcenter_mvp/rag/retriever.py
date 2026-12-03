"""
Hybrid Retriever: Combines vector, keyword, and metadata search with RRF.
Adds reranking step for improved relevance.
"""
import asyncio
from typing import List, Dict, Any, Optional
from collections import defaultdict

from opcenter_mvp.rag.models import (
    TicketBreakdown, RetrievalResult, QueryBreakdown, ExtractedEntities, TicketIntent
)
from opcenter_mvp.rag.vector_store import PgVectorStore, VectorSearchResult
from opcenter_mvp.rag.keyword_index import PostgresKeywordIndex, KeywordSearchResult
from opcenter_mvp.rag.embedder import OnPremEmbedder, OnPremReranker
from opcenter_mvp.llm import call_llm


class TicketRetriever:
    """
    Hybrid retrieval for ticket knowledge base.
    Combines vector similarity, keyword matching, metadata filtering, and reranking.
    """

    def __init__(
        self,
        vector_store: PgVectorStore,
        keyword_index: PostgresKeywordIndex,
        metadata_store: "PostgresMetadataStore",
        embedder: OnPremEmbedder,
        reranker: Optional[OnPremReranker] = None,
        rerank_top_k: int = 10
    ):
        self.vector_store = vector_store
        self.keyword_index = keyword_index
        self.metadata_store = metadata_store
        self.embedder = embedder
        self.reranker = reranker
        self.rerank_top_k = rerank_top_k

        # RRF weights
        self.weights = {
            "vector": 1.0,
            "keyword": 1.2,      # Boost exact term matches
            "metadata": 1.5,     # Boost exact entity matches
        }
        self.rrf_k = 60

    async def retrieve(
        self,
        query: QueryBreakdown,
        top_k: int = 10,
        min_score: float = 0.3
    ) -> List[RetrievalResult]:
        """
        Retrieve similar tickets using hybrid search with optional reranking.
        """
        # Run all three searches in parallel
        vector_task = self._vector_search(query, top_k * 3)
        keyword_task = self._keyword_search(query, top_k * 3)
        metadata_task = self._metadata_filter(query, top_k * 3)

        vector_results, keyword_results, metadata_results = await asyncio.gather(
            vector_task, keyword_task, metadata_task
        )

        # Combine initial results
        combined = await self._combine_results(
            vector_results, keyword_results, metadata_results,
            query, self.rerank_top_k  # Get more for reranking
        )

        # Rerank if reranker available
        if self.reranker and combined:
            combined = await self._rerank_results(query, combined)

        # Filter by minimum score
        filtered = [r for r in combined if r.score >= min_score]

        return filtered[:top_k]

    async def _rerank_results(
        self,
        query: QueryBreakdown,
        results: List[RetrievalResult]
    ) -> List[RetrievalResult]:
        """Rerank results using cross-encoder."""
        if not self.reranker or not results:
            return results

        # Prepare documents for reranking
        documents = [r.ticket.to_search_text() for r in results]

        # Rerank
        reranked = await self.reranker.arerank(
            query=query.query,
            documents=documents,
            top_k=len(results)
        )

        # Update scores with reranker scores (blend with original)
        for i, rr in enumerate(reranked):
            orig_idx = rr["index"]
            rerank_score = rr["score"]
            # Blend: 70% reranker, 30% original hybrid score
            results[orig_idx].score = 0.7 * rerank_score + 0.3 * results[orig_idx].score
            results[orig_idx].match_type = "hybrid_reranked"
            results[orig_idx].match_details["rerank_score"] = rerank_score

        # Re-sort by new scores
        results.sort(key=lambda x: x.score, reverse=True)

        return results

    async def _vector_search(
        self,
        query: QueryBreakdown,
        top_k: int
    ) -> List[VectorSearchResult]:
        """Semantic vector search."""
        if not self.embedder:
            return []

        query_embedding = await self.embedder.embed(query.query)

        # Build metadata filter from entities
        metadata_filter = self._build_metadata_filter(query)

        return await self.vector_store.similarity_search(
            query_embedding=query_embedding,
            k=top_k,
            metadata_filter=metadata_filter if metadata_filter else None
        )

    async def _keyword_search(
        self,
        query: QueryBreakdown,
        top_k: int
    ) -> List[KeywordSearchResult]:
        """BM25/keyword search."""
        metadata_filter = self._build_metadata_filter(query)

        return await self.keyword_index.search(
            query=query.query,
            k=top_k,
            metadata_filter=metadata_filter if metadata_filter else None
        )

    async def _metadata_filter(
        self,
        query: QueryBreakdown,
        top_k: int
    ) -> List[RetrievalResult]:
        """Exact metadata filtering via PostgreSQL."""
        entities = query.entities
        filters = {}

        if entities.cdos:
            filters["cdos"] = {"$in": entities.cdos}
        if entities.clfs:
            filters["clfs"] = {"$in": entities.clfs}
        if entities.error_codes:
            filters["error_codes"] = {"$in": entities.error_codes}

        if not filters:
            return []

        if query.intent != TicketIntent.MIXED:
            filters["intent"] = query.intent.value

        tickets = await self.metadata_store.query(filters, limit=top_k)

        results = []
        for ticket in tickets:
            matched = []
            if entities.cdos:
                matched.extend(["cdos"])
            if entities.clfs:
                matched.extend(["clfs"])
            if entities.error_codes:
                matched.extend(["error_codes"])

            results.append(RetrievalResult(
                ticket=ticket,
                score=1.0,  # Exact metadata match
                match_type="metadata",
                matched_fields=matched
            ))

        return results

    def _build_metadata_filter(self, query: QueryBreakdown) -> Dict[str, Any]:
        """Build metadata filter for vector/keyword search."""
        filters = {}
        entities = query.entities

        if entities.cdos:
            filters["cdos"] = {"$in": entities.cdos}
        if entities.clfs:
            filters["clfs"] = {"$in": entities.clfs}
        if entities.error_codes:
            filters["error_codes"] = {"$in": entities.error_codes}

        return filters

    async def _combine_results(
        self,
        vector_results: List[VectorSearchResult],
        keyword_results: List[KeywordSearchResult],
        metadata_results: List[RetrievalResult],
        query: QueryBreakdown,
        top_k: int
    ) -> List[RetrievalResult]:
        """
        Combine results using Reciprocal Rank Fusion (RRF) with boosting.
        """
        # We need ticket objects for all results
        ticket_map = {}
        match_info = defaultdict(list)

        # Convert metadata results to have same interface
        for r in metadata_results:
            ticket_map[r.ticket.ticket_id] = r.ticket
            match_info[r.ticket.ticket_id].append({
                "type": "metadata",
                "score": r.score,
                "fields": r.matched_fields
            })

        # Process vector results
        for rank, r in enumerate(vector_results):
            tid = r.ticket_id
            # We'll hydrate ticket from metadata store later
            ticket_map[tid] = r.metadata  # Placeholder
            match_info[tid].append({
                "type": "vector",
                "score": r.score,
                "fields": ["semantic"]
            })

        # Process keyword results
        for rank, r in enumerate(keyword_results):
            tid = r.ticket_id
            match_info[tid].append({
                "type": "keyword",
                "score": r.score,
                "fields": r.matched_terms
            })

        # RRF scoring
        scores = defaultdict(float)
        for source, results in [
            ("vector", vector_results),
            ("keyword", keyword_results),
        ]:
            weight = self.weights[source]
            for rank, result in enumerate(results):
                if hasattr(result, 'ticket_id'):
                    tid = result.ticket_id
                else:
                    tid = result.get("ticket_id")
                if tid:
                    rrf_score = weight / (self.rrf_k + rank + 1)
                    scores[tid] += rrf_score

        # Add metadata scores (exact matches get high base)
        for r in metadata_results:
            scores[r.ticket.ticket_id] += self.weights["metadata"]

        # Boost for intent match
        query_intent = query.intent.value if query.intent != TicketIntent.MIXED else ""
        if query_intent:
            for tid, meta in ticket_map.items():
                if isinstance(meta, dict):
                    if meta.get("intent") == query_intent:
                        scores[tid] *= 1.3

        # Boost for error code overlap
        query_errors = set(query.entities.error_codes)
        for tid, meta in ticket_map.items():
            if isinstance(meta, dict):
                ticket_errors = set(meta.get("error_codes", []))
                overlap = len(query_errors & ticket_errors)
                if overlap > 0:
                    scores[tid] *= (1.0 + overlap * 0.2)

        # Sort by combined score
        sorted_tickets = sorted(scores.items(), key=lambda x: x[1], reverse=True)

        # Hydrate full ticket objects from metadata store
        final_results = []
        for tid, score in sorted_tickets[:top_k]:
            # Get full ticket from metadata store
            ticket = await self.metadata_store.get_by_id(tid)
            if not ticket and tid in ticket_map:
                # Fallback: create minimal ticket from metadata
                ticket = self._create_ticket_from_metadata(tid, ticket_map[tid])

            if ticket:
                final_results.append(RetrievalResult(
                    ticket=ticket,
                    score=score,
                    match_type="hybrid",
                    matched_fields=list(set(
                        f for m in match_info[tid] for f in m.get("fields", [])
                    )),
                    match_details={
                        "component_scores": {
                            k: v for m in match_info[tid] for k, v in
                            [(m["type"], m["score"])]
                        }
                    }
                ))

        return final_results

    def _create_ticket_from_metadata(self, tid: str, meta: Dict) -> Optional[TicketBreakdown]:
        """Create minimal ticket from metadata."""
        if not isinstance(meta, dict):
            return None

        return TicketBreakdown(
            ticket_id=tid,
            title=meta.get("title", ""),
            primary_intent=TicketIntent(meta.get("intent", "investigation")),
            entities=ExtractedEntities(
                cdos=meta.get("cdos", []),
                clfs=meta.get("clfs", []),
                error_codes=meta.get("error_codes", []),
            ),
            resolution=meta.get("resolution", ""),
            tags=meta.get("tags", []),
        )


class PostgresMetadataStore:
    """
    PostgreSQL store for ticket metadata and full ticket objects.
    """

    def __init__(self, dsn: str, pool_size: int = 5):
        self.dsn = dsn
        self.pool: Optional[AsyncConnectionPool] = None
        self.pool_size = pool_size

    async def initialize(self):
        from psycopg_pool import AsyncConnectionPool
        self.pool = AsyncConnectionPool(
            self.dsn, min_size=1, max_size=self.pool_size, open=True
        )

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    CREATE TABLE IF NOT EXISTS tickets (
                        ticket_id TEXT PRIMARY KEY,
                        data JSONB,
                        created_at TIMESTAMP DEFAULT NOW(),
                        updated_at TIMESTAMP DEFAULT NOW()
                    )
                """)
                await cur.execute("""
                    CREATE INDEX IF NOT EXISTS idx_tickets_data_gin
                    ON tickets USING GIN (data)
                """)
                await conn.commit()

    async def close(self):
        if self.pool:
            await self.pool.close()

    async def insert(self, ticket: TicketBreakdown):
        import json
        if not self.pool:
            raise RuntimeError("Metadata store not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    INSERT INTO tickets (ticket_id, data)
                    VALUES (%s, %s)
                    ON CONFLICT (ticket_id) DO UPDATE SET
                        data = EXCLUDED.data,
                        updated_at = NOW()
                """, (ticket.ticket_id, json.dumps(ticket.model_dump())))
                await conn.commit()

    async def get_by_id(self, ticket_id: str) -> Optional[TicketBreakdown]:
        import json
        if not self.pool:
            raise RuntimeError("Metadata store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("SELECT data FROM tickets WHERE ticket_id = %s", (ticket_id,))
                row = await cur.fetchone()
                if row:
                    return TicketBreakdown.model_validate(row["data"])
                return None

    async def query(self, filters: Dict[str, Any], limit: int = 10) -> List[TicketBreakdown]:
        import json
        if not self.pool:
            raise RuntimeError("Metadata store not initialized")

        conditions = []
        params = []

        for key, value in filters.items():
            if isinstance(value, dict) and "$in" in value:
                placeholders = ",".join(["%s"] * len(value["$in"]))
                conditions.append(f"data->>'{key}' IN ({placeholders})")
                params.extend(value["$in"])
            else:
                conditions.append(f"data->>'{key}' = %s")
                params.append(value)

        where_clause = "WHERE " + " AND ".join(conditions) if conditions else ""
        params.append(limit)

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute(f"""
                    SELECT data FROM tickets
                    {where_clause}
                    ORDER BY created_at DESC
                    LIMIT %s
                """, params)
                rows = await cur.fetchall()
                return [TicketBreakdown.model_validate(row["data"]) for row in rows]

    async def delete(self, ticket_id: str):
        if not self.pool:
            raise RuntimeError("Metadata store not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("DELETE FROM tickets WHERE ticket_id = %s", (ticket_id,))
                await conn.commit()

    async def count(self) -> int:
        if not self.pool:
            raise RuntimeError("Metadata store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("SELECT COUNT(*) as count FROM tickets")
                row = await cur.fetchone()
                return row["count"] if row else 0


class TicketEmbedder:
    """
    Generates embeddings for tickets and queries.
    Uses a dedicated embedding model (text-embedding-3-small, etc.)
    """

    def __init__(self, model: str = "text-embedding-3-small", api_key: str = ""):
        self.model = model
        self.api_key = api_key
        self._dim = 1536

    async def embed(self, text: str) -> List[float]:
        """Generate embedding for text."""
        # Option 1: Use OpenAI embeddings
        if self.api_key:
            from openai import AsyncOpenAI
            client = AsyncOpenAI(api_key=self.api_key)
            response = await client.embeddings.create(
                model=self.model,
                input=text,
                dimensions=self._dim
            )
            return response.data[0].embedding

        # Option 2: Use local model (sentence-transformers)
        # from sentence_transformers import SentenceTransformer
        # model = SentenceTransformer('all-MiniLM-L6-v2')
        # return model.encode(text).tolist()

        # Option 3: Placeholder for development
        import hashlib
        hash_val = int(hashlib.md5(text.encode()).hexdigest(), 16)
        return [(hash_val >> i) & 1 for i in range(self._dim)]

    async def embed_batch(self, texts: List[str]) -> List[List[float]]:
        """Batch embed multiple texts."""
        if self.api_key:
            from openai import AsyncOpenAI
            client = AsyncOpenAI(api_key=self.api_key)
            response = await client.embeddings.create(
                model=self.model,
                input=texts,
                dimensions=self._dim
            )
            return [d.embedding for d in response.data]

        # Fallback: sequential
        return [await self.embed(t) for t in texts]