"""Knowledge store: one SQLite file holding every repo's chunks, symbols, graph edges and vectors.

Everything carries a `repo` column, so adding a codebase is just more rows; queries can be
scoped to a set of repos (a repo plus its `depends_on`) or span all of them.

  files     (repo, path) -> content hash, for incremental ingestion
  chunks    retrievable text units + FTS5 index (BM25) over title/summary/terms/text
  symbols   exact names (classes, DEOs, bindings, triggers, methods, config keys...)
  edges     typed graph between 'kind:name' nodes
  vectors   float32 embeddings per chunk (loaded into a numpy matrix for search)
  repo_info per-repo key/value (stats, LLM-written repo card)
"""
from __future__ import annotations

import json
import re
import sqlite3
import threading
from pathlib import Path
from typing import Iterable

import numpy as np

from .ingest.model import Chunk, Edge, Symbol

SCHEMA = """
PRAGMA journal_mode=WAL;
CREATE TABLE IF NOT EXISTS files(
  repo TEXT, path TEXT, sha TEXT, size INT, extractor TEXT, n_chunks INT,
  PRIMARY KEY(repo, path));
CREATE TABLE IF NOT EXISTS chunks(
  id INTEGER PRIMARY KEY, repo TEXT, file TEXT, path TEXT, kind TEXT, title TEXT,
  text TEXT, summary TEXT, start_line INT, end_line INT, page INT, meta TEXT);
CREATE INDEX IF NOT EXISTS chunks_file ON chunks(repo, file);
CREATE INDEX IF NOT EXISTS chunks_kind ON chunks(repo, kind);
CREATE VIRTUAL TABLE IF NOT EXISTS chunks_fts USING fts5(
  title, summary, terms, text, tokenize='unicode61 remove_diacritics 2');
CREATE TABLE IF NOT EXISTS symbols(
  id INTEGER PRIMARY KEY, repo TEXT, file TEXT, name TEXT, lname TEXT, kind TEXT, path TEXT,
  line INT, signature TEXT, container TEXT, meta TEXT);
CREATE INDEX IF NOT EXISTS sym_name ON symbols(lname);
CREATE INDEX IF NOT EXISTS sym_file ON symbols(repo, file);
CREATE INDEX IF NOT EXISTS sym_kind ON symbols(repo, kind);
CREATE TABLE IF NOT EXISTS edges(
  id INTEGER PRIMARY KEY, repo TEXT, file TEXT, src TEXT, rel TEXT, dst TEXT, path TEXT,
  line INT, meta TEXT);
CREATE INDEX IF NOT EXISTS edge_src ON edges(src);
CREATE INDEX IF NOT EXISTS edge_dst ON edges(dst);
CREATE INDEX IF NOT EXISTS edge_file ON edges(repo, file);
CREATE TABLE IF NOT EXISTS vectors(chunk_id INTEGER PRIMARY KEY, model TEXT, vec BLOB);
CREATE TABLE IF NOT EXISTS repo_info(repo TEXT, key TEXT, value TEXT, PRIMARY KEY(repo, key));
"""

_CAMEL = re.compile(r"[A-Z]+(?=[A-Z][a-z])|[A-Z]?[a-z]+|[A-Z]+|\d+")


def split_terms(text: str, limit: int = 4000) -> str:
    """Identifier expansion for BM25: OpcenterNewCarrier_1 -> 'opcenter new carrier 1'."""
    out = []
    for ident in set(re.findall(r"[A-Za-z_][A-Za-z0-9_]{3,}", text[:200_000])):
        parts = _CAMEL.findall(ident)
        if len(parts) > 1:
            out.append(" ".join(p.lower() for p in parts))
        if len(out) >= limit:
            break
    return " ".join(out)


def fts_query(q: str) -> str:
    """Turn free text into a safe FTS5 OR-query (with camel-case splitting)."""
    toks = set()
    for w in re.findall(r"[A-Za-z0-9_]+", q):
        toks.add(w.lower())
        for p in _CAMEL.findall(w):
            if len(p) > 1:
                toks.add(p.lower())
    toks = [t for t in toks if len(t) > 1 and t not in _STOP]
    return " OR ".join(f'"{t}"' for t in sorted(toks)[:64])


_STOP = set("""a an the and or of to in on for is are was be by with as at it this that from how what
which why when where who do does did can could should would will i we you my our your me use used using
into about there their them then than also any all some not no yes get set""".split())


