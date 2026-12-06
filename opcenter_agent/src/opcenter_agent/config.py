"""Configuration: YAML file + environment overrides."""
from __future__ import annotations

import os
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Optional

import yaml


@dataclass
class LLMConfig:
    # OpenAI-compatible endpoint of the model server (vLLM / TGI / SGLang / Ollama ...)
    base_url: str = "http://localhost:8000/v1"
    api_key: str = "EMPTY"
    model: str = "openai/gpt-oss-120b"
    # "chat"      -> /v1/chat/completions with native tool calling
    # "responses" -> /v1/responses (needed for gpt-oss tool calling on some servers)
    # "prompted"  -> /v1/chat/completions, tools described in prompt, JSON reply
    api: str = "chat"
    temperature: float = 0.0
    max_tokens: int = 4096
    reasoning_effort: Optional[str] = "medium"  # gpt-oss: low|medium|high; None to omit
    timeout_s: float = 120.0
    max_retries: int = 2
    verify_tls: bool = True
    extra_headers: dict = field(default_factory=dict)
    # "openai_compat" -> direct call to the on-prem model server (vLLM/TGI/...), default
    # "ti_gateway"    -> TI LLM Gateway (LiteLLM) with token-helper auth, see gateway_llm.py
    provider: str = "openai_compat"
    gateway_url: str = "https://llmgateway.itg.ti.com/v1/chat/completions"
    team_id: str = ""
    token_helper_cmd: str = ""        # full command, e.g. "node C:/tools/get-token.js"
    token_helper_node: str = ""       # or node + script separately (opcenter_mvp style)
    token_helper_script: str = ""
    ca_bundle: str = ""
    allow_insecure_tls: bool = False
    circuit_breaker_timeouts: int = 2


@dataclass
class MCPConfig:
    command: str = "python"
    args: list = field(default_factory=lambda: ["-m", "opcenter_mcp.server"])
    cwd: str = ""
    env: dict = field(default_factory=lambda: {"PYTHONPATH": "src"})
    sqlite_path: str = ""  # metadata DB (read-only) used for SQL validation / join graph
    tool_timeout_s: float = 60.0
    job_timeout_s: float = 300.0


@dataclass
class AgentConfig:
    max_steps: int = 20
    max_tool_calls: int = 60
    max_parallel_tools: int = 8
    max_tool_output_chars: int = 8000
    tool_exposure: str = "dynamic"  # dynamic | all
    verify_answers: bool = True
    verify_mode: str = "auto"        # auto | always | off  (LLM review; deterministic checks always run)
    max_repairs: int = 2
    name_hints: bool = True          # attach exact catalog matches of names in the question as context
    context_budget_chars: int = 120_000   # compact old tool results above this (~30k tokens)
    keep_recent_tool_results: int = 8
    default_max_rows: int = 200
    auto_approve_writes: bool = False
    trace_dir: str = "traces"
    allow_live_queries: bool = True


@dataclass
class Config:
    llm: LLMConfig = field(default_factory=LLMConfig)
    fast_llm: Optional[LLMConfig] = None  # optional smaller model (summaries etc.)
    mcp: MCPConfig = field(default_factory=MCPConfig)
    agent: AgentConfig = field(default_factory=AgentConfig)


def _merge(dc: Any, data: dict) -> Any:
    for k, v in (data or {}).items():
        if hasattr(dc, k):
            setattr(dc, k, v)
    return dc


def load_config(path: Optional[str] = None) -> Config:
    cfg = Config()
    p = Path(path or os.environ.get("OPCENTER_AGENT_CONFIG", "config.yaml"))
    if p.exists():
        raw = yaml.safe_load(p.read_text()) or {}
        _merge(cfg.llm, raw.get("llm", {}))
        if raw.get("fast_llm"):
            cfg.fast_llm = _merge(LLMConfig(**{**cfg.llm.__dict__}), raw["fast_llm"])
        _merge(cfg.mcp, raw.get("mcp", {}))
        _merge(cfg.agent, raw.get("agent", {}))

    env = os.environ
    cfg.llm.base_url = env.get("OPCENTER_LLM_BASE_URL", cfg.llm.base_url)
    cfg.llm.api_key = env.get("OPCENTER_LLM_API_KEY", cfg.llm.api_key)
    cfg.llm.model = env.get("OPCENTER_LLM_MODEL", cfg.llm.model)
    cfg.llm.api = env.get("OPCENTER_LLM_API", cfg.llm.api)
    cfg.llm.provider = env.get("OPCENTER_LLM_PROVIDER", cfg.llm.provider)
    cfg.llm.gateway_url = env.get("OPCENTER_LLM_GATEWAY_URL", cfg.llm.gateway_url)
    cfg.llm.team_id = env.get("OPCENTER_LLM_TEAM_ID", cfg.llm.team_id)

    if cfg.mcp.cwd and not cfg.mcp.sqlite_path:
        guess = Path(cfg.mcp.cwd) / "data" / "database" / "InSiteSemi.sqlite"
        if guess.exists():
            cfg.mcp.sqlite_path = str(guess)
    return cfg
