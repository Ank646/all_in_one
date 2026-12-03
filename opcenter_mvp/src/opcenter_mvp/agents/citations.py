"""
Shared citation system for synthesis and validation.
Both sides use the same evidence ID format: E1, E2, E3...
"""
import re
from typing import Dict, List, Optional, Tuple
from opcenter_mvp.agents.state import EvidenceItem, Finding


CITATION_PATTERN = re.compile(r"\[E(\d+)\]")


def format_evidence_ledger(ledger: list[EvidenceItem]) -> str:
    """Format the evidence ledger for the synthesis prompt."""
    if not ledger:
        return "No evidence available."
    lines = []
    for item in ledger:
        status_tag = f" [{item.status.value}]" if item.status != NodeStatus.OK else ""
        result_summary = _summarize_result(item.result)
        lines.append(f"{item.id} | {item.tool} | args={item.args} | result={result_summary}{status_tag}")
    return "\n".join(lines)


def _summarize_result(result: Any) -> str:
    """Briefly summarize a tool result for the ledger."""
    if result is None:
        return "null"
    if isinstance(result, dict):
        # Show key fields
        keys = list(result.keys())[:5]
        parts = []
        for k in keys:
            v = result[k]
            if isinstance(v, (str, int, float, bool)):
                parts.append(f"{k}={v}")
            elif isinstance(v, list):
                parts.append(f"{k}:[{len(v)} items]")
            elif isinstance(v, dict):
                parts.append(f"{k}:{{...}}")
            else:
                parts.append(f"{k}={type(v).__name__}")
        return ", ".join(parts)
    if isinstance(result, list):
        return f"[{len(result)} items]"
    if isinstance(result, str):
        return result[:200]
    return str(result)[:200]


def extract_citations(answer: str) -> list[tuple[str, str]]:
    """Extract all [E{N}] citations from an answer. Returns [(full_match, evidence_id)]."""
    return [(m.group(0), f"E{m.group(1)}") for m in CITATION_PATTERN.finditer(answer)]


def validate_citations(
    answer: str,
    ledger: list[EvidenceItem],
) -> Tuple[bool, list[str], list[str]]:
    """
    Check that every [E{N}] citation in the answer references a valid evidence ID.
    Returns (all_valid, issues, valid_ids_used).
    """
    ledger_ids = {item.id for item in ledger}
    citations = extract_citations(answer)
    issues = []
    valid_ids = []

    for full_match, eid in citations:
        if eid not in ledger_ids:
            issues.append(f"Citation {full_match} references unknown evidence ID {eid}")
        else:
            valid_ids.append(eid)

    all_valid = len(issues) == 0
    return all_valid, issues, valid_ids


def citation_text(eid: str) -> str:
    """Return the citation marker text for an evidence ID."""
    return f"[{eid}]"


# NodeStatus imported lazily to avoid circular import
from opcenter_mvp.agents.state import NodeStatus  # noqa: E402
