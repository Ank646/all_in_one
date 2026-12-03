"""Documentation extractors: PDF manuals (outline-aware), HTML, release notes, and jar archives.

The jar extractor is a *container* extractor: it opens the archive and dispatches each member to
the extractor the profile would choose for it (groovy DEO sources, javadoc HTML, spring XML ...),
with virtual paths `path/to/x.jar!/member/path`.
"""
from __future__ import annotations

import io
import re
import zipfile
from fnmatch import fnmatch
from html import unescape

from ..model import Chunk, Extracted, Symbol
from . import ExtractCtx, register
from .generic import line_windows

PDF_CHUNK_CHARS = 3500


# ---------------------------------------------------------------------------- HTML helpers
def html_to_text(html: str) -> tuple[str, str]:
    """(title, text). Uses BeautifulSoup when available; regex fallback."""
    try:
        from bs4 import BeautifulSoup
        soup = BeautifulSoup(html, "html.parser")
        for t in soup(["script", "style", "noscript"]):
            t.decompose()
        title = (soup.title.get_text(strip=True) if soup.title else "") or ""
        for br in soup.find_all("br"):
            br.replace_with("\n")
        for tag in soup.find_all(["h1", "h2", "h3", "h4", "h5", "h6"]):
            tag.insert_before("\n" + "#" * int(tag.name[1]) + " ")
            tag.insert_after("\n")
        for tag in soup.find_all(["p", "div", "tr", "li", "pre", "table", "dt", "dd"]):
            tag.insert_after("\n")
        for td in soup.find_all(["td", "th"]):
            td.insert_after(" | ")
        text = soup.get_text()
    except Exception:
        s = re.sub(r"(?is)<(script|style).*?</\1>", "", html)
        m = re.search(r"(?is)<title>(.*?)</title>", s)
        title = unescape(m.group(1).strip()) if m else ""
        s = re.sub(r"(?i)<br\s*/?>|</(p|div|tr|li|h\d)>", "\n", s)
        text = unescape(re.sub(r"<[^>]+>", " ", s))
    text = re.sub(r"[ \t\r\f\v]+", " ", text)
    text = re.sub(r"\n\s*\n+", "\n\n", text).strip()
    return title, text


def _sectioned(rel: str, title: str, text: str, kind: str, meta: dict | None = None) -> list[Chunk]:
    """Split pseudo-markdown text (from html_to_text) by headings into chunks."""
    out: list[Chunk] = []
    path: list[str] = []
    cur: list[str] = []
    cur_title = title or rel

    def flush():
        body = "\n".join(cur).strip()
        if len(body) > 40:
            for i in range(0, len(body), PDF_CHUNK_CHARS):
                out.append(Chunk(rel, kind, cur_title, body[i:i + PDF_CHUNK_CHARS + 300],
                                 meta=dict(meta or {})))

    for ln in text.splitlines():
        m = re.match(r"^(#{1,6})\s+(.*)$", ln)
        if m and m.group(2).strip():
            flush()
            lvl = len(m.group(1))
            path = path[:lvl - 1] + [m.group(2).strip()]
            cur_title = " > ".join([title] + path if title else path)
            cur = [ln]
        else:
            cur.append(ln)
    flush()
    return out


@register("html")
def html(ctx: ExtractCtx) -> Extracted:
    title, text = html_to_text(ctx.text)
    ex = Extracted()
    if "javadoc" in ctx.rel or re.search(r"(allclasses|index-all|overview-tree|package-tree)", ctx.rel):
        if re.search(r"(allclasses|index-all|overview-tree|package-tree|deprecated-list|help-doc|"
                     r"constant-values|serialized-form)", ctx.rel):
            return ex  # navigation pages: noise
        ex.chunks = _sectioned(ctx.rel, title, text, "javadoc")
        return ex
    ex.chunks = _sectioned(ctx.rel, title, text, "doc")
    return ex


@register("release_notes")
def release_notes(ctx: ExtractCtx) -> Extracted:
    """One chunk per ticket row; product taken from the preceding <h2>."""
    ex = Extracted()
    try:
        from bs4 import BeautifulSoup
    except ImportError:
        return html(ctx)
    soup = BeautifulSoup(ctx.text, "html.parser")
    h1 = soup.find("h1")
    release = h1.get_text(strip=True) if h1 else ""
    for table in soup.find_all("table"):
        h2 = table.find_previous("h2")
        product = h2.get_text(strip=True).replace("Release notes for ", "") if h2 else ""
        headers = [th.get_text(strip=True).lower() for th in table.find_all("th")]
        for tr in table.find_all("tr"):
            tds = tr.find_all("td")
            if not tds:
                continue
            cells = [td.get_text("\n", strip=True) for td in tds]
            row = dict(zip(headers, cells))
            tid = row.get("id", cells[0])
            comps = ", ".join(x for x in row.get("components", "").split("\n") if x)
            summary = row.get("summary", "")
            notes = row.get("release notes", "")
            body = (f"{release} — {product}\nTicket {tid} [{comps}]\nSummary: {summary}\n"
                    f"Release notes: {notes}")
            ex.chunks.append(Chunk(ctx.rel, "release_note", f"{tid}: {summary}", body,
                                   meta={"ticket": tid, "product": product, "components": comps,
                                         "release": release}))
            ex.symbols.append(Symbol(tid, "ticket", ctx.rel, 1, signature=f"{tid} ({product}) {summary}"))
    return ex


