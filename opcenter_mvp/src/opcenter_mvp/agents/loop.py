
import uuid
import logging
import time
from typing import Optional, Callable, Dict, Any, Literal

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agent import run_agent_streaming
from opcenter_mvp.telemetry import get_tracer, trace_llm_call, trace_tool_call

logger = logging.getLogger(__name__)

# Mode types
AgentMode = Literal["single"]

# Global graph instance (initialized lazily)
_graph = None
_graph_config = None


def _get_or_create_graph(config: Dict[str, Any], mcp_client: MCPClient):
    """Get or create the compiled LangGraph."""
    global _graph, _graph_config

    pipeline_config = config.get("pipeline", {})
    enabled = pipeline_config.get("enabled", True)

    if not enabled:
        return None

    # Check if config changed (need to rebuild)
    if _graph is not None and _graph_config != pipeline_config:
        _graph = None
        _graph_config = None

    if _graph is None:
        try:
            from opcenter_mvp.agents.graph import build_graph
            _graph = build_graph(config, mcp_client)
            _graph_config = pipeline_config
            logger.info("LangGraph pipeline initialized")
        except Exception as e:
            logger.warning(f"Failed to initialize LangGraph pipeline: {e}")
            _graph = None

    return _graph


async def _run_graph_async(
    user_question: str,
    config: Dict[str, Any],
    mcp_client: MCPClient,
    thread_id: str,
    on_tool_call: Optional[Callable] = None,
    on_stage: Optional[Callable] = None,
    on_final: Optional[Callable] = None,
    on_step_detail: Optional[Callable] = None,
) -> Dict[str, Any]:
    """
    Run the LangGraph pipeline asynchronously with detailed step streaming.
    """
    # Initialize tracing for this request
    tracer = get_tracer()
    request_id = tracer.start_request(user_question, intent="")

    # Build graph with captured mcp_client and config
    from opcenter_mvp.agents.graph import create_agent_graph
    graph = create_agent_graph(mcp_client, config, None)  # No checkpointer for async

    # Create initial state
    from opcenter_mvp.agents.state import create_initial_state
    initial_state = create_initial_state(
        user_question=user_question,
        request_id=request_id,
        thread_id=thread_id
    )

    # Configure graph execution - NO checkpointer for async streaming
    graph_config = {
        "configurable": {
            "thread_id": thread_id,
            "recursion_limit": config.get("pipeline", {}).get("recursion_limit", 50)
        }
    }

    # Track step details for streaming
    step_history = []
    stage_start_times = {}
    reported_stages = set()

    # Stream execution
    final_state = None
    async for event in graph.astream(initial_state, config=graph_config, stream_mode="values"):
        final_state = event

        # Update tracer with current intent
        if "intent" in event and tracer._current_trace:
            tracer._current_trace.intent = str(event.get("intent", ""))

        # Process stage events for detailed streaming
        if on_stage and "stages_executed" in event:
            for stage in event["stages_executed"]:
                # Only report each stage once (stages_executed accumulates across events)
                if stage in reported_stages:
                    continue
                reported_stages.add(stage)

                # Record stage start time
                if stage not in stage_start_times:
                    stage_start_times[stage] = time.time()

                # Build detailed step info
                step_detail = {
                    "stage": stage,
                    "timestamp": stage_start_times[stage],
                    "state_snapshot": _extract_state_snapshot(event, stage),
                }

                step_history.append(step_detail)

                # Call stage callback with detailed info
                on_stage(stage, event, step_detail)

                # Call step detail callback if provided
                if on_step_detail:
                    on_step_detail(step_detail)

    # Extract tool calls for /trace compatibility
    tool_calls = []
    if final_state and "tool_ledger" in final_state:
        for tc in final_state["tool_ledger"]:
            tool_calls.append({
                "step": tc.step if hasattr(tc, 'step') else tc.get("step", 0),
                "tool": tc.tool if hasattr(tc, 'tool') else tc.get("tool", ""),
                "args": tc.args if hasattr(tc, 'args') else tc.get("args", {}),
                "ok": tc.ok if hasattr(tc, 'ok') else tc.get("ok", False),
                "data": tc.result.get("data") if hasattr(tc, 'result') else tc.get("result", {}).get("data"),
                "error": tc.result.get("error") if hasattr(tc, 'result') else tc.get("result", {}).get("error"),
                "truncated": tc.result.get("truncated") if hasattr(tc, 'result') else tc.get("result", {}).get("truncated", False),
            })

    answer = final_state.get("answer", "") if final_state else ""

    if on_final:
        on_final(answer)

    # ========================================================================
    # AUTO-LEARNING: Store resolved query as a new ticket in RAG DB
    # ========================================================================
    try:
        _perform_auto_learning(
            user_question=user_question,
            config=config,
            final_state=final_state,
            thread_id=thread_id,
            request_id=str(uuid.uuid4()),
        )
    except Exception as e:
        import logging as _logging
        _logging.getLogger(__name__).warning(f"Auto-learning failed: {e}")

    # Finalize tracing
    if final_state:
        confidence = final_state.get("confidence_score", 0.0)
        # confidence_score may be a qualitative string (strongly_supported/plausible/insufficient_evidence)
        # or a numeric float; convert to float for telemetry if possible
        try:
            confidence_float = float(confidence)
        except (TypeError, ValueError):
            confidence_float = 0.0
        tracer.set_final_result(
            intent=str(final_state.get("intent", "")),
            confidence=confidence_float,
            validation_passed=len(final_state.get("validation_errors", [])) == 0,
            validation_errors=final_state.get("validation_errors", []),
            stages=final_state.get("stages_executed", []),
            generated_sql=final_state.get("generated_sql", ""),
            query_executed=final_state.get("query_execution_success", False),
            query_success=final_state.get("query_execution_success", False),
        )
    tracer.end_request()

    return {
        "answer": answer,
        "tool_calls": tool_calls,
        "steps": len(final_state.get("stages_executed", [])) if final_state else 0,
        "step_history": step_history,  # Detailed step-by-step info
        "usage": {"model_calls": final_state.get("model_calls", 0) if final_state else 0},
        "metadata": {
            "confidence": final_state.get("confidence_score", 0.0) if final_state else 0.0,
            "validation_errors": final_state.get("validation_errors", []) if final_state else [],
            "stages": final_state.get("stages_executed", []) if final_state else [],
            "intent": str(final_state.get("intent", "")) if final_state else "",
            "mode": "multi_agent",
        }
    }


