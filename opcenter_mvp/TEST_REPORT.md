# opcenter_mvp: test and profiling report

Date: 2026-12-04. Everything below was run locally against the TI LLM Gateway
and the MCP server in `opcenter_mcp-master@5842954a585` (45 tools).

## 1. What I tried

1. Read the README, `config.yaml`, `main.py`, `agents/loop.py`, `agent.py`, `llm.py`
   and `query_pipeline_llm.py` to find the entry point.
2. Wrote a profiling harness, `scripts/profile_run.py`. It starts the MCP client
   and runs three questions through `run_agent_loop` in single-agent mode. It
   records timestamps for each LLM, tool start and tool done event, and a
   cProfile summary.
3. Ran it against the config as shipped. It failed.
4. Compared how `opcenter_mvp` and `opcenter_assistant_v2` call the gateway.
5. Called the gateway directly with both models to isolate the 403.
6. Reran the profile with the corrected team ID and TLS verification on.
7. Reran to capture the full answers.
8. Read the multi-agent (LangGraph) path and tried to run it with `--mode multi`.

## 2. Gateway 403 (root cause)

Both clients use the same call: a token helper subprocess, then `requests.post`
with `Authorization: Bearer` and `x-litellm-team-id` headers.

Gateway response for `DAP_SG_CLAUDE_CODE_ONPREM` (the default in both projects):

    403 x-litellm-team-id 'DAP_SG_CLAUDE_CODE_ONPREM' does not resolve to a team id
    or a unique team alias in your JWT's allowed teams. Allowed team ids: ['DAP_TMG_SMA_AT_SFC']

| Model | Team ID | Result | Latency |
|---|---|---|---|
| nvidia/Nemotron-3-Ultra[1m] | DAP_SG_CLAUDE_CODE_ONPREM | 403 | 3.02s |
| nvidia/Nemotron-3.5-Super-VL[1m] | DAP_SG_CLAUDE_CODE_ONPREM | 403 | 1.34s |
| nvidia/Nemotron-3-Ultra[1m] | DAP_TMG_SMA_AT_SFC | 200 | 3.58s |
| nvidia/Nemotron-3.5-Super-VL[1m] | DAP_TMG_SMA_AT_SFC | 200 | 2.63s |

The model name is not the problem. The team ID is.

Run with the original team ID, the three questions failed in 4.79s, 1.81s and
1.63s with 0 tool calls. The first call also spent about 3.0s in the token helper.

**Config fix applied:** `config.yaml` `llm_gateway.team_id` is now
`DAP_TMG_SMA_AT_SFC`. `config.yaml` is gitignored, so this change is local only.
`allow_insecure_tls` is still `true`. The profile run worked with TLS
verification on, so it can be set to `false`.

**Harness note:** the module-level `call_llm` in `llm.py` rebuilds its gateway
from a fresh `load_config()`. A config override only takes effect if you call
`get_gateway(cfg)` first.

## 3. Single-agent profile (team ID fixed, TLS verification on)

MCP server startup: about 1.1s.

First run, with the profile timeline:

| Question | Total | LLM time | Tool | Tool time |
|---|---|---|---|---|
| Get all the fields of CDO Container | 13.77s | 13.59s (2 calls) | get_cdo_fields | 0.18s |
| Write a query to find which container is in which rack | 19.72s | 14.94s (4 calls) | run_query_pipeline | 13.5s |
| Get all container details for container ID 12345 | 20.37s | 17.27s (4 calls) | run_query_pipeline | 12.3s |

Event timeline, question 1: the first LLM call took 4.78s and chose
`get_cdo_fields`. The tool took 0.18s. The second LLM call wrote the answer.

Second run, to capture full answers: 5.85s, 11.49s and 11.07s. Times vary a lot
between runs, probably because of gateway load or caching.

Observations:
- LLM calls take about 3-5s each and are 76-99% of wall time.
- `run_query_pipeline` takes 12-13s, partly because it makes its own LLM calls.
- The log showed `Failed to parse plan, using fallback: Empty LLM response` and
  `Unterminated string starting at: line 70 column 7`. The planner's JSON came
  back empty or truncated, so the pipeline used `_fallback_plan`.

## 4. Answers produced

