"""
MCP Client for connecting to the Opcenter MCP server via stdio.
Uses the official MCP Python SDK (async methods run in event loop).
"""
import asyncio
import json
import logging
import os
import sys
import threading
import time
import warnings
from contextlib import asynccontextmanager
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Optional, List, Dict
from concurrent.futures import Future

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

from opcenter_mvp.config import load_config, load_tool_meta

logger = logging.getLogger(__name__)


# Read-only live modeling tools the agent may call. All other modeling_* (create/update/delete/
# revision/perform_event) are writes and stay blocked.
_READ_ONLY_MODELING = {"modeling_list", "modeling_get"}


@dataclass
class ToolResult:
    """Standardized tool call result."""
    ok: bool
    data: Any = None
    error: str = ""
    truncated: bool = False

    def to_xml(self, name: str) -> str:
        """Wrap result in XML tags for model consumption."""
        if self.ok:
            # Don't double-encode - if data is already a string, use as-is
            if isinstance(self.data, str):
                content = self.data
            else:
                content = json.dumps(self.data, ensure_ascii=False, indent=2)
        else:
            content = self.error

        if self.truncated:
            content += f"\n\n[TRUNCATED - output exceeded max chars]"

        return f'<tool_result name="{name}">\n{content}\n</tool_result>'


@dataclass
class ToolMeta:
    """Tool metadata from config/tool_meta.yaml."""
    group: str = ""
    read_only: bool = True
    requires_approval: bool = False
    async_job: bool = False
    llm_callable: bool = True
    cache_ttl_s: int = 300
    timeout_s: int = 60
    max_output_chars: int = 6000