def _extract_state_snapshot(state: Dict[str, Any], stage: str) -> Dict[str, Any]:
    """
    Extract relevant information from state at each stage for streaming output.
    """
    snapshot = {
        "stage": stage,
        "intent": str(state.get("intent", "")),
        "entities": {},
        "sub_questions": state.get("sub_questions", []),
        "specialist_assignments": state.get("specialist_assignments", {}),
        "needs_breakdown": state.get("needs_breakdown", False),
        "findings_count": 0,
        "tool_call_count": 0,
        "confidence": state.get("confidence_score", 0.0),
        "validation_errors": state.get("validation_errors", []),
    }

    # Extract entity names
    entities = state.get("entities", {})
    for entity_type, refs in entities.items():
        if refs:
            snapshot["entities"][entity_type] = [
                r.name if hasattr(r, 'name') else str(r) for r in refs
            ]

    # Count findings and tool calls based on stage
    if stage == "investigation":
        result = state.get("investigation_result")
        if result:
            findings = result.findings if hasattr(result, 'findings') else result.get("findings", [])
            snapshot["findings_count"] = len(findings)
            tool_calls = result.tool_calls if hasattr(result, 'tool_calls') else result.get("tool_calls", [])
            snapshot["tool_call_count"] = len(tool_calls)
            snapshot["confidence"] = result.confidence if hasattr(result, 'confidence') else result.get("confidence", 0.0)

    elif stage == "statistics":
        result = state.get("statistics_result")
        if result:
            findings = result.findings if hasattr(result, 'findings') else result.get("findings", [])
            snapshot["findings_count"] = len(findings)
            tool_calls = result.tool_calls if hasattr(result, 'tool_calls') else result.get("tool_calls", [])
            snapshot["tool_call_count"] = len(tool_calls)

    elif stage == "rag":
        result = state.get("rag_result")
        if result:
            findings = result.findings if hasattr(result, 'findings') else result.get("findings", [])
            snapshot["findings_count"] = len(findings)
            tool_calls = result.tool_calls if hasattr(result, 'tool_calls') else result.get("tool_calls", [])
            snapshot["tool_call_count"] = len(tool_calls)

    elif stage == "synthesis":
        snapshot["answer_length"] = len(state.get("answer", ""))
        snapshot["answer_structured"] = state.get("answer_structured", {})
        snapshot["confidence"] = state.get("confidence_score", 0.0)

    elif stage == "validation":
        snapshot["validation_errors"] = state.get("validation_errors", [])
        snapshot["validation_warnings"] = state.get("validation_warnings", [])
        snapshot["confidence"] = state.get("confidence_score", 0.0)

    elif stage == "router":
        snapshot["specialist_assignments"] = state.get("specialist_assignments", {})
        snapshot["sub_questions"] = state.get("sub_questions", [])
        snapshot["needs_breakdown"] = state.get("needs_breakdown", False)

    return snapshot


