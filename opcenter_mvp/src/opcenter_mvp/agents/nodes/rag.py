"""
RAG Specialist Node: Historical tickets, solutions, documentation retrieval.
Uses the proper RAG pipeline (hybrid vector + keyword + metadata search + reranking)
from src/opcenter_mvp/rag/ when PostgreSQL is configured, falls back to MCP tools.
"""
import json
import asyncio
from typing import Dict, Any, List, Optional
from datetime import datetime

from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.state import (
    AgentState, SpecialistResult, ToolCallRecord, EntityReference, Intent
)
from opcenter_mvp.agents.policies.tool_access import filter_tools_for_specialist
from opcenter_mvp.config import load_config

# RAG pipeline imports
from opcenter_mvp.rag.models import (
    TicketBreakdown, QueryBreakdown, ExtractedEntities, TicketIntent
)
from opcenter_mvp.rag.retriever import TicketRetriever, PostgresMetadataStore
from opcenter_mvp.rag.vector_store import PgVectorStore
from opcenter_mvp.rag.keyword_index import PostgresKeywordIndex
from opcenter_mvp.rag.embedder import OnPremEmbedder, OnPremReranker, create_embedder, create_reranker


RAG_SYSTEM_PROMPT = """
You are an Opcenter Knowledge Retrieval Specialist. Your job is to find relevant historical information, past tickets, documented solutions, and relevant documentation.

AVAILABLE TOOLS: Search tools only - global_search, get_statistics, list_enums, search_cdos, search_clfs, search_functions, search_queries, get_query.

RULES:
1. Use search tools to find relevant past tickets, solutions, documentation
2. Search for similar CLFs, CDOs, error patterns
3. Return relevant passages with source identifiers
4. Include relevance scores where possible
4. Do NOT make up solutions - only return what you find
5. Clearly distinguish between live Opcenter data and historical knowledge

When you have results, provide:
- Retrieved passages with sources
- Relevance scores
- Timestamps/versions where available
- Confidence in relevance
- Clear statement: "This is historical knowledge - must be verified against live Opcenter state"
"""


# ============================================================================
# RAG Component Factory (lazy init)
# ============================================================================

_rag_retriever: Optional[TicketRetriever] = None
_rag_initialized = False


def _get_rag_retriever(config: Dict[str, Any]) -> Optional[TicketRetriever]:
    """
    Lazily initialize and return the hybrid RAG retriever.
    Returns None if PostgreSQL is not configured (falls back to MCP tools).
    """
    global _rag_retriever, _rag_initialized

    if _rag_initialized:
        return _rag_retriever

    _rag_initialized = True

    pg_config = config.get("postgres", {})
    dsn = pg_config.get("checkpoint_dsn") or config.get("rag", {}).get("dsn", "")

    if not dsn:
        # No PostgreSQL configured - RAG will use MCP tools instead
        return None

    try:
        # Initialize RAG components
        vector_store = PgVectorStore(dsn=dsn)
        keyword_index = PostgresKeywordIndex(dsn=dsn)
        metadata_store = PostgresMetadataStore(dsn=dsn)
        embedder = create_embedder(config)
        reranker = create_reranker(config)

        # Initialize async stores
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        loop.run_until_complete(vector_store.initialize())
        loop.run_until_complete(keyword_index.initialize())
        loop.run_until_complete(metadata_store.initialize())

        _rag_retriever = TicketRetriever(
            vector_store=vector_store,
            keyword_index=keyword_index,
            metadata_store=metadata_store,
            embedder=embedder,
            reranker=reranker,
            rerank_top_k=10,
        )
        return _rag_retriever

    except Exception as e:
        import logging
        logger = logging.getLogger(__name__)
        logger.warning(f"Failed to initialize RAG retriever: {e}")
        _rag_retriever = None
        return None


# ============================================================================
# RAG Node
# ============================================================================

