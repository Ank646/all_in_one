"""Hybrid, LLM-planned retrieval across any number of repos.

  1. plan     router LLM reads the question + repo cards and returns: which repos matter,
              rewritten search queries (paraphrases, sub-questions, hypothetical code/doc
              snippets), exact identifiers worth looking up, and useful chunk kinds.
              (Without a reachable router this degrades to the raw question across all repos.)
  2. recall   for every query: exact symbol hits + BM25 (FTS5, camel-case aware) + dense
              vectors; per-repo and global; fused with reciprocal-rank fusion.
  3. expand   graph neighbours of the strongest hits (DEO <-> wiring <-> trigger <-> provider,
              class <-> callers / implementations), so related code comes along.
  4. rerank   cross-encoder on the fused pool; then per-repo/per-file diversity caps.

The agent calls this through its `search` tool many times, so it stays repo-agnostic: nothing
here knows about PAC; framework facts come from the extractors' symbols and edges.
"""
from __future__ import annotations

import json
import logging
import re
from dataclasses import dataclass, field

from .config import Settings
from .llm import LLM, LLMError
from .store import Store

log = logging.getLogger("pac_agent.retrieve")
RRF_K = 60


@dataclass
class Plan:
    repos: list[str]
    queries: list[str]
    identifiers: list[str] = field(default_factory=list)
    kinds: list[str] = field(default_factory=list)
    intent: str = "answer"         # answer | code | debug | explain
    notes: str = ""


@dataclass
class Hit:
    id: int
    repo: str
    path: str
    kind: str
    title: str
    text: str
    summary: str
    start_line: int
    end_line: int
    page: int | None
    score: float
    why: list[str] = field(default_factory=list)
    meta: dict = field(default_factory=dict)

    def cite(self) -> str:
        loc = f"p.{self.page}" if self.page else f"L{self.start_line}-{self.end_line}"
        return f"[{self.repo}:{self.path}:{loc}]"


PLAN_SYS = """You plan searches over an indexed knowledge base of code repositories and documentation.
Return ONLY a JSON object:
{"repos": [names of relevant repos, most relevant first; [] = all],
 "intent": "answer" | "code" | "debug" | "explain",
 "queries": [3-6 search queries: the question restated precisely, sub-questions for each part,
             and 1-2 HYPOTHETICAL snippets of the code or documentation text that would answer it
             (use the vocabulary/identifiers that would appear in that repo)],
 "identifiers": [exact class/method/DEO/trigger/config names likely involved, if any can be inferred],
 "kinds": [optional chunk kinds to favour, from the kinds listed per repo; [] = any]}
Use the repo descriptions to choose repos. Prefer recall: include a repo if it might help."""


