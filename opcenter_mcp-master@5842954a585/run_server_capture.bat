@echo off
cd /d C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585
echo Starting server...
venv\Scripts\python.exe -m opcenter_mcp.server > server_log.txt 2>&1
echo Server exited with code: %ERRORLEVEL%