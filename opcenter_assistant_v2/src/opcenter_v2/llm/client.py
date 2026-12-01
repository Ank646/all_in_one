"""
LLM Client for Opcenter Assistant V2.
Robust client for the TI LLM Gateway with token helper, retries, and structured output.
Matches the opcenter_mvp LLMGateway approach.
"""
import asyncio
import json
import logging
import os
import subprocess
import time
from typing import Any, Dict, List, Optional, Type, TypeVar

import requests
from pydantic import BaseModel

logger = logging.getLogger(__name__)

T = TypeVar("T", bound=BaseModel)


class LLMResult:
    """Result from an LLM call."""
    def __init__(
        self,
        content: str = "",
        model: str = "",
        reasoning: str = "",
        tool_calls: Optional[List[Dict[str, Any]]] = None,
        finish_reason: str = "",
        usage: Optional[Dict[str, Any]] = None,
    ):
        self.content = content
        self.model = model
        self.reasoning = reasoning
        self.tool_calls = tool_calls or []
        self.finish_reason = finish_reason
        self.usage = usage or {}


class LLMClient:
    """
    Robust LLM client for the TI LLM Gateway.
    Uses token helper for authentication, direct HTTP requests.
    Compatible with opcenter_mvp LLMGateway approach.
    """

    def __init__(self):
        self.settings = None
        self.llm_cfg = None
        self._token: Optional[str] = None
        self._token_expiry: float = 0
        self._initialized = False

    async def _ensure_initialized(self):
        """Initialize the LLM client lazily."""
        if self._initialized:
            return

        from opcenter_v2.config import load_settings
        self.settings = load_settings()
        self.llm_cfg = self.settings.llm_gateway.model_dump() if hasattr(self.settings.llm_gateway, 'model_dump') else self.settings.llm_gateway
        self._initialized = True

        if not self.llm_cfg.get("url"):
            logger.warning("LLM Gateway URL not configured - LLM features disabled")
            return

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
                "or configure llm_gateway.token_helper_node/script in settings.yaml"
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

    def _make_request(
        self,
        messages: List[Dict[str, Any]],
        max_tokens: Optional[int] = None,
        model: Optional[str] = None,
        temperature: Optional[float] = None,
        reasoning: Optional[str] = None,
        response_format: Optional[Dict] = None,
    ) -> requests.Response:
        """Make the HTTP request to the gateway."""
        # _ensure_initialized is called by the async wrapper methods

        token = self._get_valid_token()

        payload = {
            "model": model or self.llm_cfg.get("model", "nvidia/Nemotron-3.5-Super-VL[1m]"),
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

        verify = self._build_verify()
        timeout = self.llm_cfg.get("timeout", 180)

        return requests.post(
            self.llm_cfg.get("url", "https://llmgateway.itg.ti.com/v1/chat/completions"),
            headers=headers,
            json=payload,
            verify=verify,
            timeout=timeout,
        )

    async def structured_completion(
        self,
        model: str,
        messages: List[Dict[str, str]],
        response_model: Type[T],
        temperature: float = 0.0,
        max_retries: int = 2,
    ) -> Optional[T]:
        """
        Make a structured LLM completion call.
        Returns None if LLM is unavailable (caller should use fallback).
        """
        await self._ensure_initialized()

        if not self.llm_cfg.get("url"):
            return None

        for attempt in range(max_retries + 1):
            try:
                resp = await asyncio.to_thread(
                    self._make_request,
                    messages,
                    max_tokens=None,
                    model=model,
                    temperature=temperature,
                    response_format={"type": "json_object"},
                )
            except requests.Timeout:
                logger.warning(
                    "Gateway timeout #%d (attempt %d/%d)",
                    attempt + 1, attempt + 1, max_retries + 1
                )
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    await asyncio.sleep(wait)
                    continue
                return None

            # Handle HTTP errors with retry logic
            if resp.status_code in (429, 500, 502, 503, 504):
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    logger.warning("HTTP %d, retrying in %ds (attempt %d/%d)",
                                   resp.status_code, wait, attempt + 1, max_retries + 1)
                    await asyncio.sleep(wait)
                    continue

            if resp.status_code == 401:
                if attempt == 0:
                    logger.info("Got 401, refreshing token and retrying")
                    self._token = None
                    self._token_expiry = 0
                    continue
                resp.raise_for_status()

            try:
                resp.raise_for_status()
            except Exception as e:
                logger.warning(f"LLM request failed: {e}")
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    await asyncio.sleep(wait)
                    continue
                return None

            data = resp.json()
            choice = data["choices"][0]["message"]
            content = choice.get("content") or ""

            # Parse JSON and validate against response_model
            try:
                parsed = json.loads(content)
                return response_model(**parsed)
            except Exception as e:
                logger.warning(f"Failed to parse structured response: {e}")
                if attempt < max_retries:
                    # Add repair message
                    messages.append({"role": "assistant", "content": content})
                    messages.append({
                        "role": "user",
                        "content": f"Invalid JSON format. Error: {e}. Respond with valid JSON only."
                    })
                    continue
                return None

        return None

    async def text_completion(
        self,
        model: str,
        messages: List[Dict[str, str]],
        temperature: float = 0.0,
        max_tokens: Optional[int] = None,
    ) -> Optional[str]:
        """
        Make a text completion call.
        Returns None if LLM is unavailable.
        """
        await self._ensure_initialized()

        if not self.llm_cfg.get("url"):
            return None

        max_retries = self.llm_cfg.get("max_retries", 3)

        for attempt in range(max_retries + 1):
            try:
                resp = await asyncio.to_thread(
                    self._make_request,
                    messages,
                    max_tokens=max_tokens,
                    model=model,
                    temperature=temperature,
                )
            except requests.Timeout:
                logger.warning(
                    "Gateway timeout #%d (attempt %d/%d)",
                    attempt + 1, attempt + 1, max_retries + 1
                )
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    await asyncio.sleep(wait)
                    continue
                return None

            if resp.status_code in (429, 500, 502, 503, 504):
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    logger.warning("HTTP %d, retrying in %ds (attempt %d/%d)",
                                   resp.status_code, wait, attempt + 1, max_retries + 1)
                    await asyncio.sleep(wait)
                    continue

            if resp.status_code == 401:
                if attempt == 0:
                    logger.info("Got 401, refreshing token and retrying")
                    self._token = None
                    self._token_expiry = 0
                    continue
                resp.raise_for_status()

            try:
                resp.raise_for_status()
            except Exception as e:
                logger.warning(f"LLM request failed: {e}")
                if attempt < max_retries:
                    wait = min(2 ** attempt, 30)
                    await asyncio.sleep(wait)
                    continue
                return None

            data = resp.json()
            choice = data["choices"][0]["message"]
            return choice.get("content", "")

        return None

    def is_available(self) -> bool:
        """Check if LLM client is available (has config)."""
        return bool(self.llm_cfg and self.llm_cfg.get("url"))


# Global instance
_llm_client: Optional[LLMClient] = None


def get_llm_client() -> LLMClient:
    """Get global LLM client."""
    global _llm_client
    if _llm_client is None:
        _llm_client = LLMClient()
    return _llm_client