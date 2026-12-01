#!/usr/bin/env python
"""
Convenience script to run the Opcenter MCP server.

Usage:
    python run_server.py
"""

import sys
import os

# Add the src directory to the path so imports work correctly
sys.path.insert(0, os.path.join(os.path.dirname(__file__), 'src'))

from opcenter_mcp.server import main

if __name__ == "__main__":
    main()
