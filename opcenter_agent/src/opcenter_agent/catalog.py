"""In-memory metadata catalog built from the Designer SQLite export (read-only).

Gives the agent things the MCP server does not:
  * fast fuzzy name resolution across CDOs / tables / columns / CLFs / queries
  * a join graph between DB tables, built from three independent sources:
      1. CDO object-reference fields  (field column -> referenced CDO's table PK)   [metadata]
      2. join predicates mined from the 2.4k production named queries           [usage]
      3. naming convention  <X>Id column -> table X primary key <X>Id            [heuristic]
  * a set of known table/column names used by the SQL validator and the answer verifier.
"""
from __future__ import annotations

import heapq
import logging
import re
import sqlite3
import time
from collections import defaultdict
from dataclasses import dataclass, field
from typing import Iterable, Optional

from rapidfuzz import fuzz, process

log = logging.getLogger(__name__)

# edge cost by provenance: lower = preferred
COST = {"query": 1.0, "metadata": 1.2, "naming": 2.0}


@dataclass
class Edge:
    a_table: str
    a_col: str
    b_table: str
    b_col: str
    source: str
    count: int = 1

    def cond(self, a_alias: str | None = None, b_alias: str | None = None) -> str:
        return f"{a_alias or self.a_table}.{self.a_col} = {b_alias or self.b_table}.{self.b_col}"