class Store:
    def __init__(self, path: Path):
        self.path = Path(path)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self._local = threading.local()
        self.db.executescript(SCHEMA)
        self._vec_cache: tuple | None = None

    # ------------------------------------------------------------------ connection
    @property
    def db(self) -> sqlite3.Connection:
        c = getattr(self._local, "c", None)
        if c is None:
            c = sqlite3.connect(self.path, check_same_thread=False)
            c.row_factory = sqlite3.Row
            self._local.c = c
        return c

    def commit(self) -> None:
        self.db.commit()

    # ------------------------------------------------------------------ writes
    def file_sha(self, repo: str, path: str, extractor: str | None = None) -> str | None:
        """Stored content hash; None if unknown or (when given) it was indexed by another extractor,
        so changing a profile's extractor rules re-indexes the affected files."""
        r = self.db.execute("SELECT sha, extractor FROM files WHERE repo=? AND path=?", (repo, path)).fetchone()
        if not r or (extractor is not None and r["extractor"] != extractor):
            return None
        return r["sha"]

    def known_files(self, repo: str) -> set[str]:
        return {r[0] for r in self.db.execute("SELECT path FROM files WHERE repo=?", (repo,))}

    def delete_file(self, repo: str, path: str) -> None:
        ids = [r[0] for r in self.db.execute("SELECT id FROM chunks WHERE repo=? AND file=?", (repo, path))]
        if ids:
            q = ",".join("?" * len(ids))
            self.db.execute(f"DELETE FROM chunks_fts WHERE rowid IN ({q})", ids)
            self.db.execute(f"DELETE FROM vectors WHERE chunk_id IN ({q})", ids)
        for t in ("chunks", "symbols", "edges"):
            self.db.execute(f"DELETE FROM {t} WHERE repo=? AND file=?", (repo, path))
        self.db.execute("DELETE FROM files WHERE repo=? AND path=?", (repo, path))
        self._vec_cache = None

    def delete_repo(self, repo: str) -> None:
        for (p,) in list(self.db.execute("SELECT path FROM files WHERE repo=?", (repo,))):
            self.delete_file(repo, p)
        self.db.execute("DELETE FROM repo_info WHERE repo=?", (repo,))

    def put_file(self, repo: str, file: str, sha: str, size: int, extractor: str,
                 chunks: list[Chunk], symbols: list[Symbol], edges: list[Edge]) -> None:
        self.delete_file(repo, file)
        db = self.db
        for c in chunks:
            cur = db.execute(
                "INSERT INTO chunks(repo,file,path,kind,title,text,summary,start_line,end_line,page,meta)"
                " VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                (repo, file, c.path, c.kind, c.title, c.text, c.summary, c.start_line, c.end_line,
                 c.page, json.dumps(c.meta, default=str)))
            db.execute("INSERT INTO chunks_fts(rowid,title,summary,terms,text) VALUES(?,?,?,?,?)",
                       (cur.lastrowid, c.title, c.summary,
                        split_terms(c.title + " " + c.summary + " " + c.text), c.text))
        db.executemany(
            "INSERT INTO symbols(repo,file,name,lname,kind,path,line,signature,container,meta)"
            " VALUES(?,?,?,?,?,?,?,?,?,?)",
            [(repo, file, s.name, s.name.lower(), s.kind, s.path, s.line, s.signature, s.container,
              json.dumps(s.meta, default=str)) for s in symbols])
        db.executemany(
            "INSERT INTO edges(repo,file,src,rel,dst,path,line,meta) VALUES(?,?,?,?,?,?,?,?)",
            [(repo, file, e.src, e.rel, e.dst, e.path, e.line, json.dumps(e.meta, default=str))
             for e in edges])
        db.execute("INSERT OR REPLACE INTO files(repo,path,sha,size,extractor,n_chunks) VALUES(?,?,?,?,?,?)",
                   (repo, file, sha, size, extractor, len(chunks)))

    def set_info(self, repo: str, key: str, value) -> None:
        self.db.execute("INSERT OR REPLACE INTO repo_info(repo,key,value) VALUES(?,?,?)",
                        (repo, key, json.dumps(value, default=str)))

    def info(self, repo: str, key: str, default=None):
        r = self.db.execute("SELECT value FROM repo_info WHERE repo=? AND key=?", (repo, key)).fetchone()
        return json.loads(r[0]) if r else default

    # ------------------------------------------------------------------ vectors
    def chunks_missing_vectors(self, model: str, repos: Iterable[str] | None = None) -> list[sqlite3.Row]:
        sql = ("SELECT c.id, c.title, c.summary, c.text, c.kind, c.repo FROM chunks c "
               "LEFT JOIN vectors v ON v.chunk_id=c.id AND v.model=? WHERE v.chunk_id IS NULL")
        args: list = [model]
        if repos:
            repos = list(repos)
            sql += f" AND c.repo IN ({','.join('?' * len(repos))})"
            args += repos
        return list(self.db.execute(sql, args))

    def put_vectors(self, model: str, ids: list[int], vecs: np.ndarray) -> None:
        vecs = np.asarray(vecs, dtype=np.float32)
        norms = np.linalg.norm(vecs, axis=1, keepdims=True) + 1e-9
        vecs = vecs / norms
        self.db.executemany("INSERT OR REPLACE INTO vectors(chunk_id,model,vec) VALUES(?,?,?)",
                            [(i, model, v.tobytes()) for i, v in zip(ids, vecs)])
        self._vec_cache = None

    def _matrix(self, model: str):
        if self._vec_cache and self._vec_cache[0] == model:
            return self._vec_cache[1:]
        rows = list(self.db.execute(
            "SELECT v.chunk_id, c.repo, v.vec FROM vectors v JOIN chunks c ON c.id=v.chunk_id WHERE v.model=?",
            (model,)))
        if not rows:
            self._vec_cache = (model, np.zeros(0, dtype=np.int64), np.array([]), np.zeros((0, 1), np.float32))
        else:
            ids = np.array([r[0] for r in rows], dtype=np.int64)
            repos = np.array([r[1] for r in rows])
            mat = np.vstack([np.frombuffer(r[2], dtype=np.float32) for r in rows])
            self._vec_cache = (model, ids, repos, mat)
        return self._vec_cache[1:]

    def dense_search(self, model: str, qvec: np.ndarray, k: int, repos: list[str] | None = None,
                     kinds: list[str] | None = None) -> list[tuple[int, float]]:
        ids, rrepos, mat = self._matrix(model)
        if len(ids) == 0:
            return []
        q = np.asarray(qvec, dtype=np.float32)
        q = q / (np.linalg.norm(q) + 1e-9)
        scores = mat @ q
        if repos:
            scores = np.where(np.isin(rrepos, repos), scores, -np.inf)
        order = np.argsort(-scores)[: k * (4 if kinds else 1)]
        res = [(int(ids[i]), float(scores[i])) for i in order if np.isfinite(scores[i])]
        if kinds:
            keep = self._kinds_of([i for i, _ in res])
            res = [(i, s) for i, s in res if keep.get(i) in kinds]
        return res[:k]

    def _kinds_of(self, ids: list[int]) -> dict[int, str]:
        if not ids:
            return {}
        q = ",".join("?" * len(ids))
        return {r[0]: r[1] for r in self.db.execute(f"SELECT id, kind FROM chunks WHERE id IN ({q})", ids)}

    # ------------------------------------------------------------------ reads
    @staticmethod
    def _scope(col: str, repos: list[str] | None, kinds: list[str] | None, kcol: str = "kind"):
        sql, args = "", []
        if repos:
            sql += f" AND {col} IN ({','.join('?' * len(repos))})"
            args += list(repos)
        if kinds:
            sql += f" AND {kcol} IN ({','.join('?' * len(kinds))})"
            args += list(kinds)
        return sql, args

    def bm25(self, query: str, k: int, repos: list[str] | None = None,
             kinds: list[str] | None = None) -> list[tuple[int, float]]:
        q = fts_query(query)
        if not q:
            return []
        scope, args = self._scope("c.repo", repos, kinds, "c.kind")
        try:
            rows = self.db.execute(
                "SELECT c.id, bm25(chunks_fts, 4.0, 2.0, 1.5, 1.0) AS s FROM chunks_fts "
                "JOIN chunks c ON c.id = chunks_fts.rowid WHERE chunks_fts MATCH ?"
                f"{scope} ORDER BY s LIMIT ?", [q, *args, k]).fetchall()
        except sqlite3.OperationalError:
            return []
        return [(r[0], -r[1]) for r in rows]

    def chunk(self, cid: int) -> dict | None:
        r = self.db.execute("SELECT * FROM chunks WHERE id=?", (cid,)).fetchone()
        return _row(r) if r else None

    def chunks(self, ids: list[int]) -> list[dict]:
        if not ids:
            return []
        q = ",".join("?" * len(ids))
        by = {r["id"]: _row(r) for r in self.db.execute(f"SELECT * FROM chunks WHERE id IN ({q})", ids)}
        return [by[i] for i in ids if i in by]

    def chunks_for_path(self, repo: str, path: str, line: int | None = None) -> list[dict]:
        rows = self.db.execute("SELECT * FROM chunks WHERE repo=? AND path=? ORDER BY start_line",
                               (repo, path)).fetchall()
        out = [_row(r) for r in rows]
        if line is not None:
            out = [c for c in out if c["start_line"] <= line <= max(c["end_line"], c["start_line"])] or out
        return out

    def find_symbols(self, name: str, kinds: list[str] | None = None, repos: list[str] | None = None,
                     limit: int = 30, fuzzy: bool = True) -> list[dict]:
        scope, args = self._scope("repo", repos, kinds)
        rows = self.db.execute(f"SELECT * FROM symbols WHERE lname=?{scope} LIMIT ?",
                               [name.lower(), *args, limit]).fetchall()
        if not rows and fuzzy:
            rows = self.db.execute(f"SELECT * FROM symbols WHERE lname LIKE ?{scope} LIMIT ?",
                                   [f"%{name.lower()}%", *args, limit]).fetchall()
        return [_row(r) for r in rows]

    def symbols_by_kind(self, kind: str, repos: list[str] | None = None, limit: int = 100000) -> list[dict]:
        scope, args = self._scope("repo", repos, None)
        return [_row(r) for r in self.db.execute(
            f"SELECT * FROM symbols WHERE kind=?{scope} LIMIT ?", [kind, *args, limit])]

    def edges_from(self, node: str, rel: str | None = None, limit: int = 200) -> list[dict]:
        sql, args = "SELECT * FROM edges WHERE src=?", [node]
        if rel:
            sql, args = sql + " AND rel=?", args + [rel]
        return [_row(r) for r in self.db.execute(sql + " LIMIT ?", args + [limit])]

    def edges_to(self, node: str, rel: str | None = None, limit: int = 200) -> list[dict]:
        sql, args = "SELECT * FROM edges WHERE dst=?", [node]
        if rel:
            sql, args = sql + " AND rel=?", args + [rel]
        return [_row(r) for r in self.db.execute(sql + " LIMIT ?", args + [limit])]

    def nodes_like(self, pattern: str, limit: int = 50) -> list[str]:
        rows = self.db.execute("SELECT DISTINCT src FROM edges WHERE src LIKE ? LIMIT ?",
                               (pattern, limit)).fetchall()
        rows += self.db.execute("SELECT DISTINCT dst FROM edges WHERE dst LIKE ? LIMIT ?",
                                (pattern, limit)).fetchall()
        return list(dict.fromkeys(r[0] for r in rows))[:limit]

    def stats(self) -> dict:
        out = {}
        for r in self.db.execute("SELECT repo, COUNT(*) n FROM files GROUP BY repo"):
            out[r["repo"]] = {"files": r["n"]}
        for t in ("chunks", "symbols", "edges"):
            for r in self.db.execute(f"SELECT repo, COUNT(*) n FROM {t} GROUP BY repo"):
                out.setdefault(r["repo"], {})[t] = r["n"]
        for r in self.db.execute("SELECT c.repo, COUNT(*) n FROM vectors v JOIN chunks c ON c.id=v.chunk_id "
                                 "GROUP BY c.repo"):
            out.setdefault(r["repo"], {})["vectors"] = r["n"]
        return out

    def kind_counts(self, repo: str) -> dict:
        return {r[0]: r[1] for r in self.db.execute(
            "SELECT kind, COUNT(*) FROM chunks WHERE repo=? GROUP BY kind ORDER BY 2 DESC", (repo,))}


def _row(r: sqlite3.Row) -> dict:
    d = dict(r)
    if "meta" in d and isinstance(d["meta"], str):
        try:
            d["meta"] = json.loads(d["meta"])
        except ValueError:
            pass
    return d
