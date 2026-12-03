"""
Telemetry & Tracing Module for Opcenter Assistant.
Provides per-request tracing with request ID, node timings, LLM calls, tool calls,
token usage, cache hits/misses, and truncation info.
"""
import json
import logging
import os
import time
import uuid
from contextlib import contextmanager
from dataclasses import dataclass, field, asdict
from datetime import datetime
from typing import Any, Dict, List, Optional, Union
from pathlib import Path

logger = logging.getLogger(__name__)


@dataclass
class TraceEvent:
    """Individual trace event within a request."""
    timestamp: float
    event_type: str  # "node_start", "node_end", "llm_call", "tool_call", "cache_hit", "cache_miss", "error", "retry"
    node_name: str
    request_id: str
    data: Dict[str, Any] = field(default_factory=dict)
    duration_ms: Optional[float] = None


@dataclass
class LLMCallTrace:
    """Details of an LLM call."""
    request_id: str
    node_name: str
    model: str
    prompt_tokens: int = 0
    completion_tokens: int = 0
    total_tokens: int = 0
    temperature: float = 0.0
    reasoning: str = "off"
    max_tokens: int = 0
    latency_ms: float = 0.0
    success: bool = True
    error: str = ""
    cached: bool = False


@dataclass
class ToolCallTrace:
    """Details of an MCP tool call."""
    request_id: str
    node_name: str
    tool_name: str
    args: Dict[str, Any]
    ok: bool = True
    error: str = ""
    latency_ms: float = 0.0
    result_size_chars: int = 0
    truncated: bool = False
    from_cache: bool = False


@dataclass
class NodeTrace:
    """Aggregated trace for a node execution."""
    node_name: str
    request_id: str
    start_time: float
    end_time: Optional[float] = None
    duration_ms: float = 0.0
    llm_calls: List[LLMCallTrace] = field(default_factory=list)
    tool_calls: List[ToolCallTrace] = field(default_factory=list)
    cache_hits: int = 0
    cache_misses: int = 0
    errors: List[str] = field(default_factory=list)
    retries: int = 0
    input_summary: str = ""
    output_summary: str = ""


@dataclass
class RequestTrace:
    """Complete trace for a single request."""
    request_id: str
    question: str
    intent: str = ""
    start_time: float = field(default_factory=time.time)
    end_time: Optional[float] = None
    total_duration_ms: float = 0.0
    nodes: List[NodeTrace] = field(default_factory=list)
    total_llm_calls: int = 0
    total_tool_calls: int = 0
    total_prompt_tokens: int = 0
    total_completion_tokens: int = 0
    total_tokens: int = 0
    final_intent: str = ""
    final_confidence: float = 0.0
    validation_passed: bool = False
    validation_errors: List[str] = field(default_factory=list)
    stages_executed: List[str] = field(default_factory=list)
    generated_sql: str = ""
    query_executed: bool = False
    query_success: bool = False
    truncation_events: List[str] = field(default_factory=list)

    def to_dict(self) -> Dict[str, Any]:
        """Convert to dictionary for JSON serialization."""
        return asdict(self)