@dataclass
class Catalog:
    tables: dict[str, dict] = field(default_factory=dict)          # UPPER name -> {name, columns{UPPER:name}, pk[]}
    cdo_table: dict[str, str] = field(default_factory=dict)        # CDO name -> table name
    cdos: set[str] = field(default_factory=set)
    clfs: set[str] = field(default_factory=set)
    queries: dict[str, str] = field(default_factory=dict)          # name -> sql text
    functions: set[str] = field(default_factory=set)
    fields: set[str] = field(default_factory=set)
    adj: dict[str, list[Edge]] = field(default_factory=lambda: defaultdict(list))
    build_ms: float = 0.0

    # ------------------------------------------------------------------ build
    @classmethod
    def load(cls, sqlite_path: str) -> "Catalog":
        t0 = time.time()
        con = sqlite3.connect(f"file:{sqlite_path}?mode=ro", uri=True)
        con.row_factory = sqlite3.Row
        c = cls()
        c._load_tables(con)
        c._load_names(con)
        c._edges_from_metadata(con)
        c._edges_from_queries()
        c._edges_from_naming()
        con.close()
        c.build_ms = (time.time() - t0) * 1000
        log.info("catalog: %d tables, %d CDOs, %d edges in %.0f ms", len(c.tables), len(c.cdos),
                 sum(len(v) for v in c.adj.values()) // 2, c.build_ms)
        return c

    def _load_tables(self, con):
        for r in con.execute("SELECT DBTableID, DBTableName FROM DBTableDefinition"):
            self.tables.setdefault(r["DBTableName"].upper(), {"name": r["DBTableName"], "columns": {}, "pk": [], "ids": set()})
            self.tables[r["DBTableName"].upper()]["ids"].add(r["DBTableID"])
        id2t = {i: k for k, v in self.tables.items() for i in v["ids"]}
        for r in con.execute("SELECT DBTableID, ColumnName, PrimaryKeySequence, ColumnUsageId FROM DBColumns "
                             "ORDER BY DBTableID, ColumnSequence"):
            t = id2t.get(r["DBTableID"])
            if not t or not r["ColumnName"]:
                continue
            tb = self.tables[t]
            tb["columns"][r["ColumnName"].upper()] = r["ColumnName"]
            if (r["PrimaryKeySequence"] or 0) > 0 and r["ColumnName"] not in tb["pk"]:
                tb["pk"].append(r["ColumnName"])
        self._id2t = id2t

    def _load_names(self, con):
        for r in con.execute("SELECT c.CDOName, c.DefaultTableID FROM CDODefinition c"):
            self.cdos.add(r["CDOName"])
            t = self._id2t.get(r["DefaultTableID"])
            if t:
                self.cdo_table.setdefault(r["CDOName"], self.tables[t]["name"])
        self.clfs = {r[0] for r in con.execute("SELECT CLFName FROM CLFDefinition") if r[0]}
        self.functions = {r[0] for r in con.execute("SELECT Name FROM FunctionDefinition") if r[0]}
        self.fields = {r[0] for r in con.execute("SELECT DISTINCT FieldName FROM CDOFields") if r[0]}
        for r in con.execute("SELECT q.Name, qt.QueryText, qt.DBTypeID FROM QueryDef q "
                             "JOIN QueryText qt ON qt.QueryDefID = q.QueryDefID ORDER BY qt.DBTypeID DESC"):
            # prefer Oracle (2) / generic (0) text; SQLServer (1) only if nothing else
            if r["Name"] not in self.queries or r["DBTypeID"] in (0, 2):
                self.queries[r["Name"]] = r["QueryText"] or ""

    def _add_edge(self, a_t, a_c, b_t, b_c, source):
        A, B = a_t.upper(), b_t.upper()
        if A not in self.tables or B not in self.tables or (A == B and a_c.upper() == b_c.upper()):
            return
        a_t, b_t = self.tables[A]["name"], self.tables[B]["name"]
        a_c = self.tables[A]["columns"].get(a_c.upper())
        b_c = self.tables[B]["columns"].get(b_c.upper())
        if not a_c or not b_c:
            return
        for e in self.adj[A]:
            if e.b_table.upper() == B and e.a_col.upper() == a_c.upper() and e.b_col.upper() == b_c.upper():
                e.count += 1
                if COST[source] < COST[e.source]:
                    e.source = source
                for r in self.adj[B]:
                    if r.b_table.upper() == A and r.a_col.upper() == b_c.upper() and r.b_col.upper() == a_c.upper():
                        r.count += 1
                        r.source = e.source
                return
        self.adj[A].append(Edge(a_t, a_c, b_t, b_c, source))
        self.adj[B].append(Edge(b_t, b_c, a_t, a_c, source))

    def _pk(self, table: str) -> Optional[str]:
        tb = self.tables.get(table.upper())
        if not tb:
            return None
        guess = f"{tb['name']}Id".upper()
        if guess in tb["columns"]:
            return tb["columns"][guess]
        return tb["pk"][0] if tb["pk"] else None

    def _edges_from_metadata(self, con):
        q = """
          SELECT f.DBTableID AS tid, f.DBColumnID AS cid, tgt.DefaultTableID AS ttid
          FROM CDOFields f
          JOIN FieldDefinitions fd ON fd.FieldDefID = f.FieldDefID
          JOIN CDODefinition tgt ON tgt.CDODefID = fd.CDODefID
          WHERE f.CPPDataTypeID = 5 AND f.DBTableID > 0 AND f.DBColumnID > 0 AND tgt.DefaultTableID > 0
        """
        colname = {r[0]: r[1] for r in con.execute("SELECT DBColumnID, ColumnName FROM DBColumns")}
        for r in con.execute(q):
            src_t = self._id2t.get(r["tid"])
            dst_t = self._id2t.get(r["ttid"])
            col = colname.get(r["cid"])
            if src_t and dst_t and col:
                pk = self._pk(dst_t)
                if pk:
                    self._add_edge(src_t, col, dst_t, pk, "metadata")

    def _edges_from_queries(self):
        import sqlglot
        from sqlglot import exp
        logging.getLogger("sqlglot").setLevel(logging.ERROR)
        for sql in self.queries.values():
            if not sql or not re.search(r"\bjoin\b|\bwhere\b", sql, re.I):
                continue
            try:
                tree = sqlglot.parse_one(re.sub(r"\?(\w+)", r":\1", sql), read="oracle")
            except Exception:  # noqa: BLE001
                continue
            alias = {}
            for t in tree.find_all(exp.Table):
                alias[(t.alias_or_name or "").upper()] = t.name
                alias[t.name.upper()] = t.name
            for eq in tree.find_all(exp.EQ):
                l, r = eq.left, eq.right
                if isinstance(l, exp.Column) and isinstance(r, exp.Column) and l.table and r.table:
                    lt, rt = alias.get(l.table.upper()), alias.get(r.table.upper())
                    if lt and rt:
                        self._add_edge(lt, l.name, rt, r.name, "query")

    def _edges_from_naming(self):
        pk_index = {}
        for k, tb in self.tables.items():
            pk = self._pk(k)
            if pk and pk.upper() == f"{tb['name']}Id".upper():
                pk_index[pk.upper()] = tb["name"]
        for k, tb in self.tables.items():
            for cu, cname in tb["columns"].items():
                if cu.endswith("ID") and cu in pk_index and pk_index[cu].upper() != k:
                    self._add_edge(tb["name"], cname, pk_index[cu], cname, "naming")

    # ------------------------------------------------------------------ lookup
    def table(self, name: str) -> Optional[dict]:
        return self.tables.get((name or "").upper())

    def resolve(self, text: str, kinds: Iterable[str] = ("cdo", "table", "clf", "query", "field", "function"),
                limit: int = 8) -> list[dict]:
        """Fuzzy-resolve a user-supplied name. Exact (case-insensitive) first, then token similarity."""
        pools = {
            "cdo": self.cdos, "table": [v["name"] for v in self.tables.values()], "clf": self.clfs,
            "query": self.queries.keys(), "field": self.fields, "function": self.functions,
        }
        t = text.strip()
        out = []
        for k in kinds:
            pool = list(pools[k])
            exact = [p for p in pool if p.lower() == t.lower()]
            for p in exact:
                out.append({"kind": k, "name": p, "score": 100})
            sub = [p for p in pool if t.lower() in p.lower() and p not in exact][:limit]
            for p in sub:
                out.append({"kind": k, "name": p, "score": 90 - min(30, len(p) - len(t))})
            for p, s, _ in process.extract(t, pool, scorer=fuzz.WRatio, limit=limit):
                if s >= 75 and p not in exact and p not in sub:
                    out.append({"kind": k, "name": p, "score": round(s * 0.85, 1)})
        out.sort(key=lambda d: -d["score"])
        seen, res = set(), []
        for d in out:
            key = (d["kind"], d["name"])
            if key not in seen:
                seen.add(key)
                res.append(d)
        return res[:limit * 2]

    def neighbors(self, table: str, limit: int = 40) -> list[dict]:
        edges = sorted(self.adj.get(table.upper(), []), key=lambda e: (COST[e.source], -e.count))
        return [{"join": e.cond(), "to_table": e.b_table, "source": e.source, "seen_in_queries": e.count if e.source == "query" else 0}
                for e in edges[:limit]]

    def join_path(self, tables: list[str], max_hops: int = 5) -> dict:
        """Connect all given tables (Steiner-tree approximation via successive shortest paths)."""
        names = []
        for t in tables:
            tb = self.table(t)
            if not tb:
                sugg = [d["name"] for d in self.resolve(t, ("table",), 5)]
                return {"error": f"Unknown table '{t}'", "did_you_mean": sugg}
            names.append(tb["name"].upper())
        tree_nodes = {names[0]}
        used: list[Edge] = []
        for target in names[1:]:
            if target in tree_nodes:
                continue
            path = self._dijkstra(tree_nodes, target, max_hops)
            if path is None:
                return {"error": f"No join path found to {self.tables[target]['name']} within {max_hops} hops",
                        "partial_joins": [e.cond() for e in used]}
            for e in path:
                used.append(e)
                tree_nodes.add(e.a_table.upper())
                tree_nodes.add(e.b_table.upper())
        return {
            "tables": sorted({self.tables[n]["name"] for n in tree_nodes}),
            "joins": [{"on": e.cond(), "source": e.source} for e in used],
            "note": "source=query means the join is used by existing production queries (most reliable); "
                    "metadata = CDO object reference; naming = column-name convention (verify).",
        }

    def _dijkstra(self, starts: set[str], target: str, max_hops: int) -> Optional[list[Edge]]:
        pq = [(0.0, 0, s, []) for s in starts]
        heapq.heapify(pq)
        best = {s: 0.0 for s in starts}
        n = 0
        while pq:
            cost, hops, node, path = heapq.heappop(pq)
            if node == target:
                return path
            if hops >= max_hops:
                continue
            for e in self.adj.get(node, []):
                nxt = e.b_table.upper()
                c = cost + COST[e.source] - min(0.3, 0.02 * e.count)
                if c < best.get(nxt, 1e9):
                    best[nxt] = c
                    n += 1
                    heapq.heappush(pq, (c, hops + 1, nxt, path + [e]))
        return None

    def queries_using(self, tables: list[str], text: str = "", limit: int = 8) -> list[dict]:
        """Existing named queries that touch all the given tables (and optionally match text)."""
        pats = [re.compile(rf"\b{re.escape(t)}\b", re.I) for t in tables if t]
        tx = text.lower().split() if text else []
        hits = []
        for name, sql in self.queries.items():
            if pats and not all(p.search(sql) for p in pats):
                continue
            score = sum(1 for w in tx if w in name.lower() or w in sql.lower())
            if not pats and score == 0:
                continue
            is_select = bool(re.match(r"\s*(select|with)\b", sql, re.I))
            hits.append((score + (2 if is_select else 0) - len(sql) / 5000, name, sql))
        hits.sort(key=lambda h: -h[0])
        return [{"name": n, "sql": s[:1500]} for _, n, s in hits[:limit]]

    def name_hints(self, text: str, limit: int = 8) -> list[dict]:
        """Exact (case-insensitive) catalog matches for identifier-like words in free text.
        Used only as context for the model, never for routing."""
        if not hasattr(self, "_lower_index"):
            idx: dict[str, list[tuple[str, str]]] = defaultdict(list)
            for kind, pool in (("cdo", self.cdos), ("clf", self.clfs), ("query", self.queries.keys()),
                               ("table", [v["name"] for v in self.tables.values()])):
                for n in pool:
                    idx[n.lower()].append((kind, n))
            self._lower_index = idx
        out, seen = [], set()
        for tok in re.findall(r"[A-Za-z_][A-Za-z0-9_]{3,}", text):
            hits = self._lower_index.get(tok.lower())
            if not hits or tok.lower() in seen:
                continue
            seen.add(tok.lower())
            name = hits[0][1]
            d = {"mentioned": tok, "name": name, "kinds": sorted({k for k, _ in hits})}
            if name in self.cdo_table:
                d["table"] = self.cdo_table[name]
            out.append(d)
            if len(out) >= limit:
                break
        return out

    def is_known_name(self, token: str) -> bool:
        u = token.upper()
        if not hasattr(self, "_all_cols"):
            self._all_cols = {c for tb in self.tables.values() for c in tb["columns"]}
            self._funcs_l = {f.lower() for f in self.functions}
        return (u in self.tables or token in self.cdos or token in self.clfs or token in self.queries
                or token in self.fields or token.lower() in self._funcs_l or u in self._all_cols)

    # ------------------------------------------------------------------ session overlay
    def _invalidate(self):
        for a in ("_all_cols", "_funcs_l", "_lower_index"):
            self.__dict__.pop(a, None)

    def register_designer_xml(self, xml: str) -> dict:
        """Overlay objects created by an approved Designer write (generated import XML) onto the
        catalog, so later validate_sql / resolve_names / the verifier know them in this session.
        `xml` is the XML text or a path to the file. Returns what was added."""
        import os
        import xml.etree.ElementTree as ET
        text = xml
        if len(xml) < 1024 and os.path.exists(xml):
            with open(xml, encoding="utf-8", errors="replace") as f:
                text = f.read()
        root = ET.fromstring(text)
        added: dict[str, list] = defaultdict(list)
        for t in root.iter("DBTableDefinition"):
            tname = t.get("Name")
            if not tname:
                continue
            tb = self.tables.setdefault(tname.upper(), {"name": tname, "columns": {}, "pk": [], "ids": set()})
            if t.get("Action") == "Create":
                added["tables"].append(tname)
            for col in t.iter("DBColumnDefinition"):
                cname = (col.findtext("Attributes/DBColumnName") or col.get("Name") or "").strip()
                if cname and cname.upper() not in tb["columns"]:
                    tb["columns"][cname.upper()] = cname
                    added["columns"].append(f"{tname}.{cname}")
                if cname and (col.findtext("Attributes/PrimaryKeySequence") or "0").strip() not in ("", "0") \
                        and cname not in tb["pk"]:
                    tb["pk"].append(cname)
        for c in root.iter("CDODefinition"):
            name = c.get("Name")
            if not name:
                continue
            if name not in self.cdos:
                self.cdos.add(name)
                added["cdos"].append(name)
            if name.upper() in self.tables:
                self.cdo_table.setdefault(name, self.tables[name.upper()]["name"])
            table = self.cdo_table.get(name)
            for f in c.iter("CDOFieldDefinition"):
                fname = f.get("Name")
                if fname and fname not in self.fields:
                    self.fields.add(fname)
                    added["fields"].append(f"{name}.{fname}")
                fd = f.find(".//FieldDef")
                if fname and table and fd is not None and fd.get("Datatype") == "Object" and fd.text:
                    ref_table = self.cdo_table.get(fd.text.strip())
                    pk = self._pk(ref_table) if ref_table else None
                    if pk:
                        self._add_edge(table, f"{fname}Id", ref_table, pk, "metadata")
        for el in list(root.iter("CLFDefinition")) + list(root.iter("Method")):
            n = el.get("Name")
            if n and n not in self.clfs:
                self.clfs.add(n)
                added["clfs"].append(n)
        for q in root.iter("QueryDefinition"):
            n = q.get("Name")
            if not n:
                continue
            sql = q.findtext(".//QueryText/Attributes/QueryText") or ""
            if n not in self.queries:
                added["queries"].append(n)
            self.queries[n] = sql
        # naming edges for new <X>Id columns
        new_tables = {c.split(".")[0] for c in added["columns"]}
        for tname in new_tables:
            tb = self.tables[tname.upper()]
            for cu, cname in tb["columns"].items():
                if cu.endswith("ID") and cu[:-2] in self.tables and cu[:-2] != tname.upper():
                    other = self.tables[cu[:-2]]
                    if self._pk(other["name"]) and self._pk(other["name"]).upper() == cu:
                        self._add_edge(tb["name"], cname, other["name"], self._pk(other["name"]), "naming")
        self._invalidate()
        self.overlay = getattr(self, "overlay", [])
        self.overlay.append(dict(added))
        return dict(added)
