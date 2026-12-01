"""
Tool Registry for Opcenter Assistant V2.
Centralized metadata-driven registry for all 54+ MCP tools.
Loads tool definitions from domain_rules.yaml and provides typed access.
"""
from typing import Any, Dict, List, Optional, Set, Type
from dataclasses import dataclass, field
import logging

from opcenter_v2.config import load_domain_rules
from opcenter_v2.mcp.models import get_tool_io_models, ToolMetadata, ToolCategory, ToolSideEffect
from opcenter_v2.mcp.models import BaseToolInput, BaseToolOutput, TOOL_IO_MODELS

logger = logging.getLogger(__name__)


@dataclass
class RegisteredTool:
    """Fully registered tool with metadata and executable."""
    metadata: ToolMetadata
    input_model: Type[BaseToolInput]
    output_model: Type[BaseToolOutput]
    executor: Optional[Any] = None  # Set at runtime by MCP client


class ToolRegistry:
    """
    Centralized tool registry.
    Loads all tool metadata at startup, provides lookup by name/category/capability.
    """

    def __init__(self):
        self._tools: Dict[str, RegisteredTool] = {}
        self._by_category: Dict[ToolCategory, List[str]] = {}
        self._domain_rules = load_domain_rules()
        self._initialize()

    def _initialize(self):
        """Load all tools from domain rules and register them."""
        enhancements = self._domain_rules.tool_capability_enhancements

        # Default metadata for tools not in enhancements
        default_metadata = {
            "latency_p50_ms": 500,
            "latency_p99_ms": 2000,
            "estimated_output_tokens": 1000,
            "parallel_safe": True,
            "cacheable": True,
            "requires_auth": False,
            "dry_run_supported": False,
            "related_entities": [],
            "example_questions": [],
            "tool_dependencies": [],
            "similar_tools": [],
            "contraindications": "",
        }

        # Category and side_effect mapping
        category_side_effect = {
            # CDO - read
            "get_cdo": (ToolCategory.CDO, ToolSideEffect.READ),
            "search_cdos": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdo_hierarchy": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdo_fields": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdo_methods": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdo_to_table_mapping": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdos_by_table": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_abstract_cdos": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_root_cdos": (ToolCategory.CDO, ToolSideEffect.READ),
            "get_cdo_inheritance_tree": (ToolCategory.CDO, ToolSideEffect.READ),
            "query_cdo_info": (ToolCategory.CDO, ToolSideEffect.READ),
            "find_cdo_references": (ToolCategory.CDO, ToolSideEffect.READ),
            "find_field_references": (ToolCategory.CDO, ToolSideEffect.READ),
            # CLF - read
            "get_clf": (ToolCategory.CLF, ToolSideEffect.READ),
            "search_clfs": (ToolCategory.CLF, ToolSideEffect.READ),
            "get_cdo_method": (ToolCategory.CLF, ToolSideEffect.READ),
            "get_event_clfs": (ToolCategory.CLF, ToolSideEffect.READ),
            "get_event_handlers": (ToolCategory.CLF, ToolSideEffect.READ),
            "get_clf_execution_flow": (ToolCategory.CLF, ToolSideEffect.READ),
            "find_clf_triggers": (ToolCategory.CLF, ToolSideEffect.READ),
            "find_similar_clfs": (ToolCategory.CLF, ToolSideEffect.READ),
            "validate_clf": (ToolCategory.CLF, ToolSideEffect.READ),
            # Functions - read
            "get_functions": (ToolCategory.FUNCTION, ToolSideEffect.READ),
            "search_functions": (ToolCategory.FUNCTION, ToolSideEffect.READ),
            "get_function_types": (ToolCategory.FUNCTION, ToolSideEffect.READ),
            "get_clfs_by_function": (ToolCategory.FUNCTION, ToolSideEffect.READ),
            # Queries - read (mostly)
            "get_query": (ToolCategory.QUERY, ToolSideEffect.READ),
            "search_queries": (ToolCategory.QUERY, ToolSideEffect.READ),
            "get_queries_by_table": (ToolCategory.QUERY, ToolSideEffect.READ),
            "query_adhoc": (ToolCategory.QUERY, ToolSideEffect.EXECUTE),  # Can execute SQL
            "query_advanced": (ToolCategory.QUERY, ToolSideEffect.EXECUTE),
            # Tables - read
            "get_table_schema": (ToolCategory.TABLE, ToolSideEffect.READ),
            "search_tables": (ToolCategory.TABLE, ToolSideEffect.READ),
            "get_table_types": (ToolCategory.TABLE, ToolSideEffect.READ),
            "get_table_categories": (ToolCategory.TABLE, ToolSideEffect.READ),
            "get_tables_by_category": (ToolCategory.TABLE, ToolSideEffect.READ),
            "get_field_to_column_mapping": (ToolCategory.TABLE, ToolSideEffect.READ),
            # APIs - read/write
            "list_opcenter_apis": (ToolCategory.API, ToolSideEffect.READ),
            "get_opcenter_api_info": (ToolCategory.API, ToolSideEffect.READ),
            "build_opcenter_api_request": (ToolCategory.API, ToolSideEffect.READ),
            "execute_opcenter_api": (ToolCategory.API, ToolSideEffect.EXECUTE),
            "get_opcenter_api_stats": (ToolCategory.API, ToolSideEffect.READ),
            "save_opcenter_api_example": (ToolCategory.API, ToolSideEffect.WRITE),
            # Modeling - write
            "modeling_create": (ToolCategory.MODELING, ToolSideEffect.WRITE),
            "modeling_get": (ToolCategory.MODELING, ToolSideEffect.READ),
            "modeling_list": (ToolCategory.MODELING, ToolSideEffect.READ),
            "modeling_update": (ToolCategory.MODELING, ToolSideEffect.WRITE),
            "modeling_delete": (ToolCategory.MODELING, ToolSideEffect.WRITE),
            "modeling_create_revision": (ToolCategory.MODELING, ToolSideEffect.WRITE),
            "modeling_perform_event": (ToolCategory.MODELING, ToolSideEffect.EXECUTE),
            # Enums - read
            "list_available_enums": (ToolCategory.ENUM, ToolSideEffect.READ),
            "list_enums": (ToolCategory.ENUM, ToolSideEffect.READ),
            # Global - read
            "global_search": (ToolCategory.GLOBAL, ToolSideEffect.READ),
            "get_statistics": (ToolCategory.GLOBAL, ToolSideEffect.READ),
            # Transaction Log - read
            "analyze_transaction_log": (ToolCategory.TRANSACTION_LOG, ToolSideEffect.READ),
            "search_transaction_log": (ToolCategory.TRANSACTION_LOG, ToolSideEffect.READ),
            "compare_transaction_logs": (ToolCategory.TRANSACTION_LOG, ToolSideEffect.READ),
            # Document - read
            "parse_cd_document": (ToolCategory.DOCUMENT, ToolSideEffect.READ),
            # Designer - read
            "get_designer_config_status": (ToolCategory.DESIGNER, ToolSideEffect.READ),
            # Jobs - read
            "get_job_status": (ToolCategory.JOB, ToolSideEffect.READ),
            "get_job_result": (ToolCategory.JOB, ToolSideEffect.READ),
            "list_jobs": (ToolCategory.JOB, ToolSideEffect.READ),
        }

        # Register all tools from TOOL_IO_MODELS
        for tool_name, (input_model, output_model) in TOOL_IO_MODELS.items():
            if tool_name not in category_side_effect:
                logger.warning(f"Tool {tool_name} not in category_side_effect mapping, using defaults")
                category, side_effect = ToolCategory.GLOBAL, ToolSideEffect.READ
            else:
                category, side_effect = category_side_effect[tool_name]

            # Get enhancements from domain rules
            enh = enhancements.get(tool_name, {})

            # Get description from input model's first field
            desc = f"Tool: {tool_name}"
            first_field = next(iter(input_model.model_fields.values()), None)
            if first_field and first_field.description:
                desc = first_field.description

            # Build metadata
            metadata = ToolMetadata(
                name=tool_name,
                category=category,
                side_effect=side_effect,
                description=desc,
                input_model=input_model.__name__,
                output_model=output_model.__name__,
                latency_p50_ms=enh.get("latency_p50_ms", default_metadata["latency_p50_ms"]),
                latency_p99_ms=enh.get("latency_p99_ms", default_metadata["latency_p99_ms"]),
                estimated_output_tokens=enh.get("estimated_output_tokens", default_metadata["estimated_output_tokens"]),
                parallel_safe=enh.get("parallel_safe", default_metadata["parallel_safe"]),
                cacheable=enh.get("cacheable", default_metadata["cacheable"]),
                requires_auth=enh.get("requires_auth", default_metadata["requires_auth"]),
                dry_run_supported=enh.get("dry_run_supported", default_metadata["dry_run_supported"]),
                related_entities=enh.get("related_entities", default_metadata["related_entities"]),
                example_questions=enh.get("example_questions", default_metadata["example_questions"]),
                tool_dependencies=enh.get("tool_dependencies", default_metadata["tool_dependencies"]),
                similar_tools=enh.get("similar_tools", default_metadata["similar_tools"]),
                contraindications=enh.get("contraindications", default_metadata["contraindications"]),
            )

            registered = RegisteredTool(
                metadata=metadata,
                input_model=input_model,
                output_model=output_model,
            )

            self._tools[tool_name] = registered

            # Index by category
            if category not in self._by_category:
                self._by_category[category] = []
            self._by_category[category].append(tool_name)

        logger.info(f"Registered {len(self._tools)} tools across {len(self._by_category)} categories")

    def get(self, name: str) -> RegisteredTool:
        """Get a registered tool by name."""
        if name not in self._tools:
            raise KeyError(f"Tool not registered: {name}")
        return self._tools[name]

    def get_metadata(self, name: str) -> ToolMetadata:
        """Get tool metadata by name."""
        return self.get(name).metadata

    def get_input_model(self, name: str) -> Type[BaseToolInput]:
        """Get tool input model class."""
        return self.get(name).input_model

    def get_output_model(self, name: str) -> Type[BaseToolOutput]:
        """Get tool output model class."""
        return self.get(name).output_model

    def set_executor(self, name: str, executor: Any):
        """Set the executor function for a tool (called by MCP client at runtime)."""
        if name in self._tools:
            self._tools[name].executor = executor

    def get_executor(self, name: str) -> Any:
        """Get the executor for a tool."""
        tool = self.get(name)
        if tool.executor is None:
            raise RuntimeError(f"No executor set for tool: {name}")
        return tool.executor

    def has_executor(self, name: str) -> bool:
        """Check if tool has executor set."""
        return name in self._tools and self._tools[name].executor is not None

    def list_all(self) -> List[str]:
        """List all registered tool names."""
        return list(self._tools.keys())

    def list_by_category(self, category: ToolCategory) -> List[str]:
        """List tools in a category."""
        return self._by_category.get(category, [])

    def list_parallel_safe(self) -> List[str]:
        """List tools safe for parallel execution."""
        return [name for name, tool in self._tools.items() if tool.metadata.parallel_safe]

    def list_cacheable(self) -> List[str]:
        """List cacheable tools."""
        return [name for name, tool in self._tools.items() if tool.metadata.cacheable]

    def list_read_only(self) -> List[str]:
        """List read-only tools."""
        return [name for name, tool in self._tools.items() if tool.metadata.side_effect == ToolSideEffect.READ]

    def list_write_tools(self) -> List[str]:
        """List write tools."""
        return [name for name, tool in self._tools.items() if tool.metadata.side_effect in (ToolSideEffect.WRITE, ToolSideEffect.EXECUTE)]

    def find_by_capability(self, capability: str) -> List[str]:
        """Find tools by related entity or capability keyword."""
        results = []
        capability_lower = capability.lower()
        for name, tool in self._tools.items():
            meta = tool.metadata
            # Check related entities
            if any(capability_lower in e.lower() for e in meta.related_entities):
                results.append(name)
                continue
            # Check example questions
            if any(capability_lower in q.lower() for q in meta.example_questions):
                results.append(name)
                continue
            # Check tool name
            if capability_lower in name.lower():
                results.append(name)
        return results

    def get_similar_tools(self, name: str) -> List[str]:
        """Get similar/overlapping tools for a given tool."""
        tool = self.get(name)
        return tool.metadata.similar_tools

    def get_contraindications(self, name: str) -> str:
        """Get contraindications (when NOT to use this tool)."""
        tool = self.get(name)
        return tool.metadata.contraindications

    def get_tool_dependencies(self, name: str) -> List[str]:
        """Get tools typically called before this one."""
        tool = self.get(name)
        return tool.metadata.tool_dependencies

    def estimate_latency(self, tool_names: List[str]) -> Dict[str, int]:
        """Estimate latency for a set of tools (p50)."""
        return {name: self.get_metadata(name).latency_p50_ms for name in tool_names}

    def estimate_tokens(self, tool_names: List[str]) -> Dict[str, int]:
        """Estimate output tokens for a set of tools."""
        return {name: self.get_metadata(name).estimated_output_tokens for name in tool_names}

    def validate_tool_args(self, name: str, args: Dict[str, Any]) -> BaseToolInput:
        """Validate tool arguments against input schema."""
        input_model = self.get_input_model(name)
        return input_model(**args)

    def validate_tool_result(self, name: str, result: Any) -> BaseToolOutput:
        """Validate tool result against output schema."""
        output_model = self.get_output_model(name)
        return output_model.model_validate(result)


# Global registry instance
_registry: Optional[ToolRegistry] = None


def get_tool_registry() -> ToolRegistry:
    """Get the global tool registry (singleton)."""
    global _registry
    if _registry is None:
        _registry = ToolRegistry()
    return _registry


def reset_tool_registry():
    """Reset the global registry (for testing)."""
    global _registry
    _registry = None