# ---------------------------------------------------------------------------- PDF
def _pdf_outline(reader) -> list[tuple[int, str]]:
    """[(page_index, 'A > B > C')] sorted by page, from the PDF bookmarks."""
    items: list[tuple[int, str]] = []

    def walk(nodes, path):
        last = None
        for n in nodes:
            if isinstance(n, list):
                if last is not None:
                    walk(n, path + [last])
                continue
            try:
                pg = reader.get_destination_page_number(n)
            except Exception:
                pg = None
            title = str(getattr(n, "title", "") or "").strip()
            last = title
            if pg is not None and title and title.lower() != "table of contents":
                items.append((pg, " > ".join([p for p in path if p.lower() != "table of contents"] + [title])))

    try:
        walk(reader.outline, [])
    except Exception:
        return []
    items.sort(key=lambda x: x[0])
    return items


@register("pdf")
def pdf(ctx: ExtractCtx) -> Extracted:
    from pypdf import PdfReader
    ex = Extracted()
    try:
        reader = PdfReader(io.BytesIO(ctx.data))
    except Exception:
        return ex
    doc = ctx.rel.rsplit("/", 1)[-1].rsplit(".", 1)[0]
    outline = _pdf_outline(reader)
    pages: list[str] = []
    for p in reader.pages:
        try:
            pages.append(p.extract_text() or "")
        except Exception:
            pages.append("")

    def section_for(pg: int) -> str:
        best = ""
        for start, title in outline:
            if start <= pg:
                best = title
            else:
                break
        return best

    # group consecutive pages by section, then window by characters (keeps page refs)
    groups: list[tuple[str, list[tuple[int, str]]]] = []
    for i, txt in enumerate(pages):
        sec = section_for(i)
        if groups and groups[-1][0] == sec:
            groups[-1][1].append((i, txt))
        else:
            groups.append((sec, [(i, txt)]))
    for sec, pgs in groups:
        buf, start_pg = "", pgs[0][0]
        for i, txt in pgs:
            txt = re.sub(r"[ \t]+", " ", txt).strip()
            if not txt:
                continue
            if buf and len(buf) + len(txt) > PDF_CHUNK_CHARS:
                ex.chunks.append(_pdf_chunk(ctx.rel, doc, sec, buf, start_pg, i - 1))
                buf, start_pg = "", i
            if len(txt) > PDF_CHUNK_CHARS:   # very dense page
                for s in range(0, len(txt), PDF_CHUNK_CHARS):
                    ex.chunks.append(_pdf_chunk(ctx.rel, doc, sec, txt[s:s + PDF_CHUNK_CHARS + 200], i, i))
                start_pg = i + 1
                continue
            buf += ("\n" if buf else "") + txt
        if buf.strip():
            ex.chunks.append(_pdf_chunk(ctx.rel, doc, sec, buf, start_pg, pgs[-1][0]))
    for pg, title in outline:
        ex.symbols.append(Symbol(title.rsplit(" > ", 1)[-1], "doc_section", ctx.rel, pg + 1,
                                 signature=f"{doc}: {title} (p.{pg + 1})"))
    return ex


def _pdf_chunk(rel, doc, sec, text, p0, p1) -> Chunk:
    title = f"{doc} — {sec}" if sec else doc
    return Chunk(rel, "pdf", title, f"[{title}, p.{p0 + 1}-{p1 + 1}]\n{text}", p0 + 1, p1 + 1,
                 page=p0 + 1, meta={"doc": doc, "section": sec, "pages": [p0 + 1, p1 + 1]})


# ---------------------------------------------------------------------------- JAR
JAR_MEMBER_RULES = [
    ("*.groovy", "pac_groovy"),
    ("*DeoWiringConfig*.xml", "deo_wiring"),
    ("*Esa-*.xml", "spring_xml"),
    ("*.xml", "code_lines"),
    ("*.properties", "properties"),
    ("*.html", "html"),
    ("*.java", "java"),
]
JAR_MAX_MEMBER_BYTES = 1_500_000


@register("jar")
def jar(ctx: ExtractCtx) -> Extracted:
    from . import get
    ex = Extracted()
    try:
        zf = zipfile.ZipFile(io.BytesIO(ctx.data))
    except zipfile.BadZipFile:
        return ex
    for info in zf.infolist():
        name = info.filename
        if info.is_dir() or info.file_size > JAR_MAX_MEMBER_BYTES or name.endswith(".class"):
            continue
        rule = next((r for pat, r in JAR_MEMBER_RULES if fnmatch(name, pat)), None)
        if rule is None:
            continue
        try:
            data = zf.read(name)
            sub = ExtractCtx(ctx.repo, ctx.root, ctx.path, f"{ctx.rel}!/{name}", data)
            part = get(rule)(sub)
        except Exception:
            continue
        for c in part.chunks:
            c.meta.setdefault("archive", ctx.rel)
        ex.extend(part)
    return ex
