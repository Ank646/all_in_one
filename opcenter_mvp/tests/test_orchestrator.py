"""
Offline tests for the orchestrator. No MCP server, no LLM gateway:
- FakeMCP returns canned Opcenter metadata.
- ScriptedLLM replays a fixed sequence of model turns and records what it was sent.
Run: PYTHONPATH=src pytest tests/test_orchestrator.py -q
"""
import json
import time

import pytest

from opcenter_mvp.llm import LLMResult
from opcenter_mvp.mcp_client import ToolResult
from opcenter_mvp.orchestrator import engine as engine_mod
from opcenter_mvp.orchestrator.checks import check_answer, sql_skeleton
from opcenter_mvp.orchestrator.engine import Orchestrator
from opcenter_mvp.orchestrator.fast_path import try_fast_path
from opcenter_mvp.orchestrator.render import render
from opcenter_mvp.orchestrator.tools import Evidence, ToolBox

FIELDS = [{"field": f"F{i}", "type": "String", "owner_cdo": "Container" if i < 100 else "Product",
           "is_inherited": i >= 100, "db_table": "Container", "db_column": f"F{i}",
           "description": f"field {i} " + "x" * 40, "required": i == 0} for i in range(127)]


class FakeMCP:
    _session = True

    def __init__(self, delay=0.0):
        self.calls = []
        self.delay = delay

    def list_tools(self):
        names = ["get_cdo", "get_cdo_hierarchy", "get_cdo_fields", "get_cdo_methods", "search_cdos",
                 "get_table_schema", "get_cdos_by_table", "get_queries_by_table", "search_tables",
                 "query_adhoc", "search_queries", "get_query", "validate_clf", "global_search",
                 "query_advanced", "modeling_get", "modeling_list", "get_clf"]
        return [{"name": n, "description": "", "parameters": {}} for n in names]

    def call_tool(self, name, args, timeout=None):
        self.calls.append((name, args))
        if self.delay:
            time.sleep(self.delay)
        n = (args.get("name") or args.get("table_name") or "").lower()
        if name == "get_cdo":
            return ToolResult(ok=True, data={"cdo": "Container", "description": "Lot"} if n == "container" else None)
        if name == "get_cdo_hierarchy":
            return ToolResult(ok=True, data={"cdo": "Container", "ancestors": ["Product"], "child_cdos": []}
                              if n == "container" else {"error": "CDO x not found"})
        if name == "get_cdo_fields":
            return ToolResult(ok=True, data=FIELDS if n == "container" else [])
        if name == "get_cdo_methods":
            return ToolResult(ok=True, data=[{"event": "Validate", "clf": "Container_Validate"}])
        if name == "search_cdos":
            return ToolResult(ok=True, data=["Container", "ContainerStatus"])
        if name == "get_table_schema":
            if n == "container":
                return ToolResult(ok=True, data={"name": "Container", "columns": [
                    {"name": "ContainerId", "sql_type": "CHAR(16)", "is_primary_key": True},
                    {"name": "ContainerName", "sql_type": "VARCHAR"}], "indexes": []})
            return ToolResult(ok=True, data=None)
        if name == "get_cdos_by_table":
            return ToolResult(ok=True, data=[{"cdo": "Container"}])
        if name == "get_queries_by_table":
            return ToolResult(ok=True, data=[])
        if name == "query_adhoc":
            q = args["query_text"]
            if "NOTOKEN" in q:
                return ToolResult(ok=True, data="Error executing tool query_adhoc: Bearer token not found.")
            if "BadCol" in q:
                return ToolResult(ok=True, data={"success": False, "error": "ORA-00904: BADCOL invalid identifier"})
            return ToolResult(ok=True, data={"success": True, "data": [{"ContainerId": "1", "ContainerName": "C1"}],
                                             "row_count": 1})
        if name == "modeling_get":
            return ToolResult(ok=True, data={"Name": args["name"], "Status": 2})
        if name == "validate_clf":
            return ToolResult(ok=True, data={"valid": "bad" not in args["clf_code"]})
        return ToolResult(ok=True, data=[])


