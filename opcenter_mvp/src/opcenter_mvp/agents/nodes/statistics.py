
import json
from typing import Dict, Any, List
from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.queries import run_stats_query
from opcenter_mvp.agents.state import (
    AgentState, SpecialistResult, Finding, EvidenceItem, NodeStatus, add_evidence
)
from opcenter_mvp.telemetry import get_tracer, trace_tool_call
from datetime import datetime
import time


STATISTICS_SYSTEM_PROMPT = """
You are an Opcenter Statistics Specialist. Your job is to answer statistical questions using ONLY approved queries from the catalog.

RULES:
1. You can ONLY use the run_stats_query tool - this matches questions to approved SQL queries
2. NEVER write raw SQL or use query_adhoc
3. If no approved query matches, say so and suggest what approved queries ARE available
4. The run_stats_query tool handles fuzzy matching, parameter extraction, and execution
5. Always cite which approved query was used

Available query categories:
- CDO counts (total, abstract, by table)
- CLF counts (total, by type, by function usage)
- Field counts (total, by CDO)
- Table counts (total, by category)
- Query counts
- Recent changes
- Largest CDOs by field count

When you have the answer, provide:
- The statistical result (numbers, counts)
- Which approved query was used
- Parameters extracted
- Confidence level
"""


def statistics_node(state: AgentState, mcp_client: MCPClient, config: Dict[str, Any]) -> Dict[str, Any]:
    """
    Execute statistics tasks using approved query catalog.
    Only processes sub-questions assigned to the statistics specialist.
    Returns only delta updates for proper state merging.
    """
    question = state["user_question"]

    # Get sub-questions assigned to statistics specialist
    specialist_assignments = state.get("specialist_assignments", {})
    assigned_sub_questions = specialist_assignments.get("statistics", [])

    # If no specific assignments, use all sub_questions or the main question
    if not assigned_sub_questions:
        sub_questions = state.get("sub_questions")
        if not sub_questions:
            sub_questions = [question]
    else:
        sub_questions = assigned_sub_questions

    all_findings: List[Finding] = []
    all_tool_calls: List[EvidenceItem] = []
    total_model_calls = 0

    for sub_q in sub_questions:
        # Use the existing run_stats_query function
        start_time = time.time()
        stats_result = run_stats_query(sub_q, config, mcp_client)
        tool_latency_ms = (time.time() - start_time) * 1000

        # Record in evidence ledger
        eid = add_evidence(
            state,
            "run_stats_query",
            {"question": sub_q},
            {"ok": not stats_result.get("error"), "data": stats_result if not stats_result.get("error") else None,
             "error": stats_result.get("error"), "truncated": False},
            NodeStatus.OK if not stats_result.get("error") else NodeStatus.TOOL_ERROR,
        )

        # Trace tool call
        trace_tool_call(
            node_name="statistics",
            tool_name="run_stats_query",
            args={"question": sub_q},
            result=stats_result if not stats_result.get("error") else None,
            latency_ms=tool_latency_ms,
            ok=not stats_result.get("error"),
            error=stats_result.get("error", ""),
            truncated=False,
            from_cache=False,
        )

        # Extract findings
        if stats_result.get("error"):
            claim = f"Statistics query failed: {stats_result['error']}"
            all_findings.append(Finding(claim=claim, evidence_ids=[eid]))
            all_tool_calls.append(EvidenceItem(
                id=eid, tool="run_stats_query", args={"question": sub_q},
                result={"ok": False, "error": stats_result.get("error")},
                status=NodeStatus.TOOL_ERROR, timestamp=datetime.now().isoformat()
            ))
        else:
            # Format the actual result value for the summary
            rows = stats_result.get("rows", [])
            if rows and len(rows) > 0:
                # For single row with single column, show the value
                if len(rows) == 1 and len(rows[0]) == 1:
                    col_name = list(rows[0].keys())[0]
                    value = rows[0][col_name]
                    value_str = f" = {value}"
                else:
                    value_str = f" ({stats_result['row_count']} rows)"
            else:
                value_str = ""
            claim = f"Query {stats_result['query_id']}{value_str}"
            all_findings.append(Finding(claim=claim, evidence_ids=[eid]))
            all_tool_calls.append(EvidenceItem(
                id=eid, tool="run_stats_query", args={"question": sub_q},
                result={"ok": True, "data": stats_result},
                status=NodeStatus.OK, timestamp=datetime.now().isoformat()
            ))

    # Create specialist result
    result = SpecialistResult(
        specialist="statistics",
        status=NodeStatus.OK if all_findings and not any(f.claim.startswith("failed") for f in all_findings) else NodeStatus.NO_EVIDENCE,
        findings=all_findings,
        tool_calls=all_tool_calls,
    )

    # Evidence delta
    evidence_delta = []
    for finding in all_findings:
        finding_dict = finding.model_dump()
        finding_dict["tool"] = "run_stats_query"
        evidence_delta.append({
            "source": "statistics",
            "finding": finding_dict,
            "confidence": 1.0,
            "timestamp": datetime.now().isoformat()
        })

    # Tool ledger delta
    tool_ledger_delta = []
    for i, tc in enumerate(all_tool_calls):
        tool_ledger_delta.append({
            "step": i + 1,
            "tool": tc.tool,
            "args": tc.args,
            "result": tc.result,
            "ok": tc.status == NodeStatus.OK,
            "specialist": "statistics",
            "timestamp": tc.timestamp,
        })

    # Return only new evidence items (LangGraph concatenates via Annotated)
    return {
        "statistics_result": result,
        "evidence_ledger": all_tool_calls,
        "tool_ledger": tool_ledger_delta,
        "model_calls": total_model_calls,
        "stages_executed": ["statistics"],
    }


def _calculate_confidence(findings: List[Dict]) -> float:
    """Calculate confidence based on successful queries."""
    if not findings:
        return 0.0

    successful = sum(1 for f in findings if f.get("type") == "statistics_result")
    return min(0.3 + (successful / len(findings)) * 0.7, 1.0)