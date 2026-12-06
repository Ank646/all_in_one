"""Agent loop with a scripted LLM against the real MCP server.

The scripted LLM plays the role of the model: each step returns tool calls (or a final answer),
and can inspect previous tool results. This checks orchestration, not model quality:
plan events, parallel reads, sequential approval-gated writes, async job handling,
the verifier/repair loop, and the step budget.
"""
import json
import uuid

from opcenter_agent.agent import Agent, Events
from opcenter_agent.config import Config, AgentConfig
from opcenter_agent.llm import LLMReply, ToolCall
from opcenter_agent.tools import ToolBox

CLF = 'setfieldex(From: "CLF::Rack.MaxCarrier", To: "CLF::Max");'


class ScriptedLLM:
    def __init__(self, steps):
        self.steps = list(steps)
        self.seen_messages = []
        self.seen_tools = []

    def complete(self, messages, tools=None, json_schema=None, max_tokens=None):
        self.seen_messages.append(list(messages))
        self.seen_tools.append([t["name"] for t in (tools or [])])
        if json_schema is not None:          # verifier call
            return LLMReply(content=json.dumps({"ok": True}))
        step = self.steps.pop(0)
        if callable(step):
            step = step(messages)
        if isinstance(step, str):
            return LLMReply(content=step)
        return LLMReply(tool_calls=[ToolCall("c_" + uuid.uuid4().hex[:6], n, a) for n, a in step])


def _tool_result(messages, name):
    for m in reversed(messages):
        if m.get("role") == "tool" and m.get("name") == name:
            return m["content"]
    raise AssertionError(f"no result for {name}")


def make_agent(mcp, catalog, llm, approve):
    cfg = Config(agent=AgentConfig(trace_dir="/tmp/opcenter_agent_traces", verify_answers=True))
    tb = ToolBox(mcp, catalog, cfg.agent, approve).build()
    plans, started = [], []
    ev = Events(on_plan=lambda s: plans.append(s), on_tool_start=lambda n, a: started.append(n))
    return Agent(cfg, llm, tb, ev), plans, started


def test_designer_flow_end_to_end(mcp, catalog, approver):
    """'Add a CLF method to TI_Rack that reads MaxCarrier' -> plan, research, validate, approve, import."""
    approver.answer = True

    def check_research(messages):
        fields = _tool_result(messages, "get_cdo_fields")
        assert "MaxCarrier" in fields
        return [("validate_clf", {"clf_code": CLF})]

    def check_valid(messages):
        assert '"valid": true' in _tool_result(messages, "validate_clf").lower()
        return [("load_tools", {"group": "designer"})]

    llm = ScriptedLLM([
        [("update_plan", {"steps": [{"step": "Inspect TI_Rack", "status": "in_progress"},
                                    {"step": "Write + validate CLF", "status": "pending"},
                                    {"step": "Import via Designer", "status": "pending"}]})],
        [("get_cdo_fields", {"name": "TI_Rack"}), ("get_cdo_methods", {"name": "TI_Rack"}),
         ("search_clfs", {"pattern": "%TI_Rack%", "names_only": True})],          # parallel reads
        check_research,
        check_valid,
        [("add_method_to_designer", {"target_cdo": "TI_Rack", "method_name": "TI_Rack_ReadMax",
                                     "clf_code": CLF, "output_path": "/tmp/oa_flow.xml"})],
        f"Added method `TI_Rack_ReadMax` to `TI_Rack`.\n\n```clf\n{CLF}\n```\nPlease verify in Designer.",
    ])
    agent, plans, started = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("Add a method to TI_Rack that copies MaxCarrier into a CLF variable")

    assert plans and plans[0][0]["step"] == "Inspect TI_Rack"
    assert approver.asked == ["add_method_to_designer"]
    names = [e["name"] for e in turn.ledger]
    assert names[:4] == ["update_plan", "get_cdo_fields", "get_cdo_methods", "search_clfs"]
    assert all(e["ok"] for e in turn.ledger), [e for e in turn.ledger if not e["ok"]]
    # designer tool became visible only after load_tools
    assert "add_method_to_designer" not in llm.seen_tools[0]
    assert "add_method_to_designer" in llm.seen_tools[4]
    write = next(e for e in turn.ledger if e["name"] == "add_method_to_designer")
    assert '"status": "completed"' in write["content"]
    assert turn.verification == []          # validated CLF + real identifiers -> no repair
    assert "TI_Rack_ReadMax" in turn.answer


def test_designer_write_declined(mcp, catalog, approver):
    approver.answer = False
    llm = ScriptedLLM([
        [("load_tools", {"group": "designer"})],
        [("add_cdo_to_designer", {"name": "TI_X", "parent_cdo": "NamedDataObject"})],
        lambda m: "The user declined; here is the payload instead."
        if "did not approve" in _tool_result(m, "add_cdo_to_designer").lower()
        else (_ for _ in ()).throw(AssertionError("not declined")),
    ])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("create CDO TI_X")
    assert turn.ledger[-1]["blocked"] is True