class Retriever:
    def __init__(self, settings: Settings, store: Store, llm: LLM):
        self.s, self.store, self.llm = settings, store, llm

    # ------------------------------------------------------------------ repo scope
    def repo_names(self) -> list[str]:
        return [r.name for r in self.s.repos]

    def expand_repos(self, repos: list[str]) -> list[str]:
        """Add depends_on (transitively) so a repo's framework/docs context comes along."""
        out, todo = [], list(repos)
        by = {r.name: r for r in self.s.repos}
        while todo:
            n = todo.pop(0)
            if n in out or n not in by:
                continue
            out.append(n)
            todo += by[n].depends_on
        return out

    def repo_cards_text(self, max_chars: int = 6000) -> str:
        parts = []
        for r in self.s.repos:
            card = self.store.info(r.name, "card") or {}
            kinds = ", ".join(list((card.get("chunk_kinds") or {}).keys())[:12])
            ov = (card.get("overview") or "")[:600]
            parts.append(f"- {r.name} ({r.kind}, profile {r.profile.name}"
                         + (f", depends_on {r.depends_on}" if r.depends_on else "") + f"): {r.description}"
                         + (f"\n  overview: {ov}" if ov else "") + (f"\n  chunk kinds: {kinds}" if kinds else ""))
        return "\n".join(parts)[:max_chars]

    # ------------------------------------------------------------------ plan
    def plan(self, question: str, history: str = "", repos: list[str] | None = None) -> Plan:
        valid = set(self.repo_names())
        base = Plan(repos=list(repos or []), queries=[question])
        if not self.llm.available("router"):
            return base
        msgs = [{"role": "system", "content": PLAN_SYS},
                {"role": "user", "content": f"Repositories:\n{self.repo_cards_text()}\n\n"
                                            + (f"Conversation so far:\n{history[-2000:]}\n\n" if history else "")
                                            + f"Question / task:\n{question}"}]
        try:
            obj = self.llm.chat_json("router", msgs, max_tokens=1200)
        except LLMError as e:
            log.info("planner unavailable, using raw query: %s", e)
            return base
        qs = [q for q in obj.get("queries") or [] if isinstance(q, str) and q.strip()]
        chosen = [r for r in obj.get("repos") or [] if r in valid]
        return Plan(
            repos=list(repos) if repos else chosen,
            queries=[question] + qs[:6],
            identifiers=[i for i in obj.get("identifiers") or [] if isinstance(i, str) and 2 < len(i) < 120][:12],
            kinds=[k for k in obj.get("kinds") or [] if isinstance(k, str)][:8],
            intent=obj.get("intent") or "answer",
        )

    # ------------------------------------------------------------------ recall
    def _symbol_hits(self, idents: list[str], repos: list[str] | None) -> list[int]:
        ids: list[int] = []
        for ident in idents:
            name = ident.split(".")[-1].split("#")[-1].strip("()")
            for sym in self.store.find_symbols(name, repos=repos, limit=12, fuzzy=len(name) >= 6):
                for c in self.store.chunks_for_path(sym["repo"], sym["path"], sym["line"])[:2]:
                    ids.append(c["id"])
        return list(dict.fromkeys(ids))

    def _dense(self, queries: list[str], k: int, repos, kinds) -> list[list[tuple[int, float]]]:
        if not self.llm.available("embed"):
            return []
        try:
            vecs = self.llm.embed(queries, kind="query")
        except LLMError as e:
            log.info("dense search skipped: %s", e)
            return []
        model = self.s.role("embed")["model"]
        return [self.store.dense_search(model, v, k, repos, kinds or None) for v in vecs]

    def search(self, question: str, k: int = 12, repos: list[str] | None = None,
               kinds: list[str] | None = None, plan: Plan | None = None, use_plan: bool = True,
               expand: bool = True, rerank: bool = True, per_file: int | None = None,
               mode: str | None = None) -> tuple[list[Hit], Plan]:
        L = lambda key, d: self.s.limit(key, mode, d)  # noqa: E731
        if plan is None:
            plan = self.plan(question, repos=repos) if use_plan else Plan(list(repos or []), [question])
        scope = self.expand_repos(plan.repos) if plan.repos else None
        kinds = kinds or None
        lists: list[tuple[str, list[int]]] = []
        # identifiers typed in the question: CamelCase with 2+ humps, Versioned_1, dotted.calls, TICKET-123,
        # provider/category/trigger paths
        q_idents = re.findall(r"\b[A-Z][a-z0-9]+(?:[A-Z][A-Za-z0-9]*)+(?:_\d+)?\b|\b\w+_\d+\b|"
                              r"\b[a-z]\w*\.[a-z]\w*(?=\()|\b[A-Z]{2,}-\d+\b|"
                              r"\b[A-Za-z][\w-]*/[A-Za-z][\w-]*/[A-Za-z][\w-]*\b", question)
        idents = plan.identifiers + q_idents
        sym = self._symbol_hits(list(dict.fromkeys(idents))[:16], scope)
        if sym:
            lists.append(("symbol", sym))
        use = self._usage_hits(question, plan.identifiers, scope)
        if use:
            lists.append(("usage", use))
        for q in plan.queries:
            b = [i for i, _ in self.store.bm25(q, L("bm25_k", 40), scope, kinds)]
            if b:
                lists.append(("bm25", b))
            if scope and kinds is None and plan.kinds:
                b2 = [i for i, _ in self.store.bm25(q, 20, scope, plan.kinds)]
                if b2:
                    lists.append(("bm25-kind", b2))
        for res in self._dense(plan.queries, L("dense_k", 40), scope, kinds):
            lists.append(("dense", [i for i, _ in res]))
        if scope and len(scope) < len(self.repo_names()):
            # safety net: a little recall outside the chosen repos
            lists.append(("bm25-global", [i for i, _ in self.store.bm25(question, 10, None, kinds)]))

        fused: dict[int, float] = {}
        why: dict[int, set] = {}
        for src, ids in lists:
            w = 1.5 if src in ("symbol", "usage") else 1.0
            for rank, cid in enumerate(ids):
                fused[cid] = fused.get(cid, 0.0) + w / (RRF_K + rank + 1)
                why.setdefault(cid, set()).add(src)
        if expand and fused:
            top = sorted(fused, key=lambda c: -fused[c])[:L("graph_seeds", 8)]
            for cid, src in self._graph_expand(top):
                if cid not in fused:
                    fused[cid] = 0.5 / (RRF_K + 30)
                why.setdefault(cid, set()).add(src)
        pool_ids = sorted(fused, key=lambda c: -fused[c])[:int(self.s.role("rerank").get("top_n") or L("pool", 40))]
        rows = self.store.chunks(pool_ids)
        hits = [Hit(r["id"], r["repo"], r["path"], r["kind"], r["title"], r["text"], r["summary"] or "",
                    r["start_line"], r["end_line"], r["page"], fused[r["id"]], sorted(why.get(r["id"], ())),
                    r["meta"] if isinstance(r["meta"], dict) else {}) for r in rows]
        if rerank and hits and self.llm.available("rerank"):
            try:
                rq = question if not plan.queries[1:] else f"{question}\n({plan.queries[1]})"
                scores = self.llm.rerank(rq, [f"{h.title}\n{h.summary}\n{h.text}"[:1500] for h in hits])
                for h, sc in zip(hits, scores):
                    h.score = float(sc) + 0.05 * h.score * RRF_K   # rerank dominates, fusion tie-breaks
                    h.why.append("rerank")
            except LLMError as e:
                log.info("rerank skipped: %s", e)
        hits.sort(key=lambda h: -h.score)
        return _diversify(hits, k, per_file or L("per_file", 2)), plan

    def _usage_hits(self, question: str, idents: list[str], repos: list[str] | None, limit: int = 24) -> list[int]:
        """Chunks that USE a named class or method (call / new / extends / implements sites), from the
        graph. `Class.method` -> callers of that method; `Class` -> code that extends, implements,
        instantiates or calls it. Gives "who calls / which classes extend X" questions the real sites,
        which text search rarely ranks (the call site does not mention the question's words)."""
        pairs = re.findall(r"\b([A-Z]\w+)[.#]([a-z]\w*)\b", question)
        names = [i for i in idents if re.fullmatch(r"[A-Z]\w+", i)]
        names += re.findall(r"\b[A-Z]\w*[a-z]\w*[A-Z]\w*\b", question)
        db, rows = self.store.db, []
        rscope = "" if not repos else f" AND repo IN ({','.join('?' * len(repos))})"
        rargs = list(repos or [])
        for cls, meth in pairs[:4]:
            rows += db.execute("SELECT repo, path, line FROM edges WHERE rel='calls' AND dst LIKE ?" + rscope
                               + " LIMIT 60", [f"method:%.{cls}#{meth}", *rargs]).fetchall()
        for cls in list(dict.fromkeys(n for n in names if n not in {c for c, _ in pairs}))[:4]:
            rows += db.execute("SELECT repo, path, line FROM edges WHERE rel IN ('extends','implements','instantiates') "
                               "AND dst LIKE ?" + rscope + " LIMIT 60", [f"class:%.{cls}", *rargs]).fetchall()
        # many sites: prefer files whose path matches the question's words ("service" -> *ServiceImpl.java)
        words = {w for w in re.findall(r"[a-z]{4,}", question.lower())} - {"which", "what", "classes", "class",
                                                                           "calls", "call", "does", "methods"}
        rows = sorted(rows, key=lambda r: -sum(w.rstrip("s") in r["path"].lower() for w in words))
        ids: list[int] = []
        for r in rows:
            for c in self.store.chunks_for_path(r["repo"], r["path"], r["line"] or 1)[:1]:
                ids.append(c["id"])
        return list(dict.fromkeys(ids))[:limit]

    # ------------------------------------------------------------------ graph
    def _graph_expand(self, ids: list[int]) -> list[tuple[int, str]]:
        out: list[tuple[int, str]] = []
        for c in self.store.chunks(ids):
            meta = c["meta"] if isinstance(c["meta"], dict) else {}
            nodes = []
            if c["kind"] == "deo" and meta.get("deo_id"):
                nodes.append(f"deo:{meta.get('category')}/{meta['deo_id']}")
            if c["kind"] == "wiring" and meta.get("trigger"):
                nodes.append(f"trigger:{meta['trigger']}")
            if meta.get("fqn"):
                nodes.append(f"class:{meta['fqn']}")
            for n in nodes:
                done: set[str] = set()
                for e in self.store.edges_to(n, limit=15) + self._edges_out(n, 25):
                    other = e["src"] if e["dst"] == n else e["dst"]
                    if other.startswith("method:"):          # a call: the callee's class has the code
                        other = "class:" + other[7:].split("#", 1)[0]
                    if other in done or other == n:
                        continue
                    done.add(other)
                    for cid in self._chunks_for_node(other, e)[:1]:
                        out.append((cid, f"graph:{e['rel']}"))
        return out[:30]

    def _edges_out(self, n: str, limit: int) -> list[dict]:
        """Outgoing edges worth expanding: skip JDK types (no code in the index) and list structural
        links (extends / wiring / binds…) before the many call edges, one edge per callee class."""
        rows = self.store.db.execute(
            "SELECT * FROM edges WHERE src=? AND dst NOT LIKE 'class:java.%' AND dst NOT LIKE 'method:java.%' "
            "AND dst NOT LIKE 'class:javax.%' AND dst NOT LIKE 'method:javax.%' AND dst NOT LIKE 'class:groovy.%' "
            "ORDER BY CASE WHEN rel IN ('calls','imports') THEN 1 ELSE 0 END, id", (n,)).fetchall()
        out, seen = [], set()
        for r in rows:
            d = dict(r)
            key = d["dst"].split("#", 1)[0].replace("method:", "class:", 1)
            if key in seen:
                continue
            seen.add(key)
            out.append(d)
            if len(out) >= limit:
                break
        return out

    def _chunks_for_node(self, n: str, e: dict) -> list[int]:
        kind, _, name = n.partition(":")
        if kind == "deo":
            cat, _, did = name.partition("/")
            syms = [s for s in self.store.find_symbols(did, kinds=["deo"], fuzzy=False) if s["container"] == cat]
        elif kind == "trigger":
            syms = self.store.find_symbols(name, kinds=["wiring"], fuzzy=False)
        elif kind == "class":
            syms = self.store.find_symbols(name.rsplit(".", 1)[-1], kinds=["class", "interface"], fuzzy=False)
            syms = [s for s in syms if (s["meta"] or {}).get("fqn") == name] or syms[:1]
        else:
            return []
        ids = []
        for s in syms[:2]:
            ids += [c["id"] for c in self.store.chunks_for_path(s["repo"], s["path"], s["line"])[:1]]
        return ids


