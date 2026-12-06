"""Agent tools. Generic tools work on any repo; toolsets add framework-specific ones.

A profile enables extra toolsets with `toolsets: [pac]`. To add one for a new framework:

    from pac_agent.agent.tools import toolset, tool
    @toolset("myfw")
    def myfw_tools(ctx):            # return a list of Tool
        return [tool("get_widget", "Describe a widget", {...schema...}, lambda a: ...)]
"""
from __future__ import annotations

import difflib
import io
import json
import re
import zipfile
from dataclasses import dataclass, field
from fnmatch import fnmatch
from pathlib import Path
from typing import Any, Callable

from ..config import Settings
from ..ingest.runner import glob_match, is_excluded, walk
from ..retrieve import Retriever, format_hits
from ..store import Store

MAX_OUT = 12000


@dataclass
class Tool:
    name: str
    description: str
    parameters: dict
    fn: Callable[[dict], str]
    writes: bool = False

    def schema(self) -> dict:
        return {"type": "function", "function": {"name": self.name, "description": self.description,
                                                 "parameters": self.parameters}}


def tool(name, description, props: dict, fn, required: list[str] | None = None, writes=False) -> Tool:
    return Tool(name, description, {"type": "object", "properties": props,
                                    "required": required or []}, fn, writes)


# ---------------------------------------------------------------------------- workspace overlay
@dataclass
class Workspace:
    """Proposed edits, kept in memory until the user applies them. Reads see the overlay."""
    settings: Settings
    files: dict[tuple[str, str], str] = field(default_factory=dict)     # (repo, path) -> new text
    original: dict[tuple[str, str], str | None] = field(default_factory=dict)

    def read(self, repo: str, path: str) -> str | None:
        if (repo, path) in self.files:
            return self.files[(repo, path)]
        return read_source(self.settings, repo, path)

    def write(self, repo: str, path: str, text: str) -> None:
        key = (repo, path)
        if key not in self.original:
            self.original[key] = read_source(self.settings, repo, path)
        self.files[key] = text

    def diff(self) -> str:
        out = []
        for (repo, path), new in sorted(self.files.items()):
            old = self.original.get((repo, path)) or ""
            out.extend(difflib.unified_diff(old.splitlines(True), new.splitlines(True),
                                            f"a/{repo}/{path}" if old else "/dev/null",
                                            f"b/{repo}/{path}"))
        return "".join(out)

    def apply(self, repo_filter: str | None = None) -> list[Path]:
        written = []
        for (repo, path), text in self.files.items():
            if repo_filter and repo != repo_filter:
                continue
            r = self.settings.repo(repo)
            dst = (r.path / path).resolve()
            if r.path.resolve() not in dst.parents:
                raise ValueError(f"refusing to write outside repo: {dst}")
            dst.parent.mkdir(parents=True, exist_ok=True)
            dst.write_text(text, encoding="utf-8")
            written.append(dst)
        return written


def _safe(root: Path, rel: str) -> Path:
    p = (root / rel).resolve()
    if p != root.resolve() and root.resolve() not in p.parents:
        raise ValueError("path escapes repository")
    return p


def read_source(settings: Settings, repo: str, path: str) -> str | None:
    """Read a repo file; supports `archive.jar!/member` and PDFs (text of pages)."""
    r = settings.repo(repo)
    if "!/" in path:
        arch, member = path.split("!/", 1)
        p = _safe(r.path, arch)
        if not p.exists():
            return None
        with zipfile.ZipFile(p) as zf:
            try:
                return zf.read(member).decode("utf-8", errors="replace")
            except KeyError:
                return None
    p = _safe(r.path, path)
    if not p.exists() or p.is_dir():
        return None
    if p.suffix.lower() == ".pdf":
        return None  # PDFs are read page-wise via read_file(page=..)
    data = p.read_bytes()
    if b"\0" in data[:4096]:
        return f"<binary file, {len(data)} bytes>"
    return data.decode("utf-8", errors="replace")


def _reindent(block: str, lines: list[str], i: int) -> str:
    """Indent `block` for insertion after lines[i]: as a child if that line opens an XML element,
    otherwise as a sibling. Keeps the block's relative indentation."""
    import textwrap
    anchor = lines[i].rstrip("\r\n")
    ind = anchor[:len(anchor) - len(anchor.lstrip())]
    s = anchor.strip()
    opens = s.startswith("<") and not s.startswith(("</", "<?", "<!")) and not s.endswith("/>") and "</" not in s
    if opens:
        nxt = next((ln.rstrip("\r\n") for ln in lines[i + 1:] if ln.strip()), "")
        nind = nxt[:len(nxt) - len(nxt.lstrip())]
        unit = nind[len(ind):] if len(nind) > len(ind) and nind.startswith(ind) else ("\t" if ind.startswith("\t") else "    ")
        ind += unit
    body = textwrap.dedent(block.strip("\n"))
    return "\n".join((ind + ln) if ln.strip() else ln for ln in body.split("\n"))


