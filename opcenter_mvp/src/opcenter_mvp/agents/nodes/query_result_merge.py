
import json
import logging
from typing import Dict, Any, List, Optional
from datetime import datetime

from opcenter_mvp.agents.state import (
    AgentState, add_stage, EvidenceItem, NodeStatus
)


def _format_query_results(result_data: Any, row_count: int) -> str:
    """Format query results into a readable table."""
    if not result_data:
        return "No results returned."

    rows = result_data
    if isinstance(result_data, dict):
        # Handle wrapped response format: {"data": [...], "row_count": N, ...}
        rows = result_data.get("data", [])
        if rows is None:
            rows = []

    if not rows or not isinstance(rows, list):
        return "No results returned."

    if len(rows) == 0:
        return "Query executed successfully but returned 0 rows."

    # Build a markdown table
    first_row = rows[0]
    if isinstance(first_row, dict):
        columns = list(first_row.keys())
        lines = []
        # Header
        lines.append("| " + " | ".join(columns) + " |")
        lines.append("| " + " | ".join(["---"] * len(columns)) + " |")
        # Rows (limit to 20 for readability)
        for row in rows[:20]:
            values = [str(row.get(col, "")) for col in columns]
            lines.append("| " + " | ".join(values) + " |")

        if len(rows) > 20:
            lines.append(f"\n*({len(rows) - 20} more rows not shown)*")

        return "\n".join(lines)
    else:
        # Simple list of values
        return "\n".join([f"- {row}" for row in rows[:20]])


def query_result_merge_node(state: AgentState, mcp_client=None) -> Dict[str, Any]:
    """
    Merge query execution results into the answer.
    Runs after query_execution, before validation.
    """
    answer = state.get("answer", "")
    question = state.get("user_question", "")
    query_result = state.get("query_execution_result")
    query_success = state.get("query_execution_success", False)
    query_error = state.get("query_last_error")
    query_sql = state.get("query_last_sql", "")
    stop_reason = state.get("query_execution_stop_reason")

    from opcenter_mvp.agents.state import EvidenceItem, NodeStatus

    evidence_delta = []
    evidence_ledger_delta = []

    # If query execution was skipped (no SQL generated), don't add any section
    if state.get("query_execution_skipped"):
        return {
            "answer": answer,
            "stages_executed": [],  # no stage - nothing to merge
            "model_calls": 0,
        }

    if query_success and query_result:
        # Format results into the answer
        results_text = _format_query_results(
            query_result,
            query_result.get("row_count", 0) if isinstance(query_result, dict) else 0
        )

        # Get row count
        row_count = 0
        if isinstance(query_result, dict):
            row_count = query_result.get("row_count", 0)
            if row_count == 0 and "data" in query_result:
                data = query_result.get("data", [])
                row_count = len(data) if isinstance(data, list) else 0

        # Append results to the answer
        results_section = f"\n\n## Query Results\n\n**Rows returned:** {row_count}\n\n{results_text}\n"

        # Append to existing answer
        updated_answer = answer.rstrip() + results_section

        eid = f"E{len(state.get('evidence_ledger', [])) + len(evidence_ledger_delta) + 1}"
        ev_item = EvidenceItem(
            id=eid,
            tool="query_result_merge",
            args={"sql": query_sql},
            result={"summary": f"Query executed successfully, {row_count} row(s) returned", "sql": query_sql, "row_count": row_count, "type": "query_result_merged"},
            status=NodeStatus.OK,
            timestamp=datetime.now().isoformat(),
        )
        evidence_ledger_delta.append(ev_item)

        return {
            "answer": updated_answer,
            "evidence_ledger": evidence_ledger_delta,
            "stages_executed": ["query_result_merge_success"],
            "model_calls": 0,
        }

    elif not query_success and query_error:
        # Query failed - include error info
        error_section = f"\n\n## Query Execution\n\n**Status:** Failed\n**Error:** {query_error}\n"
        if stop_reason:
            error_section += f"**Reason:** {stop_reason}\n"

        updated_answer = answer.rstrip() + error_section

        eid = f"E{len(state.get('evidence_ledger', [])) + len(evidence_ledger_delta) + 1}"
        ev_item = EvidenceItem(
            id=eid,
            tool="query_result_merge",
            args={"sql": query_sql},
            result={"summary": f"Query execution failed: {query_error}", "sql": query_sql, "error": query_error, "type": "query_result_error"},
            status=NodeStatus.TOOL_ERROR,
            timestamp=datetime.now().isoformat(),
        )
        evidence_ledger_delta.append(ev_item)

        return {
            "answer": updated_answer,
            "evidence_ledger": evidence_ledger_delta,
            "stages_executed": ["query_result_merge_failed"],
            "model_calls": 0,
        }

    else:
        # No query was executed (no SQL generated) - don't add any section
        return {
            "answer": answer,
            "stages_executed": [],  # No stage added - query execution was skipped
            "model_calls": 0,
        }


def route_after_query_result_merge(state: AgentState) -> str:
    """After merging results, go to validation."""
    return "validation"
