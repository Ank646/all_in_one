import json
import logging
from typing import Dict, Any, List, Optional
from datetime import datetime

from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.state import (
    AgentState, add_stage, EvidenceItem, NodeStatus
)
from opcenter_mvp.telemetry import get_tracer
from opcenter_mvp.query_pipeline_llm import run_query_pipeline
import time

logger = logging.getLogger(__name__)


def _looks_like_live_data_question(question: str) -> bool:
    """Heuristic: does the question ask for live instance data (not just metadata)?

    Live data questions ask about specific instances in the Opcenter runtime database
    (containers, lots, racks, carriers with specific IDs or relationships).

    Metadata questions ask about structure (CDO fields, CLF code, schema definitions).
    """
    q_lower = question.lower()

    # Strong indicators of live instance data queries
    live_indicators = [
        "which container", "which rack", "which lot", "which carrier",
        "find which", "in which", "located in", "belongs to", "assigned to",
        "where is", "containers in", "racks with", "how many containers", "which containers",
        "container id", "lot id", "rack id", "carrier id",
        "show containers", "show racks", "show lots", "show carriers",
        "list containers", "list racks", "list lots", "list carriers",
    ]

    # Explicitly EXCLUDE metadata patterns
    metadata_patterns = [
        "what is", "what are", "show me", "show all", "list all", "find all",
        "fields of", "field of", "structure of", "schema of", "definition of",
        "cdo", "clf", "method", "event", "trigger", "function",
        "inherited", "include inherited", "all fields", "every field",
        "metadata", "describe", "explain", "how does", "why does",
    ]

    # If it matches a metadata pattern, it's NOT a live data question
    if any(p in q_lower for p in metadata_patterns):
        return False

    # Only trigger on strong live data indicators
    return any(p in q_lower for p in live_indicators)


def query_writer_node(state: AgentState, mcp_client: MCPClient, config: Dict[str, Any] = None) -> Dict[str, Any]:
    """
    Generate a SQL query using the 7-step query pipeline (same as single-agent).
    If the question doesn't need live data, skip SQL generation.
    """
    tracer = get_tracer()
    question = state["user_question"]
    config = config or {}

    # Determine if this question needs live data
    needs_live = _looks_like_live_data_question(question)

    if not needs_live:
        return {
            "needs_live_query": False,
            "generated_sql": None,
            "stages_executed": ["query_writer_skipped"],
            "model_calls": 0,
        }

    logger.info(f"Query Writer: Running 7-step pipeline for: {question}")

    # Run the 7-step query pipeline
    start_time = time.time()
    pipeline_result = run_query_pipeline(question, mcp_client, config)
    latency_ms = (time.time() - start_time) * 1000

    # Extract results
    intent = pipeline_result.get("intent", {})
    anchor_table = pipeline_result.get("anchor_table", {})
    relationships = pipeline_result.get("relationships", [])
    reference_queries = pipeline_result.get("reference_queries", [])
    built_query = pipeline_result.get("built_query", {})
    validation = pipeline_result.get("validation", {})

    sql = built_query.get("sql")
    parameters = built_query.get("parameters", [])
    dialect = built_query.get("dialect", "Generic")
    test_passed = validation.get("test_passed", False)
    test_message = validation.get("test_message", "")
    test_row_count = validation.get("test_row_count", 0)

    if not sql:
        logger.warning("Query Writer: Pipeline did not generate SQL")
        return {
            "needs_live_query": True,
            "generated_sql": None,
            "stages_executed": ["query_writer_no_sql"],
            "model_calls": 0,
        }

    logger.info(f"Query Writer: Pipeline generated SQL (test_passed={test_passed}, rows={test_row_count})")

    # Store the SQL for query_execution_node to find
    evidence_item = EvidenceItem(
        id=f"E{len(state.get('evidence_ledger', [])) + 1}",
        tool="query_writer",
        args={"question": question},
        result={
            "summary": f"Generated SQL query via 7-step pipeline for: {question[:100]}",
            "sql": sql,
            "type": "generated_sql",
            "intent": intent,
            "anchor_table": anchor_table.get("name"),
            "relationships_count": len(relationships),
            "reference_queries": reference_queries,
            "parameters": parameters,
            "dialect": dialect,
            "validation": validation,
        },
        status=NodeStatus.OK,
        timestamp=datetime.now().isoformat(),
    )

    return {
        "needs_live_query": True,
        "generated_sql": sql,
        "evidence_ledger": [evidence_item],
        "model_calls": 1,
        "stages_executed": ["query_writer"],
        "query_pipeline_result": pipeline_result,  # Pass full result for downstream nodes
    }


def route_after_query_writer(state: AgentState) -> str:
    """After query writing, go to synthesis."""
    return "synthesis"