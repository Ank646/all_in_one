"""Error-tolerant structural analyzer for Groovy and Java source.

tree-sitter-groovy mis-parses idiomatic Groovy (e.g. semicolon-less annotated fields become
ERROR nodes), so we use a token-level analyzer that understands just enough structure:
package, imports, type declarations (+extends/implements), annotations with arguments,
fields, methods (signature + line range), constructor calls and qualified method calls.
It never throws on malformed input; worst case, it yields fewer facts.
"""
from __future__ import annotations

import re
from dataclasses import dataclass, field

_KEYWORDS_TYPE = {"class", "interface", "enum", "trait", "record", "@interface"}
_MODIFIERS = {"public", "private", "protected", "static", "final", "abstract", "synchronized",
              "transient", "volatile", "native", "strictfp", "default", "def", "sealed"}
_NOT_METHOD = {"if", "for", "while", "switch", "catch", "return", "new", "throw", "else",
               "try", "synchronized", "assert", "super", "this"}


@dataclass
class Tok:
    kind: str   # id | str | num | op
    val: str
    line: int


@dataclass
class Annotation:
    name: str
    args: dict            # key -> raw value string (string literals unquoted)
    raw: str
    line: int
    literal: set = field(default_factory=set)   # arg keys whose value was a string literal


@dataclass
class Member:
    kind: str             # field | method | ctor
    name: str
    type: str
    annotations: list[Annotation]
    modifiers: list[str]
    line: int
    end_line: int
    params: str = ""
    signature: str = ""


@dataclass
class TypeDecl:
    kind: str
    name: str
    line: int
    end_line: int
    extends: list[str] = field(default_factory=list)
    implements: list[str] = field(default_factory=list)
    annotations: list[Annotation] = field(default_factory=list)
    members: list[Member] = field(default_factory=list)
    constants: dict = field(default_factory=dict)   # static final String X = "..."


@dataclass
class Call:
    receiver: str         # identifier / Type / "" for unqualified
    method: str
    line: int


@dataclass
class JvmFile:
    package: str = ""
    imports: list[str] = field(default_factory=list)
    types: list[TypeDecl] = field(default_factory=list)
    calls: list[Call] = field(default_factory=list)
    news: list[tuple[str, int]] = field(default_factory=list)   # (Type, line)

    def import_map(self) -> dict[str, str]:
        return {i.rsplit(".", 1)[-1]: i for i in self.imports if not i.endswith("*")}


# ---------------------------------------------------------------------------- lexer
def tokenize(src: str) -> list[Tok]:
    toks: list[Tok] = []
    i, n, line = 0, len(src), 1
    while i < n:
        c = src[i]
        if c == "\n":
            line += 1
            i += 1
            continue
        if c in " \t\r\f":
            i += 1
            continue
        if src.startswith("//", i):
            j = src.find("\n", i)
            i = n if j < 0 else j
            continue
        if src.startswith("/*", i):
            j = src.find("*/", i + 2)
            j = n if j < 0 else j + 2
            line += src.count("\n", i, j)
            i = j
            continue
        if src.startswith("'''", i) or src.startswith('"""', i):
            q = src[i:i + 3]
            j = src.find(q, i + 3)
            j = n if j < 0 else j + 3
            toks.append(Tok("str", src[i + 3:max(i + 3, j - 3)], line))
            line += src.count("\n", i, j)
            i = j
            continue
        if c in "'\"":
            j = i + 1
            while j < n and src[j] != c and src[j] != "\n":
                j += 2 if src[j] == "\\" else 1
            toks.append(Tok("str", src[i + 1:j], line))
            i = j + 1
            continue
        if c.isalpha() or c == "_" or c == "$":
            j = i + 1
            while j < n and (src[j].isalnum() or src[j] in "_$"):
                j += 1
            toks.append(Tok("id", src[i:j], line))
            i = j
            continue
        if c.isdigit():
            j = i + 1
            while j < n and (src[j].isalnum() or src[j] in "._"):
                j += 1
            toks.append(Tok("num", src[i:j], line))
            i = j
            continue
        if src.startswith("@interface", i):
            toks.append(Tok("id", "@interface", line))
            i += 10
            continue
        toks.append(Tok("op", c, line))
        i += 1
    return toks


# ---------------------------------------------------------------------------- parser
class _P:
    def __init__(self, toks: list[Tok]):
        self.t = toks
        self.i = 0

    def peek(self, k: int = 0) -> Tok | None:
        j = self.i + k
        return self.t[j] if 0 <= j < len(self.t) else None

    def val(self, k: int = 0) -> str:
        p = self.peek(k)
        return p.val if p else ""

    def skip_balanced(self, open_: str, close: str) -> int:
        """At an opening token; skip to just past the matching close. Returns end line."""
        depth = 0
        last = self.peek().line if self.peek() else 0
        while self.i < len(self.t):
            tk = self.t[self.i]
            last = tk.line
            if tk.kind == "op" and tk.val == open_:
                depth += 1
            elif tk.kind == "op" and tk.val == close:
                depth -= 1
                if depth == 0:
                    self.i += 1
                    return last
            self.i += 1
        return last

    def qualified(self) -> str:
        parts = []
        while self.peek() and self.peek().kind == "id":
            parts.append(self.t[self.i].val)
            self.i += 1
            if self.val() == "." and self.peek(1) and self.peek(1).kind == "id":
                self.i += 1
            else:
                break
        return ".".join(parts)

    def type_ref(self) -> str:
        """Type like a.b.C<D, E<F>>[] — returns simple text."""
        name = self.qualified()
        if self.val() == "<":
            start = self.i
            self.skip_balanced("<", ">")
            name += "".join(t.val for t in self.t[start:self.i])
        while self.val() == "[" and self.val(1) == "]":
            name += "[]"
            self.i += 2
        return name


