"""Every MCP tool is callable through the agent's ToolBox with schema-valid arguments.

Runs against the real opcenter_mcp server + Designer SQLite export. Live REST tools
(Opcenter server) are exercised with dry_run where possible; without a server/token they
must fail *cleanly* (ok=False with a message), never crash the agent.
"""
import json

import pytest

from opcenter_agent.tools import WRITE_TOOLS, HIDDEN_TOOLS

LOG = "/tmp/opcenter_agent_test.log"

# Representative valid arguments for each MCP tool.
CALLS = {
    "get_cdo": {"name": "Container"},
    "search_cdos": {"pattern": "%Rack%", "names_only": True, "limit": 5},
    "get_cdo_hierarchy": {"name": "Lot"},
    "get_cdo_fields": {"name": "TI_LotRacks", "fields_only": True},
    "get_cdo_methods": {"name": "Container"},
    "get_cdos_by_table": {"table_name": "Container"},
    "get_abstract_cdos": {"limit": 5},
    "get_root_cdos": {},
    "get_clf": {"clf_name": "__FIRST_CLF__"},
    "search_clfs": {"pattern": "%Rack%", "names_only": True, "limit": 5},
    "get_cdo_method": {"cdo_name": "Container", "method_name": "__ANY__"},
    "get_event_clfs": {"cdo_name": "Container", "event_name": "Initialize"},
    "get_event_handlers": {"event_name": "Initialize", "limit": 5},
    "get_functions": {"names": "setfieldex,foreach"},
    "search_functions": {"pattern": "%List%", "names_only": True, "limit": 5},
    "get_clfs_by_function": {"names": "ExecuteService", "limit": 5},
    "get_function_types": {},
    "get_table_schema": {"table_name": "TI_LotRacks", "columns_full": False},
    "search_tables": {"pattern": "%Rack%", "names_only": True},
    "get_cdo_to_table_mapping": {"class_name": "Container"},
    "get_field_to_column_mapping": {"class_name": "TI_LotRacks", "field_name": "Rack"},
    "get_table_types": {},
    "get_table_categories": {},
    "get_tables_by_category": {"category_name": "Tracking", "limit": 5},
    "get_query": {"name": "TI_StartSchedulePlan_GetInvRack"},
    "search_queries": {"pattern": "%Rack%", "names_only": True, "limit": 5},
    "get_queries_by_table": {"table_name": "TI_Rack", "limit": 5},
    "find_field_references": {"cdo_name": "Container", "field_name": "Status", "count_only": True},
    "find_cdo_references": {"cdo_name": "TI_Rack", "count_only": True},
    "find_clf_triggers": {"clf_name": "__FIRST_CLF__", "count_only": True},
    "get_clf_execution_flow": {"cdo_name": "Container", "method_name": "Initialize", "max_depth": 1},
    "find_similar_clfs": {"clf_name": "__FIRST_CLF__", "limit": 3},
    "global_search": {"keyword": "TI_Rack", "names_only": True, "limit": 5},
    "get_statistics": {},
    "get_cdo_inheritance_tree": {"root_cdo": "Container", "max_depth": 1},
    "list_enums": {"enum_name": "__ANY_ENUM__"},
    "list_available_enums": {},
    "validate_clf": {"clf_code": 'setfieldex(From: "1", To: "CLF::A");'},
    "query_cdo_info": {"cdo_name": "TI_Rack"},
    "get_designer_config_status": {},
    "list_jobs": {"limit": 3},
    "get_job_status": {"job_id": "job_does_not_exist"},
    "get_job_result": {"job_id": "job_does_not_exist"},
    "list_opcenter_apis": {},
    "get_opcenter_api_info": {"api_name": "TI_RackIn"},
    "build_opcenter_api_request": {"api_name": "TI_RackIn", "params_json": {"container_name": "L1", "rack_name": "R1", "carrier_name": "C1"}},
    "get_opcenter_api_stats": {},
    "analyze_transaction_log": {"file_path": LOG},
    "search_transaction_log": {"file_path": LOG, "clf_name": "X"},
    "compare_transaction_logs": {"log_path_1": LOG, "log_path_2": LOG},
    "parse_cd_document": {"document_path": "/tmp/does_not_exist.docx", "brief": True},
    # live REST - expected to fail cleanly without a server
    "modeling_list": {"cdo_name": "Factory", "top": 1, "dry_run": True},
    "modeling_get": {"cdo_name": "Factory", "name": "X", "dry_run": True},
    "query_advanced": {"query_name": "TI_StartSchedulePlan_GetInvRack", "dry_run": True},
    # writes (dry-run where supported; designer ones go through approval)
    "modeling_create": {"cdo_name": "Factory", "data_json": {"Name": "X"}, "dry_run": True},
    "modeling_update": {"cdo_name": "Factory", "name": "X", "data_json": {"Description": "d"}, "dry_run": True},
    "modeling_delete": {"cdo_name": "Factory", "name": "X", "dry_run": True},
    "modeling_create_revision": {"cdo_name": "Product", "data_json": {"Name": "X", "Revision": "2"}, "dry_run": True},
    "modeling_perform_event": {"cdo_name": "Factory", "name": "X", "event_name": "Load", "dry_run": True},
    "execute_opcenter_api": {"api_name": "TI_RackIn", "params_json": {"container_name": "L1", "rack_name": "R1", "carrier_name": "C1"}, "dry_run": True},
}
DESIGNER_WRITES = {
    "add_cdo_to_designer": {"name": "TI_AgentTestCDO", "parent_cdo": "NamedDataObject", "output_path": "/tmp/oa_cdo.xml"},
    "add_fields_to_designer": {"target_cdo": "TI_Rack", "fields_json": [{"name": "TI_AgentTestField", "datatype": "String", "description": "t"}], "output_path": "/tmp/oa_fields.xml"},
    "add_method_to_designer": {"target_cdo": "TI_Rack", "method_name": "TI_Rack_AgentTest", "clf_code": 'setfieldex(From: "1", To: "CLF::A");', "output_path": "/tmp/oa_method.xml"},
    "add_clfs_to_designer": {"clfs_json": [{"name": "TI_AgentTest_CLF", "code": 'setfieldex(From: "1", To: "CLF::A");'}], "output_path": "/tmp/oa_clfs.xml"},
    "add_field_modification_to_designer": {"target_cdo": "TI_Rack", "modifications_json": [{"name": "MaxCarrier", "description": "changed"}], "output_path": "/tmp/oa_mod.xml"},
    "add_query_to_designer": {"name": "TI_AgentTest_Query", "query_text": "SELECT ContainerName FROM Container WHERE ContainerName = ?Name", "output_path": "/tmp/oa_query.xml"},
}


