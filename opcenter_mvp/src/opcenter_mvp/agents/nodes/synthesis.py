
import time
from typing import Dict, Any, List
from opcenter_mvp.llm import call_llm
from opcenter_mvp.agents.state import (
    AgentState, SpecialistResult, add_stage
)
from opcenter_mvp.agents.citations import format_evidence_ledger, validate_citations, citation_text
from opcenter_mvp.telemetry import get_tracer, trace_llm_call


SYNTHESIS_PROMPT = """
You are an Answer Synthesis Specialist. Combine findings from multiple specialists into a
coherent, well-structured answer.

Original Question: {{question}}

SPECIALIST FINDINGS:

{{specialist_findings}}

EVIDENCE LEDGER (each item has an ID like E1, E2, E3):

{{evidence_ledger}}

{sql_section_instruction}

RULES:
1. Answer the ORIGINAL question directly
2. Cite evidence using [E{{N}}] format only - e.g., [E1], [E3], [E5]
   - Every factual claim must have a supporting [E{{N}}] citation
   - Never cite specialist names or tool names
   - Never cite an evidence ID that doesn't exist in the ledger
3. If no evidence supports a claim, state it as unverified
4. If a sub-question wasn't answered, acknowledge the gap
5. Distinguish between LIVE Opcenter data and HISTORICAL knowledge
6. Include confidence assessment
7. Only include "Generated SQL Query" section when {has_sql} is true - omit entirely otherwise

Format your response as:

## Summary
<2-3 sentence direct answer>

## Detailed Findings
<findings with citations like [E1], [E3]>

{sql_section_format}

## Evidence
- [E1] <what it shows>
- [E3] <what it shows>

## Limitations
<what couldn't be determined>

## Next Steps
<recommended follow-up actions>

Confidence: <strongly_supported | plausible | insufficient_evidence>
"""


def synthesis_node(state: AgentState) -> Dict[str, Any]:
    """Synthesize final answer from evidence ledger."""
    start = time.time()
    question = state["user_question"]

    # Check if this is a repair attempt (validation failed previously)
    validation_errors = state.get("validation_errors", [])
    is_repair = bool(validation_errors)

    # Collect specialist findings
    specialist_findings = {}
    for key in ["investigation_result", "statistics_result", "rag_result", "troubleshooting_result"]:
        result = state.get(key)
        if result:
            specialist_name = key.replace("_result", "")
            # Handle both pydantic models and dicts
            if hasattr(result, 'model_dump'):
                result_dict = result.model_dump()
            elif isinstance(result, dict):
                result_dict = result
            else:
                result_dict = {}
            specialist_findings[specialist_name] = {
                "findings": [f.model_dump() if hasattr(f, 'model_dump') else f for f in result_dict.get("findings", [])],
                "status": result_dict.get("status", "ok"),
            }

    # Format evidence ledger
    ledger = state.get("evidence_ledger", [])
    evidence_ledger = format_evidence_ledger(ledger)

    # Format specialist findings for the prompt
    findings_str = ""
    for spec, data in specialist_findings.items():
        findings_str += f"\n### {spec.upper()} (status: {data['status']})\n"
        for f in data["findings"]:
            findings_str += f"- {f.get('claim', '')} (evidence: {', '.join(f.get('evidence_ids', [])) or 'none'})\n"

    # SQL section: only include if SQL was generated
    has_sql = bool(state.get("generated_sql"))
    generated_sql = state.get("generated_sql")
    query_result = state.get("query_execution_result")
    query_success = state.get("query_execution_success", False)
    query_skipped = state.get("query_execution_skipped", False)
    query_error = state.get("query_last_error")

    # Get query pipeline result for parameter info
    query_pipeline_result = state.get("query_pipeline_result", {})
    built_query = query_pipeline_result.get("built_query", {}) if isinstance(query_pipeline_result, dict) else {}
    parameters = built_query.get("parameters", []) if isinstance(built_query, dict) else []
    reference_queries = query_pipeline_result.get("reference_queries", []) if isinstance(query_pipeline_result, dict) else []

    # Fallback: get reference_queries from evidence ledger (query_writer stores them there)
    if not reference_queries:
        evidence_ledger = state.get("evidence_ledger", [])
        for ev in evidence_ledger:
            if hasattr(ev, 'model_dump'):
                ev_dict = ev.model_dump()
            elif isinstance(ev, dict):
                ev_dict = ev
            else:
                continue
            if ev_dict.get("tool") == "query_writer":
                result = ev_dict.get("result", {})
                if isinstance(result, dict):
                    reference_queries = result.get("reference_queries", [])
                    break

    if generated_sql:
        sql_section = f"\n## Generated SQL Query\n```sql\n{generated_sql}\n```\n"

        # Add Reference Queries section if any were found
        if reference_queries:
            sql_section += f"\n## Reference Queries Found\n"
            for ref in reference_queries:
                sql_section += f"- **{ref}**\n"

        # Add Example Query with sample parameters filled in (only if there are parameters)
        if parameters:
            example_sql = _build_example_query(generated_sql, parameters)
            # Only show if different from generated (i.e., parameters were actually replaced)
            if example_sql != generated_sql:
                sql_section += f"\n## Example Query (with sample values)\n```sql\n{example_sql}\n```\n"

        if query_success and query_result:
            sql_section += f"\nQuery Results:\n{query_result}\n"
        elif query_skipped and query_error:
            sql_section += f"\n⚠️ Live query could not be executed: {query_error}\nRun the SQL above against your Opcenter database to get results.\n"
        elif not query_success and query_error:
            sql_section += f"\n⚠️ Query execution failed: {query_error}\nRun the SQL above against your Opcenter database to get results.\n"
    else:
        sql_section = ""

    sql_section_instruction = "" if not has_sql else "7. Include the Generated SQL Query section exactly as provided, and add an Example Query section if parameters exist and were substituted."
    sql_section_format = "" if not has_sql else """## Generated SQL Query
```sql
<include the SQL query from the input exactly, if present>
```

## Example Query (with sample values)
```sql
<include the example query with sample parameter values filled in (only if different from generated)>
```"""

    # If this is a repair, prepend validation errors to the user content
    repair_note = ""
    if is_repair:
        repair_note = (
            "\n\nIMPORTANT - REPAIR ATTEMPT: The previous answer had citation issues:\n"
            + "\n".join(f"- {e}" for e in validation_errors)
            + "\nFix all citations so every [E{N}] reference points to a valid evidence ID in the ledger above."
        )

    # Call LLM
    result = call_llm(
        messages=[
            {"role": "system", "content": SYNTHESIS_PROMPT.format(
                sql_section_instruction=sql_section_instruction,
                has_sql=str(has_sql).lower(),
                sql_section_format=sql_section_format
            )},
            {"role": "user", "content": f"Question: {question}\n\nSpecialist Findings:\n{findings_str}\n{sql_section}\nEvidence Ledger:\n{evidence_ledger}{repair_note}"}
        ],
        temperature=0.1,
        reasoning="off",
        max_tokens=2048,
    )
    latency_ms = (time.time() - start) * 1000

    tracer = get_tracer()
    trace_llm_call(
        node_name="synthesis",
        model=result.model if hasattr(result, 'model') else "unknown",
        usage=result.usage if hasattr(result, 'usage') else None,
        latency_ms=latency_ms,
        temperature=0.1,
        reasoning="off",
        max_tokens=2048,
    )

    answer = result.content.strip() if result.content else ""

    # Validate citations against ledger
    all_valid, issues, valid_ids = validate_citations(answer, ledger)
    if issues:
        # Strip invalid citations and add honest note
        answer = _strip_invalid_citations(answer, issues)
        if not answer.strip():
            answer = f"I couldn't verify the evidence for this question. Available evidence: {len(ledger)} items but none directly support the answer."

    # Extract confidence
    confidence = _extract_confidence(answer)

    # Build structured answer
    structured = _parse_structured_answer(answer)

    return {
        "answer": answer,
        "answer_structured": structured,
        "confidence_score": confidence,
        "model_calls": 1,
        "stages_executed": ["synthesis"],
    }


