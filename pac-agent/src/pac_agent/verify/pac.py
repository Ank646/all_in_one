"""PAC-specific verifiers.

deo_lint       DEO file structure: path/class/package naming, @Deo, exactly one @DeoExecute,
               bindings, no hardcoded src/main/gen edits, DeoExecutionException usage.
wiring         every staged/changed DeoWiringConfig is well-formed; every deoReference points to
               an existing DEO (index or staged) with a matching deoDefinition; input binding ids
               match the DEO's @DeoBinding ids; GLOBAL parameters exist somewhere in the repo;
               triggers exist (declared or fired) — and every new DEO is wired somewhere.
groovy_syntax  `groovyc` compile check when available (falls back to structural checks).
"""
from __future__ import annotations

import re
import xml.etree.ElementTree as ET

from ..ingest.extractors import ExtractCtx, get
from . import Finding, run_cmd, tmp_tree, verifier, which

DEO_PATH = re.compile(r"(?:^|/)deos/([^/]+)/([^/]+)/([^/]+)_(\d+)\.groovy$")


def _deo_facts(v, path: str, text: str):
    ex = get("pac_groovy")(ExtractCtx(v.repo, v.settings.repo(v.repo).path, None, path, text.encode()))
    for c in ex.chunks:
        if c.kind == "deo":
            return c.meta
    return None


@verifier("deo_lint")
def deo_lint(v) -> list[Finding]:
    out: list[Finding] = []
    F = lambda sev, path, line, msg: out.append(Finding(sev, v.repo, path, line, msg, "deo_lint"))
    for path, text in v.changed.items():
        if "/src/main/gen/" in "/" + path:
            F("error", path, 1, "src/main/gen is regenerated from XMI — edit the gen-once/ subclass or the .xmi instead")
        if not path.endswith(".groovy"):
            continue
        is_deo = "@Deo" in text and "@DeoExecute" in text or DEO_PATH.search(path)
        if not is_deo:
            continue
        m = DEO_PATH.search(path)
        meta = _deo_facts(v, path, text)
        if meta is None:
            F("error", path, 1, "file looks like a DEO but no class annotated @Deo was found")
            continue
        if m:
            cat, folder, base, ver = m.groups()
            cls = f"{base}_{ver}"
            if folder != base:
                F("error", path, 1, f"folder '{folder}' must equal DEO id '{base}'")
            if not re.search(rf"\bclass\s+{re.escape(cls)}\b", text):
                F("error", path, 1, f"class must be named {cls} (file name)")
            pkg = re.search(r"^\s*package\s+([\w.]+)", text, re.M)
            if not pkg or pkg.group(1) != f"{cat}.{base}":
                F("error", path, 1, f"package must be '{cat}.{base}' (found {pkg.group(1) if pkg else 'none'})")
            if meta["category"] != cat:
                F("warning", path, 1, f"category from package '{meta['category']}' != folder '{cat}'")
        else:
            F("warning", path, 1, "DEO not under config/<integration>/deos/<category>/<Id>/<Id>_<N>.groovy")
        if meta["execute_count"] != 1:
            F("error", path, 1, f"exactly one @DeoExecute method required (found {meta['execute_count']})")
        if not meta.get("compile_static"):
            F("warning", path, 1, "@CompileStatic missing (house style for DEOs)")
        if not meta.get("description"):
            F("warning", path, 1, "@Deo(description = '''...''') is empty")
        ids = [b["id"] for b in meta["bindings"]]
        dup = {i for i in ids if ids.count(i) > 1}
        if dup:
            F("error", path, 1, f"duplicate @DeoBinding ids: {sorted(dup)}")
        for b in meta["bindings"]:
            if not b["type"]:
                F("error", path, b["line"], f"binding '{b['id']}' has no declared type")
        if re.search(r"\bthrow\s+new\s+(RuntimeException|Exception)\s*\(", text):
            F("warning", path, 1, "throw DeoExecutionException instead of generic exceptions")
        if re.search(r"\bprintln\b|System\.out\.print", text):
            F("warning", path, 1, "use the bound Logger / MessageManager, not println")
        # imports exist in the index?
        for imp in re.findall(r"^\s*import\s+([\w.]+)\s*$", text, re.M):
            simple = imp.rsplit(".", 1)[-1]
            if imp.startswith(("java.", "javax.", "groovy.", "org.apache.commons.logging")):
                continue
            hits = v.store.find_symbols(simple, kinds=["class", "interface"], fuzzy=False, limit=50)
            if hits and not any((h["meta"] or {}).get("fqn") == imp for h in hits):
                alt = sorted({(h["meta"] or {}).get("fqn") for h in hits})[:3]
                F("warning", path, 1, f"import {imp} not found in index; did you mean {alt}?")
    return out


def _all_wiring_docs(v) -> dict[str, str]:
    """Current text of every DeoWiringConfig in the repo (staged overlay wins)."""
    docs = {}
    for r in v.store.db.execute("SELECT path FROM files WHERE repo=? AND extractor='deo_wiring'", (v.repo,)):
        docs[r[0]] = v.ws.read(v.repo, r[0]) or ""
    for p, t in v.changed.items():
        if re.search(r"DeoWiringConfig[^/]*\.xml$", p):
            docs[p] = t
    return docs


def _known_deos(v) -> dict[tuple[str, str], dict]:
    deos = {}
    for s in v.store.symbols_by_kind("deo", [v.repo]):
        deos[(s["container"], s["name"])] = s["meta"]
    for p, t in v.changed.items():
        if p.endswith(".groovy") and "@Deo" in t:
            meta = _deo_facts(v, p, t)
            if meta:
                deos[(meta["category"], meta["deo_id"])] = {**meta, "_staged_path": p}
    return deos


