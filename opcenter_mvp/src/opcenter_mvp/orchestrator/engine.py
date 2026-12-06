"""
Orchestrator: plan -> parallel act loop -> deterministic checks -> answer.

LLM call budget (typical):
  fast path               : 0 calls
  simple lookup           : 2 calls (plan+tools, answer)
  multi-part / dependent  : 3-5 calls
Hard limits come from config `orchestrator` (max_turns, max_tool_calls, time budget).
"""
from __future__ import annotations

import json
import logging
import time
from typing import Any, Callable, Dict, List, Optional

from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient, ToolResult
from opcenter_mvp.orchestrator.checks import check_answer
from opcenter_mvp.orchestrator.fast_path import try_fast_path
from opcenter_mvp.orchestrator.prompt import PLAN_TOOL, SYSTEM_PROMPT
from opcenter_mvp.orchestrator.render import render
from opcenter_mvp.orchestrator.tools import LIVE_TOOLS, Evidence, ToolBox

logger = logging.getLogger(__name__)

DEFAULTS = {
    "max_turns": 8,            # LLM turns that may call tools
    "max_tool_calls": 30,      # total tool executions per question
    "max_repairs": 1,          # extra turns after deterministic checks fail
    "time_budget_s": 150,      # stop gathering and answer after this
    "result_chars": 16000,     # per tool result shown to the model
    "context_chars": 120000,   # total tool-result chars kept in the conversation
    "history_turns": 3,        # previous Q/A pairs carried into a new question
    "fast_path": True,
    "parallel_workers": 6,
}