def _perform_auto_learning(
    user_question: str,
    config: Dict[str, Any],
    final_state: Optional[Dict[str, Any]],
    thread_id: str,
    request_id: str,
) -> None:
    """
    After a query is resolved, check if we should learn from it.
    Creates a new AUTO-learned ticket if:
    1. Auto-learning is enabled
    2. Validation passed and confidence is above threshold
    3. No similar ticket exists above similarity threshold
    """
    if not final_state:
        return

    rag_config = config.get("rag", {})
    if not rag_config.get("auto_learn", True):
        return

    confidence = final_state.get("confidence_score", 0.0)
    validation_errors = final_state.get("validation_errors", [])
    similarity_threshold = rag_config.get("similarity_threshold", 0.85)

    # Only learn if validation passed and confidence is high enough
    if validation_errors:
        return
    # confidence may be a qualitative string; convert safely for comparison
    try:
        confidence_float = float(confidence)
    except (TypeError, ValueError):
        confidence_float = 0.0
    if confidence_float < 0.7:
        return

    # Build QueryBreakdown from final state
    from opcenter_mvp.rag.models import QueryBreakdown, TicketIntent, ExtractedEntities
    from opcenter_mvp.rag.retriever import TicketRetriever, PostgresMetadataStore
    from opcenter_mvp.rag.vector_store import PgVectorStore
    from opcenter_mvp.rag.keyword_index import PostgresKeywordIndex
    from opcenter_mvp.rag.embedder import OnPremEmbedder, create_embedder, create_reranker
    from opcenter_mvp.rag.ingestion import IngestionPipeline
    import asyncio

    intent_str = final_state.get("intent", "investigation")
    try:
        ticket_intent = TicketIntent(intent_str)
    except ValueError:
        ticket_intent = TicketIntent.INVESTIGATION

    entities = final_state.get("entities", {})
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
        elif entity_type == "error_codes":
            ext_entities.error_codes = names

    query_breakdown = QueryBreakdown(
        query=user_question,
        intent=ticket_intent,
        entities=ext_entities,
        needs_breakdown=final_state.get("needs_breakdown", False),
        sub_questions=final_state.get("sub_questions", [user_question]),
        thread_id=thread_id,
        request_id=request_id,
    )

    # Initialize RAG components for auto-learning
    pg_config = config.get("postgres", {})
    dsn = pg_config.get("checkpoint_dsn") or config.get("rag", {}).get("dsn", "")

    if not dsn:
        return  # No PostgreSQL - can't store tickets

    try:
        vector_store = PgVectorStore(dsn=dsn)
        keyword_index = PostgresKeywordIndex(dsn=dsn)
        metadata_store = PostgresMetadataStore(dsn=dsn)
        embedder = create_embedder(config)
        reranker = create_reranker(config)

        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        loop.run_until_complete(vector_store.initialize())
        loop.run_until_complete(keyword_index.initialize())
        loop.run_until_complete(metadata_store.initialize())

        retriever = TicketRetriever(
            vector_store=vector_store,
            keyword_index=keyword_index,
            metadata_store=metadata_store,
            embedder=embedder,
            reranker=reranker,
        )

        # Check if similar ticket already exists
        similar = loop.run_until_complete(retriever.retrieve(query_breakdown, top_k=1, min_score=similarity_threshold))
        if similar:
            return  # Similar ticket exists - no need to create duplicate

        # Create ingestion pipeline and learn
        ingestion = IngestionPipeline(
            vector_store=vector_store,
            keyword_index=keyword_index,
            metadata_store=metadata_store,
            embedder=embedder,
            similarity_threshold=similarity_threshold,
            auto_learn_enabled=True,
        )

        # Build specialist result dicts for maybe_learn_from_query
        investigation_result = final_state.get("investigation_result")
        statistics_result = final_state.get("statistics_result")
        rag_result = final_state.get("rag_result")

        inv_findings = investigation_result.findings if investigation_result and hasattr(investigation_result, 'findings') else []
        stat_findings = statistics_result.findings if statistics_result and hasattr(statistics_result, 'findings') else []
        rag_findings = rag_result.findings if rag_result and hasattr(rag_result, 'findings') else []

        learned_ticket = loop.run_until_complete(ingestion.maybe_learn_from_query(
            query=query_breakdown,
            investigation_result={"findings": inv_findings},
            statistics_result={"findings": stat_findings},
            rag_result={"findings": rag_findings},
            synthesis_answer=final_state.get("answer", ""),
            validation_passed=len(validation_errors) == 0,
            confidence=confidence,
            thread_id=thread_id,
            request_id=request_id,
        ))

        if learned_ticket:
            logger.info(f"Auto-learned new ticket: {learned_ticket.ticket_id}")

        loop.close()
    except Exception as e:
        logger.warning(f"Auto-learning initialization failed: {e}")


