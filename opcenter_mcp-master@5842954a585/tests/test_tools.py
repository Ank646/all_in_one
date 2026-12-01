"""
Comprehensive test suite for Opcenter MES codebase tools.

Run with: python -m pytest tests/test_tools.py
Or:       python tests/test_tools.py

Outputs JSON files to ./test_output/ directory for each tool category.
"""

import sys
import json
from pathlib import Path
from datetime import datetime

# Add src to path for testing
sys.path.insert(0, str(Path(__file__).parent.parent / "src"))

from opcenter_mcp import (
    Database,
    CDOTools,
    CLFTools,
    FunctionTools,
    DatabaseSchemaTools,
    QueryTools,
    AnalysisTools,
    SearchTools
)

# Output directory for JSON results
OUTPUT_DIR = Path(__file__).parent.parent / "test_output"


def ensure_output_dir():
    """Create output directory if it doesn't exist."""
    OUTPUT_DIR.mkdir(exist_ok=True)


def write_json(filename: str, data: dict):
    """Write data to a JSON file in the output directory."""
    filepath = OUTPUT_DIR / filename
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2, default=str)
    print(f"  Written: {filepath}")


def test_cdo_tools(db: Database):
    """Test all CDOTools methods including new token-saving parameters."""
    print("\n[CDO TOOLS TESTS]")
    tools = CDOTools(db)
    results = {}

    # Test get_cdo (default)
    results['get_cdo'] = tools.get_cdo(name="TI_SurveillanceStart")
    print("  - get_cdo('TI_SurveillanceStart')")

    # Test get_cdo without description
    results['get_cdo_no_desc'] = tools.get_cdo(name="TI_SurveillanceStart", include_description=False)
    print("  - get_cdo('TI_SurveillanceStart', include_description=False)")

    # Test search_cdos (default)
    results['search_cdos'] = tools.search_cdos("TrackIn")
    print("  - search_cdos('TrackIn')")

    # Test search_cdos with names_only
    results['search_cdos_names_only'] = tools.search_cdos("TrackIn", names_only=True)
    print("  - search_cdos('TrackIn', names_only=True)")

    # Test get_cdo_hierarchy
    results['get_cdo_hierarchy'] = tools.get_cdo_hierarchy(name="TrackInLot")
    print("  - get_cdo_hierarchy('TrackInLot')")

    # Test get_cdo_fields (default - full details)
    results['get_cdo_fields'] = tools.get_cdo_fields(name="TrackInLot", include_inherited=False)
    print("  - get_cdo_fields('TrackInLot')")

    # Test get_cdo_fields with fields_only (minimal - field, type, is_list, is_inherited)
    results['get_cdo_fields_minimal'] = tools.get_cdo_fields(name="TrackInLot", include_inherited=False, fields_only=True)
    print("  - get_cdo_fields('TrackInLot', fields_only=True)")

    # Test get_cdo_fields with inheritance and fields_only
    results['get_cdo_fields_inherited_minimal'] = tools.get_cdo_fields(name="TrackInLot", include_inherited=True, fields_only=True)
    print("  - get_cdo_fields('TrackInLot', include_inherited=True, fields_only=True)")

    # Test get_cdo_methods
    results['get_cdo_methods'] = tools.get_cdo_methods(name="TrackInLot")
    print("  - get_cdo_methods('TrackInLot')")

    # Test get_cdo_methods with inheritance
    results['get_cdo_methods_inherited'] = tools.get_cdo_methods(name="TrackInLot", include_inherited=True)
    print("  - get_cdo_methods('TrackInLot', include_inherited=True)")

    # Test get_root_cdos
    results['get_root_cdos'] = tools.get_root_cdos()
    print("  - get_root_cdos()")

    # Test get_abstract_cdos
    results['get_abstract_cdos'] = tools.get_abstract_cdos(limit=20)
    print("  - get_abstract_cdos()")

    # Test get_cdos_by_table
    results['get_cdos_by_table'] = tools.get_cdos_by_table("TrackInLot")
    print("  - get_cdos_by_table('TrackInLot')")

    write_json("cdo_tools_results.json", results)
    print("  [CDO TOOLS: COMPLETE]")


