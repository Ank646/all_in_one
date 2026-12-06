"""TI LLM Gateway provider (same wire format the opcenter_mvp client used).

POST {gateway_url}  (OpenAI chat-completions schema, LiteLLM behind it)
  headers: Authorization: Bearer <token from token helper>
           x-litellm-team-id: <team_id>
  body:    {model, messages, tools?, max_tokens, temperature, reasoning?: {mode}, response_format?}

Token: obtained by running the token helper command (node + script, or TOKEN_HELPER_CMD),
cached ~1h and refreshed 5 min before expiry or immediately on HTTP 401.

Implements the same `LLM.complete()` contract as OpenAICompatLLM, so the agent loop,
verifier and CLI are unchanged; select it with `llm.provider: ti_gateway` in config.yaml.
"""
from __future__ import annotations

import json
import logging
import os
import random
import shlex
import subprocess
import threading
import time
import uuid
from typing import Any, Optional

import requests

from .config import LLMConfig
from .llm import (LLMReply, ToolCall, _calls_from_text, _flatten_for_prompted, _parse_args,
                  extract_json)

log = logging.getLogger(__name__)

TOKEN_TTL_S = 3600
TOKEN_REFRESH_MARGIN_S = 300
RETRY_STATUS = {408, 409, 429, 500, 502, 503, 504}


class GatewayError(RuntimeError):
    pass


class TIGatewayLLM:
    def __init__(self, cfg: LLMConfig):
        self.cfg = cfg
        self.url = cfg.gateway_url
        self._token: Optional[str] = None
        self._token_expiry = 0.0
        self._token_lock = threading.Lock()
        self._consecutive_timeouts = 0
        self._session = requests.Session()        # keep-alive across agent steps
        self._verify = self._build_verify()

    # ------------------------------------------------------------------ auth
    def _token_cmd(self) -> list[str]:
        env_cmd = os.environ.get("TOKEN_HELPER_CMD")
        if env_cmd:
            return shlex.split(env_cmd)
        if self.cfg.token_helper_cmd:
            return shlex.split(self.cfg.token_helper_cmd)
        node, script = self.cfg.token_helper_node.strip(), self.cfg.token_helper_script.strip()
        if node and script:
            return [node, script]
        raise GatewayError("Token helper not configured: set TOKEN_HELPER_CMD, llm.token_helper_cmd, "
                           "or llm.token_helper_node + llm.token_helper_script")

    def _fetch_token(self) -> str:
        if self.cfg.api_key and self.cfg.api_key != "EMPTY":   # static token (e.g. CI)
            return self.cfg.api_key
        cmd = self._token_cmd()
        log.debug("running token helper %s", cmd[0])
        r = subprocess.run(cmd, shell=False, capture_output=True, text=True, timeout=30)
        token = (r.stdout or "").strip().splitlines()[-1].strip() if r.stdout.strip() else ""
        if r.returncode != 0 or not token:
            raise GatewayError(f"Token helper failed (rc={r.returncode}): {r.stderr.strip()[:300]}")
        return token

    def _get_token(self, force: bool = False) -> str:
        with self._token_lock:
            if force or not self._token or time.time() > self._token_expiry - TOKEN_REFRESH_MARGIN_S:
                self._token = self._fetch_token()
                self._token_expiry = time.time() + TOKEN_TTL_S
            return self._token

    def _build_verify(self) -> bool | str:
        if self.cfg.allow_insecure_tls or not self.cfg.verify_tls:
            import urllib3
            urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)
            log.warning("TLS verification disabled for the LLM gateway (dev only)")
            return False
        return self.cfg.ca_bundle.strip() or True

    # ------------------------------------------------------------------ transport
    def _post(self, payload: dict) -> dict:
        if self._consecutive_timeouts >= self.cfg.circuit_breaker_timeouts > 0:
            raise GatewayError(f"LLM gateway circuit open after {self._consecutive_timeouts} consecutive timeouts")
        refreshed = False
        attempt = 0
        while True:
            attempt += 1
            headers = {"Authorization": f"Bearer {self._get_token()}",
                       "Content-Type": "application/json",
                       **({"x-litellm-team-id": self.cfg.team_id} if self.cfg.team_id else {}),
                       **(self.cfg.extra_headers or {})}
            try:
                resp = self._session.post(self.url, headers=headers, json=payload,
                                          verify=self._verify, timeout=self.cfg.timeout_s)
            except (requests.Timeout, requests.ConnectionError) as e:
                if isinstance(e, requests.Timeout):
                    self._consecutive_timeouts += 1
                if attempt > self.cfg.max_retries:
                    raise GatewayError(f"LLM gateway unreachable: {type(e).__name__}: {e}") from e
                self._sleep(attempt, None)
                continue

            self._consecutive_timeouts = 0
            if resp.status_code == 401 and not refreshed:      # expired token -> refresh once
                refreshed = True
                self._get_token(force=True)
                continue
            if resp.status_code in RETRY_STATUS and attempt <= self.cfg.max_retries:
                self._sleep(attempt, resp.headers.get("Retry-After"))
                continue
            if resp.status_code >= 400:
                raise GatewayError(f"LLM gateway HTTP {resp.status_code}: {resp.text[:500]}")
            try:
                return resp.json()
            except ValueError as e:
                raise GatewayError(f"LLM gateway returned non-JSON: {resp.text[:300]}") from e

    @staticmethod
    def _sleep(attempt: int, retry_after: Optional[str]):
        try:
            delay = float(retry_after) if retry_after else 0.0
        except ValueError:
            delay = 0.0
        time.sleep(min(30.0, delay or (2 ** (attempt - 1)) + random.random()))

    # ------------------------------------------------------------------ public
    def complete(self, messages, tools=None, json_schema=None, max_tokens=None) -> LLMReply:
        t0 = time.time()
        prompted = bool(tools) and self.cfg.api == "prompted"
        payload: dict[str, Any] = {
            "model": self.cfg.model,
            "messages": messages,
            "temperature": self.cfg.temperature,
            "max_tokens": max_tokens or self.cfg.max_tokens,
        }
        if prompted:
            payload["messages"] = _flatten_for_prompted(messages, _prompted_protocol(tools))
        elif tools:
            payload["tools"] = [{"type": "function", "function": t} for t in tools]
            payload["tool_choice"] = "auto"
        if json_schema and not tools:
            payload["response_format"] = {"type": "json_schema",
                                          "json_schema": {"name": "out", "schema": json_schema}}
        if self.cfg.reasoning_effort:
            payload["reasoning"] = {"mode": self.cfg.reasoning_effort}

        try:
            data = self._post(payload)
        except GatewayError as e:
            # some gateway backends reject response_format / reasoning; retry once without them
            if ("response_format" in payload or "reasoning" in payload) and "HTTP 400" in str(e):
                payload.pop("response_format", None)
                payload.pop("reasoning", None)
                data = self._post(payload)
            else:
                raise

        reply = _parse_chat(data, tools, prompted)
        reply.latency_ms = (time.time() - t0) * 1000
        return reply


