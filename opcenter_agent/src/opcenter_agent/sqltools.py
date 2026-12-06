"""SQL guard + static validation against the Designer catalog (Oracle dialect)."""
from __future__ import annotations

import logging
import re
from typing import Optional

import sqlglot
from sqlglot import exp

from .catalog import Catalog

logging.getLogger("sqlglot").setLevel(logging.ERROR)

_FORBIDDEN = (exp.Insert, exp.Update, exp.Delete, exp.Drop, exp.Create, exp.Alter, exp.Merge,
              exp.TruncateTable, exp.Command, exp.Grant) if hasattr(exp, "Grant") else (
              exp.Insert, exp.Update, exp.Delete, exp.Drop, exp.Create, exp.Alter, exp.Merge,
              exp.TruncateTable, exp.Command)
_BAD_TOKENS = re.compile(r"\b(DBMS_\w+|UTL_\w+|EXECUTE\s+IMMEDIATE|FOR\s+UPDATE|@\w+)\b", re.I)


def _normalize_binds(sql: str) -> str:
    # Opcenter named queries use ?Param ; Oracle uses :Param
    return re.sub(r"\?(\w+)", r":\1", sql)


def guard(sql: str) -> tuple[bool, str]:
    """Read-only guard. Returns (allowed, reason)."""
    s = sql.strip().rstrip(";").strip()
    if not s:
        return False, "empty SQL"
    if ";" in s:
        return False, "multiple statements are not allowed"
    if _BAD_TOKENS.search(s):
        return False, f"forbidden construct: {_BAD_TOKENS.search(s).group(0)}"
    try:
        tree = sqlglot.parse_one(_normalize_binds(s), read="oracle")
    except Exception as e:  # noqa: BLE001
        return False, f"SQL does not parse: {e}"
    if not isinstance(tree, (exp.Select, exp.Union, exp.Intersect, exp.Except, exp.With, exp.Subquery)):
        return False, f"only SELECT / WITH queries are allowed (got {type(tree).__name__})"
    for node in tree.walk():
        n = node[0] if isinstance(node, tuple) else node
        if isinstance(n, _FORBIDDEN):
            return False, f"forbidden statement inside query: {type(n).__name__}"
    return True, "ok"


def validate(sql: str, cat: Optional[Catalog]) -> dict:
    """Parse + check every table/column against the metadata catalog.

    Returns {"valid": bool, "errors": [...], "warnings": [...], "tables": [...], "binds": [...]}.
    """
    errors, warnings = [], []
    ok, why = guard(sql)
    if not ok:
        return {"valid": False, "errors": [why], "warnings": [], "tables": [], "binds": []}
    s = _normalize_binds(sql.strip().rstrip(";"))
    tree = sqlglot.parse_one(s, read="oracle")

    cte_names = {c.alias_or_name.upper() for c in tree.find_all(exp.CTE)}
    alias_to_table: dict[str, str] = {}
    derived_aliases: set[str] = set()
    tables = []
    for t in tree.find_all(exp.Table):
        name = t.name
        if not name or name.upper() in cte_names or name.upper() == "DUAL":
            if t.alias:
                derived_aliases.add(t.alias.upper())
            continue
        tables.append(name)
        if cat and not cat.table(name):
            sugg = [d["name"] for d in cat.resolve(name, ("table",), 4)]
            errors.append(f"Unknown table '{name}'" + (f" — did you mean: {', '.join(sugg)}" if sugg else ""))
        alias_to_table[(t.alias_or_name or name).upper()] = name
        alias_to_table[name.upper()] = name
    for sq in tree.find_all(exp.Subquery):
        if sq.alias:
            derived_aliases.add(sq.alias.upper())
    for c in tree.find_all(exp.CTE):
        derived_aliases.add(c.alias_or_name.upper())

    select_aliases = {a.alias.upper() for a in tree.find_all(exp.Alias) if a.alias}
    real_tables = [alias_to_table[k] for k in alias_to_table]

    if cat:
        for col in tree.find_all(exp.Column):
            cname = col.name
            if not cname or cname == "*":
                continue
            q = (col.table or "").upper()
            if q:
                if q in derived_aliases:
                    continue
                t = alias_to_table.get(q)
                if not t:
                    errors.append(f"Unknown table alias '{col.table}' in {col.sql(dialect='oracle')}")
                    continue
                tb = cat.table(t)
                if tb and cname.upper() not in tb["columns"]:
                    sugg = _closest(cname, tb["columns"].values())
                    errors.append(f"Column '{cname}' does not exist in table {tb['name']}"
                                  + (f" — closest: {', '.join(sugg)}" if sugg else ""))
            else:
                if cname.upper() in select_aliases:
                    continue
                owners = [t for t in set(real_tables) if cat.table(t) and cname.upper() in cat.table(t)["columns"]]
                if not owners and derived_aliases:
                    continue  # may come from a subquery / CTE projection
                if not owners and real_tables:
                    errors.append(f"Column '{cname}' not found in any referenced table ({', '.join(sorted(set(real_tables)))})")
                elif len(owners) > 1:
                    warnings.append(f"Column '{cname}' is ambiguous between {', '.join(sorted(owners))}; qualify it")

        # join sanity: joins between two real tables should match a known edge
        for j in tree.find_all(exp.Join):
            on = j.args.get("on")
            if not on:
                continue
            for eq in on.find_all(exp.EQ):
                l, r = eq.left, eq.right
                if isinstance(l, exp.Column) and isinstance(r, exp.Column) and l.table and r.table:
                    lt, rt = alias_to_table.get(l.table.upper()), alias_to_table.get(r.table.upper())
                    if lt and rt and cat.table(lt) and cat.table(rt):
                        known = any(e.b_table.upper() == rt.upper() and e.a_col.upper() == l.name.upper()
                                    and e.b_col.upper() == r.name.upper() for e in cat.adj.get(lt.upper(), []))
                        if not known:
                            warnings.append(f"Join {lt}.{l.name} = {rt}.{r.name} is not a known relationship "
                                            f"(not in metadata or existing queries) — double-check it")

    if not tree.find(exp.Where) and not tree.find(exp.Limit) and "FETCH" not in s.upper() and "ROWNUM" not in s.upper():
        warnings.append("No WHERE / row limit — result may be large; a row limit will be applied on execution")

    binds = sorted(set(re.findall(r":(\w+)", s)))
    return {"valid": not errors, "errors": errors, "warnings": warnings,
            "tables": sorted(set(tables)), "binds": binds,
            "normalized_sql": tree.sql(dialect="oracle", pretty=True)}


def _closest(name: str, pool) -> list[str]:
    from rapidfuzz import fuzz, process
    return [p for p, s, _ in process.extract(name, list(pool), scorer=fuzz.WRatio, limit=3) if s >= 70]