def test_clf_tools(db: Database):
    """Test all CLFTools methods including new token-saving parameters."""
    print("\n[CLF TOOLS TESTS]")
    tools = CLFTools(db)
    results = {}

    # ==================== CLF Tools ====================

    # Test get_clf (default - includes metadata + code)
    results['get_clf'] = tools.get_clf(clf_name="TI_TrackInLot_Execute_User")
    print("  - get_clf('TI_TrackInLot_Execute_User')")

    # Test get_clf without code (metadata only - significant token savings)
    results['get_clf_no_code'] = tools.get_clf(clf_name="TI_TrackInLot_Execute_User", include_code=False)
    print("  - get_clf('TI_TrackInLot_Execute_User', include_code=False)")

    # Test get_clf without description
    results['get_clf_no_desc'] = tools.get_clf(clf_name="TI_TrackInLot_Execute_User", include_description=False)
    print("  - get_clf('TI_TrackInLot_Execute_User', include_description=False)")

    # Test get_clf minimal (no code, no description)
    results['get_clf_minimal'] = tools.get_clf(clf_name="TI_TrackInLot_Execute_User", include_code=False, include_description=False)
    print("  - get_clf('TI_TrackInLot_Execute_User', include_code=False, include_description=False)")

    # Test search_clfs (default)
    results['search_clfs'] = tools.search_clfs(pattern="Execute", limit=10)
    print("  - search_clfs('Execute')")

    # Test search_clfs with names_only
    results['search_clfs_names_only'] = tools.search_clfs(pattern="Execute", names_only=True, limit=10)
    print("  - search_clfs('Execute', names_only=True)")

    # Test search_clfs with type filter and names_only
    results['search_clfs_by_type_names'] = tools.search_clfs(pattern="", clf_type="ServiceProcessing", names_only=True, limit=10)
    print("  - search_clfs(clf_type='ServiceProcessing', names_only=True)")

    # ==================== Method Tools (CDO + Event context) ====================

    # Test get_cdo_method (default - includes code)
    results['get_cdo_method'] = tools.get_cdo_method(cdo_name="LotSchedule", method_name="ExecuteSubServices")
    print("  - get_cdo_method('LotSchedule', 'ExecuteSubServices')")

    # Test get_cdo_method without code
    results['get_cdo_method_no_code'] = tools.get_cdo_method(cdo_name="LotSchedule", method_name="ExecuteSubServices", include_code=False)
    print("  - get_cdo_method('LotSchedule', 'ExecuteSubServices', include_code=False)")

    # Test get_cdo_method minimal
    results['get_cdo_method_minimal'] = tools.get_cdo_method(
        cdo_name="LotSchedule", method_name="ExecuteSubServices",
        include_code=False, include_description=False
    )
    print("  - get_cdo_method('LotSchedule', 'ExecuteSubServices', include_code=False, include_description=False)")

    # Test get_event_clfs
    results['get_event_clfs'] = tools.get_event_clfs(
        cdo_name="TI_SurveillanceStart",
        event_name="UserDefinedCDOMethod",
        include_inherited=False
    )
    print("  - get_event_clfs('TI_SurveillanceStart', 'UserDefinedCDOMethod')")

    # Test get_event_clfs with inheritance
    results['get_event_clfs_inherited'] = tools.get_event_clfs(
        cdo_name="MoveIn",
        event_name="Initialize",
        include_inherited=True
    )
    print("  - get_event_clfs('MoveIn', 'Initialize', include_inherited=True)")

    # Test get_event_handlers
    results['get_event_handlers'] = tools.get_event_handlers(event_name="Initialize", limit=10)
    print("  - get_event_handlers('Initialize')")

    # Test get_event_handlers by CDO
    results['get_event_handlers_by_cdo'] = tools.get_event_handlers(cdo_name="TrackInLot", limit=20)
    print("  - get_event_handlers(cdo_name='TrackInLot')")

    write_json("clf_tools_results.json", results)
    print("  [CLF TOOLS: COMPLETE]")


