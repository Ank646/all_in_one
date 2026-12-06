"""LLM client for open-source models served behind an OpenAI-compatible API.

Works with vLLM, SGLang, TGI, Ollama, llama.cpp server, LM Studio, etc.
Three wire modes:
  chat      - /v1/chat/completions + native `tools` (vLLM --enable-auto-tool-choice)
  responses - /v1/responses (gpt-oss: tool calling + reasoning via Responses API)
  prompted  - /v1/chat/completions, tool catalogue in the prompt, model replies JSON.
              Fallback for models/servers without native tool calling.

All modes return the same normalized `LLMReply`.
"""
from __future__ import annotations

import json
import logging
import re
import time
import uuid
from dataclasses import dataclass, field
from typing import Any, Optional, Protocol

from .config import LLMConfig

log = logging.getLogger(__name__)


@dataclass
class ToolCall:
    id: str
    name: str
    arguments: dict


@dataclass
class LLMReply:
    content: str = ""
    tool_calls: list[ToolCall] = field(default_factory=list)
    reasoning: str = ""
    usage: dict = field(default_factory=dict)
    latency_ms: float = 0.0


class LLM(Protocol):
    def complete(self, messages: list[dict], tools: Optional[list[dict]] = None,
                 json_schema: Optional[dict] = None, max_tokens: Optional[int] = None) -> LLMReply: ...


def _parse_args(raw: Any) -> dict:
    if isinstance(raw, dict):
        return raw
    if not raw:
        return {}
    try:
        return json.loads(raw)
    except json.JSONDecodeError:
        # tolerate trailing junk / single quotes from weaker models
        m = re.search(r"\{.*\}", raw, re.S)
        if m:
            try:
                return json.loads(m.group(0))
            except json.JSONDecodeError:
                pass
        return {"__unparsed__": raw}


def extract_json(text: str) -> Optional[Any]:
    """Pull the first JSON object/array out of a model reply (handles ```json fences)."""
    if not text:
        return None
    fence = re.search(r"```(?:json)?\s*(\{.*?\}|\[.*?\])\s*```", text, re.S)
    cands = [fence.group(1)] if fence else []
    for opener, closer in (("{", "}"), ("[", "]")):
        s = text.find(opener)
        e = text.rfind(closer)
        if s != -1 and e > s:
            cands.append(text[s:e + 1])
    for c in cands:
        try:
            return json.loads(c)
        except json.JSONDecodeError:
            continue
    return None


