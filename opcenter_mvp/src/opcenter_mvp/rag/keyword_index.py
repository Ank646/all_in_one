"""
Keyword/BM25 index for exact term matching.
Uses PostgreSQL's built-in full-text search (tsvector) for simplicity.
Can be swapped for Tantivy or Elasticsearch if needed.
"""
import json
from typing import List, Dict, Any, Optional
from dataclasses import dataclass
import psycopg
from psycopg.rows import dict_row
from psycopg_pool import AsyncConnectionPool

from opcenter_mvp.rag.models import RetrievalResult


@dataclass
class KeywordSearchResult:
    ticket_id: str
    score: float
    matched_terms: List[str]
    metadata: Dict[str, Any]


class PostgresKeywordIndex:
    """
    PostgreSQL full-text search (tsvector) for keyword matching.
    Provides BM25-like ranking using ts_rank_cd.
    """

    def __init__(self, dsn: str, pool_size: int = 5):
        self.dsn = dsn
        self.pool: Optional[AsyncConnectionPool] = None
        self.pool_size = pool_size

    async def initialize(self):
        """Create tables and indexes."""
        self.pool = AsyncConnectionPool(
            self.dsn,
            min_size=1,
            max_size=self.pool_size,
            open=True,
        )

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                # Documents table with tsvector
                await cur.execute("""
                    CREATE TABLE IF NOT EXISTS ticket_keywords (
                        ticket_id TEXT PRIMARY KEY,
                        document TEXT,
                        tsv tsvector,
                        metadata JSONB,
                        created_at TIMESTAMP DEFAULT NOW(),
                        updated_at TIMESTAMP DEFAULT NOW()
                    )
                """)

                # GIN index on tsvector
                await cur.execute("""
                    CREATE INDEX IF NOT EXISTS idx_ticket_keywords_tsv
                    ON ticket_keywords
                    USING GIN (tsv)
                """)

                # Metadata GIN index
                await cur.execute("""
                    CREATE INDEX IF NOT EXISTS idx_ticket_keywords_metadata
                    ON ticket_keywords
                    USING GIN (metadata)
                """)

                # Trigger to auto-update tsvector
                await cur.execute("""
                    CREATE OR REPLACE FUNCTION update_ticket_tsv()
                    RETURNS TRIGGER AS $$
                    BEGIN
                        NEW.tsv := to_tsvector('english', COALESCE(NEW.document, ''));
                        NEW.updated_at = NOW();
                        RETURN NEW;
                    END;
                    $$ LANGUAGE plpgsql
                """)

                await cur.execute("""
                    DROP TRIGGER IF EXISTS trigger_update_ticket_tsv ON ticket_keywords;
                    CREATE TRIGGER trigger_update_ticket_tsv
                    BEFORE INSERT OR UPDATE ON ticket_keywords
                    FOR EACH ROW EXECUTE FUNCTION update_ticket_tsv()
                """)

                await conn.commit()

    async def close(self):
        if self.pool:
            await self.pool.close()

    async def add(
        self,
        ticket_id: str,
        document: str,
        metadata: Dict[str, Any]
    ):
        """Add or update a document."""
        if not self.pool:
            raise RuntimeError("Keyword index not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    INSERT INTO ticket_keywords (ticket_id, document, metadata)
                    VALUES (%s, %s, %s)
                    ON CONFLICT (ticket_id) DO UPDATE SET
                        document = EXCLUDED.document,
                        metadata = EXCLUDED.metadata
                """, (ticket_id, document, json.dumps(metadata)))
                await conn.commit()

    async def search(
        self,
        query: str,
        k: int = 10,
        metadata_filter: Optional[Dict[str, Any]] = None
    ) -> List[KeywordSearchResult]:
        """Search using full-text search with BM25-like ranking."""
        if not self.pool:
            raise RuntimeError("Keyword index not initialized")

        # Parse query into tsquery
        # Use plainto_tsquery for simple queries, or websearch_to_tsquery for advanced
        tsquery = "plainto_tsquery('english', %s)"

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                where_clause = ""
                params = [query, k]

                if metadata_filter:
                    conditions = []
                    for key, value in metadata_filter.items():
                        if isinstance(value, dict) and "$in" in value:
                            placeholders = ",".join(["%s"] * len(value["$in"]))
                            conditions.append(f"metadata->>'{key}' IN ({placeholders})")
                            params.extend(value["$in"])
                        else:
                            conditions.append(f"metadata->>'{key}' = %s")
                            params.append(value)
                    if conditions:
                        where_clause = "WHERE " + " AND ".join(conditions)

                search_query = f"""
                    SELECT
                        ticket_id,
                        document,
                        metadata,
                        ts_rank_cd(tsv, {tsquery}) AS rank
                    FROM ticket_keywords
                    {where_clause}
                    AND tsv @@ {tsquery}
                    ORDER BY rank DESC
                    LIMIT %s
                """

                await cur.execute(search_query, params)
                rows = await cur.fetchall()

                results = []
                for row in rows:
                    # Extract matched terms (simplified)
                    matched = self._extract_matched_terms(query, row["document"])
                    results.append(KeywordSearchResult(
                        ticket_id=row["ticket_id"],
                        score=float(row["rank"]),
                        matched_terms=matched,
                        metadata=row["metadata"]
                    ))

                return results

    def _extract_matched_terms(self, query: str, document: str) -> List[str]:
        """Extract which query terms matched in document."""
        query_terms = set(query.lower().split())
        doc_terms = set(document.lower().split())
        return list(query_terms & doc_terms)

    async def get_by_id(self, ticket_id: str) -> Optional[KeywordSearchResult]:
        if not self.pool:
            raise RuntimeError("Keyword index not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("""
                    SELECT ticket_id, document, metadata, 1.0 as rank
                    FROM ticket_keywords
                    WHERE ticket_id = %s
                """, (ticket_id,))
                row = await cur.fetchone()
                if row:
                    return KeywordSearchResult(
                        ticket_id=row["ticket_id"],
                        score=row["rank"],
                        matched_terms=[],
                        metadata=row["metadata"]
                    )
                return None

    async def delete(self, ticket_id: str):
        if not self.pool:
            raise RuntimeError("Keyword index not initialized")

        async with self.pool.connection() as conn:
            async with conn.cursor() as cur:
                await cur.execute("DELETE FROM ticket_keywords WHERE ticket_id = %s", (ticket_id,))
                await conn.commit()

    async def count(self) -> int:
        if not self.pool:
            raise RuntimeError("Keyword index not initialized")

        async with self.pool.connection(row_factory=dict_row) as conn:
            async with conn.cursor() as cur:
                await cur.execute("SELECT COUNT(*) as count FROM ticket_keywords")
                row = await cur.fetchone()
                return row["count"] if row else 0