def test_function_tools(db: Database):
    """Test all FunctionTools methods including new token-saving parameters."""
    print("\n[FUNCTION TOOLS TESTS]")
    tools = FunctionTools(db)
    results = {}

    # Test get_function (default - full details)
    results['get_function_single'] = tools.get_function("if")
    print("  - get_function('if')")

    # Test get_function without description
    results['get_function_no_desc'] = tools.get_function("if", include_description=False)
    print("  - get_function('if', include_description=False)")

    # Test get_function without parameters
    results['get_function_no_params'] = tools.get_function("if", include_parameters=False)
    print("  - get_function('if', include_parameters=False)")

    # Test get_function minimal
    results['get_function_minimal'] = tools.get_function("if", include_description=False, include_parameters=False)
    print("  - get_function('if', include_description=False, include_parameters=False)")

    # Test get_function (multiple)
    results['get_function_multiple'] = tools.get_function(["if", "call"])
    print("  - get_function(['if', 'call'])")

    # Test get_function (multiple) minimal
    results['get_function_multiple_minimal'] = tools.get_function(["if", "call"], include_description=False, include_parameters=False)
    print("  - get_function(['if', 'call'], include_description=False, include_parameters=False)")

    # Test search_functions (default)
    results['search_functions'] = tools.search_functions("Query")
    print("  - search_functions('Query')")

    # Test search_functions with names_only
    results['search_functions_names_only'] = tools.search_functions("Query", names_only=True)
    print("  - search_functions('Query', names_only=True)")

    # Test get_function_usage (single)
    results['get_function_usage_single'] = tools.get_function_usage("if", limit=10)
    print("  - get_function_usage('if')")

    # Test get_function_usage (multiple - CLFs using ALL these functions)
    results['get_function_usage_multiple'] = tools.get_function_usage(["if", "call"], limit=10)
    print("  - get_function_usage(['if', 'call'])")

    # Test get_function_types
    results['get_function_types'] = tools.get_function_types()
    print("  - get_function_types()")

    # Test search_functions with type filter and names_only
    results['search_functions_by_type_names'] = tools.search_functions(pattern="", type_name="FlowControl", names_only=True, limit=20)
    print("  - search_functions(type_name='FlowControl', names_only=True)")

    write_json("function_tools_results.json", results)
    print("  [FUNCTION TOOLS: COMPLETE]")


def test_database_tools(db: Database):
    """Test all DatabaseSchemaTools methods including new token-saving parameters."""
    print("\n[DATABASE SCHEMA TOOLS TESTS]")
    tools = DatabaseSchemaTools(db)
    results = {}

    # Test get_table_schema (default - full details)
    results['get_table_schema'] = tools.get_table_schema("Container")
    print("  - get_table_schema('Container')")

    # Test get_table_schema without columns
    results['get_table_schema_no_cols'] = tools.get_table_schema("Container", include_columns=False)
    print("  - get_table_schema('Container', include_columns=False)")

    # Test get_table_schema without indexes
    results['get_table_schema_no_idx'] = tools.get_table_schema("Container", include_indexes=False)
    print("  - get_table_schema('Container', include_indexes=False)")

    # Test get_table_schema with minimal columns (name, sql_type, is_primary_key only)
    results['get_table_schema_cols_minimal'] = tools.get_table_schema("Container", columns_full=False)
    print("  - get_table_schema('Container', columns_full=False)")

    # Test get_table_schema with minimal indexes (name, is_unique, is_disabled only)
    results['get_table_schema_idx_minimal'] = tools.get_table_schema("Container", indexes_full=False)
    print("  - get_table_schema('Container', indexes_full=False)")

    # Test get_table_schema fully minimal
    results['get_table_schema_minimal'] = tools.get_table_schema("Container", columns_full=False, indexes_full=False)
    print("  - get_table_schema('Container', columns_full=False, indexes_full=False)")

    # Test search_tables (default)
    results['search_tables'] = tools.search_tables("Container", limit=10)
    print("  - search_tables('Container')")

    # Test search_tables with names_only
    results['search_tables_names_only'] = tools.search_tables("Container", names_only=True, limit=10)
    print("  - search_tables('Container', names_only=True)")

    # Test get_cdo_to_table_mapping
    results['get_cdo_to_table_mapping'] = tools.get_cdo_to_table_mapping("Container")
    print("  - get_cdo_to_table_mapping('Container')")

    # Test get_field_to_column_mapping
    results['get_field_to_column_mapping'] = tools.get_field_to_column_mapping("Container", "LeadFree")
    print("  - get_field_to_column_mapping('Container', 'LeadFree')")

    # Test get_table_types
    results['get_table_types'] = tools.get_table_types()
    print("  - get_table_types()")

    # Test get_table_categories
    results['get_table_categories'] = tools.get_table_categories()
    print("  - get_table_categories()")

    write_json("database_tools_results.json", results)
    print("  [DATABASE TOOLS: COMPLETE]")


