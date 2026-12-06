"""Python extractor built on the standard-library `ast` module (exact parse, no extra dependency).

Per file it produces:
  chunks   one per top-level function and per class (large classes: an outline + method groups),
           plus a module chunk for imports / module-level code; kinds python_module / python_class /
           python_function
  symbols  module, class, function, method, constant (UPPER_CASE module/class assignments with a literal)
           with meta.fqn = dotted module path (`pkg.mod.Class`, `pkg.mod.Class#method`)
  edges    defines, imports, extends, calls, instantiates, decorated_by

Calls are resolved through the file's imports and scopes: `mod.func()` (import mod), `func()`
(from mod import func), `Class()` (instantiates), `self.method()` / `cls.method()` (own class),
`self.attr.method()` when `self.attr = SomeClass(...)` is assigned in the class, and local variables
assigned from a constructor (`x = Foo(); x.run()`). Anything else is left out rather than guessed.
Files that do not parse (Python 2, templates) fall back to line windows.
"""
from __future__ import annotations

import ast
from pathlib import PurePosixPath

from ..model import Chunk, Edge, Extracted, Symbol, node
from . import ExtractCtx, register

CLASS_CHUNK_MAX_LINES = 200
METHOD_GROUP_LINES = 120
_SRC_ROOTS = ("src", "lib", "python")


def module_name(rel: str) -> str:
    """`src/pkg/sub/mod.py` -> `pkg.sub.mod`; `pkg/__init__.py` -> `pkg`."""
    parts = list(PurePosixPath(rel).with_suffix("").parts)
    if parts and parts[0] in _SRC_ROOTS and len(parts) > 1:
        parts = parts[1:]
    if parts and parts[-1] == "__init__":
        parts = parts[:-1]
    return ".".join(parts) or PurePosixPath(rel).stem


def _end(n: ast.AST) -> int:
    return getattr(n, "end_lineno", None) or getattr(n, "lineno", 1)


def _start(n: ast.AST) -> int:
    decos = getattr(n, "decorator_list", None) or []
    return min([n.lineno] + [d.lineno for d in decos])


def _dotted(e: ast.AST) -> str | None:
    """`a.b.c` -> 'a.b.c' for Name/Attribute chains, else None."""
    parts = []
    while isinstance(e, ast.Attribute):
        parts.append(e.attr)
        e = e.value
    if isinstance(e, ast.Name):
        parts.append(e.id)
        return ".".join(reversed(parts))
    return None


def _sig(fn: ast.FunctionDef | ast.AsyncFunctionDef) -> str:
    try:
        args = ast.unparse(fn.args)
    except Exception:
        args = "..."
    ret = ""
    if fn.returns is not None:
        try:
            ret = " -> " + ast.unparse(fn.returns)
        except Exception:
            pass
    return f"{'async ' if isinstance(fn, ast.AsyncFunctionDef) else ''}def {fn.name}({args}){ret}"


class _Imports:
    """Local name -> fully qualified target, from `import` / `from ... import` statements."""

    def __init__(self, module: str, is_pkg: bool):
        self.module, self.is_pkg = module, is_pkg
        self.names: dict[str, str] = {}
        self.targets: list[tuple[str, int]] = []

    def _abs(self, mod: str | None, level: int) -> str:
        if not level:
            return mod or ""
        base = self.module.split(".")
        drop = level - 1 if self.is_pkg else level
        base = base[:len(base) - drop] if drop else base
        return ".".join([*base, mod] if mod else base)

    def add(self, st: ast.Import | ast.ImportFrom) -> None:
        if isinstance(st, ast.Import):
            for a in st.names:
                self.names[a.asname or a.name.split(".")[0]] = a.name if a.asname else a.name.split(".")[0]
                self.targets.append((a.name, st.lineno))
        else:
            src = self._abs(st.module, st.level)
            for a in st.names:
                if a.name == "*":
                    self.targets.append((src, st.lineno))
                    continue
                full = f"{src}.{a.name}" if src else a.name
                self.names[a.asname or a.name] = full
                self.targets.append((full, st.lineno))

    def resolve(self, dotted: str) -> str | None:
        head, _, rest = dotted.partition(".")
        base = self.names.get(head)
        if base is None:
            return None
        return f"{base}.{rest}" if rest else base