class Orchestrator:
    def __init__(self, config: Dict[str, Any], mcp_client: MCPClient):
        self.config = config or {}
        self.mcp = mcp_client
        self.opts = {**DEFAULTS, **(self.config.get("orchestrator") or {})}
        prof = (self.config.get("profiles") or {}).get("ticketing") or {}
        self.model = prof.get("model") or (self.config.get("llm_gateway") or {}).get("model") or None
        self.max_tokens = max(int(prof.get("max_tokens") or 0), 8192)
        self.temperature = prof.get("temperature", 0.0) if prof.get("temperature") is not None else 0.0
        self.reasoning = prof.get("reasoning") or None
        self.tools = ToolBox(mcp_client, self.config, max_workers=int(self.opts["parallel_workers"]))

    # ------------------------------------------------------------------ API
    def answer(
        self,
        question: str,
        history: Optional[List[Dict[str, str]]] = None,
        on_thinking: Optional[Callable] = None,
        on_tool_start: Optional[Callable] = None,
        on_tool_complete: Optional[Callable] = None,
        on_tool_call: Optional[Callable] = None,
        on_final: Optional[Callable] = None,
        on_stage: Optional[Callable] = None,
    ) -> Dict[str, Any]:
        t0 = time.time()
        stats = {"llm_calls": 0, "llm_s": 0.0, "tool_s": 0.0}
        evidence: List[Evidence] = []
        plan: List[str] = []
        stages: List[str] = []
        step_history: List[Dict[str, Any]] = []

        def stage(name: str, **snap):
            stages.append(name)
            detail = {"stage": name, "timestamp": time.time(), "state_snapshot": snap}
            step_history.append(detail)
            if on_stage:
                _safe(on_stage, name, {}, detail)

        def tool_done(ev: Evidence):
            stats["tool_s"] += ev.elapsed_s
            if on_tool_complete:
                summary = (f"{'cached ' if ev.cached else ''}{ev.elapsed_s:.1f}s"
                           + (" (empty)" if ev.empty else "") + ("" if ev.ok else f" {ev.error[:120]}"))
                _safe(on_tool_complete, ev.tool, ev.ok, summary)
            if on_tool_call:
                _safe(on_tool_call, ev.tool, ev.args, ToolResult(ok=ev.ok, data=ev.data, error=ev.error))

        # ---- 0. fast path (no LLM) ----------------------------------------
        if self.opts["fast_path"] and not history:
            fp = None
            try:
                fp = try_fast_path(question, self.tools)
            except Exception as e:
                logger.warning("fast path error, falling back: %s", e)
            if fp:
                for ev in fp["evidence"]:
                    tool_done(ev)
                stage("fast_path", intent=fp["kind"], tool_call_count=len(fp["evidence"]))
                return self._result(fp["answer"], fp["evidence"], plan, stages, step_history, stats, t0,
                                    mode="fast_path", on_final=on_final)

        # ---- 1..3. plan + act loop ----------------------------------------
        tool_defs = [PLAN_TOOL] + self.tools.definitions()
        valid_names = {d["name"] for d in tool_defs}
        messages: List[Dict[str, Any]] = [{"role": "system", "content": SYSTEM_PROMPT}]
        for h in (history or [])[-int(self.opts["history_turns"]):]:
            if h.get("user") and h.get("assistant"):
                messages.append({"role": "user", "content": h["user"]})
                messages.append({"role": "assistant", "content": _clip(h["assistant"], 4000)})
        messages.append({"role": "user", "content": question})

        seen_calls: Dict[str, str] = {}
        answer_text = ""
        repairs = 0
        turn = 0
        forced_reason = ""
        forced_empty_retries = 0

        while True:
            turn += 1
            out_of_budget = (turn > int(self.opts["max_turns"])
                             or len(evidence) >= int(self.opts["max_tool_calls"])
                             or time.time() - t0 > float(self.opts["time_budget_s"]))
            if out_of_budget and not forced_reason:
                forced_reason = "budget"
                messages.append({"role": "user", "content": (
                    "Tool budget reached. Write the final answer now from the evidence above. "
                    "Clearly list anything you could not verify.")})

            if on_thinking:
                _safe(on_thinking, f"Turn {turn}: thinking" + (" (final answer)" if forced_reason else ""))
            res = self._llm(messages, None if forced_reason else tool_defs, stats)
            if res is None:
                answer_text = answer_text or self._fallback_answer(question, evidence,
                                                                   "The language model could not be reached.")
                break
            if forced_reason and res.tool_calls:
                # No tools are offered on a forced turn; never leave unanswered tool_calls in history.
                res.tool_calls = []
            messages.append(_assistant_msg(res))

            if not res.tool_calls or forced_reason:
                draft = (res.content or "").strip()
                if not draft:
                    if not forced_reason or forced_empty_retries < 1:
                        forced_empty_retries += 0 if not forced_reason else 1
                        messages.append({"role": "user", "content": "Write the final answer now, as text."})
                        forced_reason = forced_reason or "empty"
                        continue
                    answer_text = answer_text or self._fallback_answer(
                        question, evidence, "The model returned no final text.")
                    break
                gaps = check_answer(draft, evidence, plan, question,
                                    live_available=bool(valid_names & {"run_sql", "modeling_get"}))
                if gaps and repairs < int(self.opts["max_repairs"]) and not forced_reason:
                    repairs += 1
                    stage("check", validation_errors=gaps)
                    messages.append({"role": "user", "content": (
                        "Before this answer can be shown, fix these problems:\n- " + "\n- ".join(gaps)
                        + "\nCall the needed tools, then give the corrected complete answer.")})
                    answer_text = draft
                    continue
                answer_text = draft or answer_text
                if gaps:
                    answer_text += ("\n\n> ⚠️ Not fully verified: " + " ".join(g.split("\n")[0] for g in gaps))
                break

            # ---- execute tool calls of this turn in parallel ---------------
            calls, replies = [], {}
            for tc in res.tool_calls:
                fn = tc.get("function") or {}
                name = fn.get("name", "")
                call_id = tc.get("id") or f"call_{turn}_{len(calls)}_{name}"
                tc["id"] = call_id
                args = _parse_args(fn.get("arguments"))
                if name == "plan":
                    subs = args.get("sub_questions") or []
                    if isinstance(subs, str):
                        subs = [subs]
                    plan = [str(s).strip() for s in subs if str(s).strip()][:8]
                    stage("plan", sub_questions=plan)
                    replies[call_id] = "Plan recorded:\n" + "\n".join(f"{i}. {s}" for i, s in enumerate(plan, 1))
                    continue
                if name not in valid_names:
                    replies[call_id] = f"ERROR: unknown tool '{name}'."
                    continue
                key = f"{name}:{json.dumps(args, sort_keys=True, default=str)}"
                if key in seen_calls and name not in LIVE_TOOLS:
                    replies[call_id] = (f"Already called - see {seen_calls[key]} above. "
                                        f"Use that result or change the arguments.")
                    continue
                calls.append((call_id, name, args, key))

            remaining = int(self.opts["max_tool_calls"]) - len(evidence)
            skipped = calls[remaining:] if remaining < len(calls) else []
            calls = calls[:max(remaining, 0)]
            for call_id, *_ in skipped:
                replies[call_id] = "SKIPPED: tool budget exhausted."

            if calls:
                stage("tools", tool_call_count=len(calls), turn=turn)
                evs = self.tools.run_many([(n, a) for _, n, a, _ in calls],
                                          on_start=on_tool_start, on_done=tool_done)
                budget = self._result_budget(len(calls), evidence)
                for (call_id, name, args, key), ev in zip(calls, evs):
                    seen_calls[key] = ev.id
                    evidence.append(ev)
                    replies[call_id] = _format_evidence(ev, budget)

            for tc in res.tool_calls:
                messages.append({"role": "tool", "tool_call_id": tc["id"],
                                 "content": replies.get(tc["id"], "ok")})

        stage("answer", findings_count=len(evidence), tool_call_count=len(evidence),
              sub_questions=plan, answer_length=len(answer_text))
        return self._result(answer_text, evidence, plan, stages, step_history, stats, t0,
                            mode="orchestrator", on_final=on_final)

    # ------------------------------------------------------------ helpers
    def _llm(self, messages, tools, stats):
        t = time.time()
        try:
            res = call_llm(messages=messages, tools=tools or None, model=self.model,
                           max_tokens=self.max_tokens, temperature=self.temperature,
                           reasoning=self.reasoning)
        except Exception as e:
            logger.error("LLM call failed: %s", e)
            return None
        finally:
            stats["llm_calls"] += 1
            stats["llm_s"] += time.time() - t
        return res

    def _result_budget(self, n_calls: int, evidence: List[Evidence]) -> int:
        per = int(self.opts["result_chars"])
        total = int(self.opts["context_chars"])
        used = sum(min(per, len(json.dumps(e.data, default=str)) if e.data is not None else 0) for e in evidence)
        left = max(total - used, 4000 * n_calls)
        return max(3000, min(per, left // max(n_calls, 1)))

    def _fallback_answer(self, question: str, evidence: List[Evidence], why: str) -> str:
        ok = [e for e in evidence if e.ok and not e.empty]
        if not ok:
            return f"{why} No evidence was gathered for: {question}"
        parts = [f"{why} Raw evidence gathered so far:"]
        for e in ok:
            parts.append(f"\n**[{e.id}] {e.tool}({_args_str(e.args)})**\n```\n{render(e.data, 3000)}\n```")
        return "\n".join(parts)

    def _result(self, answer, evidence, plan, stages, step_history, stats, t0, mode, on_final):
        if on_final:
            _safe(on_final, answer)
        elapsed = time.time() - t0
        ledger = [{"step": i + 1, "id": e.id, "tool": e.tool, "args": e.args, "ok": e.ok,
                   "data": e.data if e.ok else None, "error": e.error or None, "empty": e.empty,
                   "cached": e.cached, "elapsed_s": round(e.elapsed_s, 2), "truncated": False}
                  for i, e in enumerate(evidence)]
        failed = [f"{e.id} {e.tool}: {e.error}" for e in evidence if not e.ok]
        return {
            "answer": answer,
            "tool_calls": ledger,
            "steps": len(stages),
            "step_history": step_history,
            "usage": {"model_calls": stats["llm_calls"]},
            "metadata": {
                "mode": mode,
                "intent": "fast_path" if mode == "fast_path" else ("multi_part" if len(plan) > 1 else "single"),
                "plan": plan,
                "stages": stages,
                "confidence": _confidence(evidence),
                "validation_errors": [],
                "failed_tool_calls": failed,
                "timing": {"total_s": round(elapsed, 2), "llm_s": round(stats["llm_s"], 2),
                           "tool_s": round(stats["tool_s"], 2), "llm_calls": stats["llm_calls"]},
            },
        }


# ---------------------------------------------------------------------------

def _assistant_msg(res) -> Dict[str, Any]:
    msg: Dict[str, Any] = {"role": "assistant", "content": res.content or ""}
    if res.tool_calls:
        msg["tool_calls"] = res.tool_calls
    return msg


def _parse_args(raw: Any) -> Dict[str, Any]:
    if isinstance(raw, dict):
        return raw
    if not raw:
        return {}
    try:
        v = json.loads(raw)
        return v if isinstance(v, dict) else {}
    except (json.JSONDecodeError, TypeError):
        return {}


def _args_str(args: Dict[str, Any]) -> str:
    s = ", ".join(f"{k}={json.dumps(v, default=str)}" for k, v in args.items())
    return s if len(s) < 200 else s[:197] + "..."


def _format_evidence(ev: Evidence, budget: int) -> str:
    head = f"[{ev.id}] {ev.tool}({_args_str(ev.args)})"
    if not ev.ok:
        return f"{head} -> ERROR: {ev.error}"
    if ev.empty:
        return f"{head} -> EMPTY: nothing found. Try a wildcard search or a different name."
    return f"{head} ->\n{render(ev.data, budget)}"


def _confidence(evidence: List[Evidence]) -> float:
    if not evidence:
        return 0.0
    good = sum(1 for e in evidence if e.ok and not e.empty)
    return round(good / len(evidence), 2)


def _clip(s: str, n: int) -> str:
    return s if len(s) <= n else s[:n] + " …"


def _safe(fn: Callable, *a):
    try:
        fn(*a)
    except Exception as e:
        logger.debug("callback failed: %s", e)
