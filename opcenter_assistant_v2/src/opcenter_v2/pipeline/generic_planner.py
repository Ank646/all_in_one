"""
Generic Plan Builder for Opcenter Assistant V2.
Dynamically constructs investigation plans from tool metadata and domain rules
without requiring pre-written YAML templates.
"""
import logging
from typing import Any, Dict, List, Optional, Set

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ClassificationResult,
    EntityResolutionResult,
    ExecutionDAG,
    DAGNode,
    IntentType,
    EntityType,
    InvestigationDepth,
)
from opcenter_v2.mcp.registry import get_tool_registry, ToolMetadata, ToolCategory, ToolSideEffect
from opcenter_v2.domain.rules import get_domain_rules
from opcenter_v2.pipeline.entity_resolver import get_entity_resolver

logger = logging.getLogger(__name__)


class InvestigationStep:
    """A single step in an investigation plan."""
    def __init__(
        self,
        tool: str,
        params: Dict[str, Any],
        depends_on: List[str] = None,
        parallel_group: str = None,
        max_parallel: int = 5,
        cacheable: bool = True,
        description: str = "",
    ):
        self.tool = tool
        self.params = params
        self.depends_on = depends_on or []
        self.parallel_group = parallel_group
        self.max_parallel = max_parallel
        self.cacheable = cacheable
        self.description = description


