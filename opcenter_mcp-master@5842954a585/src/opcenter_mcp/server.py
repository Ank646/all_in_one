"""
Opcenter Codebase MCP Server

An MCP server that provides tools for Claude Code to understand and work with
the Opcenter MES codebase. Exposes CDO, CLF, Function, Query, Database, and
Analysis tools for development, coding, and architecture tasks.

Usage:
    python -m opcenter_mcp.server

Or add to Claude Code MCP settings.
"""

import os
import json
from typing import Any, Optional, List
from mcp.server.fastmcp import FastMCP

from .core.db import Database
from .tools import (
    CDOTools,
    CLFTools,
    FunctionTools,
    DatabaseSchemaTools,
    QueryTools,
    AnalysisTools,
    SearchTools,
)
from .tools.transaction_log import TransactionLogTools
from .authoring import CLFAuthoringTools
from .cd_parser import CDParserTools
from .jobs import job_manager, JobStatus
from .xml_generator import query_cdo_structure
from .db_sync import MdbWatcherService
from .config import settings
from .tool_groups import TOOL_GROUPS, get_all_groups

# Import Opcenter API tools
import sys
from pathlib import Path
# Add opcenter_api to path if needed
_api_path = Path(__file__).parent.parent / "opcenter_api"
if _api_path.exists() and str(_api_path.parent) not in sys.path:
    sys.path.insert(0, str(_api_path.parent))

try:
    from opcenter_api import OpcenterAPITools, ModelingAPITools, QueryAPITools
    _api_tools_available = True
    _modeling_tools_available = True
    _query_tools_available = True
except ImportError:
    _api_tools_available = False
    _modeling_tools_available = False
    _query_tools_available = False

# Initialize MCP server
mcp = FastMCP("opcenter-codebase")


def register_tool(group: str):
    """
    Decorator that registers a tool only if its group is enabled.

    Tools in disabled groups are not exposed to MCP clients.
    This allows selective tool exposure via config/settings.json.

    Args:
        group: Tool group name (e.g., 'designer', 'api')

    Usage:
        @register_tool("designer")
        def add_cdo_to_designer(...):
            ...
    """
    def decorator(func):
        if settings.is_group_enabled(group):
            return mcp.tool()(func)
        return func  # Don't register, function exists but not exposed
    return decorator


# Database paths from config/settings.json
DB_PATH = settings.sqlite_path
MDB_PATH = settings.mdb_path


def get_tools():
    """Initialize database and tool instances using singleton Database."""
    # Use singleton to ensure consistent connection management
    # and proper coordination with MDB watcher
    db = Database.get_instance(DB_PATH)
    return {
        'cdo': CDOTools(db),
        'clf': CLFTools(db),
        'function': FunctionTools(db),
        'database': DatabaseSchemaTools(db),
        'query': QueryTools(db),
        'analysis': AnalysisTools(db),
        'search': SearchTools(db),
        'authoring': CLFAuthoringTools(),
        'cd_parser': CDParserTools(),
        'txn_log': TransactionLogTools(),
    }


# Singleton for API tools (doesn't depend on database)
_api_tools_instance = None


def get_api_tools():
    """Get or create the OpcenterAPITools instance."""
    global _api_tools_instance
    if _api_tools_instance is None and _api_tools_available:
        _api_tools_instance = OpcenterAPITools()
    return _api_tools_instance


def to_json(data: Any) -> str:
    """Convert data to JSON string for MCP response."""
    return json.dumps(data, indent=2, default=str)


# =============================================================================
# CDO Tools - Configurable Data Objects (Business Objects)
# =============================================================================

@mcp.tool()
def get_cdo(name: str, include_description: bool = True) -> str:
    """
    Get a CDO (Configurable Data Object) definition by name.

    CDOs are business objects in Opcenter (e.g., Container, Product, MoveIn).
    - Data CDOs: Persistent entities (Container, Product, Workflow)
    - Service CDOs: Units of work (MoveIn, CollectData, ProductMaint)

    Args:
        name: CDO name (e.g., 'Container', 'MoveIn', 'Product')
        include_description: Include description field (default True)

    Returns:
        JSON with CDO definition including parent, description, and table mapping
    """
    tools = get_tools()
    result = tools['cdo'].get_cdo(name, include_description)
    return to_json(result)


