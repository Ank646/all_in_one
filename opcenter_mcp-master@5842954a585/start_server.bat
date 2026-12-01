@echo off
cd /d C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585
echo Starting Opcenter MCP Server...
echo.
venv\Scripts\python.exe -m opcenter_mcp.server 2>&1
echo.
echo Server stopped. Exit code: %ERRORLEVEL%
pause