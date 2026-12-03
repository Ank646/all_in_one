"""Records produced by extractors and stored in the knowledge store."""
from __future__ import annotations

from dataclasses import dataclass, field


@dataclass
class Chunk:
    """A retrievable unit of text (a DEO, a class, a method group, a doc section, a ticket)."""
    path: str                 # repo-relative path (or "jarpath!/inner/path")
    kind: str                 # deo | trigger_provider | java_class | wiring | doc | ticket | config | code | xmi
    title: str                # short label shown in citations
    text: str                 # full text that is indexed and shown to the model
    start_line: int = 1
    end_line: int = 1
    page: int | None = None   # for PDFs
    meta: dict = field(default_factory=dict)
    summary: str = ""         # short natural-language description (used for embedding)


@dataclass
class Symbol:
    """An exactly-addressable name: class, DEO id, binding id, trigger, method, i18n key..."""
    name: str
    kind: str                 # class | interface | deo | binding | trigger | method | i18n_key | config_key | xmi_service | doc_section
    path: str
    line: int = 1
    signature: str = ""
    container: str = ""       # enclosing class / provider / category
    meta: dict = field(default_factory=dict)


@dataclass
class Edge:
    """A typed relationship in the code graph. Endpoints are 'kind:name' node keys."""
    src: str
    rel: str                  # triggers | binds | calls | extends | implements | imports | wires_binding | generated_from | defines | documents | uses_i18n
    dst: str
    path: str = ""
    line: int = 0
    meta: dict = field(default_factory=dict)


@dataclass
class Extracted:
    chunks: list[Chunk] = field(default_factory=list)
    symbols: list[Symbol] = field(default_factory=list)
    edges: list[Edge] = field(default_factory=list)

    def extend(self, other: "Extracted") -> None:
        self.chunks.extend(other.chunks)
        self.symbols.extend(other.symbols)
        self.edges.extend(other.edges)


def node(kind: str, name: str) -> str:
    return f"{kind}:{name}"
