"""
Render tool results for the model.

Results are never cut in the middle of a JSON document. Lists of records are
rendered as compact pipe-separated tables (3-4x denser than indented JSON) and,
if they still exceed the budget, whole rows are dropped from the end with an
explicit "showing K of N" note so the model knows the data is partial.
"""
from __future__ import annotations

import json
from typing import Any, List, Optional

CELL_MAX = 160


def maybe_json(data: Any) -> Any:
    """Parse JSON strings; return anything else unchanged."""
    if isinstance(data, str):
        s = data.strip()
        if s[:1] in ("{", "[") or s in ("null", "true", "false"):
            try:
                return json.loads(s)
            except (json.JSONDecodeError, ValueError):
                return data
    return data


def _cell(v: Any) -> str:
    if v is None:
        return ""
    if isinstance(v, bool):
        return "Y" if v else ""
    if isinstance(v, (dict, list)):
        s = json.dumps(v, ensure_ascii=False, default=str, separators=(",", ":"))
    else:
        s = str(v)
    s = s.replace("\r", " ").replace("\n", " ").replace("|", "/")
    if len(s) > CELL_MAX:
        s = s[: CELL_MAX - 1] + "…"
    return s


def _is_records(v: Any) -> bool:
    return isinstance(v, list) and bool(v) and all(isinstance(x, dict) for x in v)


def table(rows: List[Any], budget: int, columns: Optional[List[str]] = None) -> str:
    """Render records (dicts) or row lists (with columns) as a table within budget."""
    if not rows:
        return "(0 rows)"
    if columns is None:
        cols: List[str] = []
        for r in rows:
            for k in r.keys():
                if k not in cols:
                    cols.append(k)
        # Drop columns that are empty in every row
        cols = [c for c in cols if any(r.get(c) not in (None, "", [], {}) for r in rows)] or cols
        get = lambda r, c: r.get(c)  # noqa: E731
    else:
        cols = list(columns)
        idx = {c: i for i, c in enumerate(cols)}
        get = lambda r, c: (r.get(c) if isinstance(r, dict) else (r[idx[c]] if idx[c] < len(r) else None))  # noqa: E731

    header = " | ".join(cols)
    lines = [header]
    used = len(header) + 1
    shown = 0
    for r in rows:
        line = " | ".join(_cell(get(r, c)) for c in cols)
        if used + len(line) + 1 > budget and shown > 0:
            break
        lines.append(line)
        used += len(line) + 1
        shown += 1
    total = len(rows)
    lines.append(
        f"[{total} rows]" if shown == total
        else f"[PARTIAL: showing {shown} of {total} rows - ask for a narrower result or use offset={shown}]"
    )
    return "\n".join(lines)


def render(data: Any, budget: int = 16000) -> str:
    """Render any tool result as model-friendly text within a character budget."""
    data = maybe_json(data)

    if data is None or data == [] or data == {}:
        return "(empty result - nothing found)"

    if _is_records(data):
        return table(data, budget)

    if isinstance(data, dict):
        # Query result shape: {"columns": [...], "rows": [...]}
        rows = data.get("rows")
        if isinstance(rows, list):
            meta = {k: v for k, v in data.items() if k not in ("rows", "columns")}
            cols = data.get("columns")
            if isinstance(cols, list) and cols and isinstance(cols[0], dict):
                cols = [c.get("name") or c.get("column") or str(c) for c in cols]
            head = _compact(meta, 1500) + "\n" if meta else ""
            if rows and not isinstance(rows[0], dict) and cols:
                return head + table(rows, budget - len(head), columns=cols)
            return head + table(rows, budget - len(head))

        list_keys = [k for k, v in data.items() if _is_records(v)]
        scalars = {k: v for k, v in data.items() if k not in list_keys}
        out = [_compact(scalars, min(4000, budget // 3))] if scalars else []
        remaining = budget - sum(len(x) for x in out)
        for i, k in enumerate(list_keys):
            share = max(1000, remaining // (len(list_keys) - i))
            block = f"{k} ({len(data[k])}):\n" + table(data[k], share)
            out.append(block)
            remaining -= len(block)
        return "\n".join(out)

    if isinstance(data, str):
        if len(data) <= budget:
            return data
        return data[:budget] + f"\n[PARTIAL: text cut at {budget} of {len(data)} chars]"

    return _compact(data, budget)


def _compact(obj: Any, budget: int) -> str:
    s = json.dumps(obj, ensure_ascii=False, default=str, separators=(",", ":"))
    if len(s) <= budget:
        return s
    return s[:budget] + f" [PARTIAL: cut at {budget} of {len(s)} chars]"