def tc(name, args, i=0):
    return {"id": f"c{i}_{name}", "type": "function", "function": {"name": name, "arguments": json.dumps(args)}}


class ScriptedLLM:
    def __init__(self, turns):
        self.turns = list(turns)
        self.sent = []

    def __call__(self, messages, tools=None, **kw):
        self.sent.append({"messages": [dict(m) for m in messages], "tools": tools})
        if not self.turns:
            return LLMResult(content="(script exhausted)")
        t = self.turns.pop(0)
        return t if isinstance(t, LLMResult) else LLMResult(**t)


@pytest.fixture
def patch_llm(monkeypatch):
    def _p(turns):
        s = ScriptedLLM(turns)
        monkeypatch.setattr(engine_mod, "call_llm", s)
        return s
    return _p


CFG = {"llm_gateway": {"model": "m"}, "profiles": {"ticketing": {}}}


# --------------------------------------------------------------------------- render

def test_render_never_cuts_json_and_marks_partial():
    out = render(FIELDS, budget=3000)
    assert "PARTIAL: showing" in out and "of 127 rows" in out
    assert out.splitlines()[0].startswith("field | type")
    full = render(FIELDS, budget=10**6)
    assert "[127 rows]" in full


def test_render_query_rows_with_columns():
    out = render({"columns": ["A", "B"], "rows": [[1, 2], [3, 4]]})
    assert "A | B" in out and "3 | 4" in out


# --------------------------------------------------------------------------- tools

def test_describe_cdo_composite_returns_all_fields_in_one_call():
    tb = ToolBox(FakeMCP())
    ev = tb.run("describe_cdo", {"name": "Container"})
    assert ev.ok and ev.data["field_count"] == 127 and ev.data["own_field_count"] == 100
    assert ev.data["fields"][120]["inherited_from"] == "Product"


def test_describe_cdo_not_found_offers_candidates():
    ev = ToolBox(FakeMCP()).run("describe_cdo", {"name": "Contaner"})
    assert not ev.ok and "not found" in ev.error and "Container" in ev.error


def test_run_sql_soft_error_is_failure_and_placeholders_rejected():
    tb = ToolBox(FakeMCP())
    bad = tb.run("run_sql", {"sql": "SELECT BadCol FROM Container"})
    assert not bad.ok and "ORA-00904" in bad.error
    ph = tb.run("run_sql", {"sql": "SELECT * FROM Container WHERE ContainerName = ?ContainerName"})
    assert not ph.ok and "placeholder" in ph.error
    good = tb.run("run_sql", {"sql": "SELECT a.* FROM Container a"})
    assert good.ok and good.data["row_count"] == 1


def test_parallel_execution_is_concurrent_and_cached():
    mcp = FakeMCP(delay=0.3)
    tb = ToolBox(mcp)
    t = time.time()
    evs = tb.run_many([("search_cdos", {"pattern": "%A%"}), ("search_cdos", {"pattern": "%B%"}),
                       ("search_cdos", {"pattern": "%C%"})])
    assert time.time() - t < 0.8 and all(e.ok for e in evs)
    n = len(mcp.calls)
    again = tb.run("search_cdos", {"pattern": "%A%"})
    assert again.cached and len(mcp.calls) == n


# --------------------------------------------------------------------------- checks

def test_sql_skeleton_matches_parameterised_and_literal():
    a = "SELECT a.* FROM Container a WHERE a.ContainerName = ?ContainerName"
    b = "SELECT a.* FROM Container a WHERE a.ContainerName = 'C1'"
    assert sql_skeleton(a) == sql_skeleton(b)


