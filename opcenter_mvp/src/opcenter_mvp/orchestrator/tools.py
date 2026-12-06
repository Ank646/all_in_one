"""
Curated tool layer for the orchestrator.

- A small, well-described tool set (the model picks the right tool far more
  reliably from ~20 tools than from 55+).
- Composite tools that answer common needs in one round trip
  (describe_cdo, describe_table, run_sql).
- Parallel execution of independent calls.
- Per-session result cache.
- Normalisation of "soft" failures: MCP calls that succeed at transport level
  but carry {"success": false, "error": ...} or an empty result are reported
  as failures/empties so the model cannot mistake them for evidence.
"""
from __future__ import annotations

import difflib
import json
import logging
import re
import time
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field
from typing import Any, Callable, Dict, List, Optional

from opcenter_mvp.mcp_client import MCPClient, ToolResult
from opcenter_mvp.orchestrator.render import maybe_json

logger = logging.getLogger(__name__)


def _obj(props: Dict[str, Any], required: List[str]) -> Dict[str, Any]:
    return {"type": "object", "properties": props, "required": required}


S = {"type": "string"}
B = {"type": "boolean"}
I = {"type": "integer"}


# ---------------------------------------------------------------------------
# Tool catalogue shown to the model
# ---------------------------------------------------------------------------
# name -> (description, parameters schema)
CURATED_MCP_TOOLS: Dict[str, tuple] = {
    # --- discovery -----------------------------------------------------------
    "global_search": (
        "Search every entity type (cdo, clf, function, query, table) for a keyword. Use first when you "
        "don't know the exact name or what kind of thing it is. Supports entity_types='clf_content' to "
        "search inside CLF code and 'query_content' to search inside query SQL.",
        _obj({"keyword": S, "entity_types": {**S, "description": "Comma list: cdo,clf,function,query,table,clf_content,query_content"},
              "names_only": B, "limit": I}, ["keyword"]),
    ),
    "search_cdos": ("Find CDOs by name pattern; use % wildcards (e.g. '%Rack%').",
                    _obj({"pattern": S, "names_only": B, "limit": I}, ["pattern"])),
    "search_clfs": ("Find CLFs by name pattern; use % wildcards.",
                    _obj({"pattern": S, "names_only": B, "limit": I}, ["pattern"])),
    "search_tables": ("Find database tables by name pattern; use % wildcards.",
                      _obj({"pattern": S, "names_only": B, "limit": I}, ["pattern"])),
    "search_queries": ("Find existing Opcenter named queries by name/description pattern; use % wildcards. "
                       "Always check for an existing query before writing new SQL.",
                       _obj({"pattern": S, "names_only": B, "limit": I}, ["pattern"])),
    # --- CDO -----------------------------------------------------------------
    "get_cdo_hierarchy": ("Parent chain of a CDO.", _obj({"name": S}, ["name"])),
    "get_cdo_methods": ("Methods (event -> CLF bindings) attached to a CDO.",
                        _obj({"name": S, "include_inherited": B, "include_field_methods": B}, ["name"])),
    "get_event_clfs": ("CLFs bound to a specific event (e.g. Validate, Execute) of a CDO.",
                       _obj({"cdo_name": S, "event_name": S, "include_inherited": B}, ["cdo_name", "event_name"])),
    "get_event_handlers": ("Find CLFs handling an event name across CDOs.",
                           _obj({"event_name": S, "cdo_name": S, "limit": I}, [])),
    "get_cdos_by_table": ("CDOs stored in a given database table.", _obj({"table_name": S}, ["table_name"])),
    # --- CLF -----------------------------------------------------------------
    "get_clf": ("CLF definition with pseudo-code.",
                _obj({"clf_name": S, "include_code": B, "include_description": B}, ["clf_name"])),
    "get_cdo_method": ("A specific method of a CDO including its CLF code.",
                       _obj({"cdo_name": S, "method_name": S, "include_code": B}, ["cdo_name", "method_name"])),
    "find_clf_triggers": ("What triggers a CLF (events, callers).", _obj({"clf_name": S, "limit": I}, ["clf_name"])),
    "get_clf_execution_flow": ("Trace the execution flow of a CDO method through called CLFs.",
                               _obj({"cdo_name": S, "method_name": S, "max_depth": I}, ["cdo_name", "method_name"])),
    "find_similar_clfs": ("CLFs similar to a given CLF (use before writing new CLF code).",
                          _obj({"clf_name": S, "limit": I}, ["clf_name"])),
    # --- references ----------------------------------------------------------
    "find_field_references": ("Where a CDO field is used (CLFs, queries, ...).",
                              _obj({"cdo_name": S, "field_name": S, "limit": I}, ["cdo_name", "field_name"])),
    "find_cdo_references": ("Where a CDO is referenced.", _obj({"cdo_name": S, "limit": I}, ["cdo_name"])),
    # --- functions -----------------------------------------------------------
    "get_functions": ("Definitions and parameters of CLF functions (comma-separated names). Required before writing CLF code.",
                      _obj({"names": S}, ["names"])),
    "search_functions": ("Find CLF functions by name pattern.", _obj({"pattern": S, "limit": I}, ["pattern"])),
    # --- queries -------------------------------------------------------------
    "get_query": ("An existing named query with its SQL text and parameters.", _obj({"name": S}, ["name"])),
    "get_queries_by_table": ("Named queries referencing a table - the best source of correct join patterns.",
                             _obj({"table_name": S, "limit": I}, ["table_name"])),
    # --- misc ----------------------------------------------------------------
    "get_statistics": ("Codebase-wide counts (CDOs, CLFs, tables, queries, ...).", _obj({}, [])),
    "list_enums": ("Values of an enum (e.g. status codes).", _obj({"enum_name": S}, ["enum_name"])),
    "get_opcenter_api_info": ("Details of an Opcenter API (e.g. TI_RackIn).", _obj({"api_name": S}, ["api_name"])),
    "list_opcenter_apis": ("List Opcenter APIs, optionally filtered.", _obj({"filter": S}, [])),
    "validate_clf": ("Validate CLF code. Any CLF code shown to the user MUST pass this.",
                     _obj({"clf_code": S}, ["clf_code"])),
    # --- LIVE server (read-only) ---------------------------------------------
    "query_advanced": (
        "LIVE: execute an existing named query (from search_queries/get_query) on the real server and return rows. "
        "Prefer this over hand-written SQL when a named query already answers the question.",
        _obj({"query_name": S, "query_type": {**S, "description": "'system' (Designer query, default) or 'user'"},
              "parameters_json": {**S, "description": 'JSON array, e.g. [{"name":"ContainerName","value":"L123"}]'}},
             ["query_name"]),
    ),
    "modeling_list": (
        "LIVE: list modeling objects of a CDO type from the real server (e.g. Spec, Resource, Factory, TI_Rack) with "
        "OData-style filter/select/top. Use to see current configuration values.",
        _obj({"cdo_name": S, "filter": S, "select": S, "top": I, "count": B}, ["cdo_name"]),
    ),
    "modeling_get": (
        "LIVE: get ONE modeling object by name from the real server, with all its current field values.",
        _obj({"cdo_name": S, "name": S, "revision": S, "use_ror": B, "select": S, "expand": S}, ["cdo_name", "name"]),
    ),
    "analyze_transaction_log": (
        "TROUBLESHOOTING: analyze an Opcenter transaction log file (path given by the user): summary, the error "
        "thrown, which CLF threw it, request/response. First call for any 'this txn failed, why?' with a log.",
        _obj({"file_path": S, "include_trace": B, "trace_limit": I}, ["file_path"]),
    ),
    "search_transaction_log": (
        "TROUBLESHOOTING: trace one CLF / function / parameter / value inside a transaction log.",
        _obj({"file_path": S, "clf_name": S, "function_name": S, "parameter_pattern": S, "value_pattern": S,
              "include_nested": B, "limit": I}, ["file_path"]),
    ),
    "compare_transaction_logs": (
        "TROUBLESHOOTING: compare a failing and a working transaction log to find where they differ.",
        _obj({"log_path_1": S, "log_path_2": S}, ["log_path_1", "log_path_2"]),
    ),
}

