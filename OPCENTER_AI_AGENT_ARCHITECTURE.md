# Opcenter AI Agent — Architecture Plan

An agent that works like Claude Code but for Opcenter MES. It uses the existing `opcenter_mcp` server to answer MES questions, write, check and run SQL, troubleshoot issues, and give answers backed by evidence. It runs on **open-source models** and aims to be **fast, efficient and accurate**.

---

## 1. Where things stand today

### What we already have (keep)
| Asset | What it gives us |
|---|---|
| `opcenter_mcp` (about 70 tools) | Metadata in SQLite: 6k CDOs, 55k fields, 6.6k CLFs, 1.9k tables, **2.4k named SQL queries**. Live access through `query_adhoc` / `query_advanced` (Opcenter REST → Oracle), modeling API, shop-floor API, transaction-log analysis, CLF validator |
| `opcenter_mvp/mcp_client.py`, `config/tool_meta.yaml` | MCP client plus per-tool metadata (read_only, approval, cache TTL, output limits) |
| `opcenter_mvp/rag/*` | Embedder, vector store, keyword index, retriever |
| `prompts/system.md`, `CLAUDE.md` | Domain rules: TI_ naming, CLF syntax, validation rules |
| `opcenter_assistant_v2/config/workflows`, `answer_contracts` | Good starting definitions of question types and expected answer shapes |

### What is slowing it down or making it inaccurate (replace)
1. **Latency of 28–120 s** for simple questions. In `opcenter_mvp/traces/`, "give me fields of cdo X" takes 40–100 s even though it needs one tool call. The causes are a 15-node LangGraph with many LLM calls in sequence, plus a remote gateway taking 30–50 s per call (as reported in `LLM_ORCHESTRATOR_SUMMARY.md`).
2. **Hard-coded keyword routing**: `router.py` has `"rack" → Rack`, `"which container"` and similar, and v2 has template fallbacks for container/rack. These don't generalize.
3. **Broken telemetry**: the traces show `total_llm_calls: 0, total_tool_calls: 0`, so we can't measure anything right now.
4. **No SQL safety on the server**: `execute_adhoc` sends raw SQL straight to `/api/Adhoc`. Nothing enforces SELECT-only.
5. **SQL accuracy is left to the LLM**: there is no schema graph, join-path resolution or static validation. The 2.4k existing queries are not used as examples.

---

## 2. Design principles

1. **One agent loop, not a big graph.** One tool-calling loop (like Claude Code) with a planner, parallel tool calls and sub-agents only for deep troubleshooting. Fewer LLM hops means faster answers and fewer places for things to break.
2. **Deterministic where possible, LLM where necessary.** Schema linking, join paths, SQL validation and grounding checks are code. The LLM handles understanding, planning and writing.
3. **Constrained decoding everywhere.** Open models are much more reliable with grammar or JSON-schema guided output (vLLM/SGLang + xgrammar), which removes malformed JSON and tool calls.
4. **Evidence ledger.** Every fact in the answer must trace back to a tool result. Verification is mostly a code check, not another LLM call.
5. **Read-only by default.** Any mutating tool needs explicit human approval. The approval gate is enforced in the server, not only in the prompt.

---

## 3. High-level architecture

```mermaid
flowchart TB
    U[User: CLI / Web UI / Teams] --> API[FastAPI gateway<br/>SSE streaming, auth, sessions]
    API --> T{Triage<br/>small model, JSON-constrained<br/>~150-300 ms}

    T -->|lookup| FP[Fast path<br/>direct tool call, template answer<br/>0-1 LLM calls]
    T -->|question / SQL / CLF| AG[Agent loop<br/>plan → parallel tools → observe → answer]
    T -->|troubleshoot| TS[Troubleshooting orchestrator<br/>parallel evidence sub-agents]

    AG --> SQL[SQL engine<br/>link → generate → validate → execute → check]
    TS --> AG
    TS --> SQL

    subgraph Knowledge[Knowledge layer - built offline, cached in memory]
        SG[Schema graph<br/>CDO↔Table↔Column↔FK join paths]
        QI[Query example index<br/>2.4k named queries embedded]
        TI[Tool index<br/>tool descriptions embedded]
        DR[Docs / runbooks RAG<br/>PAC docs, release notes, past incidents]
        EC[Entity catalog<br/>fuzzy name resolution]
    end

    AG <--> Knowledge
    SQL <--> Knowledge
    FP <--> EC

    subgraph MCP[opcenter_mcp server - persistent session]
        META[Metadata tools<br/>SQLite]
        LIVE[Live tools<br/>query_adhoc / advanced / modeling_get]
        LOG[Transaction log tools]
        MUT[Mutating tools<br/>designer / modeling_create...<br/>APPROVAL REQUIRED]
    end

    AG --> TC[Tool executor<br/>cache, timeouts, parallelism, output compaction]
    SQL --> TC
    FP --> TC
    TC --> MCP

    AG --> V[Verifier<br/>grounding check, SQL result check,<br/>CLF validate_clf]
    V --> API

    subgraph Models[Model serving - vLLM / SGLang, OpenAI-compatible]
        M1[Router: small model]
        M2[Main agent model]
        M3[SQL / code model]
        M4[Embedding + reranker]
    end
```

