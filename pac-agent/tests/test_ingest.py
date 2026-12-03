from pac_agent.config import detect_profile


def test_profile_autodetect(env):
    s, _ = env
    assert s.repo("proj").profile.name == "pac"
    assert s.repo("tool").profile.name == "generic"
    assert detect_profile(s.repo("proj").path, s.cdir) == "pac"


def test_deo_extracted_with_default_logger_binding(env):
    _, st = env
    [d] = st.find_symbols("MyNewCarrier", kinds=["deo"], fuzzy=False)
    m = d["meta"]
    assert d["container"] == "opcenter" and m["version"] in (1, "1")
    assert {b["id"] for b in m["bindings"]} == {"Logger", "CCamstarService", "Parameters"}
    assert m["execute_count"] == 1 and m["compile_static"]


def test_trigger_constants_resolved(env):
    _, st = env
    trig = [t for t in st.symbols_by_kind("trigger") if t["name"] == "NewCarrier"]
    assert trig, "trigger not declared"
    meta = trig[0]["meta"]
    assert meta["category"] == "Opcenter"
    assert "@ref:" not in str(meta), meta
    assert st.db.execute("SELECT COUNT(*) FROM symbols WHERE meta LIKE '%@ref:%'").fetchone()[0] == 0


def test_wiring_graph(env):
    _, st = env
    [w] = st.find_symbols("TI-Outbound/Opcenter/NewCarrier", kinds=["wiring"], fuzzy=False)
    step = w["meta"]["steps"][0]
    assert step["deo_id"] == "MyNewCarrier"
    assert {i["source"] for i in step["inputs"]} == {"DEO", "GLOBAL", "TRIGGER"}
    runs = [e for e in st.edges_to("deo:opcenter/MyNewCarrier") if e["rel"] == "runs"]
    assert runs
    assert st.edges_to("trigger:TI-Outbound/Opcenter/NewCarrier", "fires")


def test_incremental_reingest(env):
    s, st = env
    from pac_agent.ingest.runner import ingest_repo
    rep = ingest_repo(st, s.repo("proj"))
    assert rep.changed == 0 and rep.scanned >= 3


def test_bm25_camelcase(env):
    _, st = env
    hits = st.bm25("carrier checksum", 5, None, None)
    paths = [st.chunk(i)["path"] for i, _ in hits]
    assert any("Checksum" in p for p in paths)
