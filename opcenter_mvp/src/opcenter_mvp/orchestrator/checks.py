"""
Deterministic answer checks (no LLM).

Run on the model's draft answer. Any failure is fed back to the model as an
exact, actionable gap for one repair turn.
"""
from __future__ import annotations

import re
from typing import Any, List

from opcenter_mvp.orchestrator.tools import Evidence

_CODE_BLOCK = re.compile(r"```([a-zA-Z0-9_+-]*)\s*\n(.*?)```", re.S)
_SQL_START = re.compile(r"^\s*(SELECT|WITH)\b", re.I)
_CLF_START = re.compile(r"^\s*CLF\s+\w+\s*\(", re.I)


def code_blocks(answer: str) -> List[tuple]:
    return [(lang.lower(), body.strip()) for lang, body in _CODE_BLOCK.findall(answer or "")]


def sql_skeleton(sql: str) -> str:
    """Normalise SQL so a parameterised version matches its executed literal-value version."""
    s = re.sub(r"--[^\n]*|/\*.*?\*/", " ", sql, flags=re.S)
    s = re.sub(r"<\{\?\w+\}>\?<\{(.*?)\}>", r"\1", s, flags=re.S)  # opcenter conditional blocks
    s = re.sub(r"'(?:[^']|'')*'", "?", s)
    s = re.sub(r"\?\w+|:\w+|\b\d+(\.\d+)?\b", "?", s)
    s = re.sub(r"\bFETCH\s+FIRST\s+\?\s+ROWS\s+ONLY\b", "", s, flags=re.I)
    s = re.sub(r"\s+", " ", s).strip().rstrip(";").strip().lower()
    return s


def _norm_code(s: str) -> str:
    return re.sub(r"\s+", "", s or "")


_TROUBLE_RE = re.compile(
    r"\b(error|fail(s|ed|ing|ure)?|not working|doesn'?t work|stuck|exception|issue|problem|why (is|does|did|can'?t)|"
    r"unable|cannot|can'?t|throws?|rejected|troubleshoot|debug)\b", re.I)
_LIVE_TOOLS = ("run_sql", "query_advanced", "modeling_list", "modeling_get",
               "analyze_transaction_log", "search_transaction_log", "compare_transaction_logs")


def is_troubleshooting(question: str) -> bool:
    return bool(_TROUBLE_RE.search(question or ""))


def check_answer(answer: str, evidence: List[Evidence], plan: List[str], question: str = "",
                 live_available: bool = True) -> List[str]:
    gaps: List[str] = []
    if not (answer or "").strip():
        return ["Your reply was empty. Write the final answer now."]

    live_down = any(e.tool in _LIVE_TOOLS and not e.ok and "LIVE SERVER UNAVAILABLE" in (e.error or "")
                    for e in evidence)
    if live_down:
        live_available = False
    if live_available and is_troubleshooting(question) and not any(e.tool in _LIVE_TOOLS for e in evidence):
        gaps.append("This is a troubleshooting question but you did not check any LIVE data. Find the condition "
                    "in the CLF/code that raises the error, then check the actual records the user mentioned with "
                    "run_sql / modeling_get (or analyze_transaction_log if a log path was given), and state the "
                    "confirmed root cause.")

    ran_ok = [e for e in evidence if e.tool == "run_sql" and e.ok]
    ran_skeletons = {sql_skeleton(str(e.data.get("executed_sql", ""))) for e in ran_ok if isinstance(e.data, dict)}
    validated = []
    for e in evidence:
        if e.tool == "validate_clf" and e.ok and isinstance(e.data, dict) and e.data.get("valid") is True:
            validated.append(_norm_code(e.args.get("clf_code", "")))

    for lang, body in code_blocks(answer):
        if lang in ("sql", "plsql", "tsql") or (not lang and _SQL_START.match(body)):
            if not _SQL_START.match(body):
                continue
            if live_down:
                if "not tested" not in answer.lower():
                    gaps.append("The live server is unavailable, so your SQL could not be run. Label each SQL block "
                                "'not tested (live server unavailable)'.")
                continue
            if sql_skeleton(body) not in ran_skeletons:
                gaps.append(
                    "The SQL in your answer was not executed with run_sql in exactly this form (only literal "
                    "values/parameters may differ). Run it now with run_sql; fix it if it errors; then answer "
                    "with the version that ran. SQL:\n" + body[:1500]
                )
        elif lang == "clf" or _CLF_START.match(body):
            if _norm_code(body) not in validated:
                gaps.append(
                    "The CLF code in your answer has not passed validate_clf in exactly this form. Validate it "
                    "now (fix and re-validate up to 3 times) and only show the validated version."
                )

    if evidence and not any(e.ok and not e.empty for e in evidence):
        if not re.search(r"not found|could not|no (matching|results)|unable|doesn't exist|does not exist",
                         answer, re.I):
            gaps.append(
                "Every lookup so far failed or returned nothing, but your answer states facts. Either retry the "
                "lookups with corrected names (use the did_you_mean candidates or search_* with % wildcards) "
                "or state clearly that the item was not found."
            )

    if len(plan) > 1:
        missing = [q for q in plan if not _mentions(answer, q)]
        if len(missing) == len(plan):
            gaps.append("Your answer must address each planned sub-question explicitly: " + "; ".join(plan))
    return gaps


_STOP = {"the", "a", "an", "of", "for", "in", "on", "to", "and", "or", "is", "are", "what", "which", "how",
         "does", "do", "get", "give", "me", "all", "with", "by", "from", "that", "this", "show", "list", "find"}


def _mentions(answer: str, sub_q: str) -> bool:
    words = [w for w in re.findall(r"[A-Za-z_][\w]{2,}", sub_q.lower()) if w not in _STOP]
    if not words:
        return True
    a = answer.lower()
    return sum(1 for w in words if w in a) >= max(1, len(words) // 2)
