"""OpenAI-compatible client, addressed by role: direct model servers or the TI LLM Gateway.

Supports chat (+ native or prompted tool calling), JSON-mode helpers, embeddings, rerank.
"""
from __future__ import annotations

import json
import logging
import os
import re
import shlex
import subprocess
import time
from dataclasses import dataclass, field
from typing import Any

import httpx

from .config import Settings

log = logging.getLogger(__name__)


class LLMError(RuntimeError):
    pass


@dataclass
class ToolCall:
    id: str
    name: str
    arguments: dict


@dataclass
class ChatResult:
    content: str
    tool_calls: list[ToolCall] = field(default_factory=list)
    raw: dict | None = None
    usage: dict = field(default_factory=dict)


_PROMPTED_TOOL_INSTR = """You can call tools. To call one or more tools, reply with ONLY a JSON object:
{"tool_calls": [{"name": "<tool name>", "arguments": {...}}]}
To give your final answer, reply normally in text (no JSON wrapper).
Available tools (JSON schema):
"""


class LLM:
    """Calls each role's own model server directly (vLLM/SGLang/TGI/Ollama/llama.cpp)."""

    def __init__(self, settings: Settings):
        self.s = settings
        self._clients: dict[str, httpx.Client] = {}
        self._local: dict[str, Any] = {}
        self._native_ok: dict[str, bool] = {}
        self.calls = 0
        self.tokens_in = 0
        self.tokens_out = 0
        self._down: dict[str, float] = {}      # base_url -> time it was found unreachable
        self.down_ttl = 120.0
        self._gw_token: dict[str, tuple[str, float]] = {}   # helper cmd -> (token, expiry)

    @staticmethod
    def _down_key(cfg: dict) -> str:
        # keyed per model: roles often share one gateway URL, and one failing model must not mark the rest down
        return f"{(cfg.get('base_url') or '').rstrip('/')}|{cfg.get('model')}"

    def available(self, role: str) -> bool:
        """False if the role is disabled or its server failed recently (circuit breaker)."""
        if not self.role_enabled(role):
            return False
        try:
            cfg = self.s.role(role)
        except KeyError:
            return False
        if cfg.get("backend") == "local_st":
            return True
        t = self._down.get(self._down_key(cfg))
        return t is None or time.time() - t > self.down_ttl

    # ---- plumbing -------------------------------------------------------------
    def _client(self, cfg: dict) -> httpx.Client:
        base = (cfg.get("base_url") or "").rstrip("/")
        if not base:
            raise LLMError(f"role has no base_url: {cfg.get('model')}")
        if base not in self._clients:
            verify: Any = cfg.get("verify_tls", True)
            if cfg.get("ca_bundle"):
                verify = cfg["ca_bundle"]
            if cfg.get("backend") == "ti_gateway" and cfg.get("allow_insecure_tls"):
                verify = False
            headers = {}
            if cfg.get("api_key") and cfg.get("backend") != "ti_gateway":
                headers["Authorization"] = f"Bearer {cfg['api_key']}"
            self._clients[base] = httpx.Client(base_url=base, verify=verify, headers=headers,
                                               timeout=float(cfg.get("timeout_s", 300)))
        return self._clients[base]

    @staticmethod
    def _timeout(cfg: dict) -> httpx.Timeout:
        # per role: roles often share one client (same gateway URL) but need different limits
        t = float(cfg.get("timeout_s", 300))
        return httpx.Timeout(t, connect=min(t, 15.0))

    # ---- TI LLM Gateway auth (backend: ti_gateway) ----------------------------
    def _request_headers(self, cfg: dict) -> dict:
        """Per-request headers. Direct servers need none beyond the client defaults; the TI
        gateway needs a short-lived bearer token from the token helper plus the team id."""
        if cfg.get("backend") != "ti_gateway":
            return {}
        return {"Authorization": f"Bearer {self._gateway_token(cfg)}",
                "x-litellm-team-id": str(cfg.get("team_id") or "")}

    def _gateway_token(self, cfg: dict) -> str:
        if cfg.get("token"):                      # static token (e.g. PAC_GATEWAY_TOKEN) wins
            return str(cfg["token"])
        key = _helper_key(cfg)
        tok, exp = self._gw_token.get(key, ("", 0.0))
        if tok and time.time() < exp - 300:       # refresh 5 min before expiry
            return tok
        cmd = _helper_cmd(cfg)
        if not cmd:
            raise LLMError("ti_gateway: no token. Set PAC_GATEWAY_TOKEN, or TOKEN_HELPER_CMD / "
                           "token_helper_node + token_helper_script in models.local.yaml")
        try:
            res = subprocess.run(cmd, shell=False, capture_output=True, text=True, check=True, timeout=30)
        except (OSError, subprocess.SubprocessError) as e:
            raise LLMError(f"ti_gateway: token helper failed: {e}") from e
        tok = res.stdout.strip().splitlines()[-1].strip() if res.stdout.strip() else ""
        if not tok:
            raise LLMError(f"ti_gateway: token helper returned nothing: {res.stderr.strip()[:300]}")
        self._gw_token[key] = (tok, time.time() + float(cfg.get("token_ttl_s", 3600)))
        return tok

    def _post(self, cfg: dict, path: str, payload: dict, retries: int = 2) -> Any:
        client = self._client(cfg)
        t = self._down.get(self._down_key(cfg))
        if t is not None and time.time() - t < self.down_ttl:
            raise LLMError(f"{cfg.get('model')} @ {cfg.get('base_url')} marked unreachable (retry later)")
        last: Exception | None = None
        refreshed = False
        for attempt in range(retries + 1):
            try:
                r = client.post(path, json=payload, headers=self._request_headers(cfg), timeout=self._timeout(cfg))
                if r.status_code == 401 and cfg.get("backend") == "ti_gateway" and not refreshed:
                    refreshed = True          # token expired early: fetch a new one, retry once
                    self._gw_token.pop(_helper_key(cfg), None)
                    r = client.post(path, json=payload, headers=self._request_headers(cfg),
                                    timeout=self._timeout(cfg))
                if r.status_code in (429, 500, 502, 503, 504) and attempt < retries:
                    time.sleep(2 ** attempt)
                    continue
                if r.status_code >= 400:
                    raise LLMError(f"{cfg.get('model')} {path} {r.status_code}: {r.text[:500]}")
                return r.json()
            except httpx.TimeoutException as e:
                # a timed-out call already cost timeout_s; retrying it multiplies the wait (300 s x 3)
                last = e
                break
            except httpx.TransportError as e:
                last = e
                if attempt < retries:
                    time.sleep(2 ** attempt)
        self._down[self._down_key(cfg)] = time.time()
        raise LLMError(f"{cfg.get('model')} @ {cfg.get('base_url')}{path} unreachable: {last}")

    # ---- chat -----------------------------------------------------------------
    def chat(self, role: str, messages: list[dict], tools: list[dict] | None = None,
             temperature: float | None = 0.1, max_tokens: int | None = None,
             json_mode: bool = False) -> ChatResult:
        cfg = self.s.role(role)
        mode = cfg.get("tool_mode", "auto")
        if mode == "auto":
            mode = "native" if self._native_ok.get(role, True) else "prompted"
        payload: dict[str, Any] = {"model": cfg["model"],
                                   "max_tokens": max_tokens or cfg.get("max_tokens", 4096)}
        if temperature is not None:
            payload["temperature"] = temperature
        if json_mode:
            payload["response_format"] = {"type": "json_object"}
        msgs = list(messages)
        if tools and mode == "native":
            payload["tools"] = tools
            payload["tool_choice"] = "auto"
        elif tools:
            msgs = _inject_prompted_tools(msgs, tools)
        payload["messages"] = msgs
        try:
            data = self._post(cfg, "/chat/completions", payload)
        except LLMError as e:
            err = str(e)
            if "response_format" in payload and ("response_format" in err or "json" in err.lower()):
                payload.pop("response_format")
                data = self._post(cfg, "/chat/completions", payload)
            elif tools and mode == "native" and cfg.get("tool_mode") == "auto" and " 400" in err:
                log.warning("role %s: native tools rejected, switching to prompted mode", role)
                self._native_ok[role] = False
                return self.chat(role, messages, tools, temperature, max_tokens, json_mode)
            else:
                raise
        self.calls += 1
        usage = data.get("usage") or {}
        self.tokens_in += usage.get("prompt_tokens", 0) or 0
        self.tokens_out += usage.get("completion_tokens", 0) or 0
        msg = (data.get("choices") or [{}])[0].get("message") or {}
        content = msg.get("content") or ""
        calls: list[ToolCall] = []
        for i, tc in enumerate(msg.get("tool_calls") or []):
            fn = tc.get("function") or {}
            calls.append(ToolCall(tc.get("id") or f"call_{i}", fn.get("name", ""),
                                  _parse_args(fn.get("arguments"))))
        if tools and not calls:
            # models sometimes emit prompted-style calls even in native mode
            calls = _parse_prompted_calls(content)
            if calls:
                content = ""
        return ChatResult(_strip_think(content), calls, data, usage)

    def chat_json(self, role: str, messages: list[dict], max_tokens: int | None = None) -> dict:
        """Chat expecting a JSON object back; tolerant of fences/prose; one repair retry."""
        res = self.chat(role, messages, json_mode=True, max_tokens=max_tokens, temperature=0.0)
        obj = extract_json(res.content)
        if not isinstance(obj, dict):
            fix = messages + [{"role": "assistant", "content": res.content},
                              {"role": "user", "content": "Reply again with ONLY the JSON object."}]
            obj = extract_json(self.chat(role, fix, temperature=0.0).content)
        if not isinstance(obj, dict):
            raise LLMError(f"{role} did not return JSON: {res.content[:300]}")
        return obj

    # ---- embeddings -------------------------------------------------------------
    def embed(self, texts: list[str], kind: str = "doc") -> list[list[float]]:
        cfg = self.s.role("embed")
        prefix = cfg.get("query_prefix" if kind == "query" else "doc_prefix", "") or ""
        mc = int(cfg.get("max_chars", 6000))
        texts = [(prefix + t)[:mc] or " " for t in texts]
        bs = int(cfg.get("batch_size", 32))
        backend = cfg.get("backend", "openai")
        out: list[list[float]] = []
        for i in range(0, len(texts), bs):
            batch = texts[i:i + bs]
            if backend == "local_st":
                out.extend(self._st("embed", cfg).encode(batch, normalize_embeddings=True).tolist())
            elif backend == "tei":
                out.extend(self._post(cfg, "/embed", {"inputs": batch, "truncate": True}))
            else:
                data = self._post(cfg, "/embeddings", {"model": cfg["model"], "input": batch})
                out.extend(d["embedding"] for d in sorted(data["data"], key=lambda d: d.get("index", 0)))
        return out

    # ---- rerank -----------------------------------------------------------------
    def rerank(self, query: str, docs: list[str]) -> list[float]:
        """Relevance score per doc, in input order."""
        cfg = self.s.role("rerank")
        docs = [d[:4000] for d in docs]
        backend = cfg.get("backend", "openai")
        if backend == "local_st":
            model = self._st("rerank", cfg)
            return [float(x) for x in model.predict([(query, d) for d in docs])]
        if backend == "tei":
            data = self._post(cfg, "/rerank", {"query": query, "texts": docs, "truncate": True})
            items = data
        else:  # vLLM / Infinity / Jina / Cohere-compatible
            data = self._post(cfg, "/rerank", {"model": cfg["model"], "query": query,
                                               "documents": docs})
            items = data.get("results") or data.get("data") or []
        scores = [0.0] * len(docs)
        for it in items:
            idx = it.get("index")
            sc = it.get("relevance_score", it.get("score", 0.0))
            if idx is not None and 0 <= idx < len(docs):
                scores[idx] = float(sc)
        return scores

    def _st(self, role: str, cfg: dict):
        if role not in self._local:
            try:
                from sentence_transformers import CrossEncoder, SentenceTransformer
            except ImportError as e:  # pragma: no cover
                raise LLMError("backend local_st needs `pip install pac-agent[local]`") from e
            path = cfg.get("local_path") or cfg["model"]
            self._local[role] = (SentenceTransformer(path) if role == "embed" else CrossEncoder(path))
        return self._local[role]

    def role_enabled(self, role: str) -> bool:
        try:
            v = self.s.role(role).get("enabled", True)
        except KeyError:
            return False
        return v if isinstance(v, bool) else str(v).lower() == "true"


