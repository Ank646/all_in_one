"""
Deterministic fast path: zero LLM calls for unambiguous single-lookup questions.

Only fires when the question is clearly ONE lookup (no conjunctions, short).
If the lookup fails, returns None and the full orchestrator takes over, so a
fast-path miss never produces a wrong answer.
"""
from __future__ import annotations

import re
from typing import Any, Dict, List, Optional

from opcenter_mvp.orchestrator.tools import Evidence, ToolBox

_MULTI = re.compile(r"\b(and|also|then|plus|as well as|compare|why|how|where|which|query|sql|write|count|how many)\b", re.I)

_CDO_FIELDS = [
    re.compile(r"^(?:please\s+)?(?:give|show|list|get|what are|tell)\s*(?:me\s+)?(?:all\s+)?(?:the\s+)?"
               r"(?:fields|attributes|properties)\s+(?:of|for|in|on)\s+(?:the\s+)?(?:cdo\s+)?"
               r"(?P<name>[A-Za-z_][\w]*)(?:\s+cdo)?\s*\??$", re.I),
    re.compile(r"^(?:cdo\s+)?(?P<name>[A-Za-z_][\w]*)(?:\s+cdo)?\s+(?:fields|attributes)\s*\??$", re.I),
]
_TABLE_SCHEMA = [
    re.compile(r"^(?:please\s+)?(?:give|show|get|what is|what are|describe)\s*(?:me\s+)?(?:the\s+)?"
               r"(?:schema|columns|structure)\s+(?:of|for)\s+(?:the\s+)?table\s+(?P<name>[A-Za-z_][\w]*)\s*\??$", re.I),
    re.compile(r"^(?:describe|schema of)\s+table\s+(?P<name>[A-Za-z_][\w]*)\s*\??$", re.I),
]


def try_fast_path(question: str, tools: ToolBox) -> Optional[Dict[str, Any]]:
    q = (question or "").strip()
    if not q or len(q) > 120:
        return None
    # remove the leading verb phrase before checking for multi-part words ("give me fields of X" is fine)
    tail = re.sub(r"^(?:please\s+)?(?:give|show|list|get|what are|what is|tell|describe)\s*(?:me\s+)?", "", q, flags=re.I)
    if _MULTI.search(tail):
        return None

    for rx in _CDO_FIELDS:
        m = rx.match(q)
        if m and m.group("name").lower() not in ("cdo", "the", "a", "all"):
            ev = tools.run("describe_cdo", {"name": m.group("name"), "include_methods": False})
            if ev.ok and isinstance(ev.data, dict) and isinstance(ev.data.get("fields"), list) and ev.data["fields"]:
                return {"answer": format_cdo_fields(ev), "evidence": [ev], "kind": "cdo_fields"}
            return None

    for rx in _TABLE_SCHEMA:
        m = rx.match(q)
        if m:
            ev = tools.run("describe_table", {"table_name": m.group("name")})
            if ev.ok and isinstance(ev.data, dict):
                ans = format_table_schema(ev)
                if ans:
                    return {"answer": ans, "evidence": [ev], "kind": "table_schema"}
            return None
    return None


def _md(v: Any, width: int = 90) -> str:
    s = "" if v is None else str(v)
    s = s.replace("|", "\\|").replace("\n", " ").strip()
    return s if len(s) <= width else s[: width - 1] + "…"


def format_cdo_fields(ev: Evidence) -> str:
    d = ev.data
    cdo = d.get("cdo") or {}
    name = (cdo.get("name") or cdo.get("cdo") or cdo.get("CDOName") or ev.args.get("name")) if isinstance(cdo, dict) else ev.args.get("name")
    fields: List[dict] = d["fields"]
    own = [f for f in fields if not f.get("inherited_from")]
    inh = [f for f in fields if f.get("inherited_from")]

    lines = [f"**CDO `{name}`: {len(fields)} fields** ({len(own)} own, {len(inh)} inherited)"]
    hier = d.get("hierarchy")
    chain = _hierarchy_names(hier)
    if chain and isinstance(hier, dict) and hier.get("cdo"):
        chain = [str(hier["cdo"])] + chain
    if chain:
        lines.append(f"Inheritance: {' → '.join(chain)}")
    desc = cdo.get("description") if isinstance(cdo, dict) else None
    if desc:
        lines.append(f"Description: {_md(desc, 300)}")
    lines.append("")

    def block(title: str, rows: List[dict]):
        if not rows:
            return
        lines.append(f"### {title} ({len(rows)})")
        lines.append("| # | Field | Type | DB column | Required | Description |")
        lines.append("|---|---|---|---|---|---|")
        for i, f in enumerate(rows, 1):
            col = f"{f.get('db_table') or ''}.{f.get('db_column')}" if f.get("db_column") else ""
            lines.append(f"| {i} | `{_md(f.get('field'), 60)}` | {_md(f.get('type'), 40)} | {_md(col, 50)} | "
                         f"{'Y' if f.get('required') else ''} | {_md(f.get('description'))} |")
        lines.append("")

    block("Own fields", own)
    if inh:
        by_owner: Dict[str, List[dict]] = {}
        for f in inh:
            by_owner.setdefault(str(f.get("inherited_from")), []).append(f)
        for owner, rows in by_owner.items():
            block(f"Inherited from {owner}" if owner not in ("parent", "True") else "Inherited fields", rows)

    lines.append(f"_Source: describe_cdo({name}) → get_cdo, get_cdo_hierarchy, get_cdo_fields(include_inherited=true) [{ev.id}]_")
    return "\n".join(lines)


def _hierarchy_names(h: Any) -> List[str]:
    if isinstance(h, list):
        out = []
        for x in h:
            if isinstance(x, dict):
                out.append(str(x.get("name") or x.get("cdo") or x.get("CDOName") or ""))
            else:
                out.append(str(x))
        return [x for x in out if x]
    if isinstance(h, dict):
        for k in ("hierarchy", "chain", "ancestors", "parents"):
            if isinstance(h.get(k), list):
                return _hierarchy_names(h[k])
    return []


def format_table_schema(ev: Evidence) -> Optional[str]:
    d = ev.data
    schema = d.get("schema")
    if not isinstance(schema, dict):
        return None
    cols = schema.get("columns")
    if not isinstance(cols, list) or not cols:
        return None
    tname = schema.get("name") or schema.get("table_name") or ev.args.get("table_name")
    lines = [f"**Table `{tname}`: {len(cols)} columns**", "",
             "| # | Column | SQL type | PK |", "|---|---|---|---|"]
    for i, c in enumerate(cols, 1):
        if isinstance(c, dict):
            lines.append(f"| {i} | `{_md(c.get('name') or c.get('column_name'), 60)}` | "
                         f"{_md(c.get('sql_type') or c.get('type'), 40)} | {'Y' if c.get('is_primary_key') else ''} |")
    idx = schema.get("indexes")
    if isinstance(idx, list) and idx:
        lines += ["", f"Indexes ({len(idx)}): " + ", ".join(
            _md((x.get("name") if isinstance(x, dict) else x), 60) for x in idx[:30])]
    cdos = d.get("cdos")
    if cdos:
        names = [(_c.get("name") or _c.get("cdo") or str(_c)) if isinstance(_c, dict) else str(_c)
                 for _c in (cdos if isinstance(cdos, list) else [cdos])]
        lines += ["", "CDOs stored in this table: " + ", ".join(f"`{n}`" for n in names[:30])]
    lines += ["", f"_Source: describe_table({tname}) [{ev.id}]_"]
    return "\n".join(lines)
