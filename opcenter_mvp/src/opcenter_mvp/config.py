"""
Configuration loading and validation with Pydantic Settings.
"""
import os
from pathlib import Path
from typing import Any, Optional, Dict, List
from dataclasses import dataclass, field

import yaml
from pydantic import BaseModel, Field, field_validator, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class LLMGatewayConfig(BaseModel):
    url: str = "https://llmgateway.itg.ti.com/v1/chat/completions"
    model: str = "thinkingmachines/Inkling "
    team_id: str = ""
    token_helper_node: str = ""
    token_helper_script: str = ""
    verify: str | bool = True
    allow_insecure_tls: bool = False
    tool_mode: str = "native"
    timeout: int = 45
    max_retries: int = 1
    circuit_breaker_consecutive_timeouts: int = 2


class MCPServerConfig(BaseModel):
    name: str = "opcenter-codebase"
    command: str = ""
    args: List[str] = Field(default_factory=lambda: ["-m", "opcenter_mcp.server"])
    cwd: str = ""
    env: Dict[str, str] = Field(default_factory=lambda: {"PYTHONPATH": "src"})
    max_tool_output_chars: int = 6000
    tool_timeout: int = 60
    sqlite_path: str = ""


class AgentConfig(BaseModel):
    max_steps: int = 15
    max_repeated_calls: int = 3
    max_validation_retries: int = 3


class QueriesConfig(BaseModel):
    file: str = "queries.yaml"
    unmatched_log: str = "unmatched_queries.jsonl"
    fuzzy_threshold: int = 60
    top_k: int = 3


class FastPathConfig(BaseModel):
    enabled: bool = True
    query_min_score: int = 90
    shadow_mode: bool = False


class TriageConfig(BaseModel):
    max_sub_tasks: int = 4
    min_confidence: float = 0.7


class BudgetConfig(BaseModel):
    max_model_calls_per_request: int = 25
    max_tool_calls_per_request: int = 50
    per_request_timeout_seconds: int = 300


class RAGConfig(BaseModel):
    enabled: bool = False
    data_file: str = ""
    min_score: float = 0.7
    top_k: int = 5


class ModelProfile(BaseModel):
    model: str = ""
    max_tokens: int = 4096
    temperature: float = 0.0  # Default to 0.0 for deterministic routing
    reasoning: str = "off"  # "on" | "low" | "off"
    timeout: int = 120


class ProfilesConfig(BaseModel):
    router: ModelProfile = Field(default_factory=ModelProfile)
    ticketing: ModelProfile = Field(default_factory=ModelProfile)
    query: ModelProfile = Field(default_factory=ModelProfile)
    answer: ModelProfile = Field(default_factory=ModelProfile)
    rag: ModelProfile = Field(default_factory=ModelProfile)


class AuditConfig(BaseModel):
    path: str = "audit.log.jsonl"
    max_size_mb: int = 100
    rotation_count: int = 5


class RateLimitConfig(BaseModel):
    requests_per_minute: int = 60
    burst: int = 10


class AppConfig(BaseModel):
    llm_gateway: LLMGatewayConfig = Field(default_factory=LLMGatewayConfig)
    mcp_server: MCPServerConfig = Field(default_factory=MCPServerConfig)
    agent: AgentConfig = Field(default_factory=AgentConfig)
    queries: QueriesConfig = Field(default_factory=QueriesConfig)
    fast_path: FastPathConfig = Field(default_factory=FastPathConfig)
    triage: TriageConfig = Field(default_factory=TriageConfig)
    budget: BudgetConfig = Field(default_factory=BudgetConfig)
    rag: RAGConfig = Field(default_factory=RAGConfig)
    profiles: ProfilesConfig = Field(default_factory=ProfilesConfig)
    audit: AuditConfig = Field(default_factory=AuditConfig)
    rate_limit: RateLimitConfig = Field(default_factory=RateLimitConfig)
    # Orchestrator overrides (max_turns, max_tool_calls, time_budget_s, result_chars, ...).
    # Free-form so new knobs don't need a schema change; defaults live in orchestrator/engine.py.
    orchestrator: Dict[str, Any] = Field(default_factory=dict)
    # Legacy LangGraph pipeline settings (only used by agent_mode=legacy_multi).
    pipeline: Dict[str, Any] = Field(default_factory=dict)
    bearer_token: str = ""

    @model_validator(mode="after")
    def validate_paths(self):
        # Validate MCP command exists if provided
        if self.mcp_server.command and not Path(self.mcp_server.command).exists():
            raise ValueError(f"MCP server command not found: {self.mcp_server.command}")
        # Validate sqlite_path if provided
        if self.mcp_server.sqlite_path and not Path(self.mcp_server.sqlite_path).exists():
            raise ValueError(f"SQLite database not found: {self.mcp_server.sqlite_path}")
        # Validate RAG data file if enabled
        if self.rag.enabled and self.rag.data_file and not Path(self.rag.data_file).exists():
            raise ValueError(f"RAG data file not found: {self.rag.data_file}")
        return self


