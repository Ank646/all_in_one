"""Language-agnostic extractors: line-window code chunks, text/markdown, properties."""
from __future__ import annotations

import re

from ..model import Chunk, Extracted, Symbol
from . import ExtractCtx, register

WINDOW = 120
OVERLAP = 20


def line_windows(text: str, size: int = WINDOW, overlap: int = OVERLAP) -> list[tuple[int, int, str]]:
    lines = text.splitlines()
    if not lines:
        return []
    out = []
    i = 0
    while i < len(lines):
        j = min(len(lines), i + size)
        out.append((i + 1, j, "\n".join(lines[i:j])))
        if j == len(lines):
            break
        i = j - overlap
    return out


@register("skip")
def skip(ctx: ExtractCtx) -> Extracted:
    return Extracted()


@register("code_lines")
def code_lines(ctx: ExtractCtx) -> Extracted:
    out = Extracted()
    for s, e, body in line_windows(ctx.text):
        if body.strip():
            out.chunks.append(Chunk(ctx.rel, "code", f"{ctx.rel}:{s}-{e}", body, s, e))
    return out


_MD_HEAD = re.compile(r"^(#{1,6})\s+(.*)$")


@register("text")
def text(ctx: ExtractCtx) -> Extracted:
    """Markdown-aware: split on headings; plain text: paragraph windows."""
    out = Extracted()
    lines = ctx.text.splitlines()
    sections: list[tuple[int, list[str], str]] = []
    cur: list[str] = []
    start, title = 1, ctx.rel
    path_stack: list[str] = []
    for i, ln in enumerate(lines, 1):
        m = _MD_HEAD.match(ln)
        if m:
            if any(x.strip() for x in cur):
                sections.append((start, cur, title))
            level = len(m.group(1))
            path_stack = path_stack[:level - 1] + [m.group(2).strip()]
            title = " > ".join(path_stack)
            cur, start = [ln], i
        else:
            cur.append(ln)
    if any(x.strip() for x in cur):
        sections.append((start, cur, title))
    for s, body_lines, ttl in sections:
        for ws, we, body in line_windows("\n".join(body_lines), 80, 10):
            out.chunks.append(Chunk(ctx.rel, "doc", ttl, body, s + ws - 1, s + we - 1))
    return out


@register("properties")
def properties(ctx: ExtractCtx) -> Extracted:
    out = Extracted()
    is_i18n = bool(re.search(r"(i18n|messages|_[a-z]{2}(_[A-Z]{2})?\.properties$)", ctx.rel, re.I))
    kind = "i18n_key" if is_i18n else "config_key"
    for n, ln in enumerate(ctx.text.splitlines(), 1):
        s = ln.strip()
        if not s or s[0] in "#!":
            continue
        m = re.match(r"([^=:\s]+)\s*[=:]\s*(.*)", s)
        if m:
            key, val = m.group(1), m.group(2)
            if re.search(r"(password|secret|token|apikey|api_key)", key, re.I):
                val = "<redacted>"
            out.symbols.append(Symbol(key, kind, ctx.rel, n, signature=f"{key}={val[:200]}"))
    redacted = re.sub(r"(?im)^(\s*[^#=:\s]*(password|secret|token|api_?key)[^=:\s]*\s*[=:]).*$",
                      r"\1<redacted>", ctx.text)
    for s, e, body in line_windows(redacted, 150, 10):
        out.chunks.append(Chunk(ctx.rel, "config", f"{ctx.rel}:{s}-{e}", body, s, e,
                                meta={"keys": kind}))
    return out
