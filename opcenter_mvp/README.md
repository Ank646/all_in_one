# Opcenter Assistant MVP

> **Start here:** [docs/GUIDE.md](docs/GUIDE.md) - features, architecture, how to run, test and extend, in simple words.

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
| `/mode orchestrator` | Orchestrator pipeline (default) |
| `/mode legacy_single` | Old single-agent loop (comparison only) |
| `/mode legacy_multi` | Old LangGraph multi-agent pipeline (comparison only) |
| `/exit` | Quit |


### 6. Test with the required answers

```powershell
pip install "mcp<2"
set OPCENTER_TOKEN=<token>
set PYTHONPATH=src
python scripts/run_eval.py --only Q01 Q03 Q05 Q07
python scripts/run_eval.py --mode legacy_single     # old pipeline, for comparison
```

- The MCP server needs mcp 1.x (`pip install "mcp<2"`). It won't start with mcp 2.x.
- Questions and required answers: `tests/eval_questions.yaml`. Report: `traces/eval_<time>.md`.

## Architecture (orchestrator)

One agent loop replaces the old single/multi modes (`src/opcenter_mvp/orchestrator/`):

1. **Fast path** (`fast_path.py`) - simple lookups ("fields of CDO X", "schema of table T") are answered
   directly from MCP with **0 LLM calls**. Anything multi-part falls through.
2. **Plan + gather** (`engine.py`, `prompt.py`) - the model breaks the question into sub-questions with the
   `plan` tool *in the same turn* as its first tool calls. All tool calls of a turn run **in parallel**
   (`tools.py`), results are cached per session and duplicate calls are blocked.
3. **Composite tools** - `describe_cdo` (cdo + hierarchy + all fields incl. inherited + methods),
   `describe_table` (schema + CDOs + existing queries), `run_sql` (executes SQL via `query_adhoc`;
   Oracle errors come back to the model so it can fix column names).
4. **Rendering** (`render.py`) - results are shown as compact tables; never cut mid-JSON. Partial
   results are explicitly marked `[PARTIAL: showing K of N rows]`.
5. **Deterministic checks** (`checks.py`) - before an answer is shown: every SQL block must have been
   executed successfully, every CLF block must have passed `validate_clf`, every planned sub-question
   must be addressed. One repair turn is allowed; otherwise the answer carries a "Not fully verified" note.
6. **Budgets** - turns, tool calls and wall-clock time are capped (`orchestrator:` in `config.yaml`);
   on budget exhaustion the model must answer from the evidence it has.

Follow-up questions get the last 3 Q/A pairs as context. Offline tests: `PYTHONPATH=src pytest tests/test_orchestrator.py`.
