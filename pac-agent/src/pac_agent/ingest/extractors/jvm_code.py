"""Generic Java / Groovy extractor: class-level and method-level chunks, symbols, graph edges.

Framework-specific extractors (e.g. PAC DEOs) call `extract_jvm` and then add their own facts.
"""
from __future__ import annotations

from ..jvm import JvmFile, TypeDecl, parse_jvm
from ..model import Chunk, Edge, Extracted, Symbol, node
from . import ExtractCtx, register

CLASS_CHUNK_MAX_LINES = 220
METHOD_GROUP_LINES = 150


def _resolve(simple: str, jf: JvmFile) -> str:
    simple = simple.split("<")[0].strip()
    if "." in simple:
        return simple
    imp = jf.import_map().get(simple)
    if imp:
        return imp
    return f"{jf.package}.{simple}" if jf.package else simple


def _header(jf: JvmFile, td: TypeDecl, rel: str) -> str:
    bits = [f"// {rel}", f"// package {jf.package}" if jf.package else "",
            f"// {td.kind} {td.name}" + (f" extends {', '.join(td.extends)}" if td.extends else "")
            + (f" implements {', '.join(td.implements)}" if td.implements else "")]
    return "\n".join(b for b in bits if b)


def extract_jvm(ctx: ExtractCtx, lang: str) -> tuple[Extracted, JvmFile]:
    text = ctx.text
    lines = text.splitlines()
    jf = parse_jvm(text)
    out = Extracted()
    file_node = node("file", f"{ctx.repo}/{ctx.rel}")
    if not jf.types:
        from .generic import line_windows
        for s, e, body in line_windows(text):
            out.chunks.append(Chunk(ctx.rel, "code", f"{ctx.rel}:{s}-{e}", body, s, e, meta={"lang": lang}))
        return out, jf

    for td in jf.types:
        fqn = f"{jf.package}.{td.name}" if jf.package else td.name
        cls = node("class", fqn)
        out.symbols.append(Symbol(td.name, "interface" if td.kind == "interface" else "class",
                                  ctx.rel, td.line, signature=_header(jf, td, ctx.rel).split("\n")[-1][3:],
                                  container=jf.package, meta={"fqn": fqn, "lang": lang}))
        out.edges.append(Edge(file_node, "defines", cls, ctx.rel, td.line))
        for sup in td.extends:
            out.edges.append(Edge(cls, "extends", node("class", _resolve(sup, jf)), ctx.rel, td.line))
        for itf in td.implements:
            out.edges.append(Edge(cls, "implements", node("class", _resolve(itf, jf)), ctx.rel, td.line))
        for m in td.members:
            if m.kind in ("method", "ctor"):
                out.symbols.append(Symbol(m.name, "method", ctx.rel, m.line, signature=m.signature,
                                          container=td.name, meta={"fqn": f"{fqn}#{m.name}",
                                                                   "end_line": m.end_line}))
            elif m.kind == "field" and m.name in td.constants:
                out.symbols.append(Symbol(m.name, "constant", ctx.rel, m.line,
                                          signature=f"{m.name} = \"{td.constants[m.name]}\"",
                                          container=td.name, meta={"value": td.constants[m.name],
                                                                   "class_fqn": fqn}))

        # chunks: whole class if small, else header+fields chunk and method groups
        s, e = td.line, max(td.end_line, td.line)
        body = "\n".join(lines[s - 1:e])
        header = _header(jf, td, ctx.rel)
        sigs = [m.signature for m in td.members if m.kind in ("method", "ctor")]
        if e - s + 1 <= CLASS_CHUNK_MAX_LINES:
            out.chunks.append(Chunk(ctx.rel, "java_class" if lang == "java" else "groovy_class",
                                    f"{td.name} ({ctx.rel})", header + "\n" + body, s, e,
                                    meta={"class": td.name, "fqn": fqn, "lang": lang, "methods": sigs[:60]}))
        else:
            methods = [m for m in td.members if m.kind in ("method", "ctor")]
            first_m = methods[0].line if methods else e
            outline = "\n".join(lines[s - 1:min(first_m - 1, s + 120)])
            outline += "\n    // methods:\n" + "\n".join(f"    // {x}" for x in sigs[:120])
            out.chunks.append(Chunk(ctx.rel, "java_class" if lang == "java" else "groovy_class",
                                    f"{td.name} outline ({ctx.rel})", header + "\n" + outline, s, first_m,
                                    meta={"class": td.name, "fqn": fqn, "lang": lang, "outline": True}))
            group: list = []
            for m in methods + [None]:
                if m is not None and (not group or m.end_line - group[0].line < METHOD_GROUP_LINES):
                    group.append(m)
                    continue
                if group:
                    gs, ge = group[0].line, max(x.end_line for x in group)
                    # include annotations/javadoc just above
                    gs2 = gs
                    while gs2 > 1 and lines[gs2 - 2].strip().startswith(("@", "*", "/**", "*/", "//")):
                        gs2 -= 1
                    names = ", ".join(x.name for x in group)
                    out.chunks.append(Chunk(ctx.rel, "java_method" if lang == "java" else "groovy_method",
                                            f"{td.name}.{{{names}}} ({ctx.rel})",
                                            header + "\n" + "\n".join(lines[gs2 - 1:ge]), gs2, ge,
                                            meta={"class": td.name, "fqn": fqn, "lang": lang,
                                                  "methods": [x.name for x in group]}))
                group = [m] if m is not None else []

    # graph: imports + instantiations + calls on typed fields
    main = jf.types[0]
    main_node = node("class", f"{jf.package}.{main.name}" if jf.package else main.name)
    for imp in jf.imports:
        if not imp.endswith("*"):
            out.edges.append(Edge(main_node, "imports", node("class", imp), ctx.rel))
    for ty, ln in jf.news:
        out.edges.append(Edge(main_node, "instantiates", node("class", _resolve(ty, jf)), ctx.rel, ln))
    field_types = {m.name: m.type for t in jf.types for m in t.members if m.kind == "field"}
    seen = set()
    for c in jf.calls:
        recv_t = field_types.get(c.receiver)
        if recv_t:
            key = (recv_t, c.method)
            if key not in seen:
                seen.add(key)
                out.edges.append(Edge(main_node, "calls",
                                      node("method", f"{_resolve(recv_t, jf)}#{c.method}"), ctx.rel, c.line))
    return out, jf


@register("java")
def java(ctx: ExtractCtx) -> Extracted:
    return extract_jvm(ctx, "java")[0]


@register("groovy")
def groovy(ctx: ExtractCtx) -> Extracted:
    return extract_jvm(ctx, "groovy")[0]