# ---- helpers ------------------------------------------------------------------
def _helper_cmd(cfg: dict) -> list[str]:
    env = os.environ.get("TOKEN_HELPER_CMD", "").strip()
    if env:
        return shlex.split(env, posix=os.name != "nt")
    node, script = (cfg.get("token_helper_node") or "").strip(), (cfg.get("token_helper_script") or "").strip()
    return [node, script] if node and script else []


def _helper_key(cfg: dict) -> str:
    return " ".join(_helper_cmd(cfg)) or "static"


def _parse_args(a: Any) -> dict:
    if isinstance(a, dict):
        return a
    if not a:
        return {}
    try:
        v = json.loads(a)
        return v if isinstance(v, dict) else {"value": v}
    except json.JSONDecodeError:
        obj = extract_json(a)
        return obj if isinstance(obj, dict) else {"_raw": a}


def _strip_think(text: str) -> str:
    return re.sub(r"<think>.*?</think>\s*", "", text or "", flags=re.S).strip()


def extract_json(text: str) -> Any:
    if not text:
        return None
    text = _strip_think(text)
    m = re.search(r"```(?:json)?\s*(.*?)```", text, re.S)
    cands = [m.group(1)] if m else []
    cands.append(text)
    for c in cands:
        c = c.strip()
        try:
            return json.loads(c)
        except json.JSONDecodeError:
            pass
        start = c.find("{")
        if start < 0:
            continue
        depth, in_str, esc = 0, False, False
        for i in range(start, len(c)):
            ch = c[i]
            if in_str:
                if esc:
                    esc = False
                elif ch == "\\":
                    esc = True
                elif ch == '"':
                    in_str = False
            elif ch == '"':
                in_str = True
            elif ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    try:
                        return json.loads(c[start:i + 1])
                    except json.JSONDecodeError:
                        break
    return None


