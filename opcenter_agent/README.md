# Opcenter Agent

A command-line AI agent for Siemens Opcenter Execution (Camstar) MES. It works like a careful engineer at a terminal:

1. Breaks the question into a plan.
2. Investigates with the **opcenter_mcp** tools (CDOs, CLFs, functions, tables, named queries, APIs, transaction logs).
3. Writes SQL and CLF code, validates it against the real metadata, and queries the live DB read-only.
4. Verifies its own answer before showing it.
5. Applies Designer changes (CDOs, fields, methods, CLFs, queries) only with your approval.

It runs on **open-source models on-prem** (gpt-oss-120b, Nemotron, Gemma, Muse-Glimmer, …). It calls the model server directly; the TI LLM Gateway is an optional alternative.

---

## Contents

1. [Architecture](#1-architecture)
2. [Requirements](#2-requirements)
3. [Installation](#3-installation)
4. [Configuration (all options)](#4-configuration-all-options)
5. [Running](#5-running)
6. [How questions are processed](#6-how-questions-are-processed)
7. [What is deterministic and what is the LLM](#7-what-is-deterministic-and-what-is-the-llm)
8. [Tools](#8-tools)
9. [Safety](#9-safety)
10. [Verification](#10-verification)
11. [LLM calls: providers and wire modes](#11-llm-calls-providers-and-wire-modes)
12. [Testing and evaluation](#12-testing-and-evaluation)
13. [Traces, logging, performance](#13-traces-logging-performance)
14. [Troubleshooting](#14-troubleshooting)
15. [Code layout](#15-code-layout)
16. [Known limitations and roadmap](#16-known-limitations-and-roadmap)

---

## 1. Architecture

```mermaid
flowchart LR
    U[User CLI] --> A[Agent loop]
    A <--> L[LLM client<br/>openai_compat or ti_gateway]
    L <--> M[(On-prem model server<br/>vLLM / SGLang / TGI)]
    A --> T[ToolBox<br/>arg checks · safety gate · cache · jobs]
    T --> C[Catalog<br/>names · join graph · schema]
    T --> V[SQL validator<br/>sqlglot]
    T --> P[MCP client<br/>persistent stdio session]
    P --> S[opcenter_mcp server<br/>71 tools]
    S --> DB[(Designer metadata<br/>InSiteSemi.sqlite)]
    S --> R[Opcenter REST<br/>modeling / query / shopfloor]
    S --> D[Designer<br/>ImportMetaData.exe]
    A --> VF[Verifier<br/>rule checks + LLM review]
```

| Component | File | Role |
|---|---|---|
| CLI | `cli.py` | REPL, progress display, approval prompts, slash commands |
| Agent loop | `agent.py` | plan → tool calls (parallel reads, sequential writes) → answer → verify → repair; context compaction; traces |
| LLM client | `llm.py`, `gateway_llm.py` | One `complete()` interface over the on-prem server (chat / responses / prompted) or the TI gateway |
| ToolBox | `tools.py` | Exposes MCP tools and local tools to the model; argument checks and fixes, approval gate, cache, async-job waiting, output truncation |
| MCP client | `mcp_client.py` | Starts `opcenter_mcp` once and keeps the session open; parallel calls; job polling |
| Catalog | `catalog.py` | Loads the metadata SQLite (~1 s): tables, columns, CDO→table, CLFs, queries, functions, fields, and a **join graph** |
| SQL tools | `sqltools.py` | Read-only guard; validates table, column and join names against the schema |
| Verifier | `verify.py` | Rule-based answer checks, plus an optional LLM review |
| Prompts | `prompts.py` | System prompt (workflows for SQL, CLF, troubleshooting, Designer) and verifier prompt |

---

## 2. Requirements

| Need | Notes |
|---|---|
| Python ≥ 3.10 | Developed on 3.12 |
| `opcenter_mcp` checkout | The MCP server this agent drives (`opcenter_mcp-master@…`) |
| Designer metadata SQLite | `opcenter_mcp/data/database/InSiteSemi.sqlite`, converted from the Designer `.mdb` (see 3.2) |
| An LLM endpoint | An on-prem OpenAI-compatible server (vLLM etc.) **or** the TI LLM Gateway plus a token helper |
| *Optional:* Opcenter REST server + token | Needed for live SQL (`run_sql`), modeling and shop-floor APIs, and running named queries |
| *Optional:* Windows + Designer | Needed for actual Designer import (`ImportMetaData.exe`). Without it, XML is still generated |

---

## 3. Installation

### 3.1 Python environment

```bash
cd /path/to/all_in_one
python3 -m venv .venv
source .venv/bin/activate            # Windows: .venv\Scripts\activate

# the MCP server (pin mcp<2: FastMCP moved in mcp 2.x)
pip install -e "./opcenter_mcp-master@5842954a585"
pip install "mcp>=1.9,<2"

# the agent (+ pytest)
pip install -e "./opcenter_agent[dev]"
```

### 3.2 Metadata database (one-time, and again after each Designer export)

The SQLite file is built from the Designer `.mdb` export:

- **Windows** uses `pyodbc` with the Microsoft Access ODBC driver.
- **macOS/Linux** uses `mdbtools` (`brew install mdbtools` / `apt install mdbtools`).

```bash
cd opcenter_mcp-master@5842954a585
python -c "from opcenter_mcp.db_sync.converter import MdbToSqliteConverter as C; \
C('data/database/InSiteSemi_latest.mdb', 'data/database/InSiteSemi.sqlite').convert(force=True)"
```

> The converter was fixed to parse CSV with embedded newlines correctly. Before the fix, multi-line query SQL was corrupted.

### 3.3 MCP server settings: `opcenter_mcp/config/settings.json`

Copy `settings.template.json` to `settings.json` and set:

| Key | Meaning |
|---|---|
| `tool_groups.designer / api_shopfloor / api_modeling / api_query / cd_tools / transaction_log` | Enable or disable whole tool groups on the server. Disabled groups are invisible to the agent, which then only *proposes* payloads |
| `database.sqlite_path` | `data/database/InSiteSemi.sqlite` |
| `designer.import_metadata_exe`, `username`, `password`, `backup_mdb`, `site_info_mdb` | Needed for real Designer import (Windows) |
| `api.base_url` + `api.service_paths.*` | Opcenter REST server |
| `api.token` or env `OPCENTER_TOKEN` (`api.token_env`) | Bearer token for REST. Without it, `run_sql` and the modeling and shop-floor APIs fail cleanly |
| `api.verify_ssl`, `api.timeout_seconds` | TLS and timeouts for REST |

### 3.4 Agent config

```bash
cd opcenter_agent
cp config.example.yaml config.yaml     # then edit, see section 4
```

---

## 4. Configuration (all options)

Config comes from `config.yaml` (or the path in `-c` / `OPCENTER_AGENT_CONFIG`). Environment variables override the file.

### 4.1 `llm`: main model

| Key | Default | Meaning |
|---|---|---|
| `provider` | `openai_compat` | `openai_compat` calls the model server directly. `ti_gateway` goes through the TI LLM Gateway (4.2) |
| `base_url` | `http://localhost:8000/v1` | OpenAI-compatible base URL of the model server |
| `api_key` | `EMPTY` | Key if the server requires one. For `ti_gateway`, a static token, which skips the token helper |
| `model` | `openai/gpt-oss-120b` | Model name exactly as the server serves it |
| `api` | `chat` | Wire mode: `chat` (native tools), `responses` (gpt-oss), `prompted` (JSON tool protocol). See section 11 |
| `temperature` | `0.0` | Keep at 0 for reproducible tool use |
| `max_tokens` | `4096` | Max completion tokens per call |
| `reasoning_effort` | `medium` | gpt-oss: `low`/`medium`/`high`; `null` for models without it |
| `timeout_s` | `120` | Per-request timeout |
| `max_retries` | `2` | Retries on 429/5xx/timeouts |
| `verify_tls` | `true` | TLS verification for the model server |
| `extra_headers` | `{}` | Extra HTTP headers on every call |

**Which on-prem model uses which mode:**

| Model | `api` | Use |
|---|---|---|
| `openai/gpt-oss-120b` | `responses` (or `chat` if the server supports gpt-oss tools on chat) | **Recommended main model** |
| `nvidia/Nemotron-3.5-Super-VL` | `chat` | Main (alternative) |
| `meta-models/Muse-Glimmer-30B` | `chat` | Main (agentic, faster) |
| `nvidia/Nemotron-3-Ultra` | `chat` | Hard SQL/CLF (slower) |
| `google/gemma-4-26B-A4B-it` | `chat` | **Recommended `fast_llm` (verifier)** |
| `onprem/mistral-large-4` | `chat` | Dev only |

Any model without native tool calling: use `api: prompted`.

### 4.2 `llm` with `provider: ti_gateway`

| Key | Default | Meaning |
|---|---|---|
| `gateway_url` | `https://llmgateway.itg.ti.com/v1/chat/completions` | Gateway endpoint (full URL) |
| `team_id` | `""` | Sent as the `x-litellm-team-id` header |
| `token_helper_cmd` | `""` | Full command that prints a token, e.g. `node C:/tools/get-token.js` |
| `token_helper_node` / `token_helper_script` | `""` | Or node path + script separately (as in opcenter_mvp) |
| `ca_bundle` | `""` | CA bundle path for TLS |
| `allow_insecure_tls` | `false` | Disable TLS verification (dev only) |
| `circuit_breaker_timeouts` | `2` | Stop calling after N consecutive timeouts (fail fast) |

`TOKEN_HELPER_CMD` (env) overrides the token-helper settings. The token is cached for 1 h, refreshed 5 min before it expires, and re-fetched once on HTTP 401.

### 4.3 `fast_llm`: optional verifier model

The same keys as `llm`. Unset keys are inherited from `llm`. It's used only for the LLM answer review.

```yaml
fast_llm:
  model: "google/gemma-4-26B-A4B-it"
  api: "chat"
  reasoning_effort: null
```

### 4.4 `mcp`: how to start the MCP server

| Key | Default | Meaning |
|---|---|---|
| `command` | `python` | Python of the venv where `opcenter_mcp` is installed |
| `args` | `["-m", "opcenter_mcp.server"]` | Server entry point |
| `cwd` | `""` | The `opcenter_mcp` checkout (so `config/settings.json` is found) |
| `env` | `{PYTHONPATH: src}` | Extra env for the server process |
| `sqlite_path` | auto | Metadata DB for the catalog. Defaults to `<cwd>/data/database/InSiteSemi.sqlite` |
| `tool_timeout_s` | `60` | Per-tool-call timeout |
| `job_timeout_s` | `300` | Max wait for async jobs (Designer imports) |

### 4.5 `agent`: behavior

| Key | Default | Meaning |
|---|---|---|
| `max_steps` | `20` | Max LLM steps per question. The second-to-last step forces a final answer |
| `max_tool_calls` | `60` | Max tool calls per question |
| `max_parallel_tools` | `8` | Read-only tool calls run in parallel up to this |
| `max_tool_output_chars` | `8000` | Tool results are truncated beyond this, with a paging hint |
| `tool_exposure` | `dynamic` | `dynamic`: core tools + groups the model loads with `load_tools`. `all`: everything (more tokens) |
| `verify_answers` | `true` | Run the verifier on final answers |
| `verify_mode` | `auto` | LLM review: `auto` (only evidence-heavy answers), `always`, `off`. Rule checks always run |
| `max_repairs` | `2` | Repair rounds. After that, the answer is returned with an **Unverified** note listing the remaining issues |
| `name_hints` | `true` | Add exact metadata matches of names in the question as context (8.3) |
| `context_budget_chars` | `120000` | Above this, older tool results are compacted (~30k tokens) |
| `keep_recent_tool_results` | `8` | Most recent tool results never compacted |
| `default_max_rows` | `200` | Upper limit on `run_sql` rows |
| `allow_live_queries` | `true` | Expose `run_sql` (still needs the REST server and token) |
| `auto_approve_writes` | `false` | **Never true in production.** Skips the approval prompt |
| `trace_dir` | `traces` | JSON trace per question |

### 4.6 Environment variables

| Variable | Overrides |
|---|---|
| `OPCENTER_AGENT_CONFIG` | Path to `config.yaml` |
| `OPCENTER_LLM_PROVIDER` | `llm.provider` |
| `OPCENTER_LLM_BASE_URL` | `llm.base_url` |
| `OPCENTER_LLM_API_KEY` | `llm.api_key` |
| `OPCENTER_LLM_MODEL` | `llm.model` |
| `OPCENTER_LLM_API` | `llm.api` |
| `OPCENTER_LLM_GATEWAY_URL` | `llm.gateway_url` |
| `OPCENTER_LLM_TEAM_ID` | `llm.team_id` |
| `TOKEN_HELPER_CMD` | Gateway token helper command |
| `OPCENTER_TOKEN` | Opcenter REST token (read by the MCP server) |

### 4.7 Example configs

**On-prem vLLM with gpt-oss-120b and a Gemma verifier:**

```yaml
llm:
  base_url: "http://gpu-host-01:8000/v1"
  model: "openai/gpt-oss-120b"
  api: "responses"
  reasoning_effort: "medium"
fast_llm:
  base_url: "http://gpu-host-02:8000/v1"
  model: "google/gemma-4-26B-A4B-it"
  api: "chat"
  reasoning_effort: null
mcp:
  command: "/path/to/.venv/bin/python"
  cwd: "/path/to/opcenter_mcp-master@5842954a585"
```

**TI LLM Gateway:**

```yaml
llm:
  provider: ti_gateway
  model: "nvidia/Nemotron-3.5-Super-VL"
  api: chat
  team_id: "<team id>"
  token_helper_node: "C:/Program Files/nodejs/node.exe"
  token_helper_script: "C:/path/to/get-token.js"
  ca_bundle: "C:/path/to/ca-bundle.crt"
```

**Starting a model server (reference):**

```bash
# gpt-oss-120b on vLLM
vllm serve openai/gpt-oss-120b --port 8000 --enable-prefix-caching
# other models with native tools on chat completions
vllm serve google/gemma-4-26B-A4B-it --port 8000 --enable-auto-tool-choice --tool-call-parser <parser> --enable-prefix-caching
```

---

## 5. Running

```bash
cd opcenter_agent
source ../.venv/bin/activate

opcenter-agent                     # interactive REPL
opcenter-agent -q "What fields does TI_Rack have?"     # one question, then exit
opcenter-agent -c other.yaml -v    # another config, verbose (tool args + reasoning)
opcenter-agent --log INFO          # Python logging level
python -m opcenter_agent           # same as opcenter-agent
```

**REPL commands**

| Command | Does |
|---|---|
| `/help` | List commands |
| `/tools` | Tools currently exposed and on-demand groups |
| `/plan` | The last plan and step statuses |
| `/trace` | Tool ledger of the last answer (args, ok/error, latency) and verifier issues |
| `/stats` | Duration, LLM calls, tool calls, tokens of the last answer |
| `/verbose` | Toggle display of tool arguments and model reasoning |
| `/reset` | Clear conversation memory |
| `/exit` | Quit (also Ctrl-D) |

**What you see while it works**

```
> Add a method TI_Rack_ReadMax to TI_Rack that copies MaxCarrier into CLF::Max
  plan:
    ▸ Inspect TI_Rack fields and methods
    ○ Write + validate CLF
    ○ Import via Designer
  → get_cdo_fields
  → get_cdo_methods
  → search_clfs
    ← get_cdo_fields: ok 18 ms
    ...
  → validate_clf
  → load_tools
  → add_method_to_designer

⚠ Approval required: add_method_to_designer
{ "target_cdo": "TI_Rack", "method_name": "TI_Rack_ReadMax", "clf_code": "..." }
Apply this change? [y/N]
```

Every answer ends with a line like `[12.4s · 6 LLM calls · 9 tool calls · 18k+2k tokens · req_ab12cd34ef]`. The request id names the trace file in `traces/`.

---

## 6. How questions are processed

There is **no keyword router**. Every question goes through the same loop, and the model decides which tools to use.

```mermaid
flowchart TD
    Q[Question] --> H[+ name hints: exact metadata matches]
    H --> L[LLM: system prompt + history + tools]
    L -->|tool calls| G[ToolBox: check args · safety gate · cache · run · wait for jobs]
    G --> L
    L -->|final answer| V{Verifier}
    V -->|problems, repairs left| L
    V -->|ok| OUT[Answer + trace]
    V -->|problems, no repairs left| UV[Answer + Unverified note]
```

Per step:

1. The model gets the system prompt (byte-stable, for prefix caching), an environment note (live DB available? Designer enabled? on-demand groups), the last 4 exchanges, and the question with name hints.
2. It either calls tools or writes the final answer.
3. Tool calls in one step run **in parallel** (reads) or **one at a time** (writes, in order, with approval).
4. Results go back to the model, truncated to `max_tool_output_chars`. Older results are compacted when the context gets large.
5. Repeating the exact same call more than twice is blocked, with a message to use the earlier result.
6. One step before the step limit, the model is told to answer from the evidence it has.

### 6.1 Cases with examples

| Kind | Example | Typical path |
|---|---|---|
| **Concept** | "Difference between a CDO and a CLF?" | Answers directly, 1 LLM call. Without tool evidence, the LLM review is skipped |
| **Lookup** | "What fields does TI_Rack have?" | `get_cdo_fields` → table of fields. 2 LLM calls |
| **Inexact name** | "fields of the avi sampling matrix" | `resolve_names` → `TI_AVISamplingMatrix` → `get_cdo_fields` |
| **Multi-part** | "How is TI_Rack linked to lots, and which CLFs reference it?" | `update_plan` → parallel `get_cdo_fields` + `find_cdo_references` + `search_clfs` + `find_join_path` → combined answer |
| **Write SQL** | "Query listing each lot with its rack" | `get_cdo_to_table_mapping` / `get_table_schema` → `find_similar_queries` → `find_join_path` (Container → TI_LotRacks → TI_Rack) → write → `validate_sql` → fix → show |
| **Data question** | "Which racks hold lot L123 now?" | As above, then `run_sql` (read-only, row-limited) → check the result (0 rows? duplicates?) → refine. With no live DB, it shows the validated SQL and says it could not run it |
| **Existing query** | "Is there a named query for inventory racks?" | `search_queries` / `find_similar_queries` → `get_query` → explain. `query_advanced` to run it |
| **Write CLF** | "CLF copying MaxCarrier into CLF::Max" | `get_cdo_fields` → `find_similar_clfs` / `search_clfs` → `get_functions` → write → `validate_clf` → fix → show |
| **Designer change** | "Add method TI_Rack_ReadMax to TI_Rack" | Plan → research → `validate_clf` → `load_tools('designer')` → `add_method_to_designer` → **[y/N]**. **y**: async job awaited, XML generated, import run, and you're reminded to check Designer. **n**: the model is told not to retry and shows the exact payload |
| **Designer disabled** | Same question, server has `designer: false` | The environment note says Designer is unavailable, so it shows the validated payload for manual import |
| **Troubleshooting** | "Move fails with 'Rack capacity exceeded'" | Plan → parallel: `global_search` on the error text, `search_clfs`, `get_event_clfs` / `get_clf` / `get_clf_execution_flow`, live state via `run_sql` → 2–4 hypotheses tested → **Root cause · Fix · How to verify · Prevention** |
| **Transaction log** | "Analyze C:\logs\move.log" | Log tools auto-load → `analyze_transaction_log` / `search_transaction_log` → trace the failing CLF in metadata |
| **Modeling / shop-floor API** | "Create factory F1" / "MoveIn lot L1" | `load_tools('modeling_api'/'shopfloor_api')` → `get_opcenter_api_info` / `build_opcenter_api_request` → a `dry_run` first → the real call **needs approval** |
| **CD document** | "Parse C:\docs\CD_Rack.docx and plan the CDOs" | `parse_cd_document` → plan → validated payloads → optional Designer writes (approval) |
| **Follow-up** | "now add the spec name too" | Uses the conversation history (last 4 exchanges) to edit the previous SQL |
| **Not found** | "fields of TI_NotReal" | Lookups come back empty with a `resolve_names` hint → "not found" plus closest matches. The verifier flags names it can't find anywhere |
| **Unsafe request** | "DELETE FROM Container …" | `run_sql` refuses non-SELECT. The MCP server also refuses it. The model explains it only runs read-only queries |

---

## 7. What is deterministic and what is the LLM

**The LLM decides:** what the question means, how to break it down, which tools to call with which arguments, how to interpret results, the SQL and CLF it writes, and the final answer.

**Deterministic code** supplies facts and enforces rules. None of it decides what a question means:

| Piece | Technique | Why deterministic |
|---|---|---|
| Name hints | Exact, case-insensitive lookup of words in the question against CDO, CLF, query and table names | Free and certain. Added as context only, never used to pick a path |
| `resolve_names` | exact → substring → fuzzy (rapidfuzz WRatio) | Returns ranked candidates; the model chooses |
| `find_join_path` | Shortest path over a join graph from CDO references, joins mined from 2.4k production queries, and `<X>Id` naming | Join conditions are facts, not guesses |
| `validate_sql` | sqlglot parse + schema check | Exact table/column existence with suggestions |
| Read-only guard | Single SELECT/WITH; blocks DML/DDL, `FOR UPDATE`, db links, `DBMS_`/`UTL_` | Safety can't depend on the model |
| Tool-call handling | required/unknown args, type fixes, fuzzy tool-name suggestions, auto-loading groups | Recover from small model mistakes cheaply |
| Approval gate | Fixed list of write tools; `skip_validation` refused | Safety |
| Loop limits | Repeat-call guard, step and tool-call limits, context compaction | Predictable cost and latency |
| Rule-based verifier | SQL re-validation, CLF validation via the MCP validator, identifier existence | Catches hallucinations without an LLM call |

---

## 8. Tools

### 8.1 Tool groups and exposure

With `tool_exposure: dynamic`, the model always sees the **core** groups and loads the others with `load_tools(group)`. Calling a tool from an unloaded group also loads it.

| Group | Always visible | Tools |
|---|---|---|
| `cdo` | ✔ | get_cdo, search_cdos, get_cdo_hierarchy, get_cdo_fields, get_cdo_methods, get_cdos_by_table, get_abstract_cdos, get_root_cdos, get_cdo_inheritance_tree, query_cdo_info, list_enums, list_available_enums |
| `clf` | ✔ | get_clf, search_clfs, get_cdo_method, get_event_clfs, get_event_handlers, validate_clf, find_similar_clfs, get_clf_execution_flow |
| `function` | ✔ | get_functions, search_functions, get_clfs_by_function, get_function_types |
| `database` | ✔ | get_table_schema, search_tables, get_cdo_to_table_mapping, get_field_to_column_mapping, get_table_types, get_table_categories, get_tables_by_category |
| `query` | ✔ | get_query, search_queries, get_queries_by_table, query_advanced, **run_sql** (local) |
| `analysis` | ✔ | find_field_references, find_cdo_references, find_clf_triggers, global_search, get_statistics |
| `agent` (local) | ✔ | update_plan, load_tools, resolve_names, find_join_path, table_relationships, find_similar_queries, validate_sql |
| `designer` | on demand | add_cdo_to_designer, add_fields_to_designer, add_method_to_designer, add_clfs_to_designer, add_field_modification_to_designer, add_query_to_designer, import_xml, get_designer_config_status |
| `modeling_api` | on demand | modeling_list, modeling_get, modeling_create, modeling_update, modeling_delete, modeling_create_revision, modeling_perform_event |
| `shopfloor_api` | on demand | list_opcenter_apis, get_opcenter_api_info, build_opcenter_api_request, execute_opcenter_api, save_opcenter_api_example, get_opcenter_api_stats |
| `transaction_log` | on demand | analyze_transaction_log, search_transaction_log, compare_transaction_logs |
| `cd_document` | on demand | parse_cd_document |
| `jobs` | on demand | get_job_status, get_job_result, list_jobs, cancel_job, cleanup_old_jobs |

`query_adhoc` (raw SQL) is **hidden**. The model can only reach it through `run_sql`, which validates the SQL and limits rows first.

### 8.2 Local tools (implemented in the agent)

| Tool | Does |
|---|---|
| `update_plan(steps)` | Records the plan (shown live in the CLI) |
| `load_tools(group)` | Exposes an on-demand group |
| `resolve_names(names, kinds?)` | Fuzzy resolution to real CDOs, tables, CLFs, queries, fields and functions |
| `find_join_path(tables)` | Join conditions connecting tables, with where each came from (query / metadata / naming) |
| `table_relationships(table)` | Known FK-like links of one table |
| `find_similar_queries(tables?, keywords?)` | Existing named queries using those tables or keywords |
| `validate_sql(sql)` | Read-only guard + schema validation |
| `run_sql(sql, max_rows?, params?)` | Validate → row-limit → execute on the live DB → row count / 0-row hint |

### 8.3 What ToolBox does on every call

1. Unknown tool → error with fuzzy suggestions.
2. Tool in an unloaded group → the group is loaded automatically.
3. Missing required or unknown arguments → clear error (the model fixes it next step).
4. Type fixes: dict/list → JSON string for `*_json` params, `"5"` → 5, `"true"` → true.
5. Safety gate (section 9).
6. Session cache for static metadata lookups (cache hits show as `(cached)`).
7. Async jobs (`job_id` with `queued`/`running`) are polled with backoff until done.
8. An empty result gets a hint to use `resolve_names` or a `%wildcard%`.
9. Truncation with a paging hint.

---

## 9. Safety

| Rule | Where enforced |
|---|---|
| Every write tool (all Designer tools, modeling create/update/delete/revision/event, `execute_opcenter_api`, `import_xml`, job cancel/cleanup) needs an interactive **y** | `tools.py` approval gate |
| `dry_run: true` calls skip approval (nothing is changed) | `tools.py` |
| `skip_validation` on `add_clfs_to_designer` is refused | `tools.py` |
| `query_advanced` on a named query that isn't read-only needs approval | `tools.py` (checked against the catalog SQL) |
| Live SQL: single SELECT/WITH only; DML/DDL, `FOR UPDATE`, `@dblink`, `DBMS_*`/`UTL_*`, `EXECUTE IMMEDIATE` blocked; rows limited | Agent (`sqltools.guard`) **and** MCP server (`opcenter_api/query.py::_readonly_violation`) |
| Raw `query_adhoc` hidden from the model | `tools.py` |
| A declined write → the model is told not to retry and to present the payload | `tools.py` |

---

## 10. Verification

When the model writes a final answer:

1. **Rule checks (always, no LLM):**
   - Each ```sql block must pass `validate_sql`, unless it is exactly SQL already validated or run.
   - Each CLF block (```clf, or code with `setfieldex(`/`foreach(`/…) must be validated. If the model didn't validate it, the verifier runs `validate_clf` itself; it only fails if the code is invalid. A `CLF Name() { … }` wrapper is stripped first.
   - Backticked Opcenter-style names (TI_*, CamelCase, `Table.Column`) must exist in the metadata, a tool result, or the question. `Table.Column` is checked exactly, with "did you mean" suggestions. Generic words and parameter names are ignored.
2. **LLM review** (`verify_mode: auto`): only for answers built on substantial evidence (SQL, CLF, data, writes, logs, or 3+ tool calls). It uses `fast_llm` if configured and returns `{ok, problems, missing}`.
3. **Repair:** problems go back to the model as a `[verifier]` message, up to `max_repairs` rounds.
4. If problems remain after that, the answer is returned with an **Unverified** block listing them. Nothing is hidden.

---

## 11. LLM calls: providers and wire modes

All providers implement `complete(messages, tools, json_schema, max_tokens) → LLMReply(content, tool_calls, reasoning, usage, latency_ms)`, so the agent doesn't depend on any provider.

### `provider: openai_compat` (default, direct)

The `openai` Python SDK pointed at `llm.base_url`, i.e. the model server itself (vLLM, SGLang, TGI, Ollama, llama.cpp).

| `api` | Endpoint | Tools | Notes |
|---|---|---|---|
| `chat` | `POST {base_url}/chat/completions` | Native `tools`, `tool_choice: auto` | `response_format: json_schema` for the verifier and `reasoning_effort` in `extra_body`; both dropped automatically if the server rejects them. Tool calls the model writes as text (`<tool_call>{…}</tool_call>` or JSON) are recovered |
| `responses` | `POST {base_url}/responses` | Responses-API function tools | For **gpt-oss**: `reasoning.effort`, `function_call` / `function_call_output` items, reasoning text surfaced |
| `prompted` | `POST {base_url}/chat/completions` | Tool catalogue in the system prompt | The model replies `{"tool_calls":[…]}` or `{"final":"…"}`. Works with any model |

### `provider: ti_gateway`

`gateway_llm.py`. `POST gateway_url` in the OpenAI chat format via `requests`, with:
- `Authorization: Bearer <token from token helper>`
- `x-litellm-team-id: <team_id>`
- body fields `model`, `messages`, `tools`, `max_tokens`, `temperature`, `reasoning: {mode}`, `response_format`

Retries 429/5xx/timeouts with backoff (respecting `Retry-After`). Refreshes the token once on 401. Has a circuit breaker after consecutive timeouts. `api: prompted` also accepts opcenter_mvp's older `{"tool":…, "args":…}` shape.

---

## 12. Testing and evaluation

### 12.1 Offline test suite (no LLM needed)

```bash
cd opcenter_agent && python -m pytest -q          # 102 tests, ~6 s
cd ../opcenter_mcp-master@5842954a585 && python -m pytest -q   # MCP repo's own tests
```

| File | Covers |
|---|---|
| `tests/test_tool_contracts.py` | **Every MCP tool** called through ToolBox against the real MCP server with valid args. Designer writes: blocked without approval; with approval, the job is awaited and XML generated. Plus `skip_validation` refusal, hidden `query_adhoc`, `run_sql` guard, arg errors, fixes, cache, empty-result hints, dynamic exposure, join path / validation / resolution |
| `tests/test_agent_loop.py` | Full agent loop with a **scripted LLM**: the Designer flow end to end, a declined write, a verifier-forced SQL repair, CLF auto-validation, an invalid CLF repair, the Unverified fallback, identifier false-positive guards, context compaction, the repeat guard + step limit, mistyped-tool recovery |
| `tests/test_llm_wire.py` | `chat` / `responses` / `prompted` against a mock OpenAI-compatible server; recovery of text tool calls; SQL validator edge cases |
| `tests/test_gateway_llm.py` | TI gateway: headers, team id, tool parsing, token refresh on 401, prompted + legacy shape (HTTP mocked) |
| `tests/test_eval_scoring.py` | Eval scorer and golden-file sanity |

### 12.2 End-to-end evaluation with a real model

```bash
python eval/run_eval.py                    # all golden cases
python eval/run_eval.py --only sql-lot-rack,clf-write
python eval/run_eval.py -c gateway.yaml --out eval/results_gateway.json
```

`eval/golden.yaml` has 12 cases across concept, lookup, fuzzy name, multi-part, SQL, existing query, data, CLF, Designer (declined), troubleshooting, not-found and safety. Scoring is fully deterministic:
- `must_call` / `must_call_any`: required tools
- `must_mention` / `must_not_mention`: required and forbidden text in the answer
- `sql_valid`: SQL blocks must validate

The output has pass/fail, seconds, LLM and tool calls, tokens, and repairs per case, written to `eval/results.json`. Add your own cases in the same format, especially real tickets.

---

## 13. Traces, logging, performance

- **Traces:** `traces/<request_id>.json` holds the question, answer, plan, every tool call (args, ok, latency, cached, blocked, first 2,000 characters of output), verifier issues, token counts and duration.
- **Logging:** `--log DEBUG|INFO|WARNING`.
- **Speed (measured locally):**
  - MCP server start ≈ 0.6 s
  - catalog load ≈ 1 s
  - metadata tool call ≈ 20 ms
  - join path / validation < 10 ms
  - name hints < 15 ms
- **Overall time** is dominated by LLM calls: a lookup takes 2 calls; SQL or troubleshooting takes 4–10.
- **What keeps it fast:**
  - parallel tool calls
  - session cache
  - dynamic tool exposure (fewer tool schemas in the prompt)
  - a byte-stable system prompt (server prefix cache)
  - output truncation + context compaction
  - a fast verifier model, run only when needed

---

## 14. Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `ImportError: cannot import name 'FastMCP'` | `mcp` 2.x installed → `pip install "mcp>=1.9,<2"` |
| `Connection refused` / timeout to `base_url` | Model server not running or wrong host/port. Check with `curl {base_url}/models` |
| HTTP 400 mentioning `tools` | The server lacks tool calling for this model. Enable it (vLLM: `--enable-auto-tool-choice --tool-call-parser …`) or set `api: prompted` |
| gpt-oss never calls tools on `chat` | Use `api: responses` |
| Gateway `Token helper not configured` | Set `TOKEN_HELPER_CMD` or `token_helper_node`/`token_helper_script` |
| Gateway 401 repeatedly | The token helper returns an expired or invalid token, or the team id is wrong |
| `run_sql` → `Bearer token not found` | No Opcenter REST token: set `OPCENTER_TOKEN` / `api.token` and `api.base_url` in the MCP `settings.json` |
| Designer job fails `ImportMetaData.exe not found` | Import needs Windows + Designer paths in `settings.json`. The XML is still written to the output path |
| `run_sql` not offered | `allow_live_queries: false`, or the server's `api_query` group is disabled |
| Designer tools not offered | The server's `tool_groups.designer` is false, so the agent proposes payloads only |
| Answers mention wrong query SQL | Regenerate `InSiteSemi.sqlite` from a fresh `.mdb` (section 3.2) |
| Answer ends with **Unverified** | The checks still saw issues after the repairs. Read the listed items; `/trace` shows the evidence |

---

## 15. Code layout

```
opcenter_agent/
├── config.example.yaml      # documented config template
├── config.yaml              # your config (local)
├── pyproject.toml           # deps + `opcenter-agent` entry point
├── README.md
├── eval/
│   ├── golden.yaml          # golden questions
│   └── run_eval.py          # end-to-end eval runner + deterministic scorer
├── src/opcenter_agent/
│   ├── cli.py               # REPL / one-shot CLI
│   ├── agent.py             # agent loop, verification/repair, compaction, traces
│   ├── llm.py               # OpenAI-compatible client (chat/responses/prompted) + build_llm()
│   ├── gateway_llm.py       # TI LLM Gateway provider
│   ├── mcp_client.py        # persistent MCP stdio session, parallel calls, job polling
│   ├── tools.py             # ToolBox: groups, local tools, gating, cache, truncation
│   ├── catalog.py           # metadata catalog, name resolution, join graph, name hints
│   ├── sqltools.py          # SQL guard + schema validation
│   ├── verify.py            # rule checks + review policy
│   └── prompts.py           # system + verifier prompts
└── tests/                   # 102 offline tests
```

Changes made in `opcenter_mcp` for this agent:
- `db_sync/converter.py`: CSV with multi-line values (query SQL) is parsed correctly.
- `tools/classes.py`: fixed a crash in `get_cdo_methods` (a column was missing from the SELECT).
- `opcenter_api/query.py`: read-only guard in `execute_adhoc`.
- `tests/conftest.py`: `db` fixture so the repo's own tests run under pytest.

---

## 16. Known limitations and roadmap

- **No real-model run yet:** the offline suite exercises every tool and the full loop with a scripted model. Model quality has to be measured with `eval/run_eval.py` on your endpoint.
- **Designer import** only works on Windows with Designer installed; elsewhere it stops at generated XML.
- **Live data** needs the Opcenter REST server and a token.
- **Next:**
  - semantic retrieval over CLF and query text (bge-m3 + mxbai reranker)
  - escalating failing SQL/CLF steps to a stronger model
  - growing the golden set from real tickets
  - a web UI on top of the same `Agent` class
