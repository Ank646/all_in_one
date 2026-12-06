"""Exact call / instantiation edges for Java, from a real AST (javalang).

The token scanner (`ingest/jvm.py`) still provides classes, methods, chunks and annotations for both
Java and Groovy. For Java only, this module replaces the scanner's *approximate* call edges (which only
knew the types of fields) with edges built from the AST, where the type of every receiver is known from
its scope: fields, method/constructor parameters, local variables, catch/for/try-resource variables,
`this.field`, static calls on a class name, and unqualified calls to the class's own methods.

javalang is optional (`pip install 'pac-agent[java]'`). If it is missing, or it cannot parse a file
(it supports Java <= 8 syntax; records / text blocks fail), `java_ast_edges` returns None and the caller
keeps the scanner edges. Groovy always uses the scanner.
"""
from __future__ import annotations

import logging
from typing import TYPE_CHECKING

from ..model import Edge, node

if TYPE_CHECKING:
    from ..jvm import JvmFile
    from . import ExtractCtx

log = logging.getLogger("pac_agent.ingest.java_ast")

try:  # optional dependency
    import javalang
    from javalang import tree as T
except ImportError:  # pragma: no cover - exercised when the extra is not installed
    javalang = None
    T = None


def available() -> bool:
    return javalang is not None


def _type_name(t) -> str | None:
    """`Map.Entry<K,V>` -> 'Map.Entry'; primitives -> None."""
    if t is None or not isinstance(t, T.ReferenceType):
        return None
    parts = [t.name]
    sub = t.sub_type
    while sub is not None:
        parts.append(sub.name)
        sub = sub.sub_type
    return ".".join(parts)


def _decl_vars(n, scope: dict[str, str]) -> None:
    """Add the variables a declaration node introduces to `scope` (name -> simple type name)."""
    if isinstance(n, (T.LocalVariableDeclaration, T.FieldDeclaration, T.VariableDeclaration)):
        tn = _type_name(n.type)
        for d in n.declarators:
            if tn == "var" and isinstance(getattr(d, "initializer", None), T.ClassCreator):
                tn2 = _type_name(d.initializer.type)
            else:
                tn2 = tn
            if tn2 and tn2 != "var":
                scope[d.name] = tn2
    elif isinstance(n, T.FormalParameter):
        tn = _type_name(n.type)
        if tn:
            scope[n.name] = tn
    elif isinstance(n, T.CatchClauseParameter):
        if n.types:
            scope[n.name] = n.types[0]
    elif isinstance(n, T.TryResource):
        tn = _type_name(n.type)
        if tn:
            scope[n.name] = tn


def java_ast_edges(ctx: "ExtractCtx", jf: "JvmFile", lang: str = "java") -> list[Edge] | None:
    """Edges `instantiates` and `calls` for one Java file, or None to fall back to the scanner."""
    if javalang is None or lang != "java" or not jf.types:
        return None
    try:
        cu = javalang.parse.parse(ctx.text)
    except Exception as e:  # javalang raises JavaSyntaxError / LexerError / others
        log.debug("javalang could not parse %s (%s); using scanner edges", ctx.rel, type(e).__name__)
        return None
    from .jvm_code import _resolve

    pkg = jf.package
    main = jf.types[0]
    main_node = node("class", f"{pkg}.{main.name}" if pkg else main.name)
    own = {}                                   # types declared in this file -> fqn
    for _, td in cu.filter(T.TypeDeclaration):
        own[td.name] = f"{pkg}.{td.name}" if pkg else td.name

    def fqn(simple: str) -> str:
        head = simple.split(".", 1)[0]
        if head in own:
            return own[head] + simple[len(head):]
        return _resolve(simple, jf, "java")

    out: list[Edge] = []
    seen: set[tuple] = set()

    def add(rel: str, dst: str, line: int, meta: dict) -> None:
        key = (rel, dst)
        if key in seen:
            return
        seen.add(key)
        out.append(Edge(main_node, rel, dst, ctx.rel, line, meta=meta))

    def walk(body, scope: dict[str, str], cls_fqn: str, fields: dict[str, str], caller: str, line0: int):
        meta = {"from": caller, "via": "ast"}
        for path, n in body:
            pos = getattr(n, "position", None)
            line = pos.line if pos else line0
            parent = next((x for x in reversed(path) if not isinstance(x, (list, tuple))), None)
            if isinstance(n, T.ClassCreator):
                tn = _type_name(n.type)
                if tn:
                    add("instantiates", node("class", fqn(tn)), line, meta)
            elif isinstance(n, T.This) and n.selectors:
                sel = n.selectors
                if isinstance(sel[0], T.MethodInvocation):                       # this.foo()
                    add("calls", node("method", f"{cls_fqn}#{sel[0].member}"), line, meta)
                elif (len(sel) > 1 and isinstance(sel[0], T.MemberReference)
                      and isinstance(sel[1], T.MethodInvocation) and sel[0].member in fields):
                    add("calls", node("method", f"{fqn(fields[sel[0].member])}#{sel[1].member}"), line, meta)
            elif isinstance(n, T.MethodInvocation):
                if parent is not None and (isinstance(parent, T.This) or any(
                        x is n for x in (getattr(parent, "selectors", None) or []))):
                    continue                     # this.x() handled above; a().b(): receiver type unknown
                q = n.qualifier or ""
                head = q.split(".", 1)[0]
                if not q:
                    add("calls", node("method", f"{cls_fqn}#{n.member}"), line, meta)
                elif head in scope:
                    if "." not in q:             # a.b.c() would need the field types of a's class
                        add("calls", node("method", f"{fqn(scope[head])}#{n.member}"), line, meta)
                elif head[:1].isupper() and not head.isupper() and "." not in q:                        # static: Helper.run()
                    add("calls", node("method", f"{fqn(q)}#{n.member}"), line, {**meta, "static": True})

    file_fields: dict[str, str] = {}             # nested / anonymous classes see the outer class's fields
    for _, td in cu.filter(T.ClassDeclaration):
        for f in td.fields:
            _decl_vars(f, file_fields)
    for _, td in cu.filter(T.ClassDeclaration):
        cls_fqn = own.get(td.name, td.name)
        fields: dict[str, str] = dict(file_fields)
        for f in td.fields:
            _decl_vars(f, fields)
        for f in td.fields:                       # field initializers: LogFactory.getLog(..), new X()
            walk(f, dict(fields), cls_fqn, fields, cls_fqn, f.position.line if f.position else 0)
        for m in list(td.methods) + list(td.constructors):
            scope = dict(fields)
            # parameters + every local in the body (a flat per-method scope is exact for almost all code)
            for _, n in m:
                if isinstance(n, (T.LocalVariableDeclaration, T.VariableDeclaration, T.CatchClauseParameter,
                                  T.TryResource, T.FormalParameter)):
                    _decl_vars(n, scope)
            walk(m, scope, cls_fqn, fields, f"{cls_fqn}#{m.name}", m.position.line if m.position else 0)
    return out
