import sys
sys.path.insert(0, r"C:\Users\a1274603\agent\opcenter_mvp\src")

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.query_pipeline_llm import run_query_pipeline

config = load_config()
mcp = MCPClient(config)
mcp.start()

result = run_query_pipeline(
    'write a query to get all the container details given a container id',
    mcp_client=mcp,
    config=config
)

print("=== INTENT ===")
print(result.get("intent", {}))

print("\n=== ANCHOR TABLE ===")
print(result.get("anchor_table", {}))

print("\n=== REFERENCE QUERIES ===")
ref = result.get("reference_queries", [])
if ref:
    for r in ref:
        print(f"  - {r}")
else:
    print("  (none found)")

print("\n=== BUILT QUERY ===")
built = result.get("built_query", {})
print(f"SQL: {built.get('sql', 'N/A')}")
print(f"Parameters: {built.get('parameters', [])}")

print("\n=== VALIDATION ===")
print(result.get("validation", {}))

mcp.stop()