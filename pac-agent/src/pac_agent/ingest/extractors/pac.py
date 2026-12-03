"""PAC framework extractors: DEOs, trigger providers, DeoWiringConfig, XMI service models, Spring XML.

Facts produced (used by retrieval, graph tools and the DEO linter):
  symbols: deo, binding, trigger, provider, xmi_service, bean, wiring
  edges:   deo -binds-> binding, deo -uses_type-> class, deo -calls-> method,
           trigger -runs-> deo (with order + binding sources), provider -declares-> trigger,
           xmi_service -generates-> class, bean -implements-> class
"""
from __future__ import annotations

import re
import xml.etree.ElementTree as ET

from ..model import Chunk, Edge, Extracted, Symbol, node
from . import ExtractCtx, register
from .jvm_code import _resolve, extract_jvm


def _deo_identity(rel: str, class_name: str, package: str) -> tuple[str, str, int]:
    """(deo_id, category, version) from `<category>/<DeoId>/<DeoId>_<N>.groovy`."""
    m = re.match(r"(.+?)_(\d+)$", class_name)
    deo_id, ver = (m.group(1), int(m.group(2))) if m else (class_name, 1)
    category = package.split(".")[0] if package else ""
    if not category:
        parts = rel.split("/")
        category = parts[-3] if len(parts) >= 3 else ""
    return deo_id, category, ver


def _const(ann, key: str, td) -> str:
    """Value of annotation arg `key`, resolving constant references (`X`, `Cls.X`).

    String literals are returned as-is. References that cannot be resolved inside this file
    (constants inherited from a parent class) become `@ref:NAME`; the ingest runner resolves
    them repo-wide once every file has been extracted.
    """
    raw = (ann.args.get(key) or "").strip()
    if not raw or key in ann.literal:
        return raw
    return _ref(raw, td)


def _nested(a: str, td) -> str:
    """Value inside a nested annotation (@DeoCategory(id = X), @DeoParameter(id = X)). Those lose
    their quotes in the token stream, so a CamelCase word that is not a constant name
    (UPPER_CASE or a known constant) is a string literal."""
    a = a.strip()
    if a.startswith('"') or (re.fullmatch(r"[A-Za-z]\w*", a) and not re.fullmatch(r"[A-Z0-9_]+", a)
                             and a not in td.constants):
        return a.strip('"')
    return _ref(a, td)


def _ref(raw: str, td) -> str:
    raw = raw.strip()
    if raw.startswith('"'):
        return raw.strip('"')
    parts = raw.replace(" ", "").split(".")
    name = parts[-1]
    if not re.fullmatch(r"[A-Za-z_]\w*", name):
        return raw
    if name in td.constants and (len(parts) == 1 or parts[-2] == getattr(td, "name", None)):
        return td.constants[name]
    if len(parts) >= 2 and re.fullmatch(r"[A-Z]\w*", parts[-2]):
        return f"@ref:{parts[-2]}.{name}"      # qualified: resolve against that class
    return td.constants.get(name, f"@ref:{name}")


def _integration(rel: str) -> str:
    m = re.search(r"(common-deo[^/]*|simulation-deo[^/]*|discrete-mfg-deo[^/]*)", rel)
    return m.group(1) if m else ""


