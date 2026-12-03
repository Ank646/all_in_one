"""PAC toolset (enabled by `toolsets: [pac]` in a profile). Works across every repo using that profile
(pac-common, more PAC projects, and DEO sources inside vendor jars)."""
from __future__ import annotations

import json

from .tools import Tool, ToolCtx, _clip, tool, toolset


@toolset("pac")
def pac_tools(ctx: ToolCtx) -> list[Tool]:
    st = ctx.store

    def get_deo(a):
        name = a["deo_id"].split("/")[-1]
        name = name.rsplit("_", 1)[0] if name.rsplit("_", 1)[-1].isdigit() else name
        rows = st.find_symbols(name, kinds=["deo"], repos=[a["repo"]] if a.get("repo") else None, fuzzy=False)
        if not rows:
            rows = st.find_symbols(name, kinds=["deo"], limit=10)
            if not rows:
                return "no DEO found; try search(kinds=['deo'])"
            if len(rows) > 1:
                return "candidates:\n" + "\n".join(f"{r['repo']}:{r['path']} {r['signature']}" for r in rows)
        out = []
        for r in rows[:3]:
            m = r["meta"] or {}
            key = f"deo:{m.get('category')}/{m.get('deo_id')}"
            wired = st.edges_to(key)
            out.append(json.dumps({
                "repo": r["repo"], "path": r["path"], "deo": f"{m.get('category')}/{m.get('deo_id')}_v{m.get('version')}",
                "integration": m.get("integration"), "description": m.get("description"),
                "bindings": [{k: b[k] for k in ("id", "type", "field", "explicit_id")} for b in m.get("bindings", [])],
                "builds_requests": m.get("requests"), "exceptions": m.get("exceptions"),
                "wired_in": [{"trigger": e["src"].split(":", 1)[1], "rel": e["rel"],
                              "order": (e["meta"] or {}).get("order"),
                              "inputs": (e["meta"] or {}).get("inputs"),
                              "where": f"{e['repo']}:{e['path']}:{e['line']}"} for e in wired
                             if e["rel"].startswith("runs")][:12],
            }, indent=1))
            if a.get("include_source", True):
                src = ctx.ws.read(r["repo"], r["path"]) or ""
                out.append(f"--- source {r['repo']}:{r['path']}\n{src[:9000]}")
            ctx.seen.append(f"[{r['repo']}:{r['path']}]")
        return _clip("\n".join(out), 20000)

    def trigger_chain(a):
        q = a["trigger"]
        rows = st.find_symbols(q, kinds=["wiring"], fuzzy=True, limit=10)
        if not rows:
            return "no wiring for that trigger; try lookup_symbol(kind='trigger') or search(kinds=['wiring'])"
        out = []
        for r in rows[:4]:
            m = r["meta"] or {}
            trig = m.get("trigger", r["name"])
            decl = [s for s in st.find_symbols(m.get("trigger_id", ""), kinds=["trigger"], fuzzy=False)
                    if s["signature"].startswith("@DeoTrigger")
                    and (s["meta"] or {}).get("category") == m.get("category")]
            fires = st.edges_to(f"trigger:{trig}", "fires")
            out.append(f"== {trig}  ({r['repo']}:{r['path']}:{r['line']})")
            if not decl:
                out.append("  declared: no @DeoTrigger for this id in the indexed sources — it is provided by the "
                           "framework/vendor jar (e.g. SECS/*, System/*, GUI pages, TiRestServer) or built "
                           "dynamically; search the docs repo for the provider/category name")
            for d in decl[:2]:
                out.append(f"  declared: {d['repo']}:{d['path']}:{d['line']}  {d['signature']}"
                           f"  inputs={d['meta'].get('inputs')} results={d['meta'].get('results')}")
            for f in fires[:6]:
                out.append(f"  fired by: {f['src']}  ({f['repo']}:{f['path']}:{f['line']})")
            for s in m.get("steps", []):
                out.append(f"  {'ERR ' if s['error_path'] else ''}{s['order']}. {s['category']}/{s['deo_id']}"
                           f" execute={s['execute']} stopOnError={s['stopOnError']}")
                for i in s["inputs"]:
                    out.append(f"       in  {i['id']} <- {i['source']}:{i['param']}")
                for o in s["results"]:
                    out.append(f"       out {o['id']} -> {o['source']}:{o['param']}")
        return _clip("\n".join(out))

    def list_deos(a):
        repos = [a["repo"]] if a.get("repo") else None
        rows = st.symbols_by_kind("deo", repos)
        if a.get("category"):
            rows = [r for r in rows if r["container"] == a["category"]]
        if a.get("integration"):
            rows = [r for r in rows if a["integration"] in ((r["meta"] or {}).get("integration") or "")]
        return _clip("\n".join(f"{r['repo']}:{r['path']}  {r['container']}/{r['name']}: "
                               f"{((r['meta'] or {}).get('description') or '')[:100]}" for r in rows[:300])
                     or "none")

    def global_bindings(a):
        """GLOBAL binding parameters in use, with which DEO binding ids consume them."""
        rows = st.db.execute("SELECT dst, meta, COUNT(*) n FROM edges WHERE rel='global_binding' GROUP BY dst, "
                             "json_extract(meta,'$.binding') ORDER BY n DESC LIMIT 400").fetchall()
        flt = (a.get("filter") or "").lower()
        out = [f"{r['dst'].split(':', 1)[1]}  <- binding id '{json.loads(r['meta']).get('binding')}'  x{r['n']}"
               for r in rows if flt in r["dst"].lower() or flt in r["meta"].lower()]
        reg = [f"registered: {s['name']} ({s['repo']}:{s['path']})" for s in st.symbols_by_kind("global_param")
               if flt in s["name"].lower()]
        return _clip("\n".join(reg[:40] + out[:200]) or "none")

    def secs_lookup(a):
        """SECS/GEM equipment config from pac.xml: variables (EC/SV/DV), CEID events, reports, alarms."""
        q = str(a["query"]).strip()
        kinds = ["secs_variable", "secs_event", "secs_report", "secs_alarm"]
        if a.get("kind"):
            kinds = [k for k in kinds if k.endswith(a["kind"].lower().rstrip("s"))] or kinds
        name = q.split("@")[-1]
        rows = st.find_symbols(name, kinds=["secs_id"], fuzzy=False, limit=10) if name.isdigit() else []
        hits = []
        for idr in rows:                                   # numeric id -> named symbols
            tgt = idr["signature"].split(" = ", 1)[-1].split("@")[-1]
            hits += st.find_symbols(tgt, kinds=kinds, fuzzy=False, limit=5)
        if not name.isdigit():
            hits = st.find_symbols(name, kinds=kinds, fuzzy=False, limit=20) \
                or st.find_symbols(name, kinds=kinds, fuzzy=True, limit=int(a.get("max", 30)))
        if not hits:
            return "no SECS item matches; try a name fragment, a CEID/VID/RPTID/ALID number, or search(kinds=['secs_config'])"
        out = []
        for h in hits[: int(a.get("max", 30))]:
            out.append(f"{h['kind'][5:]:<8} {h['name']}: {h['signature']}  ({h['repo']}:{h['path']}:{h['line']})")
            ctx.seen.append(f"[{h['repo']}:{h['path']}:L{h['line']}-{h['line']}]")
            n = f"{h['kind']}:{h['name']}"
            if h["kind"] == "secs_event":
                for e in st.edges_from(n, limit=10):
                    rep = e["dst"].split(":", 1)[1]
                    vars_ = [x["dst"].split(":", 1)[1] for x in st.edges_from(e["dst"], limit=40)]
                    out.append(f"         -> report {rep}: {', '.join(vars_)}")
            elif h["kind"] in ("secs_variable", "secs_report"):
                for e in st.edges_to(n, limit=15):
                    out.append(f"         <- {e['rel']} from {e['src']}")
        return _clip("\n".join(out))

    return [
        tool("secs_lookup", "Look up SECS/GEM equipment configuration (pac.xml): variables EC/SV/DV with "
             "VID and data type, collection events (CEID) with linked reports and their variables, reports "
             "(RPTID), alarms (ALID). Query by name fragment or numeric id.",
             {"query": {"type": "string", "description": "e.g. BarCode, 9520, AUTO-ALIGN, DefaultCommunicationsState"},
              "kind": {"type": "string", "enum": ["variable", "event", "report", "alarm"]},
              "max": {"type": "integer"}}, secs_lookup, ["query"]),
        tool("get_deo", "Everything about a DEO: description, @DeoBinding ids/types, requests it builds, "
             "which triggers run it (with binding sources), plus its source.",
             {"deo_id": {"type": "string", "description": "e.g. OpcenterNewCarrier or opcenter/OpcenterNewCarrier"},
              "repo": {"type": "string"}, "include_source": {"type": "boolean", "default": True}},
             get_deo, ["deo_id"]),
        tool("trigger_chain", "For a trigger (provider/category/trigger or just trigger id): where it is "
             "declared, who fires it, and the ordered DEO sequence with input/result bindings.",
             {"trigger": {"type": "string"}}, trigger_chain, ["trigger"]),
        tool("list_deos", "List DEOs, optionally by category (opcenter, secs, eap, ...) or integration "
             "(common-deo-opcenter, ...).",
             {"repo": {"type": "string"}, "category": {"type": "string"}, "integration": {"type": "string"}},
             list_deos),
        tool("global_bindings", "GLOBAL binding parameters (e.g. OpcenterMesService:Service, SECS:Equipment) "
             "and the DEO binding ids that use them — use when wiring a new DEO.",
             {"filter": {"type": "string"}}, global_bindings),
    ]
