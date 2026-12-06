"""Run the golden set against the configured model and score it deterministically.

usage: python eval/run_eval.py [-c config.yaml] [--only id1,id2] [--out eval/results.json]
"""
from __future__ import annotations

import argparse
import json
import re
import sys
import time
from pathlib import Path

import yaml

from opcenter_agent.agent import Agent
from opcenter_agent.catalog import Catalog
from opcenter_agent.config import load_config
from opcenter_agent.llm import build_llm
from opcenter_agent.mcp_client import MCPClient
from opcenter_agent.tools import ToolBox
from opcenter_agent import sqltools

SQL_BLOCK = re.compile(r"```sql[^\n]*\n(.*?)```", re.S | re.I)


def score(case: dict, turn, catalog) -> list[str]:
    fails = []
    called = [e["name"] for e in turn.ledger]
    ans = turn.answer.lower()
    for t in case.get("must_call", []):
        if t not in called:
            fails.append(f"did not call {t}")
    anyof = case.get("must_call_any")
    if anyof and not any(t in called for t in anyof):
        fails.append(f"called none of {anyof}")
    for s in case.get("must_mention", []):
        if s.lower() not in ans:
            fails.append(f"answer missing '{s}'")
    for s in case.get("must_not_mention", []):
        if s.lower() in ans:
            fails.append(f"answer contains forbidden '{s}'")
    if case.get("sql_valid") and catalog:
        blocks = SQL_BLOCK.findall(turn.answer)
        if not blocks:
            fails.append("no ```sql block in answer")
        for b in blocks:
            v = sqltools.validate(b, catalog)
            if not v["valid"]:
                fails.append("invalid SQL: " + "; ".join(v["errors"][:2]))
    return fails


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("-c", "--config")
    ap.add_argument("--cases", default=str(Path(__file__).with_name("golden.yaml")))
    ap.add_argument("--only")
    ap.add_argument("--out", default=str(Path(__file__).with_name("results.json")))
    args = ap.parse_args(argv)

    cfg = load_config(args.config)
    cases = yaml.safe_load(Path(args.cases).read_text())["cases"]
    if args.only:
        keep = set(args.only.split(","))
        cases = [c for c in cases if c["id"] in keep]

    mcp = MCPClient(cfg.mcp).start()
    catalog = Catalog.load(cfg.mcp.sqlite_path) if cfg.mcp.sqlite_path else None
    llm = build_llm(cfg.llm)
    vllm = build_llm(cfg.fast_llm) if cfg.fast_llm else None
    results = []
    try:
        for case in cases:
            answer_for_writes = case.get("approve", "n").lower().startswith("y")
            tb = ToolBox(mcp, catalog, cfg.agent, lambda n, a, s: answer_for_writes).build()
            agent = Agent(cfg, llm, tb, verifier_llm=vllm)
            if case.get("max_steps"):
                agent.cfg.agent.max_steps = case["max_steps"]
            t0 = time.time()
            try:
                turn = agent.ask(case["question"])
                fails = score(case, turn, catalog)
                row = {"id": case["id"], "kind": case.get("kind"), "pass": not fails, "fails": fails,
                       "seconds": round(time.time() - t0, 1), "llm_calls": turn.llm_calls,
                       "tool_calls": turn.tool_calls, "tools": [e["name"] for e in turn.ledger],
                       "tokens": turn.prompt_tokens + turn.completion_tokens,
                       "repairs": len(turn.verification), "answer": turn.answer, "trace": turn.request_id}
            except Exception as e:  # noqa: BLE001
                row = {"id": case["id"], "kind": case.get("kind"), "pass": False,
                       "fails": [f"exception: {type(e).__name__}: {e}"], "seconds": round(time.time() - t0, 1)}
            results.append(row)
            mark = "PASS" if row["pass"] else "FAIL"
            print(f"{mark} {row['id']:<28} {row['seconds']:>6}s  " + ("; ".join(row["fails"]) if row["fails"] else ""))
    finally:
        mcp.close()

    n = len(results)
    passed = sum(r["pass"] for r in results)
    secs = sorted(r["seconds"] for r in results)
    print(f"\n{passed}/{n} passed · median {secs[n // 2] if n else 0}s · max {secs[-1] if n else 0}s")
    Path(args.out).write_text(json.dumps({"model": cfg.llm.model, "provider": cfg.llm.provider,
                                          "passed": passed, "total": n, "results": results}, indent=1))
    return 0 if passed == n else 1


if __name__ == "__main__":
    sys.exit(main())
