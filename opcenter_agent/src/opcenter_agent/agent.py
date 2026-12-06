"""The agent loop: plan -> (parallel) tool calls -> observe -> ... -> answer -> verify -> repair."""
from __future__ import annotations

import json
import logging
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable, Optional

from .config import Config
from .llm import LLM, LLMReply, extract_json
from .prompts import SYSTEM_PROMPT, VERIFY_PROMPT
from .tools import ToolBox, ToolOutcome, WRITE_TOOLS
from . import verify as V

log = logging.getLogger(__name__)


@dataclass
class Events:
    """Callbacks for the UI (CLI). All optional."""
    on_plan: Callable[[list[dict]], None] = lambda steps: None
    on_tool_start: Callable[[str, dict], None] = lambda n, a: None
    on_tool_end: Callable[[ToolOutcome], None] = lambda o: None
    on_thinking: Callable[[str], None] = lambda s: None
    on_status: Callable[[str], None] = lambda s: None


@dataclass
class Turn:
    question: str
    answer: str = ""
    ledger: list[dict] = field(default_factory=list)
    llm_calls: int = 0
    tool_calls: int = 0
    prompt_tokens: int = 0
    completion_tokens: int = 0
    started: float = field(default_factory=time.time)
    duration_ms: float = 0.0
    verification: list[str] = field(default_factory=list)
    request_id: str = field(default_factory=lambda: "req_" + uuid.uuid4().hex[:10])