class Settings(BaseSettings):
    """Pydantic Settings with env var support."""
    model_config = SettingsConfigDict(
        env_file=".env",
        env_nested_delimiter="__",
        extra="ignore",
    )

    # Allow env var overrides for key settings
    TOKEN_HELPER_CMD: str = ""
    http_proxy: str = ""
    https_proxy: str = ""
    no_proxy: str = ""

    # Config file path
    config_file: str = ""


def find_config_path(config_path: Optional[Path] = None) -> Path:
    """Find config.yaml starting from current directory and going up."""
    current = Path.cwd()
    for parent in [current] + list(current.parents):
        config_path = parent / "opcenter_mvp" / "config.yaml"
        if config_path.exists():
            return config_path
        config_path = parent / "config.yaml"
        if config_path.exists():
            return config_path
    return Path(__file__).parent.parent / "config.yaml"


def load_config(config_path: Optional[Path] = None) -> Dict[str, Any]:
    """Load configuration from YAML file with env var expansion."""
    if config_path is None:
        config_path = find_config_path()

    if not config_path.exists():
        raise FileNotFoundError(f"Config file not found: {config_path}")

    with open(config_path, "r", encoding="utf-8") as f:
        config = yaml.safe_load(f) or {}

    # Expand environment variables in string values
    def expand_env(obj: Any) -> Any:
        if isinstance(obj, str):
            return os.path.expandvars(obj)
        if isinstance(obj, dict):
            return {k: expand_env(v) for k, v in obj.items()}
        if isinstance(obj, list):
            return [expand_env(v) for v in obj]
        return obj

    config = expand_env(config)

    # Validate with Pydantic model
    settings = Settings()
    if settings.TOKEN_HELPER_CMD:
        # Parse TOKEN_HELPER_CMD env var into node + script
        parts = settings.TOKEN_HELPER_CMD.split()
        if len(parts) >= 2:
            config.setdefault("llm_gateway", {})
            config["llm_gateway"]["token_helper_node"] = parts[0]
            config["llm_gateway"]["token_helper_script"] = " ".join(parts[1:])

    app_config = AppConfig(**config)
    return app_config.model_dump()


def load_tool_meta() -> Dict[str, Any]:
    """Load tool metadata from config/tool_meta.yaml."""
    meta_path = Path(__file__).parent.parent.parent / "config" / "tool_meta.yaml"
    if not meta_path.exists():
        return {}
    with open(meta_path, "r", encoding="utf-8") as f:
        return yaml.safe_load(f) or {}


def load_router_examples() -> List[Dict[str, Any]]:
    """Load router few-shot examples from config/prompts/router_examples.yaml."""
    examples_path = Path(__file__).parent.parent.parent / "config" / "prompts" / "router_examples.yaml"
    if not examples_path.exists():
        return []
    with open(examples_path, "r", encoding="utf-8") as f:
        data = yaml.safe_load(f) or {}
    return data.get("examples", [])


def load_clf_authoring_prompt() -> str:
    """Load CLF authoring prompt from config/prompts/clf_authoring.md."""
    prompt_path = Path(__file__).parent.parent.parent / "config" / "prompts" / "clf_authoring.md"
    if not prompt_path.exists():
        return ""
    return prompt_path.read_text(encoding="utf-8")


# ============================================================================
# LangGraph Pipeline Configuration
# ============================================================================

class PostgresConfig(BaseModel):
    """PostgreSQL connection for checkpoints."""
    checkpoint_dsn: str = ""  # e.g., "postgresql://user:pass@host:5432/db"
    pool_size: int = 5
    max_overflow: int = 10


class PipelineConfig(BaseModel):
    """LangGraph pipeline configuration."""
    enabled: bool = True
    use_planner: bool = True  # Use planner node for complex questions
    recursion_limit: int = 50  # Max graph steps
    thread_id_prefix: str = "opcenter_"

    # Timeouts
    node_timeout_seconds: int = 120
    total_timeout_seconds: int = 300

    # Checkpointer
    postgres: PostgresConfig = Field(default_factory=PostgresConfig)

    # Feature flags
    enable_rag: bool = True
    enable_validation: bool = True
    enable_synthesis: bool = True

    # Budget (reuse existing BudgetConfig)
    budget: BudgetConfig = Field(default_factory=BudgetConfig)


# Add to AppConfig:
# pipeline: PipelineConfig = Field(default_factory=PipelineConfig)


# ============================================================================
# Backward compatibility
# ============================================================================

def get_llm_gateway_config(config: Dict[str, Any]) -> Dict[str, Any]:
    return config.get("llm_gateway", {})


def get_mcp_server_config(config: Dict[str, Any]) -> Dict[str, Any]:
    return config.get("mcp_server", {})


def get_agent_config(config: Dict[str, Any]) -> Dict[str, Any]:
    return config.get("agent", {})


def get_queries_config(config: Dict[str, Any]) -> Dict[str, Any]:
    return config.get("queries", {})


def get_pipeline_config(config: Dict[str, Any]) -> Dict[str, Any]:
    return config.get("pipeline", {})