def _parse_annotation(p: _P) -> Annotation:
    line = p.peek().line
    p.i += 1  # '@'
    name = p.qualified()
    args: dict = {}
    raw = ""
    if p.val() == "(":
        start = p.i
        p.skip_balanced("(", ")")
        inner = p.t[start + 1:p.i - 1]
        raw = " ".join(t.val for t in inner)
        args = _annotation_args(inner)
    lit = set(args.pop("__literal__", ()))
    return Annotation(name.rsplit(".", 1)[-1], args, raw, line, lit)


def _annotation_args(inner: list[Tok]) -> dict:
    """Split top-level `k = v` pairs. Value: string literal text, or joined token text."""
    args: dict = {}
    literal: list[str] = []
    depth = 0
    cur: list[Tok] = []
    parts: list[list[Tok]] = []
    for t in inner:
        if t.kind == "op" and t.val in "([{":
            depth += 1
        elif t.kind == "op" and t.val in ")]}":
            depth -= 1
        if t.kind == "op" and t.val == "," and depth == 0:
            parts.append(cur)
            cur = []
        else:
            cur.append(t)
    if cur:
        parts.append(cur)
    for part in parts:
        if len(part) >= 2 and part[0].kind == "id" and part[1].val == "=":
            key, vt = part[0].val, part[2:]
        else:
            key, vt = "value", part
        strs = [t.val for t in vt if t.kind == "str"]
        if len(vt) == 1 and vt[0].kind == "str":
            args[key] = vt[0].val
            literal.append(key)
        elif strs and all(t.kind == "str" or t.val == "+" for t in vt):
            args[key] = "".join(strs)
            literal.append(key)
        else:
            args[key] = " ".join(t.val for t in vt)
    args["__literal__"] = literal
    return args


def parse_jvm(src: str) -> JvmFile:
    out = JvmFile()
    try:
        toks = tokenize(src)
    except Exception:  # pragma: no cover — lexer is total, but never fail ingestion
        return out
    p = _P(toks)
    pending: list[Annotation] = []
    stack: list[tuple[TypeDecl, int]] = []   # (type, brace depth at body open)
    depth = 0
    mods: list[str] = []
    while p.i < len(p.t):
        tk = p.t[p.i]
        v = tk.val
        if tk.kind == "id" and v == "package" and not stack:
            p.i += 1
            out.package = p.qualified()
            continue
        if tk.kind == "id" and v == "import" and not stack:
            p.i += 1
            if p.val() == "static":
                p.i += 1
            name = p.qualified()
            if p.val() == "." and p.val(1) == "*":
                name += ".*"
                p.i += 2
            if name:
                out.imports.append(name)
            continue
        if tk.kind == "op" and v == "@" and p.peek(1) and p.peek(1).kind == "id":
            pending.append(_parse_annotation(p))
            continue
        if tk.kind == "id" and v in _MODIFIERS:
            mods.append(v)
            p.i += 1
            continue
        if tk.kind == "id" and v in _KEYWORDS_TYPE and p.peek(1) and p.peek(1).kind == "id":
            p.i += 1
            td = TypeDecl(v, p.t[p.i].val, tk.line, tk.line, annotations=pending)
            p.i += 1
            pending, mods = [], []
            if p.val() == "<":
                p.skip_balanced("<", ">")
            while p.i < len(p.t) and p.val() not in ("{", ";"):
                kw = p.val()
                if kw in ("extends", "implements"):
                    p.i += 1
                    target = td.extends if kw == "extends" else td.implements
                    while True:
                        ty = p.type_ref()
                        if ty:
                            target.append(re.sub(r"<.*", "", ty))
                        if p.val() == ",":
                            p.i += 1
                            continue
                        break
                elif p.val() == "(":          # record / enum ctor args
                    p.skip_balanced("(", ")")
                else:
                    p.i += 1
            if p.val() == "{":
                depth += 1
                p.i += 1
                out.types.append(td)
                stack.append((td, depth))
            continue
        if tk.kind == "op" and v == "{":
            depth += 1
            p.i += 1
            continue
        if tk.kind == "op" and v == "}":
            if stack and stack[-1][1] == depth:
                stack[-1][0].end_line = tk.line
                stack.pop()
            depth -= 1
            p.i += 1
            pending, mods = [], []
            continue
        # member declarations: only directly inside a type body
        if stack and depth == stack[-1][1] and tk.kind == "id":
            td = stack[-1][0]
            m = _try_member(p, td, pending, mods)
            if m is not None:
                td.members.append(m)
                pending, mods = [], []
                continue
        if tk.kind == "op" and v == ";":
            pending, mods = [], []
        p.i += 1
    _collect_calls(toks, out)
    return out