class Tracer:
    """Central tracing coordinator."""

    def __init__(self, output_dir: str = "traces", enabled: bool = True):
        self.enabled = enabled
        self.output_dir = Path(output_dir)
        try:
            self.output_dir.mkdir(parents=True, exist_ok=True)
        except Exception as e:
            logger.warning(f"Failed to create trace directory {output_dir}: {e}. Disabling file output.")
            self.enabled = False
        self._current_trace: Optional[RequestTrace] = None
        self._node_stack: List[NodeTrace] = []
        self._event_buffer: List[TraceEvent] = []

    def start_request(self, question: str, intent: str = "") -> str:
        """Start tracing a new request. Returns request_id."""
        if not self.enabled:
            return "disabled"

        request_id = f"req_{uuid.uuid4().hex[:12]}"
        self._current_trace = RequestTrace(
            request_id=request_id,
            question=question,
            intent=intent,
        )
        self._node_stack = []
        self._event_buffer = []
        logger.info(f"[{request_id}] Started trace for: {question[:100]}")
        return request_id

    def end_request(self) -> Optional[RequestTrace]:
        """End the current request trace and save to file."""
        if not self.enabled or self._current_trace is None:
            return None

        trace = self._current_trace
        trace.end_time = time.time()
        trace.total_duration_ms = (trace.end_time - trace.start_time) * 1000

        # Aggregate totals from nodes
        for node in trace.nodes:
            trace.total_llm_calls += len(node.llm_calls)
            trace.total_tool_calls += len(node.tool_calls)
            for llm in node.llm_calls:
                trace.total_prompt_tokens += llm.prompt_tokens
                trace.total_completion_tokens += llm.completion_tokens
                trace.total_tokens += llm.total_tokens

        # Save to file if enabled
        if self.enabled:
            try:
                output_file = self.output_dir / f"{trace.request_id}.json"
                with open(output_file, 'w') as f:
                    json.dump(trace.to_dict(), f, indent=2)

                logger.info(f"[{trace.request_id}] Trace saved to {output_file} "
                            f"(duration={trace.total_duration_ms:.0f}ms, "
                            f"llm_calls={trace.total_llm_calls}, "
                            f"tool_calls={trace.total_tool_calls}, "
                            f"tokens={trace.total_tokens})")
            except Exception as e:
                logger.warning(f"Failed to save trace to file: {e}")

        self._current_trace = None
        return trace

    def _get_current_trace(self) -> Optional[RequestTrace]:
        return self._current_trace

    def _get_current_node(self) -> Optional[NodeTrace]:
        return self._node_stack[-1] if self._node_stack else None

    @contextmanager
    def trace_node(self, node_name: str, input_summary: str = ""):
        """Context manager for tracing a node execution."""
        if not self.enabled or self._current_trace is None:
            yield None
            return

        node_trace = NodeTrace(
            node_name=node_name,
            request_id=self._current_trace.request_id,
            start_time=time.time(),
            input_summary=input_summary[:500] if input_summary else "",
        )
        self._node_stack.append(node_trace)
        self._current_trace.nodes.append(node_trace)

        self._emit_event("node_start", node_name, {"input_summary": input_summary[:200]})

        try:
            yield node_trace
        except Exception as e:
            node_trace.errors.append(str(e))
            self._emit_event("error", node_name, {"error": str(e)})
            raise
        finally:
            node_trace.end_time = time.time()
            node_trace.duration_ms = (node_trace.end_time - node_trace.start_time) * 1000
            self._node_stack.pop()
            self._emit_event("node_end", node_name, {
                "duration_ms": node_trace.duration_ms,
                "llm_calls": len(node_trace.llm_calls),
                "tool_calls": len(node_trace.tool_calls),
            })

    def record_llm_call(self, node_name: str, model: str, prompt_tokens: int = 0,
                        completion_tokens: int = 0, total_tokens: int = 0,
                        temperature: float = 0.0, reasoning: str = "off",
                        max_tokens: int = 0, latency_ms: float = 0.0,
                        success: bool = True, error: str = "", cached: bool = False):
        """Record an LLM call."""
        if not self.enabled or self._current_trace is None:
            return

        llm_trace = LLMCallTrace(
            request_id=self._current_trace.request_id,
            node_name=node_name,
            model=model,
            prompt_tokens=prompt_tokens,
            completion_tokens=completion_tokens,
            total_tokens=total_tokens,
            temperature=temperature,
            reasoning=reasoning,
            max_tokens=max_tokens,
            latency_ms=latency_ms,
            success=success,
            error=error,
            cached=cached,
        )

        node = self._get_current_node()
        if node:
            node.llm_calls.append(llm_trace)

        self._emit_event("llm_call", node_name, {
            "model": model,
            "tokens": total_tokens,
            "latency_ms": latency_ms,
            "cached": cached,
            "success": success,
        })

    def record_tool_call(self, node_name: str, tool_name: str, args: Dict[str, Any],
                         ok: bool = True, error: str = "", latency_ms: float = 0.0,
                         result_size_chars: int = 0, truncated: bool = False,
                         from_cache: bool = False):
        """Record an MCP tool call."""
        if not self.enabled or self._current_trace is None:
            return

        tool_trace = ToolCallTrace(
            request_id=self._current_trace.request_id,
            node_name=node_name,
            tool_name=tool_name,
            args=args,
            ok=ok,
            error=error,
            latency_ms=latency_ms,
            result_size_chars=result_size_chars,
            truncated=truncated,
            from_cache=from_cache,
        )

        node = self._get_current_node()
        if node:
            node.tool_calls.append(tool_trace)

        self._emit_event("tool_call", node_name, {
            "tool": tool_name,
            "ok": ok,
            "latency_ms": latency_ms,
            "result_size": result_size_chars,
            "truncated": truncated,
            "cached": from_cache,
        })

    def record_cache_hit(self, node_name: str, cache_key: str):
        """Record a cache hit."""
        if not self.enabled or self._current_trace is None:
            return

        node = self._get_current_node()
        if node:
            node.cache_hits += 1

        self._emit_event("cache_hit", node_name, {"key": cache_key})

    def record_cache_miss(self, node_name: str, cache_key: str):
        """Record a cache miss."""
        if not self.enabled or self._current_trace is None:
            return

        node = self._get_current_node()
        if node:
            node.cache_misses += 1

        self._emit_event("cache_miss", node_name, {"key": cache_key})

    def record_retry(self, node_name: str, attempt: int, reason: str):
        """Record a retry attempt."""
        if not self.enabled or self._current_trace is None:
            return

        node = self._get_current_node()
        if node:
            node.retries += 1

        self._emit_event("retry", node_name, {"attempt": attempt, "reason": reason})

    def record_truncation(self, node_name: str, tool_name: str, original_size: int, truncated_size: int):
        """Record output truncation."""
        if not self.enabled or self._current_trace is None:
            return

        self._current_trace.truncation_events.append(
            f"{node_name}:{tool_name} truncated {original_size} -> {truncated_size} chars"
        )

        self._emit_event("truncation", node_name, {
            "tool": tool_name,
            "original_size": original_size,
            "truncated_size": truncated_size,
        })

    def set_output_summary(self, summary: str):
        """Set output summary for current node."""
        if not self.enabled or self._current_trace is None:
            return

        node = self._get_current_node()
        if node:
            node.output_summary = summary[:500]

    def set_final_result(self, intent: str, confidence: float, validation_passed: bool,
                         validation_errors: List[str], stages: List[str],
                         generated_sql: str = "", query_executed: bool = False,
                         query_success: bool = False):
        """Set final request result."""
        if not self.enabled or self._current_trace is None:
            return

        self._current_trace.final_intent = intent
        self._current_trace.final_confidence = confidence
        self._current_trace.validation_passed = validation_passed
        self._current_trace.validation_errors = validation_errors
        self._current_trace.stages_executed = stages
        self._current_trace.generated_sql = generated_sql
        self._current_trace.query_executed = query_executed
        self._current_trace.query_success = query_success

    def _emit_event(self, event_type: str, node_name: str, data: Dict[str, Any]):
        """Emit a trace event to buffer."""
        if not self.enabled:
            return

        event = TraceEvent(
            timestamp=time.time(),
            event_type=event_type,
            node_name=node_name,
            request_id=self._current_trace.request_id if self._current_trace else "unknown",
            data=data,
        )
        self._event_buffer.append(event)