def _clip(s: str, n: int = MAX_OUT) -> str:
    return s if len(s) <= n else s[:n] + f"\n…[{len(s) - n} more chars; narrow the request]"


# ---------------------------------------------------------------------------- toolset registry
_TOOLSETS: dict[str, Callable[["ToolCtx"], list[Tool]]] = {}


def toolset(name: str):
    def deco(fn):
        _TOOLSETS[name] = fn
        return fn
    return deco


@dataclass
class ToolCtx:
    settings: Settings
    store: Store
    retriever: Retriever
    ws: Workspace
    mode: str                       # "answer" | "code"
    scope: list[str] = field(default_factory=list)   # repos chosen for this task
    seen: list = field(default_factory=list)          # citations gathered


def build_tools(ctx: ToolCtx) -> list[Tool]:
    tools = generic_tools(ctx)
    names = set()
    for r in ctx.settings.repos:
        for ts in getattr(r.profile, "toolsets", []) or []:
            names.add(ts)
    from . import pac_tools  # noqa: F401  (registers "pac")
    for n in sorted(names):
        if n in _TOOLSETS:
            tools += _TOOLSETS[n](ctx)
    if ctx.mode != "code":
        tools = [t for t in tools if not t.writes]
    return tools


# ---------------------------------------------------------------------------- generic tools
def generic_tools(ctx: ToolCtx) -> list[Tool]:
    S, st, R, ws = ctx.settings, ctx.store, ctx.retriever, ctx.ws
    repo_names = [r.name for r in S.repos]

    def list_repos(a):
        out = []
        for r in S.repos:
            card = st.info(r.name, "card") or {}
            out.append({"name": r.name, "kind": r.kind, "profile": r.profile.name,
                        "editable": r.editable, "depends_on": r.depends_on,
                        "description": r.description, "overview": card.get("overview", ""),
                        "chunk_kinds": card.get("chunk_kinds", {}),
                        "top_dirs": list((card.get("top_dirs") or {}).keys())[:15]})
        return json.dumps(out, indent=1)

    def search(a):
        repos = [x for x in (a.get("repos") or []) if x in repo_names] or (ctx.scope or None)
        hits, plan = R.search(a["query"], k=int(a.get("k") or S.limit("search_k", ctx.mode, 8)), repos=repos, kinds=a.get("kinds") or None,
                              use_plan=bool(a.get("expand_query", False)))
        ctx.seen += [h.cite() for h in hits]
        head = f"(queries: {plan.queries[1:4]})\n" if len(plan.queries) > 1 else ""
        return _clip(head + format_hits(hits, 1800), 16000)

    def lookup_symbol(a):
        kinds = [a["kind"]] if a.get("kind") else None
        repos = [a["repo"]] if a.get("repo") else None
        rows = st.find_symbols(a["name"], kinds, repos, limit=int(a.get("limit", 25)))
        if not rows:
            return "no symbol found (try search, or grep)"
        return "\n".join(f"{r['repo']}:{r['path']}:{r['line']}  [{r['kind']}] {r['signature'] or r['name']}"
                         + (f"  (in {r['container']})" if r["container"] else "") for r in rows)

    def read_file(a):
        repo, path = a["repo"], a["path"].lstrip("/")
        if a.get("page") or path.lower().endswith(".pdf"):
            p0 = int(a.get("page") or 1)
            p1 = int(a.get("end_page") or p0 + 1)
            rows = [c for c in st.chunks_for_path(repo, path) if c["page"] and c["start_line"] <= p1
                    and c["end_line"] >= p0]
            return _clip("\n\n".join(c["text"] for c in rows) or "no indexed text for those pages")
        text = ws.read(repo, path)
        if text is None:
            return f"not found: {repo}:{path}"
        lines = text.splitlines()
        s = max(1, int(a.get("start_line") or 1))
        e = min(len(lines), int(a.get("end_line") or s + 399))
        ctx.seen.append(f"[{repo}:{path}:L{s}-{e}]")
        body = "\n".join(f"{i:5d}  {lines[i - 1]}" for i in range(s, e + 1))
        more = f"\n…({len(lines) - e} more lines)" if e < len(lines) else ""
        return _clip(f"{repo}:{path} ({len(lines)} lines)\n{body}{more}", 30000)

    def list_dir(a):
        r = S.repo(a["repo"])
        base = _safe(r.path, a.get("path", "") or ".")
        if not base.is_dir():
            return "not a directory"
        items = []
        for p in sorted(base.iterdir()):
            rel = p.relative_to(r.path).as_posix()
            if is_excluded(rel + ("/x" if p.is_dir() else ""), r):
                continue
            items.append(rel + ("/" if p.is_dir() else f"  ({p.stat().st_size} B)"))
        return _clip("\n".join(items[:400]) or "(empty)")

    def grep(a):
        try:
            rx = re.compile(a["pattern"], 0 if a.get("case_sensitive") else re.I)
        except re.error as e:
            return f"bad regex: {e}"
        repos = [a["repo"]] if a.get("repo") else (ctx.scope or repo_names)
        g = a.get("glob")
        out, n = [], 0
        for rn in repos:
            r = S.repo(rn)
            if r.kind == "docs" and not g and not a.get("repo"):
                continue
            if r.kind == "docs":                  # PDFs/HTML: grep the extracted, indexed text
                for c in st.db.execute("SELECT path, page, start_line, text FROM chunks WHERE repo=?", (rn,)):
                    if g and not glob_match(c[0], g):
                        continue
                    for i, ln in enumerate((c[3] or "").splitlines()):
                        if rx.search(ln):
                            loc = f"p.{c[1]}" if c[1] else f"{(c[2] or 1) + i}"
                            out.append(f"{rn}:{c[0]}:{loc}: {ln.strip()[:220]}")
                            n += 1
                            if n >= int(a.get("max", 80)):
                                return "\n".join(out) + "\n…(limit reached; refine pattern/glob)"
                continue
            for path, rel in walk(r):
                if g and not glob_match(rel, g):
                    continue
                if path.suffix.lower() in (".pdf", ".jar", ".zip", ".class", ".png", ".jpg"):
                    continue
                try:
                    if path.stat().st_size > 2_000_000:
                        continue
                    text = ws.read(rn, rel) or ""
                except Exception:
                    continue
                for i, ln in enumerate(text.splitlines(), 1):
                    if rx.search(ln):
                        out.append(f"{rn}:{rel}:{i}: {ln.strip()[:220]}")
                        n += 1
                        if n >= int(a.get("max", 80)):
                            return "\n".join(out) + "\n…(limit reached; refine pattern/glob)"
        return "\n".join(out) or "no matches"

    def graph(a):
        nodeq = a["node"]
        nodes = [nodeq] if ":" in nodeq else st.nodes_like(f"%:{nodeq}", 10) or st.nodes_like(f"%{nodeq}%", 10)
        if not nodes:
            return "no graph node matches; node keys look like class:a.b.C, deo:<category>/<DeoId>, trigger:<prov>/<cat>/<trig>"
        rel = a.get("rel")
        out = []
        for n in nodes[:5]:
            out.append(f"== {n}")
            if a.get("direction", "both") in ("out", "both"):
                for e in st.edges_from(n, rel, 60):
                    out.append(f"  -{e['rel']}-> {e['dst']}  ({e['repo']}:{e['path']}:{e['line']})")
            if a.get("direction", "both") in ("in", "both"):
                for e in st.edges_to(n, rel, 60):
                    out.append(f"  <-{e['rel']}- {e['src']}  ({e['repo']}:{e['path']}:{e['line']})")
        return _clip("\n".join(out))

    def find_usages(a):
        name = a["name"]
        rows = st.db.execute("SELECT src, rel, dst, repo, path, line FROM edges WHERE dst LIKE ? "
                             "AND rel IN ('calls','instantiates','extends','implements','uses_type','imports','fires','runs') "
                             "LIMIT 120", (f"%{name}%",)).fetchall()
        return _clip("\n".join(f"{r['repo']}:{r['path']}:{r['line']}  {r['src']} -{r['rel']}-> {r['dst']}"
                               for r in rows) or "no usages in graph (try grep)")

    def list_symbols(a):
        repos = [a["repo"]] if a.get("repo") else None
        if not a.get("kind"):
            rows = st.db.execute("SELECT kind, COUNT(*) n FROM symbols GROUP BY kind ORDER BY n DESC").fetchall()
            return "symbol kinds: " + ", ".join(f"{r['kind']} ({r['n']})" for r in rows)
        rows = st.symbols_by_kind(a["kind"], repos)
        flt = (a.get("filter") or "").lower()
        if flt:
            rows = [r for r in rows if flt in f"{r['name']} {r['path']} {r['signature']}".lower()]
        seen, out = set(), []
        for r in rows:
            k = (r["repo"], r["path"], r["name"])
            if k in seen:
                continue
            seen.add(k)
            out.append(f"{r['name']}  {r['signature'] or ''}  ({r['repo']}:{r['path']}:{r['line']})")
        lim = int(a.get("max", 300))
        return _clip(f"{len(out)} {a['kind']} symbol(s)\n" + "\n".join(out[:lim])
                     + (f"\n…({len(out) - lim} more; add a filter)" if len(out) > lim else "") if out else "none")

    tools = [
        tool("list_symbols", "EXHAUSTIVE list of extracted symbols of one kind (e.g. provider, global_param, "
             "trigger, deo, wiring, class, config_key, i18n_key, secs_event, ticket). Use for 'which/list all ...' "
             "questions instead of search (search returns only the top few). Call without kind to see kinds.",
             {"kind": {"type": "string"}, "filter": {"type": "string", "description": "substring of name/path/signature"},
              "repo": {"type": "string"}, "max": {"type": "integer"}}, list_symbols),
        tool("list_repos", "List indexed repositories with descriptions, profiles, what they contain "
             "and which are editable.", {}, list_repos),
        tool("search", "Semantic + keyword + symbol search over the indexed repos (code, configs, docs, "
             "release notes). Returns ranked chunks with citations. Use different phrasings, and "
             "identifiers when you know them.",
             {"query": {"type": "string"}, "repos": {"type": "array", "items": {"type": "string"},
                                                    "description": "limit to these repos (default: task scope)"},
              "kinds": {"type": "array", "items": {"type": "string"},
                        "description": "limit to chunk kinds, e.g. deo, wiring, java_class, pdf, release_note"},
              "k": {"type": "integer", "default": 8},
              "expand_query": {"type": "boolean", "default": False,
                               "description": "let an extra LLM rewrite the query (slow); only for vague queries "
                                              "that returned nothing useful"}},
             search, ["query"]),
        tool("lookup_symbol", "Exact/fuzzy lookup of a named symbol: class, method, constant, DEO, "
             "binding, trigger, provider, config key, i18n key, doc section, ticket.",
             {"name": {"type": "string"}, "kind": {"type": "string"}, "repo": {"type": "string"},
              "limit": {"type": "integer"}}, lookup_symbol, ["name"]),
        tool("read_file", "Read a file (or line range) from a repo, including archive members "
             "'x.jar!/inner/path'. For PDFs pass page/end_page.",
             {"repo": {"type": "string", "enum": repo_names}, "path": {"type": "string"},
              "start_line": {"type": "integer"}, "end_line": {"type": "integer"},
              "page": {"type": "integer"}, "end_page": {"type": "integer"}},
             read_file, ["repo", "path"]),
        tool("list_dir", "List a directory in a repo.",
             {"repo": {"type": "string", "enum": repo_names}, "path": {"type": "string"}}, list_dir, ["repo"]),
        tool("grep", "Regex search over repo files on disk (exhaustive, unlike search). Use to find "
             "all usages or exact strings. Docs repos (PDF/HTML text) are only grepped when you pass a "
             "`glob` or name the repo explicitly; otherwise use search for docs.",
             {"pattern": {"type": "string"}, "repo": {"type": "string"},
              "glob": {"type": "string", "description": "e.g. **/*.groovy"},
              "case_sensitive": {"type": "boolean"}, "max": {"type": "integer"}}, grep, ["pattern"]),
        tool("graph", "Explore the code graph around a node or name: extends/implements/calls/"
             "instantiates/binds/runs/fires/declares/... edges with locations.",
             {"node": {"type": "string", "description": "node key (kind:name) or a bare name"},
              "rel": {"type": "string"}, "direction": {"type": "string", "enum": ["in", "out", "both"]}},
             graph, ["node"]),
        tool("find_usages", "Who calls / instantiates / extends / binds / runs the given class, "
             "method, DEO or trigger (from the code graph).",
             {"name": {"type": "string"}}, find_usages, ["name"]),
    ]
    tools += edit_tools(ctx)
    return tools


