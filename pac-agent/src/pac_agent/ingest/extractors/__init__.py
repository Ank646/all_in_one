"""Extractor registry. An extractor turns one file into chunks + symbols + edges.

To support a new file type or a new framework, write a function
    def extract(ctx: ExtractCtx) -> Extracted
decorate it with @register("name"), and reference "name" from a profile YAML.
"""
from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Callable

from ..model import Extracted

_REGISTRY: dict[str, Callable[["ExtractCtx"], Extracted]] = {}


@dataclass
class ExtractCtx:
    repo: str
    root: Path
    path: Path           # absolute
    rel: str             # repo-relative, posix
    data: bytes

    @property
    def text(self) -> str:
        return self.data.decode("utf-8", errors="replace")


def register(name: str):
    def deco(fn):
        _REGISTRY[name] = fn
        return fn
    return deco


def get(name: str) -> Callable[[ExtractCtx], Extracted]:
    _load_all()
    if name not in _REGISTRY:
        raise KeyError(f"unknown extractor '{name}'. Known: {sorted(_REGISTRY)}")
    return _REGISTRY[name]


def names() -> list[str]:
    _load_all()
    return sorted(_REGISTRY)


_loaded = False


def _load_all() -> None:
    global _loaded
    if _loaded:
        return
    from . import generic, jvm_code, python_ast, pac, docs  # noqa: F401  (registration side effects)
    _loaded = True
