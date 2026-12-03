import json
import logging
import re
from typing import Dict, Any, List, Optional, Tuple
from datetime import datetime

from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.state import (
    AgentState, ToolCallRecord, add_stage, EvidenceItem, NodeStatus
)
from opcenter_mvp.agents.policies.tool_access import is_tool_allowed
from opcenter_mvp.agents.nodes._safe_format import safe_format
from opcenter_mvp.telemetry import get_tracer, trace_llm_call, trace_tool_call
from opcenter_mvp.config import load_config
import time


MAX_QUERY_EXECUTION_ITERATIONS = 3


QUERY_EXTRACTION_PROMPT = """
You are a SQL Query Extractor. Extract the SQL query from the synthesis answer.

Answer:
{answer}

If the answer contains a SQL query in a code block (```sql ... ```) or inline, extract ONLY the SQL statement.
If there are multiple SQL queries, extract the main/last one.
If no SQL query is found, respond with {"sql": null, "reasoning": "no sql found"}.

Respond with JSON:
{
  "sql": "SELECT ...",
  "reasoning": "Why this SQL was selected"
}
"""

QUERY_CORRECTION_PROMPT = """
You are a SQL Query Correction Specialist. The previous SQL query failed.
Use the error message and context to generate a corrected query.

Original Question: {question}

Previous SQL:
{previous_sql}

Error Message:
{error}

Error Context:
{error_context}

Available Tables and Columns (from investigation):
{schema_context}

Rules:
1. Generate a corrected SQL query that addresses the error
2. Only use tables and columns that exist in the schema context
3. Use proper SQL syntax for the target database
4. If the error is about a missing column, try alternative column names
5. If the error is about a missing table, use the correct table name from schema
6. Keep the query simple and focused on answering the original question

Respond with JSON:
{
  "sql": "SELECT ...",
  "reasoning": "What was wrong and how this fixes it"
}
"""

QUERY_VALIDATION_PROMPT = """
You are a SQL Query Result Validator. Check if the query results answer the user's question.

Original Question: {question}

SQL Query:
{sql}

Query Results:
{results}

Row Count: {row_count}

Determine:
1. Does the result contain data that answers the question?
2. Is the data complete or empty?
3. Are there any data quality issues?

Respond with JSON:
{
  "answers_question": true/false,
  "result_summary": "Brief summary of what the results show",
  "data_quality_issues": ["any issues"],
  "needs_refinement": true/false
}
"""


def _extract_sql_from_answer(answer: str) -> Optional[str]:
    """Extract SQL query from synthesis answer text."""
    # Try to find SQL in code blocks
    sql_pattern = r'```(?:sql)?\s*\n(.*?)\n```'
    matches = re.findall(sql_pattern, answer, re.DOTALL | re.IGNORECASE)
    if matches:
        return matches[-1].strip()

    # Try to find inline SQL after "SQL:" or "Query:"
    inline_pattern = r'(?:SQL|Query):\s*(SELECT\s+.*?)(?:\n|$|\.)'
    matches = re.findall(inline_pattern, answer, re.DOTALL | re.IGNORECASE)
    if matches:
        return matches[-1].strip()

    # Try to find any SELECT statement
    select_pattern = r'(SELECT\s+.*?(?:FROM\s+\w+.*?))(?:\n|$|\.|;)'
    matches = re.findall(select_pattern, answer, re.DOTALL | re.IGNORECASE)
    if matches:
        return matches[-1].strip()

    return None


def _format_schema_context(state: AgentState) -> str:
    """Format investigation findings as schema context for query correction."""
    evidence = state.get("evidence_ledger", [])
    schema_info = []

    for ev in evidence:
        # EvidenceItem is a pydantic model; convert to dict
        if hasattr(ev, 'model_dump'):
            ev_dict = ev.model_dump()
        elif isinstance(ev, dict):
            ev_dict = ev
        else:
            continue

        tool = ev_dict.get("tool", "")
        data = ev_dict.get("result", {})

        if tool in ("get_table_schema", "get_field_to_column_mapping", "get_cdo_to_table_mapping"):
            if isinstance(data, dict):
                schema_info.append(f"[{tool}] {json.dumps(data, indent=2)[:500]}")
            elif isinstance(data, str):
                schema_info.append(f"[{tool}] {data[:500]}")

    if not schema_info:
        return "No schema context available from investigation."

    return "\n".join(schema_info)