def _inject_prompted_tools(msgs: list[dict], tools: list[dict]) -> list[dict]:
    spec = json.dumps([t["function"] for t in tools], indent=1)
    out = []
    for m in msgs:
        if m.get("role") == "tool":
            out.append({"role": "user", "content": f"[tool result {m.get('name', '')}]\n{m['content']}"})
        elif m.get("role") == "assistant" and m.get("tool_calls"):
            calls = [{"name": c["function"]["name"], "arguments": _parse_args(c["function"]["arguments"])}
                     for c in m["tool_calls"]]
            out.append({"role": "assistant", "content": json.dumps({"tool_calls": calls})})
        else:
            out.append(m)
    if out and out[0].get("role") == "system":
        out[0] = {"role": "system", "content": out[0]["content"] + "\n\n" + _PROMPTED_TOOL_INSTR + spec}
    else:
        out.insert(0, {"role": "system", "content": _PROMPTED_TOOL_INSTR + spec})
    return out


def _parse_prompted_calls(content: str) -> list[ToolCall]:
    obj = extract_json(content)
    if not isinstance(obj, dict) or "tool_calls" not in obj:
        return []
    calls = []
    for i, c in enumerate(obj.get("tool_calls") or []):
        if isinstance(c, dict) and c.get("name"):
            calls.append(ToolCall(f"pc_{i}", c["name"], c.get("arguments") or {}))
    return calls