# Tools whose results change over time: never cached, always hit the server.
LIVE_TOOLS = {"run_sql", "query_advanced", "modeling_list", "modeling_get"}

LIVE_DOWN_TAG = "LIVE SERVER UNAVAILABLE"
LIVE_SERVER_MSG = (LIVE_DOWN_TAG + ": the live Opcenter server could not be reached or rejected the login. Do NOT retry "
                   "live tools. Answer from metadata, show SQL as 'not tested (live server unavailable)', and tell the "
                   "user to check the Opcenter URL/token (OPCENTER_TOKEN).")
_LIVE_DOWN_RE = re.compile(r"bearer token|token not found|unauthori[sz]ed|\b401\b|\b403\b|connection (refused|error|reset)|"
                           r"timed? ?out|name or service not known|max retries exceeded|ssl|certificate", re.I)

COMPOSITE_TOOLS: Dict[str, tuple] = {
    "describe_cdo": (
        "ONE call for everything about a CDO: definition, parent chain, ALL fields (including inherited, with type, "
        "db table/column) and methods. Use for any 'fields of / what is / structure of CDO X' question.",
        _obj({"name": S, "include_methods": {**B, "description": "default true"}}, ["name"]),
    ),
    "describe_table": (
        "ONE call for a database table: all columns (name, sql type, PK), indexes, the CDOs stored in it, and the "
        "named queries that reference it (join patterns). Use before writing SQL against the table.",
        _obj({"table_name": S}, ["table_name"]),
    ),
    "run_sql": (
        "Execute a read-only SELECT against the live Opcenter database and return rows. ALWAYS run SQL you intend "
        "to show the user. On error, read the message, fix the SQL and run again. Use literal test values; "
        "Opcenter '?param' placeholders and <{?p}>?<{ ... }> conditional blocks are not executable here.",
        _obj({"sql": S, "max_rows": {**I, "description": "default 50"}}, ["sql"]),
    ),
}


