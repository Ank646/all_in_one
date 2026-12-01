"""
Observability for Opcenter Assistant V2.
Stage 6: Telemetry, metrics, structured logging, trace export.
"""
import logging
import json
import time
import uuid
from contextlib import contextmanager
from dataclasses import dataclass, field, asdict
from datetime import datetime
from typing import Any, Dict, List, Optional, Callable
from functools import wraps

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import ExecutionTrace

logger = logging.getLogger(__name__)


@dataclass
class SpanData:
    """Individual span within a trace."""
    span_id: str
    trace_id: str
    parent_span_id: Optional[str]
    operation: str
    start_time: float
    end_time: Optional[float] = None
    duration_ms: Optional[float] = None
    tags: Dict[str, Any] = field(default_factory=dict)
    logs: List[Dict[str, Any]] = field(default_factory=list)
    status: str = "ok"  # ok, error


class TelemetryCollector:
    """
    Collects and exports telemetry data.
    Supports structured logging, Prometheus metrics, and trace export.
    """

    def __init__(self):
        self.settings = load_settings()
        self._traces: Dict[str, List[SpanData]] = {}
        self._current_trace: Optional[str] = None
        self._span_stack: List[str] = []
        self._metrics = {
            "requests_total": 0,
            "requests_failed": 0,
            "mcp_calls_total": 0,
            "mcp_calls_failed": 0,
            "llm_calls_total": 0,
            "llm_calls_failed": 0,
            "cache_hits": 0,
            "cache_misses": 0,
        }
        self._latency_buckets: Dict[str, List[float]] = {}

    @contextmanager
    def trace(self, operation: str, trace_id: Optional[str] = None, **tags):
        """Context manager for tracing an operation."""
        trace_id = trace_id or str(uuid.uuid4())[:8]
        span_id = str(uuid.uuid4())[:8]
        parent_span = self._span_stack[-1] if self._span_stack else None

        span = SpanData(
            span_id=span_id,
            trace_id=trace_id,
            parent_span_id=parent_span,
            operation=operation,
            start_time=time.monotonic(),
            tags=tags,
        )

        self._span_stack.append(span_id)
        if trace_id not in self._traces:
            self._traces[trace_id] = []
        self._traces[trace_id].append(span)

        try:
            yield span
            span.status = "ok"
        except Exception as e:
            span.status = "error"
            span.tags["error"] = str(e)
            self._metrics["requests_failed"] += 1
            raise
        finally:
            span.end_time = time.monotonic()
            span.duration_ms = (span.end_time - span.start_time) * 1000
            self._span_stack.pop()

            # Record latency
            bucket = operation.split(".")[0] if "." in operation else operation
            if bucket not in self._latency_buckets:
                self._latency_buckets[bucket] = []
            self._latency_buckets[bucket].append(span.duration_ms)

            # Log span completion
            if self.settings.observability.structured_logs:
                self._log_span(span)

    def record_mcp_call(self, tool: str, success: bool, latency_ms: float, cache_hit: bool = False):
        """Record an MCP tool call."""
        self._metrics["mcp_calls_total"] += 1
        if not success:
            self._metrics["mcp_calls_failed"] += 1
        if cache_hit:
            self._metrics["cache_hits"] += 1
        else:
            self._metrics["cache_misses"] += 1

        if "mcp" not in self._latency_buckets:
            self._latency_buckets["mcp"] = []
        self._latency_buckets["mcp"].append(latency_ms)

    def record_llm_call(self, model: str, success: bool, latency_ms: float, tokens: int = 0):
        """Record an LLM call."""
        self._metrics["llm_calls_total"] += 1
        if not success:
            self._metrics["llm_calls_failed"] += 1

        if "llm" not in self._latency_buckets:
            self._latency_buckets["llm"] = []
        self._latency_buckets["llm"].append(latency_ms)

    def _log_span(self, span: SpanData):
        """Log a completed span as structured JSON."""
        log_data = {
            "trace_id": span.trace_id,
            "span_id": span.span_id,
            "parent_span_id": span.parent_span_id,
            "operation": span.operation,
            "duration_ms": span.duration_ms,
            "status": span.status,
            "tags": span.tags,
            "timestamp": datetime.now().isoformat(),
        }
        logger.info(json.dumps(log_data))

    def get_trace(self, trace_id: str) -> List[SpanData]:
        """Get all spans for a trace."""
        return self._traces.get(trace_id, [])

    def export_trace(self, trace_id: str) -> Dict[str, Any]:
        """Export a trace in a standard format."""
        spans = self.get_trace(trace_id)
        return {
            "trace_id": trace_id,
            "spans": [
                {
                    "span_id": s.span_id,
                    "parent_span_id": s.parent_span_id,
                    "operation": s.operation,
                    "start_time": s.start_time,
                    "end_time": s.end_time,
                    "duration_ms": s.duration_ms,
                    "tags": s.tags,
                    "status": s.status,
                }
                for s in spans
            ],
            "summary": self._summarize_trace(spans),
        }

    def _summarize_trace(self, spans: List[SpanData]) -> Dict[str, Any]:
        """Summarize a trace."""
        total_duration = sum(s.duration_ms or 0 for s in spans)
        by_operation = {}
        for s in spans:
            if s.operation not in by_operation:
                by_operation[s.operation] = {"count": 0, "total_ms": 0, "errors": 0}
            by_operation[s.operation]["count"] += 1
            by_operation[s.operation]["total_ms"] += s.duration_ms or 0
            if s.status == "error":
                by_operation[s.operation]["errors"] += 1

        return {
            "total_spans": len(spans),
            "total_duration_ms": total_duration,
            "by_operation": by_operation,
            "error_count": sum(1 for s in spans if s.status == "error"),
        }

    def get_metrics(self) -> Dict[str, Any]:
        """Get current metrics snapshot."""
        metrics = self._metrics.copy()

        # Add latency percentiles
        for bucket, values in self._latency_buckets.items():
            if values:
                sorted_vals = sorted(values)
                n = len(sorted_vals)
                metrics[f"{bucket}_p50"] = sorted_vals[n // 2]
                metrics[f"{bucket}_p95"] = sorted_vals[int(n * 0.95)]
                metrics[f"{bucket}_p99"] = sorted_vals[int(n * 0.99)]
                metrics[f"{bucket}_avg"] = sum(sorted_vals) / n
                metrics[f"{bucket}_count"] = n

        return metrics

    def reset(self):
        """Reset all metrics and traces."""
        self._traces.clear()
        self._metrics = {k: 0 for k in self._metrics}
        self._latency_buckets.clear()


# Prometheus metrics (if available)
try:
    from prometheus_client import Counter, Histogram, Gauge, CollectorRegistry

    class PrometheusMetrics:
        """Prometheus metrics for Opcenter V2."""

        def __init__(self, registry: Optional[CollectorRegistry] = None):
            self.registry = registry or CollectorRegistry()

            self.requests_total = Counter(
                "opcenter_requests_total",
                "Total requests processed",
                ["status"],
                registry=self.registry,
            )

            self.mcp_calls_total = Counter(
                "opcenter_mcp_calls_total",
                "Total MCP calls",
                ["tool", "status"],
                registry=self.registry,
            )

            self.llm_calls_total = Counter(
                "opcenter_llm_calls_total",
                "Total LLM calls",
                ["model", "status"],
                registry=self.registry,
            )

            self.request_duration = Histogram(
                "opcenter_request_duration_seconds",
                "Request duration in seconds",
                ["intent"],
                registry=self.registry,
            )

            self.mcp_duration = Histogram(
                "opcenter_mcp_duration_seconds",
                "MCP call duration in seconds",
                ["tool"],
                registry=self.registry,
            )

            self.llm_duration = Histogram(
                "opcenter_llm_duration_seconds",
                "LLM call duration in seconds",
                ["model"],
                registry=self.registry,
            )

            self.cache_hit_ratio = Gauge(
                "opcenter_cache_hit_ratio",
                "Cache hit ratio",
                registry=self.registry,
            )

            self.budget_utilization = Histogram(
                "opcenter_budget_utilization",
                "Budget utilization ratio",
                ["budget_type"],
                registry=self.registry,
            )

            self.answer_confidence = Histogram(
                "opcenter_answer_confidence",
                "Answer confidence score",
                ["intent"],
                registry=self.registry,
            )

            self.validation_gaps = Counter(
                "opcenter_validation_gaps_total",
                "Validation gaps detected",
                ["gap_type"],
                registry=self.registry,
            )

        def record_request(self, intent: str, status: str, duration: float):
            self.requests_total.labels(status=status).inc()
            self.request_duration.labels(intent=intent).observe(duration)

        def record_mcp_call(self, tool: str, status: str, duration: float):
            self.mcp_calls_total.labels(tool=tool, status=status).inc()
            self.mcp_duration.labels(tool=tool).observe(duration)

        def record_llm_call(self, model: str, status: str, duration: float):
            self.llm_calls_total.labels(model=model, status=status).inc()
            self.llm_duration.labels(model=model).observe(duration)

        def set_cache_hit_ratio(self, ratio: float):
            self.cache_hit_ratio.set(ratio)

        def record_budget(self, budget_type: str, utilization: float):
            self.budget_utilization.labels(budget_type=budget_type).observe(utilization)

        def record_confidence(self, intent: str, confidence: float):
            self.answer_confidence.labels(intent=intent).observe(confidence)

        def record_gap(self, gap_type: str):
            self.validation_gaps.labels(gap_type=gap_type).inc()

    _prometheus: Optional[PrometheusMetrics] = None

    def get_prometheus_metrics(registry: Optional[CollectorRegistry] = None) -> PrometheusMetrics:
        """Get or create Prometheus metrics."""
        global _prometheus
        if _prometheus is None:
            _prometheus = PrometheusMetrics(registry)
        return _prometheus

except ImportError:
    # Prometheus not available
    _prometheus = None

    def get_prometheus_metrics(registry: Optional[Any] = None):
        return None


# Global telemetry instance
_telemetry: Optional[TelemetryCollector] = None


def get_telemetry() -> TelemetryCollector:
    """Get global telemetry collector."""
    global _telemetry
    if _telemetry is None:
        _telemetry = TelemetryCollector()
    return _telemetry


def init_telemetry():
    """Initialize telemetry (called at startup)."""
    get_telemetry()
    # Prometheus metrics will be created on first access if available
    if _prometheus is not None:
        get_prometheus_metrics()


# Decorator for automatic tracing
def traced(operation: str = None):
    """Decorator to automatically trace a function."""
    def decorator(func: Callable):
        @wraps(func)
        async def async_wrapper(*args, **kwargs):
            telemetry = get_telemetry()
            op_name = operation or f"{func.__module__}.{func.__name__}"
            with telemetry.trace(op_name) as span:
                span.tags["function"] = func.__name__
                return await func(*args, **kwargs)

        @wraps(func)
        def sync_wrapper(*args, **kwargs):
            telemetry = get_telemetry()
            op_name = operation or f"{func.__module__}.{func.__name__}"
            with telemetry.trace(op_name) as span:
                span.tags["function"] = func.__name__
                return func(*args, **kwargs)

        import asyncio
        if asyncio.iscoroutinefunction(func):
            return async_wrapper
        return sync_wrapper
    return decorator