"""Configuration loading: models, repos, profiles. All YAML, env-expanded, overridable."""
from __future__ import annotations

import os
import re
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import yaml

_ENV = re.compile(r"\$\{([A-Z0-9_]+)(?::-([^}]*))?\}")


def _expand(value: Any) -> Any:
    if isinstance(value, str):
        def sub(m: re.Match) -> str:
            return os.environ.get(m.group(1), m.group(2) or "")
        out = _ENV.sub(sub, value)
        low = out.strip().lower()
        if low in ("true", "false") and out != value:
            return low == "true"
        return out
    if isinstance(value, dict):
        return {k: _expand(v) for k, v in value.items()}
    if isinstance(value, list):
        return [_expand(v) for v in value]
    return value


def deep_merge(base: dict, override: dict) -> dict:
    out = dict(base)
    for k, v in override.items():
        if isinstance(v, dict) and isinstance(out.get(k), dict):
            out[k] = deep_merge(out[k], v)
        else:
            out[k] = v
    return out


def load_yaml(path: Path) -> dict:
    if not path.exists():
        return {}
    return yaml.safe_load(path.read_text(encoding="utf-8")) or {}


def config_dir() -> Path:
    env = os.environ.get("PAC_AGENT_CONFIG")
    if env:
        return Path(env).resolve()
    return (Path(__file__).resolve().parents[2] / "config").resolve()


@dataclass
class Profile:
    name: str
    exclude: list[str]
    extractors: list[dict]
    conventions: str
    verify: list[str]
    max_file_bytes: int = 2_000_000
    toolsets: list[str] = field(default_factory=list)
    exemplars: list[str] = field(default_factory=list)   # globs of files that show house style


@dataclass
class Repo:
    name: str
    path: Path
    kind: str  # "code" | "docs"
    profile: Profile
    description: str = ""
    exclude: list[str] = field(default_factory=list)
    depends_on: list[str] = field(default_factory=list)   # repos whose context also applies
    tags: list[str] = field(default_factory=list)
    include: list[str] = field(default_factory=list)      # optional sub-path allowlist

    @property
    def editable(self) -> bool:
        return self.kind == "code"


# ---------------------------------------------------------------------------- auto profile
# Detection rules: (profile, predicate over the repo root). First match wins. Profiles may also
# declare their own `detect:` globs, which are checked before these built-ins.
def _any(root: Path, *globs: str) -> bool:
    for g in globs:
        if next(iter(root.glob(g)), None) is not None:
            return True
    return False


def detect_profile(root: Path, cdir: Path) -> str:
    """Pick a profile for a repo that says `profile: auto` (or omits it)."""
    pdir = cdir / "profiles"
    for f in sorted(pdir.glob("*.yaml")):
        raw = load_yaml(f)
        globs = raw.get("detect") or []
        if globs and _any(root, *([globs] if isinstance(globs, str) else globs)):
            return raw.get("name", f.stem)
    return "generic"


def load_profile(name: str, cdir: Path, _seen: set[str] | None = None) -> Profile:
    _seen = _seen or set()
    if name in _seen:
        raise ValueError(f"profile cycle at {name}")
    _seen.add(name)
    raw = load_yaml(cdir / "profiles" / f"{name}.yaml")
    if not raw:
        raise FileNotFoundError(f"profile '{name}' not found in {cdir / 'profiles'}")
    parent = raw.get("extends")
    if parent:
        p = load_profile(parent, cdir, _seen)
        exclude = p.exclude + list(raw.get("exclude", []))
        # child extractors first so they take precedence; parent ones are fallbacks
        extractors = list(raw.get("extractors", [])) + p.extractors
        conventions = "\n".join(x for x in (p.conventions, raw.get("conventions", "")) if x)
        verify = list(dict.fromkeys(p.verify + list(raw.get("verify", []))))
        max_bytes = raw.get("max_file_bytes", p.max_file_bytes)
        toolsets = list(dict.fromkeys(p.toolsets + list(raw.get("toolsets", []))))
        exemplars = list(raw.get("exemplars", [])) + p.exemplars
    else:
        exclude = list(raw.get("exclude", []))
        extractors = list(raw.get("extractors", []))
        conventions = raw.get("conventions", "") or ""
        verify = list(raw.get("verify", []))
        max_bytes = raw.get("max_file_bytes", 2_000_000)
        toolsets = list(raw.get("toolsets", []))
        exemplars = list(raw.get("exemplars", []))
    return Profile(name, exclude, extractors, conventions.strip(), verify, int(max_bytes),
                   toolsets, exemplars)