---

## 4. Model stack (on-prem open-source models from the TI list)

The agent calls the model server **directly** through its OpenAI-compatible `/v1` API (vLLM / SGLang / TGI). This is the default `provider: openai_compat`, configured with `llm.base_url` + `llm.model`. The TI LLM Gateway is still available as `provider: ti_gateway`, but it's optional and not on the hot path. Turn on prefix caching on the server: the system prompt is kept byte-stable so it can be reused.

| Role | Recommended | Alternative | Wire mode (`llm.api`) | Why |
|---|---|---|---|---|
| Main agent (planning, tools, SQL, CLF, answers) | **openai/gpt-oss-120b** (128k context, `reasoning_effort: medium`) | nvidia/Nemotron-3.5-Super-VL; meta-models/Muse-Glimmer-30B (agentic) | `responses` for gpt-oss, `chat` for the others | Best mix of reasoning and native tool calling. 128k context fits long troubleshooting sessions |
| Hard SQL / CLF escalation | nvidia/Nemotron-3-Ultra | gpt-oss-120b with `reasoning_effort: high` | `chat` | Stronger coder; slower, so used only on demand |
| Verifier (`fast_llm`) | **google/gemma-4-26B-A4B-it** (MoE, ~4B active) | gpt-oss-120b with `reasoning_effort: low` | `chat` | Short JSON verdicts; low latency |
| Embeddings (phase 2: semantic search over CLFs and queries) | BAAI/bge-m3 | google/embeddinggemma-300m, nomic-embed-text-v1.5 | — | Handles mixed code and text |
| Reranker (phase 2) | mxbai-rerank-large-v1 | bge-reranker-large | — | Cuts noise from retrieved candidates |
| Dev only | onprem/mistral-large-4 | — | `chat` | Not for production |

If a model or server has no native tool calling, `llm.api: prompted` switches to a JSON tool protocol in the prompt. Any model on the list can then drive the agent.

**Escalation**: re-run only the failing step on the stronger model, never the whole request.

---

## 5. Request tiers and latency budgets

| Tier | Example | Path | LLM calls | Target p50 |
|---|---|---|---|---|
| **0 – Cache** | Same question repeated | Semantic answer cache (metadata version + question embedding) | 0 | < 300 ms |
| **1 – Fast path** | "fields of CDO Ti_AVISamplingMatrix", "show CLF X", "what table is Container in" | Triage pulls out the intent and entity → entity catalog resolves the name → direct tool call → formatted answer | 1 (triage) | **< 2 s** |
| **2 – Agent** | "Write a query for which container is in which rack", "what happens on Container Start event" | Agent loop + SQL engine | 2–5 | **< 10 s** |
| **3 – Deep** | "Lot X stuck at step Y, why?", "move-in fails with error Z" | Troubleshooting orchestrator with parallel sub-agents | 5–15 | **< 45 s** (streams progress) |

Every response streams progress events (`planning`, `calling get_cdo_fields`, `validating SQL`…) so the user is never waiting without feedback.

---

## 6. Components in detail

### 6.1 Triage (replaces the keyword router)
One constrained call to the small model:
```json
{"tier": 1|2|3, "intent": "cdo_lookup|clf_lookup|sql_write|sql_run|data_question|event_flow|clf_write|troubleshoot|general_mes",
 "entities": [{"text":"ti_rack","type":"cdo|table|clf|field|container|lot|event|error"}],
 "needs_live_data": bool, "sub_questions": ["..."]}
```
- The entities are resolved by **code**, not the LLM, using the entity catalog: exact match → case-insensitive → rapidfuzz → embeddings, over CDO, CLF, table and query names. This handles cases like `ti_rack` → `TI_Rack`.
- Compound questions get split into `sub_questions`, which the agent works on in parallel.

### 6.2 Agent loop (the core, Claude-style)
```
context = system_prompt + domain rules + resolved entities + top-k retrieved snippets
loop (max 8 steps, budget-aware):
    model → either tool_calls[] (run IN PARALLEL) or final_answer
    tool results → compact (keep relevant fields, truncate, summarize long lists)
    append to evidence ledger
    stop on repeated-call detection
final_answer → verifier
```
Main design choices:
- **Dynamic tool exposure**: send only the **top 8–12 tools**, picked from the tool index by intent and retrieval, plus a `search_tools` meta-tool. Sending 70 schemas wastes context and lowers tool-choice accuracy on open models.
- **Compact tool schemas**: one-line descriptions plus typed params. Long docstrings stay out of the prompt.
- **Stable prompt prefix**: the system prompt and tool schemas come first and stay byte-identical, so vLLM prefix caching skips re-processing them (a big time-to-first-token saving).
- **Scratchpad plan**: on tier 2/3, the first turn produces a short plan of 3–6 steps that the loop then follows. This gives the "break down the question" behaviour.
- **Persistent MCP session**: one stdio/HTTP session reused across requests instead of one per request, with metadata tool results cached (the data is static until `db_sync` signals a change).

