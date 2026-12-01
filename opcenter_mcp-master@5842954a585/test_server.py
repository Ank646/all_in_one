import sys
sys.path.insert(0, 'src')

from opcenter_mcp.server import mcp, get_tools
from opcenter_mcp.config import settings

print("=== Opcenter MCP Server Test ===")
print(f"SQLite path: {settings.sqlite_path}")
print(f"MDB path: {settings.mdb_path}")
print(f"Enable watcher: {settings.enable_watcher}")
print()

print("Tool groups enabled:")
for group in ['designer', 'api_shopfloor', 'api_modeling', 'api_query', 'cd_tools', 'transaction_log']:
    print(f"  {group}: {settings.is_group_enabled(group)}")
print()

# Test database connection
try:
    tools = get_tools()
    print("Database connection: OK")
    print("Tools initialized:")
    for name, tool in tools.items():
        print(f"  {name}: {type(tool).__name__}")
except Exception as e:
    print(f"Database connection FAILED: {e}")
    import traceback
    traceback.print_exc()

print()
print("MCP server object:", mcp)
print("MCP tools registered:", len(mcp._tools))
print()
print("=== Test complete - server can start ===")