# ---------------------------------------------------------------------- helpers
def _prompted_protocol(tools: list[dict]) -> str:
    catalogue = "\n".join(f"- {t['name']}({json.dumps(t.get('parameters', {}).get('properties', {}))}): "
                          f"{t.get('description', '')}" for t in tools)
    return ("\n\n# Tool calling protocol\nYou can call these tools:\n" + catalogue +
            "\n\nReply with EXACTLY one JSON object and nothing else:\n"
            '{"tool_calls": [{"name": "<tool>", "arguments": {...}}, ...]}  to call tools (several allowed)\n'
            'or {"final": "<markdown answer>"} when done.')


def _parse_chat(data: dict, tools: Optional[list[dict]], prompted: bool) -> LLMReply:
    choices = data.get("choices") or []
    if not choices:
        raise GatewayError(f"LLM gateway response has no choices: {json.dumps(data)[:300]}")
    msg = choices[0].get("message") or {}
    content = msg.get("content") or ""
    reasoning = msg.get("reasoning_content") or msg.get("reasoning") or ""
    u = data.get("usage") or {}
    usage = {"prompt_tokens": u.get("prompt_tokens", 0) or 0, "completion_tokens": u.get("completion_tokens", 0) or 0}

    if prompted:
        d = extract_json(content)
        if isinstance(d, dict) and d.get("tool_calls"):
            calls = [ToolCall(f"call_{uuid.uuid4().hex[:8]}", c.get("name", ""), c.get("arguments") or {})
                     for c in d["tool_calls"] if isinstance(c, dict)]
            return LLMReply(tool_calls=calls, reasoning=reasoning, usage=usage)
        if isinstance(d, dict) and "tool" in d:              # opcenter_mvp's legacy single-call shape
            return LLMReply(tool_calls=[ToolCall(f"call_{uuid.uuid4().hex[:8]}", d["tool"], d.get("args") or {})],
                            reasoning=reasoning, usage=usage)
        if isinstance(d, dict) and "final" in d:
            return LLMReply(content=str(d["final"]), reasoning=reasoning, usage=usage)
        return LLMReply(content=content, reasoning=reasoning, usage=usage)

    calls = [ToolCall(tc.get("id") or f"call_{uuid.uuid4().hex[:8]}", tc["function"]["name"],
                      _parse_args(tc["function"].get("arguments")))
             for tc in (msg.get("tool_calls") or []) if tc.get("function")]
    if not calls and tools and content:
        calls = _calls_from_text(content, {t["name"] for t in tools})
        if calls:
            content = ""
    return LLMReply(content=content, tool_calls=calls, reasoning=reasoning, usage=usage)