### 6.3 SQL engine (the accuracy multiplier)

```mermaid
flowchart LR
    Q[Question + entities] --> L[Schema linking<br/>tables/columns via schema graph + reranker]
    L --> J[Join path finder<br/>shortest path on FK graph]
    L --> X[Retrieve similar named queries<br/>from 2.4k examples]
    J --> G[Generate SQL<br/>coder model, Oracle dialect]
    X --> G
    G --> S[Static validation - sqlglot<br/>parse, SELECT-only, tables & columns exist,<br/>join keys valid, bind vars]
    S -->|error| R[Repair with exact error<br/>max 2]
    R --> G
    S -->|ok| D[Dry run / EXPLAIN<br/>FETCH FIRST 50]
    D --> E[Execute via query_adhoc]
    E --> C[Result sanity<br/>empty? nulls? row explosion?]
    C -->|suspicious| R
    C -->|ok| OUT[SQL + results + explanation]
```

- **Schema graph** (built offline from the MCP SQLite): nodes are CDOs, tables and columns. Edges are CDO→table (`get_cdo_to_table_mapping`), field→column, object-reference fields → FK edges, and list fields → child tables (for example `ContainerTI_LotRacks`). Each edge records the join columns. This is what lets the agent find `Container ⟶ ContainerTI_LotRacks ⟶ Location` by itself instead of from a template.
- **Reuse existing queries first** (this follows the rule in CLAUDE.md): if a named query scores high enough, return or adapt it and run it with `query_advanced`.
- **sqlglot validation** against the real catalog catches made-up columns before anything touches Oracle.
- **Self-consistency for hard questions**: generate 3 candidates, run all on `FETCH FIRST 50`, and pick the majority by result. This gives a large accuracy gain for little latency because the candidates run in parallel.
- **Safety**: an AST check allows only `SELECT`/`WITH`, forces a row limit, and blocks `FOR UPDATE`, DB links and dangerous packages. The same guard is **added inside `opcenter_mcp` `execute_adhoc`**. The REST connection should also use a **read-only Oracle user**.

### 6.4 Troubleshooting orchestrator (tier 3)
A hypothesis-driven loop based on the existing `troubleshooting.py` ideas, made simpler and parallel:
1. **Intake**: pull out the symptom, objects (container/lot/resource), time window, error text and log path.
2. **Parallel evidence gathering** with sub-agents, each with a narrow toolset and its own context:
   - *State agent*: current container/lot status, step, hold, history (live SQL).
   - *Logic agent*: event → CLFs → execution flow (`get_event_clfs`, `get_clf_execution_flow`), and the CLF code that throws the error text (`global_search` on the message).
   - *Log agent*: `analyze_transaction_log` / `search_transaction_log` when a log is given.
   - *Knowledge agent*: runbooks, past incidents, docs RAG.
3. **Hypotheses**: rank 2–4 candidate root causes, each tied to evidence.
4. **Test**: run a targeted check query or code read for each hypothesis to confirm or rule it out.
5. **Answer**: root cause, evidence, fix steps (with SQL or CLF changes validated, never auto-applied), and how to verify.
6. **Learn**: a resolved incident is stored as a runbook entry after a human marks it 👍.

### 6.5 Verifier
Runs before every answer goes out, cheapest checks first:
1. **Grounding (code)**: every CDO, field, table, CLF or number in the answer must appear in the evidence ledger. Unknown names → repair or flag.
2. **SQL (code)**: any SQL in the answer must have passed the SQL engine. If execution was requested, results must be attached.
3. **CLF (tool)**: any CLF code must pass `validate_clf` (max 3 fixes), as the system prompt already requires.
4. **Answer contract (code)**: the answer must match the intent's contract (reuse `answer_contracts/*.yaml`).
5. **LLM judge (only if confidence is low)**: a single short check of whether the answer actually addresses the question.

Each answer includes a **confidence score** and a **"Sources"** section listing the tools called and the entities inspected.

### 6.6 Memory and learning
- Session memory: the last N turns plus resolved entities, so "now add the lot name to that query" works.
- **Learned examples**: SQL that was approved or ran successfully goes into the query example index, which closes the loop for accuracy (`learner.py` in the MCP server already does this for APIs).
- Feedback (👍/👎 plus a correction) is stored for the eval set.