def rag_node(state: AgentState, mcp_client, ingestion: Any = None) -> Dict[str, Any]:
    """
    Execute RAG tasks using hybrid retrieval pipeline.
    Only processes sub-questions assigned to the RAG specialist.
    Falls back to MCP search tools when PostgreSQL is not configured.
    Returns only delta updates for proper state merging.
    """
    config = load_config()
    question = state["user_question"]
    entities = state.get("entities", {})

    # Get sub-questions assigned to RAG specialist
    specialist_assignments = state.get("specialist_assignments", {})
    assigned_sub_questions = specialist_assignments.get("rag", [])

    # If no specific assignments, use all sub_questions or the main question
    if not assigned_sub_questions:
        sub_questions = state.get("sub_questions")
        if not sub_questions:
            sub_questions = [question]
    else:
        sub_questions = assigned_sub_questions

    # Try to use the proper RAG pipeline first
    retriever = _get_rag_retriever(config)

    if retriever is not None:
        return _run_rag_pipeline(state, question, entities, sub_questions, retriever, config)

    # Fallback: use MCP search tools
    return _run_rag_mcp_fallback(state, mcp_client, question, entities, sub_questions)


def _run_rag_pipeline(
    state: AgentState,
    question: str,
    entities: Dict[str, Any],
    sub_questions: List[str],
    retriever: TicketRetriever,
    config: Dict[str, Any],
) -> Dict[str, Any]:
    """
    Run RAG using the hybrid retrieval pipeline (vector + keyword + metadata + RRF + rerank).
    """
    import asyncio

    all_findings = []
    all_tool_calls = []
    total_model_calls = 0

    for sub_q in sub_questions:
        # Build QueryBreakdown from router output
        query_breakdown = _build_query_breakdown(sub_q, entities, state)

        # Run hybrid retrieval
        retrieval_results = _run_async_retrieve(retriever, query_breakdown)

        # Convert results to findings
        for r in retrieval_results:
            finding = {
                "summary": f"Ticket {r.ticket.ticket_id}: {r.ticket.title}",
                "ticket_id": r.ticket.ticket_id,
                "title": r.ticket.title,
                "intent": r.ticket.primary_intent.value,
                "resolution": r.ticket.resolution,
                "solution_summary": r.ticket.solution_summary,
                "score": r.score,
                "match_type": r.match_type,
                "matched_fields": r.matched_fields,
                "cdos": r.ticket.entities.cdos,
                "clfs": r.ticket.entities.clfs,
                "type": "rag_finding",
                "disclaimer": "This is historical knowledge - must be verified against live Opcenter state",
            }
            all_findings.append(finding)

        # No tool calls for pipeline-based RAG (no MCP calls needed)
        # Model calls: 0 for retrieval, but we count 1 for the "reasoning" step
        total_model_calls += 1

    # Create specialist result
    result = SpecialistResult(
        specialist="rag",
        tasks_completed=sub_questions,
        findings=all_findings,
        tool_calls=all_tool_calls,
        confidence=_calculate_confidence_pipeline(all_findings),
    )

    # Evidence delta
    evidence_delta = []
    for finding in all_findings:
        evidence_delta.append({
            "source": "rag",
            "finding": finding,
            "confidence": 0.8,
            "timestamp": datetime.now().isoformat()
        })

    # Return ONLY delta updates
    return {
        "rag_result": result,
        "evidence": evidence_delta,
        "tool_ledger": [],
        "model_calls": total_model_calls,
        "stages_executed": ["rag"],
    }