@register("pac_groovy")
def pac_groovy(ctx: ExtractCtx) -> Extracted:
    out, jf = extract_jvm(ctx, "groovy")
    if not jf.types:
        return out
    _fire_sites(ctx, jf, out)
    td = jf.types[0]
    ann = {a.name: a for a in td.annotations}
    lines = ctx.text.splitlines()

    if "Deo" in ann:
        deo_id, category, ver = _deo_identity(ctx.rel, td.name, jf.package)
        desc = re.sub(r"<[^>]+>", " ", ann["Deo"].args.get("description", "")).strip()
        desc = re.sub(r"\s+", " ", desc)
        bindings = []
        for m in td.members:
            b = next((a for a in m.annotations if a.name == "DeoBinding"), None)
            if b is None:
                continue
            # PAC default binding id (no `id`): the field name with its first letter upper-cased
            # (verified against DeoWiringConfig: `Log logger` -> id="Logger")
            bid = (_const(b, "id", td) or _const(b, "value", td) or (m.name[:1].upper() + m.name[1:]))
            bindings.append({"id": bid, "field": m.name, "type": m.type,
                             "type_fqn": _resolve(m.type, jf), "line": m.line,
                             "explicit_id": bool(b.args.get("id"))})
        execs = [m for m in td.members if any(a.name == "DeoExecute" for a in m.annotations)]
        services = sorted({c.receiver for c in jf.calls
                           if c.receiver in {b["field"] for b in bindings}})
        exceptions = sorted({t for t, _ in jf.news if t.endswith("Exception")})
        requests = sorted({t for t, _ in jf.news if t.endswith(("Request", "Txn", "Maint"))})
        i18n = sorted(set(re.findall(r"\b(?:PacAllI18n|TiCommonI18n|\w+I18n)\.(\w+)", ctx.text)))
        key = f"{category}/{deo_id}"
        meta = {"deo_id": deo_id, "category": category, "version": ver,
                "integration": _integration(ctx.rel), "description": desc,
                "bindings": bindings, "execute_count": len(execs),
                "compile_static": "CompileStatic" in ann, "requests": requests,
                "exceptions": exceptions, "i18n": i18n[:40], "services_used": services}
        summary = (f"DEO {deo_id} (v{ver}, category {category}, {meta['integration']}): {desc[:600]} "
                   f"Bindings: {', '.join(b['id'] + ':' + b['type'] for b in bindings)}. "
                   f"Builds: {', '.join(requests) or '-'}.")
        # replace the generic class chunk by a DEO chunk (whole file — DEOs are small)
        out.chunks = [c for c in out.chunks if c.meta.get("class") != td.name] or []
        body = ctx.text if len(lines) <= 400 else "\n".join(lines[:400]) + "\n// ... truncated"
        out.chunks.insert(0, Chunk(ctx.rel, "deo", f"DEO {deo_id}_{ver} [{category}]", body, 1,
                                   len(lines), meta=meta, summary=summary))
        out.symbols.append(Symbol(deo_id, "deo", ctx.rel, td.line,
                                  signature=f"DEO {deo_id}_{ver} category={category} bindings="
                                            + ",".join(b["id"] for b in bindings),
                                  container=category, meta=meta))
        dn = node("deo", key)
        out.edges.append(Edge(node("class", f"{jf.package}.{td.name}"), "is_deo", dn, ctx.rel, td.line))
        for b in bindings:
            out.symbols.append(Symbol(b["id"], "binding", ctx.rel, b["line"],
                                      signature=f"@DeoBinding(id=\"{b['id']}\") {b['type']} {b['field']}",
                                      container=key, meta={"type": b["type_fqn"]}))
            out.edges.append(Edge(dn, "binds", node("binding", b["id"]), ctx.rel, b["line"],
                                  meta={"type": b["type_fqn"], "field": b["field"]}))
            out.edges.append(Edge(dn, "uses_type", node("class", b["type_fqn"]), ctx.rel, b["line"]))
        for r in requests:
            out.edges.append(Edge(dn, "builds", node("class", _resolve(r, jf)), ctx.rel))
        for k in i18n:
            out.edges.append(Edge(dn, "uses_i18n", node("i18n_key", k), ctx.rel))
        return out

    _providers(ctx, jf, out)
    return out