def extract_python(ctx: ExtractCtx) -> Extracted:
    text = ctx.text
    out = Extracted()
    try:
        tree = ast.parse(text, filename=ctx.rel)
    except (SyntaxError, ValueError):
        from .generic import line_windows
        for s, e, body in line_windows(text):
            out.chunks.append(Chunk(ctx.rel, "code", f"{ctx.rel}:{s}-{e}", body, s, e, meta={"lang": "python"}))
        return out

    lines = text.splitlines()
    mod = module_name(ctx.rel)
    is_pkg = ctx.rel.endswith("__init__.py")
    imps = _Imports(mod, is_pkg)
    for st in ast.walk(tree):
        if isinstance(st, (ast.Import, ast.ImportFrom)):
            imps.add(st)

    file_node = node("file", f"{ctx.repo}/{ctx.rel}")
    mod_node = node("module", mod)
    doc = ast.get_docstring(tree) or ""
    out.symbols.append(Symbol(mod.rsplit(".", 1)[-1], "module", ctx.rel, 1, signature=f"module {mod}",
                              container=mod.rpartition(".")[0], meta={"fqn": mod, "lang": "python",
                                                                      "doc": doc[:300]}))
    out.edges.append(Edge(file_node, "defines", mod_node, ctx.rel, 1))
    for target, ln in imps.targets:
        out.edges.append(Edge(mod_node, "imports", node("module", target), ctx.rel, ln))

    top_defs = {n.name: n for n in tree.body if isinstance(n, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef))}
    classes_here = {n.name for n in top_defs.values() if isinstance(n, ast.ClassDef)}

    def qualify(dotted: str) -> str | None:
        """A name used in this module -> fqn, or None if unknown (builtins, attributes of values)."""
        head = dotted.split(".", 1)[0]
        if head in top_defs:
            return f"{mod}.{dotted}"
        return imps.resolve(dotted)

    def is_class_name(fqn: str) -> bool:
        last = fqn.rsplit(".", 1)[-1]
        return last[:1].isupper() and not last.isupper()

    # ---- module-level constants
    for st in tree.body:
        if isinstance(st, ast.Assign) and isinstance(st.value, ast.Constant):
            for t in st.targets:
                if isinstance(t, ast.Name) and t.id.isupper():
                    out.symbols.append(Symbol(t.id, "constant", ctx.rel, st.lineno,
                                              signature=f"{t.id} = {st.value.value!r}"[:200], container=mod,
                                              meta={"value": st.value.value if isinstance(st.value.value, (str, int, float, bool)) else None,
                                                    "fqn": f"{mod}.{t.id}"}))

    # ---- calls inside a function body
    def body_edges(fn, owner_fqn: str, cls_name: str | None, attr_types: dict[str, str]) -> None:
        src = node("function", owner_fqn)
        local_types: dict[str, str] = {}
        for n in ast.walk(fn):
            if isinstance(n, ast.Assign) and isinstance(n.value, ast.Call):
                callee = _dotted(n.value.func)
                q = qualify(callee) if callee else None
                if q and is_class_name(q):
                    for t in n.targets:
                        if isinstance(t, ast.Name):
                            local_types[t.id] = q
        seen: set[tuple[str, str]] = set()

        def add(rel: str, dst: str, line: int) -> None:
            if (rel, dst) not in seen:
                seen.add((rel, dst))
                out.edges.append(Edge(src, rel, dst, ctx.rel, line))

        for n in ast.walk(fn):
            if not isinstance(n, ast.Call):
                continue
            callee = _dotted(n.func)
            if not callee:
                continue
            head, _, rest = callee.partition(".")
            if cls_name and head in ("self", "cls") and rest:
                first, _, more = rest.partition(".")
                if not more:
                    add("calls", node("function", f"{mod}.{cls_name}#{first}"), n.lineno)
                elif first in attr_types and "." not in more:
                    add("calls", node("function", f"{attr_types[first]}#{more}"), n.lineno)
                continue
            if head in local_types and rest and "." not in rest:
                add("calls", node("function", f"{local_types[head]}#{rest}"), n.lineno)
                continue
            q = qualify(callee)
            if not q:
                continue
            if is_class_name(q):
                add("instantiates", node("class", q), n.lineno)
            else:
                cls_part, _, meth = q.rpartition(".")
                if cls_part and is_class_name(cls_part):          # Class.static_method()
                    add("calls", node("function", f"{cls_part}#{meth}"), n.lineno)
                else:
                    add("calls", node("function", q), n.lineno)

    def deco_edges(n, src: str) -> None:
        for d in n.decorator_list:
            name = _dotted(d.func if isinstance(d, ast.Call) else d)
            q = qualify(name) if name else None
            if q or name:
                out.edges.append(Edge(src, "decorated_by", node("function", q or name), ctx.rel, d.lineno))

    def _class(n: ast.ClassDef) -> None:
        fq = f"{mod}.{n.name}"
        cnode = node("class", fq)
        s, e = _start(n), _end(n)
        covered.append((s, e))
        bases = [b for b in (_dotted(x) for x in n.bases) if b and b != "object"]
        cdoc = ast.get_docstring(n) or ""
        head = f"class {n.name}" + (f"({', '.join(bases)})" if bases else "")
        out.symbols.append(Symbol(n.name, "class", ctx.rel, n.lineno, signature=head, container=mod,
                                  meta={"fqn": fq, "end_line": e, "lang": "python", "doc": cdoc[:300]}))
        out.edges.append(Edge(mod_node, "defines", cnode, ctx.rel, n.lineno))
        out.edges.append(Edge(file_node, "defines", cnode, ctx.rel, n.lineno))
        deco_edges(n, cnode)
        for b in bases:
            out.edges.append(Edge(cnode, "extends", node("class", qualify(b) or b), ctx.rel, n.lineno))
        methods = [m for m in n.body if isinstance(m, (ast.FunctionDef, ast.AsyncFunctionDef))]
        # self.attr = SomeClass(...) anywhere in the class -> attribute types for self.attr.x() calls
        attr_types: dict[str, str] = {}
        for m in methods:
            for a in ast.walk(m):
                if isinstance(a, (ast.Assign, ast.AnnAssign)) and isinstance(a.value, ast.Call):
                    callee = _dotted(a.value.func)
                    q = qualify(callee) if callee else None
                    tgts = a.targets if isinstance(a, ast.Assign) else [a.target]
                    for t in tgts:
                        if (q and is_class_name(q) and isinstance(t, ast.Attribute)
                                and isinstance(t.value, ast.Name) and t.value.id == "self"):
                            attr_types[t.attr] = q
        for st in n.body:
            if isinstance(st, ast.Assign) and isinstance(st.value, ast.Constant):
                for t in st.targets:
                    if isinstance(t, ast.Name) and t.id.isupper():
                        v = st.value.value
                        out.symbols.append(Symbol(t.id, "constant", ctx.rel, st.lineno,
                                                  signature=f"{t.id} = {v!r}"[:200], container=n.name,
                                                  meta={"value": v if isinstance(v, (str, int, float, bool)) else None,
                                                        "class_fqn": fq}))
        sigs = []
        for m in methods:
            mfq = f"{fq}#{m.name}"
            sigs.append(_sig(m))
            out.symbols.append(Symbol(m.name, "method", ctx.rel, m.lineno, signature=_sig(m), container=n.name,
                                      meta={"fqn": mfq, "end_line": _end(m), "lang": "python",
                                            "doc": (ast.get_docstring(m) or "")[:300]}))
            out.edges.append(Edge(cnode, "defines", node("function", mfq), ctx.rel, m.lineno))
            deco_edges(m, node("function", mfq))
            body_edges(m, mfq, n.name, attr_types)
        header = f"# {ctx.rel}\n# module {mod}\n# {head}"
        meta = {"lang": "python", "fqn": fq, "class": n.name}
        if e - s + 1 <= CLASS_CHUNK_MAX_LINES:
            out.chunks.append(Chunk(ctx.rel, "python_class", f"{n.name} ({ctx.rel})",
                                    header + "\n" + "\n".join(lines[s - 1:e]), s, e,
                                    summary=cdoc.split("\n\n")[0][:300], meta={**meta, "methods": sigs[:60]}))
            return
        first_m = _start(methods[0]) if methods else e
        outline = "\n".join(lines[s - 1:min(first_m - 1, s + 100)])
        outline += "\n    # methods:\n" + "\n".join(f"    # {x}" for x in sigs[:120])
        out.chunks.append(Chunk(ctx.rel, "python_class", f"{n.name} outline ({ctx.rel})", header + "\n" + outline,
                                s, first_m, summary=cdoc.split("\n\n")[0][:300], meta={**meta, "outline": True}))
        group: list = []
        for m in methods + [None]:
            if m is not None and (not group or _end(m) - _start(group[0]) < METHOD_GROUP_LINES):
                group.append(m)
                continue
            if group:
                gs, ge = _start(group[0]), max(_end(x) for x in group)
                names = ", ".join(x.name for x in group)
                out.chunks.append(Chunk(ctx.rel, "python_function", f"{n.name}.{{{names}}} ({ctx.rel})",
                                        header + "\n" + "\n".join(lines[gs - 1:ge]), gs, ge,
                                        meta={**meta, "methods": [x.name for x in group]}))
            group = [m] if m is not None else []

    covered: list[tuple[int, int]] = []
    for n in tree.body:
        if isinstance(n, (ast.FunctionDef, ast.AsyncFunctionDef)):
            fq = f"{mod}.{n.name}"
            s, e = _start(n), _end(n)
            covered.append((s, e))
            fdoc = ast.get_docstring(n) or ""
            out.symbols.append(Symbol(n.name, "function", ctx.rel, n.lineno, signature=_sig(n), container=mod,
                                      meta={"fqn": fq, "end_line": e, "lang": "python", "doc": fdoc[:300]}))
            out.edges.append(Edge(mod_node, "defines", node("function", fq), ctx.rel, n.lineno))
            deco_edges(n, node("function", fq))
            body_edges(n, fq, None, {})
            out.chunks.append(Chunk(ctx.rel, "python_function", f"{mod}.{n.name} ({ctx.rel})",
                                    f"# {ctx.rel}\n# module {mod}\n" + "\n".join(lines[s - 1:e]), s, e,
                                    summary=fdoc.split("\n\n")[0][:300],
                                    meta={"lang": "python", "fqn": fq, "function": n.name}))
        elif isinstance(n, ast.ClassDef):
            _class(n)

    # ---- module chunk: everything not inside a top-level def/class (imports, constants, main block)
    rest = [ln for i, ln in enumerate(lines, 1) if not any(s <= i <= e for s, e in covered)]
    if any(x.strip() for x in rest):
        body = "\n".join(rest)
        if len(body) > 12000:
            body = body[:12000] + "\n# …[truncated]"
        defs = ", ".join(top_defs)[:600]
        out.chunks.append(Chunk(ctx.rel, "python_module", f"{mod} module ({ctx.rel})",
                                f"# {ctx.rel}\n# module {mod}\n# defines: {defs}\n{body}", 1, max(len(lines), 1),
                                summary=doc.split("\n\n")[0][:300], meta={"lang": "python", "fqn": mod}))
    return out


@register("python")
def python(ctx: ExtractCtx) -> Extracted:
    return extract_python(ctx)
