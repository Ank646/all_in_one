"""Ingestion: walk every configured repo with its profile, extract, store, resolve, embed.

Works identically for any number of repos: each repo is walked with its own profile (explicit
or auto-detected), rows are tagged with the repo name, and re-runs are incremental (sha-based):
unchanged files are skipped, deleted files are purged.
"""
from __future__ import annotations

import hashlib
import re
import json
import logging
import os
import time
from dataclasses import dataclass, field
from fnmatch import fnmatch
from pathlib import Path

from ..config import Repo, Settings
from ..store import Store
from .extractors import ExtractCtx, get
from .model import Extracted

log = logging.getLogger("pac_agent.ingest")


def glob_match(rel: str, pattern: str) -> bool:
    if fnmatch(rel, pattern):
        return True
    while pattern.startswith("**/"):
        pattern = pattern[3:]
        if fnmatch(rel, pattern):
            return True
    return False


def _patterns(g) -> list[str]:
    return [g] if isinstance(g, str) else list(g or [])


def choose_extractor(rel: str, repo: Repo) -> str | None:
    for rule in repo.profile.extractors:
        if any(glob_match(rel, p) for p in _patterns(rule.get("glob"))):
            return rule["name"]
    return None


def is_excluded(rel: str, repo: Repo) -> bool:
    pats = repo.profile.exclude + repo.exclude
    if any(glob_match(rel, p) for p in pats):
        return True
    if repo.include and not any(glob_match(rel, p) for p in repo.include):
        return True
    return False


def walk(repo: Repo):
    root = repo.path
    for dirpath, dirnames, filenames in os.walk(root):
        rel_dir = Path(dirpath).relative_to(root).as_posix()
        rel_dir = "" if rel_dir == "." else rel_dir + "/"
        # prune excluded directories early
        dirnames[:] = [d for d in dirnames if not is_excluded(f"{rel_dir}{d}/x", repo)
                       and not d.startswith(".git")]
        for fn in filenames:
            rel = rel_dir + fn
            if not is_excluded(rel, repo):
                yield Path(dirpath) / fn, rel


@dataclass
class IngestReport:
    repo: str
    scanned: int = 0
    changed: int = 0
    skipped: int = 0
    deleted: int = 0
    failed: list = field(default_factory=list)
    by_extractor: dict = field(default_factory=dict)
    seconds: float = 0.0


def ingest_repo(store: Store, repo: Repo, force: bool = False) -> IngestReport:
    rep = IngestReport(repo.name)
    t0 = time.time()
    if not repo.path.exists():
        rep.failed.append(("<root>", f"path does not exist: {repo.path}"))
        return rep
    seen: set[str] = set()
    for path, rel in walk(repo):
        rep.scanned += 1
        ext = choose_extractor(rel, repo)
        if ext is None:
            continue
        try:
            size = path.stat().st_size
        except OSError:
            continue
        if size > repo.profile.max_file_bytes and ext not in ("pdf", "jar"):
            rep.skipped += 1
            continue
        seen.add(rel)
        data = path.read_bytes()
        sha = hashlib.sha1(data).hexdigest()
        if not force and store.file_sha(repo.name, rel, ext) == sha:
            continue
        try:
            ex: Extracted = get(ext)(ExtractCtx(repo.name, repo.path, path, rel, data))
        except Exception as e:  # never let one file kill ingestion
            log.warning("extract failed %s/%s: %s", repo.name, rel, e)
            rep.failed.append((rel, repr(e)[:200]))
            continue
        for c in ex.chunks:
            c.meta.setdefault("repo", repo.name)
        store.put_file(repo.name, rel, sha, size, ext, ex.chunks, ex.symbols, ex.edges)
        rep.changed += 1
        rep.by_extractor[ext] = rep.by_extractor.get(ext, 0) + 1
        if rep.changed % 200 == 0:
            store.commit()
    for gone in store.known_files(repo.name) - seen:
        store.delete_file(repo.name, gone)
        rep.deleted += 1
    store.commit()
    if rep.changed or rep.deleted or force:
        resolve_refs(store, repo.name)
        resolve_types(store, repo.name)
        store.commit()
    rep.seconds = time.time() - t0
    store.set_info(repo.name, "last_ingest", rep.__dict__)
    store.set_info(repo.name, "profile", repo.profile.name)
    store.commit()
    return rep


# ---------------------------------------------------------------------------- cross-file passes
def _norm(s: str) -> str:
    return re.sub(r"[^a-z0-9]", "", s.lower())


