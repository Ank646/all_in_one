# Opcenter Assistant: Simple Guide

This guide covers what the assistant does, how it works, how to run it, how to test it and how to add things.

---

## 1. What is it?

It is a chat assistant for Opcenter. You ask a question in plain English and it answers using
**real data**, never guesses.

It can answer three kinds of questions:

| Kind | Example | Where the answer comes from |
|---|---|---|
| **Info** | "Give me all fields of CDO Container" | The Designer metadata copy (SQLite file) |
| **Query** | "Write a query to find which container is in which rack" | Metadata to build the SQL, then the **live server** to run it |
| **Troubleshooting** | "Terminate fails for lot L1 with error X, why?" | The CLF code that throws the error, plus **live data** for that lot |

---

## 2. Architecture

### The parts

```
 You (terminal or API)
        |
        v
 +--------------------+        +-------------------------+
 |  Orchestrator      | <----> |  LLM (the "brain")      |
 |  (the "manager")   |        |  decides which tools    |
 +--------------------+        +-------------------------+
        |
        v
 +--------------------+        +-------------------------+
 |  MCP server        | -----> |  SQLite metadata copy   |  (CDOs, fields, CLFs, tables, queries)
 |  (the "toolbox")   |        +-------------------------+
 |                    | -----> |  LIVE Opcenter server   |  (real rows, real setup objects)
 +--------------------+        +-------------------------+
```

- **LLM** is the brain. It reads your question and decides what to look up.
- **MCP server** is the toolbox. Each tool does one thing, such as "get the fields of a CDO" or "run this SQL".
- **Orchestrator** is the manager. It passes messages between the brain and the toolbox. It runs
  tools in parallel, keeps to the limits, and **checks the answer before showing it**.

### What happens when you ask a question

```
 Question
   |
   |-- Is it a simple lookup ("fields of CDO X", "schema of table T")?
   |        YES -> FAST PATH: get it straight from the toolbox, no LLM, about 1 second -> Answer
   |
   v  NO
 1. PLAN      The brain splits the question into small sub-questions (a checklist).
 2. GATHER    It calls all needed tools at the same time (in parallel).
              Repeats if one answer is needed before the next lookup (max 8 rounds).
 3. WRITE     It writes the answer from the tool results only.
 4. CHECK     The manager checks the answer (no LLM, plain code rules):
                - Was every SQL shown actually run?
                - Was every CLF shown validated?
                - Was every sub-question answered?
                - For troubleshooting: was live data checked?
              If a rule fails, the brain gets ONE chance to fix it.
 5. ANSWER    Shown to you. If something is still unverified, a warning says so.
```

### Main ideas behind the design

1. **No guessing.** Every fact must come from a tool. Wrong names get "did you mean ..." suggestions.
2. **Parallel.** Independent lookups run at the same time, which makes answers faster.
3. **Complete data.** Results are never cut in the middle. If a list is long, the answer says
   "showing K of N" so the brain knows the list is partial.
4. **Tested SQL.** SQL is run on the live server before you see it, with errors fixed first.
5. **Live troubleshooting.** For "why does X fail", the agent:
   1. finds the CLF that throws the error;
   2. reads the condition in that CLF;
   3. checks the real record on the live server;
   4. tells you the confirmed cause and the fix.
6. **Safe.** Only read tools are allowed:
   - SQL is read-only, with a guard on the server.
   - The agent cannot create, update or delete anything, and Designer imports are blocked.
7. **Limits.** At most 8 rounds, 30 tool calls and 150 seconds. After that it answers with what it has.

### Files

