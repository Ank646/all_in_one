"""
pgvector implementation for ticket embeddings.
"""
import json
from typing import List, Dict, Any, Optional
from dataclasses import dataclass
import psycopg
from psycopg.rows import dict_row
from psycopg_pool import AsyncConnectionPool

from opcenter_mvp.rag.models import RetrievalResult, TicketBreakdown


@dataclass
class VectorSearchResult:
    ticket_id: str
    score: float
    document: str
    metadata: Dict[str, Any]


class PgVectorStore:
    """
    PostgreSQL + pgvector for ticket embeddings.
    Uses connection pooling for production readiness.
    """

    def __init__(self, dsn: str, pool_size: int = 5, max_overflow: int = 10):
        self.dsn = dsn
        self.pool: Optional[AsyncConnectionPool] = None
        self.pool_size = pool_size
        self.max_overflow = max_overflow
        self._embedding_dim = 1536  # text-embedding-3-small

    async def initialize(self):
        """Create tables, indexes, and connection pool."""
        self.pool = AsyncConnectionPool(
            self.dsn,
            min_size=1,
            max_size=self.pool_size,
            max_idle=300,
            open=True,
        )

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                # Enable pgvector
                await cur.execute("CREATE EXTENSION IF NOT EXISTS vector")

                # Tickets table with embedding
                await cur.execute(f"""
                    CREATE TABLE IF NOT EXISTS ticket_embeddings (
                        ticket_id TEXT PRIMARY KEY,
                        embedding VECTOR({self._embedding_dim}),
                        document TEXT,
                        metadata JSONB,
                        created_at TIMESTAMP DEFAULT NOW(),
                        updated_at TIMESTAMP DEFAULT NOW()
                    )
                """)

                # HNSW index for fast ANN search
                await cur.execute("""
                    CREATE INDEX IF NOT EXISTS idx_ticket_embeddings_hnsw
                    ON ticket_embeddings
                    USING hnsw (embedding vector_cosine_ops)
                    WITH (m = 16, ef_construction = 64)
                """)

                # Metadata GIN index for filtering
                await cur.execute("""
                    CREATE INDEX IF NOT EXISTS idx_ticket_metadata_gin
                    ON ticket_embeddings
                    USING GIN (metadata)
                """)

                # Updated at trigger
                await cur.execute("""
                    CREATE OR REPLACE FUNCTION update_updated_at()
                    RETURNS TRIGGER AS $$
                    BEGIN
                        NEW.updated_at = NOW();
                        RETURN NEW;
                    END;
                    $$ LANGUAGE plpgsql
                """)

                await cur.execute("""
                    DROP TRIGGER IF EXISTS trigger_update_updated_at ON ticket_embeddings;
                    CREATE TRIGGER trigger_update_updated_at
                    BEFORE UPDATE ON ticket_embeddings
                    FOR EACH ROW EXECUTE FUNCTION update_updated_at()
                """)

                await conn.commit()

    async def close(self):
        """Close connection pool."""
        if self.pool:
            await self.pool.close()

    async def add(
        self,
        ticket_id: str,
        embedding: List[float],
        document: str,
        metadata: Dict[str, Any]
    ):
        """Add or update a ticket embedding (upsert)."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    INSERT INTO ticket_embeddings (ticket_id, embedding, document, metadata)
                    VALUES (%s, %s, %s, %s)
                    ON CONFLICT (ticket_id) DO UPDATE SET
                        embedding = EXCLUDED.embedding,
                        document = EXCLUDED.document,
                        metadata = EXCLUDED.metadata
                """, (ticket_id, embedding, document, json.dumps(metadata)))
                await conn.commit()

    async def add_batch(
        self,
        tickets: List[tuple[str, List[float], str, Dict[str, Any]]]
    ):
        """Batch add tickets for faster ingestion."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.executemany("""
                    INSERT INTO ticket_embeddings (ticket_id, embedding, document, metadata)
                    VALUES (%s, %s, %s, %s)
                    ON CONFLICT (ticket_id) DO UPDATE SET
                        embedding = EXCLUDED.embedding,
                        document = EXCLUDED.document,
                        metadata = EXCLUDED.metadata
                """, tickets)
                await conn.commit()

    async def similarity_search(
        self,
        query_embedding: List[float],
        k: int = 10,
        metadata_filter: Optional[Dict[str, Any]] = None,
        ef_search: int = 100
    ) -> List[VectorSearchResult]:
        """Search for similar tickets using cosine similarity."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                # Set ef_search for HNSW
                await cur.execute(f"SET hnsw.ef_search = {ef_search}")

                # Build WHERE clause for metadata filtering
                where_clause = ""
                params = [query_embedding, k]

                if metadata_filter:
                    conditions = []
                    for key, value in metadata_filter.items():
                        if isinstance(value, dict):
                            if "$in" in value:
                                placeholders = ",".join(["%s"] * len(value["$in"]))
                                conditions.append(f"metadata->>'{key}' IN ({placeholders})")
                                params.extend(value["$in"])
                            elif "$eq" in value:
                                conditions.append(f"metadata->>'{key}' = %s")
                                params.append(value["$eq"])
                        else:
                            conditions.append(f"metadata->>'{key}' = %s")
                            params.append(value)

                    if conditions:
                        where_clause = "WHERE " + " AND ".join(conditions)

                query = f"""
                    SELECT ticket_id, embedding, document, metadata,
                           1 - (embedding <=> %s) AS similarity
                    FROM ticket_embeddings
                    {where_clause}
                    ORDER BY embedding <=> %s
                    LIMIT %s
                """

                await cur.execute(query, params)
                rows = await cur.fetchall()

                results = []
                for row in rows:
                    results.append(VectorSearchResult(
                        ticket_id=row["ticket_id"],
                        score=row["similarity"],
                        document=row["document"],
                        metadata=row["metadata"]
                    ))

                return results

    async def get_by_id(self, ticket_id: str) -> Optional[VectorSearchResult]:
        """Get a ticket by ID."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    SELECT ticket_id, embedding, document, metadata, 1.0 as similarity
                    FROM ticket_embeddings
                    WHERE ticket_id = %s
                """, (ticket_id,))
                row = await cur.fetchone()

                if row:
                    return VectorSearchResult(
                        ticket_id=row["ticket_id"],
                        score=row["similarity"],
                        document=row["document"],
                        metadata=row["metadata"]
                    )
                return None

    async def delete(self, ticket_id: str):
        """Delete a ticket embedding."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("DELETE FROM ticket_embeddings WHERE ticket_id = %s", (ticket_id,))
                await conn.commit()

    async def count(self) -> int:
        """Get total ticket count."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("SELECT COUNT(*) as count FROM ticket_embeddings")
                row = await cur.fetchone()
                return row["count"] if row else 0

    async def get_stats(self) -> Dict[str, Any]:
        """Get index statistics."""
        if not self.pool:
            raise RuntimeError("Vector store not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    SELECT
                        COUNT(*) as total_tickets,
                        pg_size_pretty(pg_total_relation_size('ticket_embeddings')) as index_size
                """)
                row = await cur.fetchone()
                return dict(row) if row else {}