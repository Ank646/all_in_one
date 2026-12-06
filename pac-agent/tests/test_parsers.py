"""Second-pass type resolution, javalang Java edges, and the Python ast extractor (all offline)."""
from __future__ import annotations

import json
import textwrap
from pathlib import Path

import pytest

from pac_agent.ingest.extractors import ExtractCtx, get
from pac_agent.ingest.extractors import java_ast
from pac_agent.ingest.extractors.jvm_code import _resolve
from pac_agent.ingest.jvm import parse_jvm
from pac_agent.ingest.model import Edge
from pac_agent.ingest.runner import resolve_types
from pac_agent.store import Store


def _ctx(rel: str, src: str) -> ExtractCtx:
    return ExtractCtx("r", Path("."), Path(rel), rel, textwrap.dedent(src).encode())


# ---------------------------------------------------------------- 1. standard types + second pass
def test_resolve_standard_types():
    jf = parse_jvm("package opcenter.X\nimport a.b.Helper\nclass X_1 {}\n")
    assert _resolve("Map<String,Object>", jf) == "java.util.Map"
    assert _resolve("String", jf) == "java.lang.String"
    assert _resolve("Map.Entry", jf) == "java.util.Map.Entry"
    assert _resolve("Helper", jf) == "a.b.Helper"           # explicit import wins
    assert _resolve("Other", jf) == "opcenter.X.Other"      # same package (refined by the 2nd pass)
    # Java does not import java.util by default, only java.lang
    jfj = parse_jvm("package p;\nclass A {}\n")
    assert _resolve("List", jfj, "java") == "p.List"
    assert _resolve("List", parse_jvm("package p;\nimport java.util.*;\nclass A {}\n"), "java") == "java.util.List"


def test_groovy_map_call_resolves_to_java_util():
    ex = get("groovy")(_ctx("deos/X.groovy", """\
        package opcenter.X
        class X_1 {
            private Map parameters
            void run() { parameters.get("CarrierId") }
        }
        """))
    calls = [e.dst for e in ex.edges if e.rel == "calls"]
    assert "method:java.util.Map#get" in calls and not any("opcenter.X.Map" in c for c in calls)


def test_second_pass_uses_repo_symbol_table(tmp_path):
    st = Store(tmp_path / "i.db")
    a = get("groovy")(_ctx("a/Svc.groovy", "package lib.util\nclass CarrierService { void send() {} }\n"))
    b = get("groovy")(_ctx("b/Deo.groovy", """\
        package app.deo
        class Deo_1 {
            private CarrierService svc
            private Unknown thing
            void run() { svc.send(); thing.go() }
        }
        """))
    st.put_file("r", "a/Svc.groovy", "1", 1, "groovy", a.chunks, a.symbols, a.edges)
    st.put_file("r", "b/Deo.groovy", "1", 1, "groovy", b.chunks, b.symbols, b.edges)
    assert resolve_types(st, "r") == 1
    dsts = {r["dst"]: json.loads(r["meta"] or "{}") for r in st.db.execute("SELECT dst, meta FROM edges WHERE rel='calls'")}
    assert "method:lib.util.CarrierService#send" in dsts
    assert dsts["method:lib.util.CarrierService#send"]["resolved_from"] == "app.deo.CarrierService"
    assert "method:app.deo.Unknown#go" in dsts             # nothing better known: left as is
    assert resolve_types(st, "r") == 0                      # idempotent


# ---------------------------------------------------------------- 2. Java AST (javalang)
JAVA = """\
    package a.b;
    import java.util.*;
    import org.apache.commons.logging.Log;
    import org.apache.commons.logging.LogFactory;
    public class X {
        private Map<String, Object> m;
        private Log log = LogFactory.getLog(X.class);
        void f(String s, List<String> l) {
            HashMap<String, Integer> h = new HashMap<>();
            h.put("a", 1);
            l.add(s);
            this.m.size();
            Helper.run();
            g();
        }
        void g() { log.info("x"); }
    }
    """


@pytest.mark.skipif(not java_ast.available(), reason="javalang not installed")
def test_java_ast_scoped_call_edges():
    ex = get("java")(_ctx("src/a/b/X.java", JAVA))
    calls = {e.dst: e.meta for e in ex.edges if e.rel == "calls"}
    for want in ("java.util.HashMap#put", "java.util.List#add", "java.util.Map#size", "a.b.Helper#run",
                 "a.b.X#g", "org.apache.commons.logging.Log#info", "org.apache.commons.logging.LogFactory#getLog"):
        assert f"method:{want}" in calls, (want, sorted(calls))
    assert calls["method:java.util.List#add"]["from"] == "a.b.X#f"
    assert any(e.rel == "instantiates" and e.dst == "class:java.util.HashMap" for e in ex.edges)
    assert any(c.kind == "java_class" for c in ex.chunks)    # scanner still provides chunks/symbols


def test_java_falls_back_to_scanner_when_ast_fails(monkeypatch):
    monkeypatch.setattr(java_ast, "javalang", None)
    ex = get("java")(_ctx("src/a/b/X.java", JAVA))
    calls = {e.dst for e in ex.edges if e.rel == "calls"}
    assert "method:java.util.Map#size" in calls or "method:org.apache.commons.logging.Log#info" in calls
    assert not any(e.meta.get("via") == "ast" for e in ex.edges)


# ---------------------------------------------------------------- 3. Python ast extractor
PY = '''\
    """Tools for CDO lookups."""
    from ..core.db import BaseTools
    from .helpers import clean
    import json

    MAX_ROWS = 100


    class CDOTools(BaseTools):
        """Look up CDO definitions."""

        def __init__(self):
            self.cache = Cache()

        def get_cdo(self, name: str) -> dict:
            self.cache.get(name)
            return self._fmt(clean(name))

        def _fmt(self, x):
            return json.dumps(x)


    def main():
        t = CDOTools()
        t.get_cdo("Lot")
    '''


def test_python_ast_extractor():
    ex = get("python")(_ctx("src/opcenter_mcp/tools/classes.py", PY))
    syms = {(s.kind, s.name): s for s in ex.symbols}
    assert syms[("class", "CDOTools")].meta["fqn"] == "opcenter_mcp.tools.classes.CDOTools"
    assert syms[("method", "get_cdo")].signature == "def get_cdo(self, name: str) -> dict"
    assert ("function", "main") in syms and ("constant", "MAX_ROWS") in syms
    rel = {(e.rel, e.dst) for e in ex.edges}
    assert ("extends", "class:opcenter_mcp.core.db.BaseTools") in rel          # relative import resolved
    assert ("calls", "function:opcenter_mcp.tools.helpers.clean") in rel
    assert ("calls", "function:opcenter_mcp.tools.classes.CDOTools#_fmt") in rel   # self.method()
    assert ("calls", "function:json.dumps") in rel
    assert ("instantiates", "class:opcenter_mcp.tools.classes.CDOTools") in rel
    assert ("calls", "function:opcenter_mcp.tools.classes.CDOTools#get_cdo") in rel  # t = CDOTools(); t.get_cdo()
    kinds = {c.kind for c in ex.chunks}
    assert {"python_class", "python_function", "python_module"} <= kinds


def test_python_syntax_error_falls_back_to_lines():
    ex = get("python")(_ctx("old.py", "print 'python 2'\n"))
    assert [c.kind for c in ex.chunks] == ["code"]