def _execute_query(mcp_client: MCPClient, sql: str, question: str = "", config: dict = None) -> Tuple[bool, Any, str]:
    """Execute a SQL query via available query tools."""
    # Try query_advanced first (system query), then query_adhoc (ad-hoc SQL)
    if is_tool_allowed("investigation", "query_advanced"):
        result = mcp_client.call_tool("query_advanced", {
            "query_name": sql,
            "query_type": "user",
            "parameters_json": "[]",
            "dry_run": False
        })
        if result.ok:
            return True, result.data, ""
        # If query_advanced fails, try query_adhoc
        if "not found" in str(result.error).lower() or "invalid" in str(result.error).lower():
            pass  # Fall through to query_adhoc
        else:
            return False, None, result.error

    if is_tool_allowed("investigation", "query_adhoc"):
        result = mcp_client.call_tool("query_adhoc", {
            "query_text": sql,
            "parameters_json": None,
            "max_rows": 100,
            "dry_run": False
        })
        if result.ok:
            return True, result.data, ""
        # query_adhoc failed - try approved catalog fallback
        catalog_result = _try_approved_catalog(question, config, mcp_client)
        if catalog_result[0]:
            return catalog_result
        return False, None, result.error

    # query_adhoc not allowed - try approved catalog fallback
    catalog_result = _try_approved_catalog(question, config, mcp_client)
    if catalog_result[0]:
        return catalog_result

    return False, None, "No query execution tool available (query_advanced or query_adhoc)"


def _try_approved_catalog(question: str, config: dict, mcp_client: MCPClient) -> Tuple[bool, Any, str]:
    """Try to match the question to an approved catalog query and run it."""
    try:
        from opcenter_mvp.queries import run_stats_query
        result = run_stats_query(question, config, mcp_client)
        if result.get("error"):
            return False, None, result["error"]
        # Convert catalog result to the same format as query_adhoc
        data = {
            "columns": result.get("columns", []),
            "rows": result.get("rows", []),
            "row_count": result.get("row_count", 0),
            "query_id": result.get("query_id", ""),
        }
        return True, data, ""
    except Exception as e:
        return False, None, f"Approved catalog fallback failed: {e}"


# ============================================================================
# Node: Query Execution & Validation
# ============================================================================

