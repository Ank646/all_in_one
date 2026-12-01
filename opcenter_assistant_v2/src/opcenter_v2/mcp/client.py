"""
MCP Client for Opcenter Assistant V2.
Async-first client with connection pooling, circuit breaker, caching, and retry logic.
"""
import asyncio
import json
import logging
import time
from contextlib import asynccontextmanager
from dataclasses import dataclass, field
from datetime import datetime, timedelta
from typing import Any, Dict, List, Optional, Set
from collections import OrderedDict

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

from opcenter_v2.config import load_settings
from opcenter_v2.mcp.registry import get_tool_registry, RegisteredTool, ToolMetadata, ToolSideEffect

logger = logging.getLogger(__name__)


@dataclass
class CircuitBreakerState:
    """Circuit breaker state for a tool."""
    failures: int = 0
    last_failure: Optional[datetime] = None
    state: str = "closed"  # closed, open, half-open
    failure_threshold: int = 5
    recovery_timeout: float = 30.0  # seconds

    def record_failure(self):
        self.failures += 1
        self.last_failure = datetime.now()
        if self.failures >= self.failure_threshold:
            self.state = "open"
            logger.warning(f"Circuit breaker OPEN for tool")

    def record_success(self):
        self.failures = 0
        self.state = "closed"

    def can_execute(self) -> bool:
        if self.state == "closed":
            return True
        if self.state == "open":
            if self.last_failure and (datetime.now() - self.last_failure).total_seconds() > self.recovery_timeout:
                self.state = "half-open"
                return True
            return False
        if self.state == "half-open":
            return True
        return False


@dataclass
class CacheEntry:
    """Cache entry with TTL."""
    value: Any
    expires_at: datetime
    tool_name: str
    params_hash: str


class RequestCache:
    """In-memory request-scoped cache with TTL and LRU eviction."""

    def __init__(self, max_entries: int = 1000, default_ttl: int = 300):
        self._cache: OrderedDict[str, CacheEntry] = OrderedDict()
        self.max_entries = max_entries
        self.default_ttl = default_ttl
        self.hits = 0
        self.misses = 0

    def _make_key(self, tool_name: str, params: Dict[str, Any]) -> str:
        """Create a deterministic cache key."""
        import hashlib
        params_str = json.dumps(params, sort_keys=True, default=str)
        hash_suffix = hashlib.md5(params_str.encode()).hexdigest()[:16]
        return f"{tool_name}:{hash_suffix}"

    def get(self, tool_name: str, params: Dict[str, Any]) -> Optional[Any]:
        """Get cached value if exists and not expired."""
        key = self._make_key(tool_name, params)
        if key not in self._cache:
            self.misses += 1
            return None

        entry = self._cache[key]
        if datetime.now() > entry.expires_at:
            del self._cache[key]
            self.misses += 1
            return None

        # Move to end (LRU)
        self._cache.move_to_end(key)
        self.hits += 1
        return entry.value

    def set(self, tool_name: str, params: Dict[str, Any], value: Any, ttl: Optional[int] = None):
        """Set cache value with TTL."""
        if len(self._cache) >= self.max_entries:
            # Evict oldest
            self._cache.popitem(last=False)

        key = self._make_key(tool_name, params)
        ttl = ttl or self.default_ttl
        self._cache[key] = CacheEntry(
            value=value,
            expires_at=datetime.now() + timedelta(seconds=ttl),
            tool_name=tool_name,
            params_hash=key.split(":")[1]
        )

    def invalidate(self, tool_name: str, params: Optional[Dict[str, Any]] = None):
        """Invalidate cache entries for a tool."""
        if params:
            key = self._make_key(tool_name, params)
            self._cache.pop(key, None)
        else:
            # Invalidate all entries for this tool
            keys_to_remove = [k for k in self._cache.keys() if k.startswith(f"{tool_name}:")]
            for k in keys_to_remove:
                del self._cache[k]

    def clear(self):
        """Clear all cache entries."""
        self._cache.clear()
        self.hits = 0
        self.misses = 0

    @property
    def hit_rate(self) -> float:
        total = self.hits + self.misses
        return self.hits / total if total > 0 else 0.0

    def stats(self) -> Dict[str, Any]:
        return {
            "size": len(self._cache),
            "max_entries": self.max_entries,
            "hits": self.hits,
            "misses": self.misses,
            "hit_rate": self.hit_rate
        }