def test_query_tools(db: Database):
    """Test all QueryTools methods including new token-saving parameters."""
    print("\n[QUERY TOOLS TESTS]")
    tools = QueryTools(db)
    results = {}

    # Test search_queries (default)
    results['search_queries'] = tools.search_queries("Container", limit=10)
    print("  - search_queries('Container')")

    # Test search_queries with names_only
    results['search_queries_names_only'] = tools.search_queries("Container", names_only=True, limit=10)
    print("  - search_queries('Container', names_only=True)")

    if results['search_queries'] and len(results['search_queries']) > 0:
        query_name = results['search_queries'][0]['name']

        # Test get_query (default - full details)
        results['get_query'] = tools.get_query(name=query_name)
        print(f"  - get_query('{query_name}')")

        # Test get_query without description
        results['get_query_no_desc'] = tools.get_query(name=query_name, include_description=False)
        print(f"  - get_query('{query_name}', include_description=False)")

        # Test get_query without SQL
        results['get_query_no_sql'] = tools.get_query(name=query_name, include_sql=False)
        print(f"  - get_query('{query_name}', include_sql=False)")

        # Test get_query without parameters
        results['get_query_no_params'] = tools.get_query(name=query_name, include_parameters=False)
        print(f"  - get_query('{query_name}', include_parameters=False)")

        # Test get_query minimal (metadata only)
        results['get_query_minimal'] = tools.get_query(
            name=query_name,
            include_description=False,
            include_sql=False,
            include_parameters=False
        )
        print(f"  - get_query('{query_name}', include_description=False, include_sql=False, include_parameters=False)")

    write_json("query_tools_results.json", results)
    print("  [QUERY TOOLS: COMPLETE]")


def test_analysis_tools(db: Database):
    """Test all AnalysisTools methods including new token-saving parameters."""
    print("\n[ANALYSIS TOOLS TESTS]")
    tools = AnalysisTools(db)
    results = {}

    # Test find_cdo_references (default - all categories)
    results['find_cdo_references'] = tools.find_cdo_references("TrackInLot", limit=10)
    print("  - find_cdo_references('TrackInLot')")

    # Test find_cdo_references with category filter
    results['find_cdo_references_children'] = tools.find_cdo_references("TrackInLot", category="children", limit=10)
    print("  - find_cdo_references('TrackInLot', category='children')")

    results['find_cdo_references_events'] = tools.find_cdo_references("TrackInLot", category="events", limit=10)
    print("  - find_cdo_references('TrackInLot', category='events')")

    # Test find_cdo_references with count_only
    results['find_cdo_references_count'] = tools.find_cdo_references("TrackInLot", count_only=True)
    print("  - find_cdo_references('TrackInLot', count_only=True)")

    # Test find_field_references (default - all categories)
    results['find_field_references'] = tools.find_field_references("Container", "ContainerName", limit=10)
    print("  - find_field_references('Container', 'ContainerName')")

    # Test find_field_references with category filter
    results['find_field_references_clfs'] = tools.find_field_references("Container", "ContainerName", category="clfs", limit=10)
    print("  - find_field_references('Container', 'ContainerName', category='clfs')")

    results['find_field_references_queries'] = tools.find_field_references("Container", "ContainerName", category="queries", limit=10)
    print("  - find_field_references('Container', 'ContainerName', category='queries')")

    # Test find_field_references with count_only
    results['find_field_references_count'] = tools.find_field_references("Container", "ContainerName", count_only=True)
    print("  - find_field_references('Container', 'ContainerName', count_only=True)")

    # Test find_clf_triggers (default - all types)
    results['find_clf_triggers'] = tools.find_clf_triggers("MoveIn_Execute", limit=10)
    print("  - find_clf_triggers('MoveIn_Execute')")

    # Test find_clf_triggers with trigger_type filter
    results['find_clf_triggers_events'] = tools.find_clf_triggers("MoveIn_Execute", trigger_type="events", limit=10)
    print("  - find_clf_triggers('MoveIn_Execute', trigger_type='events')")

    results['find_clf_triggers_derived'] = tools.find_clf_triggers("MoveIn_Execute", trigger_type="derived", limit=10)
    print("  - find_clf_triggers('MoveIn_Execute', trigger_type='derived')")

    # Test find_clf_triggers with count_only
    results['find_clf_triggers_count'] = tools.find_clf_triggers("MoveIn_Execute", count_only=True)
    print("  - find_clf_triggers('MoveIn_Execute', count_only=True)")

    # Test get_clf_execution_flow
    results['get_clf_execution_flow'] = tools.get_clf_execution_flow(
        cdo_name="TrackInLot",
        method_name="Execute_User",
        max_depth=5
    )
    print("  - get_clf_execution_flow('TrackInLot', 'Execute_User')")

    # Test find_similar_clfs
    results['find_similar_clfs'] = tools.find_similar_clfs("MoveIn_Execute", limit=10)
    print("  - find_similar_clfs('MoveIn_Execute')")

    write_json("analysis_tools_results.json", results)
    print("  [ANALYSIS TOOLS: COMPLETE]")


