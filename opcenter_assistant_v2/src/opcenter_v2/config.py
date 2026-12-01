"""
Configuration loader for Opcenter Assistant V2.
Loads all YAML config files and provides typed access.
"""
import os
from pathlib import Path
from typing import Any, Dict, List, Optional
from functools import lru_cache

import yaml
from pydantic import BaseModel, Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class LLMSettings(BaseModel):
    url: str
    model: str
    team_id: str
    token_helper_node: str
    token_helper_script: str
    verify: str
    allow_insecure_tls: bool
    tool_mode: str
    timeout: int
    max_retries: int


class MCPServerSettings(BaseModel):
    name: str
    command: str
    args: List[str]
    cwd: str
    env: Dict[str, str]
    sqlite_path: str
    max_tool_output_chars: int
    tool_timeout: int


class ModelProfiles(BaseModel):
    classifier: str
    validator: str
    synthesizer: str
    fallback_planner: str


class BudgetSettings(BaseModel):
    max_latency_ms: int
    max_mcp_calls: int
    max_llm_calls: int
    max_tokens: int


class Budgets(BaseModel):
    simple_query: BudgetSettings
    standard_query: BudgetSettings
    deep_query: BudgetSettings


class ExecutionSettings(BaseModel):
    max_parallel_global: int
    per_domain_limits: Dict[str, int]
    cache_ttl_seconds: int
    cache_max_entries: int


class ObservabilitySettings(BaseModel):
    log_level: str
    structured_logs: bool
    metrics_port: int
    trace_sampling: float


class SafetySettings(BaseModel):
    read_only_by_default: bool
    require_confirmation_for_writes: bool
    dry_run_default_for_modeling: bool
    dry_run_default_for_api: bool
    dry_run_default_for_query_adhoc: bool


class EntityResolutionSettings(BaseModel):
    fuzzy_threshold: float
    max_candidates_for_clarification: int


class EvaluationSettings(BaseModel):
    golden_dataset_path: str
    reference_answers_path: str
    expected_evidence_path: str


class Settings(BaseModel):
    llm_gateway: LLMSettings
    mcp_server: MCPServerSettings
    models: ModelProfiles
    budgets: Budgets
    execution: ExecutionSettings
    observability: ObservabilitySettings
    safety: SafetySettings
    entity_resolution: EntityResolutionSettings
    evaluation: EvaluationSettings


class DomainRules(BaseModel):
    cdo_behaviors: Dict[str, Dict[str, Any]]
    clf_rules: Dict[str, Any]
    api_patterns: Dict[str, Dict[str, Any]]
    query_rules: Dict[str, Any]
    tool_capability_enhancements: Dict[str, Dict[str, Any]]


class EntityAliases(BaseModel):
    cdo_aliases: Dict[str, List[str]]
    clf_aliases: Dict[str, List[str]]
    event_aliases: Dict[str, List[str]]
    field_aliases: Dict[str, List[str]]
    function_aliases: Dict[str, List[str]]
    table_aliases: Dict[str, List[str]]
    query_aliases: Dict[str, List[str]]
    api_aliases: Dict[str, List[str]]


@lru_cache(maxsize=1)
def load_settings() -> Settings:
    """Load main settings from config/settings.yaml."""
    config_path = Path(__file__).parent.parent.parent / "config" / "settings.yaml"
    with open(config_path, "r") as f:
        data = yaml.safe_load(f)
    return Settings(**data)


@lru_cache(maxsize=1)
def load_domain_rules() -> DomainRules:
    """Load domain rules from config/domain_rules.yaml."""
    config_path = Path(__file__).parent.parent.parent / "config" / "domain_rules.yaml"
    with open(config_path, "r") as f:
        data = yaml.safe_load(f)
    return DomainRules(**data)


@lru_cache(maxsize=1)
def load_entity_aliases() -> EntityAliases:
    """Load entity aliases from config/entity_aliases.yaml."""
    config_path = Path(__file__).parent.parent.parent / "config" / "entity_aliases.yaml"
    with open(config_path, "r") as f:
        data = yaml.safe_load(f)
    return EntityAliases(**data)


def get_config_dir() -> Path:
    """Get the config directory path."""
    return Path(__file__).parent.parent.parent / "config"


def get_workflows_dir() -> Path:
    """Get the workflows config directory path."""
    return Path(__file__).parent.parent.parent / "config" / "workflows"


def get_answer_contracts_dir() -> Path:
    """Get the answer contracts config directory path."""
    return Path(__file__).parent.parent.parent / "config" / "answer_contracts"