def test_check_flags_unexecuted_sql_and_unvalidated_clf():
    gaps = check_answer("```sql\nSELECT x FROM y\n```\n```clf\nCLF TI_A() { }\n```", [], [])
    assert any("run_sql" in g for g in gaps) and any("validate_clf" in g for g in gaps)
    ran = Evidence("E1", "run_sql", {"sql": "SELECT x FROM y"}, True, data={"executed_sql": "SELECT x FROM y"})
    val = Evidence("E2", "validate_clf", {"clf_code": "CLF TI_A() { }"}, True, data={"valid": True})
    assert check_answer("```sql\nSELECT x FROM y\n```\n```clf\nCLF TI_A() { }\n```", [ran, val], []) == []


# --------------------------------------------------------------------------- fast path

def test_fast_path_cdo_fields_zero_llm(patch_llm):
    llm = patch_llm([])
    r = Orchestrator(CFG, FakeMCP()).answer("give me fields of cdo Container")
    assert r["metadata"]["mode"] == "fast_path" and r["usage"]["model_calls"] == 0
    assert "127 fields" in r["answer"] and "`F126`" in r["answer"] and "Inherited from Product" in r["answer"]
    assert llm.sent == []


def test_fast_path_skips_multi_part_and_unknown():
    tb = ToolBox(FakeMCP())
    assert try_fast_path("give me fields of cdo Container and how many are there", tb) is None
    assert try_fast_path("give me fields of cdo Nope", tb) is None  # falls through to the LLM loop


# --------------------------------------------------------------------------- full loop

def test_plan_parallel_tools_then_answer(patch_llm):
    llm = patch_llm([
        {"tool_calls": [tc("plan", {"sub_questions": ["Container columns", "Rack link"]}, 0),
                        tc("describe_table", {"table_name": "Container"}, 1),
                        tc("search_tables", {"pattern": "%Rack%"}, 2)]},
        {"tool_calls": [tc("run_sql", {"sql": "SELECT a.* FROM Container a"}, 3)]},
        {"content": "Container columns and Rack link:\n```sql\nSELECT a.* FROM Container a\n```\nSources: E1, E3"},
    ])
    r = Orchestrator(CFG, FakeMCP()).answer("container columns and rack link query")
    assert r["usage"]["model_calls"] == 3
    assert r["metadata"]["plan"] == ["Container columns", "Rack link"]
    assert [c["tool"] for c in r["tool_calls"]] == ["describe_table", "search_tables", "run_sql"]
    # every tool_call id answered exactly once, in order, before next assistant turn
    msgs = llm.sent[1]["messages"]
    tool_ids = [m["tool_call_id"] for m in msgs if m["role"] == "tool"]
    assert tool_ids == ["c0_plan", "c1_describe_table", "c2_search_tables"]
    assert "Not fully verified" not in r["answer"]


def test_unexecuted_sql_triggers_one_repair_turn(patch_llm):
    llm = patch_llm([
        {"tool_calls": [tc("plan", {"sub_questions": ["query"]}), tc("describe_table", {"table_name": "Container"}, 1)]},
        {"content": "```sql\nSELECT a.ContainerName FROM Container a\n```"},
        {"tool_calls": [tc("run_sql", {"sql": "SELECT a.ContainerName FROM Container a"}, 2)]},
        {"content": "Tested:\n```sql\nSELECT a.ContainerName FROM Container a\n```"},
    ])
    r = Orchestrator(CFG, FakeMCP()).answer("write a query for container names")
    assert "check" in r["metadata"]["stages"]
    assert r["tool_calls"][-1]["tool"] == "run_sql"
    assert "Not fully verified" not in r["answer"]
    assert "fix these problems" in llm.sent[2]["messages"][-1]["content"]


def test_duplicate_calls_blocked_and_budget_forces_answer(patch_llm):
    turns = [{"tool_calls": [tc("search_cdos", {"pattern": "%A%"}, i)]} for i in range(3)]
    turns.append({"content": "final from evidence"})
    llm = patch_llm(turns)
    cfg = {**CFG, "orchestrator": {"max_turns": 3}}
    mcp = FakeMCP()
    r = Orchestrator(cfg, mcp).answer("find cdos with A in the name somewhere")
    assert sum(1 for c in mcp.calls if c[0] == "search_cdos") == 1  # duplicate not re-executed
    assert r["answer"] == "final from evidence"
    assert llm.sent[-1]["tools"] is None  # final turn forced without tools