class OpenAICompatLLM:
    def __init__(self, cfg: LLMConfig):
        from openai import OpenAI
        import httpx

        self.cfg = cfg
        self.client = OpenAI(
            base_url=cfg.base_url,
            api_key=cfg.api_key or "EMPTY",
            timeout=cfg.timeout_s,
            max_retries=cfg.max_retries,
            default_headers=cfg.extra_headers or None,
            http_client=None if cfg.verify_tls else httpx.Client(verify=False, timeout=cfg.timeout_s),
        )

    # ------------------------------------------------------------------ public
    def complete(self, messages, tools=None, json_schema=None, max_tokens=None) -> LLMReply:
        t0 = time.time()
        api = self.cfg.api
        if api == "responses":
            r = self._responses(messages, tools, json_schema, max_tokens)
        elif api == "prompted" and tools:
            r = self._prompted(messages, tools, max_tokens)
        else:
            r = self._chat(messages, tools, json_schema, max_tokens)
        r.latency_ms = (time.time() - t0) * 1000
        return r

    # ------------------------------------------------------------------ chat
    def _chat(self, messages, tools, json_schema, max_tokens) -> LLMReply:
        kw: dict[str, Any] = dict(
            model=self.cfg.model,
            messages=messages,
            temperature=self.cfg.temperature,
            max_tokens=max_tokens or self.cfg.max_tokens,
        )
        if tools:
            kw["tools"] = [{"type": "function", "function": t} for t in tools]
            kw["tool_choice"] = "auto"
        if json_schema and not tools:
            # vLLM/SGLang honour json_schema with guided decoding; others ignore it gracefully
            kw["response_format"] = {"type": "json_schema",
                                     "json_schema": {"name": "out", "schema": json_schema}}
        if self.cfg.reasoning_effort:
            kw["extra_body"] = {"reasoning_effort": self.cfg.reasoning_effort}
        try:
            resp = self.client.chat.completions.create(**kw)
        except Exception as e:  # server may reject response_format / reasoning_effort
            if "response_format" in kw or "extra_body" in kw:
                log.warning("chat call failed (%s); retrying without optional params", e)
                kw.pop("response_format", None)
                kw.pop("extra_body", None)
                resp = self.client.chat.completions.create(**kw)
            else:
                raise
        msg = resp.choices[0].message
        calls = [ToolCall(tc.id or f"call_{uuid.uuid4().hex[:8]}", tc.function.name,
                          _parse_args(tc.function.arguments)) for tc in (msg.tool_calls or [])]
        reasoning = getattr(msg, "reasoning_content", None) or getattr(msg, "reasoning", None) or ""
        content = msg.content or ""
        # Some open models emit tool calls as text even in native mode — recover them.
        if not calls and tools and content:
            calls = _calls_from_text(content, {t["name"] for t in tools})
            if calls:
                content = ""
        return LLMReply(content=content, tool_calls=calls, reasoning=reasoning,
                        usage=_usage(resp))

    # ------------------------------------------------------------------ responses (gpt-oss)
    def _responses(self, messages, tools, json_schema, max_tokens) -> LLMReply:
        instructions, items = _to_responses_input(messages)
        kw: dict[str, Any] = dict(model=self.cfg.model, input=items,
                                  max_output_tokens=max_tokens or self.cfg.max_tokens)
        if instructions:
            kw["instructions"] = instructions
        if tools:
            kw["tools"] = [{"type": "function", "name": t["name"], "description": t.get("description", ""),
                            "parameters": t.get("parameters", {"type": "object", "properties": {}})}
                           for t in tools]
        if self.cfg.reasoning_effort:
            kw["reasoning"] = {"effort": self.cfg.reasoning_effort}
        if json_schema and not tools:
            kw["text"] = {"format": {"type": "json_schema", "name": "out", "schema": json_schema}}
        resp = self.client.responses.create(**kw)
        calls, text, reasoning = [], [], []
        for it in resp.output or []:
            t = getattr(it, "type", "")
            if t == "function_call":
                calls.append(ToolCall(getattr(it, "call_id", None) or it.id, it.name, _parse_args(it.arguments)))
            elif t == "message":
                for c in it.content or []:
                    if getattr(c, "text", None):
                        text.append(c.text)
            elif t == "reasoning":
                for c in (getattr(it, "content", None) or getattr(it, "summary", None) or []):
                    if getattr(c, "text", None):
                        reasoning.append(c.text)
        u = getattr(resp, "usage", None)
        usage = {"prompt_tokens": getattr(u, "input_tokens", 0), "completion_tokens": getattr(u, "output_tokens", 0)} if u else {}
        return LLMReply(content="\n".join(text), tool_calls=calls, reasoning="\n".join(reasoning), usage=usage)

    # ------------------------------------------------------------------ prompted
    def _prompted(self, messages, tools, max_tokens) -> LLMReply:
        catalogue = "\n".join(f"- {t['name']}({json.dumps(t.get('parameters', {}).get('properties', {}))}): "
                              f"{t.get('description', '')}" for t in tools)
        sys_add = (
            "\n\n# Tool calling protocol\nYou can call these tools:\n" + catalogue +
            "\n\nReply with EXACTLY one JSON object and nothing else:\n"
            '{"tool_calls": [{"name": "<tool>", "arguments": {...}}, ...]}  to call tools (several allowed, run in parallel)\n'
            'or {"final": "<markdown answer>"} when done.'
        )
        msgs = _flatten_for_prompted(messages, sys_add)
        resp = self.client.chat.completions.create(model=self.cfg.model, messages=msgs,
                                                   temperature=self.cfg.temperature,
                                                   max_tokens=max_tokens or self.cfg.max_tokens)
        content = resp.choices[0].message.content or ""
        data = extract_json(content)
        if isinstance(data, dict) and data.get("tool_calls"):
            calls = [ToolCall(f"call_{uuid.uuid4().hex[:8]}", c.get("name", ""), c.get("arguments") or {})
                     for c in data["tool_calls"] if isinstance(c, dict)]
            return LLMReply(tool_calls=calls, usage=_usage(resp))
        if isinstance(data, dict) and "final" in data:
            return LLMReply(content=str(data["final"]), usage=_usage(resp))
        return LLMReply(content=content, usage=_usage(resp))


