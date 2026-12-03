"""Evaluation over eval/questions.yaml.

  retrieval-only  no answer model needed: runs the search pipeline (planner + embed + rerank are
                  used if their servers are up, otherwise BM25 + symbols + graph) and scores
                  recall@k = fraction of `expect.paths` found among the top-k hit paths.
  full            runs the agent (ask / code / multi-turn) and grades:
                    facts      every fact (or one of its alternatives) appears in the answer
                    citations  some expected path appears in the cited sources
                    absent     the answer admits the repos do not contain it
                    code       diff touches diff_paths, contains diff_has, verifiers report 0 errors

Grading is deliberately mechanical (substring checks) so runs are comparable over time; read the
saved answers in the report for quality.
"""
from __future__ import annotations

import json
import re
import time
from dataclasses import asdict, dataclass, field
from pathlib import Path

import yaml

ABSENT_RX = re.compile(r"(not (found|present|contain|in the (indexed )?repo)|no (such|mention|evidence|information|"
                       r"reference|DEO|results?)|does(n't| not) (exist|contain|appear|mention)|could(n't| not) find|"
                       r"unable to find|isn't (in|part)|there is no)", re.I)


@dataclass
class Result:
    id: str
    kind: str
    mode: str
    passed: bool
    score: float
    checks: dict = field(default_factory=dict)
    seconds: float = 0.0
    answer: str = ""
    citations: list = field(default_factory=list)
    error: str = ""


def load_questions(path: Path, only: list[str] | None = None) -> list[dict]:
    qs = (yaml.safe_load(path.read_text()) or {}).get("questions") or []
    if only:
        qs = [q for q in qs if q["id"] in only or q.get("kind") in only]
    return qs


def _fact_ok(answer: str, fact) -> bool:
    alts = fact if isinstance(fact, list) else [fact]
    a = answer.lower()
    return any(str(x).lower() in a for x in alts)


def _paths_ok(paths: list[str], got: list[str]) -> tuple[int, int]:
    found = sum(1 for p in paths if any(p in g for g in got))
    return found, len(paths)


def run_retrieval(settings, store, llm, qs, k: int = 10, use_plan: bool = True) -> list[Result]:
    from .retrieve import Retriever
    R = Retriever(settings, store, llm)
    out = []
    for q in qs:
        exp = q.get("expect") or {}
        paths = exp.get("paths") or []
        if not paths:
            continue
        text = (q.get("turns") or [q.get("question")])[-1]
        t0 = time.time()
        try:
            hits, _ = R.search(text, k=k, use_plan=use_plan, mode=q.get("mode", "ask") == "code" and "code" or "answer")
            got = [h.path for h in hits]
            f, n = _paths_ok(paths, got)
            out.append(Result(q["id"], q.get("kind", ""), "retrieval", f > 0, f / n,
                              {"recall": f"{f}/{n}", "top": got[:k]}, time.time() - t0))
        except Exception as e:
            out.append(Result(q["id"], q.get("kind", ""), "retrieval", False, 0.0, {}, time.time() - t0,
                              error=f"{type(e).__name__}: {e}"))
    return out


def run_full(settings, store, llm, qs, review: bool = True, on_event=None) -> list[Result]:
    from .agent.loop import Agent
    from .verify import run_verifiers
    out = []
    for q in qs:
        exp = q.get("expect") or {}
        mode = q.get("mode", "ask")
        ag = Agent(settings, store, llm, on_event=on_event, review=review)
        t0 = time.time()
        try:
            turn = None
            for t in q.get("turns") or [q["question"]]:
                turn = ag.code(t) if mode == "code" else ag.ask(t)
            checks: dict = {}
            scores = []
            if exp.get("facts"):
                ok = [_fact_ok(turn.answer, f) for f in exp["facts"]]
                checks["facts"] = f"{sum(ok)}/{len(ok)}"
                checks["missing_facts"] = [f for f, o in zip(exp["facts"], ok) if not o]
                scores.append(sum(ok) / len(ok))
            if exp.get("paths") and mode != "code":
                f, n = _paths_ok(exp["paths"], turn.citations)
                checks["citations"] = f"{f}/{n}"
                scores.append(1.0 if f else 0.0)
            if exp.get("absent"):
                ok = bool(ABSENT_RX.search(turn.answer))
                checks["admits_absent"] = ok
                scores.append(1.0 if ok else 0.0)
            if mode == "code":
                diff = turn.diff or ""
                dp = [p for p in exp.get("diff_paths", []) if p in diff]
                dh = [s for s in exp.get("diff_has", []) if s in diff]
                checks["diff_paths"] = f"{len(dp)}/{len(exp.get('diff_paths', []))}"
                checks["diff_has"] = f"{len(dh)}/{len(exp.get('diff_has', []))}"
                scores += [len(dp) / max(1, len(exp.get("diff_paths", []))),
                           len(dh) / max(1, len(exp.get("diff_has", [])))]
                if exp.get("verify_clean"):
                    v = run_verifiers(settings, store, ag.ws) if ag.ws.files else "no changes"
                    ok = bool(re.search(r"\b0 error\(s\)", v.splitlines()[0]))
                    checks["verify_clean"] = ok
                    scores.append(1.0 if ok else 0.0)
                checks["diff"] = diff[:4000]
            score = sum(scores) / len(scores) if scores else 0.0
            out.append(Result(q["id"], q.get("kind", ""), mode, score >= 0.75, round(score, 3), checks,
                              time.time() - t0, turn.answer, turn.citations[:30]))
        except Exception as e:
            out.append(Result(q["id"], q.get("kind", ""), mode, False, 0.0, {}, time.time() - t0,
                              error=f"{type(e).__name__}: {e}"))
    return out


def report(results: list[Result], data_dir: Path, label: str) -> tuple[Path, str]:
    ts = time.strftime("%Y%m%d-%H%M%S")
    path = data_dir / f"eval-{label}-{ts}.json"
    path.write_text(json.dumps([asdict(r) for r in results], indent=1))
    by: dict[str, list[Result]] = {}
    for r in results:
        by.setdefault(r.kind, []).append(r)
    lines = [f"{'id':<28} {'kind':<9} {'pass':<5} {'score':>5}  checks"]
    for r in results:
        c = {k: v for k, v in r.checks.items() if k not in ("diff", "top")}
        lines.append(f"{r.id:<28} {r.kind:<9} {'yes' if r.passed else 'NO':<5} {r.score:>5.2f}  "
                     f"{json.dumps(c)[:150]}{'  ERROR ' + r.error if r.error else ''}")
    lines.append("")
    for k, rs in sorted(by.items()):
        lines.append(f"{k:<10} {sum(r.passed for r in rs)}/{len(rs)} passed, mean score "
                     f"{sum(r.score for r in rs) / len(rs):.2f}")
    n = len(results)
    lines.append(f"TOTAL      {sum(r.passed for r in results)}/{n} passed"
                 + (f", mean score {sum(r.score for r in results) / n:.2f}" if n else ""))
    lines.append(f"report: {path}")
    return path, "\n".join(lines)
