"""
Investigation Specialist Node: CDO, CLF, fields, methods, execution flow, live data.

Uses LLM-driven tool selection - the LLM decides what tools to call based on the question.
No hardcoded recipes - just gives the LLM the tools and lets it reason.
"""
import json
import logging
from datetime import datetime
from typing import Dict, Any, List, Optional
from opcenter_mvp.llm import call_llm

logger = logging.getLogger(__name__)
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.state import (
    AgentState, SpecialistResult, Finding, EvidenceItem, NodeStatus, add_stage
)
from opcenter_mvp.agents.policies.tool_access import filter_tools_for_specialist
from opcenter_mvp.telemetry import get_tracer, trace_tool_call
import time


def _build_tool_descriptions(mcp_client: MCPClient, specialist: str = "investigation") -> str:
    """Get available tools and build concise descriptions for the LLM."""
    all_tools = mcp_client.list_tools()
    allowed_tools = filter_tools_for_specialist(all_tools, specialist)

    tool_descs = []
    for tool in allowed_tools:
        name = tool["name"]
        desc = tool.get("description", "")
        # Truncate long descriptions
        if len(desc) > 200:
            desc = desc[:200] + "..."
        # Get required params only
        params = tool.get("parameters", {})
        props = params.get("properties", {})
        required = params.get("required", [])
        param_summary = {k: {"type": v.get("type"), "required": k in required} for k, v in props.items()}
        tool_descs.append(f"- {name}: {desc}\n  Params: {json.dumps(param_summary)}")

    return "\n".join(tool_descs)


INVESTIGATION_PROMPT = """You are an Opcenter Investigation Specialist. Answer the question by calling tools.

Tools: {tool_descriptions}

Question: {question}
Entities: {entities}
Sub-questions: {sub_questions}

Return JSON:
{{
  "tool_calls": [{{"tool": "name", "args": {{...}}, "reasoning": "why"}}],
  "final_answer": "answer citing evidence",
  "confidence": "high|medium|low"
}}

Guidelines:
- what is X: get_cdo, get_clf, search_cdos, search_clfs
- how many X: run_stats_query, get_statistics
- live data (which container in rack): get_cdo_to_table_mapping, search_tables, get_table_schema, get_field_to_column_mapping
- fields/methods: get_cdo_fields, get_cdo_methods
- execution flow: get_clf_execution_flow, find_clf_triggers
- **THOROUGH SEARCH**: Always search with multiple case patterns! If user mentions an entity like "rack", search `%Rack%`, `%RACK%`, `%rack%`. If "ti_rack", search `%ti_rack%`, `%TI_Rack%`, `%TiRack%`, `%TI_RACK%`. Use `search_tables` and `search_cdos` with wildcards covering all case variations.
- **COLUMN SEARCH**: For relationship questions, also check `get_field_to_column_mapping` on relevant CDOs and `get_table_schema` to find column names matching the entity
- Use search_* with wildcards if exact fails
- Max 3 tool calls
"""


