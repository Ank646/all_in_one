"""The agent: an LLM-driven tool loop (no keyword routing, no templates).

  ask(question)   answer role  : plan -> prefetch context -> tool loop -> grounded answer w/ citations
                                 -> reviewer grounding check (optional) -> final
  code(task)      coder role   : plan -> explore exemplars -> stage edits -> verify -> repair loop
                                 -> reviewer on the diff -> final diff for human approval

Repo context is dynamic: the system prompt lists every configured repo (from repo cards) and the
conventions of the profiles in scope, so adding a repo to repos.yaml changes what the agent knows
and how it writes code without touching this file.
"""
from __future__ import annotations

import json
import logging
import time
from dataclasses import dataclass, field
from typing import Callable

from ..config import Settings
from ..llm import LLM, LLMError
from ..retrieve import Retriever, format_hits
from ..store import Store
from .tools import ToolCtx, Workspace, build_tools

log = logging.getLogger("pac_agent.agent")

SYSTEM = """You are an expert engineering assistant for the repositories listed below. You answer
questions and write code strictly grounded in these repositories and their documentation.

Repositories:
{repos}

How to work:
- Investigate with tools before answering. Use several searches with different phrasings and exact
  identifiers; follow references (get_deo / trigger_chain / graph / find_usages / read_file) until you
  understand the actual code path. Prefer reading real code over guessing.
- Ground every claim. Cite sources inline as [repo:path:Lx-y] or [repo:path:p.N] exactly as tools
  return them. If the repositories do not contain the answer, say so and say what you checked.
- Distinguish project code (editable repos) from vendor documentation/framework (docs repos).
- "Which / list all / how many" questions need EXHAUSTIVE tools (list_symbols, list_deos, global_bindings,
  grep), not search: search only returns the top few chunks. Enumerate every item the tool returns.
- Be efficient: each tool round-trip is slow. Batch independent tool calls in one turn. As soon as the
  evidence answers the question, stop investigating and answer; do not re-read what you already have.
- Be concise and concrete: names, files, binding ids, config keys, steps. Lead with the direct answer.
{mode_rules}
Conventions of the repositories in scope:
{conventions}
"""

ANSWER_RULES = """- You are in ANSWER mode: you cannot modify files. If the user wants code, show it in your answer
  (complete, following the conventions) and say which files it belongs in."""

CODE_RULES = """- You are in CODE mode. Workflow:
  1. Find 1-3 existing files that do something similar (exemplars) and read them fully.
  2. Find every place that must change (e.g. code + wiring/registration/config + i18n).
  3. Stage changes with write_file/edit_file/insert_after (only in editable repos). For XML/config
     additions (e.g. a new deoWiring block) prefer insert_after with a one-line anchor; if an edit fails
     twice, switch tools instead of retrying. Mirror exemplar structure, imports, naming, logging and
     error handling exactly. Copy indentation from the surrounding lines. For new UUIDs (deoDefinition
     uuid / deoReference deoUuid) call new_uuid; never write placeholder UUIDs.
  4. Run verify. Fix every ERROR, re-verify. Address warnings or explain why they are fine.
  5. Finish with: summary of the change, files touched, how it is wired/triggered, how to test,
     and any assumptions. Do not paste the whole diff; it is shown to the user separately."""

REVIEW_SYS = """You are a reviewer. You get a task, the agent's final output and (for code) a diff
plus verifier output. Flag ONLY real defects:
  - a claim that contradicts the cited sources, or a name/path/API that does not appear in them
  - (code) a missing piece the task explicitly requires (e.g. wiring, registration), an ERROR in the
    verifier output, or a convention violation against the exemplar files
Do NOT flag: extra but relevant detail, style or wording, things the task did not ask for, content that
may exist outside the indexed repositories, or speculation about files you cannot see. If the output
answers the task and its claims are supported, return ok.
Return ONLY JSON: {"verdict": "ok" | "revise", "issues": ["..."]}. Use "revise" only when at least one
issue is a concrete, verifiable defect; at most 3 issues."""


@dataclass
class Turn:
    question: str
    answer: str
    citations: list[str] = field(default_factory=list)
    diff: str = ""
    verify: str = ""
    steps: list[dict] = field(default_factory=list)
    review: dict = field(default_factory=dict)
    seconds: float = 0.0
    llm_calls: int = 0