def _providers(ctx: ExtractCtx, jf, out: Extracted) -> None:
    """Trigger providers (@DeoProvider class / @DeoTrigger methods) and GLOBAL parameter
    registrations. Same annotations in Groovy scenarios and Java pages/services."""
    td = jf.types[0]
    ann = {a.name: a for a in td.annotations}
    triggers = []
    for m in td.members:
        t = next((a for a in m.annotations if a.name == "DeoTrigger"), None)
        if t is None:
            continue
        tid = _const(t, "id", td)
        cat = _const(t, "category", td)
        inputs = re.findall(r"id\s*=\s*([\w.\s]+?|\"[^\"]*\")\s*,\s*type\s*=\s*([\w.<>\s]+)",
                            t.args.get("input", ""))
        results = re.findall(r"id\s*=\s*([\w.\s]+?|\"[^\"]*\")\s*,\s*type\s*=\s*([\w.<>\s]+)",
                             t.args.get("result", ""))
        def fix(pairs):
            out_ = []
            for a, b in pairs:
                out_.append((_nested(a, td), b.replace(" ", "").removesuffix(".class")))
            return out_
        triggers.append({"id": tid, "category": cat, "method": m.name,
                         "line": m.line, "description": t.args.get("description", ""),
                         "inputs": fix(inputs), "results": fix(results)})
    prov = ann.get("DeoProvider")
    reg = ann.get("DeoParameterRegistration")
    if reg is not None:
        # registers a GLOBAL binding parameter (wiring: bindingParameterSource="GLOBAL")
        gname = _const(reg, "name", td) or _const(reg, "id", td) or td.name
        out.symbols.append(Symbol(gname, "global_param", ctx.rel, td.line,
                                  signature=f"@DeoParameterRegistration GLOBAL '{gname}' -> {td.name}",
                                  container=td.name, meta={"class": td.name, "extends": td.extends}))
        out.edges.append(Edge(node("global", gname), "provided_by",
                              node("class", f"{jf.package}.{td.name}"), ctx.rel, td.line))
    if triggers or prov:
        # triggers fire under the provider id passed to notifyEvent(PROVIDER, ...), usually the
        # (possibly inherited) PROVIDER constant
        pid = _const(prov, "id", td) if prov else ""
        if not pid:
            m = re.search(r"notifyEvent\s*\(\s*([\w.\"-]+)", ctx.text)
            pid = _ref(m.group(1), td) if m else td.constants.get("PROVIDER", "@ref:PROVIDER")
        cats = re.findall(r"DeoCategory \( id = ([\w. ]+?) [,)]", prov.raw) if prov else []
        default_cat = _nested(cats[0], td) if cats else ""
        if prov:
            out.symbols.append(Symbol(pid, "provider", ctx.rel, td.line,
                                      signature=f"@DeoProvider {pid} ({td.name})", container=td.name,
                                      meta={"class": td.name, "extends": td.extends,
                                            "categories": [_nested(c, td) for c in cats]}))
        for t in triggers:
            t["provider"] = pid
            if not t["category"] and default_cat:
                t["category"] = default_cat      # @DeoTrigger without category -> provider's category
            out.symbols.append(Symbol(t["id"], "trigger", ctx.rel, t["line"],
                                      signature=f"@DeoTrigger {pid}/{t['category']}/{t['id']} -> {t['method']}()",
                                      container=pid, meta={**t, "class": td.name, "extends": td.extends}))
            out.edges.append(Edge(node("provider", pid), "declares",
                                  node("trigger_decl", f"{t['category']}/{t['id']}"), ctx.rel, t["line"],
                                  meta={"description": t["description"][:300]}))
        for c in out.chunks:
            if c.meta.get("class") == td.name:
                c.kind = "trigger_provider"
                c.meta["triggers"] = [f"{t['category']}/{t['id']}" for t in triggers]
                c.summary = (f"Trigger provider {pid} ({td.name}) declares triggers: "
                             + "; ".join(f"{t['category']}/{t['id']}: {t['description'][:120]}" for t in triggers))