def _diversify(hits: list[Hit], k: int, per_file: int = 2) -> list[Hit]:
    """Cap chunks per file (PDFs: per 20-page section) and per whole document/archive, so one big
    PDF or jar cannot crowd out project code. Skipped hits backfill if the list would be short."""
    out, spill, per = [], [], {}
    doc_cap = max(per_file + 1, k // 3)
    for h in hits:
        doc = (h.repo, h.path.split("!/")[0])
        key = (h.repo, h.path, (h.page or 0) // 20 if h.kind == "pdf" else 0)
        if per.get(key, 0) >= per_file or per.get(doc, 0) >= doc_cap:
            spill.append(h)
            continue
        per[key] = per.get(key, 0) + 1
        per[doc] = per.get(doc, 0) + 1
        out.append(h)
        if len(out) >= k:
            return out
    return out + spill[:k - len(out)]


def format_hits(hits: list[Hit], max_chars: int = 2500) -> str:
    parts = []
    for i, h in enumerate(hits, 1):
        body = h.text if len(h.text) <= max_chars else h.text[:max_chars] + "\n…[truncated; use read_file]"
        parts.append(f"### [{i}] {h.cite()} {h.kind}: {h.title}\n"
                     + (f"summary: {h.summary[:400]}\n" if h.summary else "") + body)
    return "\n\n".join(parts) if parts else "(no results)"