class MCPClient:
    """Client for the Opcenter MCP server. Runs in a dedicated background thread with its own event loop."""

    def __init__(self, config: Optional[dict] = None):
        self.config = config or load_config()
        self.mcp_cfg = self.config.get("mcp_server", {})
        self._session: Optional[ClientSession] = None
        self._stdio_context = None
        self._read_stream = None
        self._write_stream = None
        self._tools: List[Dict[str, Any]] = []
        self._tool_meta: Dict[str, ToolMeta] = {}
        self._allowed_tools: set[str] = set()
        self._blocked_tools: set[str] = set()
        self._running = False
        self._loop: Optional[asyncio.AbstractEventLoop] = None
        self._thread: Optional[threading.Thread] = None
        self._startup_future: Optional[Future] = None
        self._initialize_allowed_tools()
        self._load_tool_meta()

    def _initialize_allowed_tools(self):
        """Define the allowed tool names for this version."""
        # Allowed read-only tools
        self._allowed_tools = {
            # CDO
            "get_cdo", "search_cdos", "get_cdo_hierarchy", "get_cdo_fields",
            "get_cdo_methods", "get_cdos_by_table", "get_abstract_cdos",
            "get_root_cdos", "get_cdo_inheritance_tree",
            # CLF
            "get_clf", "search_clfs", "get_cdo_method", "get_event_clfs",
            "get_event_handlers",
            # Functions
            "get_functions", "search_functions", "get_function_usage",
            "get_function_types", "get_clfs_by_function",
            # Database schema
            "get_table_schema", "search_tables", "get_cdo_to_table_mapping",
            "get_field_to_column_mapping", "get_table_types", "get_table_categories",
            "get_tables_by_category",
            # Queries
            "get_query", "search_queries", "get_queries_by_table",
            "query_advanced",  # read-only query execution
            "query_adhoc",     # ad-hoc SQL execution (live server)
            # Live modeling READS only (write modeling_* tools stay blocked)
            "modeling_list", "modeling_get",
            # Analysis
            "find_field_references", "find_cdo_references", "find_clf_triggers",
            "get_clf_execution_flow", "find_similar_clfs",
            # Search
            "global_search", "get_statistics", "list_enums", "list_available_enums",
            "query_cdo_info",
            # Transaction log analysis (read-only)
            "analyze_transaction_log",
            "search_transaction_log",
            "compare_transaction_logs",
            # Opcenter API (read-only)
            "list_opcenter_apis",
            "get_opcenter_api_info",
            "build_opcenter_api_request",
            "get_opcenter_api_stats",
            # CD document parser (read-only, folder-restricted enforced in executor)
            "parse_cd_document",
            # Designer config status (read-only)
            "get_designer_config_status",
            # Authoring (check only)
            "validate_clf",
            # Jobs (read)
            "get_job_status", "get_job_result", "list_jobs",
        }

        # Blocked tools - never exposed to model
        self._blocked_tools = {
            "add_clf_to_designer", "add_clfs_to_designer", "add_cdo_to_designer",
            "add_fields_to_designer", "add_method_to_cdo",
            "add_field_modification_to_designer",
            "execute_opcenter_api", "cancel_job", "cleanup_old_jobs",
            # modeling_* tools (pattern)
        }

        # Tool parameter schemas (since FastMCP doesn't provide them properly)
        self._tool_schemas = {
            "get_cdo": {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "description": "CDO name (e.g., 'Container', 'MoveIn', 'Product')"},
                    "include_description": {"type": "boolean", "description": "Include description field (default True)", "default": True}
                },
                "required": ["name"]
            },
            "search_cdos": {
                "type": "object",
                "properties": {
                    "pattern": {"type": "string", "description": "Search pattern (e.g., 'Container', 'Move%', '%Data%')"},
                    "include_description": {"type": "boolean", "description": "Also search in description field", "default": True},
                    "names_only": {"type": "boolean", "description": "Return only CDO names (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip (pagination)", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results (default 50)", "default": 50}
                },
                "required": ["pattern"]
            },
            "get_cdo_hierarchy": {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "description": "CDO name"}
                },
                "required": ["name"]
            },
            "get_cdo_fields": {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "description": "CDO name"},
                    "include_inherited": {"type": "boolean", "description": "Include fields from parent CDOs", "default": False},
                    "fields_only": {"type": "boolean", "description": "Return only field name, type, is_list, is_inherited (default False)", "default": False},
                    "include_methods": {"type": "boolean", "description": "Include event/method bindings for each field (default True)", "default": True}
                },
                "required": ["name"]
            },
            "get_cdo_methods": {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "description": "CDO name"},
                    "include_inherited": {"type": "boolean", "description": "Include methods from parent CDOs", "default": False},
                    "include_field_methods": {"type": "boolean", "description": "Include field-level methods (default False)", "default": False}
                },
                "required": ["name"]
            },
            "get_cdos_by_table": {
                "type": "object",
                "properties": {
                    "table_name": {"type": "string", "description": "Database table name"}
                },
                "required": ["table_name"]
            },
            "get_abstract_cdos": {
                "type": "object",
                "properties": {
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": []
            },
            "get_root_cdos": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "get_cdo_inheritance_tree": {
                "type": "object",
                "properties": {
                    "root_cdo": {"type": "string", "description": "Starting CDO (defaults to BaseObject)"},
                    "max_depth": {"type": "integer", "description": "Maximum depth (default 2)", "default": 2}
                },
                "required": []
            },
            "get_clf": {
                "type": "object",
                "properties": {
                    "clf_name": {"type": "string", "description": "CLF name (e.g., 'MoveIn_Execute', 'ShopFloor_AfterCommit')"},
                    "include_code": {"type": "boolean", "description": "Include pseudo-code generation (default True)", "default": True},
                    "include_description": {"type": "boolean", "description": "Include description fields (default True)", "default": True}
                },
                "required": ["clf_name"]
            },
            "search_clfs": {
                "type": "object",
                "properties": {
                    "pattern": {"type": "string", "description": "Search pattern (e.g., 'MoveIn%', '%Execute%')"},
                    "clf_type": {"type": "string", "description": "Filter by CLF type (e.g., 'ServiceProcessing', 'DataMethod')"},
                    "include_description": {"type": "boolean", "description": "Also search in description field", "default": True},
                    "names_only": {"type": "boolean", "description": "Return only CLF names (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 50}
                },
                "required": ["pattern"]
            },
            "get_cdo_method": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "CDO name (e.g., 'MoveIn', 'Container')"},
                    "method_name": {"type": "string", "description": "Method name (from CLFEventMap.Name)"},
                    "include_code": {"type": "boolean", "description": "Include CLF pseudo-code (default True)", "default": True},
                    "include_description": {"type": "boolean", "description": "Include description fields (default True)", "default": True}
                },
                "required": ["cdo_name", "method_name"]
            },
            "get_event_clfs": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "CDO name"},
                    "event_name": {"type": "string", "description": "Event name (e.g., 'Initialize', 'Execute', 'Validate')"},
                    "include_inherited": {"type": "boolean", "description": "Include CLFs from parent CDOs", "default": False}
                },
                "required": ["cdo_name", "event_name"]
            },
            "get_event_handlers": {
                "type": "object",
                "properties": {
                    "event_name": {"type": "string", "description": "Event name (e.g., 'Initialize', 'Validate', 'Execute')"},
                    "cdo_name": {"type": "string", "description": "Filter by CDO name"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": []
            },
            "get_functions": {
                "type": "object",
                "properties": {
                    "names": {"type": "string", "description": "Function name(s) - single name or comma-separated (e.g., 'if' or 'if,call,map')"},
                    "include_description": {"type": "boolean", "description": "Include description fields (default True)", "default": True},
                    "include_parameters": {"type": "boolean", "description": "Include parameter definitions (default True)", "default": True}
                },
                "required": ["names"]
            },
            "search_functions": {
                "type": "object",
                "properties": {
                    "pattern": {"type": "string", "description": "Search pattern (e.g., 'Get%', '%Container%')"},
                    "type_name": {"type": "string", "description": "Filter by function type"},
                    "include_description": {"type": "boolean", "description": "Also search in description field", "default": True},
                    "names_only": {"type": "boolean", "description": "Return only function names (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 50}
                },
                "required": ["pattern"]
            },
            "get_function_usage": {
                "type": "object",
                "properties": {
                    "names": {"type": "string", "description": "Comma-separated function names"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": ["names"]
            },
            "get_function_types": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "get_clfs_by_function": {
                "type": "object",
                "properties": {
                    "names": {"type": "string", "description": "Comma-separated function names"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": ["names"]
            },
            "get_table_schema": {
                "type": "object",
                "properties": {
                    "table_name": {"type": "string", "description": "Database table name"},
                    "include_columns": {"type": "boolean", "description": "Include column definitions (default True)", "default": True},
                    "include_indexes": {"type": "boolean", "description": "Include index definitions (default True)", "default": True},
                    "columns_full": {"type": "boolean", "description": "Include full column details (default True)", "default": True},
                    "indexes_full": {"type": "boolean", "description": "Include full index details (default True)", "default": True}
                },
                "required": ["table_name"]
            },
            "search_tables": {
                "type": "object",
                "properties": {
                    "pattern": {"type": "string", "description": "Search pattern (e.g., 'Container%', '%History%')"},
                    "names_only": {"type": "boolean", "description": "Return only table names (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 50}
                },
                "required": ["pattern"]
            },
            "get_cdo_to_table_mapping": {
                "type": "object",
                "properties": {
                    "class_name": {"type": "string", "description": "Class/CDO name"}
                },
                "required": ["class_name"]
            },
            "get_field_to_column_mapping": {
                "type": "object",
                "properties": {
                    "class_name": {"type": "string", "description": "Class/CDO name"},
                    "field_name": {"type": "string", "description": "Field name"}
                },
                "required": ["class_name", "field_name"]
            },
            "get_table_types": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "get_table_categories": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "get_tables_by_category": {
                "type": "object",
                "properties": {
                    "category_name": {"type": "string", "description": "Category name/description"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": ["category_name"]
            },
            "get_query": {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "description": "Query name"},
                    "include_description": {"type": "boolean", "description": "Include description field (default True)", "default": True},
                    "include_sql": {"type": "boolean", "description": "Include SQL text (default True)", "default": True},
                    "include_parameters": {"type": "boolean", "description": "Include parameter definitions (default True)", "default": True}
                },
                "required": ["name"]
            },
            "search_queries": {
                "type": "object",
                "properties": {
                    "pattern": {"type": "string", "description": "Search pattern (e.g., 'Get%', '%Container%')"},
                    "type_name": {"type": "string", "description": "Filter by query type"},
                    "include_description": {"type": "boolean", "description": "Also search in description field", "default": True},
                    "names_only": {"type": "boolean", "description": "Return only query names (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 50}
                },
                "required": ["pattern"]
            },
            "get_queries_by_table": {
                "type": "object",
                "properties": {
                    "table_name": {"type": "string", "description": "Table name to search for in query SQL"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 50}
                },
                "required": ["table_name"]
            },
            "query_advanced": {
                "type": "object",
                "properties": {
                    "query_name": {"type": "string", "description": "Name of the query (e.g., 'GetEmployeesByRole')"},
                    "query_type": {"type": "string", "description": "'system' for Designer queries, 'user' for user queries", "default": "system"},
                    "parameters_json": {"type": "string", "description": "Optional JSON array of parameters"},
                    "dry_run": {"type": "boolean", "description": "If True, show request details without executing", "default": False}
                },
                "required": ["query_name"]
            },
            "query_adhoc": {
                "type": "object",
                "properties": {
                    "query_text": {"type": "string", "description": "SQL query text (e.g., 'SELECT ContainerId, ContainerName FROM Container')"},
                    "parameters_json": {"type": "string", "description": "Optional JSON array of parameters"},
                    "max_rows": {"type": "integer", "description": "Maximum rows to return", "default": 100},
                    "dry_run": {"type": "boolean", "description": "If True, show request details without executing", "default": False}
                },
                "required": ["query_text"]
            },
            "find_field_references": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "CDO name"},
                    "field_name": {"type": "string", "description": "Field name"},
                    "category": {"type": "string", "description": "Filter to specific category - 'clfs' or 'queries'"},
                    "count_only": {"type": "boolean", "description": "Return only counts (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum results per category", "default": 100}
                },
                "required": ["cdo_name", "field_name"]
            },
            "find_cdo_references": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "CDO name"},
                    "category": {"type": "string", "description": "Filter to specific category - 'children', 'fields', 'events', 'params'"},
                    "count_only": {"type": "boolean", "description": "Return only counts (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum results per category", "default": 100}
                },
                "required": ["cdo_name"]
            },
            "find_clf_triggers": {
                "type": "object",
                "properties": {
                    "clf_name": {"type": "string", "description": "CLF name"},
                    "trigger_type": {"type": "string", "description": "Filter to specific type - 'events' or 'derived'"},
                    "count_only": {"type": "boolean", "description": "Return only counts (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum number of results", "default": 100}
                },
                "required": ["clf_name"]
            },
            "get_clf_execution_flow": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "CDO name"},
                    "method_name": {"type": "string", "description": "Method name (CLFEventMap.Name)"},
                    "max_depth": {"type": "integer", "description": "Maximum depth to trace (default 2)", "default": 2}
                },
                "required": ["cdo_name", "method_name"]
            },
            "find_similar_clfs": {
                "type": "object",
                "properties": {
                    "clf_name": {"type": "string", "description": "CLF name to compare"},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum results", "default": 20}
                },
                "required": ["clf_name"]
            },
            "global_search": {
                "type": "object",
                "properties": {
                    "keyword": {"type": "string", "description": "Search keyword"},
                    "entity_types": {"type": "string", "description": "Comma-separated types: cdo,clf,function,query,table"},
                    "count_only": {"type": "boolean", "description": "Return only counts per category (default False)", "default": False},
                    "names_only": {"type": "boolean", "description": "Return only names per category (default False)", "default": False},
                    "offset": {"type": "integer", "description": "Number of results to skip", "default": 0},
                    "limit": {"type": "integer", "description": "Maximum results per entity type", "default": 20}
                },
                "required": ["keyword"]
            },
            "get_statistics": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "get_cdo_inheritance_tree": {
                "type": "object",
                "properties": {
                    "root_cdo": {"type": "string", "description": "Starting CDO (defaults to BaseObject)"},
                    "max_depth": {"type": "integer", "description": "Maximum depth (default 2)", "default": 2}
                },
                "required": []
            },
            "list_enums": {
                "type": "object",
                "properties": {
                    "enum_name": {"type": "string", "description": "Enum table name"}
                },
                "required": ["enum_name"]
            },
            "list_available_enums": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "query_cdo_info": {
                "type": "object",
                "properties": {
                    "cdo_name": {"type": "string", "description": "Name of CDO to query"}
                },
                "required": ["cdo_name"]
            },
            "analyze_transaction_log": {
                "type": "object",
                "properties": {
                    "file_path": {"type": "string", "description": "Absolute path to the transaction log file"},
                    "include_request": {"type": "boolean", "description": "Include request XML (default True)", "default": True},
                    "include_response": {"type": "boolean", "description": "Include response XML (default True)", "default": True},
                    "include_trace": {"type": "boolean", "description": "Include execution trace (default False)", "default": False},
                    "trace_limit": {"type": "integer", "description": "Max trace entries when include_trace=True", "default": 500}
                },
                "required": ["file_path"]
            },
            "search_transaction_log": {
                "type": "object",
                "properties": {
                    "file_path": {"type": "string", "description": "Absolute path to the transaction log file"},
                    "clf_name": {"type": "string", "description": "Trace a specific CLF"},
                    "function_name": {"type": "string", "description": "Filter by function name (e.g., 'setfieldex', 'throw')"},
                    "parameter_pattern": {"type": "string", "description": "Filter by parameter name pattern"},
                    "value_pattern": {"type": "string", "description": "Filter by value pattern"},
                    "include_nested": {"type": "boolean", "description": "Include nested CLF/CDO executions", "default": False},
                    "limit": {"type": "integer", "description": "Max results", "default": 100}
                },
                "required": ["file_path"]
            },
            "compare_transaction_logs": {
                "type": "object",
                "properties": {
                    "log_path_1": {"type": "string", "description": "Path to first transaction log"},
                    "log_path_2": {"type": "string", "description": "Path to second transaction log"}
                },
                "required": ["log_path_1", "log_path_2"]
            },
            "list_opcenter_apis": {
                "type": "object",
                "properties": {
                    "filter": {"type": "string", "description": "Optional pattern to filter by (e.g., 'Rack', 'Move')"}
                },
                "required": []
            },
            "get_opcenter_api_info": {
                "type": "object",
                "properties": {
                    "api_name": {"type": "string", "description": "Name of the API (e.g., 'TI_RackIn')"}
                },
                "required": ["api_name"]
            },
            "build_opcenter_api_request": {
                "type": "object",
                "properties": {
                    "api_name": {"type": "string", "description": "API name (e.g., 'TI_RackIn')"},
                    "params_json": {"type": "string", "description": "JSON string of flat parameters"},
                    "extra_fields_json": {"type": "string", "description": "Optional JSON string of extra fields to merge"}
                },
                "required": ["api_name", "params_json"]
            },
            "get_opcenter_api_stats": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "parse_cd_document": {
                "type": "object",
                "properties": {
                    "document_path": {"type": "string", "description": "Absolute path to the .docx file"},
                    "content_types": {"type": "array", "items": {"type": "string"}, "description": "Types to extract: cdos, clfs, queries, mappings, all"},
                    "offset": {"type": "integer", "description": "Skip first N items per type", "default": 0},
                    "limit": {"type": "integer", "description": "Max items per type", "default": 10},
                    "brief": {"type": "boolean", "description": "Return brief summaries only", "default": False}
                },
                "required": ["document_path"]
            },
            "get_designer_config_status": {
                "type": "object",
                "properties": {},
                "required": []
            },
            "validate_clf": {
                "type": "object",
                "properties": {
                    "clf_code": {"type": "string", "description": "The CLF code body to validate"}
                },
                "required": ["clf_code"]
            },
            "get_job_status": {
                "type": "object",
                "properties": {
                    "job_id": {"type": "string", "description": "The job identifier"}
                },
                "required": ["job_id"]
            },
            "get_job_result": {
                "type": "object",
                "properties": {
                    "job_id": {"type": "string", "description": "The job identifier"},
                    "delete_after": {"type": "boolean", "description": "Remove job from memory after retrieval", "default": False}
                },
                "required": ["job_id"]
            },
            "list_jobs": {
                "type": "object",
                "properties": {
                    "job_type": {"type": "string", "description": "Filter by job type"},
                    "status": {"type": "string", "description": "Filter by status"},
                    "limit": {"type": "integer", "description": "Maximum jobs to return", "default": 50}
                },
                "required": []
            },
        }

    def _load_tool_meta(self):
        """Load tool metadata from config/tool_meta.yaml."""
        meta = load_tool_meta()
        for tool_name, spec in meta.items():
            self._tool_meta[tool_name] = ToolMeta(
                group=spec.get("group", ""),
                read_only=spec.get("read_only", True),
                requires_approval=spec.get("requires_approval", False),
                async_job=spec.get("async_job", False),
                llm_callable=spec.get("llm_callable", True),
                cache_ttl_s=spec.get("cache_ttl_s", 300),
                timeout_s=spec.get("timeout_s", 60),
                max_output_chars=spec.get("max_output_chars", 6000),
            )

    def get_tool_meta(self, name: str) -> ToolMeta:
        """Get metadata for a tool (with safe defaults for unknown tools)."""
        if name in self._tool_meta:
            return self._tool_meta[name]
        # Unknown tool: safe defaults (mutating, not llm_callable)
        logger.warning("Tool '%s' not in tool_meta.yaml - using safe defaults (mutating, not llm_callable)", name)
        return ToolMeta(read_only=False, llm_callable=False)

    def is_llm_callable(self, name: str) -> bool:
        """Check if a tool can be called by the LLM."""
        if name in self._blocked_tools:
            return False
        if name.startswith("modeling_") and name not in _READ_ONLY_MODELING:
            return False
        if name in _READ_ONLY_MODELING:
            return True
        return self.get_tool_meta(name).llm_callable

    def is_read_only(self, name: str) -> bool:
        """Check if a tool is read-only."""
        if name in self._blocked_tools:
            return False
        if name in _READ_ONLY_MODELING:
            return True
        if name.startswith("modeling_"):
            return False
        return self.get_tool_meta(name).read_only

    def _start_loop(self):
        """Start the dedicated event loop in a background thread."""
        if self._loop is not None and self._thread is not None and self._thread.is_alive():
            return self._loop

        self._startup_future = Future()

        def run_loop():
            self._loop = asyncio.new_event_loop()
            asyncio.set_event_loop(self._loop)
            try:
                self._loop.run_forever()
            finally:
                # Clean up
                pass

        self._thread = threading.Thread(target=run_loop, daemon=True, name="mcp-client-loop")
        self._thread.start()

        # Wait for loop to be ready
        while self._loop is None:
            time.sleep(0.01)

        return self._loop

    def _run_async(self, coro) -> Any:
        """Run an async coroutine on the persistent client loop."""
        loop = self._start_loop()
        future = asyncio.run_coroutine_threadsafe(coro, loop)
        return future.result()

    async def _run_async_awaitable(self, coro) -> Any:
        """Run an async coroutine and return an awaitable for FastAPI."""
        loop = self._start_loop()
        future = asyncio.run_coroutine_threadsafe(coro, loop)
        # Wrap in asyncio.wrap_future so it can be awaited directly in FastAPI
        return await asyncio.wrap_future(future)

    async def start_async(self) -> None:
        """Start the MCP server and initialize session (async version)."""
        if self._running and self._session is not None:
            return

        from pathlib import Path

        command = self.mcp_cfg.get("command", "python")
        args = self.mcp_cfg.get("args", ["-m", "opcenter_mcp.server"])
        cwd = self.mcp_cfg.get("cwd", "")
        env = self.mcp_cfg.get("env", {})

        # Prepare environment
        full_env = os.environ.copy()
        full_env.update(env)

        # Resolve cwd
        if cwd:
            cwd_path = Path(cwd)
            if not cwd_path.is_absolute():
                # Relative to config file location
                config_path = Path(__file__).parent.parent.parent / "config.yaml"
                cwd_path = config_path.parent / cwd
        else:
            cwd_path = None

        # Ensure PYTHONPATH is absolute if provided
        if "PYTHONPATH" in full_env:
            pypath = Path(full_env["PYTHONPATH"])
            if not pypath.is_absolute() and cwd_path:
                full_env["PYTHONPATH"] = str(cwd_path / pypath)

        logger.info("Starting MCP server: %s %s", command, " ".join(args))

        sqlite_path = self.mcp_cfg.get("sqlite_path", "")
        if sqlite_path:
            exists = Path(sqlite_path).exists()
            logger.info("SQLite path: %s (exists=%s)", sqlite_path, exists)
        else:
            logger.warning("No sqlite_path configured in mcp_server settings")

        server_params = StdioServerParameters(
            command=command,
            args=args,
            cwd=str(cwd_path) if cwd_path else None,
            env=full_env,
        )

        self._stdio_context = stdio_client(server_params)
        self._read_stream, self._write_stream = await self._stdio_context.__aenter__()

        self._session = ClientSession(self._read_stream, self._write_stream)
        await self._session.__aenter__()
        await self._session.initialize()

        # List tools
        await self._refresh_tools_async()

        self._running = True
        if self._startup_future and not self._startup_future.done():
            self._startup_future.set_result(True)

    def start(self) -> None:
        """Start the MCP server and initialize session (sync version)."""
        self._run_async(self.start_async())

    async def health_check_async(self) -> bool:
        """Check if MCP connection is healthy."""
        if not self._running or self._session is None:
            return False
        try:
            # Try a lightweight call
            await self._session.list_tools()
            return True
        except Exception as e:
            logger.warning("MCP health check failed: %s", e)
            return False

    def health_check(self) -> bool:
        """Sync health check."""
        return self._run_async(self.health_check_async())

    async def reconnect_async(self) -> bool:
        """Attempt to reconnect to MCP server."""
        logger.info("Attempting MCP reconnect...")
        await self.stop_async()
        await asyncio.sleep(1)
        try:
            await self.start_async()
            return True
        except Exception as e:
            logger.error("MCP reconnect failed: %s", e)
            return False

    def reconnect(self) -> bool:
        """Sync reconnect."""
        return self._run_async(self.reconnect_async())

    async def _refresh_tools_async(self):
        """Fetch and filter available tools from server (async)."""
        if not self._session:
            return

        result = await self._session.list_tools()
        all_tools = result.tools

        # Filter to allowed tools only
        self._tools = []
        for tool in all_tools:
            if tool.name in self._allowed_tools:
                # Use predefined schema if available, otherwise fall back to MCP schema
                schema = self._tool_schemas.get(tool.name)
                if schema is None:
                    schema = getattr(tool, 'parameters', None) or getattr(tool, 'inputSchema', None)
                self._tools.append({
                    "name": tool.name,
                    "description": tool.description or "",
                    "parameters": schema or {"type": "object", "properties": {}},
                })
            elif tool.name in self._blocked_tools or (tool.name.startswith("modeling_")
                                                     and tool.name not in _READ_ONLY_MODELING):
                logger.debug("Blocking tool: %s", tool.name)
            else:
                logger.debug("Unknown tool from server (not in allow/block list): %s", tool.name)

        logger.info("Loaded %d allowed tools from MCP server", len(self._tools))

    def list_tools(self) -> List[Dict[str, Any]]:
        """Return list of allowed tools with descriptions and schemas."""
        return self._tools

    async def list_tools_async(self) -> List[Dict[str, Any]]:
        """Async version for FastAPI."""
        return await self._run_async_awaitable(self._list_tools_async_impl())

    async def _list_tools_async_impl(self) -> List[Dict[str, Any]]:
        return self._tools

    async def call_tool_async(self, name: str, args: dict[str, Any], timeout: Optional[float] = None) -> ToolResult:
        """Call a tool on the MCP server (async version)."""
        if not self._session:
            return ToolResult(ok=False, error="MCP session not initialized. Call start() first.")

        if not self.is_llm_callable(name):
            return ToolResult(ok=False, error=f"Tool '{name}' is not allowed or not available")

        tool_timeout = timeout or self.mcp_cfg.get("tool_timeout", 60)
        max_chars = self.mcp_cfg.get("max_tool_output_chars", 6000)

        async def _call():
            # Call tool with timeout
            start = time.time()
            result = await self._session.call_tool(name, args, read_timeout_seconds=tool_timeout)
            elapsed = time.time() - start

            # Extract data from result
            data = None
            if result.content:
                # MCP returns list of content blocks
                for block in result.content:
                    if block.type == "text":
                        data = block.text
                        break
                    elif block.type == "json":
                        data = block.json
                        break

            # Never cut structured (JSON) results mid-document - that silently produced
            # partial field lists / invalid JSON. Parse JSON text; the orchestrator renders
            # it within a token budget and marks partial output explicitly.
            # Plain text is only capped at a hard safety limit.
            truncated = False
            if isinstance(data, str):
                stripped = data.lstrip()
                if stripped[:1] in ("{", "["):
                    try:
                        data = json.loads(data)
                    except json.JSONDecodeError:
                        pass
            hard_cap = max(max_chars, 2_000_000)
            if isinstance(data, str) and len(data) > hard_cap:
                data = data[:hard_cap]
                truncated = True

            logger.debug("Tool %s completed in %.2fs (truncated=%s)", name, elapsed, truncated)
            return ToolResult(ok=True, data=data, truncated=truncated)

        try:
            return await _call()
        except Exception as e:
            logger.error("Tool %s failed: %s", name, e)
            return ToolResult(ok=False, error=str(e))

    def call_tool(self, name: str, args: dict[str, Any], timeout: Optional[float] = None) -> ToolResult:
        """Call a tool on the MCP server (sync version)."""
        return self._run_async(self.call_tool_async(name, args, timeout))

    async def stop_async(self) -> None:
        """Stop the MCP session and server process (async)."""
        if self._session:
            try:
                await self._session.__aexit__(None, None, None)
            except Exception:
                pass
            self._session = None

        if self._stdio_context:
            try:
                await self._stdio_context.__aexit__(None, None, None)
            except Exception:
                pass

        self._running = False

    def stop(self) -> None:
        """Stop the MCP session and server process (sync)."""
        self._run_async(self.stop_async())

        # Stop the event loop
        if self._loop and self._loop.is_running():
            self._loop.call_soon_threadsafe(self._loop.stop)
        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=5)
        self._loop = None
        self._thread = None

    def __enter__(self):
        self.start()
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.stop()


# Async context manager for FastAPI lifespan
@asynccontextmanager
async def mcp_client_lifespan(config: Optional[dict] = None):
    """FastAPI lifespan context manager for MCP client."""
    client = MCPClient(config)
    try:
        await client.start_async()
        yield client
    finally:
        await client.stop_async()


# Module-level convenience functions (backward compatibility)
_client: Optional[MCPClient] = None


def get_client(config: Optional[dict] = None) -> MCPClient:
    """Get or create the global MCP client."""
    global _client
    if _client is None or config is not None:
        _client = MCPClient(config)
    return _client


def list_tools(config: Optional[dict] = None) -> list[dict[str, Any]]:
    """List available tools (starts client if needed)."""
    client = get_client(config)
    if not client._session:
        client.start()
    return client.list_tools()


def call_tool(name: str, args: dict[str, Any], config: Optional[dict] = None, timeout: Optional[float] = None) -> ToolResult:
    """Call a tool (starts client if needed)."""
    client = get_client(config)
    if not client._session:
        client.start()
    return client.call_tool(name, args, timeout)