def test_search_tools(db: Database):
    """Test all SearchTools methods including new token-saving parameters."""
    print("\n[SEARCH TOOLS TESTS]")
    tools = SearchTools(db)
    results = {}

    # Test global_search (default - full results)
    results['global_search'] = tools.global_search("Container", limit=5)
    print("  - global_search('Container')")

    # Test global_search with count_only (most token efficient)
    results['global_search_count_only'] = tools.global_search("Container", count_only=True)
    print("  - global_search('Container', count_only=True)")

    # Test global_search with names_only
    results['global_search_names_only'] = tools.global_search("Container", names_only=True, limit=5)
    print("  - global_search('Container', names_only=True)")

    # Test global_search with entity filter and count_only
    results['global_search_cdos_count'] = tools.global_search("Move", entity_types=['cdo'], count_only=True)
    print("  - global_search('Move', entity_types=['cdo'], count_only=True)")

    # Test global_search with entity filter and names_only
    results['global_search_clfs_names'] = tools.global_search("Execute", entity_types=['clf'], names_only=True, limit=10)
    print("  - global_search('Execute', entity_types=['clf'], names_only=True)")

    # Test get_statistics
    results['get_statistics'] = tools.get_statistics()
    print("  - get_statistics()")

    # Test get_cdo_inheritance_tree
    results['get_cdo_inheritance_tree'] = tools.get_cdo_inheritance_tree(root_cdo="ContainerTxn", max_depth=2)
    print("  - get_cdo_inheritance_tree('ContainerTxn')")

    # Test get_cdo_inheritance_tree from default root
    results['get_cdo_inheritance_tree_default'] = tools.get_cdo_inheritance_tree(max_depth=1)
    print("  - get_cdo_inheritance_tree(default root)")

    # Test list_enums
    results['list_enums_clf_types'] = tools.list_enums("CLFTypes")
    print("  - list_enums('CLFTypes')")

    results['list_enums_clf_events'] = tools.list_enums("CLFEvents")
    print("  - list_enums('CLFEvents')")

    # Test list_available_enums
    results['list_available_enums'] = tools.list_available_enums()
    print("  - list_available_enums()")

    write_json("search_tools_results.json", results)
    print("  [SEARCH TOOLS: COMPLETE]")


def main():
    """Run all tests and output results to JSON files."""
    # Database path relative to project root
    project_root = Path(__file__).parent.parent
    db_path = project_root / "data" / "database" / "InSiteSemi.sqlite"

    # Fallback to old location if not found
    if not db_path.exists():
        db_path = project_root / "InSiteSemi.sqlite"

    print(f"\n{'='*60}")
    print("  OPCENTER MES TOOLS TEST SUITE")
    print("  (Including new token-saving parameters)")
    print(f"{'='*60}")
    print(f"\nDatabase: {db_path}")
    print(f"Exists: {db_path.exists()}")
    print(f"Output directory: {OUTPUT_DIR}")

    if not db_path.exists():
        print("\nERROR: Database file not found!")
        return 1

    ensure_output_dir()

    # Write test run metadata
    metadata = {
        "test_run": datetime.now().isoformat(),
        "database": str(db_path),
        "output_directory": str(OUTPUT_DIR)
    }

    try:
        with Database(str(db_path)) as db:
            test_cdo_tools(db)
            test_clf_tools(db)
            test_function_tools(db)
            test_database_tools(db)
            test_query_tools(db)
            test_analysis_tools(db)
            test_search_tools(db)

            metadata["status"] = "SUCCESS"
            metadata["completed"] = datetime.now().isoformat()

            print(f"\n{'='*60}")
            print("  ALL TESTS COMPLETED SUCCESSFULLY!")
            print(f"{'='*60}")
            print(f"\nResults written to: {OUTPUT_DIR}")
            print("Files generated:")
            for f in OUTPUT_DIR.glob("*.json"):
                print(f"  - {f.name}")

            return 0

    except Exception as e:
        metadata["status"] = "FAILED"
        metadata["error"] = f"{type(e).__name__}: {e}"
        print(f"\nERROR: {type(e).__name__}: {e}")
        import traceback
        traceback.print_exc()
        return 1

    finally:
        write_json("_test_metadata.json", metadata)


if __name__ == "__main__":
    sys.exit(main())
