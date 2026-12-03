import yaml

from pac_agent.config import load_settings
from pac_agent.llm import LLM, _parse_prompted_calls, extract_json


def test_add_repo_and_disable(env, tmp_path):
    s, _ = env
    extra = tmp_path / "extra"
    (extra / "config/common-deo-x").mkdir(parents=True)
    local = s.cdir / "repos.local.yaml"
    local.write_text(yaml.safe_dump({"repos": [
        {"name": "proj", "path": str(s.repo("proj").path)},
        {"name": "extra", "path": str(extra), "description": "x"},
        {"name": "tool", "path": str(s.repo("tool").path), "enabled": False}]}))
    s2 = load_settings(s.cdir)
    names = [r.name for r in s2.repos]
    assert "extra" in names and "tool" not in names
    assert s2.repo("extra").profile.name == "pac"


def test_env_url_override(env, monkeypatch):
    s, _ = env
    monkeypatch.setenv("PAC_CODER_URL", "http://gpu-box:9000/v1")
    s2 = load_settings(s.cdir)
    assert s2.role("coder")["base_url"] == "http://gpu-box:9000/v1"


def test_circuit_breaker(env, monkeypatch):
    s, _ = env
    monkeypatch.setenv("PAC_ROUTER_URL", "http://127.0.0.1:9/v1")
    llm = LLM(load_settings(s.cdir))
    assert llm.available("router")
    try:
        llm.chat("router", [{"role": "user", "content": "hi"}])
    except Exception:
        pass
    assert not llm.available("router")


def test_prompted_tool_parsing():
    calls = _parse_prompted_calls('{"tool_calls": [{"name": "search", "arguments": {"query": "x"}}]}')
    assert calls[0].name == "search" and calls[0].arguments == {"query": "x"}
    assert extract_json("<think>hmm</think>```json\n{\"a\": 1}\n```") == {"a": 1}


def test_ti_gateway_auth_headers(env, monkeypatch):
    """Gateway backend: token from helper (cached), team-id header, one refresh on 401. No network."""
    import shutil
    import httpx
    s, _ = env
    shutil.copy(__import__("pathlib").Path(__file__).parents[1]
                / "config" / "models.gateway.yaml", s.cdir / "models.local.yaml")
    monkeypatch.setenv("TOKEN_HELPER_CMD", "helper")
    runs = []

    def fake_run(cmd, **kw):
        runs.append(cmd)
        return __import__("subprocess").CompletedProcess(cmd, 0, stdout=f"tok{len(runs)}\n", stderr="")
    monkeypatch.setattr("pac_agent.llm.subprocess.run", fake_run)

    seen = []

    def handler(req: httpx.Request):
        seen.append((str(req.url), req.headers.get("authorization"), req.headers.get("x-litellm-team-id")))
        if len(seen) == 1:
            return httpx.Response(401, json={"error": "expired"})
        return httpx.Response(200, json={"choices": [{"message": {"content": "ok"}}]})

    s2 = load_settings(s.cdir)
    cfg = s2.role("answer")
    assert cfg["backend"] == "ti_gateway" and cfg["base_url"] == "https://llmgateway.itg.ti.com/v1"
    llm = LLM(s2)
    llm._clients[cfg["base_url"]] = httpx.Client(base_url=cfg["base_url"], transport=httpx.MockTransport(handler))
    assert llm.chat("answer", [{"role": "user", "content": "hi"}]).content == "ok"
    assert seen[0] == ("https://llmgateway.itg.ti.com/v1/chat/completions", "Bearer tok1", "DAP_SG_CLAUDE_CODE_ONPREM")
    assert seen[1][1] == "Bearer tok2"          # refreshed after 401
    llm.chat("answer", [{"role": "user", "content": "again"}])
    assert len(runs) == 2                       # cached, helper not re-run