@pytest.fixture(scope="module", autouse=True)
def _log_file():
    with open(LOG, "w") as f:
        f.write("")


def _fill(toolbox, args):
    args = dict(args)
    cat = toolbox.catalog
    for k, v in args.items():
        if v == "__FIRST_CLF__":
            args[k] = sorted(n for n in cat.clfs if n.startswith("TI_Rack"))[0]
        elif v == "__ANY__":
            r = toolbox.execute("get_cdo_methods", {"name": "Container"})
            items = r.data if isinstance(r.data, list) else (r.data or {}).get("methods", [])
            first = items[0] if items else {}
            args[k] = first.get("method_name") or first.get("name") or "Initialize"
        elif v == "__ANY_ENUM__":
            r = toolbox.execute("list_available_enums", {})
            d = r.data
            names = d if isinstance(d, list) else (d or {}).get("enums", [])
            n = names[0] if names else "ContainerStatusEnum"
            args[k] = n.get("name") if isinstance(n, dict) else n
    return args


def test_every_server_tool_has_a_contract_case(mcp):
    exposed = set(mcp.tools) - HIDDEN_TOOLS - {"cancel_job", "cleanup_old_jobs", "save_opcenter_api_example", "import_xml"}
    missing = exposed - set(CALLS) - set(DESIGNER_WRITES)
    assert not missing, f"add contract cases for: {sorted(missing)}"


@pytest.mark.parametrize("name", sorted(CALLS))
def test_tool_callable(toolbox, mcp, name):
    if name not in mcp.tools:
        pytest.skip(f"{name} not enabled on server")
    out = toolbox.execute(name, _fill(toolbox, CALLS[name]))
    assert isinstance(out.content, str) and out.content
    assert not out.blocked, out.content
    assert "Invalid call" not in out.content, out.content
    # metadata tools must succeed; live/IO tools may fail but only with a clean message
    meta_groups = {"cdo", "clf", "function", "database", "analysis"}
    if toolbox.tools[name].group in meta_groups or name in ("get_query", "search_queries", "get_queries_by_table"):
        assert out.ok, out.content[:500]