def resolve_refs(store: Store, repo: str) -> int:
    """Resolve `@ref:CONST` placeholders (constants inherited from another file).

    Strategy: walk the declaring class's `extends` chain inside the repo (and dependencies' rows,
    since the table is global); fall back to a repo-unique constant of that name.
    """
    db = store.db
    consts: dict[str, list[tuple[str, str]]] = {}
    for r in db.execute("SELECT name, container, meta FROM symbols WHERE kind='constant'"):
        val = json.loads(r["meta"] or "{}").get("value")
        if val is not None:
            consts.setdefault(r["name"], []).append((r["container"], val))
    parents: dict[str, list[str]] = {}
    for r in db.execute("SELECT src, dst FROM edges WHERE rel='extends'"):
        parents.setdefault(r["src"].split(":", 1)[1].rsplit(".", 1)[-1], []).append(
            r["dst"].split(":", 1)[1].rsplit(".", 1)[-1])

    # binding-parameter names actually used in wiring (TRIGGER-sourced inputs/results). Used to infer
    # constants defined only in compiled vendor classes (e.g. Scenario.BINDING_EQUIPMENT_PORT ->
    # "EquipmentPort"), matched by normalised name, only when the match is unique.
    params: dict[str, set[str]] = {}
    for r in db.execute("SELECT meta FROM symbols WHERE kind='wiring'"):
        for stp in json.loads(r["meta"] or "{}").get("steps", []):
            for io in stp.get("inputs", []) + stp.get("results", []):
                if io.get("source") == "TRIGGER" and io.get("param"):
                    params.setdefault(_norm(io["param"]), set()).add(io["param"])

    def infer(name: str) -> str | None:
        base = re.sub(r"^(BINDING|DEO_PARAMETER|PARAMETER|PARAM)_", "", name.rsplit(".", 1)[-1])
        if base == name.rsplit(".", 1)[-1] and not name.rsplit(".", 1)[-1].startswith("BINDING"):
            return None
        vals = params.get(_norm(base)) or set()
        return next(iter(vals)) if len(vals) == 1 else None

    def lookup(name: str, cls: str) -> str | None:
        if "." in name:
            cls, name = name.rsplit(".", 1)
        cands = consts.get(name) or []
        chain, frontier = [], [cls]
        while frontier and len(chain) < 20:
            c = frontier.pop(0)
            if c in chain:
                continue
            chain.append(c)
            frontier += parents.get(c, [])
        for c in chain:
            for cont, val in cands:
                if cont == c:
                    return val
        vals = {v for _, v in cands}
        if len(vals) == 1:
            return vals.pop()
        return infer(name) if not vals else None

    fixed = 0
    rows = db.execute("SELECT id, name, signature, container, meta FROM symbols WHERE repo=? AND "
                      "(signature LIKE '%@ref:%' OR name LIKE '@ref:%' OR container LIKE '@ref:%' OR meta LIKE '%@ref:%')", (repo,)).fetchall()
    for r in rows:
        meta = json.loads(r["meta"] or "{}")
        cls = meta.get("class") or r["container"]

        def sub(s: str) -> str:
            return re.sub(r"@ref:([\w.]+)", lambda m: lookup(m.group(1), cls) or m.group(0), s)

        name, sig, cont = sub(r["name"]), sub(r["signature"]), sub(r["container"] or "")
        meta = json.loads(sub(json.dumps(meta)))
        db.execute("UPDATE symbols SET name=?, lname=?, signature=?, container=?, meta=? WHERE id=?",
                   (name, name.lower(), sig, cont, json.dumps(meta), r["id"]))
        fixed += 1
    # provider-only refs (container) and edge endpoints
    for r in db.execute("SELECT id, src, dst, path FROM edges WHERE repo=? AND (src LIKE '%@ref:%' "
                        "OR dst LIKE '%@ref:%')", (repo,)).fetchall():
        cls = Path(r["path"].split("!/")[-1]).stem
        f = lambda s: re.sub(r"@ref:([\w.]+)", lambda m: lookup(m.group(1), cls) or m.group(0), s)
        db.execute("UPDATE edges SET src=?, dst=? WHERE id=?", (f(r["src"]), f(r["dst"]), r["id"]))
    return fixed


TYPE_RELS = ("calls", "instantiates", "extends", "implements", "uses_type", "builds", "registered_as",
             "instance_of")


