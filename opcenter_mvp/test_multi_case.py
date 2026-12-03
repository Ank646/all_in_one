import sys
sys.path.insert(0, r"C:\Users\a1274603\agent\opcenter_mvp\src")

from opcenter_mvp.agent import run_agent_streaming
from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient

config = load_config()
mcp = MCPClient(config)
mcp.start()

def on_thinking(s): print(f"  [THINKING] {s}")
def on_tool_start(n, a): print(f"  [TOOL START] {n}({a})")
def on_tool_complete(n, ok, s): print(f"  [TOOL COMPLETE] {n} -> {'OK' if ok else 'FAIL'} {s[:80]}")
def on_final(a):
    try:
        print(f"\nFINAL ANSWER:\n{a}")
    except UnicodeEncodeError:
        safe = a.encode('ascii', errors='replace').decode('ascii')
        print(f"\nFINAL ANSWER:\n{safe}")

# Test multi-agent mode with case-insensitive CDO name
from opcenter_mvp.agents.loop import run_agent_loop

result = run_agent_loop(
    'give me fields of cdo Ti_AVISamplingMatrix',
    config=config,
    mcp_client=mcp,
    max_steps=15,
    on_thinking=on_thinking,
    on_tool_start=on_tool_start,
    on_tool_complete=on_tool_complete,
    on_final=on_final,
    agent_mode="multi",
)
print("\n--- RESULT ---")
print(f"Answer length: {len(result['answer'])}")
print(f"Steps: {result['steps']}")
print(f"Tool calls: {len(result['tool_calls'])}")
for tc in result['tool_calls']:
    print(f"  {tc['step']}. {tc['tool']}({tc['args']}) -> {'OK' if tc['ok'] else 'FAIL'}")
print(f"Metadata: {result.get('metadata', {})}")
mcp.stop()