def _collect_calls(toks: list[Tok], out: JvmFile) -> None:
    """Linear pass: `new Type(`, `recv.method(`, `method(`."""
    n = len(toks)
    for i, tk in enumerate(toks):
        if tk.kind != "id":
            continue
        nxt = toks[i + 1] if i + 1 < n else None
        if tk.val == "new" and nxt and nxt.kind == "id":
            j = i + 1
            name = nxt.val
            while j + 2 < n and toks[j + 1].val == "." and toks[j + 2].kind == "id":
                j += 2
                name = toks[j].val
            out.news.append((name, tk.line))
            continue
        if not nxt or nxt.val != "(" or tk.val in _NOT_METHOD or tk.val in _MODIFIERS:
            continue
        prev = toks[i - 1] if i else None
        if prev and prev.kind == "id" and prev.val not in ("return", "throw", "else", "new"):
            continue  # a declaration `Type name(`, not a call
        recv = ""
        if prev and prev.val == ".":
            pp = toks[i - 2] if i >= 2 else None
            if pp and pp.val == "?" :
                pp = toks[i - 3] if i >= 3 else None
            recv = pp.val if pp and pp.kind == "id" else "<expr>"
        out.calls.append(Call(recv, tk.val, tk.line))


def _try_member(p: _P, td: TypeDecl, anns: list[Annotation], mods: list[str]) -> Member | None:
    """At an identifier directly in a class body: parse `Type name ...` or `Name(` (ctor)."""
    start = p.i
    line = p.t[p.i].line
    # constructor
    if p.val() == td.name and p.val(1) == "(":
        p.i += 1
        ps = p.i
        p.skip_balanced("(", ")")
        params = " ".join(t.val for t in p.t[ps + 1:p.i - 1])
        end = _skip_body(p)
        return Member("ctor", td.name, "", anns, list(mods), line, end, params, f"{td.name}({params})")
    ty = p.type_ref()
    if not ty or not (p.peek() and p.peek().kind == "id"):
        # Groovy `def x` handled because 'def' is a modifier; untyped `x = ...` unsupported
        p.i = start
        return None
    name = p.t[p.i].val
    p.i += 1
    if p.val() == "(":
        ps = p.i
        p.skip_balanced("(", ")")
        params = " ".join(t.val for t in p.t[ps + 1:p.i - 1])
        end = _skip_body(p)
        sig = f"{' '.join(mods)} {ty} {name}({params})".strip()
        return Member("method", name, ty, anns, list(mods), line, end, params, sig)
    # field: optional initializer up to ';' or newline-terminated statement
    init_str = None
    if p.val() == "=":
        p.i += 1
        s0 = p.i
        _skip_initializer(p, line)
        init_str = _const_expr(p.t[s0:p.i], td.constants)
    elif p.val() == ";":
        p.i += 1
    if init_str is not None and "static" in mods and "final" in mods:
        td.constants[name] = init_str
    return Member("field", name, ty, anns, list(mods), line, line, "", f"{ty} {name}")


def _const_expr(toks, consts: dict) -> str | None:
    """Value of a constant initializer made of string literals, same-class constants and `+`
    ("A", OTHER + "_x"); None for anything else (method calls, numbers, ...)."""
    out, want_operand = [], True
    for t in toks:
        if t.val in (";",):
            break
        if want_operand:
            if t.kind == "str":
                out.append(t.val)
            elif t.kind == "id" and t.val in consts:
                out.append(consts[t.val])
            else:
                return None
            want_operand = False
        elif t.val == "+":
            want_operand = True
        else:
            return None
    return "".join(out) if out and not want_operand else None


def _skip_body(p: _P) -> int:
    # skip `throws X, Y` / default values up to '{' or ';' / newline-ended abstract
    end = p.t[p.i - 1].line if p.i else 0
    while p.i < len(p.t) and p.val() not in ("{", ";", "}", "@"):
        if p.t[p.i].line > end + 2:
            return end
        p.i += 1
    if p.val() == "{":
        return p.skip_balanced("{", "}")
    if p.val() == ";":
        p.i += 1
    return end


def _skip_initializer(p: _P, line: int) -> None:
    depth = 0
    while p.i < len(p.t):
        tk = p.t[p.i]
        if tk.kind == "op" and tk.val in "([{":
            depth += 1
        elif tk.kind == "op" and tk.val in ")]}":
            if depth == 0:
                return
            depth -= 1
        elif depth == 0 and (tk.val == ";" ):
            p.i += 1
            return
        elif depth == 0 and tk.line > line and (tk.val == "@" or tk.kind == "id"):
            # Groovy: statement ended at newline
            prev = p.t[p.i - 1]
            if prev.val not in (".", "+", "-", "*", "/", "?", ":", ",", "=", "&", "|", "(") :
                return
        p.i += 1
