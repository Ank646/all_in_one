"""pac-agent CLI.

  pac-agent doctor                  check every model endpoint + repo paths
  pac-agent repos                   list configured repos (profile, path, index stats)
  pac-agent add-repo NAME PATH      register a repo (profile auto-detected) in repos.local.yaml
  pac-agent ingest [--repo R] [--force] [--no-embed]
  pac-agent search "query" [--repo R] [--kind K] [--no-plan]
  pac-agent ask "question" [--repo R]
  pac-agent code "task" [--repo R] [--apply]
  pac-agent chat                    interactive multi-turn (/code <task>, /diff, /apply, /reset)
  pac-agent eval [--retrieval-only] [--only ids|kinds] [-k N]
"""
from __future__ import annotations

import argparse
import json
import logging
import sys
import time

import yaml

from .config import detect_profile, load_settings
from .llm import LLM, LLMError
from .store import Store


def _ctx():
    s = load_settings()
    return s, Store(s.data_dir / "index.db"), LLM(s)


def _printer(verbose: bool):
    def ev(kind, data):
        if kind == "plan":
            print(f"  · plan: repos={data['repos']} intent={data['intent']}", file=sys.stderr)
            if verbose:
                for q in data["queries"][1:]:
                    print(f"      q: {q[:140]}", file=sys.stderr)
        elif kind == "tool":
            a = json.dumps(data["args"])[:160]
            print(f"  · {data['name']}({a})", file=sys.stderr)
        elif kind == "result" and verbose:
            print(f"      → {data['preview'][:200]!r}", file=sys.stderr)
        elif kind == "review":
            print(f"  · review: {data.get('verdict')} {data.get('issues', [])[:3]}", file=sys.stderr)
    return ev


def cmd_doctor(a):
    s, st, llm = _ctx()
    print(f"config: {s.cdir}\ndata:   {s.data_dir}\n")
    for r in s.repos:
        print(f"repo  {r.name:<14} {'ok ' if r.path.exists() else 'MISSING'} {r.path}  profile={r.profile.name}")
    print()
    for role in s.models.get("roles", {}):
        cfg = s.role(role)
        if not llm.role_enabled(role):
            print(f"model {role:<9} disabled")
            continue
        t = time.time()
        try:
            if role == "embed":
                v = llm.embed(["ping"], kind="query")
                msg = f"dim={len(v[0])}"
            elif role == "rerank":
                msg = f"scores={llm.rerank('ping', ['pong', 'ping'])}"
            elif role == "vision":
                continue
            else:
                r = llm.chat(role, [{"role": "user", "content": "Reply with the single word: ok"}], max_tokens=8)
                msg = repr(r.content[:20])
            print(f"model {role:<9} OK   {cfg['model']} @ {cfg.get('base_url')}  {msg}  {time.time() - t:.1f}s")
        except Exception as e:
            print(f"model {role:<9} FAIL {cfg['model']} @ {cfg.get('base_url')}  {str(e)[:160]}")
    print("\nindex:", json.dumps(st.stats()))


def cmd_repos(a):
    s, st, _ = _ctx()
    stats = st.stats()
    for r in s.repos:
        card = st.info(r.name, "card") or {}
        print(f"{r.name}  [{r.kind}, profile={r.profile.name}{', depends_on=' + str(r.depends_on) if r.depends_on else ''}]")
        print(f"   path: {r.path}")
        print(f"   {r.description[:200]}")
        print(f"   index: {stats.get(r.name, {})}  kinds: {dict(list((card.get('chunk_kinds') or {}).items())[:8])}")


def cmd_add_repo(a):
    s = load_settings()
    from pathlib import Path
    path = Path(a.path).expanduser().resolve()
    if not path.exists():
        sys.exit(f"path not found: {path}")
    prof = a.profile or detect_profile(path, s.cdir)
    local = s.cdir / "repos.local.yaml"
    data = yaml.safe_load(local.read_text()) if local.exists() else {}
    data = data or {}
    base = yaml.safe_load((s.cdir / "repos.yaml").read_text()) or {}
    repos = data.get("repos") or list(base.get("repos") or [])
    repos = [r for r in repos if r.get("name") != a.name]
    entry = {"name": a.name, "path": str(path), "kind": a.kind, "profile": prof,
             "description": a.description or f"{a.name} repository"}
    if a.depends_on:
        entry["depends_on"] = a.depends_on
    repos.append(entry)
    data["repos"] = repos
    local.write_text(yaml.safe_dump(data, sort_keys=False))
    print(f"added {a.name} (profile={prof}) to {local}\nnext: pac-agent ingest --repo {a.name}")


def cmd_ingest(a):
    from .ingest.runner import ingest
    s, st, llm = _ctx()
    ingest(s, st, llm, repos=a.repo or None, force=a.force, embed=not a.no_embed)
    print(json.dumps(st.stats(), indent=1))


def cmd_search(a):
    from .retrieve import Retriever, format_hits
    s, st, llm = _ctx()
    R = Retriever(s, st, llm)
    hits, plan = R.search(a.query, k=a.k, repos=a.repo or None, kinds=a.kind or None, use_plan=not a.no_plan)
    if len(plan.queries) > 1:
        print("queries:", plan.queries[1:], file=sys.stderr)
    if a.full:
        print(format_hits(hits, 1500))
    else:
        for h in hits:
            print(f"{h.score:7.3f} {h.cite()} {h.kind}: {h.title}   {h.why}")