def resolve_types(store: Store, repo: str) -> int:
    """Second pass, after every file is read: fix type names the per-file pass could only guess.

    A per-file extractor that sees `Foo` with no import guesses `<own package>.Foo`. Now that the whole
    repo (and its dependencies: the symbol table is global) is indexed, each such guess that names no
    known class is looked up by simple name: a unique class/interface of that name anywhere wins, else a
    JDK default type (java.lang / java.util / java.io ...). Explicit imports are never touched.
    Returns the number of edges rewritten.
    """
    from .extractors.jvm_code import stdlib_fqn
    db = store.db
    known: set[str] = set()
    by_simple: dict[str, set[str]] = {}
    for r in db.execute("SELECT name, meta FROM symbols WHERE kind IN ('class','interface')"):
        f = json.loads(r["meta"] or "{}").get("fqn")
        if f:
            known.add(f)
            by_simple.setdefault(r["name"], set()).add(f)
    # names other files import explicitly (`import org.apache.commons.logging.Log`): tells which package a
    # wildcard import (`import org.apache.commons.logging.*`) supplies a name from
    for r in db.execute("SELECT DISTINCT dst FROM edges WHERE rel='imports' AND dst LIKE 'class:%'"):
        f = r["dst"][6:]
        by_simple.setdefault(f.rsplit(".", 1)[-1], set()).add(f)
    wild: dict[str, set[str]] = {}                 # file -> packages imported with `.*`
    for r in db.execute("SELECT file, dst FROM edges WHERE repo=? AND rel='imports' AND dst LIKE 'package:%'",
                        (repo,)):
        wild.setdefault(r["file"], set()).add(r["dst"][8:])
    pkg_of: dict[str, set[str]] = {}               # file -> packages of the types it declares
    for r in db.execute("SELECT file, container FROM symbols WHERE repo=? AND kind IN ('class','interface')",
                        (repo,)):
        pkg_of.setdefault(r["file"], set()).add(r["container"] or "")

    def fix(cls: str, file: str) -> str | None:
        if cls in known:
            return None
        for pkg in pkg_of.get(file, ()):
            pre = f"{pkg}." if pkg else ""
            if not cls.startswith(pre):
                continue
            rest = cls[len(pre):]
            simple, dot, tail = rest.partition(".")       # `Map.Entry` -> outer type Map
            if not simple[:1].isupper():
                continue
            cands = by_simple.get(simple) or set()
            via_wild = {c for c in cands if c.rsplit(".", 1)[0] in wild.get(file, ())}
            others = cands - {f"{pre}{simple}"}
            if len(via_wild) == 1:                         # import org.apache.commons.logging.*
                target = next(iter(via_wild))
            else:                                          # java.lang / Groovy default imports
                target = stdlib_fqn(simple, "groovy")
            if not target and len(others) == 1:            # the only class of that name anywhere
                target = next(iter(others))
            if target and target != f"{pre}{simple}":
                return target + (dot + tail if dot else "")
        return None

    q = ",".join("?" * len(TYPE_RELS))
    n = 0
    for r in db.execute(f"SELECT id, file, dst, meta FROM edges WHERE repo=? AND rel IN ({q}) "
                        "AND (dst LIKE 'class:%' OR dst LIKE 'method:%')", (repo, *TYPE_RELS)).fetchall():
        kind, _, name = r["dst"].partition(":")
        cls, hash_, member = name.partition("#")
        new = fix(cls, r["file"])
        if not new:
            continue
        meta = json.loads(r["meta"] or "{}")
        meta["resolved_from"] = cls
        db.execute("UPDATE edges SET dst=?, meta=? WHERE id=?",
                   (f"{kind}:{new}{hash_}{member}", json.dumps(meta), r["id"]))
        n += 1
    # binding types (DEO bindings store the resolved type in symbol meta too)
    for r in db.execute("SELECT id, file, meta FROM symbols WHERE repo=? AND kind='binding'", (repo,)).fetchall():
        meta = json.loads(r["meta"] or "{}")
        new = fix(meta.get("type") or "", r["file"]) if meta.get("type") else None
        if new:
            meta["type"] = new
            db.execute("UPDATE symbols SET meta=? WHERE id=?", (json.dumps(meta), r["id"]))
    log.info("resolve_types %s: %d edge targets re-resolved", repo, n)
    return n


# ---------------------------------------------------------------------------- embeddings
def embed_text(row) -> str:
    head = f"{row['title']}\n{row['summary'] or ''}".strip()
    return f"{head}\n{row['text']}"