# Opcenter-related keywords for quick classification
# If a question doesn't match any of these, it's likely not an Opcenter question
# and should be answered directly without going through the expensive pipeline.
OPCENTER_KEYWORDS = [
    # CDO/CLF/Entity names (specific to Opcenter)
    "cdo", "clf", "container", "rack", "carrier", "lot", "product", "movein", "rackin", "rackout",
    "collectdata", "productmaint", "ship", "receive", "transact",
    # Opcenter-specific concepts
    "opcenter", "mes", "factory", "workstation", "shopfloor", "resource", "bom", "spec",
    "material", "batch", "serial", "inventory", "workflow", "transaction",
    # Opcenter technical terms
    "field", "method", "event", "validate", "execute", "table", "schema", "column",
    "query", "statistics", "count", "how many", "total", "cdos", "clfs",
    # Troubleshooting terms
    "failing", "failure", "error", "not working", "broken", "diagnose", "root cause",
    "ticket", "incident", "runbook", "remediation", "resolution",
]


def _is_opcenter_question(question: str) -> bool:
    """
    Quick heuristic check: does the question appear to be about Opcenter?
    Returns True if any Opcenter keyword is found in the question.
    Generic English phrases (what is, how does, why, etc.) are excluded
    to avoid matching non-Opcenter questions.
    """
    q_lower = question.lower()
    return any(kw in q_lower for kw in OPCENTER_KEYWORDS)


