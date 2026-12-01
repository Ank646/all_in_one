"""
Tool Group Configuration for Opcenter MCP Server.

Defines which tools belong to configurable groups that can be enabled/disabled
via config/settings.json. Tools not in any group are always enabled (core).

Usage in settings.json:
    {
        "tool_groups": {
            "designer": false,
            "api_shopfloor": true,
            "api_modeling": true,
            "api_query": true,
            "cd_tools": false,
            "transaction_log": false
        }
    }
"""

from typing import Dict, List

# Tool groups that can be enabled/disabled via configuration
# Tools NOT listed here are considered "core" and always enabled
TOOL_GROUPS: Dict[str, List[str]] = {
    "designer": [
        "add_clfs_to_designer",
        "add_cdo_to_designer",
        "add_fields_to_designer",
        "add_method_to_designer",
        "add_query_to_designer",
        "add_field_modification_to_designer",
        "import_xml",
        "get_designer_config_status",
        "get_job_status",
        "get_job_result",
        "list_jobs",
        "cancel_job",
        "cleanup_old_jobs",
    ],
    "api_shopfloor": [
        "list_opcenter_apis",
        "get_opcenter_api_info",
        "build_opcenter_api_request",
        "execute_opcenter_api",
        "save_opcenter_api_example",
        "get_opcenter_api_stats",
    ],
    "api_modeling": [
        "modeling_list",
        "modeling_get",
        "modeling_create",
        "modeling_update",
        "modeling_delete",
        "modeling_create_revision",
        "modeling_perform_event",
    ],
    "api_query": [
        "query_advanced",
        "query_adhoc",
    ],
    "cd_tools": [
        "parse_cd_document",
    ],
    "transaction_log": [
        "analyze_transaction_log",
        "search_transaction_log",
        "compare_transaction_logs",
    ],
}


def get_tool_group(tool_name: str) -> str:
    """
    Get the group a tool belongs to.

    Args:
        tool_name: Name of the tool function

    Returns:
        Group name if tool is in a configurable group, "core" otherwise
    """
    for group_name, tools in TOOL_GROUPS.items():
        if tool_name in tools:
            return group_name
    return "core"


def get_all_groups() -> List[str]:
    """Get list of all configurable group names."""
    return list(TOOL_GROUPS.keys())
