"""Language-agnostic checks that apply to every repo."""
from __future__ import annotations

import json
import xml.etree.ElementTree as ET

import yaml

from . import Finding, verifier


def _balance(text: str) -> tuple[int, str] | None:
    """Brace/paren/bracket balance, skipping strings and comments (C-family)."""
    from ..ingest.jvm import tokenize
    stack: list[tuple[str, int]] = []
    pairs = {")": "(", "]": "[", "}": "{"}
    for t in tokenize(text):
        if t.kind != "op":
            continue
        if t.val in "([{":
            stack.append((t.val, t.line))
        elif t.val in ")]}":
            if not stack or stack[-1][0] != pairs[t.val]:
                return t.line, f"unbalanced '{t.val}'"
            stack.pop()
    if stack:
        return stack[-1][1], f"unclosed '{stack[-1][0]}'"
    return None


@verifier("syntax")
def syntax(v) -> list[Finding]:
    out = []
    for path, text in v.changed.items():
        low = path.lower()
        try:
            if low.endswith(".xml") or low.endswith(".xmi"):
                ET.fromstring(text.encode("utf-8"))
            elif low.endswith((".yaml", ".yml")):
                yaml.safe_load(text)
            elif low.endswith(".json"):
                json.loads(text)
            elif low.endswith((".java", ".groovy", ".kt", ".js", ".ts", ".cs", ".go")):
                b = _balance(text)
                if b:
                    out.append(Finding("error", v.repo, path, b[0], b[1], "syntax"))
        except ET.ParseError as e:
            out.append(Finding("error", v.repo, path, getattr(e, "position", (0,))[0], f"XML: {e}", "syntax"))
        except (yaml.YAMLError, json.JSONDecodeError) as e:
            out.append(Finding("error", v.repo, path, 0, str(e)[:300], "syntax"))
    return out