@register("deo_wiring")
def deo_wiring(ctx: ExtractCtx) -> Extracted:
    out = Extracted()
    try:
        root = ET.fromstring(ctx.data)
    except ET.ParseError:
        from .generic import code_lines
        return code_lines(ctx)
    text_lines = ctx.text.splitlines()

    def line_of(needle: str, start: int = 0) -> int:
        for i in range(start, len(text_lines)):
            if needle in text_lines[i]:
                return i + 1
        return 1

    integ = _integration(ctx.rel)
    for d in root.iter("deoDefinition"):
        did, cat = d.get("id", ""), d.get("category", "")
        out.symbols.append(Symbol(did, "deo_definition", ctx.rel, 1,
                                  signature=f"deoDefinition {cat}/{did} v{d.get('version')} path={d.get('path')}",
                                  container=cat, meta={"uuid": d.get("uuid"), "path": d.get("path"),
                                                       "version": d.get("version"), "type": d.get("type")}))
    cursor = 0
    for w in root.iter("deoWiring"):
        wid = w.get("id", "")
        prov, cat, trig = w.get("triggerProviderId", ""), w.get("triggerCategoryId", ""), w.get("triggerId", "")
        ln = line_of(f'id="{wid}"', cursor)
        cursor = ln
        steps = []
        for seq_name, is_err in (("deoReferenceSequence", False), ("deoErrorReferenceSequence", True)):
            seq = w.find(seq_name)
            if seq is None:
                continue
            for order, ref in enumerate(seq.iter("deoReference"), 1):
                ins = [{"id": d.get("id"), "param": d.get("bindingParameterId"),
                        "source": d.get("bindingParameterSource")}
                       for d in ref.iter("inputBindingParameterDefinition")]
                res = [{"id": d.get("id"), "param": d.get("bindingParameterId"),
                        "source": d.get("bindingParameterSource")}
                       for d in ref.iter("resultBindingParameterDefinition")]
                steps.append({"order": order, "error_path": is_err, "deo_id": ref.get("deoId"),
                              "uuid": ref.get("deoUuid"),
                              "category": ref.get("deoCategory"), "execute": ref.get("execute"),
                              "stopOnError": ref.get("stopOnError"), "async": ref.get("asynchron"),
                              "inputs": ins, "results": res})
        end = line_of("</deoWiring>", ln)
        trig_key = f"{prov}/{cat}/{trig}"
        desc_lines = [f"Wiring for trigger {trig_key} ({integ}):"]
        for s in steps:
            desc_lines.append(
                f"  {'ERR ' if s['error_path'] else ''}{s['order']}. DEO {s['category']}/{s['deo_id']}"
                f"{'' if s['execute'] != 'false' else ' (disabled)'} inputs: "
                + ", ".join(f"{i['id']}<-{i['source']}:{i['param']}" for i in s["inputs"])
                + ("; results: " + ", ".join(f"{r['id']}->{r['source']}:{r['param']}" for r in s["results"])
                   if s["results"] else ""))
        summary = "\n".join(desc_lines)
        xml_snip = "\n".join(text_lines[ln - 1:min(end, ln + 60)])
        meta = {"trigger": trig_key, "provider": prov, "category": cat, "trigger_id": trig,
                "integration": integ, "steps": steps}
        out.chunks.append(Chunk(ctx.rel, "wiring", f"Wiring {trig_key}", summary + "\n\n" + xml_snip,
                                ln, end, meta=meta, summary=summary))
        out.symbols.append(Symbol(trig_key, "wiring", ctx.rel, ln,
                                  signature=f"{trig_key}: " + " -> ".join(
                                      s["deo_id"] for s in steps if not s["error_path"]),
                                  container=integ, meta=meta))
        out.symbols.append(Symbol(trig, "trigger", ctx.rel, ln, signature=f"wired trigger {trig_key}",
                                  container=prov, meta={"category": cat, "provider": prov}))
        tn = node("trigger", trig_key)
        out.edges.append(Edge(tn, "declared_as", node("trigger_decl", f"{cat}/{trig}"), ctx.rel, ln))
        for s in steps:
            dn = node("deo", f"{s['category']}/{s['deo_id']}")
            out.edges.append(Edge(tn, "runs_on_error" if s["error_path"] else "runs", dn, ctx.rel, ln,
                                  meta={"order": s["order"], "inputs": s["inputs"], "results": s["results"]}))
            for i in s["inputs"]:
                if i["source"] == "GLOBAL":
                    out.edges.append(Edge(dn, "global_binding", node("global", i["param"] or ""), ctx.rel, ln,
                                          meta={"binding": i["id"]}))
    return out