def _show(turn, a):
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")   # Windows consoles default to cp1252
    print(turn.answer)
    if turn.diff:
        print("\n" + "=" * 30 + " proposed diff " + "=" * 30)
        print(turn.diff)
        print(turn.verify)
    print(f"\n[{turn.llm_calls} LLM calls, {len(turn.steps)} tool steps, {turn.seconds:.0f}s]", file=sys.stderr)


def cmd_ask(a):
    from .agent.loop import Agent
    s, st, llm = _ctx()
    ag = Agent(s, st, llm, on_event=_printer(a.verbose), review=not a.no_review, max_steps=a.max_steps)
    _show(ag.ask(a.question, a.repo or None), a)


def cmd_code(a):
    from .agent.loop import Agent
    s, st, llm = _ctx()
    ag = Agent(s, st, llm, on_event=_printer(a.verbose), review=not a.no_review, max_steps=a.max_steps)
    turn = ag.code(a.task, a.repo or None)
    _show(turn, a)
    if a.apply and turn.diff:
        for p in ag.ws.apply():
            print("wrote", p)
    elif turn.diff:
        out = s.data_dir / f"proposal-{int(time.time())}.diff"
        out.write_text(turn.diff)
        print(f"\ndiff saved to {out}; re-run with --apply, or `git apply` it in the repo.", file=sys.stderr)


def cmd_chat(a):
    from .agent.loop import Agent
    s, st, llm = _ctx()
    ag = Agent(s, st, llm, on_event=_printer(a.verbose))
    print("pac-agent chat — /code <task>, /diff, /apply, /reset, /quit")
    while True:
        try:
            q = input("\n> ").strip()
        except (EOFError, KeyboardInterrupt):
            break
        if not q:
            continue
        if q in ("/quit", "/exit"):
            break
        if q == "/reset":
            ag.history.clear(); ag.ws.files.clear(); ag.ws.original.clear(); print("reset"); continue
        if q == "/diff":
            print(ag.ws.diff() or "(nothing staged)"); continue
        if q == "/apply":
            for p in ag.ws.apply():
                print("wrote", p)
            continue
        turn = ag.code(q[6:].strip()) if q.startswith("/code ") else ag.ask(q)
        _show(turn, a)


def cmd_eval(a):
    from pathlib import Path
    from .evaluate import load_questions, report, run_full, run_retrieval
    s, st, llm = _ctx()
    qfile = Path(a.questions) if a.questions else Path(__file__).resolve().parents[2] / "eval" / "questions.yaml"
    if not qfile.exists():
        sys.exit(f"questions file not found: {qfile} (use --questions)")
    qs = load_questions(qfile, a.only.split(",") if a.only else None)
    if a.retrieval_only:
        res = run_retrieval(s, st, llm, qs, k=a.k, use_plan=not a.no_plan)
        label = "retrieval"
    else:
        res = run_full(s, st, llm, qs, review=not a.no_review, on_event=_printer(a.verbose) if a.verbose else None)
        label = "full"
    _, text = report(res, s.data_dir, label)
    print(text)


def main(argv=None):
    p = argparse.ArgumentParser("pac-agent")
    p.add_argument("-v", "--verbose", action="store_true")
    sub = p.add_subparsers(dest="cmd", required=True)
    sub.add_parser("doctor").set_defaults(fn=cmd_doctor)
    sub.add_parser("repos").set_defaults(fn=cmd_repos)
    x = sub.add_parser("add-repo"); x.add_argument("name"); x.add_argument("path")
    x.add_argument("--kind", default="code", choices=["code", "docs"]); x.add_argument("--profile")
    x.add_argument("--description"); x.add_argument("--depends-on", nargs="*", dest="depends_on")
    x.set_defaults(fn=cmd_add_repo)
    x = sub.add_parser("ingest"); x.add_argument("--repo", action="append")
    x.add_argument("--force", action="store_true"); x.add_argument("--no-embed", action="store_true")
    x.set_defaults(fn=cmd_ingest)
    x = sub.add_parser("search"); x.add_argument("query"); x.add_argument("--repo", action="append")
    x.add_argument("--kind", action="append"); x.add_argument("-k", type=int, default=10)
    x.add_argument("--no-plan", action="store_true"); x.add_argument("--full", action="store_true")
    x.set_defaults(fn=cmd_search)
    for name, arg in (("ask", "question"), ("code", "task")):
        x = sub.add_parser(name); x.add_argument(arg); x.add_argument("--repo", action="append")
        x.add_argument("--no-review", action="store_true"); x.add_argument("--max-steps", type=int, default=None,
                       help="tool-loop budget (default: limits.max_steps in models.yaml)")
        if name == "code":
            x.add_argument("--apply", action="store_true")
        x.set_defaults(fn=cmd_ask if name == "ask" else cmd_code)
    sub.add_parser("chat").set_defaults(fn=cmd_chat)
    x = sub.add_parser("eval", help="run eval/questions.yaml")
    x.add_argument("--questions"); x.add_argument("--only", help="comma list of ids or kinds")
    x.add_argument("--retrieval-only", action="store_true"); x.add_argument("-k", type=int, default=10)
    x.add_argument("--no-plan", action="store_true"); x.add_argument("--no-review", action="store_true")
    x.set_defaults(fn=cmd_eval)
    a = p.parse_args(argv)
    logging.basicConfig(level=logging.INFO if a.verbose else logging.WARNING, format="%(name)s: %(message)s")
    a.fn(a)


if __name__ == "__main__":
    main()
