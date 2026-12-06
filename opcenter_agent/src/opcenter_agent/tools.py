"""Tool registry: MCP tools + local agent tools, exposure policy, safety gates, execution.

Every tool the model can call goes through `ToolBox.execute`, which
  * validates arguments against the JSON schema (required keys, unknown keys, types)
  * enforces the safety policy (read-only by default; writes need approval)
  * transparently waits for async MCP jobs (designer imports)
  * caches read-only metadata calls for the session
  * compacts/truncates long outputs with a hint on how to page
"""
from __future__ import annotations

import json
import re
import time
from dataclasses import dataclass, field
from typing import Any, Callable, Optional

from .catalog import Catalog
from .config import AgentConfig
from .mcp_client import MCPClient, ToolResult
from . import sqltools

# --------------------------------------------------------------------------- groups
# Groups that are always visible to the model.
CORE_GROUPS = {"cdo", "clf", "function", "database", "query", "analysis", "agent"}
# Groups the model can load on demand with load_tools(group)
ONDEMAND_GROUPS = {
    "designer": "Create/modify CDOs, fields, methods, CLFs and queries in Opcenter Designer (writes, need approval)",
    "modeling_api": "Live modeling objects via REST: list/get (read) and create/update/delete/revision/event (writes)",
    "shopfloor_api": "Live shop-floor transactions via REST (MoveIn, MoveStd, Start, ...); execution needs approval",
    "transaction_log": "Analyze / search / compare Opcenter L5 transaction logs for debugging",
    "cd_document": "Parse Component Design (CD) .docx documents",
    "jobs": "Inspect/cancel async jobs",
}

GROUP_OF = {
    # cdo
    **{n: "cdo" for n in ["get_cdo", "search_cdos", "get_cdo_hierarchy", "get_cdo_fields", "get_cdo_methods",
                          "get_cdos_by_table", "get_abstract_cdos", "get_root_cdos", "get_cdo_inheritance_tree",
                          "query_cdo_info", "list_enums", "list_available_enums"]},
    **{n: "clf" for n in ["get_clf", "search_clfs", "get_cdo_method", "get_event_clfs", "get_event_handlers",
                          "validate_clf", "find_similar_clfs", "get_clf_execution_flow"]},
    **{n: "function" for n in ["get_functions", "search_functions", "get_clfs_by_function", "get_function_types"]},
    **{n: "database" for n in ["get_table_schema", "search_tables", "get_cdo_to_table_mapping",
                               "get_field_to_column_mapping", "get_table_types", "get_table_categories",
                               "get_tables_by_category"]},
    **{n: "query" for n in ["get_query", "search_queries", "get_queries_by_table", "query_advanced"]},
    **{n: "analysis" for n in ["find_field_references", "find_cdo_references", "find_clf_triggers",
                               "global_search", "get_statistics"]},
    **{n: "designer" for n in ["add_clfs_to_designer", "add_cdo_to_designer", "add_fields_to_designer",
                               "add_method_to_designer", "add_field_modification_to_designer",
                               "add_query_to_designer", "import_xml", "get_designer_config_status"]},
    **{n: "jobs" for n in ["get_job_status", "get_job_result", "list_jobs", "cancel_job", "cleanup_old_jobs"]},
    **{n: "modeling_api" for n in ["modeling_list", "modeling_get", "modeling_create", "modeling_update",
                                   "modeling_delete", "modeling_create_revision", "modeling_perform_event"]},
    **{n: "shopfloor_api" for n in ["list_opcenter_apis", "get_opcenter_api_info", "build_opcenter_api_request",
                                    "execute_opcenter_api", "save_opcenter_api_example", "get_opcenter_api_stats"]},
    **{n: "transaction_log" for n in ["analyze_transaction_log", "search_transaction_log", "compare_transaction_logs"]},
    "parse_cd_document": "cd_document",
}

WRITE_TOOLS = {
    "add_clfs_to_designer", "add_cdo_to_designer", "add_fields_to_designer", "add_method_to_designer",
    "add_field_modification_to_designer", "add_query_to_designer", "import_xml",
    "modeling_create", "modeling_update", "modeling_delete", "modeling_create_revision", "modeling_perform_event",
    "execute_opcenter_api", "save_opcenter_api_example", "cancel_job", "cleanup_old_jobs",
}
# Raw SQL is only reachable through the guarded run_sql tool.
HIDDEN_TOOLS = {"query_adhoc"}
# Static metadata: safe to cache for the session.
CACHEABLE_GROUPS = {"cdo", "clf", "function", "database", "analysis"}
CACHEABLE_EXTRA = {"get_query", "search_queries", "get_queries_by_table"}