@register("xmi_service")
def xmi_service(ctx: ExtractCtx) -> Extracted:
    out = Extracted()
    try:
        root = ET.fromstring(ctx.data)
    except ET.ParseError:
        from .generic import code_lines
        return code_lines(ctx)
    name, pkg = root.get("name", ""), root.get("package", "")
    sections = {}
    for sec in root.iter():
        tag = sec.tag.split("}")[-1]
        if tag in ("__inputData", "__requestData", "__responseData"):
            params = []
            for el in sec:
                t = el.tag.split("}")[-1]
                if t == "parameter":
                    params.append(el.get("name", "") + ("?" if el.get("optional") == "true" else ""))
                elif t in ("node", "nameParameter", "list", "namedObject"):
                    kids = [k.get("name", "") for k in el]
                    params.append(f"{el.get('name', '')}{{{','.join(kids)}}}")
            sections[tag.strip("_")] = params
    summary = (f"XMI Camstar ServiceDefinition {name} (package {pkg}). Generates "
               f"{name}RequestDto (src/main/gen, regenerated) and {name}Request/Response (gen-once, editable). "
               + " ".join(f"{k}: {', '.join(v)}." for k, v in sections.items()))
    out.chunks.append(Chunk(ctx.rel, "xmi", f"XMI service {name}", summary + "\n\n" + ctx.text[:6000],
                            1, len(ctx.text.splitlines()), meta={"service": name, "package": pkg,
                                                                 "sections": sections},
                            summary=summary))
    out.symbols.append(Symbol(name, "xmi_service", ctx.rel, 1, signature=summary[:300], container=pkg))
    for suffix in ("RequestDto", "Request", "Response", "ResponseDto"):
        out.edges.append(Edge(node("xmi_service", name), "generates", node("class_simple", name + suffix), ctx.rel))
    return out


@register("spring_xml")
def spring_xml(ctx: ExtractCtx) -> Extracted:
    out = Extracted()
    from .generic import code_lines
    out.extend(code_lines(ctx))
    try:
        root = ET.fromstring(ctx.data)
    except ET.ParseError:
        return out
    for bean in root.iter():
        if not bean.tag.endswith("bean") or not bean.get("class"):
            continue
        cls = bean.get("class")
        name = None
        iface = None
        for ca in bean:
            if ca.tag.endswith("constructor-arg"):
                if ca.get("name") == "name":
                    name = ca.get("value")
                if ca.get("name") == "interfaceClass":
                    iface = ca.get("value")
        if name or bean.get("id"):
            bname = name or bean.get("id")
            out.symbols.append(Symbol(bname, "bean", ctx.rel, 1, signature=f"bean {bname} class={cls}",
                                      meta={"class": cls}))
            out.edges.append(Edge(node("bean", bname), "instance_of", node("class", cls), ctx.rel))
        if iface:
            out.edges.append(Edge(node("class", cls), "registered_as", node("class", iface), ctx.rel))
    return out


# ---------------------------------------------------------------------------- trigger firing sites
_NOTIFY = re.compile(r"notifyEvent\s*\(\s*([\w.\"\- ]+?)\s*,\s*([\w.\"\- ]+?)\s*,\s*([\w.\"\- ]+?)\s*,")


