import sys
sys.path.insert(0, r"C:\Users\a1274603\agent\opcenter_mvp\src")

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient

config = load_config()
mcp = MCPClient(config)
mcp.start()

result = mcp.call_tool("get_table_schema", {"table_name": "Container", "include_columns": True, "include_indexes": False, "columns_full": True})
print(f"OK: {result.ok}")
if result.ok:
    import json
    data = json.loads(result.data) if isinstance(result.data, str) else result.data
    print(f"Type: {type(data)}")
    print(f"Keys: {data.keys() if isinstance(data, dict) else 'N/A'}")
    if isinstance(data, dict):
        cols = data.get("columns", [])
        print(f"Columns count: {len(cols)}")
        for c in cols[:5]:
            print(f"  {c}")
mcp.stop()