"""
Domain Rules Engine for Opcenter Assistant V2.
Encodes Opcenter-specific behaviors that eliminate LLM guesswork.
"""
from typing import Any, Dict, List, Optional, Set
from dataclasses import dataclass, field

from opcenter_v2.config import load_domain_rules
from opcenter_v2.domain.models import EntityType, ToolSideEffect


@dataclass
class DomainRules:
    """Domain rules loaded from config/domain_rules.yaml."""
    cdo_behaviors: Dict[str, Dict[str, Any]]
    clf_rules: Dict[str, Any]
    api_patterns: Dict[str, Dict[str, Any]]
    query_rules: Dict[str, Any]
    tool_capability_enhancements: Dict[str, Dict[str, Any]]


class DomainRulesEngine:
    """
    Engine for applying Opcenter domain rules during planning and execution.
    Provides deterministic answers to questions the LLM would otherwise guess.
    """

    def __init__(self):
        rules = load_domain_rules()
        self.cdo_behaviors = rules.cdo_behaviors
        self.clf_rules = rules.clf_rules
        self.api_patterns = rules.api_patterns
        self.query_rules = rules.query_rules
        self.tool_enhancements = rules.tool_capability_enhancements

    # ===== CDO Behavior Queries =====

    def get_cdo_behavior(self, cdo_name: str) -> Dict[str, Any]:
        """Get all known behaviors for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {})

    def is_revisioned(self, cdo_name: str) -> bool:
        """Check if CDO is revisioned."""
        return self.cdo_behaviors.get(cdo_name, {}).get("revisioned", False)

    def get_maint_cdo(self, cdo_name: str) -> Optional[str]:
        """Get Maint CDO name for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {}).get("maint_cdo")

    def get_changes_cdo(self, cdo_name: str) -> Optional[str]:
        """Get Changes CDO name for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {}).get("changes_cdo")

    def shares_table(self, cdo_name: str) -> bool:
        """Check if CDO shares table with parent."""
        return self.cdo_behaviors.get(cdo_name, {}).get("table_sharing", False)

    def get_key_fields(self, cdo_name: str) -> List[str]:
        """Get key fields for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {}).get("key_fields", [])

    def get_create_tool(self, cdo_name: str) -> str:
        """Get the correct modeling create tool for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {}).get("create_tool", "modeling_create")

    def is_service_cdo(self, cdo_name: str) -> bool:
        """Check if CDO is a service CDO (MoveIn, CollectData, etc.)."""
        return self.cdo_behaviors.get(cdo_name, {}).get("service_cdo", False)

    def get_common_events(self, cdo_name: str) -> List[str]:
        """Get common events for a CDO."""
        return self.cdo_behaviors.get(cdo_name, {}).get("common_events",
            self.clf_rules.get("common_events", ["Initialize", "Validate", "BeforeExecute", "Execute", "AfterCommit"]))

    # ===== CLF Rules =====

    def validate_clf_requires_body_only(self) -> bool:
        """Check if validate_clf requires body only (no wrapper)."""
        return self.clf_rules.get("validate_clf_requires_body_only", True)

    def get_common_events_list(self) -> List[str]:
        """Get list of common CDO events."""
        return self.clf_rules.get("common_events", ["Initialize", "Validate", "BeforeExecute", "Execute", "AfterCommit"])

    def get_field_events_list(self) -> List[str]:
        """Get list of field-level events."""
        return self.clf_rules.get("field_events", ["OnGetValue", "SelectValuesEx", "OnChange", "OnValidate"])

    def get_max_execution_flow_depth(self) -> int:
        """Get max depth for execution flow tracing."""
        return self.clf_rules.get("max_execution_flow_depth", 5)

    # ===== API Patterns =====

    def get_api_pattern(self, api_name: str) -> Dict[str, Any]:
        """Get API pattern (required params, dry_run requirement, etc.)."""
        return self.api_patterns.get(api_name, {})

    def get_api_required_params(self, api_name: str) -> List[str]:
        """Get required parameters for an API."""
        return self.api_patterns.get(api_name, {}).get("required_params", [])

    def api_requires_dry_run(self, api_name: str) -> bool:
        """Check if API requires dry_run first."""
        return self.api_patterns.get(api_name, {}).get("dry_run_first", True)

    # ===== Query Rules =====

    def get_query_max_rows_default(self) -> int:
        """Get default max rows for queries."""
        return self.query_rules.get("max_rows_default", 100)

    def requires_where_clause(self, table_name: str) -> bool:
        """Check if table requires WHERE clause for safety."""
        large_tables = self.query_rules.get("require_where_for_large_tables", [])
        return table_name in large_tables

    def is_forbidden_sql_pattern(self, sql: str) -> bool:
        """Check if SQL contains forbidden patterns."""
        forbidden = self.query_rules.get("forbidden_patterns", [])
        sql_upper = sql.upper()
        return any(pattern in sql_upper for pattern in forbidden)

    # ===== Tool Capability Enhancements =====

    def get_tool_enhancement(self, tool_name: str) -> Dict[str, Any]:
        """Get capability enhancements for a tool."""
        return self.tool_enhancements.get(tool_name, {})

    def get_related_entities(self, tool_name: str) -> List[str]:
        """Get related Opcenter entities for a tool."""
        return self.tool_enhancements.get(tool_name, {}).get("related_entities", [])

    def get_example_questions(self, tool_name: str) -> List[str]:
        """Get example questions for a tool (useful for classifier)."""
        return self.tool_enhancements.get(tool_name, {}).get("example_questions", [])

    def get_tool_dependencies(self, tool_name: str) -> List[str]:
        """Get tools typically called before this one."""
        return self.tool_enhancements.get(tool_name, {}).get("tool_dependencies", [])

    def get_similar_tools(self, tool_name: str) -> List[str]:
        """Get similar/overlapping tools."""
        return self.tool_enhancements.get(tool_name, {}).get("similar_tools", [])

    def get_contraindications(self, tool_name: str) -> str:
        """Get when NOT to use this tool."""
        return self.tool_enhancements.get(tool_name, {}).get("contraindications", "")

    # ===== Validation Helpers =====

    def validate_modeling_tool_for_cdo(self, tool_name: str, cdo_name: str) -> Optional[str]:
        """Validate that the correct modeling tool is used for a CDO."""
        if tool_name == "modeling_create" and self.is_revisioned(cdo_name):
            return f"CDO '{cdo_name}' is revisioned - use 'modeling_create_revision' instead"
        if tool_name == "modeling_create_revision" and not self.is_revisioned(cdo_name):
            return f"CDO '{cdo_name}' is not revisioned - use 'modeling_create' instead"
        return None

    def get_required_api_params(self, api_name: str) -> List[str]:
        """Get required parameters for an API call."""
        return self.get_api_required_params(api_name)

    def check_api_params(self, api_name: str, params: Dict[str, Any]) -> List[str]:
        """Check if required API parameters are provided. Returns missing params."""
        required = self.get_required_api_params(api_name)
        return [p for p in required if p not in params or not params[p]]


# Global instance
_rules_engine: Optional[DomainRulesEngine] = None


def get_domain_rules() -> DomainRulesEngine:
    """Get global domain rules engine."""
    global _rules_engine
    if _rules_engine is None:
        _rules_engine = DomainRulesEngine()
    return _rules_engine