def _fire_sites(ctx: ExtractCtx, jf, out: Extracted) -> None:
    """`getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY, TRIGGER, bindings)` call sites."""
    if "notifyEvent" not in ctx.text or not jf.types:
        return
    td = jf.types[0]
    # merge constants of all types in the file (inner classes)
    consts = {}
    for t in jf.types:
        consts.update(t.constants)

    class _T:  # duck-typed td for _ref
        constants = consts
    for m in _NOTIFY.finditer(ctx.text):
        raw = [x.strip() for x in m.groups()]
        if any(re.fullmatch(r"[a-z]\w*", x.replace(" ", "")) for x in raw):
            continue  # local variables: a generic dispatch helper, not a concrete trigger
        p, c, t = (_ref(x, _T) for x in raw)
        line = ctx.text.count("\n", 0, m.start()) + 1
        key = f"{p}/{c}/{t}"
        out.symbols.append(Symbol(key, "trigger_fire", ctx.rel, line, signature=f"fires {key} from {td.name}",
                                  container=td.name, meta={"class": td.name, "provider": p,
                                                           "category": c, "trigger": t}))
        out.edges.append(Edge(node("class", f"{jf.package}.{td.name}"), "fires", node("trigger", key),
                              ctx.rel, line))


@register("pac_java")
def pac_java(ctx: ExtractCtx) -> Extracted:
    out, jf = extract_jvm(ctx, "java")
    _fire_sites(ctx, jf, out)
    if jf.types and ("@DeoTrigger" in ctx.text or "@DeoProvider" in ctx.text
                     or "@DeoParameterRegistration" in ctx.text):
        _providers(ctx, jf, out)
    return out


# --------------------------------------------------------------------------- SECS machine tree (pac.xml)
_SECS_NS = re.compile(r"^\{[^}]*\}")


def _tag(el) -> str:
    return _SECS_NS.sub("", el.tag)


def _mlid(el) -> str:
    for c in el:
        if _tag(c) == "multiLangId":
            return c.get("id") or ""
    return ""


