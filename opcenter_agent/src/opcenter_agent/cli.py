"""Command-line interface (REPL) for the Opcenter agent."""
from __future__ import annotations

import argparse
import json
import logging
import sys
import time

from .agent import Agent, Events
from .catalog import Catalog
from .config import load_config
from .llm import build_llm
from .mcp_client import MCPClient
from .tools import ToolBox

DIM, BOLD, CYAN, GREEN, RED, YEL, RST = "\033[2m", "\033[1m", "\033[36m", "\033[32m", "\033[31m", "\033[33m", "\033[0m"

HELP = """Commands:
  /tools        list tools currently exposed (and on-demand groups)
  /trace        show the tool ledger of the last answer
  /plan         show the last plan
  /stats        timings / token usage of the last answer
  /reset        clear conversation memory
  /verbose      toggle showing tool arguments and model reasoning
  /exit         quit"""


def _short(d: dict, n: int = 140) -> str:
    s = json.dumps(d, ensure_ascii=False)
    return s if len(s) <= n else s[:n] + "…"


def build(config_path: str | None, verbose: bool):
    cfg = load_config(config_path)
    state = {"verbose": verbose}

    def approve(name, args, summary):
        print(f"\n{YEL}{BOLD}⚠ Approval required:{RST} {name}\n{DIM}{summary}{RST}")
        try:
            ans = input(f"{YEL}Apply this change? [y/N] {RST}").strip().lower()
        except EOFError:
            ans = ""
        return ans in ("y", "yes")

    def on_plan(steps):
        print(f"{CYAN}  plan:{RST}")
        mark = {"done": "✔", "in_progress": "▸", "skipped": "–"}
        for s in steps:
            print(f"{CYAN}    {mark.get(s.get('status'), '○')} {s.get('step')}{RST}")

    def on_tool_start(name, args):
        print(f"{DIM}  → {name} {_short(args) if state['verbose'] else ''}{RST}")

    def on_tool_end(o):
        tag = f"{GREEN}ok{RST}" if o.ok else (f"{YEL}blocked{RST}" if o.blocked else f"{RED}error{RST}")
        extra = " (cached)" if o.cached else ""
        print(f"{DIM}    ← {o.name}: {RST}{tag}{DIM} {o.latency_ms:.0f} ms{extra}{RST}")
        if state["verbose"] or not o.ok:
            print(f"{DIM}      {o.content[:300].replace(chr(10), ' ')}{RST}")

    def on_thinking(text):
        if state["verbose"] and text:
            print(f"{DIM}  💭 {text[:400].replace(chr(10), ' ')}{RST}")

    def on_status(s):
        if s != "thinking":
            print(f"{DIM}  … {s}{RST}")

    t0 = time.time()
    mcp = MCPClient(cfg.mcp).start()
    catalog = Catalog.load(cfg.mcp.sqlite_path) if cfg.mcp.sqlite_path else None
    tb = ToolBox(mcp, catalog, cfg.agent, approve).build()
    llm = build_llm(cfg.llm)
    vllm = build_llm(cfg.fast_llm) if cfg.fast_llm else None
    agent = Agent(cfg, llm, tb, Events(on_plan, on_tool_start, on_tool_end, on_thinking, on_status), vllm)
    print(f"{DIM}ready in {time.time() - t0:.1f}s — {len(mcp.tools)} MCP tools, "
          f"catalog: {len(catalog.tables) if catalog else 0} tables; model: {cfg.llm.model} @ {cfg.llm.base_url}{RST}")
    return agent, mcp, state


def main(argv=None):
    ap = argparse.ArgumentParser(description="Opcenter MES AI agent")
    ap.add_argument("-c", "--config", default=None)
    ap.add_argument("-q", "--question", help="ask a single question and exit")
    ap.add_argument("-v", "--verbose", action="store_true")
    ap.add_argument("--log", default="WARNING")
    args = ap.parse_args(argv)
    logging.basicConfig(level=args.log.upper(), format="%(levelname)s %(name)s: %(message)s")

    agent, mcp, state = build(args.config, args.verbose)
    try:
        if args.question:
            _answer(agent, args.question)
            return
        print(f"{BOLD}Opcenter Agent{RST} — ask about CDOs, CLFs, SQL, data, troubleshooting. /help for commands.")
        while True:
            try:
                q = input(f"\n{BOLD}> {RST}").strip()
            except (EOFError, KeyboardInterrupt):
                print()
                break
            if not q:
                continue
            if q.startswith("/"):
                if not _command(q, agent, state):
                    break
                continue
            _answer(agent, q)
    finally:
        mcp.close()


def _answer(agent: Agent, q: str):
    try:
        t = agent.ask(q)
    except KeyboardInterrupt:
        print(f"{YEL}interrupted{RST}")
        return
    except Exception as e:  # noqa: BLE001
        print(f"{RED}error: {type(e).__name__}: {e}{RST}")
        return
    print(f"\n{t.answer}\n")
    print(f"{DIM}[{t.duration_ms / 1000:.1f}s · {t.llm_calls} LLM calls · {t.tool_calls} tool calls · "
          f"{t.prompt_tokens}+{t.completion_tokens} tokens · {t.request_id}]{RST}")


def _command(cmd: str, agent: Agent, state) -> bool:
    c = cmd.split()[0].lower()
    if c in ("/exit", "/quit"):
        return False
    if c == "/help":
        print(HELP)
    elif c == "/reset":
        agent.reset()
        print("conversation cleared")
    elif c == "/verbose":
        state["verbose"] = not state["verbose"]
        print(f"verbose = {state['verbose']}")
    elif c == "/tools":
        for t in agent.tb.exposed():
            print(f"  {t['name']}")
        print(f"on-demand groups: {', '.join(agent.tb.available_groups())}")
    elif c == "/plan":
        for s in agent.tb.plan:
            print(f"  [{s.get('status')}] {s.get('step')}")
    elif c == "/trace" and agent.last:
        for e in agent.last.ledger:
            print(f"  {'✔' if e['ok'] else '✘'} {e['name']} {_short(e['args'], 200)}  {e['latency_ms']} ms")
        if agent.last.verification:
            print("  verifier issues:", *agent.last.verification, sep="\n    ")
    elif c == "/stats" and agent.last:
        t = agent.last
        print(f"  {t.duration_ms:.0f} ms, llm={t.llm_calls}, tools={t.tool_calls}, tokens={t.prompt_tokens}+{t.completion_tokens}")
    else:
        print(HELP)
    return True


if __name__ == "__main__":
    sys.exit(main())
