import sys
sys.path.insert(0, r"C:\Users\a1274603\agent\opcenter_mvp\src")

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient

config = load_config()
mcp = MCPClient(config)
mcp.start()

print("=== Checking if TI_AVISamplingMatrix exists ===\n")

# Try search_cdos with various patterns
patterns = ["%AVISamplingMatrix%", "%AVI%", "%AVI%Sampling%", "%SamplingMatrix%"]

for pattern in patterns:
    print(f"Search: {pattern}")
    result = mcp.call_tool("search_cdos", {"pattern": pattern, "names_only": True, "limit": 10})
    if result.ok:
        data = result.data
        if isinstance(data, str):
            import json
            data = json.loads(data)
        if isinstance(data, list) and data:
            for item in data:
                name = item.get("name", item) if isinstance(item, dict) else item
                print(f"  Found: {name}")
        else:
            print(f"  (empty)")
    else:
        print(f"  Error: {result.error}")
    print()

# Try get_cdo_fields with exact uppercase name
print("=== get_cdo_fields with TI_AVISamplingMatrix ===")
result = mcp.call_tool("get_cdo_fields", {"name": "TI_AVISamplingMatrix", "include_inherited": True})
print(f"OK: {result.ok}")
if result.ok:
    print(f"Data: {result.data}")
else:
    print(f"Error: {result.error}")

# Try get_cdo with exact uppercase name
print("\n=== get_cdo with TI_AVISamplingMatrix ===")
result = mcp.call_tool("get_cdo", {"name": "TI_AVISamplingMatrix"})
print(f"OK: {result.ok}")
if result.ok:
    print(f"Data: {result.data}")
else:
    print(f"Error: {result.error}")

mcp.stop()