@dataclass
class Evidence:
    id: str
    tool: str
    args: Dict[str, Any]
    ok: bool
    data: Any = None
    error: str = ""
    empty: bool = False
    elapsed_s: float = 0.0
    cached: bool = False


class ToolBox:
    """Executes curated tools against MCP with caching and parallelism."""

    def __init__(self, mcp: MCPClient, config: Optional[dict] = None, max_workers: int = 6):
        self.mcp = mcp
        self.config = config or {}
        self.max_workers = max_workers
        self._cache: Dict[str, Evidence] = {}
        self._available = {t["name"] for t in (mcp.list_tools() or [])}
        self._counter = 0

    # ------------------------------------------------------------------ schema
    def definitions(self) -> List[Dict[str, Any]]:
        defs = []
        for name, (desc, params) in COMPOSITE_TOOLS.items():
            if name == "run_sql" and "query_adhoc" not in self._available:
                continue
            defs.append({"name": name, "description": desc, "parameters": params})
        for name, (desc, params) in CURATED_MCP_TOOLS.items():
            if not self._available or name in self._available:
                defs.append({"name": name, "description": desc, "parameters": params})
        return defs

    def names(self) -> set:
        return {d["name"] for d in self.definitions()}

    # -------------------------------------------------------------- execution
    def _next_id(self) -> str:
        self._counter += 1
        return f"E{self._counter}"

    def run_many(self, calls: List[tuple], on_start: Optional[Callable] = None,
                 on_done: Optional[Callable] = None) -> List[Evidence]:
        """Run [(name, args), ...] in parallel; results returned in input order."""
        if not calls:
            return []
        ids = [self._next_id() for _ in calls]
        for name, args in calls:
            if on_start:
                _safe(on_start, name, args)

        def _one(i: int) -> Evidence:
            name, args = calls[i]
            ev = self.run(name, args, ev_id=ids[i])
            if on_done:
                _safe(on_done, ev)
            return ev

        if len(calls) == 1:
            return [_one(0)]
        with ThreadPoolExecutor(max_workers=min(self.max_workers, len(calls))) as ex:
            return list(ex.map(_one, range(len(calls))))

    def run(self, name: str, args: Dict[str, Any], ev_id: Optional[str] = None) -> Evidence:
        ev_id = ev_id or self._next_id()
        args = {k: v for k, v in (args or {}).items() if v is not None}
        key = f"{name}:{json.dumps(args, sort_keys=True, default=str)}"
        if name not in LIVE_TOOLS and key in self._cache:
            c = self._cache[key]
            return Evidence(ev_id, name, args, c.ok, c.data, c.error, c.empty, 0.0, cached=True)

        t0 = time.time()
        try:
            if name == "describe_cdo":
                ev = self._describe_cdo(ev_id, args)
            elif name == "describe_table":
                ev = self._describe_table(ev_id, args)
            elif name == "run_sql":
                ev = self._run_sql(ev_id, args)
            elif name in CURATED_MCP_TOOLS:
                ev = self._from_result(ev_id, name, args, self._call(name, args))
            else:
                ev = Evidence(ev_id, name, args, False, error=f"Unknown tool '{name}'. Use one of the listed tools.")
        except Exception as e:  # never let one tool kill the turn
            logger.exception("tool %s failed", name)
            ev = Evidence(ev_id, name, args, False, error=f"{type(e).__name__}: {e}")
        ev.elapsed_s = time.time() - t0
        if name in LIVE_TOOLS and not ev.ok and _LIVE_DOWN_RE.search(ev.error or ""):
            ev.error = (f"{LIVE_SERVER_MSG} Details: {ev.error[:300]}")
        if ev.ok and name not in LIVE_TOOLS:
            self._cache[key] = ev
        return ev

    # ------------------------------------------------------------- internals
    def _call(self, name: str, args: Dict[str, Any]) -> ToolResult:
        return self.mcp.call_tool(name, args)

    def _from_result(self, ev_id: str, name: str, args: Dict[str, Any], r: ToolResult) -> Evidence:
        if not r.ok:
            return Evidence(ev_id, name, args, False, error=r.error or "tool error")
        data = maybe_json(r.data)
        err = soft_error(data)
        if err:
            return Evidence(ev_id, name, args, False, data=data, error=err)
        if r.truncated:
            # MCP transport truncation (legacy safety net) - be explicit about it
            data = {"_warning": "result truncated by transport limit; narrow the request", "data": data}
        return Evidence(ev_id, name, args, True, data=data, empty=is_empty(data))

    def _describe_cdo(self, ev_id: str, args: Dict[str, Any]) -> Evidence:
        name = str(args.get("name", "")).strip()
        include_methods = args.get("include_methods", True)
        calls = [
            ("get_cdo", {"name": name, "include_description": True}),
            ("get_cdo_hierarchy", {"name": name}),
            ("get_cdo_fields", {"name": name, "include_inherited": True, "include_methods": False}),
        ]
        if include_methods:
            calls.append(("get_cdo_methods", {"name": name, "include_inherited": True}))
        results = self._parallel_raw(calls)
        cdo, hier, fields = (maybe_json(results[0].data) if results[0].ok else None,
                             maybe_json(results[1].data) if results[1].ok else None,
                             maybe_json(results[2].data) if results[2].ok else None)
        if is_empty(cdo) and is_empty(fields):
            return self._not_found(ev_id, "describe_cdo", args, name, "cdo")
        out: Dict[str, Any] = {"cdo": cdo, "hierarchy": hier}
        if isinstance(fields, list):
            slim = []
            for f in fields:
                if not isinstance(f, dict):
                    continue
                slim.append({
                    "field": f.get("field"), "type": f.get("type"),
                    "inherited_from": None if not f.get("is_inherited") else f.get("owner_cdo", "parent"),
                    "db_table": f.get("db_table"), "db_column": f.get("db_column"),
                    "required": f.get("required") or None,
                    "description": f.get("description"),
                })
            out["field_count"] = len(slim)
            out["own_field_count"] = sum(1 for f in slim if not f["inherited_from"])
            out["fields"] = slim
        else:
            out["fields_error"] = results[2].error or "fields unavailable"
        if include_methods:
            m = maybe_json(results[3].data) if results[3].ok else None
            out["methods"] = m if m else []
        return Evidence(ev_id, "describe_cdo", args, True, data=out)

    def _describe_table(self, ev_id: str, args: Dict[str, Any]) -> Evidence:
        t = str(args.get("table_name", "")).strip()
        res = self._parallel_raw([
            ("get_table_schema", {"table_name": t, "columns_full": False, "indexes_full": False}),
            ("get_cdos_by_table", {"table_name": t}),
            ("get_queries_by_table", {"table_name": t, "limit": 10}),
        ])
        schema = maybe_json(res[0].data) if res[0].ok else None
        if is_empty(schema) or soft_error(schema):
            return self._not_found(ev_id, "describe_table", args, t, "table")
        out = {"schema": schema,
               "cdos": maybe_json(res[1].data) if res[1].ok else None,
               "queries_referencing_table": maybe_json(res[2].data) if res[2].ok else None}
        return Evidence(ev_id, "describe_table", args, True, data=out)

    def _run_sql(self, ev_id: str, args: Dict[str, Any]) -> Evidence:
        sql = str(args.get("sql", "")).strip().rstrip(";")
        if re.search(r"\?\w+|<\{", sql):
            return Evidence(ev_id, "run_sql", args, False, error=(
                "SQL contains Opcenter parameter placeholders (?name or <{...}>). Substitute literal test values "
                "to execute; you may still show the parameterised form to the user afterwards."))
        max_rows = int(args.get("max_rows") or 50)
        r = self._call("query_adhoc", {"query_text": sql, "max_rows": max_rows})
        if not r.ok:
            return Evidence(ev_id, "run_sql", args, False, error=r.error)
        payload = maybe_json(r.data)
        err = soft_error(payload)
        if err:
            return Evidence(ev_id, "run_sql", args, False, data=None, error=f"SQL failed: {err}")
        data = payload.get("data") if isinstance(payload, dict) and "data" in payload else payload
        data = maybe_json(data)
        rows = _rows_of(data)
        out = {"executed_sql": sql, "row_count": len(rows) if rows is not None else payload.get("row_count")
               if isinstance(payload, dict) else None, "rows": rows if rows is not None else data}
        if out["row_count"] == 0:
            out["note"] = "Query is valid and ran, but returned 0 rows for these values."
        return Evidence(ev_id, "run_sql", args, True, data=out, empty=out["row_count"] == 0)

    def _not_found(self, ev_id: str, tool: str, args: Dict[str, Any], name: str, kind: str) -> Evidence:
        """Name not found: return close matches (spelling-tolerant) so the model can retry correctly."""
        search_tool = {"cdo": "search_cdos", "table": "search_tables"}[kind]
        pool: List[str] = []
        for pat in (f"%{name}%", f"{name[:3]}%", f"%{name[-4:]}%" if len(name) > 5 else None):
            if not pat:
                continue
            r = self._call(search_tool, {"pattern": pat, "names_only": True, "limit": 300})
            for c in _names(maybe_json(r.data) if r.ok else None):
                if c not in pool:
                    pool.append(c)
        ranked = sorted(pool, key=lambda c: -difflib.SequenceMatcher(None, name.lower(), c.lower()).ratio())
        cands = [c for c in ranked if difflib.SequenceMatcher(None, name.lower(), c.lower()).ratio() >= 0.6][:8] \
            or ranked[:8]
        return Evidence(ev_id, tool, args, False, data={"did_you_mean": cands},
                        error=f"{kind.upper()} '{name}' not found. Did you mean: {', '.join(cands) or '(no close match)'}")

    def _parallel_raw(self, calls: List[tuple]) -> List[ToolResult]:
        with ThreadPoolExecutor(max_workers=min(self.max_workers, len(calls))) as ex:
            return list(ex.map(lambda c: self._call(*c), calls))