class Agent:
    def __init__(self, settings: Settings, store: Store, llm: LLM, on_event: Callable | None = None,
                 max_steps: int | None = None, review: bool = True):
        self.s, self.store, self.llm = settings, store, llm
        self.R = Retriever(settings, store, llm)
        self.on_event = on_event or (lambda kind, data: None)
        self.max_steps = max_steps
        self.review = review
        self.history: list[dict] = []        # prior user/assistant turns (multi-turn chat)
        self.ws = Workspace(settings)

    # ------------------------------------------------------------------ prompts
    def _system(self, mode: str, scope: list[str]) -> str:
        repos = self.R.repo_cards_text(8000)
        by = {r.name: r for r in self.s.repos}
        conv, seen = [], set()
        for n in (scope or [r.name for r in self.s.repos]):
            p = by[n].profile
            if p.name not in seen and p.conventions:
                seen.add(p.name)
                conv.append(f"[{p.name} — applies to {', '.join(r.name for r in self.s.repos if r.profile.name == p.name)}]\n"
                            f"{p.conventions}")
        return SYSTEM.format(repos=repos, mode_rules=ANSWER_RULES if mode == "answer" else CODE_RULES,
                             conventions="\n\n".join(conv) or "(none)")

    # ------------------------------------------------------------------ public API
    def ask(self, question: str, repos: list[str] | None = None) -> Turn:
        return self._run("answer", question, repos)

    def code(self, task: str, repos: list[str] | None = None) -> Turn:
        return self._run("code", task, repos)

    # ------------------------------------------------------------------ core loop
    def _run(self, mode: str, task: str, repos: list[str] | None) -> Turn:
        t0, calls0 = time.time(), self.llm.calls
        role = "answer" if mode == "answer" else "coder"
        hist_text = "\n".join(f"{m['role']}: {m['content'][:500]}" for m in self.history[-6:])
        plan = self.R.plan(task, hist_text, repos)
        scope = self.R.expand_repos(plan.repos) if plan.repos else [r.name for r in self.s.repos]
        self.on_event("plan", {"repos": scope, "queries": plan.queries, "identifiers": plan.identifiers,
                               "intent": plan.intent})
        L = lambda key, d: self.s.limit(key, mode, d)  # noqa: E731
        max_steps = self.max_steps or L("max_steps", 24)
        # follow-ups ("which trigger runs it?") need the previous question to resolve the reference
        prev = next((m["content"] for m in reversed(self.history) if m["role"] == "user"), "")
        if prev and prev not in plan.queries:
            plan.queries.append(prev[:500])
        hits, _ = self.R.search(f"{task}\n(previous question: {prev[:300]})" if prev else task,
                                k=L("initial_k", 10), plan=plan, mode=mode)
        ctx = ToolCtx(self.s, self.store, self.R, self.ws, mode, scope, [h.cite() for h in hits])
        tools = build_tools(ctx)
        by_name = {t.name: t for t in tools}
        self.on_event("context", {"hits": [f"{h.cite()} {h.title}" for h in hits]})

        if not self.llm.available(role):
            ans = ("The model server for role '%s' (%s) is not reachable, so here is the retrieved "
                   "evidence only:\n\n%s" % (role, self.s.role(role).get("base_url"), format_hits(hits, 1200)))
            return Turn(task, ans, ctx.seen, steps=[], seconds=time.time() - t0)

        messages = [{"role": "system", "content": self._system(mode, scope)}]
        messages += self.history[-8:]
        messages.append({"role": "user", "content":
                         f"{task}\n\n<retrieved_context note='initial search results; investigate further with tools'>\n"
                         f"{format_hits(hits, 1500)}\n</retrieved_context>"})
        steps: list[dict] = []
        final = ""
        verified_since_edit = True
        nudged = False
        failed: dict[tuple, int] = {}      # identical tool call -> times it failed (stuck-loop guard)
        for step in range(max_steps):
            budget_left = max_steps - step
            if budget_left == 3:
                messages.append({"role": "user", "content": "You have 3 steps left. Wrap up: "
                                 + ("verify and finish." if mode == "code" else "give the final answer now.")})
            try:
                res = self.llm.chat(role, messages, tools=[t.schema() for t in tools])
            except LLMError as e:
                final = f"(model error: {e})"
                break
            if not res.tool_calls:
                if mode == "code" and self.ws.files and not verified_since_edit and not nudged:
                    nudged = True
                    messages.append({"role": "assistant", "content": res.content})
                    messages.append({"role": "user", "content": "You changed files after the last verify. "
                                     "Run verify and fix errors before finishing."})
                    continue
                final = res.content
                break
            messages.append({"role": "assistant", "content": res.content or "",
                             "tool_calls": [{"id": c.id, "type": "function",
                                             "function": {"name": c.name, "arguments": json.dumps(c.arguments)}}
                                            for c in res.tool_calls]})
            for c in res.tool_calls:
                t = by_name.get(c.name)
                self.on_event("tool", {"name": c.name, "args": c.arguments})
                key = (c.name, json.dumps(c.arguments, sort_keys=True, default=str))
                if t is None:
                    out = f"unknown tool '{c.name}'. Available: {sorted(by_name)}"
                elif failed.get(key, 0) >= 2:
                    out = ("this exact call already failed twice; do not repeat it. Switch approach "
                           "(e.g. insert_after with a one-line anchor, or a different search).")
                else:
                    try:
                        out = t.fn(c.arguments or {})
                    except Exception as e:
                        out = f"tool error: {type(e).__name__}: {e}"
                    if out.startswith("tool error") or (
                            c.name in ("edit_file", "insert_after") and not out.startswith(("edited", "inserted"))):
                        failed[key] = failed.get(key, 0) + 1
                if c.name in ("write_file", "edit_file", "insert_after"):
                    verified_since_edit = False
                if c.name == "verify":
                    verified_since_edit = True
                steps.append({"tool": c.name, "args": c.arguments, "result": out[:400]})
                self.on_event("result", {"name": c.name, "preview": out[:300]})
                messages.append({"role": "tool", "tool_call_id": c.id, "name": c.name, "content": out})
            messages = _compact(messages, max_chars=L("context_chars", 90_000))
        else:
            final = final or self._force_final(role, messages, mode)

        turn = Turn(task, final, list(dict.fromkeys(ctx.seen)), steps=steps)
        if mode == "code":
            from ..verify import run_verifiers
            turn.diff = self.ws.diff()
            turn.verify = run_verifiers(self.s, self.store, self.ws) if self.ws.files else ""
        do_review = self.review and (mode == "code" or self.s.limit("review_answers", mode, False))
        if do_review and final and not final.startswith("(") and self.llm.available("reviewer"):
            turn.review = self._review(mode, task, turn)
            if turn.review.get("verdict") == "revise" and turn.review.get("issues"):
                turn = self._revise(mode, role, messages, tools, by_name, turn, ctx)
        self.history += [{"role": "user", "content": task}, {"role": "assistant", "content": turn.answer}]
        turn.seconds = time.time() - t0
        turn.llm_calls = self.llm.calls - calls0
        return turn

    def _force_final(self, role: str, messages: list[dict], mode: str) -> str:
        """Step budget exhausted: one last call without tools so the user still gets an answer."""
        msgs = _compact(messages + [{"role": "user", "content": "Tool budget exhausted. Give your final "
                                     + ("summary of the staged change" if mode == "code" else "answer")
                                     + " now from the evidence above, with citations. No more tool calls."}],
                        max_chars=self.s.limit("context_chars", mode, 90_000))
        try:
            return self.llm.chat(role, msgs).content or "(stopped: step budget exhausted)"
        except LLMError as e:
            return f"(stopped: step budget exhausted; final call failed: {e})"

    # ------------------------------------------------------------------ review / revise
    def _review(self, mode: str, task: str, turn: Turn) -> dict:
        body = f"TASK:\n{task}\n\nFINAL OUTPUT:\n{turn.answer[:12000]}\n\nCITED:\n{turn.citations[:40]}"
        if mode == "code":
            body += f"\n\nDIFF:\n{turn.diff[:30000]}\n\nVERIFIER:\n{turn.verify[:4000]}"
        try:
            r = self.llm.chat_json("reviewer", [{"role": "system", "content": REVIEW_SYS},
                                                {"role": "user", "content": body}], max_tokens=1500)
            self.on_event("review", r)
            return r
        except LLMError as e:
            return {"verdict": "skipped", "issues": [str(e)]}

    def _revise(self, mode, role, messages, tools, by_name, turn: Turn, ctx) -> Turn:
        messages = messages + [{"role": "assistant", "content": turn.answer},
                               {"role": "user", "content": "A reviewer found issues:\n- "
                                + "\n- ".join(turn.review["issues"][:10])
                                + "\nVerify each point with tools only if needed. Fix only the points that are real defects "
                                + "and keep everything else as is. Reply with the complete final answer only; do not "
                                + "mention the review or list corrections."}]
        repair_role = "repair" if mode == "code" and self.llm.available("repair") else role
        for _ in range(self.s.limit("revise_steps", mode, 8)):
            try:
                res = self.llm.chat(repair_role, messages, tools=[t.schema() for t in tools])
            except LLMError:
                break
            if not res.tool_calls:
                turn.answer = res.content or turn.answer
                break
            messages.append({"role": "assistant", "content": res.content or "",
                             "tool_calls": [{"id": c.id, "type": "function",
                                             "function": {"name": c.name, "arguments": json.dumps(c.arguments)}}
                                            for c in res.tool_calls]})
            for c in res.tool_calls:
                t = by_name.get(c.name)
                try:
                    out = t.fn(c.arguments or {}) if t else f"unknown tool {c.name}"
                except Exception as e:
                    out = f"tool error: {e}"
                self.on_event("tool", {"name": c.name, "args": c.arguments, "phase": "revise"})
                messages.append({"role": "tool", "tool_call_id": c.id, "name": c.name, "content": out})
        if mode == "code":
            from ..verify import run_verifiers
            turn.diff = self.ws.diff()
            turn.verify = run_verifiers(self.s, self.store, self.ws) if self.ws.files else ""
        turn.citations = list(dict.fromkeys(ctx.seen))
        return turn


def _compact(messages: list[dict], keep_last: int = 8, max_chars: int = 90_000) -> list[dict]:
    """Keep the context bounded: shrink old tool outputs first (they can be re-fetched)."""
    total = sum(len(m.get("content") or "") for m in messages)
    if total <= max_chars:
        return messages
    out = []
    n = len(messages)
    for i, m in enumerate(messages):
        if m.get("role") == "tool" and i < n - keep_last and len(m.get("content") or "") > 600:
            m = {**m, "content": m["content"][:500] + "\n…[older tool output truncated; call the tool again if needed]"}
        out.append(m)
    return out
