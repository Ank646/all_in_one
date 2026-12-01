"""
Entry point for running the MCP server as a module.

Usage:
    python -m src.opcenter_mcp

Or from the src directory:
    python -m opcenter_mcp
"""

from .server import main

if __name__ == "__main__":
    main()