def embed_all(store: Store, llm, settings: Settings, repos: list[str] | None = None,
              progress=None) -> int:
    cfg = settings.role("embed")
    if not llm.role_enabled("embed"):
        return 0
    model = cfg["model"]
    max_chars = int(cfg.get("max_chars", 6000))
    bs = int(cfg.get("batch_size", 32))
    rows = store.chunks_missing_vectors(model, repos)
    done = 0
    for i in range(0, len(rows), bs):
        batch = rows[i:i + bs]
        vecs = llm.embed([embed_text(r)[:max_chars] for r in batch], kind="doc")
        store.put_vectors(model, [r["id"] for r in batch], vecs)
        done += len(batch)
        if progress:
            progress(done, len(rows))
        if done % (bs * 10) == 0:
            store.commit()
    store.commit()
    return done


# ---------------------------------------------------------------------------- repo cards
def build_repo_card(store: Store, repo: Repo, llm=None) -> dict:
    """A compact, LLM-readable description of a repo used for routing and as agent context.

    Facts are computed from the index (works with any profile); if the router model is reachable
    it additionally writes a short prose overview from a sample of chunk titles/summaries.
    """
    db = store.db
    kinds = store.kind_counts(repo.name)
    top_dirs: dict[str, int] = {}
    for (p,) in db.execute("SELECT path FROM files WHERE repo=?", (repo.name,)):
        parts = p.split("/")
        key = "/".join(parts[:2]) if len(parts) > 2 else parts[0]
        top_dirs[key] = top_dirs.get(key, 0) + 1
    sym_kinds = {r[0]: r[1] for r in db.execute(
        "SELECT kind, COUNT(*) FROM symbols WHERE repo=? GROUP BY kind ORDER BY 2 DESC", (repo.name,))}
    card = {
        "name": repo.name, "kind": repo.kind, "profile": repo.profile.name,
        "description": repo.description, "depends_on": repo.depends_on, "tags": repo.tags,
        "chunk_kinds": kinds, "symbol_kinds": sym_kinds,
        "top_dirs": dict(sorted(top_dirs.items(), key=lambda x: -x[1])[:25]),
    }
    if llm is not None and llm.role_enabled("router"):
        sample = db.execute(
            "SELECT title, summary FROM chunks WHERE repo=? ORDER BY RANDOM() LIMIT 120", (repo.name,)).fetchall()
        listing = "\n".join(f"- {r['title']}: {(r['summary'] or '')[:160]}" for r in sample)
        try:
            res = llm.chat("router", [
                {"role": "system", "content": "You write concise technical overviews of code/document "
                                              "repositories for an engineering assistant."},
                {"role": "user", "content": f"Repository '{repo.name}' ({repo.kind}). Owner description: "
                                            f"{repo.description}\nStats: {json.dumps(card)[:3000]}\n"
                                            f"Sample of indexed units:\n{listing}\n\nWrite 6-10 sentences: "
                                            "what it contains, main modules, frameworks, how code is "
                                            "organized, and what questions it can answer."}],
                max_tokens=700)
            card["overview"] = res.content.strip()
        except Exception as e:  # model offline: facts-only card
            log.info("repo card overview skipped: %s", e)
    store.set_info(repo.name, "card", card)
    store.commit()
    return card


def ingest(settings: Settings, store: Store, llm=None, repos: list[str] | None = None,
           force: bool = False, embed: bool = True, progress=print) -> list[IngestReport]:
    targets = [r for r in settings.repos if not repos or r.name in repos]
    reports = []
    for r in targets:
        progress(f"[ingest] {r.name}  ({r.path})  profile={r.profile.name}")
        rep = ingest_repo(store, r, force=force)
        progress(f"   scanned={rep.scanned} changed={rep.changed} deleted={rep.deleted} "
                 f"skipped={rep.skipped} failed={len(rep.failed)} in {rep.seconds:.1f}s  {rep.by_extractor}")
        build_repo_card(store, r, llm)
        reports.append(rep)
    if embed and llm is not None:
        try:
            n = embed_all(store, llm, settings, [r.name for r in targets],
                          progress=lambda d, t: progress(f"   embedded {d}/{t}") if d % 640 == 0 or d == t else None)
            progress(f"[embed] {n} new vectors")
        except Exception as e:
            progress(f"[embed] skipped — embedding endpoint unavailable: {e}")
    return reports