---

## 7. Safety and governance
| Control | Where |
|---|---|
| Read-only by default; mutating tools (`add_*_to_designer`, `modeling_create/update/delete`, `execute_opcenter_api` non-dry-run, `import_xml`) need explicit UI approval | Tool executor + `tool_meta.yaml` `requires_approval` |
| SQL AST guard + forced row limit | Agent SQL engine **and** `opcenter_mcp` server |
| Read-only Oracle credentials for adhoc | Opcenter REST config |
| Prompt-injection hardening: tool output treated as data and wrapped in delimiters; the model can't escalate tool permissions | Agent loop |
| Audit log of every tool call, SQL statement, user and answer | Existing `audit.log.jsonl`, extended |
| PII and production data stay on-prem (local models) | Deployment |

---

## 8. Observability and evaluation (needed for "accurate")
- **Fix tracing first**: use OpenTelemetry spans per LLM call and tool call (tokens, latency, cache hit), viewable in Langfuse or Phoenix (both self-hosted, open source).
- **Golden eval set**: 150–300 real questions across intents, each with the expected tool calls, reference SQL (compared by **execution result**, not text) and key facts. Start from the questions in `traces/` and the `test_*.py` files.
- **Metrics**: execution accuracy (SQL), tool-selection accuracy, grounding violations, answer-contract pass rate, p50/p95 latency per tier, cost in tokens.
- **CI gate**: the eval runs on every prompt, model or tool change, and a regression blocks the merge.

---

## 9. Proposed code layout

New package `opcenter_agent/`, reusing pieces from the MVP:

```
opcenter_agent/
  api/            server.py (FastAPI + SSE), auth, sessions
  core/
    triage.py         # small-model JSON triage
    agent_loop.py     # plan → parallel tools → observe → answer
    planner.py
    budget.py         # step/token/time limits
    ledger.py         # evidence ledger
  llm/
    client.py         # OpenAI-compatible (vLLM), guided JSON, retries  ← from mvp llm.py
    profiles.yaml     # router/main/coder/judge model mapping
  tools/
    mcp_client.py     # persistent session  ← from mvp
    executor.py       # parallel, cache, timeouts, compaction, approval gate
    registry.py       # tool index + dynamic selection  ← tool_meta.yaml
  knowledge/
    build_index.py    # offline: schema graph, entity catalog, query & tool & doc indexes
    schema_graph.py   # join path finder (networkx)
    entity_resolver.py
    retriever.py      # hybrid BM25 + vector + rerank  ← from mvp rag/
  sql/
    linker.py  generator.py  validator.py (sqlglot)  guard.py  executor.py  consistency.py
  troubleshoot/
    orchestrator.py  subagents.py  hypotheses.py  runbooks/
  verify/
    grounding.py  contracts.py  clf_check.py  judge.py
  prompts/        system.md, sql.md, troubleshoot.md, answer.md
  eval/           golden.yaml, run_eval.py, metrics.py
  telemetry/      otel.py
```

---

## 10. Roadmap

| Phase | Duration | Deliverables | Exit criterion |
|---|---|---|---|
| **0. Foundations** | 1 wk | vLLM serving the main and router models; OpenAI-compatible client; working OTel tracing; golden set v1 (100 Q); baseline measured on the current MVP | Baseline numbers recorded |
| **1. Core agent + fast path** | 2 wk | Triage, entity resolver, persistent MCP + cache, dynamic tool exposure, agent loop with parallel tools, streaming API | Tier-1 p50 < 2 s; tool-selection accuracy ≥ 90% |
| **2. SQL engine** | 2 wk | Schema graph and join finder, query example index, sqlglot validation and guard (agent **and** MCP server), execute + sanity check, self-consistency | Execution accuracy ≥ 85% on the SQL subset; zero non-SELECT executions |
| **3. Verifier + CLF** | 1 wk | Grounding checker, answer contracts, `validate_clf` loop, confidence scoring | Grounding violations < 2% |
| **4. Troubleshooting** | 2 wk | Orchestrator, 4 sub-agents, hypotheses, runbook RAG, transaction-log integration | ≥ 70% correct root cause on the troubleshooting eval set |
| **5. Learning + hardening** | ongoing | Feedback loop, learned SQL examples, escalation model, approval UI for mutating tools, load testing | Weekly eval trends improving |

---

## 11. Decisions to confirm
1. **GPU availability** on-prem (decides 30B-A3B MoE only versus also running a 70B or 120B escalation model).
2. **Live DB access scope**: which Oracle schema, a read-only user, and whether production or a replica.
3. **UI**: CLI only, the existing `api/main.py` plus a web UI, or Teams integration.
4. **Mutating actions**: should the agent ever run Designer imports or modeling changes, even after approval, or only draft them?
