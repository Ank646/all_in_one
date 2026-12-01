#!/usr/bin/env python
import sys
import os

# Add src to path
sys.path.insert(0, os.path.join(os.path.dirname(__file__), 'src'))

# Set PYTHONPATH for subprocesses
os.environ['PYTHONPATH'] = os.path.join(os.path.dirname(__file__), 'src')

from opcenter_mcp.server import main

if __name__ == "__main__":
    main()