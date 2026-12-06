"""LLM client against a mock OpenAI-compatible server (what vLLM/SGLang/TGI/Ollama expose)."""
import json

import httpx
from openai import OpenAI

from opcenter_agent.config import LLMConfig
from opcenter_agent.llm import OpenAICompatLLM
from opcenter_agent import sqltools

TOOLS = [{"name": "get_cdo", "description": "get a CDO",
          "parameters": {"type": "object", "properties": {"name": {"type": "string"}}, "required": ["name"]}}]
MSGS = [{"role": "system", "content": "sys"}, {"role": "user", "content": "what is TI_Rack?"}]


def make(api, handler):
    seen = []

    def h(req: httpx.Request):
        body = json.loads(req.content)
        seen.append((req.url.path, body))
        return httpx.Response(200, json=handler(body))

    llm = OpenAICompatLLM(LLMConfig(base_url="http://model-host:8000/v1", model="openai/gpt-oss-120b", api=api))
    llm.client = OpenAI(base_url="http://model-host:8000/v1", api_key="EMPTY",
                        http_client=httpx.Client(transport=httpx.MockTransport(h)))
    return llm, seen


def _chat_resp(msg):
    return {"id": "x", "object": "chat.completion", "created": 0, "model": "m",
            "choices": [{"index": 0, "finish_reason": "stop", "message": {"role": "assistant", **msg}}],
            "usage": {"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}}


def test_chat_native_tools():
    llm, seen = make("chat", lambda b: _chat_resp({"content": None, "tool_calls": [
        {"id": "call_1", "type": "function", "function": {"name": "get_cdo", "arguments": '{"name":"TI_Rack"}'}}]}))
    r = llm.complete(MSGS, tools=TOOLS)
    path, body = seen[0]
    assert path == "/v1/chat/completions" and body["model"] == "openai/gpt-oss-120b"
    assert body["tools"][0]["function"]["name"] == "get_cdo"
    assert r.tool_calls[0].name == "get_cdo" and r.tool_calls[0].arguments == {"name": "TI_Rack"}
    assert r.usage["prompt_tokens"] == 10


def test_chat_tool_call_in_text_is_recovered():
    llm, _ = make("chat", lambda b: _chat_resp({"content": '<tool_call>{"name":"get_cdo","arguments":{"name":"TI_Rack"}}</tool_call>'}))
    r = llm.complete(MSGS, tools=TOOLS)
    assert r.tool_calls and r.tool_calls[0].arguments["name"] == "TI_Rack"


def test_prompted_mode():
    llm, seen = make("prompted", lambda b: _chat_resp({"content": '{"tool_calls":[{"name":"get_cdo","arguments":{"name":"TI_Rack"}}]}'}))
    r = llm.complete(MSGS, tools=TOOLS)
    assert "tools" not in seen[0][1] and "get_cdo" in json.dumps(seen[0][1]["messages"])
    assert r.tool_calls[0].name == "get_cdo"
    llm2, _ = make("prompted", lambda b: _chat_resp({"content": '{"final":"TI_Rack is a custom CDO."}'}))
    assert llm2.complete(MSGS, tools=TOOLS).content == "TI_Rack is a custom CDO."


def test_responses_mode_gpt_oss():
    def h(b):
        assert b["model"] == "openai/gpt-oss-120b" and b["tools"][0]["name"] == "get_cdo"
        return {"id": "r", "object": "response", "created_at": 0, "model": "m", "status": "completed",
                "parallel_tool_calls": True, "tool_choice": "auto", "tools": [],
                "output": [{"type": "reasoning", "id": "rs", "summary": [], "content": [{"type": "reasoning_text", "text": "need lookup"}]},
                           {"type": "function_call", "id": "fc", "call_id": "call_9", "name": "get_cdo",
                            "arguments": '{"name":"TI_Rack"}', "status": "completed"}],
                "usage": {"input_tokens": 7, "output_tokens": 3, "total_tokens": 10,
                          "input_tokens_details": {"cached_tokens": 0}, "output_tokens_details": {"reasoning_tokens": 1}}}
    llm, seen = make("responses", h)
    r = llm.complete(MSGS, tools=TOOLS)
    assert seen[0][0] == "/v1/responses"
    assert r.tool_calls[0].id == "call_9" and r.tool_calls[0].arguments == {"name": "TI_Rack"}


def test_sql_derived_table_does_not_hide_bad_columns(catalog):
    v = sqltools.validate("SELECT x.n, c.Bogus FROM (SELECT ContainerName n FROM Container) x, Container c", catalog)
    assert not v["valid"] and any("Bogus" in e for e in v["errors"])
    v = sqltools.validate("SELECT n FROM (SELECT ContainerName n FROM Container) x", catalog)
    assert v["valid"], v