def _build_example_query(sql: str, parameters: List[Dict[str, Any]]) -> str:
    """Build an example query with sample parameter values filled in."""
    if not parameters:
        return sql

    example_sql = sql

    # Sample values for each data type
    sample_values = {
        "Object": "000000000000000000000000000000000000",
        "String": "'EXAMPLE_VALUE'",
        "Integer": "123",
        "TimeStamp": "'2024-01-15 10:30:00'",
        "Fixed": "99.99",
        "Boolean": "1",
    }

    for param in parameters:
        param_name = param.get("name", "")
        data_type = param.get("data_type", "String")
        placeholder = f"?{param_name}"

        if param_name and placeholder in example_sql:
            sample_value = sample_values.get(data_type, sample_values["String"])
            # Replace the parameter placeholder with sample value
            example_sql = example_sql.replace(placeholder, sample_value)

    # Remove OpCenter conditional syntax for cleaner example
    # <{?param}>?<{ AND col = ?param }> becomes just the condition
    import re
    example_sql = re.sub(r'<\{[^}]+\}>\?<\{[^}]+\}>', '', example_sql)

    return example_sql


def _strip_invalid_citations(answer: str, issues: list[str]) -> str:
    """Remove citations that reference unknown evidence IDs."""
    import re
    # Remove [E{N}] citations that are invalid
    for issue in issues:
        match = re.search(r"\[E(\d+)\]", issue)
        if match:
            eid = match.group(0)
            answer = answer.replace(eid, "")
    return answer


def _extract_confidence(answer: str) -> str:
    """Extract qualitative confidence from answer."""
    answer_lower = answer.lower()
    if "strongly_supported" in answer_lower:
        return "strongly_supported"
    if "plausible" in answer_lower:
        return "plausible"
    return "insufficient_evidence"


def _parse_structured_answer(answer: str) -> Dict[str, Any]:
    """Parse answer into structured sections."""
    sections = {
        "summary": "",
        "detailed_findings": "",
        "evidence": "",
        "limitations": "",
        "next_steps": "",
    }
    current = None
    for line in answer.split("\n"):
        if line.startswith("## Summary"):
            current = "summary"
        elif line.startswith("## Detailed Findings"):
            current = "detailed_findings"
        elif line.startswith("## Evidence"):
            current = "evidence"
        elif line.startswith("## Limitations"):
            current = "limitations"
        elif line.startswith("## Next Steps"):
            current = "next_steps"
        elif current and line.strip():
            sections[current] += line + "\n"
    return sections