def investigation_node(state: AgentState, mcp_client: MCPClient, config: Dict[str, Any] = None) -> Dict[str, Any]:
    """Execute investigation with LLM-driven tool selection."""
    start = time.time()
    question = state["user_question"]
    entities_state = state.get("entities", {})
    sub_questions = state.get("sub_questions", [])

    # Get allowed tools for investigation
    all_tools = mcp_client.list_tools()
    allowed_tools = filter_tools_for_specialist(all_tools, "investigation")
    allowed_tool_names = {t["name"] for t in allowed_tools}

    # Build tool descriptions for LLM
    tool_descriptions = _build_tool_descriptions(mcp_client, "investigation")

    # Format entities for prompt
    entities_summary = {}
    for etype, refs in entities_state.items():
        entities_summary[etype] = [getattr(r, 'name', str(r)) for r in refs]

    # Single LLM call to plan ALL tool calls at once
    messages = [
        {"role": "system", "content": "You are an Opcenter Investigation Specialist. Respond ONLY with the JSON format specified."},
        {"role": "user", "content": INVESTIGATION_PROMPT.format(
            tool_descriptions=tool_descriptions,
            question=question,
            entities=json.dumps(entities_summary),
            sub_questions=json.dumps(sub_questions) if sub_questions else "none"
        )}
    ]

    findings: List[Finding] = []
    evidence_ids_used: List[str] = []
    tool_results: List[EvidenceItem] = []
    status = NodeStatus.OK

    # Call LLM once to plan all tools
    llm_result = call_llm(
        messages=messages,
        temperature=0.0,
        max_tokens=3000,
    )

    # Parse response
    try:
        content = llm_result.content.strip()
        if content.startswith("```"):
            content = content.split("```")[1]
            if content.startswith("json"):
                content = content[4:]
            content = content.strip()
        response = json.loads(content)
    except (json.JSONDecodeError, IndexError) as e:
        response = {"tool_calls": [], "final_answer": "", "confidence": "low"}

    tool_calls = response.get("tool_calls", [])
    final_answer = response.get("final_answer", "")
    confidence = response.get("confidence", "low")

    # Execute ALL planned tool calls
    called_tools = set()
    for tc in tool_calls:
        tool_name = tc.get("tool")
        args = tc.get("args", {})

        if not tool_name or tool_name not in allowed_tool_names:
            continue

        # Avoid exact duplicate calls
        call_key = f"{tool_name}:{json.dumps(args, sort_keys=True)}"
        if call_key in called_tools:
            continue
        called_tools.add(call_key)

        tracer = get_tracer()
        t_start = time.time()
        tool_result = mcp_client.call_tool(tool_name, args)
        t_latency = (time.time() - t_start) * 1000

        trace_tool_call(
            node_name="investigation",
            tool_name=tool_name,
            args=args,
            result=tool_result.data if tool_result.ok else None,
            latency_ms=t_latency,
            ok=tool_result.ok,
            error=tool_result.error if not tool_result.ok else "",
            truncated=tool_result.truncated,
            from_cache=False,
        )

        eid = f"E{len(state.get('evidence_ledger', [])) + len(tool_results) + 1}"
        evidence_ids_used.append(eid)

        result_data = tool_result.data if tool_result.ok else None
        item_status = NodeStatus.OK if tool_result.ok else NodeStatus.TOOL_ERROR
        ev_item = EvidenceItem(
            id=eid,
            tool=tool_name,
            args=args,
            result=result_data,
            status=item_status,
            timestamp=datetime.now().isoformat(),
        )
        tool_results.append(ev_item)

        # Note: case-insensitive CDO lookup is now handled by the MCP server
        # (LOWER(CDOName) = LOWER(?) in SQL), so no client-side fallback needed.

    # If we have evidence but no final answer, synthesize with one call
    if tool_results and not final_answer:
        # Use config max chars for evidence (default 50000 if not set)
        max_chars = config.get("mcp_server", {}).get("max_tool_output_chars", 50000) if 'config' in locals() else 50000
        synthesis_prompt = f"""Based on the evidence gathered, answer: "{question}"

Evidence:
{chr(10).join([f"[{e.id}] {e.tool}({json.dumps(e.args)}) -> {json.dumps(e.result)[:max_chars] if e.result else 'error'}" for e in tool_results])}

Provide a clear, concise answer citing evidence IDs."""

        synth_result = call_llm(
            messages=[
                {"role": "system", "content": "You are an Opcenter specialist. Answer based only on the evidence provided."},
                {"role": "user", "content": synthesis_prompt}
            ],
            temperature=0.0,
            max_tokens=2000,
        )
        final_answer = synth_result.content

    # Convert final answer to findings
    if final_answer and final_answer.strip():
        for eid in evidence_ids_used:
            findings.append(Finding(claim=final_answer, evidence_ids=[eid]))

    latency_ms = (time.time() - start) * 1000
    stage_delta = add_stage(state, "investigation", latency_ms / 1000)

    result = SpecialistResult(
        specialist="investigation",
        status=status,
        findings=findings,
        tool_calls=tool_results,
    )

    # Build tool_ledger entries
    tool_ledger_delta = []
    for i, ev in enumerate(tool_results):
        tool_ledger_delta.append({
            "step": i + 1,
            "tool": ev.tool,
            "args": ev.args,
            "result": ev.result if isinstance(ev.result, dict) else {"data": ev.result},
            "ok": ev.status == NodeStatus.OK,
            "specialist": "investigation",
            "timestamp": ev.timestamp or datetime.now().isoformat(),
        })

    return {
        "investigation_result": result.model_dump(),
        "evidence_ledger": tool_results,
        "tool_ledger": tool_ledger_delta,
        "tool_calls": len(tool_results),
        "model_calls": 2 if tool_results else 1,
        **stage_delta,
    }