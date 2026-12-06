"""Persistent MCP stdio client with a sync facade and parallel tool execution.

One server process / session is kept alive for the whole CLI session (no per-request
spawn). Calls are dispatched onto a background asyncio loop so the agent can run
several tool calls concurrently.
"""
from __future__ import annotations

import asyncio
import json
import logging
import os
import threading
import time
from concurrent.futures import Future
from dataclasses import dataclass
from typing import Any, Optional

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

from .config import MCPConfig

log = logging.getLogger(__name__)


@dataclass
class ToolSpec:
    name: str
    description: str
    parameters: dict


@dataclass
class ToolResult:
    name: str
    ok: bool
    text: str
    data: Any
    latency_ms: float
    cached: bool = False


class MCPClient:
    def __init__(self, cfg: MCPConfig):
        self.cfg = cfg
        self._loop = asyncio.new_event_loop()
        self._thread = threading.Thread(target=self._loop.run_forever, daemon=True, name="mcp-loop")
        self._session: Optional[ClientSession] = None
        self._ready = threading.Event()
        self._stop: Optional[asyncio.Event] = None
        self._err: Optional[BaseException] = None
        self.tools: dict[str, ToolSpec] = {}

    # ------------------------------------------------------------ lifecycle
    def start(self) -> "MCPClient":
        self._thread.start()
        asyncio.run_coroutine_threadsafe(self._run(), self._loop)
        if not self._ready.wait(timeout=60):
            raise RuntimeError("MCP server did not start within 60s")
        if self._err:
            raise RuntimeError(f"MCP server failed to start: {self._err}") from self._err
        return self

    async def _run(self):
        env = {**os.environ, **(self.cfg.env or {})}
        params = StdioServerParameters(command=self.cfg.command, args=list(self.cfg.args),
                                       cwd=self.cfg.cwd or None, env=env)
        self._stop = asyncio.Event()
        try:
            errlog = open(os.devnull, "w")
            async with stdio_client(params, errlog=errlog) as (r, w):
                async with ClientSession(r, w) as s:
                    await s.initialize()
                    for t in (await s.list_tools()).tools:
                        self.tools[t.name] = ToolSpec(t.name, t.description or "", t.inputSchema or {})
                    self._session = s
                    self._ready.set()
                    await self._stop.wait()
        except BaseException as e:  # noqa: BLE001
            self._err = e
            self._ready.set()

    def close(self):
        if self._stop:
            self._loop.call_soon_threadsafe(self._stop.set)
        time.sleep(0.2)
        self._loop.call_soon_threadsafe(self._loop.stop)

    # ------------------------------------------------------------ calls
    async def _call(self, name: str, args: dict, timeout: float) -> ToolResult:
        t0 = time.time()
        try:
            r = await asyncio.wait_for(self._session.call_tool(name, args), timeout=timeout)
            text = "\n".join(getattr(c, "text", "") for c in r.content)
            ok = not r.isError
        except asyncio.TimeoutError:
            text, ok = f"Tool '{name}' timed out after {timeout}s", False
        except Exception as e:  # noqa: BLE001
            text, ok = f"Tool '{name}' failed: {e}", False
        data = None
        if ok:
            try:
                data = json.loads(text) if text else None
            except (json.JSONDecodeError, TypeError):
                data = text
            if isinstance(text, str) and text.startswith("Error executing tool"):
                ok = False
        return ToolResult(name, ok, text, data, (time.time() - t0) * 1000)

    def call(self, name: str, args: dict, timeout: Optional[float] = None) -> ToolResult:
        fut = asyncio.run_coroutine_threadsafe(self._call(name, args, timeout or self.cfg.tool_timeout_s), self._loop)
        return fut.result()

    def call_many(self, calls: list[tuple[str, dict]], timeout: Optional[float] = None) -> list[ToolResult]:
        async def gather():
            return await asyncio.gather(*(self._call(n, a, timeout or self.cfg.tool_timeout_s) for n, a in calls))
        fut: Future = asyncio.run_coroutine_threadsafe(gather(), self._loop)
        return fut.result()

    def wait_job(self, job_id: str) -> ToolResult:
        """Poll an async MCP job (designer imports etc.) to completion and return its result."""
        deadline = time.time() + self.cfg.job_timeout_s
        delay = 0.3
        while time.time() < deadline:
            st = self.call("get_job_status", {"job_id": job_id})
            status = (st.data or {}).get("status") if isinstance(st.data, dict) else None
            if status in ("completed", "failed", "cancelled") or not st.ok:
                break
            time.sleep(delay)
            delay = min(delay * 1.5, 3)
        return self.call("get_job_result", {"job_id": job_id})