class GenericPlanBuilder:
    """
    Builds investigation plans dynamically from tool metadata and domain rules.
    Uses the tool registry to discover relevant tools and domain rules to
    determine correct execution order and parameters.
    """

    def __init__(self):
        self.settings = load_settings()
        self.registry = get_tool_registry()
        self.domain_rules = get_domain_rules()
        self.entity_resolver = get_entity_resolver()

        # Core investigation patterns - tool sequences for common question types
        self.investigation_patterns = self._define_investigation_patterns()

    def _define_investigation_patterns(self) -> Dict[str, Dict[str, Any]]:
        """
        Define the core investigation patterns.
        Each pattern specifies:
        - trigger: when to use this pattern
        - tool_sequence: ordered list of tool calls with parameter templates
        - entity_requirements: what entities are needed
        """
        return {
            "cdo_investigation": {
                "triggers": [IntentType.CDO_DEFINITION, IntentType.CDO_FIELDS, IntentType.CDO_INHERITANCE],
                "requires_entities": [EntityType.CDO],
                "steps": [
                    {"tool": "get_cdo", "params_template": {"name": "{cdo_name}"}},
                    {"tool": "get_cdo_fields", "params_template": {"name": "{cdo_name}", "include_inherited": True}},
                    {"tool": "get_cdo_hierarchy", "params_template": {"name": "{cdo_name}"}},
                    {"tool": "get_cdo_to_table_mapping", "params_template": {"class_name": "{cdo_name}"}},
                    {"tool": "find_cdo_references", "params_template": {"cdo_name": "{cdo_name}", "category": "all"}},
                ],
                "optional_steps": {
                    IntentType.CDO_FIELDS: ["get_cdo_fields"],
                    IntentType.CDO_INHERITANCE: ["get_cdo_hierarchy", "get_cdo_inheritance_tree"],
                }
            },

            "field_mapping": {
                "triggers": [IntentType.CDO_DB_MAPPING],
                "requires_entities": [EntityType.CDO, EntityType.FIELD],
                "steps": [
                    {"tool": "get_cdo", "params_template": {"name": "{cdo_name}"}},
                    {"tool": "get_cdo_fields", "params_template": {"name": "{cdo_name}", "include_inherited": True}},
                    {"tool": "get_field_to_column_mapping", "params_template": {"class_name": "{cdo_name}", "field_name": "{field_name}"}},
                    {"tool": "get_table_schema", "params_template": {"table_name": "{from_field_mapping_table}"}},
                ]
            },

            "event_execution": {
                "triggers": [IntentType.EVENT_EXECUTION],
                "requires_entities": [EntityType.CDO, EntityType.EVENT],
                "steps": [
                    {"tool": "get_cdo", "params_template": {"name": "{cdo_name}"}},
                    {"tool": "get_event_clfs", "params_template": {"cdo_name": "{cdo_name}", "event_name": "{event_name}", "include_inherited": True}},
                    {"tool": "get_clf_execution_flow", "params_template": {"cdo_name": "{cdo_name}", "method_name": "{event_name}", "max_depth": 3}},
                    # Dynamic fan-out for each CLF in the flow
                    {"tool": "get_clf", "params_template": {"clf_name": "{clf_name}", "include_code": True}, "foreach": "clf_names_from_flow"},
                    {"tool": "validate_clf", "params_template": {"clf_code": "{clf_code}"}, "foreach": "clf_details"},
                    {"tool": "get_functions", "params_template": {"names": "{function_names}", "include_description": True, "include_parameters": True}},
                ]
            },

            "clf_investigation": {
                "triggers": [IntentType.CLF_DEFINITION, IntentType.CLF_EXECUTION_FLOW, IntentType.FUNCTION_DISCOVERY],
                "requires_entities": [EntityType.CLF],
                "optional_entities": [EntityType.FUNCTION],
                "steps": [
                    {"tool": "get_clf", "params_template": {"clf_name": "{clf_name}", "include_code": True, "include_description": True}},
                    {"tool": "validate_clf", "params_template": {"clf_code": "{clf_code}"}},
                    {"tool": "get_functions", "params_template": {"names": "{function_names_from_clf}", "include_description": True, "include_parameters": True}},
                    {"tool": "get_clfs_by_function", "params_template": {"names": "{function_names_from_clf}"}},
                    {"tool": "find_similar_clfs", "params_template": {"clf_name": "{clf_name}"}},
                ],
                "optional_steps": {
                    IntentType.CLF_EXECUTION_FLOW: [
                        {"tool": "get_clf_execution_flow", "params_template": {"cdo_name": "{cdo_name_from_clf}", "method_name": "{event_name_from_clf}", "max_depth": 3}},
                    ],
                }
            },

            "data_query": {
                "triggers": [IntentType.DATABASE_SCHEMA, IntentType.SQL_INVESTIGATION, IntentType.LIVE_DATA_QUERY],
                "requires_entities": [EntityType.TABLE],
                "optional_entities": [EntityType.QUERY],
                "steps": [
                    {"tool": "get_table_schema", "params_template": {"table_name": "{table_name}", "include_columns": True, "include_indexes": True}},
                    {"tool": "search_queries", "params_template": {"pattern": "%{table_name}%", "limit": 20}},
                    {"tool": "get_queries_by_table", "params_template": {"table_name": "{table_name}"}},
                ],
                "optional_steps": {
                    IntentType.LIVE_DATA_QUERY: [
                        {"tool": "query_advanced", "params_template": {"query_name": "{query_name}", "dry_run": True}},
                        {"tool": "query_adhoc", "params_template": {"query_text": "{sql_query}", "max_rows": 100, "dry_run": False}},
                    ],
                }
            },

            "api_investigation": {
                "triggers": [IntentType.API_DISCOVERY, IntentType.API_REQUEST_BUILD],
                "requires_entities": [EntityType.API],
                "steps": [
                    {"tool": "list_opcenter_apis", "params_template": {"filter": "{api_filter}"}},
                    {"tool": "get_opcenter_api_info", "params_template": {"api_name": "{api_name}"}},
                    {"tool": "get_opcenter_api_stats", "params_template": {}},
                ],
                "optional_steps": {
                    IntentType.API_REQUEST_BUILD: [
                        {"tool": "build_opcenter_api_request", "params_template": {"api_name": "{api_name}", "params_json": "{params_json}", "dry_run": True}},
                    ],
                }
            },

            "troubleshooting": {
                "triggers": [IntentType.TROUBLESHOOTING],
                "requires_entities": [EntityType.CDO],
                "optional_entities": [EntityType.EVENT, EntityType.CLF],
                "steps": [
                    {"tool": "get_cdo", "params_template": {"name": "{cdo_name}"}},
                    {"tool": "get_event_clfs", "params_template": {"cdo_name": "{cdo_name}", "event_name": "{event_name}", "include_inherited": True}},
                    {"tool": "get_clf_execution_flow", "params_template": {"cdo_name": "{cdo_name}", "method_name": "{event_name}", "max_depth": 4}},
                    # Dynamic fan-out for CLFs
                    {"tool": "get_clf", "params_template": {"clf_name": "{clf_name}", "include_code": True}, "foreach": "clf_names_from_flow"},
                    {"tool": "validate_clf", "params_template": {"clf_code": "{clf_code}"}, "foreach": "clf_details"},
                    # Check data state if error context provided
                    {"tool": "query_adhoc", "params_template": {"query_text": "SELECT * FROM {cdo_name} WHERE 1=0", "dry_run": True}},
                ],
                "conditional_steps": [
                    {"condition": "has_error_message", "tool": "global_search", "params_template": {"keyword": "{error_message}", "entity_types": "clf_content,query_content"}},
                ]
            },

            "impact_analysis": {
                "triggers": [IntentType.IMPACT_ANALYSIS],
                "requires_entities": [EntityType.CDO],
                "optional_entities": [EntityType.FIELD],
                "steps": [
                    {"tool": "find_cdo_references", "params_template": {"cdo_name": "{cdo_name}", "category": "all"}},
                    {"tool": "find_field_references", "params_template": {"cdo_name": "{cdo_name}", "field_name": "{field_name}", "category": "both"}},
                    {"tool": "get_clfs_by_function", "params_template": {"names": "setfieldex,call,throw"}},
                    {"tool": "search_clfs", "params_template": {"pattern": "%{cdo_name}%", "names_only": True}},
                ]
            },

            "metadata_statistics": {
                "triggers": [IntentType.METADATA_STATISTICS],
                "requires_entities": [],
                "steps": [
                    {"tool": "get_statistics", "params_template": {}},
                ]
            },

            "global_search": {
                "triggers": [IntentType.GLOBAL_SEARCH],
                "requires_entities": [],
                "optional_entities": [EntityType.CDO, EntityType.CLF, EntityType.FUNCTION, EntityType.TABLE, EntityType.FIELD],
                "steps": [
                    {"tool": "global_search", "params_template": {"keyword": "{keyword}", "entity_types": "{entity_types}", "limit": 20}},
                ],
                "conditional_steps": [
                    {"condition": "has_cdo_results", "tool": "get_cdo", "params_template": {"name": "{cdo_name}", "include_description": True}, "foreach": "cdo_results"},
                    {"condition": "has_clf_results", "tool": "get_clf", "params_template": {"clf_name": "{clf_name}", "include_code": True}, "foreach": "clf_results"},
                    {"condition": "has_table_results", "tool": "get_table_schema", "params_template": {"table_name": "{table_name}", "include_columns": True}, "foreach": "table_results"},
                ]
            },

            "modeling_crud": {
                "triggers": [IntentType.MODELING_GET, IntentType.MODELING_LIST, IntentType.MODELING_CREATE, IntentType.MODELING_UPDATE, IntentType.MODELING_DELETE, IntentType.MODELING_EVENT],
                "requires_entities": [EntityType.CDO],
                "steps": [
                    {"tool": "query_cdo_info", "params_template": {"cdo_name": "{cdo_name}"}},
                ],
                "conditional_steps": [
                    {"condition": "intent == modeling_get", "tool": "modeling_get", "params_template": {"cdo_name": "{cdo_name}", "name": "{entity_name}", "revision": "{revision}", "dry_run": True}},
                    {"condition": "intent == modeling_list", "tool": "modeling_list", "params_template": {"cdo_name": "{cdo_name}", "filter": "{filter}"}},
                    {"condition": "intent == modeling_create AND cdo_is_revisioned", "tool": "modeling_create_revision", "params_template": {"cdo_name": "{cdo_name}", "data_json": "{data_json}", "dry_run": True}},
                    {"condition": "intent == modeling_create AND NOT cdo_is_revisioned", "tool": "modeling_create", "params_template": {"cdo_name": "{cdo_name}", "data_json": "{data_json}", "dry_run": True}},
                    {"condition": "intent == modeling_update", "tool": "modeling_update", "params_template": {"cdo_name": "{cdo_name}", "name": "{entity_name}", "data_json": "{data_json}", "dry_run": True}},
                    {"condition": "intent == modeling_delete", "tool": "modeling_delete", "params_template": {"cdo_name": "{cdo_name}", "name": "{entity_name}", "dry_run": True}},
                    {"condition": "intent == modeling_event", "tool": "modeling_perform_event", "params_template": {"cdo_name": "{cdo_name}", "name": "{entity_name}", "event_name": "{event_name}", "dry_run": True}},
                ]
            },
        }

    def build_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        conversation_context: Optional[Any] = None,
    ) -> ExecutionDAG:
        """
        Build an execution DAG from classification and resolved entities.
        This is the main entry point - it replaces the template-based planner
        with dynamic plan construction.
        """
        logger.info(f"Building generic plan for intent={classification.intent.value}")

        # Find matching pattern
        pattern = self._find_matching_pattern(classification)
        if not pattern:
            logger.warning(f"No pattern found for intent {classification.intent.value}, using fallback")
            return self._build_fallback_plan(classification, entity_resolution)

        # Extract required parameters
        params = self._extract_parameters(classification, entity_resolution)

        # Build DAG steps
        nodes = {}
        step_outputs = {}
        base_params = params.copy()

        # Add base steps
        for i, step_def in enumerate(pattern.get("steps", [])):
            node_id = f"step_{i}_{step_def['tool']}"
            rendered_params = self._render_params(step_def["params_template"], base_params)
            node = DAGNode(
                id=node_id,
                tool=step_def["tool"],
                params=rendered_params,
                depends_on=step_def.get("depends_on", []),
                parallel_group=step_def.get("parallel_group"),
                max_parallel=step_def.get("max_parallel", 5),
                cacheable=step_def.get("cacheable", True),
            )
            nodes[node_id] = node

        # Add conditional/optional steps
        self._add_conditional_steps(nodes, pattern, classification, params, step_outputs)

        # Determine outputs
        outputs = list(nodes.keys())

        return ExecutionDAG(nodes=nodes, inputs=params, outputs=outputs)

    def _find_matching_pattern(self, classification: ClassificationResult) -> Optional[Dict[str, Any]]:
        """Find the best matching investigation pattern for the intent."""
        # First try exact match
        for pattern_name, pattern in self.investigation_patterns.items():
            if classification.intent in pattern.get("triggers", []):
                return pattern

        # Try fallback plan from classification
        if classification.fallback_plan:
            return self._build_pattern_from_fallback(classification)

        return None

    def _build_pattern_from_fallback(self, classification: ClassificationResult) -> Dict[str, Any]:
        """Build a minimal pattern from the classifier's fallback plan."""
        return {
            "steps": [
                {"tool": tool, "params_template": {}}
                for tool in classification.fallback_plan
            ]
        }

    def _extract_parameters(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
    ) -> Dict[str, Any]:
        """Extract all parameters needed for the plan."""
        params = {}

        # Add constraints
        params.update(classification.constraints)

        # Add resolved entities
        for entity in entity_resolution.resolved:
            if entity.type == EntityType.CDO:
                params.setdefault("cdo_name", entity.name)
            elif entity.type == EntityType.EVENT:
                params.setdefault("event_name", entity.name)
            elif entity.type == EntityType.FIELD:
                params.setdefault("field_name", entity.name)
            elif entity.type == EntityType.CLF:
                params.setdefault("clf_name", entity.name)
            elif entity.type == EntityType.API:
                params.setdefault("api_name", entity.name)
            elif entity.type == EntityType.TABLE:
                params.setdefault("table_name", entity.name)
            elif entity.type == EntityType.FUNCTION:
                params.setdefault("function_name", entity.name)

        # Add investigation depth
        params["investigation_depth"] = classification.investigation_depth.value
        params["requires_live_data"] = classification.requires_live_data

        # Check if CDO is revisioned
        if "cdo_name" in params:
            params["cdo_is_revisioned"] = self.domain_rules.is_revisioned(params["cdo_name"])

        return params

    def _render_params(self, template: Dict[str, Any], params: Dict[str, Any]) -> Dict[str, Any]:
        """Render parameter template with actual values."""
        import re
        rendered = {}
        for key, value in template.items():
            if isinstance(value, str) and "{" in value:
                # Replace {param} placeholders
                def replace(match):
                    param = match.group(1)
                    return str(params.get(param, match.group(0)))
                rendered[key] = re.sub(r"\{(\w+)\}", replace, value)
            else:
                rendered[key] = value
        return rendered

    def _add_conditional_steps(
        self,
        nodes: Dict[str, DAGNode],
        pattern: Dict[str, Any],
        classification: ClassificationResult,
        params: Dict[str, Any],
        step_outputs: Dict[str, Any],
    ):
        """Add conditional, optional, and foreach steps."""
        # Intent-specific optional steps
        optional_steps = pattern.get("optional_steps", {})
        for intent, steps in optional_steps.items():
            if classification.intent == intent:
                for i, step_def in enumerate(steps):
                    node_id = f"opt_{intent.value}_{i}_{step_def['tool']}"
                    step_params = self._render_params(step_def["params_template"], params)
                    node = DAGNode(
                        id=node_id,
                        tool=step_def["tool"],
                        params=step_params,
                        depends_on=step_def.get("depends_on", []),
                        parallel_group=step_def.get("parallel_group"),
                        max_parallel=step_def.get("max_parallel", 5),
                        cacheable=step_def.get("cacheable", True),
                    )
                    nodes[node_id] = node

        # Conditional steps based on constraints
        for cond_step in pattern.get("conditional_steps", []):
            condition = cond_step.get("condition")
            if self._evaluate_condition(condition, params, classification):
                step_def = {k: v for k, v in cond_step.items() if k != "condition"}
                node_id = f"cond_{step_def['tool']}"
                step_params = self._render_params(step_def["params_template"], params)
                node = DAGNode(
                    id=node_id,
                    tool=step_def["tool"],
                    params=step_params,
                    depends_on=step_def.get("depends_on", []),
                    parallel_group=step_def.get("parallel_group"),
                    max_parallel=step_def.get("max_parallel", 5),
                    cacheable=step_def.get("cacheable", True),
                )
                nodes[node_id] = node

        # Conditional steps for modeling CRUD
        modeling_steps = pattern.get("conditional_steps", [])
        for cond_step in modeling_steps:
            condition = cond_step.get("condition")
            if self._evaluate_modeling_condition(condition, params, classification):
                step_def = {k: v for k, v in cond_step.items() if k != "condition"}
                node_id = f"modeling_{step_def['tool']}"
                step_params = self._render_params(step_def["params_template"], params)
                node = DAGNode(
                    id=node_id,
                    tool=step_def["tool"],
                    params=step_params,
                    depends_on=step_def.get("depends_on", []),
                    parallel_group=step_def.get("parallel_group"),
                    max_parallel=step_def.get("max_parallel", 5),
                    cacheable=step_def.get("cacheable", False),  # CRUD not cacheable
                )
                nodes[node_id] = node

    def _evaluate_condition(self, condition: str, params: Dict[str, Any], classification: ClassificationResult) -> bool:
        """Evaluate a condition string."""
        if condition == "has_error_message":
            return bool(params.get("error_message") or classification.constraints.get("error_message"))
        elif condition == "has_cdo_results":
            return "cdo_results" in params  # Would be populated during execution
        elif condition == "has_clf_results":
            return "clf_results" in params
        elif condition == "has_table_results":
            return "table_results" in params
        return False

    def _evaluate_modeling_condition(self, condition: str, params: Dict[str, Any], classification: ClassificationResult) -> bool:
        """Evaluate modeling-specific conditions."""
        if condition.startswith("intent =="):
            expected = condition.split("==")[1].strip().strip('"')
            return classification.intent.value == expected
        elif condition == "cdo_is_revisioned":
            return params.get("cdo_is_revisioned", False)
        return False

    def _build_fallback_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
    ) -> ExecutionDAG:
        """Build a minimal fallback plan when no pattern matches."""
        params = self._extract_parameters(classification, entity_resolution)
        fallback_tools = classification.fallback_plan or ["global_search"]

        nodes = {}
        for i, tool_name in enumerate(fallback_tools):
            node_id = f"fallback_{i}_{tool_name}"
            params = self._build_fallback_params(tool_name, params, classification)
            nodes[node_id] = DAGNode(
                id=node_id,
                tool=tool_name,
                params=params,
                depends_on=[f"fallback_{i-1}_{fallback_tools[i-1]}"] if i > 0 else [],
                cacheable=True,
            )

        return ExecutionDAG(nodes=nodes, inputs=params, outputs=list(nodes.keys()))

    def _build_fallback_params(
        self,
        tool_name: str,
        params: Dict[str, Any],
        classification: ClassificationResult,
    ) -> Dict[str, Any]:
        """Build parameters for fallback tool calls."""
        if tool_name == "global_search":
            return {
                "keyword": params.get("cdo_name", ""),
                "entity_types": "cdo,clf,function,query,table",
                "names_only": True,
                "limit": 20,
            }
        elif tool_name in ["get_cdo", "get_cdo_fields", "get_cdo_hierarchy"]:
            return {"name": params.get("cdo_name", "")}
        elif tool_name == "get_event_clfs":
            return {"cdo_name": params.get("cdo_name", ""), "event_name": params.get("event_name", "Execute"), "include_inherited": True}
        elif tool_name == "get_clf_execution_flow":
            return {"cdo_name": params.get("cdo_name", ""), "method_name": params.get("event_name", "Execute"), "max_depth": 3}
        return {}


# Global instance
_generic_builder: Optional[GenericPlanBuilder] = None


def get_generic_plan_builder() -> GenericPlanBuilder:
    """Get global generic plan builder."""
    global _generic_builder
    if _generic_builder is None:
        _generic_builder = GenericPlanBuilder()
    return _generic_builder