@dataclass
class Settings:
    cdir: Path
    models: dict
    repos: list[Repo]
    data_dir: Path

    def repo(self, name: str) -> Repo:
        for r in self.repos:
            if r.name == name:
                return r
        raise KeyError(f"unknown repo '{name}'. Known: {[r.name for r in self.repos]}")

    def role(self, role: str) -> dict:
        roles = self.models.get("roles", {})
        if role not in roles:
            raise KeyError(f"model role '{role}' not configured in models.yaml")
        r = deep_merge(self.models.get("defaults", {}), roles[role])
        r.setdefault("backend", "openai")
        r.setdefault("tool_mode", self.models.get("tool_mode", "auto"))
        return r

    def limit(self, key: str, mode: str | None = None, default=None):
        """Tunable size from models.yaml `limits:` (per-mode override under limits.<mode>)."""
        lim = self.models.get("limits") or {}
        v = (lim.get(mode) or {}).get(key) if mode else None
        if v is None:
            v = lim.get(key, default)
        try:
            return type(default)(v) if default is not None and v is not None else v
        except (TypeError, ValueError):
            return default


def load_settings(cdir: Path | None = None) -> Settings:
    cdir = cdir or config_dir()
    models = deep_merge(load_yaml(cdir / "models.yaml"), load_yaml(cdir / "models.local.yaml"))
    models = _expand(models)
    repos_raw = deep_merge(load_yaml(cdir / "repos.yaml"), load_yaml(cdir / "repos.local.yaml"))
    repos: list[Repo] = []
    seen: set[str] = set()
    for r in _expand(repos_raw).get("repos", []) or []:
        if r.get("enabled", True) is False:
            continue
        p = Path(r["path"]).expanduser()
        if not p.is_absolute():
            p = (cdir / p).resolve()
        name = r.get("name") or p.name
        if name in seen:
            raise ValueError(f"duplicate repo name '{name}' in repos.yaml")
        seen.add(name)
        prof = r.get("profile") or "auto"
        if prof == "auto":
            prof = detect_profile(p, cdir) if p.exists() else "generic"
        repos.append(Repo(
            name=name, path=p, kind=r.get("kind", "code"),
            profile=load_profile(prof, cdir),
            description=(r.get("description") or "").strip(),
            exclude=list(r.get("exclude", []) or []),
            depends_on=list(r.get("depends_on", []) or []),
            tags=list(r.get("tags", []) or []),
            include=list(r.get("include", []) or []),
        ))
    known = {r.name for r in repos}
    for r in repos:
        r.depends_on = [d for d in r.depends_on if d in known]
    data_dir = Path(os.environ.get("PAC_AGENT_DATA", cdir.parent / "data")).resolve()
    data_dir.mkdir(parents=True, exist_ok=True)
    plugins = list(repos_raw.get("plugins", []) or [])
    _load_plugins(plugins, cdir)
    return Settings(cdir, models, repos, data_dir)


def _load_plugins(plugins: list[str], cdir: Path) -> None:
    """Import extractor plugins: dotted module names or .py files (relative to config dir).

    A plugin just defines functions decorated with `@register("name")` from
    `pac_agent.ingest.extractors`, then a profile references "name".
    """
    import importlib
    import importlib.util
    import sys
    for spec in plugins:
        if spec.endswith(".py"):
            path = Path(spec) if Path(spec).is_absolute() else (cdir / spec)
            modname = f"pac_agent_plugin_{path.stem}"
            if modname in sys.modules:
                continue
            ms = importlib.util.spec_from_file_location(modname, path)
            mod = importlib.util.module_from_spec(ms)
            sys.modules[modname] = mod
            ms.loader.exec_module(mod)
        else:
            importlib.import_module(spec)
