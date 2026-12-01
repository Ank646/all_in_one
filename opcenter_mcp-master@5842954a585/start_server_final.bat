@echo off
set PYTHONPATH=src
cd /d C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585
echo Starting Opcenter MCP Server...
echo PYTHONPATH=%PYTHONPATH%
echo.
venv\Scripts\python.exe -m opcenter_mcp.server