@register("secs_machine_tree")
def secs_machine_tree(ctx: ExtractCtx) -> Extracted:
    """PAC machine manager XML (config/xml/pac.xml): SECS variables (EC/SV/DV with SVID, SECS type),
    collection events (CEID -> linked reports), reports (RPTID -> variables) and alarms (ALID).

    Symbols: secs_variable, secs_event, secs_report, secs_alarm (name = multiLangId, with ids in meta).
    Edges:   secs_event -links_report-> secs_report -reports-> secs_variable.
    Chunks:  one compact table per group of ~60 entries (searchable by name or numeric id).
    """
    out = Extracted()
    text = ctx.text
    try:
        root = ET.fromstring(ctx.data)
    except ET.ParseError:
        return out
    lines = text.splitlines()
    # line lookup: first line containing each multiLangId id (cheap, good enough for citations)
    first_line: dict[str, int] = {}
    for i, ln in enumerate(lines, 1):
        m = re.search(r'<multiLangId id="([^"]+)"', ln)
        if m and m.group(1) not in first_line:
            first_line[m.group(1)] = i
    rows: dict[str, list[str]] = {}

    def add(group: str, row: str):
        rows.setdefault(group, []).append(row)

    for machine in root.iter():
        if _tag(machine) != "machine":
            continue
        mname = machine.get("machineName") or "machine"
        for ps in machine.iter():
            if _tag(ps) != "parameterSet":
                continue
            set_id = _mlid(ps)                       # EC | SV | DV
            for pd in ps.iter():
                if _tag(pd) != "parameterDefinition":
                    continue
                ml = next((c for c in pd if _tag(c) == "multiLangId"), None)
                if ml is None:
                    continue
                name = ml.get("id") or ""
                tr = {t.get("language"): (t.text or "").strip('"') for t in ml if _tag(t) == "translation"}
                vid, stype, dtype = tr.get("SECSVID", ""), tr.get("SECSTYPE", ""), tr.get("SECS_DATATYPE", "")
                dv = ""
                for v in pd.iter():
                    if _tag(v).startswith("value") and v.text:
                        dv = v.text.strip()[:40]
                        break
                ln = first_line.get(name, 1)
                out.symbols.append(Symbol(name, "secs_variable", ctx.rel, ln,
                                          signature=f"{set_id}@{name} VID={vid} {dtype} {pd.get('type')}",
                                          container=set_id,
                                          meta={"set": set_id, "vid": vid, "secs_type": stype, "datatype": dtype,
                                                "pac_type": pd.get("type"), "default": dv, "machine": mname}))
                if vid:
                    out.symbols.append(Symbol(vid, "secs_id", ctx.rel, ln, signature=f"VID {vid} = {set_id}@{name}",
                                              container=set_id))
                add(f"{set_id} variables", f"{set_id}@{name} | VID {vid} | {dtype} | {stype} | default={dv}")
        for rep in machine.iter():
            if _tag(rep) != "EQMachineReport":
                continue
            name, rid = _mlid(rep), rep.get("reportId") or ""
            vals = [v.text.strip() for v in rep.iter() if _tag(v) == "reportValue" and v.text]
            ln = first_line.get(name, 1)
            out.symbols.append(Symbol(name, "secs_report", ctx.rel, ln, signature=f"RPTID {rid}: {', '.join(vals)[:300]}",
                                      meta={"rptid": rid, "values": vals}))
            out.symbols.append(Symbol(rid, "secs_id", ctx.rel, ln, signature=f"RPTID {rid} = {name}"))
            for v in vals:
                out.edges.append(Edge(node("secs_report", name), "reports", node("secs_variable", v.split("@")[-1]),
                                      ctx.rel, ln, {"qualified": v}))
            add("reports", f"RPTID {rid} {name}: {', '.join(vals)}")
        for ev in machine.iter():
            if _tag(ev) != "EQMachineEvent":
                continue
            name, ceid = _mlid(ev), ev.get("eventId") or ""
            reps = [r.text.strip() for r in ev.iter() if _tag(r) == "linkedReportList" and r.text]
            ln = first_line.get(name, 1)
            out.symbols.append(Symbol(name, "secs_event", ctx.rel, ln,
                                      signature=f"CEID {ceid} enabled={ev.get('enabled')}"
                                                + (f" reports={reps}" if reps else ""),
                                      meta={"ceid": ceid, "enabled": ev.get("enabled"), "reports": reps}))
            out.symbols.append(Symbol(ceid, "secs_id", ctx.rel, ln, signature=f"CEID {ceid} = {name}"))
            for r in reps:
                out.edges.append(Edge(node("secs_event", name), "links_report", node("secs_report", r), ctx.rel, ln))
            add("collection events", f"CEID {ceid} {name} enabled={ev.get('enabled')}"
                                     + (f" reports={','.join(reps)}" if reps else ""))
        for al in machine.iter():
            if _tag(al) != "EQMachineAlarm":
                continue
            name, alid = _mlid(al), al.get("alarmId") or ""
            ln = first_line.get(name, 1)
            out.symbols.append(Symbol(name, "secs_alarm", ctx.rel, ln, signature=f"ALID {alid} enabled={al.get('enabled')}",
                                      meta={"alid": alid, "enabled": al.get("enabled")}))
            out.symbols.append(Symbol(alid, "secs_id", ctx.rel, ln, signature=f"ALID {alid} = {name}"))
            add("alarms", f"ALID {alid} {name} enabled={al.get('enabled')}")
    for group, rs in rows.items():
        for i in range(0, len(rs), 60):
            part = rs[i:i + 60]
            first = part[0].split(" | ")[0].split(":")[0]
            out.chunks.append(Chunk(ctx.rel, "secs_config", f"SECS {group} ({i + 1}-{i + len(part)}): {first} …",
                                    "\n".join(part), 1, len(lines),
                                    meta={"group": group},
                                    summary=f"SECS/GEM equipment configuration in pac.xml: {group}"))
    return out