# Global tracer instance
_tracer: Optional[Tracer] = None


def get_tracer() -> Tracer:
    """Get or create the global tracer."""
    global _tracer
    if _tracer is None:
        enabled = os.getenv("OP_CENTER_TRACING", "true").lower() != "false"
        output_dir = os.getenv("OP_CENTER_TRACE_DIR", "traces")
        _tracer = Tracer(output_dir=output_dir, enabled=enabled)
    return _tracer


def init_tracer(output_dir: str = "traces", enabled: bool = True) -> Tracer:
    """Initialize the global tracer with specific settings."""
    global _tracer
    _tracer = Tracer(output_dir=output_dir, enabled=enabled)
    return _tracer


# Convenience decorators and context managers
def trace_node(node_name: str, input_summary: str = ""):
    """Decorator to trace a node function."""
    def decorator(func):
        def wrapper(*args, **kwargs):
            tracer = get_tracer()
            with tracer.trace_node(node_name, input_summary) as node_trace:
                result = func(*args, **kwargs)
                if node_trace:
                    tracer.set_output_summary(str(result)[:500])
                return result
        return wrapper
    return decorator


# Integration helpers for existing code
def trace_llm_call(node_name: str, model: str, usage: Any, latency_ms: float,
                   temperature: float = 0.0, reasoning: str = "off",
                   max_tokens: int = 0, success: bool = True, error: str = "",
                   cached: bool = False):
    """Trace an LLM call from usage data."""
    tracer = get_tracer()

    # Extract token counts from various possible formats
    prompt_tokens = 0
    completion_tokens = 0
    total_tokens = 0

    if usage:
        if hasattr(usage, 'prompt_tokens'):
            prompt_tokens = usage.prompt_tokens
        if hasattr(usage, 'completion_tokens'):
            completion_tokens = usage.completion_tokens
        if hasattr(usage, 'total_tokens'):
            total_tokens = usage.total_tokens
        elif hasattr(usage, 'input_tokens'):
            prompt_tokens = usage.input_tokens
        elif hasattr(usage, 'output_tokens'):
            completion_tokens = usage.output_tokens
        elif isinstance(usage, dict):
            prompt_tokens = usage.get('prompt_tokens', usage.get('input_tokens', 0))
            completion_tokens = usage.get('completion_tokens', usage.get('output_tokens', 0))
            total_tokens = usage.get('total_tokens', prompt_tokens + completion_tokens)

    tracer.record_llm_call(
        node_name=node_name,
        model=model,
        prompt_tokens=prompt_tokens,
        completion_tokens=completion_tokens,
        total_tokens=total_tokens,
        temperature=temperature,
        reasoning=reasoning,
        max_tokens=max_tokens,
        latency_ms=latency_ms,
        success=success,
        error=error,
        cached=cached,
    )


def trace_tool_call(node_name: str, tool_name: str, args: Dict[str, Any],
                    result: Any, latency_ms: float, ok: bool = True,
                    error: str = "", truncated: bool = False, from_cache: bool = False):
    """Trace an MCP tool call from result."""
    tracer = get_tracer()

    # Calculate result size
    result_size = 0
    if result:
        if isinstance(result, str):
            result_size = len(result)
        elif isinstance(result, (dict, list)):
            result_size = len(json.dumps(result, ensure_ascii=False))

    tracer.record_tool_call(
        node_name=node_name,
        tool_name=tool_name,
        args=args,
        ok=ok,
        error=error,
        latency_ms=latency_ms,
        result_size_chars=result_size,
        truncated=truncated,
        from_cache=from_cache,
    )