# ---------------------------------------------------------------------------- edit tools
def edit_tools(ctx: ToolCtx) -> list[Tool]:
    S, ws = ctx.settings, ctx.ws
    editable = [r.name for r in S.repos if r.editable]

    def check(repo: str):
        if repo not in editable:
            raise ValueError(f"repo '{repo}' is not editable (editable: {editable})")

    def write_file(a):
        check(a["repo"])
        ws.write(a["repo"], a["path"].lstrip("/"), a["content"])
        return f"staged {a['repo']}:{a['path']} ({len(a['content'].splitlines())} lines). Run verify next."

    def edit_file(a):
        check(a["repo"])
        path = a["path"].lstrip("/")
        text = ws.read(a["repo"], path)
        if text is None:
            return "file does not exist; use write_file to create it"
        old, new = a["old"], a["new"]
        n = text.count(old)
        if n == 0:
            # tolerate whitespace/indentation/line-ending differences: match the same tokens
            toks = old.split()
            if not toks:
                return "old text is empty"
            pat = r"\s+".join(re.escape(t) for t in toks)
            m = list(re.finditer(pat, text))
            if len(m) != 1:
                return (f"old text matched {len(m)} times (whitespace-insensitive); copy it exactly from "
                        "read_file, add surrounding context, or use insert_after with a one-line anchor")
            text = text[:m[0].start()] + new + text[m[0].end():]
        elif n > 1 and not a.get("all"):
            return f"old text occurs {n} times; add surrounding context or set all=true"
        else:
            text = text.replace(old, new) if a.get("all") else text.replace(old, new, 1)
        ws.write(a["repo"], path, text)
        return f"edited {a['repo']}:{path}"

    def insert_after(a):
        check(a["repo"])
        path = a["path"].lstrip("/")
        text = ws.read(a["repo"], path)
        if text is None:
            return "file does not exist; use write_file to create it"
        lines = text.splitlines(keepends=True)
        idx = [i for i, ln in enumerate(lines) if a["anchor"].strip() in ln]
        if len(idx) != 1:
            return (f"anchor found on {len(idx)} lines; use a more specific one-line anchor "
                    "(e.g. the element's unique id attribute)")
        nl = "\r\n" if lines[idx[0]].endswith("\r\n") else "\n"
        block = _reindent(a["new"].replace("\r\n", "\n"), lines, idx[0]).replace("\n", nl)
        if not lines[idx[0]].endswith("\n"):
            lines[idx[0]] += nl
        lines.insert(idx[0] + 1, block if block.endswith("\n") else block + nl)
        ws.write(a["repo"], path, "".join(lines))
        return f"inserted after line {idx[0] + 1} of {a['repo']}:{path}"

    def new_uuid(a):
        import uuid
        return "\n".join(str(uuid.uuid4()) for _ in range(max(1, min(10, int(a.get("n") or 1)))))

    def show_diff(a):
        return _clip(ws.diff() or "(no changes staged)", 30000)

    def verify(a):
        from ..verify import run_verifiers
        return _clip(run_verifiers(S, ctx.store, ws, a.get("repo")))

    return [
        tool("write_file", "Create or fully replace a file in an editable repo (staged, not written to disk "
             "until the user applies the diff).",
             {"repo": {"type": "string", "enum": editable or ["-"]}, "path": {"type": "string"},
              "content": {"type": "string"}}, write_file, ["repo", "path", "content"], writes=True),
        tool("edit_file", "Replace an exact text span in a file (staged). Copy `old` exactly from read_file.",
             {"repo": {"type": "string", "enum": editable or ["-"]}, "path": {"type": "string"},
              "old": {"type": "string"}, "new": {"type": "string"}, "all": {"type": "boolean"}},
             edit_file, ["repo", "path", "old", "new"], writes=True),
        tool("insert_after", "Insert `new` as new lines right after the single line containing `anchor` "
             "(a short unique substring of ONE line). Prefer this over edit_file for adding XML/config blocks.",
             {"repo": {"type": "string", "enum": editable or ["-"]}, "path": {"type": "string"},
              "anchor": {"type": "string"}, "new": {"type": "string"}},
             insert_after, ["repo", "path", "anchor", "new"], writes=True),
        tool("new_uuid", "Generate random UUIDs (e.g. for a new <deoDefinition uuid> and its deoReference "
             "deoUuid). Never invent UUIDs by hand.", {"n": {"type": "integer"}}, new_uuid, writes=True),
        tool("show_diff", "Show the unified diff of all staged changes.", {}, show_diff, writes=True),
        tool("verify", "Run the repo profile's verifiers (lint, wiring/contract checks, compile when "
             "available) over staged changes. Fix every error before finishing.",
             {"repo": {"type": "string"}}, verify, writes=True),
    ]
