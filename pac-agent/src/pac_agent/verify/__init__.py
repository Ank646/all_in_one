"""Verifier registry. A verifier inspects staged changes and returns findings.

Profiles list verifiers by name (`verify: [deo_lint, wiring]`). To add one:

    from pac_agent.verify import verifier, Finding
    @verifier("my_check")
    def my_check(vctx) -> list[Finding]: ...
"""
from __future__ import annotations

import shutil
import subprocess
import tempfile
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

_VERIFIERS: dict[str, Callable] = {}


@dataclass
class Finding:
    severity: str        # error | warning
    repo: str
    path: str
    line: int
    message: str
    check: str

    def __str__(self) -> str:
        return f"{self.severity.upper()} [{self.check}] {self.repo}:{self.path}:{self.line}: {self.message}"


@dataclass
class VerifyCtx:
    settings: object
    store: object
    ws: object
    repo: str
    changed: dict          # path -> new text (for this repo)


def verifier(name: str):
    def deco(fn):
        _VERIFIERS[name] = fn
        return fn
    return deco


def _load():
    from . import pac, generic  # noqa: F401


def run_verifiers(settings, store, ws, repo: str | None = None) -> str:
    _load()
    by_repo: dict[str, dict] = {}
    for (rn, path), text in ws.files.items():
        if repo and rn != repo:
            continue
        by_repo.setdefault(rn, {})[path] = text
    if not by_repo:
        return "nothing staged to verify"
    findings: list[Finding] = []
    pre: list[Finding] = []
    ran = []
    for rn, changed in by_repo.items():
        r = settings.repo(rn)
        names = list(dict.fromkeys(["syntax"] + list(r.profile.verify)))
        vctx = VerifyCtx(settings, store, ws, rn, changed)
        # baseline: the same checks on the ORIGINAL text of files that already existed, so
        # problems that were in the repo before this edit are not blamed on (or fixed by) the agent
        orig = {p: ws.original.get((rn, p)) for p in changed}
        orig = {p: t for p, t in orig.items() if t}
        bctx = VerifyCtx(settings, store, _BaselineWS(ws), rn, orig) if orig else None
        for n in names:
            fn = _VERIFIERS.get(n)
            if fn is None:
                continue
            ran.append(n)
            try:
                new = fn(vctx)
            except Exception as e:  # a broken verifier must not block the agent
                findings.append(Finding("warning", rn, "-", 0, f"verifier crashed: {e!r}", n))
                continue
            base: dict = {}
            if bctx is not None:
                try:
                    for f in fn(bctx):
                        base[_key(f)] = base.get(_key(f), 0) + 1
                except Exception:
                    base = {}
            for f in new:
                k = _key(f)
                if base.get(k):
                    base[k] -= 1
                    pre.append(f)
                else:
                    findings.append(f)
    errs = [f for f in findings if f.severity == "error"]
    head = (f"verifiers run: {sorted(set(ran))}; {len(errs)} error(s), {len(findings) - len(errs)} warning(s)"
            + (f" introduced by this change; {len(pre)} pre-existing finding(s) ignored" if pre else ""))
    body = "\n" + "\n".join(map(str, findings)) if findings else "\nall checks passed"
    if pre:
        body += "\npre-existing (already in the repo before this edit; fix only if the task asks):\n" + \
            "\n".join("  " + str(f) for f in pre[:15])
    return head + body


def _key(f: Finding) -> tuple:
    """Identity of a finding independent of line numbers (edits shift lines)."""
    import re as _re
    return (f.repo, f.path, f.check, f.severity, _re.sub(r"\b(line|L)\s*\d+", "", f.message))


class _BaselineWS:
    """Workspace view that shows the original (pre-edit) text of staged files."""
    def __init__(self, ws):
        self._ws = ws
        self.settings = ws.settings
        self.files = {k: v for k, v in ws.original.items() if v}
        self.original = ws.original

    def read(self, repo: str, path: str):
        if (repo, path) in self._ws.original:
            return self._ws.original[(repo, path)]
        return self._ws.read(repo, path)


def which(cmd: str) -> str | None:
    return shutil.which(cmd)


def run_cmd(args: list[str], cwd: Path | None = None, timeout: int = 180) -> tuple[int, str]:
    try:
        p = subprocess.run(args, cwd=cwd, capture_output=True, text=True, timeout=timeout)
        return p.returncode, (p.stdout + p.stderr)[-6000:]
    except (OSError, subprocess.TimeoutExpired) as e:
        return 1, str(e)


def tmp_tree(files: dict[str, str]) -> Path:
    d = Path(tempfile.mkdtemp(prefix="pac_verify_"))
    for rel, text in files.items():
        p = d / rel.split("!/")[-1]
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(text, encoding="utf-8")
    return d
