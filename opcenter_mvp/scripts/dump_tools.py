#!/usr/bin/env python3
"""
Dump all tools exposed by the MCP server with descriptions and schemas.
Marks which tools are allowed/blocked in this project.
"""
import sys
from pathlib import Path

# Add src to path
sys.path.insert(0, str(Path(__file__).parent.parent / "src"))

import json
from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient


def main():
    print("MCP Tool Dumper")
    print("=" * 80)

    config = load_config()
    client = MCPClient(config)

    try:
        client.start()
    except Exception as e:
        print(f"Failed to start MCP client: {e}")
        print("\nMake sure:")
        print("  - MCP server is installed (pip install -e /path/to/opcenter_mcp)")
        print("  - config.yaml has correct mcp_server.command/args/cwd/env")
        return 1

    # Get all tools from server (before filtering)
    # We need to access the raw list_tools result
    if not client._session:
        print("Session not initialized")
        return 1

    try:
        # list_tools is async, need to run it
        import asyncio
        try:
            loop = asyncio.get_running_loop()
        except RuntimeError:
            loop = None

        if loop and loop.is_running():
            import concurrent.futures
            with concurrent.futures.ThreadPoolExecutor() as executor:
                future = executor.submit(asyncio.run, client._session.list_tools())
                all_tools = future.result().tools
        else:
            all_tools = asyncio.run(client._session.list_tools()).tools
    except Exception as e:
        print(f"Failed to list tools: {e}")
        return 1

    # Categorize tools
    allowed_names = client._allowed_tools
    blocked_names = client._blocked_tools

    allowed = []
    blocked = []
    unknown = []

    for tool in all_tools:
        # MCP 2.x uses 'parameters', MCP 1.x used 'inputSchema'
        schema = getattr(tool, 'parameters', None) or getattr(tool, 'inputSchema', None)
        info = {
            "name": tool.name,
            "description": tool.description or "(no description)",
            "parameters": schema or {"type": "object", "properties": {}},
        }
        if tool.name in allowed_names:
            allowed.append(info)
        elif tool.name in blocked_names or tool.name.startswith("modeling_"):
            blocked.append(info)
        else:
            unknown.append(info)

    # Print summary
    print(f"\nTotal tools from server: {len(all_tools)}")
    print(f"  Allowed (exposed to model): {len(allowed)}")
    print(f"  Blocked (never shown to model): {len(blocked)}")
    print(f"  Unknown (not in allow/block list): {len(unknown)}")

    # Print allowed tools
    print("\n" + "=" * 80)
    print("ALLOWED TOOLS (exposed to model)")
    print("=" * 80)
    for tool in sorted(allowed, key=lambda t: t["name"]):
        print(f"\n  {tool['name']}")
        print(f"    Description: {tool['description']}")
        params = tool['parameters']
        props = params.get('properties', {})
        if props:
            print(f"    Parameters:")
            for pname, pinfo in props.items():
                ptype = pinfo.get('type', 'unknown')
                pdesc = pinfo.get('description', '')
                required = pname in params.get('required', [])
                req_str = " (required)" if required else ""
                print(f"      - {pname}: {ptype}{req_str} - {pdesc}")

    # Print blocked tools
    print("\n" + "=" * 80)
    print("BLOCKED TOOLS (never shown to model)")
    print("=" * 80)
    for tool in sorted(blocked, key=lambda t: t["name"]):
        print(f"\n  {tool['name']}")
        print(f"    Description: {tool['description']}")

    # Print unknown tools
    if unknown:
        print("\n" + "=" * 80)
        print("UNKNOWN TOOLS (not in allow/block list - review needed)")
        print("=" * 80)
        for tool in sorted(unknown, key=lambda t: t["name"]):
            print(f"\n  {tool['name']}")
            print(f"    Description: {tool['description']}")

    client.stop()
    return 0


if __name__ == "__main__":
    sys.exit(main())