# ---------------------------------------------------------------------------
# helpers
# ---------------------------------------------------------------------------

_TOOL_ERR_RE = re.compile(r"^\s*(Error executing tool|Error:|ERROR:|Exception:|Traceback)", re.I)


def soft_error(data: Any) -> str:
    if isinstance(data, str) and _TOOL_ERR_RE.match(data):
        return data.strip()[:1000]
    if isinstance(data, dict):
        if data.get("success") is False or (data.get("error") and data.get("success") is not True
                                            and len(data) <= 3):
            return str(data.get("error") or data.get("message") or "operation failed")
        if data.get("error") and data.get("success") is False:
            return str(data["error"])
    return ""


def _names(data: Any) -> List[str]:
    """Extract entity names from a search result (list of str or list of dicts)."""
    if isinstance(data, dict):
        for k in ("results", "items", "cdos", "tables", "data"):
            if isinstance(data.get(k), list):
                data = data[k]
                break
    out = []
    if isinstance(data, list):
        for x in data:
            if isinstance(x, str):
                out.append(x)
            elif isinstance(x, dict):
                v = x.get("name") or x.get("cdo") or x.get("table") or x.get("table_name") or x.get("CDOName")
                if v:
                    out.append(str(v))
    return out


def is_empty(data: Any) -> bool:
    if data is None or data == "" or data == [] or data == {}:
        return True
    if isinstance(data, str) and data.strip().lower() in ("null", "none", "not found", "[]", "{}"):
        return True
    return False


def _rows_of(data: Any) -> Optional[list]:
    if isinstance(data, list):
        return data
    if isinstance(data, dict):
        for k in ("rows", "Rows", "data", "records", "result"):
            v = data.get(k)
            if isinstance(v, list):
                return v
    return None


def _safe(fn: Callable, *a):
    try:
        fn(*a)
    except Exception as e:  # UI callbacks must never break the run
        logger.debug("callback failed: %s", e)