| File | What it does |
|---|---|
| `src/opcenter_mvp/orchestrator/engine.py` | The manager loop (plan, gather, write, check, answer) |
| `src/opcenter_mvp/orchestrator/prompt.py` | Instructions for the brain (how to work, troubleshooting steps) |
| `src/opcenter_mvp/orchestrator/tools.py` | Which tools the brain may use, plus the 3 combined tools |
| `src/opcenter_mvp/orchestrator/checks.py` | The answer-check rules |
| `src/opcenter_mvp/orchestrator/fast_path.py` | Instant answers for simple lookups |
| `src/opcenter_mvp/orchestrator/render.py` | Turns tool results into compact tables |
| `src/opcenter_mvp/agents/loop.py` | Entry point used by the terminal and the API |
| `src/opcenter_mvp/main.py` | Terminal chat |
| `api/main.py` | HTTP API (`/chat`, `/chat/stream`) |
| `src/opcenter_mvp/legacy/` | The old pipeline, kept only for comparison |
| `tests/test_orchestrator.py` | Offline tests (no LLM, no server needed) |
| `tests/eval_questions.yaml` | Test questions with the required answers |
| `scripts/run_eval.py` | Runs those questions on the real system and scores them |

---

## 3. Features

| Feature | What you get |
|---|---|
| Fast path | "fields of CDO X" / "schema of table T" in about 1 second, 0 LLM calls |
| Question breakdown | Multi-part questions are split into a checklist; each part is answered |
| Parallel tools | Many lookups at once |
| Combined tools | `describe_cdo` (definition + parents + all fields + methods in 1 call), `describe_table` (columns + CDOs + existing queries), `run_sql` (runs SQL live) |
| Live data | `run_sql` (SQL), `query_advanced` (run an existing named query), `modeling_list` / `modeling_get` (current setup objects) |
| Troubleshooting | Finds the CLF that throws the error, reads its condition, checks the real record, gives the confirmed cause and fix. Can also read transaction logs (`analyze_transaction_log`) |
| Spelling help | "Contaner" gives "did you mean: Container, ..." |
| Answer checks | Untested SQL, unvalidated CLF and missed sub-questions are caught before you see them |
| Follow-up questions | "and which of those are about hold?" works, because the last 3 Q/A pairs are remembered |
| Live server down | You are told clearly ("live server unavailable, check token"), and it does not keep retrying |
| Timing | After each answer: total time, LLM time, tool time, number of LLM calls |

---

## 4. How to run

### Step 1: Install

```powershell
cd opcenter_mvp
pip install -r requirements.txt
```

The MCP server needs `mcp` version 1.x (`pip install "mcp<2"`). Version 2 renamed `FastMCP`, so the
server will not start with it.

### Step 2: Configure `config.yaml`

Copy `config.example.yaml` to `config.yaml` and set:

- `mcp_server.command`: the Python that runs the MCP server
- `mcp_server.cwd`: the folder of the MCP server repo
- `llm_gateway`: gateway URL, model and team ID
- (optional) the `orchestrator:` limits

**For live data** (SQL, troubleshooting), the MCP server needs the Opcenter login:

- In `opcenter_mcp/config/settings.json`, set `base_url` to your Opcenter server.
- Set the token with **`set OPCENTER_TOKEN=<your token>`** (or `token` in settings.json).

Without a token, metadata questions still work. Live questions will say "live server unavailable".

### Step 3: Start

```powershell
set PYTHONPATH=src
python -m opcenter_mvp.main
```

### Step 4: Ask

```
> Give me all the fields of CDO Container
> Write a query to find which container is in which rack
> Terminate lot L123 fails with "Container is not active or on hold", why?
```

### Step 5: Test with the required answers

```powershell
pip install "mcp<2"
set OPCENTER_TOKEN=<token>
set PYTHONPATH=src
python scripts/run_eval.py --only Q01 Q03 Q05 Q07
python scripts/run_eval.py --mode legacy_single     # old pipeline, for comparison
```

- The MCP server needs mcp 1.x (`pip install "mcp<2"`). It won't start with mcp 2.x.
- Without `OPCENTER_TOKEN`, live questions (SQL, troubleshooting) say "live server unavailable".
- Results print as PASS/FAIL. The full report is saved in `traces/eval_<time>.md`.

### Terminal commands