class ToolCallMetrics:
    """Metrics for a single tool call."""
    def __init__(self, tool_name: str):
        self.tool_name = tool_name
        self.start_time: Optional[float] = None
        self.end_time: Optional[float] = None
        self.latency_ms: float = 0
        self.cache_hit: bool = False
        self.success: bool = False
        self.error: Optional[str] = None
        self.output_tokens: int = 0

    def start(self):
        self.start_time = time.monotonic()

    def finish(self, success: bool, error: Optional[str] = None, cache_hit: bool = False, output_tokens: int = 0):
        self.end_time = time.monotonic()
        self.latency_ms = (self.end_time - self.start_time) * 1000
        self.success = success
        self.error = error
        self.cache_hit = cache_hit
        self.output_tokens = output_tokens


class BudgetTracker:
    """Tracks budget consumption during execution."""

    def __init__(self, budget_name: str = "standard_query"):
        settings = load_settings()
        budget = settings.budgets.__dict__[budget_name]
        self.max_latency_ms = budget.max_latency_ms
        self.max_mcp_calls = budget.max_mcp_calls
        self.max_llm_calls = budget.max_llm_calls
        self.max_tokens = budget.max_tokens

        self.mcp_calls = 0
        self.llm_calls = 0
        self.total_latency_ms = 0
        self.total_tokens = 0
        self.start_time = time.monotonic()

    def record_mcp_call(self, latency_ms: float, tokens: int = 0):
        self.mcp_calls += 1
        self.total_latency_ms += latency_ms
        self.total_tokens += tokens

    def record_llm_call(self, tokens: int = 0):
        self.llm_calls += 1
        self.total_tokens += tokens

    def check_budget(self) -> Dict[str, Any]:
        """Check if budget is exceeded. Returns status dict."""
        elapsed_ms = (time.monotonic() - self.start_time) * 1000

        return {
            "ok": (
                self.mcp_calls <= self.max_mcp_calls and
                self.llm_calls <= self.max_llm_calls and
                self.total_tokens <= self.max_tokens and
                elapsed_ms <= self.max_latency_ms
            ),
            "mcp_calls": {"used": self.mcp_calls, "limit": self.max_mcp_calls},
            "llm_calls": {"used": self.llm_calls, "limit": self.max_llm_calls},
            "tokens": {"used": self.total_tokens, "limit": self.max_tokens},
            "latency_ms": {"used": elapsed_ms, "limit": self.max_latency_ms},
        }

    def get_summary(self) -> Dict[str, Any]:
        return {
            "mcp_calls": self.mcp_calls,
            "llm_calls": self.llm_calls,
            "total_tokens": self.total_tokens,
            "total_latency_ms": (time.monotonic() - self.start_time) * 1000,
        }