# ---------------------------------------------------------------------- helpers
def _usage(resp) -> dict:
    u = getattr(resp, "usage", None)
    if not u:
        return {}
    return {"prompt_tokens": getattr(u, "prompt_tokens", 0) or 0,
            "completion_tokens": getattr(u, "completion_tokens", 0) or 0}


_TEXT_CALL = re.compile(r"<tool_call>\s*(\{.*?\})\s*</tool_call>", re.S)


def _calls_from_text(content: str, names: set[str]) -> list[ToolCall]:
    out = []
    blobs = _TEXT_CALL.findall(content)
    if not blobs:
        d = extract_json(content)
        if isinstance(d, dict) and d.get("tool_calls"):
            blobs = [json.dumps(c) for c in d["tool_calls"]]
        elif isinstance(d, dict) and d.get("name") in names:
            blobs = [json.dumps(d)]
    for b in blobs:
        try:
            d = json.loads(b)
        except json.JSONDecodeError:
            continue
        if d.get("name") in names:
            out.append(ToolCall(f"call_{uuid.uuid4().hex[:8]}", d["name"],
                                _parse_args(d.get("arguments") or d.get("parameters") or {})))
    return out


def _to_responses_input(messages: list[dict]) -> tuple[str, list[dict]]:
    instructions, items = [], []
    for m in messages:
        role = m["role"]
        if role == "system":
            instructions.append(m["content"])
        elif role == "tool":
            items.append({"type": "function_call_output", "call_id": m["tool_call_id"], "output": m["content"]})
        elif role == "assistant" and m.get("tool_calls"):
            if m.get("content"):
                items.append({"role": "assistant", "content": m["content"]})
            for tc in m["tool_calls"]:
                items.append({"type": "function_call", "call_id": tc["id"], "name": tc["function"]["name"],
                              "arguments": tc["function"]["arguments"]})
        else:
            items.append({"role": role, "content": m.get("content") or ""})
    return "\n\n".join(instructions), items


def _flatten_for_prompted(messages: list[dict], sys_add: str) -> list[dict]:
    out = []
    for m in messages:
        role = m["role"]
        if role == "system":
            out.append({"role": "system", "content": m["content"] + sys_add})
        elif role == "tool":
            out.append({"role": "user", "content": f"[tool result {m.get('name', '')} id={m['tool_call_id']}]\n{m['content']}"})
        elif role == "assistant" and m.get("tool_calls"):
            calls = [{"name": tc["function"]["name"], "arguments": json.loads(tc["function"]["arguments"] or "{}")}
                     for tc in m["tool_calls"]]
            out.append({"role": "assistant", "content": json.dumps({"tool_calls": calls})})
        else:
            out.append({"role": role, "content": m.get("content") or ""})
    if not any(m["role"] == "system" for m in out):
        out.insert(0, {"role": "system", "content": sys_add.strip()})
    return out


def build_llm(cfg: LLMConfig) -> LLM:
    if cfg.provider == "ti_gateway":
        from .gateway_llm import TIGatewayLLM
        return TIGatewayLLM(cfg)
    return OpenAICompatLLM(cfg)