def test_verifier_forces_repair_of_hallucinated_sql(mcp, catalog, approver):
    bad = "SELECT c.ContainerName, r.TI_RackNam FROM Container c JOIN TI_LotRacks lr ON lr.ContainerId = c.ContainerId JOIN TI_Rack r ON r.TI_RackId = lr.RackId"
    good = bad.replace("TI_RackNam", "TI_RackName")

    def repaired(messages):
        last = messages[-1]["content"]
        assert last.startswith("[verifier]") and "TI_RackNam" in last
        return [("validate_sql", {"sql": good})]

    llm = ScriptedLLM([
        [("find_join_path", {"tables": ["Container", "TI_Rack"]})],
        f"Use this query:\n```sql\n{bad}\n```",
        repaired,
        f"Use this query:\n```sql\n{good}\n```",
    ])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("which rack is each lot on?")
    assert turn.verification and good in turn.answer


def test_unvalidated_valid_clf_is_auto_validated(mcp, catalog, approver):
    llm = ScriptedLLM([f"Here is the code:\n```clf\nCLF TI_Rack_X()\n{{\n    {CLF}\n}}\n```"])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("write a CLF")
    assert turn.verification == [] and turn.llm_calls == 1     # verifier validated it, no repair round


def test_invalid_clf_forces_repair(mcp, catalog, approver):
    bad = 'setfieldex(Frm: "1" To: "CLF::A")'

    def repaired(messages):
        assert "fails validate_clf" in messages[-1]["content"]
        return [("validate_clf", {"clf_code": CLF})]

    llm = ScriptedLLM([f"```clf\n{bad}\n```", repaired, f"```clf\n{CLF}\n```"])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("write a CLF")
    assert any("fails validate_clf" in p for p in turn.verification) and CLF in turn.answer


def test_unresolved_problems_are_flagged_not_hidden(mcp, catalog, approver):
    llm = ScriptedLLM(["Use field `TI_Rack.NoSuchCol`."] * 4)
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("q")
    assert "**Unverified**" in turn.answer and "NoSuchCol" in turn.answer


def test_identifier_check_avoids_false_positives(catalog):
    from opcenter_agent import verify as V
    ans = ("The `Container` table has `ContainerName`; join on `TI_LotRacks.ContainerId`. "
           "Use `max_rows` and call `setfieldex`. The user mentioned `MyLotX`.")
    assert V.deterministic_checks(ans, "", catalog, set(), set(), question="what about MyLotX?") == []
    bad = V.deterministic_checks("Join `TI_LotRacks.RackNm` to `TI_Rackz`.", "", catalog, set(), set())
    assert any("RackNm" in p for p in bad) and any("TI_Rackz" in p for p in bad)


def test_context_compaction(mcp, catalog, approver):
    big = [("search_queries", {"pattern": f"%{c}%", "limit": 50}) for c in "ABCDEFGHIJKL"]
    llm = ScriptedLLM([[b] for b in big] + ["done"])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    agent.cfg.agent.context_budget_chars = 20_000
    agent.cfg.agent.keep_recent_tool_results = 2
    agent.ask("q")
    last = [ms for ms in llm.seen_messages if ms[0]["content"].startswith("You are Opcenter Agent")][-1]
    assert any("older result compacted" in (m.get("content") or "") for m in last if m["role"] == "tool")
    assert all(set(m) <= {"role", "content", "tool_calls", "tool_call_id", "name"} for m in last)


def test_repeated_call_guard_and_budget(mcp, catalog, approver):
    loop = [[("get_cdo", {"name": "TI_Rack"})]] * 30
    llm = ScriptedLLM(loop + ["final"])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    agent.cfg.agent.max_steps = 6
    turn = agent.ask("loop forever")
    assert turn.llm_calls <= 6
    assert any("already made this exact call" in e["content"] for e in turn.ledger)


def test_bad_tool_and_args_are_recoverable(mcp, catalog, approver):
    def recover(messages):
        c = _tool_result(messages, "get_cdo_feilds")
        assert "get_cdo_fields" in c                # suggestion offered
        return [("get_cdo_fields", {"name": "TI_Rack"})]

    llm = ScriptedLLM([[("get_cdo_feilds", {"name": "TI_Rack"})], recover,
                       "`TI_Rack` has field `MaxCarrier`."])
    agent, _, _ = make_agent(mcp, catalog, llm, approver)
    turn = agent.ask("fields of TI_Rack?")
    assert turn.ledger[0]["ok"] is False and turn.ledger[1]["ok"] is True