def run_agent_loop(
    user_question: str,
    config: Dict[str, Any] = None,
    mcp_client: Optional[MCPClient] = None,
    max_steps: int = 25,
    on_thinking: Optional[Callable] = None,
    on_tool_start: Optional[Callable] = None,
    on_tool_complete: Optional[Callable] = None,
    on_tool_call: Optional[Callable] = None,
    on_final: Optional[Callable] = None,
    on_stage: Optional[Callable] = None,
    on_step_detail: Optional[Callable] = None,
    agent_mode: AgentMode = "multi",
) -> Dict[str, Any]:
    """
    Run the agent tool loop with streaming callbacks.

    Args:
        user_question: The user's question
        config: Configuration dict (loads from config.yaml if None)
        mcp_client: MCP client instance (creates one if None)
        max_steps: Max steps for single-agent mode
        on_thinking: Callback(status) when LLM is thinking/deciding
        on_tool_start: Callback(tool_name, args) before tool executes
        on_tool_complete: Callback(tool_name, ok, result_summary) after tool completes
        on_tool_call: Callback for tool call events (legacy)
        on_final: Callback for final answer
        on_stage: Callback for stage completion (stage, event, step_detail)
        on_step_detail: Callback for detailed step info
        agent_mode: "single" for legacy single-agent, "multi" for LangGraph multi-agent

    Returns:
        Dict with answer, tool_calls, step_history, usage, metadata
    """
    # ============================================================================
    # PRE-FILTER: If the question is not related to Opcenter, answer directly
    # without going through the expensive LangGraph pipeline.
    # ============================================================================
    if not _is_opcenter_question(user_question):
        logger.info(f"Non-Opcenter question detected, answering directly: {user_question[:80]}...")
        direct_answer = (
            "I'm an Opcenter Assistant specialized in Opcenter MES (Manufacturing Execution System) "
            "troubleshooting, investigation, and statistics. Your question doesn't appear to be "
            "related to Opcenter. I can help with:\n"
            "• Opcenter CDO/CLF structure, fields, methods, and execution flow\n"
            "• Opcenter statistics and counts (CDOs, CLFs, tables, etc.)\n"
            "• Opcenter troubleshooting (transaction failures, error codes, root cause analysis)\n"
            "• Opcenter API information (TI_RackIn, TI_MoveIn, etc.)\n\n"
            "Please ask an Opcenter-related question, or rephrase your question to include "
            "Opcenter entities (Container, Rack, Carrier, CDO, CLF, etc.)."
        )

        # Invoke the final callback so the answer is displayed in the UI
        if on_final:
            try:
                on_final(direct_answer)
            except Exception as e:
                logger.warning(f"on_final callback failed: {e}")

        return {
            "answer": direct_answer,
            "tool_calls": [],
            "steps": 0,
            "step_history": [],
            "usage": {"model_calls": 0},
            "metadata": {
                "confidence": 0.0,
                "validation_errors": [],
                "stages": [],
                "intent": "non_opcenter",
                "mode": "direct_answer",
            },
        }

    config = config or load_config()
    pipeline_config = config.get("pipeline", {})
    use_pipeline = pipeline_config.get("enabled", True)
    fallback = pipeline_config.get("fallback_to_single_agent", True)

    # Reset circuit breaker at the start of each request
    try:
        from opcenter_mvp.llm import get_gateway
        get_gateway().reset_circuit_breaker()
    except Exception:
        pass

    # Resolve mode: default to single-agent (works better), only use multi for complex breakdowns
    effective_mode = "single"  # Single-agent is primary mode
    if agent_mode == "multi" and use_pipeline:
        # Check if question needs complex breakdown (router will determine this)
        # For now, only use multi if explicitly requested AND pipeline enabled
        effective_mode = "multi"
        logger.info("Using multi-agent mode (explicitly requested)")
    else:
        logger.info("Using single-agent mode (default - works better)")

    # Initialize MCP client if needed
    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()
    elif not mcp_client._session:
        mcp_client.start()

    # Generate thread_id for this conversation
    import threading
    thread_id = f"{pipeline_config.get('thread_id_prefix', 'opcenter_')}{threading.current_thread().ident}"

    if effective_mode == "multi":
        try:
            # Run LangGraph pipeline - handle event loop properly
            import asyncio
            try:
                loop = asyncio.get_running_loop()
                # Already in an event loop, run in executor
                import concurrent.futures
                with concurrent.futures.ThreadPoolExecutor() as executor:
                    future = executor.submit(asyncio.run, _run_graph_async(
                        user_question=user_question,
                        config=config,
                        mcp_client=mcp_client,
                        thread_id=thread_id,
                        on_tool_call=on_tool_call,
                        on_stage=on_stage,
                        on_final=on_final,
                        on_step_detail=on_step_detail,
                    ))
                    result = future.result()
            except RuntimeError:
                # No running loop, safe to use asyncio.run
                result = asyncio.run(_run_graph_async(
                    user_question=user_question,
                    config=config,
                    mcp_client=mcp_client,
                    thread_id=thread_id,
                    on_tool_call=on_tool_call,
                    on_stage=on_stage,
                    on_final=on_final,
                    on_step_detail=on_step_detail,
                ))
            return result
        except Exception as e:
            logger.error(f"LangGraph pipeline failed: {e}")
            # Do NOT silently fall back to single-agent - that produces
            # incomplete answers with no SQL execution. Return the error.
            return {
                "answer": f"Pipeline error: {e}. The investigation and query execution did not complete.",
                "tool_calls": [],
                "steps": 0,
                "step_history": [],
                "usage": {"model_calls": 0},
                "metadata": {
                    "confidence": 0.0,
                    "validation_errors": [str(e)],
                    "stages": [],
                    "intent": "error",
                    "mode": "error",
                },
            }

    # Single-agent (legacy) mode - use the streaming agent loop
    try:
        return run_agent_streaming(
            user_question,
            config=config,
            mcp_client=mcp_client,
            max_steps=max_steps,
            on_thinking=on_thinking,
            on_tool_start=on_tool_start,
            on_tool_complete=on_tool_complete,
            on_tool_call=on_tool_call,
            on_final=on_final,
        )
    except Exception as e:
        logger.error(f"Single-agent loop failed: {e}")
        return {
            "answer": f"Agent error: {e}.",
            "tool_calls": [],
            "steps": 0,
            "step_history": [],
            "usage": {"model_calls": 0},
            "metadata": {
                "confidence": 0.0,
                "validation_errors": [str(e)],
                "stages": [],
                "intent": "error",
                "mode": "error",
            },
        }

    # Reset circuit breaker at the start of each request
    try:
        from opcenter_mvp.llm import get_gateway
        get_gateway().reset_circuit_breaker()
    except Exception:
        pass

    # Initialize MCP client if needed
    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()
    elif not mcp_client._session:
        mcp_client.start()

    logger.info("Using single-agent mode")

    # Single-agent mode - use the streaming agent loop
    try:
        return run_agent_streaming(
            user_question,
            config=config,
            mcp_client=mcp_client,
            max_steps=max_steps,
            on_thinking=on_thinking,
            on_tool_start=on_tool_start,
            on_tool_complete=on_tool_complete,
            on_tool_call=on_tool_call,
            on_final=on_final,
        )
    except Exception as e:
        logger.error(f"Single-agent loop failed: {e}")
        return {
            "answer": f"Agent error: {e}.",
            "tool_calls": [],
            "steps": 0,
            "step_history": [],
            "usage": {"model_calls": 0},
            "metadata": {
                "confidence": 0.0,
                "validation_errors": [str(e)],
                "stages": [],
                "intent": "error",
                "mode": "error",
            },
        }


# Backward compatibility exports
__all__ = ["run_agent_loop", "run_agent_streaming", "AgentMode"]