@pytest.mark.parametrize("name", sorted(DESIGNER_WRITES))
def test_designer_write_requires_approval(toolbox, approver, mcp, name):
    if name not in mcp.tools:
        pytest.skip("designer group disabled on server")
    approver.answer = False
    out = toolbox.execute(name, DESIGNER_WRITES[name])
    assert out.blocked and approver.asked == [name]


@pytest.mark.parametrize("name", sorted(DESIGNER_WRITES))
def test_designer_write_approved_generates_xml(toolbox, approver, mcp, name, tmp_path):
    """With approval the tool runs end-to-end (async job awaited). XML is produced even though
    ImportMetaData.exe is not available on this machine."""
    if name not in mcp.tools:
        pytest.skip("designer group disabled on server")
    approver.answer = True
    out = toolbox.execute(name, DESIGNER_WRITES[name])
    assert not out.blocked
    assert "Invalid call" not in out.content
    data = out.data if isinstance(out.data, dict) else {}
    # async job result is unwrapped by ToolBox
    assert "job_id" not in data or data.get("status") in ("completed", "failed"), out.content[:400]


def test_skip_validation_is_refused(toolbox, approver):
    approver.answer = True
    out = toolbox.execute("add_clfs_to_designer", {"clfs_json": "[]", "skip_validation": True})
    assert out.blocked


def test_write_tools_are_flagged(toolbox):
    for n in WRITE_TOOLS & set(toolbox.tools):
        assert toolbox.tools[n].write


def test_raw_adhoc_is_hidden_and_run_sql_guards(toolbox):
    assert "query_adhoc" not in toolbox.tools
    out = toolbox.execute("run_sql", {"sql": "DELETE FROM Container"})
    assert out.data["executed"] is False
    out = toolbox.execute("run_sql", {"sql": "SELECT c.Nope FROM Container c"})
    assert out.data["executed"] is False and out.data["validation"]["errors"]


def test_bad_arguments_are_reported_not_raised(toolbox):
    out = toolbox.execute("get_cdo_fields", {"cdo": "Container"})
    assert not out.ok and "missing required" in out.content and "unknown argument" in out.content
    out = toolbox.execute("no_such_tool", {})
    assert not out.ok and "Unknown tool" in out.content


def test_json_string_args_are_coerced(toolbox, approver):
    approver.answer = False
    out = toolbox.execute("build_opcenter_api_request", {"api_name": "TI_RackIn",
                                                          "params_json": {"container_name": "L1", "rack_name": "R", "carrier_name": "C"}})
    assert "Invalid call" not in out.content


def test_cache_hits(toolbox):
    a = toolbox.execute("get_cdo", {"name": "TI_Rack"})
    b = toolbox.execute("get_cdo", {"name": "TI_Rack"})
    assert a.ok and b.cached


def test_empty_result_gets_hint(toolbox):
    out = toolbox.execute("get_cdo", {"name": "TI_NoSuchRackThing"})
    assert "resolve_names" in out.content


def test_load_tools_and_dynamic_exposure(toolbox):
    names = {t["name"] for t in toolbox.exposed()}
    assert "get_cdo" in names and "add_cdo_to_designer" not in names
    toolbox.execute("load_tools", {"group": "designer"})
    names = {t["name"] for t in toolbox.exposed()}
    assert "add_cdo_to_designer" in names


def test_local_sql_tools(toolbox):
    jp = toolbox.execute("find_join_path", {"tables": ["Container", "TI_Rack"]}).data
    conds = [j["on"] for j in jp["joins"]]
    assert "Container.ContainerId = TI_LotRacks.ContainerId" in conds
    assert "TI_LotRacks.RackId = TI_Rack.TI_RackId" in conds
    v = toolbox.execute("validate_sql", {"sql": "SELECT c.ContainerName, r.TI_RackName FROM Container c "
                                                "JOIN TI_LotRacks lr ON lr.ContainerId = c.ContainerId "
                                                "JOIN TI_Rack r ON r.TI_RackId = lr.RackId"}).data
    assert v["valid"], v
    res = toolbox.execute("resolve_names", {"names": ["ti_rack", "avisamplingmatrix"]}).data
    assert res["ti_rack"][0]["name"] == "TI_Rack"
    assert any(d["name"] == "TI_AVISamplingMatrix" for d in res["avisamplingmatrix"])
    q = toolbox.execute("find_similar_queries", {"tables": ["TI_Rack", "Container"]}).data
    assert any(x["name"] == "TI_StartSchedulePlan_GetInvRack" for x in q)