@mcp.tool()
def search_cdos(
    pattern: str,
    include_description: bool = True,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 50
) -> str:
    """
    Search for CDOs by name or description pattern.

    Args:
        pattern: Search pattern (e.g., 'Container', 'Move%', '%Data%')
        include_description: Also search in description field
        names_only: Return only CDO names (default False). Significantly reduces tokens.
        offset: Number of results to skip (pagination)
        limit: Maximum number of results (default 50)

    Returns:
        JSON list of matching CDO definitions, or list of CDO names if names_only=True
    """
    tools = get_tools()
    result = tools['cdo'].search_cdos(pattern, include_description, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_cdo_hierarchy(name: str) -> str:
    """
    Get the inheritance hierarchy for a CDO.

    CDOs support inheritance - child CDOs inherit fields and methods from parents.

    Args:
        name: CDO name

    Returns:
        JSON with ancestors (parent chain) and child CDOs
    """
    tools = get_tools()
    result = tools['cdo'].get_cdo_hierarchy(name)
    return to_json(result)


@mcp.tool()
def get_cdo_fields(
    name: str,
    include_inherited: bool = False,
    fields_only: bool = False,
    include_methods: bool = True
) -> str:
    """
    Get all fields of a CDO.

    Fields are data elements associated with a CDO:
    - Simple types: String, Integer, Decimal, Boolean, Timestamp
    - Complex types: Object (reference to another CDO)
    - Can be Scalar or List

    Args:
        name: CDO name
        include_inherited: Include fields from parent CDOs
        fields_only: Return only field name, type, is_list, is_inherited (default False).
                    Significantly reduces tokens by omitting descriptions, DB mappings, constraints.
        include_methods: Include event/method bindings for each field (default True).
                       Shows which CLFs are triggered by field events like OnGetValue, SelectValuesEx, etc.

    Returns:
        JSON list of field definitions with types, constraints, DB mappings, and method bindings
    """
    tools = get_tools()
    result = tools['cdo'].get_cdo_fields(name, include_inherited, fields_only, include_methods)
    return to_json(result)


@mcp.tool()
def get_cdo_methods(
    name: str,
    include_inherited: bool = False,
    include_field_methods: bool = False
) -> str:
    """
    Get all methods attached to a CDO via event mappings.

    Methods are delegates that reference CLFs:
    - Triggered by events (Initialize, Validate, Execute, etc.)
    - Called directly from client applications or other CLFs

    Args:
        name: CDO name
        include_inherited: Include methods from parent CDOs
        include_field_methods: Include field-level methods (default False).
                              If True, returns both CDO and field methods with 'field' indicator.
                              If False, returns only CDO-level methods.

    Returns:
        JSON list of methods with event bindings and CLF references.
        Each method includes 'method_type' ('cdo' or 'field') and 'field' name if field-level.
    """
    tools = get_tools()
    result = tools['cdo'].get_cdo_methods(name, include_inherited, include_field_methods)
    return to_json(result)


@mcp.tool()
def get_cdos_by_table(table_name: str) -> str:
    """
    Find all CDOs that map to a specific database table.

    Args:
        table_name: Database table name

    Returns:
        JSON list of CDOs using this table
    """
    tools = get_tools()
    result = tools['cdo'].get_cdos_by_table(table_name)
    return to_json(result)


@mcp.tool()
def get_abstract_cdos(offset: int = 0, limit: int = 100) -> str:
    """
    Get all abstract CDOs (base definitions that cannot be instantiated).

    Args:
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of abstract CDO definitions
    """
    tools = get_tools()
    result = tools['cdo'].get_abstract_cdos(offset, limit)
    return to_json(result)


@mcp.tool()
def get_root_cdos() -> str:
    """
    Get all root CDOs (CDOs with no parent).

    Root CDOs are the top of the inheritance hierarchy.

    Returns:
        JSON list of root CDO definitions with child counts
    """
    tools = get_tools()
    result = tools['cdo'].get_root_cdos()
    return to_json(result)


# =============================================================================
# CLF Tools - Configurable Logic Flows (Business Logic)
# =============================================================================

@mcp.tool()
def get_clf(
    clf_name: str,
    include_code: bool = True,
    include_description: bool = True
) -> str:
    """
    Get a CLF (Configurable Logic Flow) definition with its function sequence.

    A CLF is a sequence of functions performing business logic tasks.
    Returns the CLF metadata and generated pseudo-code showing the function calls.

    Args:
        clf_name: CLF name (e.g., 'MoveIn_Execute', 'ShopFloor_AfterCommit')
        include_code: Include pseudo-code generation (default True). Set False for metadata only.
        include_description: Include description fields (default True)

    Returns:
        JSON with CLF definition, type, and optionally pseudo-code
    """
    tools = get_tools()
    result = tools['clf'].get_clf(clf_name, include_code, include_description)
    return to_json(result)


@mcp.tool()
def search_clfs(
    pattern: str,
    clf_type: Optional[str] = None,
    include_description: bool = True,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 50
) -> str:
    """
    Search for CLFs by name, type, or description.

    Args:
        pattern: Search pattern (e.g., 'MoveIn%', '%Execute%')
        clf_type: Filter by CLF type (e.g., 'ServiceProcessing', 'DataMethod')
        include_description: Also search in description field
        names_only: Return only CLF names (default False). Significantly reduces tokens.
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of matching CLF definitions, or list of CLF names if names_only=True
    """
    tools = get_tools()
    result = tools['clf'].search_clfs(pattern, clf_type, include_description, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_cdo_method(
    cdo_name: str,
    method_name: str,
    include_code: bool = True,
    include_description: bool = True
) -> str:
    """
    Get a method attached to a CDO by method name, including the CLF code.

    A method is a delegate that references a CLF, attached to CDOs and
    triggered by events or called directly.

    Args:
        cdo_name: CDO name (e.g., 'MoveIn', 'Container')
        method_name: Method name (from CLFEventMap.Name)
        include_code: Include CLF pseudo-code (default True). Set False for metadata only.
        include_description: Include description fields (default True)

    Returns:
        JSON with method definition, event binding, CLF reference, and optionally code
    """
    tools = get_tools()
    result = tools['clf'].get_cdo_method(cdo_name, method_name, include_code, include_description)
    return to_json(result)


@mcp.tool()
def get_event_clfs(
    cdo_name: str,
    event_name: str,
    include_inherited: bool = False
) -> str:
    """
    Get all CLFs attached to a specific event on a CDO.

    Events are predefined delegates triggered by the system:
    Initialize, Validate, BeforeExecute, Execute, AfterCommit, etc.

    Args:
        cdo_name: CDO name
        event_name: Event name (e.g., 'Initialize', 'Execute', 'Validate')
        include_inherited: Include CLFs from parent CDOs

    Returns:
        JSON list of methods/CLFs attached to the event
    """
    tools = get_tools()
    result = tools['clf'].get_event_clfs(cdo_name, event_name, include_inherited)
    return to_json(result)


@mcp.tool()
def get_event_handlers(
    event_name: Optional[str] = None,
    cdo_name: Optional[str] = None,
    offset: int = 0,
    limit: int = 100
) -> str:
    """
    Find CLFs that handle a specific event, optionally filtered by CDO.

    Use this to discover which CLFs are triggered by system events.

    Args:
        event_name: Event name (e.g., 'Initialize', 'Validate', 'Execute')
        cdo_name: Filter by CDO name
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of event-to-CLF mappings
    """
    tools = get_tools()
    result = tools['clf'].get_event_handlers(event_name, cdo_name, offset, limit)
    return to_json(result)


# =============================================================================
# Function Tools - Available APIs and Operations
# =============================================================================

@mcp.tool()
def get_functions(
    names: str,
    include_description: bool = True,
    include_parameters: bool = True
) -> str:
    """
    Get function definition(s) by name.

    Functions are the building blocks called within CLFs.
    They represent available APIs and operations.

    Args:
        names: Function name(s) - single name or comma-separated (e.g., 'if' or 'if,call,map')
        include_description: Include description fields (default True)
        include_parameters: Include parameter definitions (default True)

    Returns:
        JSON with function definition(s) including parameters
    """
    tools = get_tools()
    name_list = [n.strip() for n in names.split(',')]
    if len(name_list) == 1:
        result = tools['function'].get_function(name_list[0], include_description, include_parameters)
    else:
        result = tools['function'].get_function(name_list, include_description, include_parameters)
    return to_json(result)


@mcp.tool()
def search_functions(
    pattern: str,
    type_name: Optional[str] = None,
    include_description: bool = True,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 50
) -> str:
    """
    Search for functions by name, type, or description.

    Args:
        pattern: Search pattern (e.g., 'Get%', '%Container%')
        type_name: Filter by function type
        include_description: Also search in description field
        names_only: Return only function names (default False). Significantly reduces tokens.
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of matching function definitions, or list of function names if names_only=True
    """
    tools = get_tools()
    result = tools['function'].search_functions(pattern, type_name, include_description, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_clfs_by_function(names: str, offset: int = 0, limit: int = 100) -> str:
    """
    Get CLFs that call the specified function(s).

    Args:
        names: Comma-separated function names (single or multiple)
               Multiple names returns CLFs using ALL specified functions
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON with CLFs that call the specified function(s)
    """
    tools = get_tools()
    name_list = [n.strip() for n in names.split(',')]
    if len(name_list) == 1:
        result = tools['function'].get_function_usage(name_list[0], offset, limit)
    else:
        result = tools['function'].get_function_usage(name_list, offset, limit)
    return to_json(result)


@mcp.tool()
def get_function_types() -> str:
    """
    Get all available function types (categories of CLF building blocks).

    Returns:
        JSON list of function types with descriptions and counts
    """
    tools = get_tools()
    result = tools['function'].get_function_types()
    return to_json(result)


# =============================================================================
# Database Schema Tools - Tables, Columns, Indexes
# =============================================================================

@mcp.tool()
def get_table_schema(
    table_name: str,
    include_columns: bool = True,
    include_indexes: bool = True,
    columns_full: bool = True,
    indexes_full: bool = True
) -> str:
    """
    Get complete database table schema including columns and indexes.

    Args:
        table_name: Database table name
        include_columns: Include column definitions (default True)
        include_indexes: Include index definitions (default True)
        columns_full: Include full column details - description, precision, scale, usage (default True).
                     When False, returns only: name, sql_type, is_primary_key
        indexes_full: Include full index details - description, columns list (default True).
                     When False, returns only: name, is_unique, is_disabled

    Returns:
        JSON with table definition, columns, and indexes
    """
    tools = get_tools()
    result = tools['database'].get_table_schema(table_name, include_columns, include_indexes, columns_full, indexes_full)
    return to_json(result)


@mcp.tool()
def search_tables(
    pattern: str,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 50
) -> str:
    """
    Search for database tables by name or description.

    Args:
        pattern: Search pattern (e.g., 'Container%', '%History%')
        names_only: Return only table names (default False). Significantly reduces tokens.
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of matching table definitions, or list of table names if names_only=True
    """
    tools = get_tools()
    result = tools['database'].search_tables(pattern, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_cdo_to_table_mapping(class_name: str) -> str:
    """
    Get the database table mapping for a class/CDO.

    Shows how a CDO's fields map to database columns.

    Args:
        class_name: Class/CDO name

    Returns:
        JSON with mapping information including field-to-column mappings
    """
    tools = get_tools()
    result = tools['database'].get_cdo_to_table_mapping(class_name)
    return to_json(result)


@mcp.tool()
def get_field_to_column_mapping(class_name: str, field_name: str) -> str:
    """
    Get the database column mapping for a specific class field.

    Args:
        class_name: Class/CDO name
        field_name: Field name

    Returns:
        JSON with detailed column mapping including type and constraints
    """
    tools = get_tools()
    result = tools['database'].get_field_to_column_mapping(class_name, field_name)
    return to_json(result)


@mcp.tool()
def get_table_types() -> str:
    """
    Get all database table types.

    Returns:
        JSON list of table types with descriptions and counts
    """
    tools = get_tools()
    result = tools['database'].get_table_types()
    return to_json(result)


@mcp.tool()
def get_table_categories() -> str:
    """
    Get all database table categories.

    Returns:
        JSON list of category names
    """
    tools = get_tools()
    result = tools['database'].get_table_categories()
    return to_json(result)


@mcp.tool()
def get_tables_by_category(category_name: str, offset: int = 0, limit: int = 100) -> str:
    """
    Get all tables in a specific category.

    Args:
        category_name: Category name/description
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of tables in the category
    """
    tools = get_tools()
    result = tools['database'].get_tables_by_category(category_name, offset, limit)
    return to_json(result)


# =============================================================================
# Query Tools - Named Queries and SQL
# =============================================================================

@mcp.tool()
def get_query(
    name: str,
    include_description: bool = True,
    include_sql: bool = True,
    include_parameters: bool = True
) -> str:
    """
    Get a query definition by name including SQL and parameters.

    Args:
        name: Query name
        include_description: Include description field (default True)
        include_sql: Include SQL text (default True)
        include_parameters: Include parameter definitions (default True)

    Returns:
        JSON with query definition, SQL texts, and parameters
    """
    tools = get_tools()
    result = tools['query'].get_query(name, include_description, include_sql, include_parameters)
    return to_json(result)


@mcp.tool()
def search_queries(
    pattern: str,
    type_name: Optional[str] = None,
    include_description: bool = True,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 50
) -> str:
    """
    Search for queries by name, type, or description.

    Args:
        pattern: Search pattern (e.g., 'Get%', '%Container%')
        type_name: Filter by query type
        include_description: Also search in description field
        names_only: Return only query names (default False). Significantly reduces tokens.
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of matching query definitions, or list of query names if names_only=True
    """
    tools = get_tools()
    result = tools['query'].search_queries(pattern, type_name, include_description, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_queries_by_table(table_name: str, offset: int = 0, limit: int = 50) -> str:
    """
    Find queries that reference a specific table.

    Args:
        table_name: Table name to search for in query SQL
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON list of queries referencing the table
    """
    tools = get_tools()
    result = tools['query'].get_queries_by_table(table_name, offset, limit)
    return to_json(result)


# =============================================================================
# Analysis Tools - Cross-Reference and Impact Analysis
# =============================================================================

@mcp.tool()
def find_field_references(
    cdo_name: str,
    field_name: str,
    category: Optional[str] = None,
    count_only: bool = False,
    offset: int = 0,
    limit: int = 100
) -> str:
    """
    Find all places where a CDO field is referenced.

    Searches for field usage in CLF parameters and query SQL.
    Critical for understanding impact of field changes.

    Args:
        cdo_name: CDO name
        field_name: Field name
        category: Filter to specific category - 'clfs' or 'queries' (default: both)
        count_only: Return only counts (default False)
        offset: Number of results to skip (pagination)
        limit: Maximum results per category

    Returns:
        JSON with references in CLFs and queries
    """
    tools = get_tools()
    result = tools['analysis'].find_field_references(cdo_name, field_name, category, count_only, offset, limit)
    return to_json(result)


@mcp.tool()
def find_cdo_references(
    cdo_name: str,
    category: Optional[str] = None,
    count_only: bool = False,
    offset: int = 0,
    limit: int = 100
) -> str:
    """
    Find all references to a CDO throughout the codebase.

    Searches for child CDOs, fields of this type, event mappings,
    and function parameters using this CDO.

    Args:
        cdo_name: CDO name
        category: Filter to specific category - 'children', 'fields', 'events', 'params' (default: all)
        count_only: Return only counts (default False)
        offset: Number of results to skip (pagination)
        limit: Maximum results per category

    Returns:
        JSON with all places where the CDO is referenced
    """
    tools = get_tools()
    result = tools['analysis'].find_cdo_references(cdo_name, category, count_only, offset, limit)
    return to_json(result)


@mcp.tool()
def find_clf_triggers(
    clf_name: str,
    trigger_type: Optional[str] = None,
    count_only: bool = False,
    offset: int = 0,
    limit: int = 100
) -> str:
    """
    Find what triggers/invokes a specific CLF.

    A CLF can be triggered by event mappings (attached to CDO events)
    or derived CLFs (CLFs that inherit from this one).

    Args:
        clf_name: CLF name
        trigger_type: Filter to specific type - 'events' or 'derived' (default: both)
        count_only: Return only counts (default False)
        offset: Number of results to skip (pagination)
        limit: Maximum number of results

    Returns:
        JSON with event mappings and derived CLFs
    """
    tools = get_tools()
    result = tools['analysis'].find_clf_triggers(clf_name, trigger_type, count_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_clf_execution_flow(
    cdo_name: str,
    method_name: str,
    max_depth: int = 2
) -> str:
    """
    Trace the execution flow of a method/CLF on a CDO.

    Shows the sequence of CLFs that may be called when this method executes.
    Helps understand the complete business logic flow.

    NOTE: Start with max_depth=1 or 2, increase if needed.

    Args:
        cdo_name: CDO name
        method_name: Method name (CLFEventMap.Name)
        max_depth: Maximum depth to trace (default 2)

    Returns:
        JSON with execution flow showing CLF call hierarchy
    """
    tools = get_tools()
    result = tools['analysis'].get_clf_execution_flow(cdo_name, method_name, max_depth)
    return to_json(result)


@mcp.tool()
def find_similar_clfs(clf_name: str, offset: int = 0, limit: int = 20) -> str:
    """
    Find CLFs similar to the given CLF based on shared functions.

    Similarity is determined by functions used in common and
    CLFs on the same CDO (via event mappings).

    Args:
        clf_name: CLF name to compare
        offset: Number of results to skip (pagination)
        limit: Maximum results

    Returns:
        JSON with similar CLFs grouped by similarity type
    """
    tools = get_tools()
    result = tools['analysis'].find_similar_clfs(clf_name, offset, limit)
    return to_json(result)


# =============================================================================
# Search Tools - Global Search and Architecture
# =============================================================================

@mcp.tool()
def global_search(
    keyword: str,
    entity_types: Optional[str] = None,
    count_only: bool = False,
    names_only: bool = False,
    offset: int = 0,
    limit: int = 20
) -> str:
    """
    Search across all Opcenter entity types for a keyword.

    Args:
        keyword: Search keyword
        entity_types: Comma-separated types to search: cdo,clf,function,query,table
                     (default: all types)
                     Additional deep-search types:
                     - clf_content: Search within CLF code (ValueExpression in function parameters)
                     - query_content: Search within query SQL text
        count_only: Return only counts per category (default False). Most token-efficient.
        names_only: Return only names per category (default False). Reduces tokens significantly.
        offset: Number of results to skip per entity type (pagination)
        limit: Maximum results per entity type

    Returns:
        JSON with search results grouped by entity type (counts, names, or full results)
    """
    tools = get_tools()
    types_list = None
    if entity_types:
        types_list = [t.strip() for t in entity_types.split(',')]
    result = tools['search'].global_search(keyword, types_list, count_only, names_only, offset, limit)
    return to_json(result)


@mcp.tool()
def get_statistics() -> str:
    """
    Get overall Opcenter codebase statistics.

    Returns counts and statistics for CDOs, CLFs, Fields, Functions,
    Events, Database entities, and Queries.

    Returns:
        JSON with comprehensive codebase statistics
    """
    tools = get_tools()
    result = tools['search'].get_statistics()
    return to_json(result)


@mcp.tool()
def get_cdo_inheritance_tree(
    root_cdo: Optional[str] = None,
    max_depth: int = 2
) -> str:
    """
    Build a CDO inheritance tree from a root CDO.

    CDOs support inheritance - child CDOs inherit fields and methods from parents.

    NOTE: Start with max_depth=1 or 2, then call again with specific
    root_cdo to explore branches of interest.

    Args:
        root_cdo: Starting CDO (defaults to BaseObject)
        max_depth: Maximum depth (default 2, keep low to save tokens)

    Returns:
        JSON tree structure: {cdo, child_cdos: [{cdo, child_cdos: [...]}]}
    """
    tools = get_tools()
    result = tools['search'].get_cdo_inheritance_tree(root_cdo, max_depth)
    return to_json(result)


@mcp.tool()
def list_enums(enum_name: str) -> str:
    """
    List values from a lookup/enum table.

    Available enums: CLFTypes, CLFEvents, CPPDataTypes, FunctionTypes,
    QueryTypes, DBTableType, CDOFieldUsage, CDOUsage, ObjectVisibilities,
    OwnershipTypes, SerializationTypes, RequiredFlags, SQLDataTypes,
    DBColumnUsage, FunParmUsage

    Args:
        enum_name: Enum table name

    Returns:
        JSON list of enum values with descriptions
    """
    tools = get_tools()
    result = tools['search'].list_enums(enum_name)
    return to_json(result)


@mcp.tool()
def list_available_enums() -> str:
    """
    List all available enum/lookup tables in Opcenter.

    Returns:
        JSON list of available enum names
    """
    tools = get_tools()
    result = tools['search'].list_available_enums()
    return to_json(result)


# =============================================================================
# CLF Authoring Tools - Validate and Add to Designer
# =============================================================================

@mcp.tool()
def validate_clf(clf_code: str) -> str:
    """
    Validate CLF code syntax.

    IMPORTANT: Always validate CLF code before presenting to the user.

    Validates:
    - Function call syntax (ParameterName: "value" format)
    - Required and optional parameters for known functions
    - String quoting rules (parameters must be quoted)
    - Brace matching for control structures
    - Semicolon placement

    Args:
        clf_code: The CLF code body to validate. Send ONLY the content inside the CLF,
                  NOT the full declaration. Do NOT include 'CLF {name}() { ... }' wrapper.

    Returns:
        JSON with:
        - valid: Whether the code passed validation (True/False)
        - error_count: Number of errors found
        - warning_count: Number of warnings found
        - errors: List of errors with line/column info
        - warnings: List of warnings with line/column info
        - summary: Human-readable validation summary
    """
    tools = get_tools()
    result = tools['authoring'].validate_clf(clf_code)
    return to_json(result)


@register_tool("designer")
def add_clfs_to_designer(
    clfs_json: str,
    output_path: str = None,
    skip_validation: bool = False,
    skip_import: bool = False
) -> str:
    """
    Add multiple CLFs to Designer in a single import file and import it.

    Creates one XML file containing all CLFs for batch import, then
    imports into Opcenter Designer via ImportMetaData.exe (if configured).

    When no output_path is specified and designer import is configured,
    XML is created in a temp directory and deleted after import.

    Args:
        clfs_json: JSON array of CLF definitions, each with:
                  - name: CLF name (e.g., 'TI_CLF1')
                  - code: CLF code
                  Example: '[{"name": "TI_CLF1", "code": "setfieldex(...);"}]'
        output_path: Where to save the XML file (optional).
                    If not specified, saves as batch_[timestamp].xml
        skip_validation: Skip syntax validation (default: False)
        skip_import: Skip Designer import even if configured (default: False)

    Returns:
        JSON with:
        - job_id: Use this to poll status and retrieve result
        - status: "queued"
        - message: Instructions for next steps

    Example workflow:
        1. Call add_clfs_to_designer(...) -> returns job_id
        2. Call get_job_status(job_id) -> check progress (0-100%)
        3. When status='completed', call get_job_result(job_id) -> get full result
    """
    import json as json_module
    tools = get_tools()
    clfs = json_module.loads(clfs_json)
    result = tools['authoring'].add_clfs_to_designer_async(clfs, output_path, skip_validation, skip_import)
    return to_json(result)


# =============================================================================
# Async Job Management Tools (CREATE → POLL → RETRIEVE Pattern)
# =============================================================================

@register_tool("designer")
def get_job_status(job_id: str) -> str:
    """
    POLL phase: Check the status of a long-running job.

    Use this to monitor progress of async operations started with tools
    that return a job_id.

    Args:
        job_id: The job identifier returned by the CREATE tool

    Returns:
        JSON with:
        - job_id: The job identifier
        - job_type: Type of operation
        - status: queued, running, completed, failed, or cancelled
        - progress: 0-100 percentage
        - progress_message: Current status message
        - created_at: When job was created
        - started_at: When job started running
        - completed_at: When job finished (if done)
        - error: Error message (if failed)
    """
    result = job_manager.get_status(job_id)
    if result is None:
        return to_json({"error": f"Job '{job_id}' not found"})
    return to_json(result)


@register_tool("designer")
def get_job_result(job_id: str, delete_after: bool = False) -> str:
    """
    RETRIEVE phase: Get the result of a completed job.

    Only use this after get_job_status shows status='completed'.

    Args:
        job_id: The job identifier
        delete_after: Remove job from memory after retrieval (default: False)

    Returns:
        JSON with full job details including:
        - result: The actual result data (if completed)
        - error: Error details (if failed)
        - All status fields
    """
    result = job_manager.get_result(job_id, delete_after)
    if result is None:
        return to_json({"error": f"Job '{job_id}' not found"})
    return to_json(result)


@register_tool("designer")
def list_jobs(
    job_type: str = None,
    status: str = None,
    limit: int = 50
) -> str:
    """
    List all async jobs, optionally filtered.

    Args:
        job_type: Filter by job type (e.g., 'clf_generation')
        status: Filter by status (queued, running, completed, failed, cancelled)
        limit: Maximum jobs to return (default: 50)

    Returns:
        JSON list of jobs with their status (without results)
    """
    status_enum = None
    if status:
        try:
            status_enum = JobStatus(status)
        except ValueError:
            return to_json({"error": f"Invalid status: {status}. Use: queued, running, completed, failed, cancelled"})

    jobs = job_manager.list_jobs(job_type, status_enum, limit)
    return to_json({"jobs": jobs, "count": len(jobs)})


@register_tool("designer")
def cancel_job(job_id: str) -> str:
    """
    Cancel a running or queued job.

    Args:
        job_id: The job identifier

    Returns:
        JSON with success status
    """
    success = job_manager.cancel_job(job_id)
    if success:
        return to_json({"success": True, "message": f"Cancellation requested for job '{job_id}'"})
    else:
        return to_json({"success": False, "message": f"Job '{job_id}' not found or already completed"})


@register_tool("designer")
def cleanup_old_jobs() -> str:
    """
    Remove completed jobs older than 24 hours.

    Returns:
        JSON with count of cleaned up jobs
    """
    count = job_manager.cleanup_old_jobs()
    return to_json({"cleaned_up": count, "message": f"Removed {count} old job(s)"})


# =============================================================================
# Component Design Document Parser Tools (1 tool)
# =============================================================================

@register_tool("cd_tools")
def parse_cd_document(
    document_path: str,
    content_types: list[str] = None,
    offset: int = 0,
    limit: int = 10,
    brief: bool = False
) -> str:
    """
    Parse a Component Design document and extract specified content types.

    PRIMARY tool for CD documents. Extracts:
    - CDOs with fields (from Data Modeling and Business Logic sections)
    - CLFs with logic tables (from Business Logic section)
    - Queries with SQL (from Queries section)
    - Mappings (from Business Logic MAP sections)

    For large documents, use pagination (offset/limit).

    Args:
        document_path: Absolute path to the .docx file
        content_types: Types to extract. Options:
                      - ["cdos"] - CDO definitions with fields, brief CLF info
                      - ["clfs"] - Full CLF details in flat list
                      - ["queries"] - Query definitions with SQL
                      - ["mappings"] - Field mappings
                      - ["all"] - Everything (default)
        offset: Skip first N items per type (pagination). Default: 0
        limit: Max items per type (default 10, max 50)
        brief: Return brief summaries only (less tokens). Default: false

    Returns:
        {
            "success": true/false,
            "document_name": "filename.docx",
            "totals": {
                "cdos": 23,
                "clfs": 44,
                "queries": 5,
                "mappings": 1
            },
            "pagination": {"offset": 0, "limit": 10, "has_more": true},

            // When content_types includes "cdos":
            "cdo_definitions": [
                {
                    "cdo_name": "ResourceTxn",
                    "source_section": "Business Logic",
                    "fields": [{field_name, type, required, ...}],
                    "clf_count": 4,
                    "clf_names": ["TI_ResourceTxn_...", ...]
                }
            ],

            // When content_types includes "clfs":
            "clf_sections": [
                {
                    "clf_name": "TI_ResourceTxn_IsSurveillanceRequired",
                    "parent_cdo": "ResourceTxn",
                    "clf_header": "CLF -> TI_...",
                    "content_paragraphs": [...],
                    "logic_table": {headers, rows, full_text}
                }
            ],

            // When content_types includes "queries":
            "query_definitions": [
                {
                    "query_name": "TI_...",
                    "input_parameters": [{name, type}],
                    "output_columns": [{name, type}],
                    "sql_text": "SELECT ..."
                }
            ],

            // When content_types includes "mappings":
            "mapping_definitions": [
                {
                    "mapping_name": "TI_...",
                    "entries": [{source, target}, ...]
                }
            ]
        }
    """
    tools = get_tools()
    result = tools['cd_parser'].parse_cd_document(
        document_path, content_types, offset, limit, brief
    )
    return to_json(result)


# =============================================================================
# Designer Tools - Add CDOs, Fields, Methods to Designer (Async)
# =============================================================================

@register_tool("designer")
def add_cdo_to_designer(
    name: str,
    parent_cdo: str,
    description: str = "",
    output_path: str = None,
    create_new_table: bool = None,
    storage_category: str = None,
    is_abstract: bool = False
) -> str:
    """
    Add a new CDO to Designer by creating and importing XML.

    ⚠️ WARNING: This modifies Designer metadata.
    - Ask user for confirmation before calling this tool
    - After import, remind user to verify in Designer that CDO was created correctly

    This is the primary tool for creating new CDOs. It automatically:
    - Creates the main CDO by subclassing the parent
    - Creates Maint CDO if parent has one (for maintaining instances)
    - Creates Changes CDO if parent's Maint has ObjectChanges field
    - Creates database table if parent requires one
    - Creates all required labels
    - Imports into Designer via ImportMetaData.exe (if configured)

    To add fields to the CDO, use add_fields_to_designer after creating the CDO.

    Uses async CREATE → POLL → RETRIEVE pattern:
    - Returns job_id immediately
    - Use get_job_status(job_id) to check progress
    - Use get_job_result(job_id) when status='completed' to get result

    Table Creation Behavior:
    - If parent has NO table (abstract CDO like RevisionedObject): Creates table based on storage_category
    - If parent has table + Container/ShopFloorData flag: MUST share parent table (error if create_new_table=True)
    - If parent has table + no blocking flags: User choice (default: share parent table)

    Subentity Handling:
    - When subclassing Subentity, use storage_category to control table creation:
      - 'Modeling' or 'Modeling2': Creates table in Modeling category
      - 'Tracking' or 'Tracking2': Creates table in Tracking category
      - None (default): Inherits from parent (no table for base Subentity)

    Args:
        name: New CDO name (e.g., 'TI_MyCustomObject')
        parent_cdo: Parent CDO to subclass (e.g., 'NamedDataObject', 'ContainerTxn', 'Subentity')
        description: Description for the new CDO
        output_path: Where to save the XML file. If not specified, uses temp folder (cleaned up on success).
        create_new_table: Whether to create a new table for this CDO instead of sharing parent's table.
                         - None (default): Share parent's table if parent has one
                         - True: Create new table (only allowed if parent doesn't have Container/ShopFloorData flags)
                         - False: Share parent's table
        storage_category: Storage category for the CDO. Options: 'Modeling', 'Modeling2', 'Tracking', 'Tracking2', 'System'.
                         Important for Subentity: determines if table is created and its category.
                         If not specified, inherits from parent CDO.
        is_abstract: Whether the new CDO should be abstract (default: False).
                    Abstract CDOs cannot be instantiated directly and serve as base classes.

    Returns:
        JSON with:
        - job_id: Use this to poll status and retrieve result
        - status: "queued"
        - message: Instructions for next steps

    Example workflow:
        1. Call add_cdo_to_designer(...) -> returns job_id
        2. Call get_job_status(job_id) -> check progress (0-100%)
        3. When status='completed', call get_job_result(job_id) -> get full result
    """
    tools = get_tools()
    result = tools['authoring'].add_cdo_to_designer_async(
        db_path=DB_PATH,
        name=name,
        parent_cdo=parent_cdo,
        description=description,
        output_path=output_path,
        create_new_table=create_new_table,
        storage_category=storage_category,
        is_abstract=is_abstract
    )
    return to_json(result)


@register_tool("designer")
def add_fields_to_designer(
    target_cdo: str,
    fields_json: str,
    output_path: str = None
) -> str:
    """
    Add fields to an existing CDO by creating and importing XML.

    ⚠️ WARNING: This modifies Designer metadata.
    - Ask user for confirmation before calling this tool
    - After import, remind user to verify in Designer that fields were added correctly

    Automatically handles:
    - Adding field to the Data CDO
    - Adding field to Changes CDO (if target has one)
    - Creating database column (if CDO has a table)
    - Creating label for the field
    - Imports into Designer via ImportMetaData.exe (if configured)

    Uses async CREATE → POLL → RETRIEVE pattern:
    - Returns job_id immediately
    - Use get_job_status(job_id) to check progress
    - Use get_job_result(job_id) when status='completed' to get result

    Args:
        target_cdo: Name of existing CDO to add fields to
        fields_json: JSON array of field definitions, each with:
                    - name: Field name (e.g., 'TI_MyField')
                    - datatype: 'String', 'Integer', 'Boolean', 'Object', 'Decimal', 'Timestamp'
                    - object_type: CDO type name (required if datatype is 'Object')
                    - description: Field description
                    - label_text: Display label text
                    - is_list: Boolean, if field is a list (default false)
                    - sel_val_mode: Selection value mode - 'None', 'Static', 'Query', 'CLF' or integer 0-3 (default 'None')
                    - cve: Current Value Expression (e.g., 'Container.Product')
                    Example: '[{"name": "TI_Status", "datatype": "String", "description": "Custom status", "label_text": "Status"}]'
        output_path: Where to save the XML file. If not specified, uses temp folder (cleaned up on success).

    Returns:
        JSON with:
        - job_id: Use this to poll status and retrieve result
        - status: "queued"
        - message: Instructions for next steps

    Example workflow:
        1. Call add_fields_to_designer(...) -> returns job_id
        2. Call get_job_status(job_id) -> check progress (0-100%)
        3. When status='completed', call get_job_result(job_id) -> get full result
    """
    import json as json_module

    fields = json_module.loads(fields_json)
    tools = get_tools()
    result = tools['authoring'].add_fields_to_designer_async(
        db_path=DB_PATH,
        target_cdo=target_cdo,
        fields=fields,
        output_path=output_path
    )
    return to_json(result)


@register_tool("designer")
def add_method_to_designer(
    target_cdo: str,
    method_name: str,
    clf_code: str,
    event_type: str = "UserDefinedCDOMethod",
    description: str = "",
    output_path: str = None,
    clf_name: str = None,
    target_field: str = None
) -> str:
    """
    Add a method/event handler to a CDO or field.

    IMPORTANT: The CLF must already exist in Designer before calling this tool.
    If the CLF doesn't exist,the Designer import will fail.
    Use add_clfs_to_designer to create the CLF if not exits already in designer, then use this tool to
    attach it as a method to the CDO or field

    Workflow:
        1. Check if CLF exists else Create CLF first: add_clfs_to_designer([{"name": "MyCLF", "code": "..."}])
        2. Add method: add_method(target_cdo="MyCDO", method_name="MyCLF", clf_name="MyCLF", ...)

    Args:
        target_cdo: CDO name
        method_name: Method name (event handler name)
        clf_code: CLF code body (for reference/validation, CLF must already exist)
        event_type: Event type to handle:
            CDO events: UserDefinedCDOMethod (default), AfterInitialize,
                       BeforeValidate, AfterValidate, BeforeExecute, AfterExecute, AfterCommit
            Field events (requires target_field): OnGetValue, SelectValuesEx,
                       AfterUpdate, BeforeUpdate, Validate, Initialize, AddItem, RemoveItem
        description: Method description
        output_path: XML output path (optional, uses temp folder if not specified)
        clf_name: CLF name to attach (defaults to method_name). Must exist in Designer.
        target_field: Field name - if specified, adds method to field instead of CDO

    Returns:
        JSON with job_id for async polling

    Example - CDO method:
        # First create CLF
        add_clfs_to_designer([{"name": "TI_MyTxn_Validate_User", "code": "..."}])
        # Then add method
        add_method_to_designer(target_cdo="TI_MyTxn", method_name="Validate_User",
                  clf_name="TI_MyTxn_Validate_User", event_type="UserDefinedCDOMethod")

    Example - Field OnGetValue:
        add_clfs_to_designer([{"name": "TI_MyTxn_MyField_OGV", "code": "..."}])
        add_method_to_designer(target_cdo="TI_MyTxn", method_name="TI_MyTxn_MyField_OGV",
                  clf_name="TI_MyTxn_MyField_OGV", event_type="OnGetValue", target_field="MyField")

    Example - Field SelectValuesEx:
        add_clfs_to_designer([{"name": "TI_MyTxn_MyField_SelVal", "code": "..."}])
        add_method_to_designer(target_cdo="TI_MyTxn", method_name="TI_MyTxn_MyField_SelVal",
                  clf_name="TI_MyTxn_MyField_SelVal", event_type="SelectValuesEx", target_field="MyField")
    """
    tools = get_tools()
    result = tools['authoring'].add_method_to_cdo_async(
        db_path=DB_PATH,
        target_cdo=target_cdo,
        method_name=method_name,
        clf_code=clf_code,
        event_type=event_type,
        description=description,
        output_path=output_path,
        clf_name=clf_name,
        target_field=target_field
    )
    return to_json(result)


@register_tool("designer")
def add_field_modification_to_designer(
    target_cdo: str,
    modifications_json: str,
    output_path: str = None
) -> str:
    """
    Modify attributes of existing fields by creating and importing XML.

    Uses the Import action with NewValue/ExpectedValue pattern to safely
    modify field attributes. Imports into Designer via ImportMetaData.exe (if configured).

    Uses async CREATE → POLL → RETRIEVE pattern:
    - Returns job_id immediately
    - Use get_job_status(job_id) to check progress
    - Use get_job_result(job_id) when status='completed' to get result

    Args:
        target_cdo: Name of CDO containing the field
        modifications_json: JSON array of field modifications, each with:
                           - field_name: Name of field to modify
                           - changes: Dict of {attribute: {new_value, expected_value}}
                           Available attributes:
                           - Required: 'NotRequired', 'SystemRequired', 'UserRequired'
                           - Visibility: 'Basic', 'Advanced', 'Hidden'
                           - AllowClientToRead: true/false
                           - AllowClientToUpdate: true/false
                           - SelValMode: 'None', 'Static', 'Query', 'CLF'
                           - DefaultValue: string value
                           Example: '[{"field_name": "Status", "changes": {"Required": {"new_value": "UserRequired", "expected_value": "NotRequired"}}}]'
        output_path: Where to save the XML file. If not specified, uses temp folder (cleaned up on success).

    Returns:
        JSON with:
        - job_id: Use this to poll status and retrieve result
        - status: "queued"
        - message: Instructions for next steps

    Example workflow:
        1. Call add_field_modification_to_designer(...) -> returns job_id
        2. Call get_job_status(job_id) -> check progress (0-100%)
        3. When status='completed', call get_job_result(job_id) -> get full result
    """
    import json as json_module

    modifications = json_module.loads(modifications_json)
    tools = get_tools()
    result = tools['authoring'].add_field_modification_to_designer_async(
        db_path=DB_PATH,
        target_cdo=target_cdo,
        field_modifications=modifications,
        output_path=output_path
    )
    return to_json(result)


@mcp.tool()
def query_cdo_info(cdo_name: str) -> str:
    """
    Query CDO structure to understand its relationships.

    Use this to understand a CDO before creating subclasses or adding fields.
    Shows all related CDOs, tables, and what would be auto-created.

    Args:
        cdo_name: Name of CDO to query

    Returns:
        JSON with:
        - cdo_name: The queried CDO name
        - cdo_def_id: Internal ID
        - parent_cdo: Parent CDO name
        - usage_flags: List of CDO usage flags (Data, Named, Service, etc.)
        - has_maint_cdo: Whether this CDO has a Maint CDO
        - maint_cdo_name: Name of Maint CDO if any
        - has_changes_cdo: Whether Maint has Changes CDO
        - changes_cdo_name: Name of Changes CDO if any
        - has_revision: Whether this is a revisioned CDO
        - revision_cdo_name: Name of Revision CDO if any
        - storage_category: Storage category name
        - needs_table: Whether this CDO requires a database table
        - table_name: Name of database table if any
        - table_creation_options: Options when subclassing this CDO
            - parent_has_table: Whether this CDO has a table
            - parent_table_name: Table name if exists
            - must_create_table: True if subclass MUST create new table (abstract parent)
            - must_share_table: True if subclass MUST share parent table (Container/ShopFloorData flags)
            - can_choose: True if user can choose to create or share
            - blocking_flags: Flags that block new table creation
    """
    result = query_cdo_structure(db_path=DB_PATH, cdo_name=cdo_name)
    return to_json(result)


@register_tool("designer")
def add_query_to_designer(
    name: str,
    query_text: str,
    action: str = "Create",
    description: str = "",
    parameters_json: str = None,
    query_type: str = "AdvancedQuery",
    db_type: str = "Oracle",
    output_path: str = None
) -> str:
    """
    Add a query to Designer.

    Creates XML and imports to Designer. Use action="Create" for new queries,
    action="Import" for updating existing queries.

    Args:
        name: Query name (e.g., "TI_GetLotByName")
        query_text: SQL query text with parameters like ?paramName
            Example: "select * from containers where name = ?lot"
        action: XML action - "Create" for new queries, "Import" for updating existing
        description: Query description (defaults to name)
        parameters_json: JSON array of query parameters. Each parameter:
            - name: Parameter name matching ?name in query (e.g., "lot")
            - datatype: CPP data type (String, Integer, Boolean, Decimal, Timestamp, Object)
            - is_input: True if input parameter (default True)
            - is_list: True if list parameter (default False)
            Example: '[{"name": "lot", "datatype": "String"}]'
        query_type: Query type (AdvancedQuery, SimpleQuery). Default: AdvancedQuery
        db_type: Database type (Oracle, SQLServer). Default: Oracle
        output_path: XML output path (optional, uses temp folder if not specified)

    Returns:
        JSON with job_id for async polling

    Example - Create new query:
        add_query_to_designer(
            name="TI_GetLotByName",
            query_text="select * from containers where name = ?lot",
            description="Get lot by name",
            parameters_json='[{"name": "lot", "datatype": "String"}]'
        )

    Example - Update existing query:
        add_query_to_designer(
            name="TI_GetLotByName",
            query_text="select c.* from containers c where c.name = ?lot",
            action="Import",
            parameters_json='[{"name": "lot", "datatype": "String"}]'
        )
    """
    import json as json_module

    parameters = None
    if parameters_json:
        parameters = json_module.loads(parameters_json)

    tools = get_tools()
    result = tools['authoring'].add_query_to_designer_async(
        name=name,
        query_text=query_text,
        action=action,
        description=description or name,
        query_type=query_type,
        db_type=db_type,
        parameters=parameters,
        output_path=output_path
    )
    return to_json(result)


# =============================================================================
# Designer Import Tools
# =============================================================================

@register_tool("designer")
def import_xml(xml_path: str) -> str:
    """
    Import an existing XML file into Opcenter Designer.

    This tool allows importing any existing Designer-compatible XML file
    using the ImportMetaData.exe utility. Use this when you have an
    XML file that was generated separately or needs to be re-imported.

    Requires Designer configuration in config/settings.json:
    - designer.import_metadata_exe: Path to ImportMetaData.exe
    - designer.username: Designer username
    - designer.password: Designer password
    - designer.backup_mdb: Path to Backup.mdb
    - designer.site_info_mdb: Path to SiteInfo.mdb

    Args:
        xml_path: Absolute path to the XML file to import

    Returns:
        JSON with:
        - success: Whether import succeeded
        - return_code: Process return code
        - stdout: Standard output from ImportMetaData.exe
        - stderr: Standard error from ImportMetaData.exe
        - message: Human-readable status message
    """
    from .designer_import import import_xml_to_designer

    designer_config = settings.designer_config
    if designer_config is None:
        return to_json({
            "success": False,
            "message": "Designer import not configured. Set designer settings in config/settings.json"
        })

    result = import_xml_to_designer(xml_path, designer_config)
    return to_json(result)


@register_tool("designer")
def get_designer_config_status() -> str:
    """
    Check if Designer import is configured.

    Returns the status of Designer configuration without exposing credentials.

    Returns:
        JSON with:
        - configured: Whether all required settings are present
        - import_metadata_exe: Path to ImportMetaData.exe (if configured)
        - backup_mdb: Path to Backup.mdb (if configured)
        - site_info_mdb: Path to SiteInfo.mdb (if configured)
        - username_set: Whether username is configured
        - password_set: Whether password is configured
    """
    return to_json({
        "configured": settings.designer_config is not None,
        "import_metadata_exe": settings.designer_import_exe,
        "backup_mdb": settings.designer_backup_mdb,
        "site_info_mdb": settings.designer_site_info_mdb,
        "username_set": settings.designer_username is not None,
        "password_set": settings.designer_password is not None,
    })


# =============================================================================
# Transaction Log Tools - Testing, Debugging, and Analysis (3 consolidated tools)
# =============================================================================

@register_tool("transaction_log")
def analyze_transaction_log(
    file_path: str,
    include_request: bool = True,
    include_response: bool = True,
    include_trace: bool = False,
    trace_limit: int = 500
) -> str:
    """
    Main debugging tool - analyze an Opcenter L5 transaction log.

    Provides complete analysis: summary, errors, request/response XML.
    Use this as the first step when debugging a transaction.

    Args:
        file_path: Absolute path to the transaction log file
        include_request: Include request XML (default True)
        include_response: Include response XML (default True)
        include_trace: Include execution trace (default False, can be large)
        trace_limit: Max trace entries when include_trace=True (default 500)

    Returns:
        JSON with:
        - file: Log file path
        - summary: service, user, success, timing, duration_ms, error_message
        - errors: List of throws and exceptions with context
        - unique_cdos: CDOs involved in the transaction
        - unique_clfs: CLFs executed during the transaction
        - request_xml: (if include_request) The input XML
        - response_xml: (if include_response) The output XML with results/errors
        - execution_trace: (if include_trace) Function calls with parameters
    """
    tools = get_tools()
    result = tools['txn_log'].analyze_transaction_log(
        file_path, include_request, include_response, include_trace, trace_limit
    )
    return to_json(result)


@register_tool("transaction_log")
def search_transaction_log(
    file_path: str,
    clf_name: Optional[str] = None,
    function_name: Optional[str] = None,
    parameter_pattern: Optional[str] = None,
    value_pattern: Optional[str] = None,
    include_nested: bool = False,
    limit: int = 100
) -> str:
    """
    Search and trace capabilities in a transaction log.

    Use this to:
    - Trace a specific CLF (get call chain + function calls within it)
    - Find all calls to a specific function (e.g., 'throw', 'setfieldex')
    - Search for specific parameter names or values

    Args:
        file_path: Absolute path to the transaction log file
        clf_name: Trace a specific CLF (returns call chain + function calls in that CLF)
        function_name: Filter by function name (e.g., 'setfieldex', 'throw')
        parameter_pattern: Filter by parameter name pattern
        value_pattern: Filter by value pattern (searches expressions and resolved values)
        include_nested: Include nested CLF/CDO executions triggered by this CLF (default False).
                       When True, shows ALL function calls from CLF start until it returns,
                       including nested calls to ExecuteService, CreateCDO, call(), etc.
                       When False (default), shows only direct function calls at the CLF's depth.
                       Use True when debugging why a nested service/CLF failed.
        limit: Max results (default 100)

    Returns:
        JSON with:
        - search_criteria: The filters used
        - call_chain: (if clf_name) Stack trace leading to the CLF
        - clf_execution_count: (if clf_name) How many times the CLF was called
        - nested_line_ranges: (if include_nested) Line ranges covered by the CLF execution
        - match_count: Number of matching function executions
        - matches: Function calls with parameters and resolved values
    """
    tools = get_tools()
    result = tools['txn_log'].search_transaction_log(
        file_path, clf_name, function_name, parameter_pattern, value_pattern, include_nested, limit
    )
    return to_json(result)


@register_tool("transaction_log")
def compare_transaction_logs(
    log_path_1: str,
    log_path_2: str
) -> str:
    """
    Compare two transaction logs to identify differences.

    Use this to understand why one transaction succeeded and another failed,
    or to compare different execution paths.

    Args:
        log_path_1: Path to first transaction log
        log_path_2: Path to second transaction log

    Returns:
        JSON with:
        - log1: Summary of first transaction (success, errors, stats)
        - log2: Summary of second transaction (success, errors, stats)
        - comparison:
          - cdos_only_in_log1: CDOs used only in first log
          - cdos_only_in_log2: CDOs used only in second log
          - clfs_only_in_log1: CLFs executed only in first log
          - clfs_only_in_log2: CLFs executed only in second log
          - divergence_point: Where execution paths first diverged
    """
    tools = get_tools()
    result = tools['txn_log'].compare_transaction_logs(log_path_1, log_path_2)
    return to_json(result)


# =============================================================================
# Opcenter API Tools - Template-based API Execution with Learning
# =============================================================================

# Shop Floor API tools require both: module available AND group enabled in settings
if _api_tools_available and settings.is_group_enabled("api_shopfloor"):

    @mcp.tool()
    def list_opcenter_apis(filter: Optional[str] = None) -> str:
        """
        List available Opcenter APIs with their scenarios.

        Shows APIs that can be called using execute_opcenter_api, including
        both seed templates and learned examples from successful calls.

        Args:
            filter: Optional pattern to filter by (e.g., "Rack", "Move")

        Returns:
            JSON with list of APIs including:
            - name: API name (e.g., "TI_RackIn")
            - description: What the API does
            - scenarios: Available scenario names
            - source: "learned", "api_examples", or "both"
        """
        api_tools = get_api_tools()
        result = api_tools.list_apis(filter)
        return to_json(result)

    @mcp.tool()
    def get_opcenter_api_info(api_name: str) -> str:
        """
        Get detailed info about an Opcenter API and its scenarios.

        Shows all available scenarios with their parameters, making it
        clear what params are needed for each use case.

        Args:
            api_name: Name of the API (e.g., "TI_RackIn")

        Returns:
            JSON with:
            - name, description, endpoint, method
            - scenarios: List of scenarios with:
              - name: Scenario name
              - description: When to use this scenario
              - params: Required and optional parameters with paths
              - example: Sample input and output
        """
        api_tools = get_api_tools()
        result = api_tools.get_api_info(api_name)
        return to_json(result)

    @mcp.tool()
    def build_opcenter_api_request(
        api_name: str,
        params_json: str,
        extra_fields_json: Optional[str] = None
    ) -> str:
        """
        Build a JSON request from parameters without executing.

        Use this to preview what JSON will be sent before actually calling the API.
        Useful for verification and debugging.

        Args:
            api_name: API name (e.g., "TI_RackIn")
            params_json: JSON string of flat parameters
                        Example: '{"rack_name": "R1", "carrier_name": "CST_T8"}'
            extra_fields_json: Optional JSON string of extra fields to merge

        Returns:
            JSON with:
            - success: Whether a matching template was found
            - scenario_used: Which scenario was matched
            - json: The built JSON ready to send
            - warnings: Any issues (extra params, etc.)
            - missing_params: Required params not provided (if failed)
        """
        import json as json_module
        api_tools = get_api_tools()
        params = json_module.loads(params_json)
        extra_fields = json_module.loads(extra_fields_json) if extra_fields_json else None
        result = api_tools.build_request(api_name, params, extra_fields)
        return to_json(result)

    @mcp.tool()
    def execute_opcenter_api(
        api_name: str,
        params_json: Any = None,
        extra_fields_json: Any = None,
        raw_json: Any = None,
        dry_run: bool = False,
        server: Optional[str] = None
    ) -> str:
        """
        Execute an Opcenter API call.

        Can use templates (params_json) or raw JSON directly. Successful calls
        are automatically saved as learned examples for future use.

        Args:
            api_name: API name (e.g., "TI_RackIn")
            params_json: JSON string of flat parameters for template
                        Example: '{"selection_id": "CST_T8", "rack_name": "R1", "carrier_name": "CST_T8"}'
            extra_fields_json: Optional extra fields to merge into request
            raw_json: Raw JSON to send directly (skips template matching)
            dry_run: If true, build JSON but don't send (default false)
            server: Server name from config (default: dev)

        Returns:
            JSON with:
            - success: Whether API call succeeded
            - request_json: The JSON that was sent
            - scenario_used: Template used (null if raw_json)
            - response: Full API response
            - completion_message: Success message from API
            - learned: Whether call was saved as learned example
            - error: Error message if failed
        """
        import json as json_module
        api_tools = get_api_tools()

        # Handle both string and dict inputs (FastMCP may auto-parse JSON)
        def parse_json_param(val):
            if val is None:
                return None
            if isinstance(val, dict):
                return val
            return json_module.loads(val)

        params = parse_json_param(params_json)
        extra_fields = parse_json_param(extra_fields_json)
        raw = parse_json_param(raw_json)

        result = api_tools.execute_api(
            api_name=api_name,
            params=params,
            extra_fields=extra_fields,
            raw_json=raw,
            dry_run=dry_run,
            server=server
        )
        return to_json(result)

    @mcp.tool()
    def save_opcenter_api_example(
        api_name: str,
        scenario_name: str,
        description: str,
        params_json: str,
        example_input_json: str,
        example_output_json: str
    ) -> str:
        """
        Manually save an API example for teaching the system.

        Use this when you have a working API call pattern that should be
        remembered for future use.

        Args:
            api_name: API name (e.g., "TI_RackIn")
            scenario_name: Name for this scenario (e.g., "with_comments")
            description: When to use this scenario
            params_json: JSON array of parameter definitions, each with:
                        - name: Parameter name (e.g., "rack_name")
                        - path: JSON path (e.g., "Rack.Name")
                        - required: true/false
                        - type: "string", "list", etc.
                        - description: Optional description
            example_input_json: Sample parameter values as JSON
            example_output_json: Expected JSON output

        Returns:
            JSON with:
            - success: Whether saved
            - saved_to: File path where saved
        """
        import json as json_module
        api_tools = get_api_tools()

        params = json_module.loads(params_json)
        example_input = json_module.loads(example_input_json)
        example_output = json_module.loads(example_output_json)

        result = api_tools.save_example(
            api_name=api_name,
            scenario_name=scenario_name,
            description=description,
            params=params,
            example_input=example_input,
            example_output=example_output
        )
        return to_json(result)

    @mcp.tool()
    def get_opcenter_api_stats() -> str:
        """
        Get statistics about learned Opcenter API examples.

        Shows how many APIs and scenarios have been learned from
        successful API calls.

        Returns:
            JSON with:
            - total_apis: Number of APIs with learned scenarios
            - total_scenarios: Total learned scenarios
            - total_successful_calls: Total tracked successful calls
            - file_path: Path to learned examples file
        """
        api_tools = get_api_tools()
        result = api_tools.get_learned_stats()
        return to_json(result)


# =============================================================================
# Modeling API Tools - CRUD Operations on Modeling Objects
# =============================================================================

# Singleton for Modeling API tools
_modeling_tools_instance: Optional["ModelingAPITools"] = None


def get_modeling_tools() -> "ModelingAPITools":
    """Get or create ModelingAPITools singleton."""
    global _modeling_tools_instance
    if _modeling_tools_instance is None:
        _modeling_tools_instance = ModelingAPITools()
    return _modeling_tools_instance


if _modeling_tools_available and settings.is_group_enabled("api_modeling"):

    @mcp.tool()
    def modeling_list(
        cdo_name: str,
        filter: Optional[str] = None,
        select: Optional[str] = None,
        expand: Optional[str] = None,
        orderby: Optional[str] = None,
        top: Optional[int] = None,
        skip: Optional[int] = None,
        count: bool = False,
        dry_run: bool = False
    ) -> str:
        """
        Get all modeling entities of a CDO type.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'Product', 'BOM', 'Spec')
            filter: OData $filter expression (e.g., "Name eq 'Acme'")
            select: Comma-separated fields to return (e.g., "Name,Description")
            expand: Comma-separated related entities (e.g., "Locations,Roles")
            orderby: Sort order (e.g., "Name asc", "Description desc")
            top: Maximum number of results to return (default: no limit). Use to limit response size.
            skip: Number of records to skip (for pagination)
            count: Include total count in response
            dry_run: If True, show request details without executing

        Returns:
            JSON with list of entities or request preview if dry_run
        """
        tools = get_modeling_tools()
        result = tools.get_all(
            cdo_name=cdo_name,
            filter=filter,
            select=select.split(",") if select else None,
            expand=expand.split(",") if expand else None,
            orderby=orderby,
            top=top,
            skip=skip,
            count=count,
            dry_run=dry_run
        )
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_get(
        cdo_name: str,
        name: str,
        revision: Optional[str] = None,
        use_ror: bool = False,
        select: Optional[str] = None,
        expand: Optional[str] = None,
        dry_run: bool = False
    ) -> str:
        """
        Get a single modeling entity by name.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'BOM')
            name: Entity name (e.g., 'Acme', 'BOM001')
            revision: Specific revision number (for revisioned objects)
            use_ror: Use Revision of Record (default: False)
            select: Comma-separated fields to return
            expand: Comma-separated related entities to include
            dry_run: If True, show request details without executing

        Returns:
            JSON with entity data or request preview if dry_run
        """
        tools = get_modeling_tools()
        result = tools.get_by_name(
            cdo_name=cdo_name,
            name=name,
            revision=revision,
            use_ror=use_ror,
            select=select.split(",") if select else None,
            expand=expand.split(",") if expand else None,
            dry_run=dry_run
        )
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_create(
        cdo_name: str,
        data_json: str,
        dry_run: bool = False
    ) -> str:
        """
        Create a new modeling entity.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'Product')
            data_json: JSON string with entity data including Name and other fields
                      Example: '{"Name": "NewFactory", "Description": "My factory"}'
            dry_run: If True, show request details without executing

        Returns:
            JSON with creation confirmation or request preview if dry_run
        """
        import json as json_module
        tools = get_modeling_tools()
        data = json_module.loads(data_json) if isinstance(data_json, str) else data_json
        result = tools.create(cdo_name=cdo_name, data=data, dry_run=dry_run)
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_update(
        cdo_name: str,
        name: str,
        data_json: str,
        revision: Optional[str] = None,
        sync: bool = False,
        dry_run: bool = False
    ) -> str:
        """
        Update an existing modeling entity.

        Args:
            cdo_name: CDO name
            name: Entity name to update
            data_json: JSON string with fields to update
            revision: Specific revision (for revisioned objects)
            sync: Create if not exists (upsert behavior)
            dry_run: If True, show request details without executing

        Returns:
            JSON with update confirmation or request preview if dry_run
        """
        import json as json_module
        tools = get_modeling_tools()
        data = json_module.loads(data_json) if isinstance(data_json, str) else data_json
        result = tools.update(
            cdo_name=cdo_name,
            name=name,
            data=data,
            revision=revision,
            sync=sync,
            dry_run=dry_run
        )
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_delete(
        cdo_name: str,
        name: str,
        delete_all_revisions: bool = False,
        dry_run: bool = False
    ) -> str:
        """
        Delete a modeling entity.

        Args:
            cdo_name: CDO name
            name: Entity name to delete
            delete_all_revisions: Delete all revisions (for revisioned objects)
            dry_run: If True, show request details without executing

        Returns:
            JSON with deletion confirmation or request preview if dry_run
        """
        tools = get_modeling_tools()
        result = tools.delete(
            cdo_name=cdo_name,
            name=name,
            delete_all_revisions=delete_all_revisions,
            dry_run=dry_run
        )
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_create_revision(
        cdo_name: str,
        data_json: str,
        dry_run: bool = False
    ) -> str:
        """
        Create a new revision of a revisioned modeling object.

        Args:
            cdo_name: CDO name (e.g., 'BOM', 'Spec')
            data_json: JSON string with Name, Revision, and optional fields
                      Example: '{"Name": "BOM001", "Revision": "2", "Description": "Rev 2"}'
            dry_run: If True, show request details without executing

        Returns:
            JSON with revision creation confirmation or request preview if dry_run
        """
        import json as json_module
        tools = get_modeling_tools()
        data = json_module.loads(data_json) if isinstance(data_json, str) else data_json
        result = tools.create_revision(cdo_name=cdo_name, data=data, dry_run=dry_run)
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def modeling_perform_event(
        cdo_name: str,
        name: str,
        event_name: str,
        data_json: Optional[str] = None,
        dry_run: bool = False
    ) -> str:
        """
        Perform an event on a modeling entity via its Maint CDO.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'Product')
            name: Entity name
            event_name: Event to perform
            data_json: Optional JSON string with event payload
            dry_run: If True, show request details without executing

        Returns:
            JSON with event result or request preview if dry_run
        """
        import json as json_module
        tools = get_modeling_tools()
        data = None
        if data_json:
            data = json_module.loads(data_json) if isinstance(data_json, str) else data_json
        result = tools.perform_event(
            cdo_name=cdo_name,
            name=name,
            event_name=event_name,
            data=data,
            dry_run=dry_run
        )
        from opcenter_api.modeling import result_to_dict
        return to_json(result_to_dict(result))


# =============================================================================
# Query API Tools - Execute Inquiries, Advanced Queries, Ad-hoc SQL
# =============================================================================

# Singleton for Query API tools
_query_tools_instance: Optional["QueryAPITools"] = None


def get_query_tools() -> "QueryAPITools":
    """Get or create QueryAPITools singleton."""
    global _query_tools_instance
    if _query_tools_instance is None:
        _query_tools_instance = QueryAPITools()
    return _query_tools_instance


if _query_tools_available and settings.is_group_enabled("api_query"):

    @mcp.tool()
    def query_advanced(
        query_name: str,
        query_type: str = "system",
        parameters_json = None,
        dry_run: bool = False
    ) -> str:
        """
        Execute a named Advanced Query or User Query.

        Args:
            query_name: Name of the query (e.g., 'GetEmployeesByRole')
            query_type: 'system' for Designer queries, 'user' for user queries
            parameters_json: Optional JSON array of parameters
                            Example: '[{"name": "Role", "value": "Admin"}]'
            dry_run: If True, show request details without executing

        How to discover available queries:
            - System queries: Use search_queries(pattern="%") to search local Designer database
            - User queries: Use modeling_list(cdo_name="UserQuery") to list from server

        Returns:
            JSON with query results or request preview if dry_run
        """
        import json as json_module
        tools = get_query_tools()
        parameters = None
        if parameters_json:
            if isinstance(parameters_json, str):
                parameters = json_module.loads(parameters_json)
            elif isinstance(parameters_json, list):
                parameters = parameters_json
            else:
                parameters = parameters_json
        result = tools.execute_advanced_query(
            query_name=query_name,
            query_type=query_type,
            parameters=parameters,
            dry_run=dry_run
        )
        from opcenter_api.query import result_to_dict
        return to_json(result_to_dict(result))

    @mcp.tool()
    def query_adhoc(
        query_text: str,
        parameters_json = None,
        max_rows: Optional[int] = None,
        dry_run: bool = False
    ) -> str:
        """
        Execute an ad-hoc SQL query.

        WARNING: This executes raw SQL against the Opcenter database.
        Use with caution and ensure proper authorization.

        Args:
            query_text: SQL query text
                       Example: "SELECT ContainerId, ContainerName FROM Container"
            parameters_json: Optional JSON array of parameters
            max_rows: Maximum rows to return (default: no limit). Adds Oracle FETCH FIRST N ROWS ONLY.
            dry_run: If True, show request details without executing

        Returns:
            JSON with query results or request preview if dry_run
        """
        import json as json_module
        tools = get_query_tools()
        parameters = None
        if parameters_json:
            if isinstance(parameters_json, str):
                parameters = json_module.loads(parameters_json)
            elif isinstance(parameters_json, list):
                parameters = parameters_json
            else:
                parameters = parameters_json
        result = tools.execute_adhoc(
            query_text=query_text,
            parameters=parameters,
            max_rows=max_rows,
            dry_run=dry_run
        )
        from opcenter_api.query import result_to_dict
        return to_json(result_to_dict(result))


# =============================================================================
# Main Entry Point
# =============================================================================

# Global watcher service instance
_watcher_service: Optional[MdbWatcherService] = None


def _setup_watcher_callbacks(watcher_service: MdbWatcherService, logger):
    """
    Set up database swap callbacks for the watcher.

    This function handles the case where the database may not exist yet,
    by using allow_missing=True and setting up callbacks that will work
    once the database is created.
    """
    # Get or create Database instance, allowing missing file
    # The database singleton will be created now but won't open connection
    # until the file exists and a query is made
    db = Database.get_instance(DB_PATH, allow_missing=True)

    watcher_service.set_swap_callbacks(
        on_before_swap=db.prepare_for_swap,
        on_after_swap=db.complete_swap
    )
    logger.info("Database swap callbacks configured")


def main():
    """Main entry point for the MCP server."""
    global _watcher_service

    import logging
    logging.basicConfig(level=logging.INFO)
    logger = logging.getLogger(__name__)

    # Log tool group configuration
    logger.info("Tool group configuration:")
    for group in get_all_groups():
        status = "enabled" if settings.is_group_enabled(group) else "DISABLED"
        logger.info(f"  {group}: {status}")

    # Start MDB watcher for real-time Designer sync
    if settings.enable_watcher and MDB_PATH and os.path.exists(MDB_PATH):
        logger.info(f"Starting MDB watcher for: {MDB_PATH}")
        _watcher_service = MdbWatcherService.get_instance(MDB_PATH, DB_PATH)

        # Wire up the database swap callbacks
        # This works even if the SQLite file doesn't exist yet -
        # the watcher will create it and the callbacks will coordinate
        _setup_watcher_callbacks(_watcher_service, logger)

        _watcher_service.start()
    elif not settings.enable_watcher:
        logger.info("MDB watcher disabled in config/settings.json")
    else:
        logger.info(f"MDB watcher disabled (MDB file not found: {MDB_PATH})")

    # Run MCP server
    mcp.run()


if __name__ == "__main__":
    main()