class MCPClient:
    """
    Async MCP client with:
    - Connection management
    - Tool execution with validation
    - Circuit breaker per tool
    - Request caching
    - Budget tracking
    - Metrics collection
    """

    def __init__(self):
        self.settings = load_settings()
        self.registry = get_tool_registry()
        self._session: Optional[ClientSession] = None
        self._stdio_context = None
        self._running = False
        self._circuit_breakers: Dict[str, CircuitBreakerState] = {}
        self._cache = RequestCache(
            max_entries=self.settings.execution.cache_max_entries,
            default_ttl=self.settings.execution.cache_ttl_seconds
        )
        self._metrics: List[ToolCallMetrics] = []

    async def start(self) -> None:
        """Start MCP server connection."""
        if self._running and self._session is not None:
            return

        mcp_cfg = self.settings.mcp_server

        command = mcp_cfg.command
        args = mcp_cfg.args
        cwd = mcp_cfg.cwd
        env = mcp_cfg.env

        import os
        from pathlib import Path

        full_env = os.environ.copy()
        full_env.update(env)

        if cwd:
            cwd_path = Path(cwd)
            if not cwd_path.is_absolute():
                cwd_path = Path(__file__).parent.parent.parent.parent / cwd
        else:
            cwd_path = None

        if "PYTHONPATH" in full_env:
            pypath = Path(full_env["PYTHONPATH"])
            if not pypath.is_absolute() and cwd_path:
                full_env["PYTHONPATH"] = str(cwd_path / pypath)

        logger.info(f"Starting MCP server: {command} {' '.join(args)}")

        sqlite_path = mcp_cfg.sqlite_path
        if sqlite_path:
            exists = Path(sqlite_path).exists()
            logger.info(f"SQLite path: {sqlite_path} (exists={exists})")
        else:
            logger.warning("No sqlite_path configured")

        server_params = StdioServerParameters(
            command=command,
            args=args,
            cwd=str(cwd_path) if cwd_path else None,
            env=full_env,
        )

        self._stdio_context = stdio_client(server_params)
        self._read_stream, self._write_stream = await self._stdio_context.__aenter__()

        self._session = ClientSession(self._read_stream, self._write_stream)
        await self._session.__aenter__()
        await self._session.initialize()

        # Register tool executors
        await self._register_tool_executors()

        self._running = True
        logger.info("MCP client started successfully")

    async def _register_tool_executors(self):
        """Register async executors for all tools in the registry."""
        if not self._session:
            return

        for tool_name in self.registry.list_all():
            # Create executor closure
            async def make_executor(name: str):
                async def executor(validated_input: Any) -> Dict[str, Any]:
                    return await self._call_tool_raw(name, validated_input.model_dump())
                return executor

            executor = await make_executor(tool_name)
            self.registry.set_executor(tool_name, executor)

    async def _call_tool_raw(self, name: str, args: Dict[str, Any]) -> Dict[str, Any]:
        """Raw tool call without validation/caching (internal)."""
        if not self._session:
            raise RuntimeError("MCP session not initialized")

        tool_timeout = self.settings.mcp_server.tool_timeout

        try:
            result = await asyncio.wait_for(
                self._session.call_tool(name, args, read_timeout_seconds=tool_timeout),
                timeout=tool_timeout + 5
            )

            # Extract data from result
            data = None
            if result.content:
                for block in result.content:
                    if block.type == "text":
                        data = block.text
                        break
                    elif block.type == "json":
                        data = block.json
                        break

            # Try to parse JSON if it's a string
            if isinstance(data, str):
                try:
                    data = json.loads(data)
                except json.JSONDecodeError:
                    pass  # Keep as string

            return {"data": data, "raw": result}

        except asyncio.TimeoutError:
            raise RuntimeError(f"Tool {name} timed out after {tool_timeout}s")
        except Exception as e:
            raise RuntimeError(f"Tool {name} failed: {e}")

    async def execute_tool(
        self,
        name: str,
        args: Dict[str, Any],
        budget: Optional[BudgetTracker] = None,
        use_cache: bool = True,
        dry_run: bool = False
    ) -> Dict[str, Any]:
        """
        Execute a tool with full validation, caching, circuit breaker, and metrics.
        Returns the validated output model as dict.
        """
        # Get tool metadata
        metadata = self.registry.get_metadata(name)

        # Check circuit breaker
        breaker = self._circuit_breakers.setdefault(name, CircuitBreakerState())
        if not breaker.can_execute():
            raise RuntimeError(f"Circuit breaker OPEN for tool {name}")

        # Check budget
        if budget:
            budget_status = budget.check_budget()
            if not budget_status["ok"]:
                raise RuntimeError(f"Budget exceeded: {budget_status}")

        # Validate input
        try:
            validated_input = self.registry.validate_tool_args(name, args)
        except Exception as e:
            raise ValueError(f"Invalid arguments for {name}: {e}")

        # Check cache (only for read-only, cacheable tools)
        cache_key_args = validated_input.model_dump()
        if use_cache and metadata.cacheable and metadata.side_effect == ToolSideEffect.READ:
            cached = self._cache.get(name, cache_key_args)
            if cached is not None:
                logger.debug(f"Cache hit for {name}")
                metrics = ToolCallMetrics(name)
                metrics.start()
                metrics.finish(success=True, cache_hit=True)
                self._metrics.append(metrics)
                if budget:
                    budget.record_mcp_call(0, 0)
                return cached

        # Execute
        metrics = ToolCallMetrics(name)
        metrics.start()

        try:
            # Dry run for write tools
            if dry_run and metadata.dry_run_supported:
                if "dry_run" not in cache_key_args:
                    cache_key_args["dry_run"] = True
                    validated_input = self.registry.validate_tool_args(name, cache_key_args)

            result = await self._call_tool_raw(name, validated_input.model_dump())

            # Validate output
            validated_output = self.registry.validate_tool_result(name, result["data"])

            # Record success
            breaker.record_success()
            output_tokens = len(json.dumps(validated_output.model_dump(), default=str)) // 4
            metrics.finish(success=True, output_tokens=output_tokens)

            # Cache if appropriate
            if use_cache and metadata.cacheable and metadata.side_effect == ToolSideEffect.READ:
                self._cache.set(name, cache_key_args, validated_output.model_dump())

        except Exception as e:
            breaker.record_failure()
            metrics.finish(success=False, error=str(e))
            raise

        finally:
            self._metrics.append(metrics)
            if budget:
                budget.record_mcp_call(metrics.latency_ms, metrics.output_tokens)

        return validated_output.model_dump()

    async def execute_tools_parallel(
        self,
        tool_calls: List[Dict[str, Any]],  # [{"name": ..., "args": ..., "dry_run": ...}]
        budget: Optional[BudgetTracker] = None,
        max_parallel: int = 10
    ) -> List[Dict[str, Any]]:
        """Execute multiple tools in parallel with semaphore."""
        semaphore = asyncio.Semaphore(max_parallel)

        async def execute_one(call: Dict[str, Any]) -> Dict[str, Any]:
            async with semaphore:
                return await self.execute_tool(
                    call["name"],
                    call["args"],
                    budget=budget,
                    use_cache=call.get("use_cache", True),
                    dry_run=call.get("dry_run", False)
                )

        return await asyncio.gather(*[execute_one(call) for call in tool_calls])

    def get_circuit_breaker_status(self) -> Dict[str, Dict[str, Any]]:
        """Get circuit breaker status for all tools."""
        return {
            name: {
                "state": cb.state,
                "failures": cb.failures,
                "last_failure": cb.last_failure.isoformat() if cb.last_failure else None
            }
            for name, cb in self._circuit_breakers.items()
        }

    def get_cache_stats(self) -> Dict[str, Any]:
        return self._cache.stats()

    def get_metrics_summary(self) -> Dict[str, Any]:
        if not self._metrics:
            return {"total_calls": 0}

        successful = [m for m in self._metrics if m.success]
        failed = [m for m in self._metrics if not m.success]
        cache_hits = [m for m in self._metrics if m.cache_hit]

        return {
            "total_calls": len(self._metrics),
            "successful": len(successful),
            "failed": len(failed),
            "cache_hits": len(cache_hits),
            "cache_hit_rate": len(cache_hits) / len(self._metrics) if self._metrics else 0,
            "avg_latency_ms": sum(m.latency_ms for m in successful) / len(successful) if successful else 0,
            "total_latency_ms": sum(m.latency_ms for m in self._metrics),
        }

    def clear_cache(self):
        self._cache.clear()

    def invalidate_cache(self, tool_name: str, params: Optional[Dict[str, Any]] = None):
        self._cache.invalidate(tool_name, params)

    async def health_check(self) -> bool:
        if not self._running or self._session is None:
            return False
        try:
            await self._session.list_tools()
            return True
        except Exception as e:
            logger.warning(f"MCP health check failed: {e}")
            return False

    async def stop(self) -> None:
        """Stop the MCP session."""
        if self._session:
            try:
                await self._session.__aexit__(None, None, None)
            except Exception:
                pass
            self._session = None

        if self._stdio_context:
            try:
                await self._stdio_context.__aexit__(None, None, None)
            except Exception:
                pass

        self._running = False
        logger.info("MCP client stopped")

    async def __aenter__(self):
        await self.start()
        return self

    async def __aexit__(self, exc_type, exc_val, exc_tb):
        await self.stop()


