# Opcenter Assistant MVP

General-purpose OpCenter query assistant. Ask natural language questions about
containers, racks, work orders, lots, and more — it builds and runs SQL against
the OpCenter database via the MCP server.

## Prerequisites

- Python 3.11+ installed and in PATH
- OpCenter MCP server (separate repo `opcenter_mcp`) available
- TI LLM Gateway access (Nemotron model) — configured in `config.yaml`

## How to Run

### 1. Install dependencies

```powershell
cd ..\..\..\opcenter_mvp
pip install -r requirements.txt
```

### 2. Configure

Edit `config.yaml`:
- `mcp_server.command` — Python executable for the MCP server
- `mcp_server.cwd` — Working directory of the MCP server repo
- `mcp_server.sqlite_path` — Path to `InSiteSemi.sqlite`
- `llm_gateway` — LLM Gateway URL, model, team ID

### 3. Start the MCP server (Terminal 1)

```powershell
set PYTHONPATH=.;..\opcenter_mcp\src;..\opcenter_mcp\Lib\site-packages
python -m opcenter_mcp.server
```

### 4. Start the agent (Terminal 2)

```powershell
cd ..\..\..\opcenter_mvp
set PYTHONPATH=src;.\Lib\site-packages
python -m opcenter_mvp.main
```

### 5. Ask questions

Once the agent starts, type your question:

```
> Get all container details for container ID 12345
> Get all the fields of CDO ABC.
> Write a query to find which container in in which rack.
```

### Commands

| Command | Description |
|---------|-------------|
| `/tools` | List available MCP tools |
| `/reset` | Clear conversation history |
| `/trace` | Show tool call ledger from last answer |
| `/steps` | Show detailed step history from last answer |
| `/mode single` | Single-agent mode (default) |
| `/mode multi` | Multi-agent (LangGraph) mode |
| `/exit` | Quit |
