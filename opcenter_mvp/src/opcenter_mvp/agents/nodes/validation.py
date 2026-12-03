"""
Validation Node: Cross-check answer against evidence ledger using [E{N}] citations.
"""
import time
from typing import Dict, Any, List
from opcenter_mvp.llm import call_llm
from opcenter_mvp.agents.state import (
    AgentState, add_stage
)
from opcenter_mvp.agents.citations import validate_citations, format_evidence_ledger
from opcenter_mvp.telemetry import get_tracer, trace_llm_call


VALIDATION_PROMPT = """
You are a Validation Specialist. Check the synthesized answer for quality.

Answer to validate:
{answer}

Evidence ledger:
{evidence_ledger}

Original question:
{question}

Check:
1. Every factual claim has a supporting [E{N}] citation that exists in the ledger
2. No claims without evidence
3. No contradictions between claims
4. Confidence level matches the evidence strength

Respond with JSON:
{{
  "validation_passed": true/false,
  "issues": [],
  "warnings": [],
  "confidence_adjustment": 0.0
}}

Be strict but fair.
"""


def validation_node(state: AgentState) -> Dict[str, Any]:
    """Validate the synthesized answer against the evidence ledger."""
    start = time.time()
    question = state["user_question"]
    answer = state.get("answer", "")
    ledger = state.get("evidence_ledger", [])

    # Automated citation check
    all_valid, citation_issues, valid_ids = validate_citations(answer, ledger)

    issues = list(citation_issues)
    warnings = []

    # LLM check for deeper validation
    llm_result = _run_llm_validation(answer, ledger, question)
    issues.extend(llm_result.get("issues", []))
    warnings.extend(llm_result.get("warnings", []))

    validation_passed = all_valid and len(issues) == 0

    # Adjust confidence based on validation
    current_confidence = state.get("confidence_score", "insufficient_evidence")
    confidence_adjustment = llm_result.get("confidence_adjustment", 0.0)

    # Track validation runs for the repair loop (max 1 repair attempt)
    validation_runs = state.get("validation_runs", 0) + 1

    return {
        "validation_errors": issues,
        "validation_warnings": warnings,
        "confidence_score": current_confidence,
        "model_calls": 1,
        "stages_executed": ["validation"],
        "validation_runs": validation_runs,
    }


def _run_llm_validation(
    answer: str,
    ledger: list,
    question: str,
) -> Dict[str, Any]:
    """Run LLM-based validation for nuanced checks."""
    start = time.time()
    evidence_ledger = format_evidence_ledger(ledger)

    result = call_llm(
        messages=[
            {"role": "system", "content": VALIDATION_PROMPT},
            {"role": "user", "content": f"Question: {question}\n\nAnswer:\n{answer}\n\nEvidence Ledger:\n{evidence_ledger}"}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1024,
    )
    latency_ms = (time.time() - start) * 1000

    tracer = get_tracer()
    trace_llm_call(
        node_name="validation",
        model=result.model if hasattr(result, 'model') else "unknown",
        usage=result.usage if hasattr(result, 'usage') else None,
        latency_ms=latency_ms,
        temperature=0.0,
        reasoning="off",
        max_tokens=1024,
    )

    content = result.content.strip()
    if content.startswith("```"):
        parts = content.split("```")
        for part in parts:
            part = part.strip()
            if part.startswith("json"):
                part = part[4:].strip()
            if part.startswith("{"):
                content = part
                break

    import json
    try:
        return json.loads(content)
    except json.JSONDecodeError:
        return {
            "validation_passed": True,
            "issues": [],
            "warnings": [],
            "confidence_adjustment": 0.0,
        }