**Q1. Fields of CDO Container.** The answer says 127 fields, including inherited
ones, grouped by theme (identity and status, quantities, workflow and routing,
hierarchy, location, dates, holds and quality, material and BOM, orders, carriers).
The custom `TI_` fields listed are `TI_isValResCreated`, `TI_DummyLotCarrier` and
`TI_IsCarrierDummyLot`. I captured only the first ~5,000 characters, so the
rest of the list was cut off in my output.

**Q2. Which container is in which rack.**

    SELECT a.ContainerId as InstanceId, a.ContainerId as ContainerId,
           a.ContainerName as ContainerName, a.TI_RackName as TI_RackName
    FROM Container a
    WHERE a.Status IN (1, 3)
    ORDER BY a.ContainerName

It returned 0 rows in the test database.

**Q3. Container details for ID 12345.** It generated a SELECT of 23 `Container`
columns. The WHERE clause was:

    WHERE a.Status IN (1, 3) AND a.ContainerId = '12345' AND a.ContainerId = ?ContainerId

It returned 0 rows, which fits a placeholder ID.

### Suspected problems (not verified against the database)

- **Duplicate condition (Q3):** `a.ContainerId = '12345' AND a.ContainerId = ?ContainerId`
  is redundant, and the unbound `?ContainerId` may make the query unusable as written.
- **Unrequested filter (Q2, Q3):** `Status IN (1, 3)` was added without being asked
  and would hide containers in other statuses.
- **Column coverage (Q3):** the question asked for all details, but only 23 of the
  table's 241 columns are selected.
- **Rack column (Q2):** the answer treats `TI_RackName` as a column on `Container`.
  The Q1 field list shows no such field. I have not checked the table schema.
- **Production claim (Q2):** the answer says the query will return data in
  production. That claim is unverified.

## 5. Multi-agent (LangGraph) mode: not working

I ran the same three questions with `agent_mode="multi"`. All three failed
within 2s with 0 tool calls.

| Attempt | Error |
|---|---|
| As shipped | `No module named 'langgraph.checkpoint.postgres'` |
| After making the `PostgresSaver` import lazy in `agents/graph.py` | `No module named 'psycopg'` |

Installed: `langgraph 1.2.20`, `langgraph-checkpoint 4.3.1`, `langchain-core 1.7.7`.
Not installed: `langgraph-checkpoint-postgres`, `psycopg`.
Neither is in `requirements.txt` or `pyproject.toml`.

Findings:
- `agents/graph.py` imports `PostgresSaver` at module level, although
  `postgres.checkpoint_dsn` is empty in `config.yaml` and Postgres is meant to be
  optional (`MemorySaver` is the default). It should be imported only when a DSN is set.
- After that, `psycopg` is imported by `rag/keyword_index.py` and
  `rag/vector_store.py` (via the RAG import chain). `pipeline.enable_rag` is
  `true`, so the graph path needs the module even without a database.
- `run_agent_loop` returns a `Pipeline error` answer and does not fall back to
  single-agent mode. That is deliberate (a comment in `loop.py` says so).
- The graph itself, its nodes and its routing were not exercised. No multi-agent
  answers or timings exist.

## 6. What was lost

During the session something ran `git reset --hard HEAD` three times (reflog at
14:22 and 14:24). I did not run those commands. As a result:
- My `graph.py` lazy-import edit was reverted.
- `scripts/profile_run.py` and `scripts/profile_multi.py` were deleted.
- `config.yaml` kept the team ID fix because it is gitignored.

The numbers above come from runs made before the reset. This is also why
`git push` said "up to date": the working tree matched `HEAD`, so there was
nothing to commit.

## 7. Next steps

1. Fix the multi-agent imports: make the `PostgresSaver` import lazy, and guard or
   make lazy the `psycopg` imports in the RAG modules. Or install
   `langgraph-checkpoint-postgres` and `psycopg[binary]`.
2. Rerun multi mode for real timings and answers.
3. Check `TI_RackName` in the `Container` schema.
4. Fix the `Status IN (1, 3)` filter and the duplicate `ContainerId` condition in
   the SQL pipeline, and the planner's truncated JSON.
5. Set `team_id` to `DAP_TMG_SMA_AT_SFC` in `opcenter_assistant_v2/config/settings.yaml`
   too. It has the same rejected default.