def _run_rag_mcp_fallback(
    state: AgentState,
    mcp_client: MCPClient,
    question: str,
    entities: Dict[str, Any],
    sub_questions: List[str],
) -> Dict[str, Any]:
    """
    Fallback RAG using MCP search tools (original implementation).
    """
    all_findings = []
    all_tool_calls = []
    total_model_calls = 0

    # Get allowed tools for RAG specialist
    all_tools = mcp_client.list_tools() if mcp_client and hasattr(mcp_client, 'list_tools') else []
    if all_tools:
        allowed_tools = filter_tools_for_specialist(all_tools, "rag")
    else:
        allowed_tools = []

    # Build tool definitions for LLM
    tool_definitions = _build_tool_definitions(allowed_tools)

    for sub_q in sub_questions:
        # Enhanced question with entity context
        enhanced_question = _build_enhanced_question(sub_q, entities)

        # Run RAG loop
        findings, tool_calls, model_calls = _rag_loop(
            enhanced_question,
            tool_definitions,
            mcp_client,
            state.get("tool_calls", 0)
        )

        all_findings.extend(findings)
        all_tool_calls.extend(tool_calls)
        total_model_calls += model_calls

    # Create specialist result
    result = SpecialistResult(
        specialist="rag",
        tasks_completed=sub_questions,
        findings=all_findings,
        tool_calls=all_tool_calls,
        confidence=_calculate_confidence(all_findings, all_tool_calls),
    )

    # Evidence delta
    evidence_delta = []
    for finding in all_findings:
        evidence_delta.append({
            "source": "rag",
            "finding": finding,
            "confidence": 0.8,
            "timestamp": datetime.now().isoformat()
        })

    # Tool ledger delta
    tool_ledger_delta = []
    for tc in all_tool_calls:
        tool_ledger_delta.append({
            "step": tc.step,
            "tool": tc.tool,
            "args": tc.args,
            "result": tc.result,
            "ok": tc.ok,
            "specialist": tc.specialist,
            "timestamp": tc.timestamp.isoformat() if hasattr(tc.timestamp, 'isoformat') else str(tc.timestamp)
        })

    # Return ONLY delta updates
    return {
        "rag_result": result,
        "evidence": evidence_delta,
        "tool_ledger": tool_ledger_delta,
        "model_calls": total_model_calls,
        "stages_executed": ["rag"],
    }


def _build_query_breakdown(
    question: str,
    entities: Dict[str, Any],
    state: AgentState,
) -> QueryBreakdown:
    """
    Build a QueryBreakdown from the current state for RAG retrieval.
    """
    # Convert state entities to ExtractedEntities
    ext_entities = ExtractedEntities()
    for entity_type, refs in entities.items():
        if not refs:
            continue
        names = [r.name if hasattr(r, 'name') else str(r) for r in refs]
        if entity_type == "CDO":
            ext_entities.cdos = names
        elif entity_type == "CLF":
            ext_entities.clfs = names
        elif entity_type == "field":
            ext_entities.fields = names
        elif entity_type == "function":
            ext_entities.functions = names
        elif entity_type == "table":
            ext_entities.tables = names

    # Determine intent
    intent = state.get("intent", Intent.MIXED)
    try:
        ticket_intent = TicketIntent(intent.value if hasattr(intent, 'value') else str(intent))
    except ValueError:
        ticket_intent = TicketIntent.INVESTIGATION

    return QueryBreakdown(
        query=question,
        intent=ticket_intent,
        entities=ext_entities,
        needs_breakdown=state.get("needs_breakdown", False),
        sub_questions=state.get("sub_questions", [question]),
        thread_id=state.get("thread_id", ""),
        request_id=state.get("request_id", ""),
    )


def _run_async_retrieve(
    retriever: TicketRetriever,
    query: QueryBreakdown,
) -> List[Any]:
    """
    Run the async retriever.retrieve() in a sync context.
    """
    import asyncio

    try:
        loop = asyncio.get_event_loop()
        if loop.is_running():
            # Already in an event loop - run in executor
            import concurrent.futures
            with concurrent.futures.ThreadPoolExecutor() as executor:
                future = executor.submit(asyncio.run, retriever.retrieve(query, top_k=5, min_score=0.3))
                return future.result()
        else:
            return asyncio.run(retriever.retrieve(query, top_k=5, min_score=0.3))
    except RuntimeError:
        return asyncio.run(retriever.retrieve(query, top_k=5, min_score=0.3))


# ============================================================================
# MCP Fallback helpers (original RAG loop)
# ============================================================================

