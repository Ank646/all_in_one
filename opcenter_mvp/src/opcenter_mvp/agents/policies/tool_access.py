
from typing import Dict, List, Any


# Tool allowlists per specialist
TOOL_ALLOWLISTS: dict[str, list[str]] = {
    # Investigation Agent: CDO, CLF, fields, methods, execution flow, queries
    "investigation": [
        # CDO tools
        "get_cdo",
        "search_cdos",
        "get_cdo_fields",
        "get_cdo_hierarchy",
        "get_cdo_methods",
        "get_cdos_by_table",
        "get_abstract_cdos",
        "get_root_cdos",
        "get_cdo_inheritance_tree",
        # CLF tools
        "get_clf",
        "search_clfs",
        "get_cdo_method",
        "get_event_clfs",
        "get_event_handlers",
        "find_similar_clfs",
        "get_clf_execution_flow",
        "find_clf_triggers",
        # Function tools
        "get_functions",
        "search_functions",
        "get_function_usage",
        "get_function_types",
        "get_clfs_by_function",
        # Database schema (for context)
        "get_table_schema",
        "search_tables",
        "get_cdo_to_table_mapping",
        "get_field_to_column_mapping",
        # Query tools
        "get_query",
        "search_queries",
        "get_queries_by_table",
        # Query execution
        "query_advanced",
        "query_adhoc",
        # Analysis
        "find_field_references",
        "find_cdo_references",
        # Search
        "global_search",
        "get_statistics",
        "list_enums",
        "list_available_enums",
        "query_cdo_info",
        # Validation
        "validate_clf",
    ],

    # Statistics Agent: Approved queries only
    "statistics": [
        "run_stats_query",  # Internal tool - uses approved query catalog
        "query_adhoc",      # Ad-hoc SQL for runtime_db target queries
    ],

    # RAG Agent: Knowledge retrieval only
    "rag": [
        "global_search",
        "get_statistics",
        "list_enums",
        "list_available_enums",
        "query_cdo_info",
        "search_cdos",
        "search_clfs",
        "search_functions",
        "search_queries",
        "get_query",
    ],
}


# Tools that are NEVER allowed for any specialist (blocked)
BLOCKED_TOOLS: list[str] = [
    # Designer mutations
    "add_clf_to_designer",
    "add_clfs_to_designer",
    "add_cdo_to_designer",
    "add_fields_to_designer",
    "add_method_to_cdo",
    "add_field_modification_to_designer",
    "import_xml",
    "add_method_to_designer",
    "add_query_to_designer",
    # Runtime mutations
    "execute_opcenter_api",
    "cancel_job",
    "cleanup_old_jobs",
    "query_adhoc",
    # Modeling tools
    "modeling_create",
    "modeling_update",
    "modeling_delete",
    "modeling_create_revision",
    "modeling_perform_event",
    # Other
    "save_opcenter_api_example",
]


APPROVAL_REQUIRED_TOOLS: list[str] = [
    "add_clf_to_designer",
    "add_clfs_to_designer",
    "add_cdo_to_designer",
    "add_fields_to_designer",
    "add_method_to_cdo",
    "add_field_modification_to_designer",
    "execute_opcenter_api",
    "modeling_create",
    "modeling_update",
    "modeling_delete",
    "modeling_create_revision",
    "modeling_perform_event",
    "import_xml",
    "query_adhoc",
]


def get_allowed_tools(specialist: str) -> list[str]:
    """Get allowed tools for a specialist."""
    return TOOL_ALLOWLISTS.get(specialist, [])


def is_tool_allowed(specialist: str, tool_name: str) -> bool:
    """Check if a tool is allowed for a specialist."""
    if tool_name in BLOCKED_TOOLS:
        return False
    if tool_name.startswith("modeling_"):
        return False
    allowed = get_allowed_tools(specialist)
    return tool_name in allowed


def filter_tools_for_specialist(
    all_tools: list[dict[str, Any]],
    specialist: str
) -> list[dict[str, Any]]:
    """Filter MCP tools to only those allowed for a specialist."""
    allowed_names = set(get_allowed_tools(specialist))
    return [t for t in all_tools if t["name"] in allowed_names]


def requires_approval(tool_name: str) -> bool:
    """Check if a tool requires explicit approval."""
    return tool_name in APPROVAL_REQUIRED_TOOLS