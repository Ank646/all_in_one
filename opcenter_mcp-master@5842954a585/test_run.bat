@echo off
cd /d C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585
venv\Scripts\python.exe -c "print('hello')" > test_output.txt 2>&1
echo Exit code: %ERRORLEVEL%
type test_output.txt