"""
Run the test questions in tests/eval_questions.yaml against the real agent and score them.

    PYTHONPATH=src python scripts/run_eval.py                 # all questions
    PYTHONPATH=src python scripts/run_eval.py --only Q01 Q07  # some
    PYTHONPATH=src python scripts/run_eval.py --mode legacy_single   # compare with old pipeline

Writes a report to traces/eval_<timestamp>.md (answers + pass/fail per check).
Questions containing <PUT_...> placeholders are skipped until you fill them in.
"""
import argparse
import json
import sys
import time
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "src"))

from opcenter_mvp.agents.loop import run_agent_loop  # noqa: E402
from opcenter_mvp.config import load_config  # noqa: E402
from opcenter_mvp.mcp_client import MCPClient  # noqa: E402


def score(q, result, elapsed):
    ans = (result.get("answer") or "").lower()
    tools = {c.get("tool") for c in result.get("tool_calls", [])}
    fails = []
    for s in q.get("must_contain", []):
        if s.lower() not in ans:
            fails.append(f"missing '{s}'")
    if q.get("any_of") and not any(s.lower() in ans for s in q["any_of"]):
        fails.append(f"none of {q['any_of']}")
    for s in q.get("must_not", []):
        if s.lower() in ans:
            fails.append(f"contains forbidden '{s}'")
    if q.get("must_use") and not tools & set(q["must_use"]):
        fails.append(f"did not call any of {q['must_use']} (called: {sorted(t for t in tools if t)})")
    if q.get("max_seconds") and elapsed > q["max_seconds"]:
        fails.append(f"slow: {elapsed:.0f}s > {q['max_seconds']}s")
    return fails


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--file", default=str(ROOT / "tests" / "eval_questions.yaml"))
    ap.add_argument("--only", nargs="*")
    ap.add_argument("--mode", default="orchestrator")
    args = ap.parse_args()

    qs = yaml.safe_load(open(args.file))["questions"]
    if args.only:
        qs = [q for q in qs if q["id"] in args.only]

    config = load_config()
    mcp = MCPClient(config)
    mcp.start()
    lines, passed, ran = [f"# Eval run {time.strftime('%Y-%m-%d %H:%M')} mode={args.mode}\n"], 0, 0
    try:
        for q in qs:
            if "<PUT_" in q["question"]:
                print(f"{q['id']}  SKIP (fill in the placeholder in {Path(args.file).name})")
                lines.append(f"## {q['id']} SKIPPED - placeholder not filled\n")
                continue
            ran += 1
            print(f"{q['id']}  {q['question'][:70]} ...", flush=True)
            t = time.time()
            res = run_agent_loop(q["question"], config=config, mcp_client=mcp, agent_mode=args.mode,
                                 history=q.get("history"))
            el = time.time() - t
            fails = score(q, res, el)
            md = res.get("metadata", {})
            timing = md.get("timing", {})
            status = "PASS" if not fails else "FAIL"
            passed += not fails
            print(f"     {status}  {el:.1f}s  llm_calls={timing.get('llm_calls', '?')} "
                  f"tools={len(res.get('tool_calls', []))}" + ("" if not fails else "  -> " + "; ".join(fails)))
            lines += [f"## {q['id']} {status} ({el:.1f}s, LLM calls {timing.get('llm_calls', '?')}, "
                      f"tools {len(res.get('tool_calls', []))})",
                      f"**Q:** {q['question']}\n",
                      f"**Required:** {q.get('required_answer', '').strip()}\n",
                      *(f"- FAIL: {f}" for f in fails),
                      f"\n**Plan:** {json.dumps(md.get('plan', []))}",
                      "**Tools:** " + ", ".join(f"{c['tool']}({'ok' if c['ok'] else 'FAIL'})"
                                                for c in res.get("tool_calls", [])),
                      "\n**Answer:**\n", res.get("answer", ""), "\n---\n"]
    finally:
        mcp.stop()

    out = ROOT / "traces" / f"eval_{time.strftime('%Y%m%d_%H%M%S')}.md"
    out.parent.mkdir(exist_ok=True)
    out.write_text("\n".join(lines), encoding="utf-8")
    print(f"\n{passed}/{ran} passed. Report: {out}")


if __name__ == "__main__":
    main()
