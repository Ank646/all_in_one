"""TI gateway provider, fully offline (HTTP session and token helper are mocked)."""
import json

from opcenter_agent.config import LLMConfig
from opcenter_agent.llm import build_llm
from opcenter_agent.gateway_llm import TIGatewayLLM

TOOLS = [{"name": "get_cdo", "description": "d",
          "parameters": {"type": "object", "properties": {"name": {"type": "string"}}}}]


class FakeResp:
    def __init__(self, status, body):
        self.status_code, self._b, self.headers, self.text = status, body, {}, json.dumps(body)

    def json(self):
        return self._b


def make(responses, **kw):
    cfg = LLMConfig(provider="ti_gateway", model="nvidia/Nemotron-3.5-Super-VL", team_id="TEAM", **kw)
    llm = build_llm(cfg)
    assert isinstance(llm, TIGatewayLLM)
    tokens = iter(["tok1", "tok2", "tok3"])
    llm._fetch_token = lambda: next(tokens)
    sent = []

    def post(url, headers, json, verify, timeout):
        sent.append((url, headers, json))
        return responses.pop(0)
    llm._session.post = post
    return llm, sent


def chat(msg):
    return FakeResp(200, {"choices": [{"message": {"role": "assistant", **msg}}],
                          "usage": {"prompt_tokens": 3, "completion_tokens": 2}})


def test_native_tool_call_and_headers():
    llm, sent = make([chat({"content": None, "tool_calls": [
        {"id": "c1", "type": "function", "function": {"name": "get_cdo", "arguments": '{"name":"TI_Rack"}'}}]})])
    r = llm.complete([{"role": "user", "content": "q"}], tools=TOOLS)
    url, h, body = sent[0]
    assert url == "https://llmgateway.itg.ti.com/v1/chat/completions"
    assert h["Authorization"] == "Bearer tok1" and h["x-litellm-team-id"] == "TEAM"
    assert body["tools"][0]["function"]["name"] == "get_cdo" and body["reasoning"] == {"mode": "medium"}
    assert r.tool_calls[0].arguments == {"name": "TI_Rack"} and r.usage["prompt_tokens"] == 3


def test_401_refreshes_token_once():
    llm, sent = make([FakeResp(401, {"error": "expired"}), chat({"content": "hi"})])
    assert llm.complete([{"role": "user", "content": "q"}]).content == "hi"
    assert [s[1]["Authorization"] for s in sent] == ["Bearer tok1", "Bearer tok2"]


def test_prompted_mode_and_legacy_shape():
    llm, sent = make([chat({"content": '{"tool": "get_cdo", "args": {"name": "X"}}'})], api="prompted")
    r = llm.complete([{"role": "system", "content": "s"}, {"role": "user", "content": "q"}], tools=TOOLS)
    assert "tools" not in sent[0][2] and r.tool_calls[0].name == "get_cdo"