def _rag_loop(
    question: str,
    tool_definitions: List[Dict[str, Any]],
    mcp_client: MCPClient,
    step_offset: int
) -> tuple[List[Dict], List[ToolCallRecord], int]:
    """
    Run the RAG loop: LLM decides search tools, executes, repeats until done.
    """
    messages = [
        {"role": "system", "content": RAG_SYSTEM_PROMPT},
        {"role": "user", "content": question}
    ]

    findings = []
    tool_calls = []
    model_calls = 0
    max_steps = 8
    seen_tool_calls = set()  # Track (tool_name, args_json) to prevent duplicates

    for step in range(max_steps):
        # Call LLM with tools
        result = call_llm(
            messages=messages,
            tools=tool_definitions,
            temperature=0.0,
            reasoning="off",
            max_tokens=2000,
        )
        model_calls += 1

        # Add assistant message
        messages.append(result.assistant_message)

        # Check for tool calls
        if not result.tool_calls:
            # Final answer - extract findings
            findings.append(_extract_findings(result.content))
            break

        # Execute each tool call
        for tool_call in result.tool_calls:
            func = tool_call.get("function", {})
            tool_name = func.get("name", "")
            tool_args_str = func.get("arguments", "{}")

            try:
                tool_args = json.loads(tool_args_str) if isinstance(tool_args_str, str) else tool_args_str
            except json.JSONDecodeError:
                tool_args = {}

            # Check for duplicate tool calls
            call_key = (tool_name, json.dumps(tool_args, sort_keys=True))
            if call_key in seen_tool_calls:
                # LLM is looping - force final answer
                messages.append({
                    "role": "user",
                    "content": "You have already called this tool with these arguments. Please provide your final answer now based on the information you have gathered."
                })
                final_result = call_llm(
                    messages=messages,
                    tools=[],
                    temperature=0.0,
                    reasoning="off",
                    max_tokens=2000,
                )
                findings.append(_extract_findings(final_result.content))
                return findings, tool_calls, model_calls + 1

            seen_tool_calls.add(call_key)

            # Execute via MCP
            tool_result = mcp_client.call_tool(tool_name, tool_args)

            # Record tool call
            record = ToolCallRecord(
                step=step_offset + step + 1,
                tool=tool_name,
                args=tool_args,
                result={
                    "ok": tool_result.ok,
                    "data": tool_result.data if tool_result.ok else None,
                    "error": tool_result.error if not tool_result.ok else None,
                    "truncated": tool_result.truncated
                },
                ok=tool_result.ok,
                specialist="rag"
            )
            tool_calls.append(record)

            # Add tool result to messages
            messages.append({
                "role": "tool",
                "tool_call_id": tool_call.get("id", f"call_{step}"),
                "content": tool_result.to_xml(tool_name)
            })

    return findings, tool_calls, model_calls


def _build_enhanced_question(question: str, entities: Dict[str, Any]) -> str:
    """Add entity context to the question."""
    if not entities:
        return question

    entity_str = ""
    for entity_type, refs in entities.items():
        if refs:
            names = [r.name if hasattr(r, 'name') else str(r) for ref in refs]
            entity_str += f"\nKnown {entity_type}s: {', '.join(names)}"

    return f"{question}{entity_str}"


def _build_tool_definitions(tools: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    """Convert MCP tools to LLM function calling format."""
    definitions = []
    for tool in tools:
        definitions.append({
            "name": tool["name"],
            "description": tool.get("description", ""),
            "parameters": tool.get("parameters", {"type": "object", "properties": {}}),
        })
    return definitions


def _extract_findings(content: str) -> Dict[str, Any]:
    """Extract structured findings from LLM response."""
    return {
        "summary": content[:500],
        "full_response": content,
        "type": "rag_finding",
        "disclaimer": "This is historical knowledge - must be verified against live Opcenter state"
    }


def _calculate_confidence(findings: List[Dict], tool_calls: List[ToolCallRecord]) -> float:
    """Calculate confidence based on findings and tool usage."""
    if not findings:
        return 0.0

    base = 0.4  # Lower base for RAG (historical, not live)
    tool_boost = min(len(tool_calls) * 0.1, 0.3)
    success_rate = sum(1 for tc in tool_calls if tc.ok) / max(len(tool_calls), 1)
    success_boost = success_rate * 0.1

    return min(base + tool_boost + success_boost, 0.9)  # Cap RAG confidence


def _calculate_confidence_pipeline(findings: List[Dict]) -> float:
    """Calculate confidence for pipeline-based RAG results."""
    if not findings:
        return 0.0

    base = 0.5
    # Boost based on number of results and their scores
    score_boost = min(sum(f.get("score", 0) for f in findings) * 0.1, 0.3)
    result_boost = min(len(findings) * 0.1, 0.2)

    return min(base + score_boost + result_boost, 0.9)
