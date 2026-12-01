"""
Quick test to verify the MCP server tools work correctly with new token-saving parameters.

Run: python -m pytest tests/test_mcp_server.py
Or:  python tests/test_mcp_server.py
"""

import sys
import os
from pathlib import Path

# Add src to path for testing
sys.path.insert(0, str(Path(__file__).parent.parent / "src"))

from opcenter_mcp.server import (
    get_cdo,
    search_cdos,
    get_cdo_fields,
    get_clf,
    search_clfs,
    get_cdo_method,
    get_functions,
    search_functions,
    get_table_schema,
    search_tables,
    get_query,
    search_queries,
    find_field_references,
    find_cdo_references,
    find_clf_triggers,
    get_statistics,
    global_search,
)


def print_result(label: str, result: str, max_len: int = 500):
    """Print result with truncation."""
    print(f"\n{label}")
    print("-" * len(label))
    print(result[:max_len] + "..." if len(result) > max_len else result)


def main():
    print("=" * 70)
    print("  OPCENTER MCP SERVER TOOLS TEST")
    print("  Testing new token-saving parameters")
    print("=" * 70)

    # ==================== CDO TOOLS ====================
    print("\n\n[CDO TOOLS]")

    print_result("1. get_cdo('Container')", get_cdo("Container"))

    print_result("2. get_cdo('Container', include_description=False)",
                 get_cdo("Container", include_description=False))

    print_result("3. search_cdos('Container', limit=5)",
                 search_cdos("Container", limit=5))

    print_result("4. search_cdos('Container', names_only=True, limit=5)",
                 search_cdos("Container", names_only=True, limit=5))

    print_result("5. get_cdo_fields('Container', fields_only=True)",
                 get_cdo_fields("Container", fields_only=True))

    # ==================== CLF TOOLS ====================
    print("\n\n[CLF TOOLS]")

    print_result("6. get_clf('MoveIn_Execute', include_code=False)",
                 get_clf("MoveIn_Execute", include_code=False))

    print_result("7. get_clf('MoveIn_Execute', include_code=False, include_description=False)",
                 get_clf("MoveIn_Execute", include_code=False, include_description=False))

    print_result("8. search_clfs('Execute', names_only=True, limit=5)",
                 search_clfs("Execute", names_only=True, limit=5))

    print_result("9. get_cdo_method('MoveIn', 'Execute', include_code=False)",
                 get_cdo_method("MoveIn", "Execute", include_code=False), max_len=300)

    # ==================== FUNCTION TOOLS ====================
    print("\n\n[FUNCTION TOOLS]")

    print_result("10. get_functions('if')", get_functions("if"))

    print_result("11. get_functions('if', include_parameters=False)",
                 get_functions("if", include_parameters=False))

    print_result("12. search_functions('Query', names_only=True, limit=5)",
                 search_functions("Query", names_only=True, limit=5))

    # ==================== DATABASE TOOLS ====================
    print("\n\n[DATABASE TOOLS]")

    print_result("13. get_table_schema('Container', include_columns=False)",
                 get_table_schema("Container", include_columns=False))

    print_result("14. get_table_schema('Container', columns_full=False, indexes_full=False)",
                 get_table_schema("Container", columns_full=False, indexes_full=False), max_len=800)

    print_result("15. search_tables('Container', names_only=True, limit=5)",
                 search_tables("Container", names_only=True, limit=5))

    # ==================== QUERY TOOLS ====================
    print("\n\n[QUERY TOOLS]")

    print_result("16. search_queries('Container', names_only=True, limit=5)",
                 search_queries("Container", names_only=True, limit=5))

    print_result("17. get_query('ContainerOfProduct', include_sql=False)",
                 get_query("ContainerOfProduct", include_sql=False))

    # ==================== ANALYSIS TOOLS ====================
    print("\n\n[ANALYSIS TOOLS]")

    print_result("18. find_field_references('Container', 'ContainerName', count_only=True)",
                 find_field_references("Container", "ContainerName", count_only=True))

    print_result("19. find_field_references('Container', 'ContainerName', category='clfs', limit=3)",
                 find_field_references("Container", "ContainerName", category="clfs", limit=3))

    print_result("20. find_cdo_references('Container', count_only=True)",
                 find_cdo_references("Container", count_only=True))

    print_result("21. find_cdo_references('Container', category='children')",
                 find_cdo_references("Container", category="children"))

    print_result("22. find_clf_triggers('MoveIn_Execute', count_only=True)",
                 find_clf_triggers("MoveIn_Execute", count_only=True))

    # ==================== SEARCH TOOLS ====================
    print("\n\n[SEARCH TOOLS]")

    print_result("23. global_search('Container', count_only=True)",
                 global_search("Container", count_only=True))

    print_result("24. global_search('Container', names_only=True, limit=3)",
                 global_search("Container", names_only=True, limit=3))

    print_result("25. global_search('Execute', entity_types='clf', count_only=True)",
                 global_search("Execute", entity_types="clf", count_only=True))

    print_result("26. get_statistics()", get_statistics(), max_len=800)

    # ==================== SUMMARY ====================
    print("\n" + "=" * 70)
    print("  ALL TESTS COMPLETED!")
    print("=" * 70)
    print("\nNew token-saving parameters available:")
    print("""
  CDO Tools:
    - get_cdo: include_description
    - search_cdos: names_only
    - get_cdo_fields: fields_only

  CLF Tools:
    - get_clf: include_code, include_description
    - search_clfs: names_only
    - get_cdo_method: include_code, include_description

  Function Tools:
    - get_functions: include_description, include_parameters
    - search_functions: names_only

  Database Tools:
    - get_table_schema: include_columns, include_indexes, columns_full, indexes_full
    - search_tables: names_only

  Query Tools:
    - get_query: include_description, include_sql, include_parameters
    - search_queries: names_only

  Analysis Tools:
    - find_field_references: category, count_only
    - find_cdo_references: category, count_only
    - find_clf_triggers: trigger_type, count_only

  Search Tools:
    - global_search: count_only, names_only
""")
    print("\nTo use with Claude Code, add the following to your MCP settings:")
    print("""
{
  "mcpServers": {
    "opcenter-codebase": {
      "command": "venv/Scripts/python.exe",
      "args": ["-m", "opcenter_mcp.server"],
      "cwd": "C:\\\\Users\\\\A0510179\\\\Desktop\\\\Opceneter AI",
      "env": {
        "PYTHONPATH": "src"
      }
    }
  }
}
""")


if __name__ == "__main__":
    main()