def _compact_description(desc: str, limit: int = 600) -> str:
    """Keep the summary + Args section of a docstring; drop long examples."""
    if not desc:
        return ""
    d = re.sub(r"\n\s*\n", "\n", desc.strip())
    d = re.split(r"\n\s*(Returns?:|Example[s]?:|Example workflow:|Workflow:)", d)[0]
    d = re.sub(r"[ \t]+", " ", d)
    return d[:limit] + ("…" if len(d) > limit else "")


@dataclass
class Tool:
    name: str
    description: str
    parameters: dict
    group: str
    write: bool = False
    local: Optional[Callable[..., Any]] = None

    def schema(self) -> dict:
        return {"name": self.name, "description": self.description, "parameters": self.parameters}


@dataclass
class ToolOutcome:
    name: str
    args: dict
    ok: bool
    content: str           # what the model sees
    data: Any = None
    latency_ms: float = 0.0
    cached: bool = False
    blocked: bool = False


ApprovalFn = Callable[[str, dict, str], bool]


@dataclass
class ToolBox:
    mcp: MCPClient
    catalog: Optional[Catalog]
    cfg: AgentConfig
    approve: ApprovalFn
    tools: dict[str, Tool] = field(default_factory=dict)
    loaded_groups: set[str] = field(default_factory=set)
    _cache: dict = field(default_factory=dict)
    plan: list[dict] = field(default_factory=list)
    on_plan: Optional[Callable[[list[dict]], None]] = None

    # ------------------------------------------------------------------ build
    def build(self) -> "ToolBox":
        for spec in self.mcp.tools.values():
            if spec.name in HIDDEN_TOOLS:
                continue
            group = GROUP_OF.get(spec.name, "analysis")
            self.tools[spec.name] = Tool(spec.name, _compact_description(spec.description), spec.parameters,
                                         group, write=spec.name in WRITE_TOOLS)
        self._register_local_tools()
        return self

    def available_groups(self) -> dict[str, str]:
        present = {t.group for t in self.tools.values()}
        return {g: d for g, d in ONDEMAND_GROUPS.items() if g in present}

    def exposed(self) -> list[dict]:
        if self.cfg.tool_exposure == "all":
            return [t.schema() for t in self.tools.values()]
        groups = CORE_GROUPS | self.loaded_groups
        return [t.schema() for t in self.tools.values() if t.group in groups]

    def reset_turn(self):
        self.loaded_groups.clear()

    # ------------------------------------------------------------------ local tools
    def _local(self, name, description, properties, required, fn, group="agent"):
        self.tools[name] = Tool(name, description,
                                {"type": "object", "properties": properties, "required": required}, group, local=fn)

    def _register_local_tools(self):
        S = {"type": "string"}
        self._local(
            "update_plan",
            "Record/refresh your step-by-step plan for the current request (break the problem into steps, "
            "mark progress). Call it at the start of any multi-step task and whenever a step completes.",
            {"steps": {"type": "array", "items": {"type": "object", "properties": {
                "step": S, "status": {"type": "string", "enum": ["pending", "in_progress", "done", "skipped"]}},
                "required": ["step", "status"]}}},
            ["steps"], self._t_update_plan)
        self._local(
            "load_tools",
            "Make an additional tool group available. Groups: " +
            "; ".join(f"{g}: {d}" for g, d in self.available_groups().items()),
            {"group": {"type": "string", "enum": sorted(self.available_groups().keys())}},
            ["group"], self._t_load_tools)
        if self.catalog:
            self._local(
                "resolve_names",
                "Fuzzy-resolve names the user mentioned (any case / partial / misspelt) to real Opcenter CDOs, "
                "tables, CLFs, named queries, fields or functions. Use FIRST when a name may be inexact.",
                {"names": {"type": "array", "items": S, "description": "names as written by the user"},
                 "kinds": {"type": "array", "items": {"type": "string",
                           "enum": ["cdo", "table", "clf", "query", "field", "function"]}}},
                ["names"], self._t_resolve)
            self._local(
                "find_join_path",
                "Compute how to JOIN a set of DB tables using relationships mined from CDO metadata and from "
                "existing production queries. Returns join conditions with their provenance.",
                {"tables": {"type": "array", "items": S, "description": "two or more table names"}},
                ["tables"], self._t_join_path)
            self._local(
                "table_relationships",
                "List the known join relationships (FK-like) of one DB table.",
                {"table": S}, ["table"], self._t_rel)
            self._local(
                "find_similar_queries",
                "Find existing named Opcenter SQL queries that use all given tables and/or match keywords. "
                "Use them as reference before writing new SQL.",
                {"tables": {"type": "array", "items": S}, "keywords": S},
                [], self._t_similar_queries)
            self._local(
                "validate_sql",
                "Statically validate Oracle SQL against the real schema: read-only guard, unknown tables/columns, "
                "unknown joins, ambiguous columns. ALWAYS validate SQL before showing or running it.",
                {"sql": S}, ["sql"], self._t_validate_sql)
        if self.cfg.allow_live_queries and "query_adhoc" in self.mcp.tools:
            self._local(
                "run_sql",
                "Execute a READ-ONLY SQL SELECT on the live Opcenter database (Oracle) and return rows. "
                "The SQL is validated and row-limited automatically. Use bind values inline (quoted) or "
                "pass params.",
                {"sql": S, "max_rows": {"type": "integer", "default": 50},
                 "params": {"type": "array", "items": {"type": "object"},
                            "description": "optional [{\"name\":..., \"value\":...}]"}},
                ["sql"], self._t_run_sql, group="query")

    def _t_update_plan(self, steps):
        self.plan = steps
        if self.on_plan:
            self.on_plan(steps)
        return {"ok": True, "plan": steps}

    def _t_load_tools(self, group):
        if group not in self.available_groups():
            return {"error": f"Unknown or unavailable group '{group}'", "available": list(self.available_groups())}
        self.loaded_groups.add(group)
        names = [t.name for t in self.tools.values() if t.group == group]
        return {"ok": True, "loaded": group, "tools": names}

    def _t_resolve(self, names, kinds=None):
        kinds = kinds or ["cdo", "table", "clf", "query", "field", "function"]
        return {n: self.catalog.resolve(n, kinds, 5) for n in names}

    def _t_join_path(self, tables):
        return self.catalog.join_path(tables)

    def _t_rel(self, table):
        tb = self.catalog.table(table)
        if not tb:
            return {"error": f"Unknown table '{table}'", "did_you_mean": [d["name"] for d in self.catalog.resolve(table, ("table",), 5)]}
        return {"table": tb["name"], "primary_key": tb["pk"], "relationships": self.catalog.neighbors(tb["name"])}

    def _t_similar_queries(self, tables=None, keywords=""):
        return self.catalog.queries_using(tables or [], keywords or "")

    def _t_validate_sql(self, sql):
        r = sqltools.validate(sql, self.catalog)
        r.pop("normalized_sql", None)
        return r

    def _t_run_sql(self, sql, max_rows=50, params=None):
        v = sqltools.validate(sql, self.catalog)
        if not v["valid"]:
            return {"executed": False, "validation": v}
        max_rows = max(1, min(int(max_rows or 50), self.cfg.default_max_rows))
        args = {"query_text": sql.strip().rstrip(";"), "max_rows": max_rows}
        if params:
            args["parameters_json"] = json.dumps(params)
        r = self.mcp.call("query_adhoc", args)
        out = {"executed": r.ok, "sql": args["query_text"], "max_rows": max_rows,
               "validation_warnings": v["warnings"]}
        if r.ok:
            out["result"] = r.data
            rows = _row_count(r.data)
            if rows is not None:
                out["row_count"] = rows
                if rows == 0:
                    out["hint"] = ("0 rows. Check filter values (case, exact name), status filters and join "
                                   "direction before concluding there is no data.")
        else:
            out["error"] = r.text
        return out

    # ------------------------------------------------------------------ execute
    def check_args(self, tool: Tool, args: dict) -> Optional[str]:
        props = (tool.parameters or {}).get("properties", {})
        req = (tool.parameters or {}).get("required", [])
        if "__unparsed__" in args:
            return f"Arguments were not valid JSON: {args['__unparsed__'][:200]}"
        missing = [r for r in req if r not in args or args[r] in (None, "")]
        unknown = [k for k in args if props and k not in props]
        msgs = []
        if missing:
            msgs.append(f"missing required argument(s): {', '.join(missing)}")
        if unknown:
            msgs.append(f"unknown argument(s): {', '.join(unknown)}; valid: {', '.join(props)}")
        return "; ".join(msgs) or None

    def _coerce(self, tool: Tool, args: dict) -> dict:
        props = (tool.parameters or {}).get("properties", {})
        out = {}
        for k, v in args.items():
            p = props.get(k, {})
            typ = p.get("type") or next((a.get("type") for a in p.get("anyOf", []) if a.get("type") != "null"), None)
            if typ == "string" and isinstance(v, (dict, list)):
                v = json.dumps(v)  # e.g. fields_json / clfs_json passed as objects
            elif typ == "integer" and isinstance(v, str) and v.strip().lstrip("-").isdigit():
                v = int(v)
            elif typ == "boolean" and isinstance(v, str):
                v = v.strip().lower() in ("true", "1", "yes")
            out[k] = v
        return out

    def execute(self, name: str, args: dict) -> ToolOutcome:
        t0 = time.time()
        tool = self.tools.get(name)
        if not tool:
            from rapidfuzz import process, fuzz
            close = [m[0] for m in process.extract(name, list(self.tools), scorer=fuzz.WRatio, limit=5) if m[1] >= 60]
            return ToolOutcome(name, args, False, json.dumps({"error": f"Unknown tool '{name}'", "similar": close}))
        if self.cfg.tool_exposure != "all" and tool.group not in CORE_GROUPS | self.loaded_groups:
            # be forgiving: auto-load the group rather than failing the call
            self.loaded_groups.add(tool.group)
        err = self.check_args(tool, args)
        if err:
            return ToolOutcome(name, args, False, json.dumps({"error": f"Invalid call to {name}: {err}"}))
        args = self._coerce(tool, args)

        # ---- safety gate
        needs_approval = tool.write and not (args.get("dry_run") is True)
        if name == "query_advanced" and self.catalog:
            sql = self.catalog.queries.get(args.get("query_name", ""), "")
            if sql and not sqltools.guard(sql)[0]:
                needs_approval = True
        if name == "add_clfs_to_designer" and args.get("skip_validation"):
            return ToolOutcome(name, args, False, json.dumps({"error": "skip_validation is not allowed; fix the CLF code instead"}), blocked=True)
        if needs_approval and not self.cfg.auto_approve_writes:
            summary = json.dumps(args, indent=2)[:3000]
            if not self.approve(name, args, summary):
                return ToolOutcome(name, args, False, json.dumps({
                    "blocked": True, "error": f"User did NOT approve '{name}'. Do not retry; present the change "
                                              "as a proposal (with the exact payload) instead."}), blocked=True)

        # ---- cache
        cacheable = not tool.write and (tool.group in CACHEABLE_GROUPS or name in CACHEABLE_EXTRA) and not tool.local
        key = (name, json.dumps(args, sort_keys=True))
        if cacheable and key in self._cache:
            c = self._cache[key]
            return ToolOutcome(name, args, c.ok, c.content, c.data, 0.0, cached=True)

        # ---- run
        if tool.local:
            try:
                data = tool.local(**args)
                ok = not (isinstance(data, dict) and data.get("error"))
                content = json.dumps(data, default=str, indent=1)
            except Exception as e:  # noqa: BLE001
                data, ok, content = None, False, json.dumps({"error": f"{type(e).__name__}: {e}"})
        else:
            r: ToolResult = self.mcp.call(name, args)
            if r.ok and isinstance(r.data, dict) and r.data.get("job_id") and r.data.get("status") in ("queued", "running"):
                r = self.mcp.wait_job(r.data["job_id"])
            data, ok = r.data, r.ok
            content = r.text if r.text not in ("null", "", "[]", "{}") else json.dumps({
                "result": r.text or None,
                "note": "Nothing found. The name may be wrong/case-sensitive — try resolve_names or a %wildcard% search."})
        content = self._truncate(content)
        out = ToolOutcome(name, args, ok, content, data, (time.time() - t0) * 1000)
        if cacheable and ok:
            self._cache[key] = out
        return out

    def _truncate(self, content: str) -> str:
        lim = self.cfg.max_tool_output_chars
        if len(content) <= lim:
            return content
        return (content[:lim] + f"\n…[truncated {len(content) - lim} chars. Narrow the call: use names_only=true, "
                                "fields_only=true, a more specific pattern, or offset/limit paging.]")


def _row_count(data) -> Optional[int]:
    if isinstance(data, list):
        return len(data)
    if isinstance(data, dict):
        for k in ("rows", "data", "results", "Rows", "value"):
            if isinstance(data.get(k), list):
                return len(data[k])
        if "row_count" in data:
            return data["row_count"]
    return None
