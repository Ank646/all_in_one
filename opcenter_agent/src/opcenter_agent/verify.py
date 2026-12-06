"""Answer verification: cheap deterministic checks first, optional LLM review second.

Deterministic checks (always on, no LLM):
  * every SQL block in the answer must pass schema validation (or be byte-identical to SQL already validated/run)
  * every CLF block must be validated - if the model did not validate it, we validate it here via the MCP
    validator instead of rejecting it (handles the `CLF Name() { ... }` wrapper)
  * backticked Opcenter-style identifiers must exist in the metadata, in a tool result, or in the question;
    `Table.Column` references are checked exactly against the schema
"""
from __future__ import annotations

import json
import re
from typing import Callable, Optional

from .catalog import Catalog
from . import sqltools

_CODE = re.compile(r"```([\w+-]*)[^\n]*\n(.*?)```", re.S)
_IDENT = re.compile(r"`([A-Za-z_][A-Za-z0-9_]{2,}(?:\.[A-Za-z_][A-Za-z0-9_]*)?)`")
_CLF_WRAPPER = re.compile(r"^\s*CLF\s+[A-Za-z_]\w*\s*\([^)]*\)\s*\{(.*)\}\s*$", re.S)
_CLF_HINT = re.compile(r"\b(setfieldex|setfieldconditional|foreach|ExecuteService|ExecuteQuery|CreateListItem|"
                       r"findlistitem|ObjectExists|throw)\s*\(", re.I)
# words that commonly appear in backticks but are not Opcenter object names
_GENERIC = {"sql", "clf", "id", "null", "true", "false", "select", "where", "join", "from", "and", "or",
            "max_rows", "dry_run", "names_only", "fields_only", "count_only", "limit", "pattern", "json"}

ClfValidator = Callable[[str], dict]


def _norm(s: str) -> str:
    return re.sub(r"\s+", " ", s.strip().rstrip(";")).lower()


def clf_body(code: str) -> str:
    m = _CLF_WRAPPER.match(code)
    return m.group(1).strip() if m else code.strip()


def deterministic_checks(answer: str, evidence_text: str, catalog: Optional[Catalog],
                         validated_sql: set[str], validated_clf: set[str],
                         question: str = "", clf_validator: Optional[ClfValidator] = None) -> list[str]:
    problems: list[str] = []
    vsql = {_norm(s) for s in validated_sql}
    vclf = {_norm(clf_body(s)) for s in validated_clf}

    for lang, body in _CODE.findall(answer):
        lang = lang.lower()
        looks_sql = lang in ("sql", "plsql", "oracle") or (not lang and re.match(r"\s*(select|with)\b", body, re.I))
        looks_clf = lang == "clf" or (lang in ("", "text", "c", "cpp") and _CLF_HINT.search(body))
        if looks_sql and catalog:
            if _norm(body) not in vsql:
                v = sqltools.validate(body, catalog)
                if not v["valid"]:
                    problems.append("SQL in the answer fails schema validation: " + "; ".join(v["errors"][:4]))
        elif looks_clf:
            problems += _check_clf(body, vclf, validated_clf, clf_validator)

    if catalog:
        problems += _check_identifiers(answer, evidence_text, question, catalog)
    return problems


def _check_clf(code: str, vclf: set[str], validated_clf: set[str], validator: Optional[ClfValidator]) -> list[str]:
    body = clf_body(code)
    nb = _norm(body)
    if nb in vclf or any(nb and (nb in v or v in nb) for v in vclf if len(v) > 20):
        return []
    if validator is None:
        return ["CLF code in the answer was not validated with validate_clf (or was changed after validation)."]
    try:
        r = validator(body)
    except Exception as e:  # noqa: BLE001
        return [f"CLF code could not be validated ({type(e).__name__}); run validate_clf on it."]
    if r.get("valid"):
        validated_clf.add(body)
        return []
    errs = [e.get("message", str(e)) if isinstance(e, dict) else str(e) for e in r.get("errors", [])][:4]
    return ["CLF code in the answer fails validate_clf: " + "; ".join(errs)]


def _looks_like_opcenter_name(tok: str) -> bool:
    if tok.lower() in _GENERIC:
        return False
    if "." in tok or tok.startswith("TI_") or "_" in tok.strip("_"):
        return True
    return sum(ch.isupper() for ch in tok) >= 2 and tok[0].isupper()   # CamelCase like ContainerName


def _check_identifiers(answer: str, evidence: str, question: str, cat: Catalog) -> list[str]:
    prose = _CODE.sub(" ", answer)                 # code blocks are covered by the SQL/CLF checks
    ev_l, q_l = evidence.lower(), question.lower()
    unknown, wrong_cols = [], []
    for ident in sorted(set(_IDENT.findall(prose))):
        if not _looks_like_opcenter_name(ident):
            continue
        il = ident.lower()
        if il in ev_l or il in q_l:
            continue
        parts = ident.split(".")
        if len(parts) == 2:
            tb = cat.table(parts[0])
            if tb:
                if parts[1].upper() in tb["columns"]:
                    continue
                sugg = [c for c in tb["columns"].values() if parts[1].lower() in c.lower() or c.lower() in parts[1].lower()][:3]
                wrong_cols.append(f"{ident} (table {tb['name']} has no column {parts[1]}"
                                  + (f"; did you mean {', '.join(sugg)}?" if sugg else "") + ")")
                continue
            if parts[0] in cat.cdos and (parts[1] in cat.fields or parts[1].lower() in ev_l):
                continue
        if all(cat.is_known_name(p) or p.lower() in ev_l for p in parts):
            continue
        dym = [d["name"] for d in cat.resolve(parts[-1], limit=3)[:3]]
        unknown.append(ident + (f" (did you mean {', '.join(dym)}?)" if dym else ""))
    out = []
    if wrong_cols:
        out.append("Wrong column references: " + "; ".join(wrong_cols[:6]) + ".")
    if unknown:
        out.append("These identifiers are not in Opcenter metadata nor in any tool result: "
                   + ", ".join(unknown[:8]) + ". Verify them with a tool or remove them.")
    return out


def needs_llm_review(ledger: list[dict], mode: str, write_tools: set[str]) -> bool:
    """auto: review only answers built on non-trivial evidence (SQL/CLF/data/writes or 3+ tool calls)."""
    if mode == "off" or not ledger:
        return False
    if mode == "always":
        return True
    heavy = {"run_sql", "validate_sql", "validate_clf", "get_clf_execution_flow", "analyze_transaction_log",
             "search_transaction_log", "compare_transaction_logs", "query_advanced"}
    names = [e["name"] for e in ledger if e["name"] not in ("update_plan", "load_tools")]
    return len(names) >= 3 or any(n in heavy or n in write_tools for n in names)


def evidence_digest(ledger: list[dict], limit: int = 12000) -> str:
    parts = []
    for e in ledger:
        parts.append(f"## {e['name']}({json.dumps(e['args'])[:300]}) ok={e['ok']}\n{e['content'][:1500]}")
    s = "\n".join(parts)
    return s[-limit:]


def evidence_text(ledger: list[dict]) -> str:
    """Full (untruncated) evidence used for identifier grounding."""
    return "\n".join(f"{json.dumps(e['args'])}\n{e['content']}" for e in ledger)