def query_execution_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Execute the SQL query from synthesis answer.
    If it fails, capture error for retry. If it succeeds, go to validation.
    """
    tracer = get_tracer()
    answer = state.get("answer", "")
    question = state.get("user_question", "")

    # Load config for approved catalog fallback
    try:
        config = load_config()
    except Exception:
        config = {}

    # Initialize query execution state
    max_iterations = state.get("query_execution_max_iterations") or MAX_QUERY_EXECUTION_ITERATIONS
    current_iteration = state.get("query_execution_iterations", 0)

    evidence_delta = []
    tool_ledger_delta = []
    model_calls = 0
    evidence_ledger_delta = []

    # Extract SQL: first from state.generated_sql (set by query_writer), then from answer
    sql = state.get("generated_sql") or _extract_sql_from_answer(answer)

    if not sql:
        # No SQL query generated - skip query execution entirely.
        # Signal to route directly to validation without a query result section.
        return {
            "query_execution_success": False,
            "query_execution_skipped": True,  # no SQL was generated
            "query_execution_stop_reason": "No SQL query found in synthesis answer",
            "query_last_error": "No SQL query found",
            "stages_executed": [],  # no stage - nothing executed
        }

    # Store the SQL
    state["query_last_sql"] = sql

    # Add SQL as evidence
    eid = f"E{len(state.get('evidence_ledger', [])) + len(evidence_ledger_delta) + 1}"
    ev_item = EvidenceItem(
        id=eid,
        tool="query_adhoc",
        args={"query_text": sql},
        result={"summary": f"Extracted SQL query: {sql[:200]}", "sql": sql, "type": "extracted_sql"},
        status=NodeStatus.OK,
        timestamp=datetime.now().isoformat(),
    )
    evidence_ledger_delta.append(ev_item)

    # Execute the query (with approved catalog fallback if query_adhoc is blocked)
    start_time = time.time()
    ok, data, error = _execute_query(mcp_client, sql, question=question, config=config)
    tool_latency_ms = (time.time() - start_time) * 1000

    record = ToolCallRecord(
        step=state.get("tool_calls", 0) + len(tool_ledger_delta) + 1,
        tool="query_adhoc",
        args={"query_text": sql},
        result={"ok": ok, "data": data, "error": error, "truncated": False},
        ok=ok,
        specialist="query_execution"
    )
    tool_ledger_delta.append(record)

    # Trace tool call
    trace_tool_call(
        node_name="query_execution",
        tool_name="query_adhoc",
        args={"query_text": sql},
        result=data if ok else None,
        latency_ms=tool_latency_ms,
        ok=ok,
        error=error if not ok else "",
        truncated=False,
        from_cache=False,
    )

    if ok and data:
        # Query succeeded
        state["query_execution_result"] = data
        state["query_execution_success"] = True
        state["query_last_error"] = None

        eid = f"E{len(state.get('evidence_ledger', [])) + len(evidence_ledger_delta) + 1}"
        row_count = len(data) if isinstance(data, list) else 1
        ev_item = EvidenceItem(
            id=eid,
            tool="query_adhoc",
            args={"query_text": sql},
            result={"summary": f"Query executed successfully, returned {row_count} result(s)", "sql": sql, "result": data, "row_count": row_count, "type": "query_success"},
            status=NodeStatus.OK,
            timestamp=datetime.now().isoformat(),
        )
        evidence_ledger_delta.append(ev_item)

        return {
            "query_execution_result": data,
            "query_execution_success": True,
            "query_last_error": None,
            "evidence_ledger": evidence_ledger_delta,
            "tool_ledger": tool_ledger_delta,
            "model_calls": model_calls,
            "stages_executed": ["query_execution_success"],
            "query_execution_all_done": True,
        }
    else:
        # Query failed - capture error for retry
        state["query_last_error"] = error
        state["query_execution_success"] = False

        eid = f"E{len(state.get('evidence_ledger', [])) + len(evidence_ledger_delta) + 1}"
        ev_item = EvidenceItem(
            id=eid,
            tool="query_adhoc",
            args={"query_text": sql},
            result={"summary": f"Query failed: {error}", "sql": sql, "error": error, "type": "query_error"},
            status=NodeStatus.TOOL_ERROR,
            timestamp=datetime.now().isoformat(),
        )
        evidence_ledger_delta.append(ev_item)

        # Check if we should retry
        current_iteration += 1
        if current_iteration >= max_iterations:
            state["query_execution_stop_reason"] = f"Max query execution iterations ({max_iterations}) reached"
            return {
                "query_execution_success": False,
                "query_last_error": error,
                "query_execution_stop_reason": state["query_execution_stop_reason"],
                "evidence_ledger": evidence_ledger_delta,
                "tool_ledger": tool_ledger_delta,
                "model_calls": model_calls,
                "stages_executed": ["query_execution_failed_max"],
                "query_execution_iterations": current_iteration,
            }

        return {
            "query_execution_success": False,
            "query_last_error": error,
            "query_last_sql": sql,
            "evidence_ledger": evidence_ledger_delta,
            "tool_ledger": tool_ledger_delta,
            "model_calls": model_calls,
            "stages_executed": ["query_execution_failed"],
            "query_execution_iterations": current_iteration,
            "query_execution_needs_retry": True,
        }


# ============================================================================
# Node: Query Correction (feeds error back to synthesis for corrected query)
# ============================================================================

def query_correction_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Generate a corrected SQL query based on the error from the previous attempt.
    Updates the answer with the corrected query for re-execution.
    """
    tracer = get_tracer()
    question = state.get("user_question", "")
    previous_sql = state.get("query_last_sql", "")
    error = state.get("query_last_error", "")

    # Build schema context from investigation evidence
    schema_context = _format_schema_context(state)

    # Build error context from evidence
    error_context = ""
    evidence = state.get("evidence_ledger", [])
    for ev in evidence:
        if hasattr(ev, 'model_dump'):
            ev_dict = ev.model_dump()
        elif isinstance(ev, dict):
            ev_dict = ev
        else:
            continue

        finding = ev_dict.get("result", {})
        if isinstance(finding, dict) and finding.get("type") == "query_error":
            error_context = f"SQL: {finding.get('sql', '')}\nError: {finding.get('error', '')}"
            break

    # Call LLM to generate corrected query
    start_time = time.time()
    correction_result = call_llm(
        messages=[
            {"role": "system", "content": "You are a SQL Query Correction Specialist. Generate corrected SQL queries based on error messages and schema context. Respond with JSON only."},
            {"role": "user", "content": safe_format(QUERY_CORRECTION_PROMPT,
                question=question,
                previous_sql=previous_sql or "N/A",
                error=error or "Unknown error",
                error_context=error_context or "No additional context",
                schema_context=schema_context
            )}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1500,
    )
    latency_ms = (time.time() - start_time) * 1000
    model_calls = 1

    trace_llm_call(
        node_name="query_correction",
        model=correction_result.model if hasattr(correction_result, 'model') else "unknown",
        usage=correction_result.usage if hasattr(correction_result, 'usage') else None,
        latency_ms=latency_ms,
        temperature=0.0,
        reasoning="off",
        max_tokens=1500,
    )

    try:
        correction = json.loads(correction_result.content)
        corrected_sql = correction.get("sql", "")
        reasoning = correction.get("reasoning", "")

        if not corrected_sql:
            return {
                "query_execution_success": False,
                "query_execution_stop_reason": "Failed to generate corrected SQL",
                "stages_executed": ["query_correction_failed"],
            }

        # Update the answer with corrected query
        corrected_answer = f"""## Corrected SQL Query

Reasoning: {reasoning}

```sql
{corrected_sql}
```

This query was corrected based on the previous execution error: {error}

Please execute this corrected query."""

        # Update the SQL in state
        state["query_last_sql"] = corrected_sql
        state["query_last_error"] = None  # Clear error, will be re-evaluated

        evidence_delta = [{
            "source": "query_correction",
            "finding": {
                "summary": f"Generated corrected SQL: {corrected_sql[:200]}",
                "sql": corrected_sql,
                "reasoning": reasoning,
                "previous_error": error,
                "type": "corrected_sql"
            },
            "confidence": 0.8,
            "timestamp": datetime.now().isoformat()
        }]

        return {
            "answer": corrected_answer,
            "query_last_sql": corrected_sql,
            "query_last_error": None,
            "evidence": evidence_delta,
            "model_calls": model_calls,
            "stages_executed": ["query_correction"],
            "query_execution_needs_retry": False,  # Will be set by execution node
        }

    except json.JSONDecodeError:
        return {
            "query_execution_success": False,
            "query_execution_stop_reason": "Failed to parse corrected SQL response",
            "stages_executed": ["query_correction_parse_error"],
        }


# ============================================================================
# Conditional Edge Functions
# ============================================================================

def route_after_query_execution(state: AgentState) -> str:
    """
    After query execution:
    - if skipped (no SQL) → validation directly (no query section)
    - if success → query_result_merge (to incorporate results into answer)
    - if failure and needs retry → query_correction
    - if failure and max iterations → query_result_merge (to show error)
    """
    # No SQL generated → skip query section entirely
    if state.get("query_execution_skipped") or not state.get("generated_sql"):
        return "validation"

    if state.get("query_execution_all_done") or state.get("query_execution_success"):
        return "query_result_merge"

    if state.get("query_execution_needs_retry"):
        return "query_correction"

    # Max iterations reached or other failure
    return "query_result_merge"


def route_after_query_correction(state: AgentState) -> str:
    """After query correction, go back to query execution."""
    return "query_execution"