class Agent:
    def __init__(self, cfg: Config, llm: LLM, toolbox: ToolBox, events: Optional[Events] = None,
                 verifier_llm: Optional[LLM] = None):
        self.cfg = cfg
        self.llm = llm
        self.verifier_llm = verifier_llm or llm
        self.tb = toolbox
        self.ev = events or Events()
        self.tb.on_plan = self.ev.on_plan
        self.history: list[dict] = []          # prior turns (user + final assistant only, compact)
        self.last: Optional[Turn] = None
        self._pool = ThreadPoolExecutor(max_workers=cfg.agent.max_parallel_tools)

    def reset(self):
        self.history.clear()

    # ------------------------------------------------------------------ main entry
    def ask(self, question: str) -> Turn:
        turn = Turn(question)
        self._compacted: set[int] = set()
        self.tb.reset_turn()
        self.tb.plan = []
        sys_msg = SYSTEM_PROMPT + self._environment_note()
        messages = [{"role": "system", "content": sys_msg}, *self.history[-8:],
                    {"role": "user", "content": question + self._name_hints(question)}]
        validated_sql: set[str] = set()
        validated_clf: set[str] = set()
        seen_calls: dict[str, int] = {}
        call_keys: dict[str, str] = {}      # tool_call_id -> repeat-guard key
        a = self.cfg.agent
        repairs = 0
        final = ""

        step = 0
        while step < a.max_steps:
            step += 1
            tools = self.tb.exposed()
            budget_left = a.max_steps - step
            if budget_left <= 1 or turn.tool_calls >= a.max_tool_calls:
                messages.append({"role": "user", "content": "[system] Step budget exhausted. Write the best final "
                                 "answer now from the evidence gathered; state clearly what could not be verified."})
                tools = None
            self._compact(messages, seen_calls, call_keys)
            reply = self._llm(messages, tools, turn)
            if reply.reasoning:
                self.ev.on_thinking(reply.reasoning)

            if not reply.tool_calls:
                final = (reply.content or "").strip()
                if not final:
                    messages.append({"role": "user", "content": "[system] Empty reply. Continue the task: call a tool or give the final answer."})
                    continue
                # ---------- verification
                if a.verify_answers:
                    problems = self._verify(question, final, turn, validated_sql, validated_clf)
                    if problems and repairs >= a.max_repairs:
                        turn.verification.extend(problems)
                        final += ("\n\n> **Unverified** (automatic checks still flag these after "
                                  f"{repairs} repair attempt(s)):\n" + "\n".join(f"> - {p}" for p in problems))
                        break
                    if problems:
                        repairs += 1
                        turn.verification.extend(problems)
                        self.ev.on_status(f"verifier found {len(problems)} issue(s) — repairing")
                        messages.append({"role": "assistant", "content": final})
                        messages.append({"role": "user", "content":
                                         "[verifier] Your draft answer has problems:\n- " + "\n- ".join(problems) +
                                         "\nFix them (use tools if needed: validate_sql / validate_clf / lookups), "
                                         "then reply with the corrected complete final answer."})
                        continue
                break

            # ---------- tool calls (parallel)
            messages.append({
                "role": "assistant", "content": reply.content or "",
                "tool_calls": [{"id": tc.id, "type": "function",
                                "function": {"name": tc.name, "arguments": json.dumps(tc.arguments)}}
                               for tc in reply.tool_calls]})
            outcomes = self._run_tools(reply.tool_calls, seen_calls, turn)
            for tc, out in zip(reply.tool_calls, outcomes):
                call_keys[tc.id] = tc.name + json.dumps(tc.arguments, sort_keys=True)
                messages.append({"role": "tool", "tool_call_id": tc.id, "name": tc.name, "content": out.content})
                if out.ok and tc.name == "validate_sql" and isinstance(out.data, dict) and out.data.get("valid"):
                    validated_sql.add(tc.arguments.get("sql", ""))
                if out.ok and tc.name == "run_sql" and isinstance(out.data, dict) and out.data.get("executed"):
                    validated_sql.add(tc.arguments.get("sql", ""))
                if out.ok and tc.name == "validate_clf" and isinstance(out.data, dict) and out.data.get("valid"):
                    validated_clf.add(tc.arguments.get("clf_code", ""))
                if tc.name in ("add_clfs_to_designer", "add_method_to_designer") and out.ok:
                    for c in _clf_codes(tc.name, tc.arguments):
                        validated_clf.add(c)
        else:
            final = final or "I could not complete the task within the step budget."

        turn.answer = final
        turn.duration_ms = (time.time() - turn.started) * 1000
        self.history += [{"role": "user", "content": question}, {"role": "assistant", "content": final}]
        self.last = turn
        self._save_trace(turn)
        return turn

    # ------------------------------------------------------------------ helpers
    def _name_hints(self, question: str) -> str:
        if not (self.cfg.agent.name_hints and self.tb.catalog):
            return ""
        hints = self.tb.catalog.name_hints(question)
        if not hints:
            return ""
        lines = [f"- {h['mentioned']} -> {h['name']} ({', '.join(h['kinds'])}"
                 + (f"; table {h['table']}" if h.get("table") else "") + ")" for h in hints]
        return ("\n\n[context: exact metadata matches for names in this question — not exhaustive; "
                "use resolve_names for anything else]\n" + "\n".join(lines))

    def _environment_note(self) -> str:
        groups = self.tb.available_groups()
        live = "enabled (run_sql)" if "run_sql" in self.tb.tools else "NOT available"
        designer = "available via load_tools('designer') (writes need user approval)" if "designer" in groups \
            else "NOT enabled on the MCP server — present proposed changes as payloads only"
        return (f"\n# Environment\n- Live DB queries: {live}\n- Designer write tools: {designer}\n"
                f"- On-demand tool groups: {', '.join(groups) or 'none'}\n")

    def _llm(self, messages, tools, turn: Turn) -> LLMReply:
        self.ev.on_status("thinking")
        r = self.llm.complete(messages, tools=tools)
        turn.llm_calls += 1
        turn.prompt_tokens += r.usage.get("prompt_tokens", 0)
        turn.completion_tokens += r.usage.get("completion_tokens", 0)
        return r

    def _run_tools(self, calls, seen: dict, turn: Turn) -> list[ToolOutcome]:
        def run(tc):
            key = tc.name + json.dumps(tc.arguments, sort_keys=True)
            seen[key] = seen.get(key, 0) + 1
            if seen[key] > 2:
                return ToolOutcome(tc.name, tc.arguments, False, json.dumps({
                    "error": "You already made this exact call twice. Use the earlier result or change approach."}))
            self.ev.on_tool_start(tc.name, tc.arguments)
            out = self.tb.execute(tc.name, tc.arguments)
            self.ev.on_tool_end(out)
            return out

        # writes and plan updates run sequentially (ordering matters / approval prompts), reads in parallel
        seq = [i for i, tc in enumerate(calls) if self.tb.tools.get(tc.name) and self.tb.tools[tc.name].write]
        results: list[Optional[ToolOutcome]] = [None] * len(calls)
        par = [i for i in range(len(calls)) if i not in seq]
        for i, out in zip(par, self._pool.map(lambda i: run(calls[i]), par)):
            results[i] = out
        for i in seq:
            results[i] = run(calls[i])
        for out in results:
            turn.tool_calls += 1
            turn.ledger.append({"name": out.name, "args": out.args, "ok": out.ok, "content": out.content,
                                "latency_ms": round(out.latency_ms, 1), "cached": out.cached, "blocked": out.blocked})
        return results  # type: ignore[return-value]

    def _clf_validator(self):
        if "validate_clf" not in self.tb.tools:
            return None

        def run(code: str) -> dict:
            out = self.tb.execute("validate_clf", {"clf_code": code})
            return out.data if isinstance(out.data, dict) else {"valid": False, "errors": [out.content[:300]]}
        return run

    def _verify(self, question, answer, turn: Turn, vsql, vclf) -> list[str]:
        problems = V.deterministic_checks(answer, V.evidence_text(turn.ledger), self.tb.catalog, vsql, vclf,
                                          question=question, clf_validator=self._clf_validator())
        if problems:
            return problems
        if not V.needs_llm_review(turn.ledger, self.cfg.agent.verify_mode, WRITE_TOOLS):
            return []
        evidence = V.evidence_digest(turn.ledger)
        self.ev.on_status("verifying answer")
        msgs = [{"role": "system", "content": VERIFY_PROMPT},
                {"role": "user", "content": f"QUESTION:\n{question}\n\nEVIDENCE:\n{evidence}\n\nDRAFT ANSWER:\n{answer}"}]
        try:
            r = self.verifier_llm.complete(msgs, json_schema={
                "type": "object", "properties": {"ok": {"type": "boolean"},
                                                 "problems": {"type": "array", "items": {"type": "string"}},
                                                 "missing": {"type": "array", "items": {"type": "string"}}},
                "required": ["ok"]}, max_tokens=800)
            turn.llm_calls += 1
            d = extract_json(r.content) or {}
        except Exception as e:  # noqa: BLE001
            log.warning("verifier failed: %s", e)
            return []
        if d.get("ok", True):
            return []
        return [*d.get("problems", []), *[f"Missing: {m}" for m in d.get("missing", [])]][:6]

    def _compact(self, messages: list[dict], seen: dict, call_keys: dict):
        """Keep the prompt inside the model's context: stub out old tool results when over budget.
        Stubbed calls may be repeated (the repeat guard is reset for them)."""
        a = self.cfg.agent
        size = sum(len(m.get("content") or "") for m in messages)
        if size <= a.context_budget_chars:
            return
        done = self._compacted
        tool_idx = [i for i, m in enumerate(messages) if m.get("role") == "tool" and id(m) not in done]
        for i in tool_idx[:-a.keep_recent_tool_results]:
            m = messages[i]
            if len(m["content"]) <= 600:
                continue
            size -= len(m["content"])
            m["content"] = (m["content"][:400] + f"\n...[older result compacted ({len(m['content'])} chars); "
                            "call the tool again if you need the full output]")
            done.add(id(m))
            size += len(m["content"])
            key = call_keys.get(m.get("tool_call_id", ""))
            if key:
                seen.pop(key, None)
            if size <= a.context_budget_chars:
                break

    def _save_trace(self, turn: Turn):
        d = Path(self.cfg.agent.trace_dir)
        try:
            d.mkdir(parents=True, exist_ok=True)
            (d / f"{turn.request_id}.json").write_text(json.dumps({
                "request_id": turn.request_id, "question": turn.question, "answer": turn.answer,
                "duration_ms": round(turn.duration_ms), "llm_calls": turn.llm_calls, "tool_calls": turn.tool_calls,
                "prompt_tokens": turn.prompt_tokens, "completion_tokens": turn.completion_tokens,
                "verification": turn.verification, "plan": self.tb.plan,
                "ledger": [{**e, "content": e["content"][:2000]} for e in turn.ledger]}, indent=1, default=str))
        except OSError as e:
            log.warning("could not write trace: %s", e)


def _clf_codes(name: str, args: dict) -> list[str]:
    if name == "add_method_to_designer":
        return [args.get("clf_code", "")]
    try:
        items = json.loads(args.get("clfs_json") or "[]")
        return [i.get("code", "") for i in items if isinstance(i, dict)]
    except (json.JSONDecodeError, TypeError):
        return []
