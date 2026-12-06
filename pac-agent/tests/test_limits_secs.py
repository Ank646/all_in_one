"""SECS pac.xml extraction + secs_lookup, Java @DeoTrigger, constant concatenation,
baseline-aware verifiers, configurable limits."""
from pac_agent.agent.tools import ToolCtx, Workspace, build_tools
from pac_agent.retrieve import Retriever
from pac_agent.verify import run_verifiers

from conftest import DEO, FakeLLM

DEO_PATH = "config/common-deo-opcenter/deos/opcenter/MyNewCarrier/MyNewCarrier_1.groovy"


def _tools(s, st, mode="answer"):
    ctx = ToolCtx(s, st, Retriever(s, st, FakeLLM({})), Workspace(s), mode, ["proj"], [])
    return {t.name: t for t in build_tools(ctx)}


def test_secs_symbols_and_edges(env):
    s, st = env
    ev = st.find_symbols("AUTO-ALIGN-FIND-FAIL-SET", kinds=["secs_event"], fuzzy=False)
    assert ev and ev[0]["meta"]["ceid"] == "9520"
    var = st.find_symbols("InputBarCode", kinds=["secs_variable"], fuzzy=False)[0]
    assert var["meta"]["vid"] == "3304" and var["meta"]["set"] == "SV"
    assert st.edges_from("secs_event:AUTO-ALIGN-FIND-FAIL-SET")[0]["dst"] == "secs_report:BarCodeReport"
    assert st.edges_from("secs_report:BarCodeReport")[0]["dst"] == "secs_variable:InputBarCode"
    assert st.find_symbols("6778", kinds=["secs_id"], fuzzy=False)


def test_secs_lookup_by_id_and_name(env):
    s, st = env
    T = _tools(s, st)
    out = T["secs_lookup"].fn({"query": "9520"})
    assert "AUTO-ALIGN-FIND-FAIL-SET" in out and "report BarCodeReport: InputBarCode" in out
    assert "RPTID 21" in T["secs_lookup"].fn({"query": "21"})
    assert "VID=3304" in T["secs_lookup"].fn({"query": "barcode", "kind": "variable"})


def test_java_page_trigger_with_concatenated_constant(env):
    s, st = env
    trig = [t for t in st.find_symbols("DeleteClicked_PortList", kinds=["trigger"], fuzzy=False)
            if t["signature"].startswith("@DeoTrigger")]
    assert trig, "Java @DeoTrigger with constant concatenation not extracted"
    assert trig[0]["meta"].get("category") == "TiOperatorMainPage"   # provider's default category


def test_const_expr():
    from pac_agent.ingest.jvm import _const_expr, tokenize
    assert _const_expr(tokenize('A + "_x"'), {"A": "Del"}) == "Del_x"
    assert _const_expr(tokenize('"a" + "b"'), {}) == "ab"
    assert _const_expr(tokenize('foo()'), {}) is None


def test_verifier_ignores_preexisting_findings(env):
    s, st = env
    # make the ORIGINAL file already broken (no @DeoExecute) on disk
    root = s.repo("proj").path
    (root / DEO_PATH).write_text(DEO.replace("    @DeoExecute\n", ""))
    ws = Workspace(s)
    ws.write("proj", DEO_PATH, ws.read("proj", DEO_PATH).replace("new carrier", "new carrier v2"))
    out = run_verifiers(s, st, ws)
    assert "0 error(s)" in out.splitlines()[0], out
    assert "pre-existing" in out and "exactly one @DeoExecute" in out
    # an error introduced by the edit is still reported
    ws.write("proj", DEO_PATH, ws.read("proj", DEO_PATH).replace("class MyNewCarrier_1", "class Wrong"))
    out = run_verifiers(s, st, ws)
    assert "class must be named MyNewCarrier_1" in out.split("pre-existing (already")[0]


def test_limits_configurable(env):
    s, _ = env
    assert s.limit("max_steps", "code", 24) == 36
    assert s.limit("max_steps", "answer", 1) == 12
    assert s.limit("per_file", None, 2) == 2
    s.models["limits"]["code"]["max_steps"] = "50"
    assert s.limit("max_steps", "code", 24) == 50
    assert s.limit("missing_key", "code", 7) == 7