| Command | What it does |
|---|---|
| `/trace` | Show every tool call of the last answer |
| `/steps` | Show the stages of the last answer |
| `/reset` | Forget the conversation |
| `/mode orchestrator` | The new pipeline (default) |
| `/mode legacy_single` / `/mode legacy_multi` | The old pipelines, for comparison |
| `/tools` | List tools |
| `/exit` | Quit |

### API

```powershell
uvicorn api.main:app --port 8000
```

- `POST /chat` with `{"question": "...", "history": [{"user": "...", "assistant": "..."}]}` returns the full answer.
- `POST /chat/stream` returns the same, but live (events: stage, tool_start, tool_complete, final, done).

---

## 5. How to test

**Offline tests** (no LLM, no server, under 1 second):

```powershell
set PYTHONPATH=src
pytest tests/test_orchestrator.py -q
```

**Real questions with required answers** (uses the LLM and MCP):

1. Open `tests/eval_questions.yaml`. Replace `<PUT_A_REAL_LOT_NAME>` / `<PUT_A_LOG_FILE_PATH>` with real values.
2. Run:
   ```powershell
   python scripts/run_eval.py                # all questions
   python scripts/run_eval.py --only Q01 Q07 # some questions
   python scripts/run_eval.py --mode legacy_single   # compare with the old pipeline
   ```
3. It prints PASS/FAIL per question and writes a full report to `traces/eval_<time>.md`
   with the answer, the required answer, the tools used and the time.

---

## 6. How to add things

### Add a test question

Add a block to `tests/eval_questions.yaml`:

```yaml
  - id: Q15
    type: info                # info | query | troubleshooting | follow_up
    question: "Which table stores CDO Product?"
    required_answer: "Table Product."
    must_contain: ["Product"]     # words that MUST be in the answer
    must_use: [describe_cdo]      # at least one of these tools must be called
    max_seconds: 30
```

### Give the brain a new tool

The tool must already exist in the MCP server.

1. In `src/opcenter_mvp/orchestrator/tools.py`, add one line to `CURATED_MCP_TOOLS`:
   ```python
   "my_tool": ("What it does and WHEN to use it.", _obj({"param": S}, ["param"])),
   ```
2. If it returns live data that changes over time, also add its name to `LIVE_TOOLS` so it is
   never cached.
3. If it is new to the MCP client, add it to `_allowed_tools` in `src/opcenter_mvp/mcp_client.py`.
   **Never add write tools** (create, update, delete, import).

### Add a combined tool (several MCP calls in one)

Add it to `COMPOSITE_TOOLS` in `tools.py`, write a `_my_tool()` method, and route it in `ToolBox.run()`.
See `_describe_cdo` for an example.

### Add a new fast-path question type

In `fast_path.py`, add a regex, a function that calls the tool, and a formatter. If the question
doesn't match or the lookup fails, return `None`; the normal pipeline then takes over.

### Add a new answer-check rule

In `checks.py`, add to `check_answer()`. Append a short, clear instruction to `gaps`. The brain
gets that text and fixes its answer once.

### Change how the brain works

Edit `prompt.py`. Keep rules short and concrete. Then run the eval questions to confirm nothing got worse.

### Change the limits

Edit `config.yaml`:

```yaml
orchestrator:
  max_turns: 8
  max_tool_calls: 30
  time_budget_s: 150
  fast_path: true
```

---

## 7. Common problems

| You see | Why | Fix |
|---|---|---|
| "LIVE SERVER UNAVAILABLE ... token" | No Opcenter token | `set OPCENTER_TOKEN=...` before starting, and check `base_url` |
| MCP fails to start: `No module named 'mcp.server.fastmcp'` | mcp 2.x installed | `pip install "mcp<2"` |
| "⚠️ Not fully verified: ..." under an answer | A check failed even after one fix | Read the note; run `/trace` to see what failed |
| Slow answer | Many rounds of lookups | Check the timing line and `/trace`; send the question to the team so it can become a fast path or a combined tool |
| "CDO 'X' not found. Did you mean ..." | Wrong name | Use one of the suggested names |
