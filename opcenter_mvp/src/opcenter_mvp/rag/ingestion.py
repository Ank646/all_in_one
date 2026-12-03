"""
Ingestion Pipeline: Auto-learn from queries + manual ticket ingestion.
"""
import asyncio
import uuid
from typing import List, Dict, Any, Optional
from datetime import datetime

from opcenter_mvp.rag.models import (
    TicketBreakdown, TicketIntent, ExtractedEntities,
    QueryBreakdown, RetrievalResult
)
from opcenter_mvp.rag.vector_store import PgVectorStore
from opcenter_mvp.rag.keyword_index import PostgresKeywordIndex
from opcenter_mvp.rag.retriever import PostgresMetadataStore
from opcenter_mvp.rag.embedder import OnPremEmbedder
from opcenter_mvp.llm import call_llm
from opcenter_mvp.agents.nodes.router import router_node
from opcenter_mvp.agents.state import create_initial_state


class IngestionPipeline:
    """
    Handles both:
    1. Manual ticket ingestion (from ticketing system exports)
    2. Auto-learning from resolved queries (when no similar ticket exists)
    """

    def __init__(
        self,
        vector_store: PgVectorStore,
        keyword_index: PostgresKeywordIndex,
        metadata_store: PostgresMetadataStore,
        embedder: OnPremEmbedder,
        similarity_threshold: float = 0.85,
        auto_learn_enabled: bool = True
    ):
        self.vector_store = vector_store
        self.keyword_index = keyword_index
        self.metadata_store = metadata_store
        self.embedder = embedder
        self.similarity_threshold = similarity_threshold
        self.auto_learn_enabled = auto_learn_enabled

    # ========================================================================
    # MANUAL TICKET INGESTION
    # ========================================================================

    async def ingest_ticket(self, raw_ticket: Dict[str, Any]) -> TicketBreakdown:
        """
        Ingest a raw ticket from ticketing system (Jira, ServiceNow, etc.)
        """
        # Run router to get structured breakdown
        state = create_initial_state(
            user_question=f"{raw_ticket.get('title', '')}\n{raw_ticket.get('description', '')}",
            request_id=f"ingest_{raw_ticket['ticket_id']}",
            thread_id="ingestion"
        )

        router_result = await router_node(state)

        # Extract solution info
        solution_info = self._extract_solution(raw_ticket)

        # Build structured breakdown
        breakdown = TicketBreakdown(
            ticket_id=raw_ticket["ticket_id"],
            source="manual",
            title=raw_ticket.get("title", ""),
            description=raw_ticket.get("description", ""),
            priority=raw_ticket.get("priority", "medium"),
            status=raw_ticket.get("status", "closed"),
            created_at=raw_ticket.get("created_at"),
            resolved_at=raw_ticket.get("resolved_at"),
            assignee=raw_ticket.get("assignee"),

            # From router
            primary_intent=router_result["intent"],
            entities=router_result["entities"],
            needs_breakdown=router_result["needs_breakdown"],
            sub_questions=router_result["sub_questions"],

            # Solution
            root_cause=solution_info.get("root_cause", ""),
            contributing_factors=solution_info.get("contributing_factors", []),
            affected_cdos=solution_info.get("affected_cdos", []),
            affected_clfs=solution_info.get("affected_clfs", []),
            execution_flow_summary=solution_info.get("execution_flow", ""),
            solution_summary=solution_info.get("solution_summary", ""),
            solution_steps=solution_info.get("solution_steps", []),
            clf_changes=solution_info.get("clf_changes", []),
            config_changes=solution_info.get("config_changes", []),
            validation_notes=solution_info.get("validation_notes", ""),
            resolution=solution_info.get("resolution", "fixed"),
            verification_method=solution_info.get("verification_method", ""),
            related_tickets=solution_info.get("related_tickets", []),

            # Tags
            tags=self._generate_tags(router_result, solution_info),
            keywords=self._generate_keywords(router_result, raw_ticket),
        )

        await self._store_breakdown(breakdown)
        return breakdown

    async def ingest_tickets_batch(self, tickets: List[Dict[str, Any]]) -> List[TicketBreakdown]:
        """Batch ingest multiple tickets."""
        results = []
        for ticket in tickets:
            try:
                result = await self.ingest_ticket(ticket)
                results.append(result)
            except Exception as e:
                print(f"Failed to ingest {ticket.get('ticket_id', 'unknown')}: {e}")
        return results

    def _extract_solution(self, ticket: Dict[str, Any]) -> Dict[str, Any]:
        """Extract solution details from ticket."""
        return {
            "root_cause": ticket.get("root_cause", ""),
            "contributing_factors": ticket.get("contributing_factors", []),
            "affected_cdos": ticket.get("affected_cdos", []),
            "affected_clfs": ticket.get("affected_clfs", []),
            "execution_flow": ticket.get("execution_flow", ""),
            "solution_summary": ticket.get("resolution_summary", ""),
            "solution_steps": ticket.get("resolution_steps", []),
            "clf_changes": ticket.get("clf_changes", []),
            "config_changes": ticket.get("config_changes", []),
            "validation_notes": ticket.get("validation_notes", ""),
            "resolution": ticket.get("resolution", "fixed"),
            "verification_method": ticket.get("verification_method", ""),
            "related_tickets": ticket.get("related_tickets", []),
        }

    def _generate_tags(self, router_result: Dict, solution_info: Dict) -> List[str]:
        tags = [f"intent:{router_result['intent']}"]
        for entity_type, refs in router_result.get("entities", {}).items():
            for ref in refs:
                name = ref.name if hasattr(ref, 'name') else str(ref)
                tags.append(f"{entity_type.lower()}:{name}")
        if solution_info.get("clf_changes"):
            tags.append("has_clf_fix")
        if solution_info.get("config_changes"):
            tags.append("has_config_fix")
        tags.append(f"resolution:{solution_info.get('resolution', 'unknown')}")
        return tags

    def _generate_keywords(self, router_result: Dict, ticket: Dict) -> List[str]:
        keywords = []
        for refs in router_result.get("entities", {}).values():
            for ref in refs:
                name = ref.name if hasattr(ref, 'name') else str(ref)
                keywords.append(name)
        text = f"{ticket.get('title', '')} {ticket.get('description', '')}"
        import re
        words = re.findall(r'\b[A-Z][a-zA-Z0-9_]+\b', text)
        keywords.extend(words[:20])
        return list(set(keywords))

    # ========================================================================
    # AUTO-LEARNING FROM QUERIES
    # ========================================================================

    async def maybe_learn_from_query(
        self,
        query: QueryBreakdown,
        investigation_result: Dict[str, Any],
        statistics_result: Dict[str, Any],
        rag_result: Dict[str, Any],
        synthesis_answer: str,
        validation_passed: bool,
        confidence: float,
        thread_id: str,
        request_id: str
    ) -> Optional[TicketBreakdown]:
        """
        After a query is fully resolved, check if we should learn from it.

        Creates a new ticket entry if:
        1. Auto-learning is enabled
        2. Query was complex (had breakdown or multiple specialists)
        3. No similar ticket exists above threshold
        4. Validation passed (high quality answer)
        3. Confidence is above threshold
        """
        if not self.auto_learn_enabled:
            return None

        if not validation_passed:
            return None

        if confidence < 0.7:
            return None

        # Check if similar ticket already exists
        retriever = self._create_retriever()
        similar = await retriever.retrieve(query, top_k=1, min_score=self.similarity_threshold)

        if similar:
            # Similar ticket exists - no need to create duplicate
            return None

        # Check if query was "interesting" enough to learn
        if not self._is_learnable(query, investigation_result, statistics_result, rag_result):
            return None

        # Create learned ticket
        breakdown = await self._create_learned_ticket(
            query=query,
            investigation_result=investigation_result,
            statistics_result=statistics_result,
            rag_result=rag_result,
            synthesis_answer=synthesis_answer,
            confidence=confidence,
            thread_id=thread_id,
            request_id=request_id
        )

        await self._store_breakdown(breakdown)
        return breakdown

    def _is_learnable(
        self,
        query: QueryBreakdown,
        investigation_result: Dict,
        statistics_result: Dict,
        rag_result: Dict
    ) -> bool:
        """Determine if query result is worth learning."""

        # Must have substantial findings
        has_investigation = investigation_result and investigation_result.get("findings")
        has_statistics = statistics_result and statistics_result.get("findings")
        has_rag = rag_result and rag_result.get("findings")

        # At least one specialist found something
        if not (has_investigation or has_statistics or has_rag):
            return False

        # Must have entities (not just generic question)
        if not (query.entities.cdos or query.entities.clfs or query.entities.error_codes):
            return False

        # Skip simple statistics-only questions
        if query.intent == TicketIntent.STATISTICS and not has_investigation:
            return False

        return True

    async def _create_learned_ticket(
        self,
        query: QueryBreakdown,
        investigation_result: Dict,
        statistics_result: Dict,
        rag_result: Dict,
        synthesis_answer: str,
        confidence: float,
        thread_id: str,
        request_id: str
    ) -> TicketBreakdown:
        """Create a ticket breakdown from a resolved query."""

        # Generate ticket ID
        ticket_id = f"AUTO-{uuid.uuid4().hex[:12].upper()}"

        # Extract root cause and solution from synthesis
        root_cause, solution_summary, solution_steps = self._extract_solution_from_answer(synthesis_answer)

        # Collect affected CDOs/CLFs from investigation
        affected_cdos = []
        affected_clfs = []
        clf_changes = []
        config_changes = []

        if investigation_result:
            for finding in investigation_result.get("findings", []):
                if isinstance(finding, dict):
                    # Extract CDO/CLF mentions
                    pass  # Would parse from findings

        breakdown = TicketBreakdown(
            ticket_id=ticket_id,
            source="auto_learned",
            title=f"Auto-learned: {query.query[:80]}",
            description=query.query,
            priority="medium",
            status="resolved",
            resolved_at=datetime.now(),

            # From router
            primary_intent=query.intent,
            entities=query.entities,
            needs_breakdown=query.needs_breakdown,
            sub_questions=query.sub_questions,

            # From specialist results
            root_cause=root_cause,
            solution_summary=solution_summary,
            solution_steps=solution_steps,
            clf_changes=clf_changes,
            config_changes=config_changes,

            # Outcome
            resolution="fixed",
            verification_method="Validated via synthesis and validation pipeline",

            # Metadata
            tags=self._generate_learned_tags(query),
            keywords=self._generate_learned_keywords(query),

            # Learning metadata
            learned_from_query=True,
            original_query=query.query,
            query_thread_id=thread_id,
            confidence_at_learning=confidence,
        )

        return breakdown

    def _extract_solution_from_answer(self, answer: str) -> tuple[str, str, List[str]]:
        """Parse root cause, solution, steps from synthesis answer."""
        # Simple extraction - could be enhanced with LLM
        lines = answer.split("\n")
        root_cause = ""
        solution_summary = ""
        steps = []

        in_findings = False
        in_steps = False

        for line in lines:
            if "root cause" in line.lower() or "cause" in line.lower():
                root_cause = line.split(":")[-1].strip() if ":" in line else line
            if "solution" in line.lower() and "summary" in line.lower():
                solution_summary = line.split(":")[-1].strip() if ":" in line else line
            if line.strip().startswith(("1.", "2.", "3.", "- ", "* ")):
                steps.append(line.strip())

        if not solution_summary and steps:
            solution_summary = " ".join(steps[:2])

        return root_cause, solution_summary, steps

    def _generate_learned_tags(self, query: QueryBreakdown) -> List[str]:
        tags = [f"intent:{query.intent.value}", "auto_learned"]
        for entity_type, values in [
            ("cdo", query.entities.cdos),
            ("clf", query.entities.clfs),
            ("field", query.entities.fields),
            ("error", query.entities.error_codes),
        ]:
            for v in values:
                tags.append(f"{entity_type}:{v}")
        return tags

    def _generate_learned_keywords(self, query: QueryBreakdown) -> List[str]:
        keywords = []
        for values in [
            query.entities.cdos, query.entities.clfs,
            query.entities.fields, query.entities.error_codes
        ]:
            keywords.extend(values)
        return list(set(keywords))

    # ========================================================================
    # STORAGE
    # ========================================================================

    async def _store_breakdown(self, breakdown: TicketBreakdown):
        """Store breakdown in all three indexes."""
        # Generate embedding
        embedding = await self.embedder.embed(breakdown.to_search_text())

        # Store in parallel
        await asyncio.gather(
            self.vector_store.add(breakdown.ticket_id, embedding, breakdown.to_search_text(), breakdown.to_metadata()),
            self.keyword_index.add(breakdown.ticket_id, breakdown.to_search_text(), breakdown.to_metadata()),
            self.metadata_store.insert(breakdown),
        )

    def _create_retriever(self):
        """Create a retriever for similarity checking."""
        from opcenter_mvp.rag.retriever import TicketRetriever
        return TicketRetriever(
            self.vector_store,
            self.keyword_index,
            self.metadata_store,
            self.embedder
        )