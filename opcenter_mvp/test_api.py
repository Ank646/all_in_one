import sys
sys.path.insert(0, r"C:\Users\a1274603\agent\opcenter_mvp\src")

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient

config = load_config()
mcp = MCPClient(config)
mcp.start()

print("MCP Server connected!")
print(f"Tools available: {len(mcp.list_tools())}")

# Test 1: List tools related to query
tools = mcp.list_tools()
query_tools = [t for t in tools if 'query' in t['name'].lower()]
print(f"\nQuery-related tools:")
for t in query_tools:
    print(f"  - {t['name']}: {t.get('description', '')[:80]}")

# Test 2: Try query_adhoc with a simple query
print("\n--- Testing query_adhoc ---")
result = mcp.call_tool("query_adhoc", {
    "query_text": "SELECT TOP 5 ContainerId, ContainerName FROM Container",
    "max_rows": 5
})
print(f"OK: {result.ok}")
if result.ok:
    print(f"Data: {result.data}")
else:
    print(f"Error: {result.error}")

# Test 3: Try query_advanced
print("\n--- Testing query_advanced ---")
result = mcp.call_tool("query_advanced", {
    "query_name": "ContainerInquiry_1",
    "query_type": "system",
    "parameters_json": "[]",
    "dry_run": False
})
print(f"OK: {result.ok}")
if result.ok:
    print(f"Data: {result.data}")
else:
    print(f"Error: {result.error}")

mcp.stop()