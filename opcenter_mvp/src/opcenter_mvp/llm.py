"""
LLM Gateway client with token caching, retries, and tool calling support.
"""
import asyncio
import json
import logging
import os
import subprocess
import time
from dataclasses import dataclass, field
from typing import Any, Optional

import requests

from opcenter_mvp.config import load_config

logger = logging.getLogger(__name__)


@dataclass
class LLMResult:
    """Result from an LLM call."""
    content: str = ""
    model: str = ""
    reasoning: str = ""
    tool_calls: list[dict[str, Any]] = field(default_factory=list)
    finish_reason: str = ""
    usage: dict[str, Any] = field(default_factory=dict)

    @property
    def assistant_message(self) -> dict[str, Any]:
        """Rebuild the assistant message including tool_calls for history."""
        msg = {"role": "assistant", "content": self.content}
        if self.tool_calls:
            msg["tool_calls"] = self.tool_calls
        if self.reasoning:
            # reasoning_content is only for logging, not sent back to model
            pass
        return msg


class LLMGateway:
    """Client for the TI LLM Gateway."""

    def __init__(self, config: Optional[dict] = None):
        self.config = config or load_config()
        self.llm_cfg = self.config.get("llm_gateway", {})
        self._token: Optional[str] = None
        self._token_expiry: float = 0

    def _get_token_helper_cmd(self) -> list[str]:
        """Build the token helper command from config or env."""
        env_cmd = os.environ.get("TOKEN_HELPER_CMD")
        if env_cmd:
            return env_cmd.split()

        node = self.llm_cfg.get("token_helper_node", "").strip()
        script = self.llm_cfg.get("token_helper_script", "").strip()
        if not node or not script:
            raise RuntimeError(
                "Token helper not configured. Set TOKEN_HELPER_CMD env var "
                "or configure llm_gateway.token_helper_node/script in config.yaml"
            )
        return [node, script]

    def _fetch_token(self) -> str:
        """Run the token helper to get a fresh token."""
        cmd = self._get_token_helper_cmd()
        logger.debug("Running token helper: %s", cmd[0])
        result = subprocess.run(
            cmd,
            shell=False,
            capture_output=True,
            text=True,
            check=True,
            timeout=30,
        )
        token = result.stdout.strip()
        if not token:
            raise RuntimeError(
                f"Token helper returned no token. Error: {result.stderr.strip()}"
            )
        return token

    def _get_valid_token(self) -> str:
        """Get a valid token, refreshing if needed."""
        if self._token and time.time() < self._token_expiry - 300:
            return self._token

        self._token = self._fetch_token()
        self._token_expiry = time.time() + 3600
        return self._token

    def _build_verify(self) -> bool | str:
        """Build verify parameter for requests."""
        allow_insecure = self.llm_cfg.get("allow_insecure_tls", False)
        verify_cfg = self.llm_cfg.get("verify", True)

        if allow_insecure:
            import urllib3
            urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)
            logger.debug("TLS verification disabled (allow_insecure_tls=true).")
            return False

        if isinstance(verify_cfg, str):
            verify_path = verify_cfg.strip()
            if verify_path:
                return verify_path
        elif verify_cfg is True:
            return True
        elif verify_cfg is False:
            return False

        return True

    def _prepare_tools_native(self, tools: list[dict[str, Any]]) -> list[dict[str, Any]]:
        """Convert tools to OpenAI function calling format."""
        openai_tools = []
        for tool in tools:
            openai_tools.append({
                "type": "function",
                "function": {
                    "name": tool["name"],
                    "description": tool.get("description", ""),
                    "parameters": tool.get("parameters", {"type": "object", "properties": {}}),
                }
            })
        return openai_tools

    def _prepare_tools_prompted(self, tools: list[dict[str, Any]]) -> str:
        """Build tool descriptions for prompted mode."""
        lines = ["Available tools:"]
        for tool in tools:
            params = tool.get("parameters", {"type": "object", "properties": {}})
            props = params.get("properties", {})
            param_desc = ", ".join(f"{k}: {v.get('type', 'string')}" for k, v in props.items())
            lines.append(f"  - {tool['name']}({param_desc}): {tool.get('description', '')}")
        lines.append(
            "\nTo use a tool, respond with a single JSON object:\n"
            '{"tool": "tool_name", "args": {"param": "value"}}\n'
            "To give a final answer, respond with:\n"
            '{"final": "your answer here"}'
        )
        return "\n".join(lines)

    def _parse_prompted_response(self, content: str) -> tuple[str, list[dict[str, Any]]]:
        """Parse prompted mode response. Returns (final_text, tool_calls)."""
        content = content.strip()
        if content.startswith("```"):
            parts = content.split("```")
            for part in parts:
                part = part.strip()
                if part.startswith("json"):
                    part = part[4:].strip()
                if part.startswith("{"):
                    content = part
                    break

        try:
            data = json.loads(content)
        except json.JSONDecodeError as e:
            raise ValueError(f"Invalid JSON in model response: {e}")

        if "final" in data:
            return data["final"], []
        if "tool" in data:
            tool_call = {
                "id": f"call_{int(time.time() * 1000)}",
                "type": "function",
                "function": {
                    "name": data["tool"],
                    "arguments": json.dumps(data.get("args", {})),
                },
            }
            return "", [tool_call]
        raise ValueError("Response must have 'final' or 'tool' field")

    def _make_request(
        self,
        messages: list[dict[str, Any]],
        tools: Optional[list[dict[str, Any]]] = None,
        max_tokens: Optional[int] = None,
        model: Optional[str] = None,
        temperature: Optional[float] = None,
        reasoning: Optional[str] = None,
        response_format: Optional[dict] = None,
    ) -> requests.Response:
        """Make the HTTP request to the gateway."""
        token = self._get_valid_token()

        payload = {
            "model": model or self.llm_cfg.get("model", "thinkingmachines/Inkling "),
            "messages": messages,
        }
        if max_tokens:
            payload["max_tokens"] = max_tokens
        if temperature is not None:
            payload["temperature"] = temperature
        if reasoning:
            payload["reasoning"] = {"mode": reasoning}
        if response_format:
            payload["response_format"] = response_format

        headers = {
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "x-litellm-team-id": self.llm_cfg.get("team_id", "DAP_SG_CLAUDE_CODE_ONPREM"),
        }

        tool_mode = self.llm_cfg.get("tool_mode", "native")
        if tools:
            if tool_mode == "native":
                payload["tools"] = self._prepare_tools_native(tools)
            elif tool_mode == "prompted":
                system_prompt = self._prepare_tools_prompted(tools)
                if messages and messages[0].get("role") == "system":
                    messages[0]["content"] += "\n\n" + system_prompt
                else:
                    messages.insert(0, {"role": "system", "content": system_prompt})

        verify = self._build_verify()
        timeout = self.llm_cfg.get("timeout", 180)

        return requests.post(
            self.llm_cfg.get("url", "https://llmgateway.itg.ti.com/v1/chat/completions"),
            headers=headers,
            json=payload,
            verify=verify,
            timeout=timeout,
        )

    def call_llm(
        self,
        messages: list[dict[str, Any]] | str,
        tools: Optional[list[dict[str, Any]]] = None,
        max_tokens: Optional[int] = None,
        model: Optional[str] = None,
        temperature: Optional[float] = None,
        reasoning: Optional[str] = None,
        response_format: Optional[dict] = None,
    ) -> LLMResult:
        """
        Call the LLM with retries and tool calling support.
        """
        if isinstance(messages, str):
            messages = [{"role": "user", "content": messages}]

        max_retries = self.llm_cfg.get("max_retries", 3)
        tool_mode = self.llm_cfg.get("tool_mode", "native")

        for attempt in range(max_retries + 1):
            try:
                resp = self._make_request(
                    messages, tools, max_tokens,
                    model=model, temperature=temperature,
                    reasoning=reasoning, response_format=response_format
                )
            except requests.Timeout:
                logger.warning(
                    "Gateway timeout #%d (attempt %d/%d)",
                    attempt + 1, attempt + 1, max_retries + 1
                )
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    logger.warning("Request timeout, retrying in %ds (attempt %d/%d)",
                                   wait, attempt + 1, max_retries + 1)
                    time.sleep(wait)
                    continue
                raise

            # Handle HTTP errors with retry logic
            if resp.status_code in (429, 500, 502, 503, 504):
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    logger.warning("HTTP %d, retrying in %ds (attempt %d/%d)",
                                   resp.status_code, wait, attempt + 1, max_retries + 1)
                    time.sleep(wait)
                    continue

            if resp.status_code == 401:
                if attempt == 0:
                    logger.info("Got 401, refreshing token and retrying")
                    self._token = None
                    self._token_expiry = 0
                    continue
                resp.raise_for_status()

            resp.raise_for_status()

            data = resp.json()
            choice = data["choices"][0]["message"]

            content = choice.get("content") or ""
            reasoning_content = choice.get("reasoning_content") or ""
            finish_reason = choice.get("finish_reason", "")
            usage = data.get("usage", {})

            if reasoning_content:
                logger.debug("Reasoning: %s", reasoning_content[:500])

            if not content and finish_reason == "length":
                if attempt < max_retries:
                    new_max = (max_tokens or 2048) * 2
                    logger.warning("Empty content with finish_reason=length, "
                                   "retrying with max_tokens=%d", new_max)
                    max_tokens = new_max
                    continue

            tool_calls = []
            if tools and tool_mode == "prompted":
                try:
                    final_content, tool_calls = self._parse_prompted_response(content)
                    content = final_content
                except ValueError as e:
                    if attempt < max_retries:
                        logger.warning("Failed to parse prompted response: %s, "
                                       "sending repair message", e)
                        messages.append({"role": "assistant", "content": content})
                        messages.append({
                            "role": "user",
                            "content": f"Invalid JSON format. Error: {e}. "
                                       "Respond with a single JSON object only."
                        })
                        continue
                    raise
            elif choice.get("tool_calls"):
                tool_calls = choice["tool_calls"]

            model_name = data.get("model", "") if isinstance(data, dict) else ""
            return LLMResult(
                content=content,
                model=model_name,
                reasoning=reasoning_content,
                tool_calls=tool_calls,
                finish_reason=finish_reason,
                usage=usage,
            )

        raise RuntimeError("Max retries exceeded")

    async def call_llm_async(
        self,
        messages: list[dict[str, Any]] | str,
        tools: Optional[list[dict[str, Any]]] = None,
        max_tokens: Optional[int] = None,
        model: Optional[str] = None,
        temperature: Optional[float] = None,
        reasoning: Optional[str] = None,
        response_format: Optional[dict] = None,
    ) -> LLMResult:
        """Async wrapper using asyncio.to_thread for FastAPI compatibility."""
        return await asyncio.to_thread(
            self.call_llm,
            messages, tools, max_tokens,
            model, temperature, reasoning, response_format
        )

    def reset_circuit_breaker(self):
        """No-op kept for backward compatibility."""
        pass