# Sync wrapper for backward compatibility
class SyncMCPClient:
    """Synchronous wrapper for MCP client."""

    def __init__(self):
        self._client: Optional[MCPClient] = None
        self._loop: Optional[asyncio.AbstractEventLoop] = None

    def _get_loop(self) -> asyncio.AbstractEventLoop:
        if self._loop is None or self._loop.is_closed():
            self._loop = asyncio.new_event_loop()
        return self._loop

    def _run_async(self, coro):
        loop = self._get_loop()
        return loop.run_until_complete(coro)

    def start(self):
        self._client = MCPClient()
        self._run_async(self._client.start())

    def execute_tool(self, name: str, args: Dict[str, Any], budget: Optional[BudgetTracker] = None, **kwargs) -> Dict[str, Any]:
        return self._run_async(self._client.execute_tool(name, args, budget, **kwargs))

    def execute_tools_parallel(self, tool_calls: List[Dict[str, Any]], budget: Optional[BudgetTracker] = None, **kwargs) -> List[Dict[str, Any]]:
        return self._run_async(self._client.execute_tools_parallel(tool_calls, budget, **kwargs))

    def health_check(self) -> bool:
        return self._run_async(self._client.health_check())

    def stop(self):
        if self._client:
            self._run_async(self._client.stop())

    def __enter__(self):
        self.start()
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.stop()


# Global client instance
_client: Optional[MCPClient] = None


async def get_async_client() -> MCPClient:
    """Get or create the global async MCP client."""
    global _client
    if _client is None:
        _client = MCPClient()
        await _client.start()
    return _client


def get_sync_client() -> SyncMCPClient:
    """Get a synchronous MCP client."""
    return SyncMCPClient()