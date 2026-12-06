from conftest import DEO, FakeLLM, call, say

from pac_agent.agent.loop import Agent
from pac_agent.agent.tools import Workspace
from pac_agent.retrieve import Retriever
from pac_agent.verify import run_verifiers


def test_search_without_models(env):
    s, st = env
    hits, plan = Retriever(s, st, FakeLLM({})).search("how is a new carrier registered in opcenter", k=5)
    assert plan.queries == ["how is a new carrier registered in opcenter"]
    assert any(h.kind == "deo" for h in hits)
    assert all(h.cite().startswith("[") for h in hits)


def test_planner_scopes_repos_and_depends_on(env):
    s, st = env
    llm = FakeLLM({"router": [{"repos": ["tool", "bogus"], "queries": ["checksum"], "identifiers": ["CarrierChecksum"]}]})
    R = Retriever(s, st, llm)
    plan = R.plan("how are checksums computed?")
    assert plan.repos == ["tool"]                       # unknown repo dropped
    assert R.expand_repos(plan.repos) == ["tool", "proj"]  # depends_on pulled in
    hits, _ = R.search("how are checksums computed?", plan=plan)
    assert "symbol" in hits[0].why


def test_agent_answer_tool_loop(env):
    s, st = env
    llm = FakeLLM({"answer": [call("get_deo", deo_id="MyNewCarrier"),
                              say("It is MyNewCarrier [proj:x:L1-2].")]})
    ag = Agent(s, st, llm, review=False)
    turn = ag.ask("which DEO handles new carriers?")
    assert "MyNewCarrier" in turn.answer
    assert turn.steps[0]["tool"] == "get_deo"
    assert "Logger" in turn.steps[0]["result"] and "TI-Outbound/Opcenter/NewCarrier" in llm.seen[1][1][-1]["content"]
    sys_prompt = llm.seen[0][1][0]["content"]
    assert "proj" in sys_prompt and "tool" in sys_prompt      # every configured repo is in context


def test_agent_falls_back_to_evidence_when_model_down(env):
    s, st = env
    turn = Agent(s, st, FakeLLM({}), review=False).ask("new carrier DEO")
    assert "not reachable" in turn.answer and "MyNewCarrier" in turn.answer


def test_agent_code_mode_stages_and_verifies(env):
    s, st = env
    new = DEO.replace("MyNewCarrier", "MyCarrierRemoved").replace("Registers a new", "Removes a")
    path = "config/common-deo-opcenter/deos/opcenter/MyCarrierRemoved/MyCarrierRemoved_1.groovy"
    llm = FakeLLM({"coder": [call("write_file", repo="proj", path=path, content=new),
                             call("verify"), say("Added MyCarrierRemoved DEO.")]})
    ag = Agent(s, st, llm, review=False)
    turn = ag.code("add a DEO that removes a carrier")
    assert path in turn.diff
    assert "not referenced by any deoWiring" in turn.verify   # unwired new DEO is flagged


def test_answer_mode_has_no_write_tools(env):
    s, st = env
    from pac_agent.agent.tools import ToolCtx, build_tools
    ws = Workspace(s)
    names = {t.name for t in build_tools(ToolCtx(s, st, Retriever(s, st, FakeLLM({})), ws, "answer", ["proj"], []))}
    assert "write_file" not in names and {"get_deo", "trigger_chain", "search"} <= names


def test_verifier_catches_bad_deo_and_wiring(env):
    s, st = env
    ws = Workspace(s)
    bad = DEO.replace("class MyNewCarrier_1", "class WrongName").replace("    @DeoExecute\n", "")
    ws.write("proj", "config/common-deo-opcenter/deos/opcenter/MyNewCarrier/MyNewCarrier_1.groovy", bad)
    wpath = "config/common-deo-opcenter/config/DeoWiringConfig_1.xml"
    ws.write("proj", wpath, ws.read("proj", wpath).replace('id="Parameters"', 'id="Params"', 1))
    out = run_verifiers(s, st, ws)
    assert "class must be named MyNewCarrier_1" in out
    assert "exactly one @DeoExecute" in out
    assert "input binding 'Params'" in out


def test_verifier_clean_for_existing_code(env):
    s, st = env
    ws = Workspace(s)
    p = "config/common-deo-opcenter/deos/opcenter/MyNewCarrier/MyNewCarrier_1.groovy"
    ws.write("proj", p, ws.read("proj", p))
    out = run_verifiers(s, st, ws)
    assert "0 error(s)" in out, out


def test_list_symbols_is_exhaustive(env):
    s, st = env
    llm = FakeLLM({"answer": [call("list_symbols", kind="provider"), say("TI-Outbound and GUI.")]})
    turn = Agent(s, st, llm, review=False).ask("which trigger providers exist?")
    assert "TI-Outbound" in turn.steps[0]["result"] and "provider symbol(s)" in turn.steps[0]["result"]


def test_budget_exhausted_still_answers(env):
    s, st = env
    llm = FakeLLM({"answer": [call("list_repos")] * 2 + [say("final from evidence")]})
    turn = Agent(s, st, llm, review=False, max_steps=2).ask("anything")
    assert turn.answer == "final from evidence"


def test_answer_review_off_by_default(env):
    s, st = env
    llm = FakeLLM({"answer": [say("answer [proj:x:L1-2]")], "reviewer": [{"verdict": "revise", "issues": ["x"]}]})
    turn = Agent(s, st, llm, review=True).ask("q")
    assert turn.answer == "answer [proj:x:L1-2]" and not turn.review


def test_insert_after_reindents_xml():
    from pac_agent.agent.tools import _reindent
    lines = ['  <deoWiring id="a">\n', '    <deoReference deoId="X"/>\n', '  </deoWiring>\n']
    assert _reindent('<deoReference deoId="Y">\n  <x/>\n</deoReference>', lines, 0) == \
        '    <deoReference deoId="Y">\n      <x/>\n    </deoReference>'
    assert _reindent('<b/>', lines, 1) == '    <b/>'          # sibling of a self-closing line