def test_history_is_sent_for_follow_ups(patch_llm):
    llm = patch_llm([{"content": "follow-up answer"}])
    Orchestrator(CFG, FakeMCP()).answer("and its methods?", history=[{"user": "fields of Container", "assistant": "127 fields"}])
    roles = [m["role"] for m in llm.sent[0]["messages"]]
    assert roles == ["system", "user", "assistant", "user"]


def test_llm_failure_returns_gathered_evidence(monkeypatch):
    seq = [LLMResult(tool_calls=[tc("describe_table", {"table_name": "Container"})])]

    def flaky(messages, tools=None, **kw):
        if seq:
            return seq.pop(0)
        raise RuntimeError("gateway down")
    monkeypatch.setattr(engine_mod, "call_llm", flaky)
    r = Orchestrator(CFG, FakeMCP()).answer("columns of container table please now")
    assert "could not be reached" in r["answer"] and "ContainerId" in r["answer"]


def test_forced_turn_with_no_text_falls_back_to_evidence(patch_llm):
    turns = [{"tool_calls": [tc("describe_table", {"table_name": "Container"}, i)]} for i in range(10)]
    patch_llm(turns)
    r = Orchestrator({**CFG, "orchestrator": {"max_turns": 2}}, FakeMCP()).answer("columns of the container table")
    assert "no final text" in r["answer"] and "ContainerId" in r["answer"]


def test_live_tools_are_never_cached():
    mcp = FakeMCP()
    tb = ToolBox(mcp)
    a = tb.run("modeling_get", {"cdo_name": "Spec", "name": "S1"})
    b = tb.run("modeling_get", {"cdo_name": "Spec", "name": "S1"})
    assert a.ok and not b.cached and sum(1 for c in mcp.calls if c[0] == "modeling_get") == 2
    assert {"query_advanced", "modeling_get", "modeling_list"} <= ToolBox(FakeMCP()).names()


def test_troubleshooting_without_live_data_is_sent_back(patch_llm):
    llm = patch_llm([
        {"tool_calls": [tc("plan", {"sub_questions": ["where is the error thrown", "live state of lot L1"]}),
                        tc("global_search", {"keyword": "Lot is on hold", "entity_types": "clf_content"}, 1)]},
        {"content": "Possible causes: the lot may be on hold."},
        {"tool_calls": [tc("run_sql", {"sql": "SELECT a.* FROM Container a WHERE a.ContainerName = 'L1'"}, 2)]},
        {"content": "Root cause: lot L1 live row shows it is on hold (E2). where is the error thrown: CLF; live state of lot L1: on hold."},
    ])
    r = Orchestrator(CFG, FakeMCP()).answer("why does move fail for lot L1 with error Lot is on hold")
    assert "LIVE data" in llm.sent[2]["messages"][-1]["content"]
    assert r["tool_calls"][-1]["tool"] == "run_sql" and "Not fully verified" not in r["answer"]


def test_live_server_down_is_reported_not_retried(patch_llm):
    llm = patch_llm([
        {"tool_calls": [tc("run_sql", {"sql": "SELECT a.* FROM Container a WHERE 'NOTOKEN'='NOTOKEN'"})]},
        {"content": "Could not read live rows - the live server is unavailable.\n"
                    "```sql\nSELECT a.* FROM Container a\n```\nnot tested (live server unavailable)"},
    ])
    r = Orchestrator(CFG, FakeMCP()).answer("show me rows of container")
    assert "LIVE SERVER UNAVAILABLE" in llm.sent[1]["messages"][-1]["content"]
    assert r["usage"]["model_calls"] == 2 and "Not fully verified" not in r["answer"]


def test_did_you_mean_ranks_close_names():
    ev = ToolBox(FakeMCP()).run("describe_cdo", {"name": "Contaner"})
    assert ev.data["did_you_mean"][0] == "Container"