# Module-level convenience function
_gateway: Optional[LLMGateway] = None


def get_gateway(config: Optional[dict] = None) -> LLMGateway:
    """Get or create the global gateway instance."""
    global _gateway
    if _gateway is None or config is not None:
        _gateway = LLMGateway(config)
    return _gateway


def call_llm(
    messages: list[dict[str, Any]] | str,
    tools: Optional[list[dict[str, Any]]] = None,
    max_tokens: Optional[int] = None,
    model: Optional[str] = None,
    temperature: Optional[float] = None,
    reasoning: Optional[str] = None,
    response_format: Optional[dict] = None,
) -> LLMResult:
    """Convenience function to call the LLM."""
    return get_gateway().call_llm(
        messages, tools, max_tokens,
        model=model, temperature=temperature,
        reasoning=reasoning, response_format=response_format
    )


async def call_llm_async(
    messages: list[dict[str, Any]] | str,
    tools: Optional[list[dict[str, Any]]] = None,
    max_tokens: Optional[int] = None,
    model: Optional[str] = None,
    temperature: Optional[float] = None,
    reasoning: Optional[str] = None,
    response_format: Optional[dict] = None,
) -> LLMResult:
    """Async convenience function."""
    return await get_gateway().call_llm_async(
        messages, tools, max_tokens,
        model, temperature, reasoning, response_format
    )