@verifier("wiring")
def wiring(v) -> list[Finding]:
    out: list[Finding] = []
    F = lambda sev, path, line, msg: out.append(Finding(sev, v.repo, path, line, msg, "wiring"))
    deos = _known_deos(v)
    staged_deos = {k: m for k, m in deos.items() if m.get("_staged_path")}
    wiring_changed = any(re.search(r"DeoWiringConfig[^/]*\.xml$", p) for p in v.changed)
    if not staged_deos and not wiring_changed:
        return out
    globals_known = {s["name"] for s in v.store.symbols_by_kind("global_param", None)}
    globals_used = {e["dst"].split(":", 1)[1] for e in v.store.db.execute(
        "SELECT dst FROM edges WHERE rel='global_binding'")}
    triggers_known = ({s["name"] for s in v.store.symbols_by_kind("wiring", None)}
                      | {s["name"] for s in v.store.symbols_by_kind("trigger_fire", None)}
                      | {f"{s['container']}/{(s['meta'] or {}).get('category')}/{s['name']}"
                         for s in v.store.symbols_by_kind("trigger", None)})
    wired: set[tuple[str, str]] = set()
    for path, text in _all_wiring_docs(v).items():
        changed = path in v.changed
        try:
            root = ET.fromstring(text.encode("utf-8"))
        except ET.ParseError as e:
            F("error", path, 0, f"XML parse error: {e}")
            continue
        lines = text.splitlines()
        line_of = lambda needle: next((i for i, l in enumerate(lines, 1) if needle in l), 0)
        defs = {(d.get("category"), d.get("id")): d for d in root.iter("deoDefinition")}
        for w in root.iter("deoWiring"):
            trig = f"{w.get('triggerProviderId')}/{w.get('triggerCategoryId')}/{w.get('triggerId')}"
            if w.get("id") != trig:
                changed and F("warning", path, line_of(f'id="{w.get("id")}"'),
                              f"deoWiring id '{w.get('id')}' != provider/category/trigger '{trig}'")
            if changed and trig not in triggers_known and not trig.startswith(("Timer/", "System/")):
                F("warning", path, line_of(f'id="{w.get("id")}"'),
                  f"trigger {trig} is not declared (@DeoTrigger) or fired (notifyEvent) anywhere in the index")
            for ref in w.iter("deoReference"):
                key = (ref.get("deoCategory"), ref.get("deoId"))
                wired.add(key)
                if not changed and key not in staged_deos:
                    continue
                ln = line_of(f'deoId="{key[1]}"')
                meta = deos.get(key)
                if meta is None:
                    F("error", path, ln, f"deoReference {key[0]}/{key[1]} — no such DEO in repo or staged changes")
                    continue
                d = defs.get(key)
                if d is None:
                    F("error", path, ln, f"{key[0]}/{key[1]} is referenced but has no <deoDefinition> in this file")
                elif ref.get("deoUuid") and d.get("uuid") != ref.get("deoUuid"):
                    F("error", path, ln, f"deoUuid {ref.get('deoUuid')} != deoDefinition uuid {d.get('uuid')}")
                bind_ids = {b["id"] for b in meta.get("bindings", [])}
                given = {}
                for ib in ref.iter("inputBindingParameterDefinition"):
                    given[ib.get("id")] = ib
                    src = ib.get("bindingParameterSource")
                    if src not in ("DEO", "GLOBAL", "TRIGGER", "DEOREF", "RUNTIME", "CONSTANT"):
                        F("error", path, ln, f"binding {ib.get('id')}: bad bindingParameterSource '{src}'")
                    if ib.get("id") not in bind_ids:
                        F("error", path, ln, f"input binding '{ib.get('id')}' is not a @DeoBinding of "
                                             f"{key[1]} (has {sorted(bind_ids)})")
                    if src == "GLOBAL" and ib.get("bindingParameterId") not in (globals_known | globals_used):
                        F("warning", path, ln, f"GLOBAL '{ib.get('bindingParameterId')}' is not used/registered "
                                               "anywhere else; check the name")
                missing = bind_ids - set(given) - {"Logger"}
                for mid in sorted(missing):
                    F("warning", path, ln, f"@DeoBinding '{mid}' of {key[1]} has no inputBindingParameterDefinition")
    for key, meta in staged_deos.items():
        if key not in wired:
            F("warning", meta["_staged_path"], 1,
              f"new DEO {key[0]}/{key[1]} is not referenced by any deoWiring yet")
    return out


@verifier("groovy_syntax")
def groovy_syntax(v) -> list[Finding]:
    gfiles = {p: t for p, t in v.changed.items() if p.endswith(".groovy")}
    if not gfiles or not which("groovyc"):
        return []
    d = tmp_tree(gfiles)
    code, log = run_cmd(["groovyc", "-d", str(d / "_out"), *[str(d / p.split("!/")[-1]) for p in gfiles]], cwd=d)
    out = []
    if code != 0:
        for m in re.finditer(r"([^\s:]+\.groovy): (\d+): (.+)", log):
            if "unable to resolve class" in m.group(3):
                continue  # PAC runtime classpath is not available offline
            rel = next((p for p in gfiles if p.endswith(m.group(1).split("/")[-1])), m.group(1))
            out.append(Finding("error", v.repo, rel, int(m.group(2)), m.group(3)[:300], "groovy_syntax"))
    return out
