# pac-agent

An agent that answers questions about PAC codebases and writes PAC code. It covers a PAC project
(`pac-common`) and the vendor delivery (`PAC_22.2.0001`: documentation PDFs, release notes, and
module jars with reference DEO sources).

- **Answers** come with citations, `[repo:path:Lx-y]` for code and `[repo:path:p.N]` for PDFs.
- **Code changes** are staged in memory, checked by PAC verifiers, reviewed by a second model,
  and shown as a diff for your approval. Nothing is written to a repo unless you pass `--apply`.

Everything runs on on-prem open-source models. By default each model is called directly on its
own OpenAI-compatible server (vLLM etc.). Routing through the TI LLM gateway is optional.

Contents:
1. [Quick start](#1-quick-start)
2. [Architecture, step by step](#2-architecture-step-by-step)
3. [Which model does what](#3-which-model-does-what)
4. [How LLM calls are made (direct vs gateway)](#4-how-llm-calls-are-made)
5. [How each kind of question is handled](#5-how-each-kind-of-question-is-handled)
6. [LLM-driven vs deterministic parts](#6-llm-driven-vs-deterministic-parts)
7. [What gets indexed (extractors)](#7-what-gets-indexed-extractors)
8. [Agent tools](#8-agent-tools)
9. [Verifiers](#9-verifiers)
10. [Configuration reference](#10-configuration-reference)
11. [Adding codebases, profiles and plugins](#11-adding-codebases-profiles-and-plugins)
12. [Evaluation set](#12-evaluation-set)
13. [Tests](#13-tests)
14. [Known limits and data issues](#14-known-limits-and-data-issues)
15. [Troubleshooting](#15-troubleshooting)
16. [Code map](#16-code-map)

---

## 1. Quick start

Requirements: Python ≥ 3.11 and [uv](https://github.com/astral-sh/uv) (or plain pip/venv).
`groovyc` on PATH is optional; it enables the Groovy compile check.

```bash
cd pac-agent
uv venv && uv pip install -e '.[dev,java]'   # or: python -m venv .venv && .venv/bin/pip install -e '.[dev,java]'
#   java = javalang, for the exact Java call graph (optional; without it the scanner is used)
source .venv/bin/activate

# 1. point at the repos (paths are relative to config/, absolute is fine too)
$EDITOR config/repos.yaml                    # pac-common + PAC_22.2.0001 are preconfigured

# 2. point at the model servers. Either edit config/models.yaml, set env vars, or
#    put per-machine values in config/models.local.yaml (gitignored, deep-merged)
export PAC_ROUTER_URL=http://gpu1:8001/v1 PAC_ANSWER_URL=http://gpu1:8002/v1 \
       PAC_CODER_URL=http://gpu2:8003/v1  PAC_REPAIR_URL=http://gpu2:8004/v1 \
       PAC_REVIEWER_URL=http://gpu3:8005/v1 PAC_EMBED_URL=http://gpu3:8006/v1 \
       PAC_RERANK_URL=http://gpu3:8007/v1
#    ...or use the TI gateway instead: cp config/models.gateway.yaml config/models.local.yaml

# 3. check connectivity and paths
pac-agent doctor

# 4. build the index (one-time, then incremental). Takes ~1 min without embeddings.
pac-agent ingest                  # with dense vectors (needs the embed server)
pac-agent ingest --no-embed       # BM25 + symbols + graph only; add vectors later with `pac-agent ingest`

# 5. use it
pac-agent ask "How is TI-Outbound/Opcenter/NewCarrier wired?" -v
pac-agent code "Add a DEO OpcenterLogCarrierId that logs the CarrierId and wire it to NewCarrier"
pac-agent chat
pac-agent eval --retrieval-only   # offline quality check (no LLM needed)
```

The index lives in `data/index.db` (SQLite), or under `$PAC_AGENT_DATA` if that is set.
**Questions do not re-embed the codebase.** The index is built once by `ingest`. At question
time only the query strings are embedded, which takes milliseconds. Re-run `pac-agent ingest`
after a `git pull`; it re-processes only files whose sha1 (or extractor) changed.

### CLI reference

| Command | What it does |
|---|---|
| `pac-agent doctor` | Pings every model role, checks repo paths, prints index stats |
| `pac-agent repos` | Lists configured repos (profile, kind, depends_on, chunk kinds) |
| `pac-agent add-repo NAME PATH [--kind code\|docs] [--profile P] [--depends-on A B] [--description D]` | Registers a repo in `config/repos.local.yaml`; the profile is auto-detected |
| `pac-agent ingest [--repo R]… [--force] [--no-embed]` | Incremental indexing. `--force` re-extracts everything |
| `pac-agent search "q" [--repo R] [--kind K] [-k N] [--no-plan] [--full]` | Retrieval only. Shows the hits and why each one matched (`symbol`, `bm25`, `dense`, `graph:*`, `rerank`) |
| `pac-agent ask "question" [--repo R] [--no-review] [--max-steps N] [-v]` | Answer mode (read-only tools) |
| `pac-agent code "task" [--repo R] [--apply] [--no-review] [--max-steps N] [-v]` | Code mode. The diff is saved to `data/proposal-*.diff` unless you pass `--apply` |
| `pac-agent chat` | Multi-turn. `/code <task>`, `/diff`, `/apply`, `/reset`, `/quit` |
| `pac-agent eval [--retrieval-only] [--only ids,kinds] [-k N] [--no-plan] [--no-review] [--questions F]` | Runs the eval set and writes `data/eval-*.json` |

`-v` (before the subcommand, e.g. `pac-agent -v ask ...`, or after it) prints the plan, every tool
call, and its result preview.

---

## 2. Architecture, step by step

```
                    ┌──────────────────────── offline: pac-agent ingest ────────────────────────┐
repos.yaml ──► profile (auto-detect) ──► extractors per glob ──► chunks + symbols + edges ──► SQLite
                                         (Groovy: scanner · Java: scanner + javalang AST ·      │
                                          Python: ast · PAC/XML/PDF: special readers)           ▼
                                                              resolve pass (whole repo): @ref: constants,
                                                              guessed type names → real class / java.util…
                                                              └─► embed role (batch) ──► vectors     (FTS5 BM25,
                                                              └─► repo card (stats + router overview)  numpy dense,
                                                                                                       graph)
                    └────────────────────────────────────────────────────────────────────────────┘

question / task
   │
   ▼  1. PLAN (router model)  — reads the question + repo cards + chat history and returns JSON:
   │     repos in scope (+ depends_on), 3–6 rewritten queries incl. hypothetical code/doc snippets,
   │     exact identifiers to look up, preferred chunk kinds, intent
   ▼  2. RECALL (no LLM)  — for every query: exact symbol hits + BM25 (camelCase-aware) + dense vectors
   │     + graph usage sites ("who calls Class.method", "who extends / creates Class")
   │     (+ a small global BM25 safety net outside the chosen repos)  ──►  reciprocal-rank fusion
   ▼  3. EXPAND (no LLM)  — graph neighbours of the top hits: DEO ↔ wiring ↔ trigger ↔ provider,
   │     class ↔ callers/implementations/callees, so the related pieces come along
   │     (JDK types skipped, structural links first, one link per neighbour class)
   ▼  4. RERANK (cross-encoder)  ──►  per-file diversity  ──►  top-k context
   ▼  5. AGENT LOOP (answer model, or coder model in code mode)
   │     system prompt = repo cards + conventions of the profiles in scope + mode rules
   │     the model calls tools as often as it needs: search (= steps 1–4 again with new queries),
   │     read_file, grep, graph, find_usages, lookup_symbol, get_deo, trigger_chain, secs_lookup, …
   │     code mode adds write_file / edit_file / show_diff / verify (edits go to an in-memory overlay)
   ▼  6. VERIFY (code mode, no LLM)  — syntax + profile verifiers, reporting only issues the edit introduced
   │     ──► the model fixes them and re-verifies (the loop insists on a verify after the last edit)
   ▼  7. REVIEW (reviewer model, different family)  — grounding/correctness/missing-pieces check
   │     ──► on "revise": the repair model (code) or answer model fixes it, with tools
   ▼  8. OUTPUT  — answer with citations, or summary + unified diff + verifier report for approval
```

### Ingest details

1. **Profile.** Each repo has a profile (`config/profiles/*.yaml`), either set explicitly or
   auto-detected from the profile's `detect:` globs. The profile lists the extractors (by glob),
   the toolsets, the verifiers, the conventions and the exemplars.
2. **Extraction.** Each file goes to the first matching extractor, which returns:
   - **chunks**: the units of retrieval, each with title, summary, text, lines/page and meta;
   - **symbols**: classes, methods, DEOs, triggers, wiring, SECS ids, …;
   - **edges**: the graph (`runs`, `fires`, `declares`, `binds`, `extends`, `calls`, `instantiates`,
     `imports`, `links_report`, …).

   How code is parsed:

   | Language | Parser | Call edges |
   |---|---|---|
   | Groovy | token scanner (`ingest/jvm.py`, one pass per file) | calls on typed fields |
   | Java | same scanner for classes/methods/chunks, plus a real AST (`javalang`, `extractors/java_ast.py`) for calls | calls on fields, parameters, locals, `this.x`, static calls, own methods; each edge records the calling method (`meta.from`). Falls back to the scanner if javalang is missing or cannot parse the file (Java > 8 syntax) |
   | Python | standard-library `ast` (`extractors/python_ast.py`) | calls through imports (relative too), `self.method()`, `self.attr.x()` when `self.attr = Foo()`, `x = Foo(); x.run()`; also `extends`, `instantiates`, `decorated_by` |

   Within one file a type name without an import is resolved as: explicit import > `java.lang` /
   Groovy default imports (`java.util`, `java.io`, …; for Java only with `import java.util.*`) >
   own package.
3. **Cross-file resolution (second pass, after all files are read).**
   - `@ref:` placeholders (constants defined in a parent or another class, e.g. `TiOutbound.PROVIDER`)
     are resolved repo-wide. Constants that live only in compiled vendor jars (e.g. `Scenario.BINDING_*`)
     are inferred from the TRIGGER-sourced parameter names in the wiring.
   - **Type names** (`resolve_types` in `ingest/runner.py`): an edge target that names no known class
     (e.g. `opcenter.X.Map#get`, a guess from the file's own package) is looked up again: a matching
     wildcard import (`import org.apache.commons.logging.*` → `org.apache.commons.logging.Log`), then
     JDK default types (`java.util.Map#get`), then the only class of that name in the index. Explicit
     imports are never changed; the old name is kept in `meta.resolved_from`. DEO binding types are
     fixed the same way.
4. **Store.** Everything goes into SQLite: `chunks` and `chunks_fts` (FTS5 with identifier
   splitting, so `OpcenterNewCarrier` matches "opcenter new carrier"), `symbols`, `edges`,
   `vectors`, `repo_info`.
5. **Embeddings.** The `embed` role embeds chunk text in batches; a model change triggers re-embedding.
6. **Repo card.** Per-repo stats (chunk kinds, top dirs) plus a short overview written by the
   router. The planner and the agent see these cards, which is how new repos are picked up
   without code changes.

Incremental: a file is re-processed only when its sha1 changes or the extractor assigned to it
changes (profile edit). Deleted files are removed.

---

## 3. Which model does what

Code refers only to **roles**. Each role is configured in `config/models.yaml`.

| Step | Role | Model | Why this model | Env override |
|---|---|---|---|---|
| Plan / query rewrite / repo overview at ingest | `router` | google/gemma-4-26B-A4B-it | fast MoE (≈4B active), good at JSON | `PAC_ROUTER_URL` |
| Answer-mode agent loop | `answer` | nvidia/Nemotron-3.5-Super-VL | generalist, tool use, long context | `PAC_ANSWER_URL` |
| Code-mode agent loop | `coder` | nvidia/Nemotron-3-Ultra | strongest coder, 1M context | `PAC_CODER_URL` |
| Fixing reviewer findings in code mode | `repair` | meta-models/Muse-Glimmer-30B | cheap agentic inner loop | `PAC_REPAIR_URL` |
| Grounding / diff review | `reviewer` | openai/gpt-oss-120b | different family, so less self-preference | `PAC_REVIEWER_URL` |
| Dense vectors (ingest + queries) | `embed` | google/embeddinggemma-300m | 768-d, small, fast | `PAC_EMBED_URL`, `PAC_EMBED_BACKEND` |
| Cross-encoder rerank | `rerank` | mixedbread-ai/mxbai-rerank-large-v1 | strong reranker | `PAC_RERANK_URL`, `PAC_RERANK_BACKEND` |
| PDF image captions (optional, off) | `vision` | nvidia/Nemotron-3.5-Super-VL | VL model | `PAC_VISION_ENABLED` |

A typical question costs:
- 1 router call;
- 1 embedding call for the queries;
- 1 rerank call per search;
- 3–12 answer-model calls (tool loop);
- 1 reviewer call.

**Graceful degradation** (an unreachable server is skipped for 120 s by a circuit breaker):

| Missing | Effect |
|---|---|
| router | Raw question used as the only query, across all repos |
| embed | Recall uses symbols + BM25 + graph only |
| rerank | Fusion order is used |
| answer / coder | The retrieved evidence is returned instead of an answer |
| reviewer | The review step is skipped |
| repair | The coder model also does the fixing |

---

## 4. How LLM calls are made

All calls go through `src/pac_agent/llm.py`, which sends plain httpx requests. Backends per role:

| backend | Endpoints | Use for |
|---|---|---|
| `openai` (default) | `POST {base_url}/chat/completions`, `/embeddings`, `/rerank` | vLLM, SGLang, TGI, llama.cpp, Ollama (`http://host:11434/v1`), LM Studio, Infinity |
| `tei` | `POST {base_url}/embed`, `/rerank` | HuggingFace text-embeddings-inference |
| `local_st` | in-process sentence-transformers | embed/rerank without a server (`pip install -e '.[local]'`) |
| `ti_gateway` | same OpenAI paths on the gateway, with Bearer token + team header | TI LLM gateway (optional) |

### Direct (default)

Each role has its own `base_url` and `model` (the HF id the server was started with, or vLLM
`--served-model-name`). `api_key` defaults to `EMPTY`; set `PAC_LLM_API_KEY` if your servers
check one. Example launches:

```bash
vllm serve google/gemma-4-26B-A4B-it      --port 8001
vllm serve nvidia/Nemotron-3.5-Super-VL   --port 8002 --enable-auto-tool-choice --tool-call-parser <parser>
vllm serve nvidia/Nemotron-3-Ultra        --port 8003 --enable-auto-tool-choice --tool-call-parser <parser>
vllm serve meta-models/Muse-Glimmer-30B   --port 8004 --enable-auto-tool-choice --tool-call-parser <parser>
vllm serve openai/gpt-oss-120b            --port 8005
vllm serve google/embeddinggemma-300m     --port 8006 --task embed
vllm serve mixedbread-ai/mxbai-rerank-large-v1 --port 8007 --task score
```

### Through the TI gateway (optional)

```bash
cp config/models.gateway.yaml config/models.local.yaml      # delete it to go back to direct
export PAC_GATEWAY_TEAM_ID=DAP_SG_CLAUDE_CODE_ONPREM          # sent as x-litellm-team-id
# token: either a static one ...
export PAC_GATEWAY_TOKEN=...
# ... or a helper that prints a fresh token (last stdout line is used)
export TOKEN_HELPER_CMD="node /path/to/ti-claude-code-install/lib/get-token.js"
#   (or PAC_TOKEN_HELPER_NODE + PAC_TOKEN_HELPER_SCRIPT)
export PAC_GATEWAY_CA_BUNDLE=/path/to/ti-root-ca.pem          # or PAC_GATEWAY_INSECURE_TLS=true (not recommended)
pac-agent doctor
```

How the token is handled:
- It is cached until 5 minutes before `token_ttl_s` (3600) runs out.
- On a 401 it is fetched again once and the request retried.
- The helper runs with `shell=False` and a 30 s timeout.

Model ids must match the gateway catalogue (`GET {gateway}/v1/models`); `[1m]` selects the
1M-context variant. If the gateway has no `/embeddings` or `/rerank`, remove those two roles
from `models.local.yaml` so they stay on direct servers.

### Tool calling

`tool_mode: auto` (default) uses native OpenAI `tools`. If a server returns 400 because it was
started without a tool parser, that role switches to a **prompted** JSON protocol: tool calls
are written as JSON in the text and parsed by the agent. You can force `native` or `prompted`
with `PAC_TOOL_MODE`.

---

## 5. How each kind of question is handled

Nothing is routed by keywords. The same pipeline runs for every question. What differs is
which retrieval signals fire and which tools the model chooses to call.

| Kind | Example | What happens |
|---|---|---|
| **Concept / docs** | "What is DEO wiring and how are parameters resolved?" | The planner picks pac-docs and adds queries like "DEO Wiring > Parameter Wiring > Auto Wiring". BM25 and dense recall find PDF sections (titled by the PDF outline), and the model cites `[pac-docs:…pdf:p.108]`. pac-common exemplars come along through `depends_on`/global BM25. |
| **Specific DEO** | "What does OpcenterNewCarrier do?" | The identifier gets an exact symbol hit, and graph expansion pulls in its wiring. The model calls `get_deo`, which returns bindings, requests built, the triggers that run it with binding sources, and the source. |
| **Trigger flow** | "What happens when TI-Outbound/Opcenter/MaterialSetup fires?" | The trigger path is recognised as an identifier. `trigger_chain` returns where it is declared, who fires it, and the ordered DEOs with input/result bindings. Framework triggers (SECS/*, System/*, GUI pages) are labelled as such. |
| **Vague** | "recipe download to the tool, how?" | The planner rewrites it into concrete queries and hypothetical snippets (`S7F3ProcessProgramSend`, `RecipeBody`). Dense + rerank do most of the work, and the model then searches again with better terms. |
| **Debugging** | "Camstar retry fails with 3080193" | The number and wording hit release notes (PAC-5722) and code. The model reads the code path and answers with cause, fix version, and workaround. |
| **Release notes** | "What changed about DeoTrigger in 22.2?" | Release-note chunks (one per ticket, with ticket id, component and text) are found by BM25/dense or by ticket id. |
| **Vendor vs project** | "How does DMM ExecuteTask differ from our Opcenter DEOs?" | DEO sources inside the vendor jars are indexed like project DEOs (path `…jar!/…`). The model compares the two, and the system prompt makes it say which is vendor and which is project. |
| **Listing** | "List the secs DEOs" / "which GLOBAL params exist?" | The model calls `list_deos`, `global_bindings` or `grep`, which give exhaustive answers that top-k search cannot. |
| **SECS config** | "What is CEID 9520?" / "RPTID 21?" / "VID of InputBarCode?" | Numeric ids are symbols. `secs_lookup` walks event → reports → variables from pac.xml. |
| **Code in an answer** | "Show me a skeleton S1F1 DEO" | Answer mode cannot write files. The model reads exemplars and prints complete code following the profile conventions, with target file paths. |
| **Code task** | `pac-agent code "Add a DEO … and wire it to …"` | The coder model finds exemplars, stages the DEO and the wiring change, runs `verify`, and fixes what it reports. The reviewer then checks the diff, and you get the diff for approval. |
| **Follow-up** | "Which trigger runs it?" (after asking about a DEO) | The last turns are passed to the planner and the loop, so "it" is resolved. |
| **Not in the repos** | "How is pac-common deployed on Kubernetes?" | The rules require the model to say what it checked and that the repos do not contain it. The reviewer flags unsupported claims. |

---

## 6. LLM-driven vs deterministic parts

| LLM-driven (judgement) | Deterministic (finding/checking facts) |
|---|---|
| Which repos are relevant, how to rephrase, which identifiers matter (router) | Parsing Groovy/Java/XML/PDF/jar into chunks/symbols/edges |
| Which tools to call, how many times, when to stop (agent) | BM25, exact symbol lookup, graph edges, RRF fusion, diversity |
| Relevance ordering (cross-encoder rerank) | Regex that also lifts identifiers typed in the question (CamelCase, `X_1`, `TICKET-123`, `a/b/c`) |
| Writing the answer / code | Verifiers (structure, wiring consistency, syntax) |
| Reviewing grounding and diffs; repairing | Loop guards: step budget, "verify before finishing", context compaction |

The deterministic parts only **add** candidates or **check** output. They never decide the
answer. If a regex misses an identifier, dense recall and the planner still find it. If the
planner is down, BM25 + symbols still work.

PAC-specific knowledge lives in data, not in the agent code:
- profile `conventions` (prompt text), extractors (what to index), toolsets and verifiers;
- all of these are listed per profile, so another codebase gets its own.

---

## 7. What gets indexed (extractors)

The extractor is chosen per file by the first matching glob in the repo's profile (`config/profiles/*.yaml`).

| Extractor | Files | Produces |
|---|---|---|
| `pac_groovy` | `**/*.groovy` | **DEO** chunks/symbols (id, category, version, integration, description, `@DeoBinding`s with default id = field name capitalised, requests built, exceptions, `@DeoExecute` count). **Trigger providers** (`@DeoProvider`, `@DeoTrigger` with inputs/results, `@DeoParameterRegistration` → GLOBAL params). `notifyEvent` fire sites. Classes and methods. |
| `pac_java` | `**/*.java` | Classes, methods, calls (javalang AST when installed), extends/implements. Also `@DeoProvider`/`@DeoTrigger` in Java GUI pages and services (e.g. `GUI/TiOperatorMainPage/DeleteClicked_PortList`, with constant concatenation resolved) |
| `deo_wiring` | `**/DeoWiringConfig*.xml` | One chunk per `deoWiring`, with an ordered DEO sequence, input/result bindings (DEO/GLOBAL/TRIGGER/DEOREF/RUNTIME) and error paths. Edges `trigger -runs-> deo`, `deo -global_binding-> global`. |
| `secs_machine_tree` | `**/config/xml/pac.xml` | SECS/GEM equipment config: EC/SV/DV variables (VID, SECS type, data type, default), collection events (CEID → linked reports), reports (RPTID → variables) and alarms (ALID). Numeric ids are symbols. Edges `secs_event -links_report-> secs_report -reports-> secs_variable`. |
| `xmi_service` | `**/*.xmi` | Camstar service definitions (generator input) |
| `spring_xml` | `Esa-*.xml`, `AppContext-*.xml` | Beans and classes |
| `properties` | `*.properties` | Keys (i18n, config) |
| `pdf` | `*.pdf` | One chunk per outline section and page range, titled by the PDF outline path |
| `release_notes` | `*release-notes*.html` | One chunk per ticket (id, component, summary, notes) |
| `jar` | `*.jar` | DEO/wiring/groovy sources inside vendor module jars, and javadoc HTML |
| `java`, `groovy` | `**/*.java`, `**/*.groovy` (generic profile) | Same as above without the PAC facts |
| `python` | `**/*.py` (generic profile) | Modules, classes, functions, methods, constants (fqn `pkg.mod.Class#method`); one chunk per function/class + a module chunk; edges `imports`, `extends`, `calls`, `instantiates`, `decorated_by`. Files that do not parse fall back to line chunks |
| `html`, `text`, `code_lines` | docs, md/txt, JS/Go/C#/SQL/YAML, pom/Jenkinsfile/… | Plain chunks |

Current index (pac-common + PAC_22.2.0001):

| Repo | Files | Chunks | Symbols | Edges |
|---|---|---|---|---|
| pac-common | 1150 | 2494 | 26256 | 30683 |
| pac-docs | 11 | 11344 | 6184 | 7033 |

pac-common in detail:
- 486 DEOs;
- about 400 wired triggers;
- SECS config: 626 variables, 2063 events, 26 reports, 845 alarms.

---

## 8. Agent tools

Generic (every repo):

| Tool | Purpose |
|---|---|
| `list_repos` | Repo cards: kind, profile, editable, depends_on, overview, chunk kinds |
| `search` | The full hybrid retrieval (plan → recall → expand → rerank). Args: query, repos, kinds, k |
| `lookup_symbol` | Exact or fuzzy symbol lookup by name/kind |
| `read_file` | Read a file or line range. Docs: PDF page ranges; jar members via `x.jar!/path` |
| `list_dir` | Directory listing |
| `grep` | Exhaustive regex. Code repos are scanned on disk (staged edits included). Docs repos are scanned in their extracted text, but only when you pass `repo` or `glob` |
| `graph` | Edges around a node (`class:a.b.C`, `deo:<cat>/<Id>`, `trigger:<prov>/<cat>/<trig>`, `secs_event:<name>`) |
| `find_usages` | Callers/usages from the graph (exact for Java with javalang; field-typed calls for Groovy) |
| `write_file`, `edit_file`, `show_diff`, `verify` | **Code mode only.** Edits go to an overlay; reads see the overlay |

PAC toolset (`toolsets: [pac]`):

| Tool | Purpose |
|---|---|
| `get_deo` | Description, bindings (id/type/field), requests built, triggers that run it with binding sources, source |
| `trigger_chain` | Declaration (or "framework-provided"), fire sites, ordered DEO steps with input/result bindings |
| `list_deos` | All DEOs, optionally filtered by category or integration |
| `global_bindings` | GLOBAL parameters registered/used and the binding ids that consume them |
| `secs_lookup` | SECS variables/events/reports/alarms by name fragment or numeric id (CEID/VID/RPTID/ALID), with event → report → variables |

---

## 9. Verifiers

They run on staged changes (`verify` tool, and once more at the end of code mode). **Only
findings introduced by the edit are counted.** The same checks also run on the original file
text, and matching findings are listed separately as *pre-existing*. That way the agent is not
pushed to "fix" unrelated repo issues, and isn't blamed for them.

| Verifier | Checks |
|---|---|
| `syntax` (all repos) | XML/XMI well-formed, YAML/JSON parse, bracket balance for Groovy/Java/JS/TS/… |
| `deo_lint` (pac) | file/folder/class/package naming (`<cat>/<Id>/<Id>_<N>.groovy`, class `<Id>_<N>`, package `<cat>.<Id>`), exactly one `@DeoExecute`, duplicate/untyped bindings, `@CompileStatic`, non-empty description, `DeoExecutionException`, no `println`, imports exist in the index, no edits under `src/main/gen` |
| `wiring` (pac) | every `deoReference` points to an existing DEO (repo or staged) and has a matching `deoDefinition`/uuid, sources ∈ DEO/GLOBAL/TRIGGER/DEOREF/RUNTIME/CONSTANT (all seen in pac-common), every input binding id is a `@DeoBinding` of that DEO, unknown GLOBALs, unbound bindings, new DEOs that nobody wires |
| `groovy_syntax` (pac) | `groovyc` compile of staged Groovy files (only when `groovyc` is on PATH) |

The rules come from the profile's `verify:` list, so other codebases use other verifiers. The
coder sees the findings as tool output and decides how to fix them; warnings can be argued away.

---

## 10. Configuration reference

| File | Purpose |
|---|---|
| `config/models.yaml` | Roles → backend/base_url/model/max_tokens; `tool_mode`; `limits` |
| `config/models.local.yaml` | Per-machine overrides, deep-merged (gitignored). Copy `models.gateway.yaml` here for the gateway |
| `config/models.gateway.yaml` | Template that routes all roles through the TI gateway |
| `config/repos.yaml` / `repos.local.yaml` | Repos, plus optional `plugins:`. The local file overrides the base |
| `config/profiles/*.yaml` | Profiles: detect, exclude, extractors, toolsets, verify, conventions, exemplars, `extends` |

`${VAR:-default}` is expanded everywhere. Useful env vars:
- per-role URLs: `PAC_<ROLE>_URL`;
- `PAC_EMBED_ENABLED`, `PAC_RERANK_ENABLED`, `PAC_VISION_ENABLED`;
- `PAC_EMBED_BACKEND`, `PAC_RERANK_BACKEND`;
- `PAC_TOOL_MODE`, `PAC_LLM_API_KEY`;
- `PAC_AGENT_DATA` (index location), `PAC_AGENT_CONFIG` (config dir);
- gateway: `PAC_GATEWAY_*`, `TOKEN_HELPER_CMD`.

### Limits (no hard-coded sizes)

All sizes are set in `models.yaml → limits`. Top-level values apply everywhere, and `answer:` /
`code:` override them per mode. `--max-steps` overrides the budget for a single run.

```yaml
limits:
  initial_k: 10        # chunks prefetched into the first prompt
  search_k: 8          # default k of the `search` tool (the model can pass its own k)
  per_file: 2          # chunks per file per result list
  pool: 40             # candidates sent to the reranker (rerank.top_n wins if set)
  bm25_k: 40           # BM25 hits per query
  dense_k: 40          # vector hits per query
  graph_seeds: 8       # top hits whose graph neighbours are added
  max_steps: 24        # tool-loop budget
  revise_steps: 8      # tool budget when fixing reviewer findings
  context_chars: 220000  # history size before old tool outputs are truncated
  answer: {max_steps: 24}
  code:   {initial_k: 12, max_steps: 36}
```

The model is never limited to what top-k returns. It can call `search` again with other words,
`grep` exhaustively, `list_deos`, or `read_file` whole files.

---

## 11. Adding codebases, profiles and plugins

Every configured repo is indexed, described to the planner and the agent (repo cards), and
searched. The conventions and verifiers of each repo's **profile** apply to code written in it.

```bash
pac-agent add-repo my-pac-site /path/to/site --description "Site X PAC config" --depends-on pac-common pac-docs
pac-agent ingest --repo my-pac-site
```

The same entry can be written by hand in `config/repos.yaml`, or in `config/repos.local.yaml`, which overrides it:

```yaml
repos:
  - name: my-pac-site
    path: /path/to/site
    kind: code            # code (editable) | docs (read-only)
    profile: auto         # detected from profiles' `detect:` globs; falls back to generic
    depends_on: [pac-common, pac-docs]   # always searched together with this repo
    exclude: ["**/big-generated/**"]
    enabled: true
    description: one line the planner uses to choose repos
plugins:                  # optional: your own extractors/toolsets/verifiers
  - plugins/my_framework.py
```

- **Another PAC project:** add it with `profile: pac` (or `auto`). It gets every PAC extractor,
  tool and verifier, and no code is needed.
- **A different framework:** add `config/profiles/<name>.yaml`:

```yaml
name: myfw
extends: generic
detect: ["**/myfw.config.json"]
extractors:  [{name: my_extractor, glob: "**/*.myfw"}]   # @register("my_extractor") in a plugin
toolsets:    [myfw]                                       # @toolset("myfw") -> extra agent tools
verify:      [my_check]                                   # @verifier("my_check")
exemplars:   ["src/handlers/*.py"]
conventions: |
  House rules the coder must follow in these repos.
```

The plugin file (listed under `plugins:` in repos.yaml) holds plain Python:

```python
from pac_agent.ingest.extractors import register
from pac_agent.ingest.model import Extracted, Chunk, Symbol, Edge, node
from pac_agent.agent.tools import tool, toolset
from pac_agent.verify import verifier, Finding

@register("my_extractor")
def my_extractor(ctx):                 # ctx.rel, ctx.text, ctx.data
    out = Extracted(); out.chunks.append(Chunk(ctx.rel, "myfw", "title", ctx.text, 1, 1)); return out

@toolset("myfw")
def myfw_tools(ctx):
    return [tool("get_widget", "Describe a widget", {"name": {"type": "string"}}, lambda a: "...", ["name"])]

@verifier("my_check")
def my_check(v):                       # v.changed: {path: new_text}, v.ws.read(repo, path)
    return [Finding("warning", v.repo, p, 1, "...", "my_check") for p in v.changed if "TODO" in v.changed[p]]
```

The agent loop, retrieval and store stay unchanged. Repo cards, conventions and tools are
assembled from whatever is configured.

---

## 12. Evaluation set

`eval/questions.yaml` holds **42 questions** across every kind. Each expectation was checked
against the real index. The kinds are:
- concept/docs, specific DEO, trigger flow, vague;
- debugging, release notes, vendor vs project, listing;
- SECS config, code tasks (3 in code mode, 1 in answer mode), multi-turn follow-up, not-in-repo.

Some example expectations:

| id | question | expected |
|---|---|---|
| `deo-newcarrier` | What does OpcenterNewCarrier do / bindings? | CarrierMaintRequest, CCamstarService, Equipment, MessageManager, Parameters |
| `trigger-material-setup` | TI-Outbound/Opcenter/MaterialSetup flow | OpcenterMaterialSetup, MaterialList, `MessageManager:Manager` |
| `trigger-gui-delete-port` | GUI trigger on port-list delete | `DeleteClicked_PortList` (TiOperatorMainPage.java) |
| `debug-camstar-session` | error 3080193 retry fails | PAC-5722, new request object |
| `secs-ceid-9520` | CEID 9520 | AUTO-ALIGN-FIND-FAIL-SET → DeviceProcessedAndSkippedReport → DevicesProcessed, DevicesSkipped |
| `secs-rptid-21` | RPTID 21 | BarCodeReport: InputBarCode, OutputBarCode |
| `code-new-deo` | add + wire OpcenterLogCarrierId | diff touches the DEO file + DeoWiringConfig, verifiers clean |
| `absent-kubernetes` | Helm deployment | answer says it is not in the repos |

Run it:

```bash
pac-agent eval --retrieval-only          # offline: recall of expected paths in the top-k (no answer model)
pac-agent eval --retrieval-only --no-plan -k 20
pac-agent eval                           # full agent; grades facts, citations, absent, diff, verify
pac-agent eval --only secs,trigger       # by kind or id
pac-agent eval --questions my.yaml       # your own set, same format
```

Output: a table per question, totals per kind, and `data/eval-<mode>-<timestamp>.json` with
every answer, its citations and diffs. Grading is plain substring checking, so runs are
comparable over time; read the saved answers to judge quality. Code-mode eval questions do not
write to repos (no `--apply`).

**Baseline:** retrieval only, with no models running (BM25 + symbols + graph), scores
**37/42 passed** (mean 0.81), including 5/5 `usage` (call-graph) questions. The misses are listing
and follow-up questions, which are meant to be solved by tools (`list_deos`, `global_bindings`) or
by chat history rather than search, plus `release-deotrigger-target`, which needs dense recall or
planner rewriting. Run it again once the embed, rerank and router servers are up; that is the number to
track. Extend the set with real questions from your team, and keep the expectations specific
(paths, ids, binding names).

---

## 13. Tests

```bash
pytest -q          # 36 tests, fully offline (~4 s)
```

The tests use a synthetic PAC repo (a DEO, a Groovy provider, a Java GUI page with a
concatenated constant trigger, a wiring file and a pac.xml) plus a generic repo, and a scripted
`FakeLLM`. They cover:
- profile auto-detect and the default binding id;
- constant resolution, the wiring graph, incremental ingest and BM25 identifier splitting;
- SECS extraction and `secs_lookup` by id or name;
- Java `@DeoTrigger` and `_const_expr`;
- retrieval without models, planner scoping and `depends_on`;
- the answer tool loop, fallback when the model is down, code mode stage+verify, and no write tools in answer mode;
- verifier catches, clean existing code, pre-existing findings ignored;
- configurable limits, `repos.local`/disable, env URL overrides, the circuit breaker, prompted tool parsing;
- gateway auth headers (token cache, 401 refresh);
- stdlib type resolution and the repo-wide second pass; javalang call edges and scanner fallback;
  the Python `ast` extractor and its syntax-error fallback.

---

## 14. Known limits and data issues

- **Framework triggers have no declaration in source.** These are triggers wired in
  DeoWiringConfig whose `@DeoTrigger` is in compiled vendor code or built at runtime:
  - `GUI/TesterPage/*` (WinRC), `SECS/*`, `System/*`, `TiRestServer/*`, `Timer`, `Kafka`;
  - about 93 of the ~400 wired triggers.

  `trigger_chain` shows their wiring and says "framework-provided". The docs PDFs describe them.
- **33 constant refs stay unresolved.** Most are provider ids computed at runtime
  (`getName()`, `_name`); a few `Scenario.BINDING_*` names only exist in the vendor jar's
  `.class` files and have no matching wiring parameter.
- **Pre-existing wiring mismatches in pac-common.** 78 of ~1880 wiring inputs reference
  binding ids the DEO does not declare (e.g. `TimsSendAlarmDetails` gets
  `Equipment`/`EquipmentEvent`). The verifiers list them as *pre-existing* when such a file is
  edited.
- **The wiring verifier checks deoDefinitions per file.** pac-common often references a DEO
  whose `<deoDefinition>` is in another integration's wiring file, which this check reports as
  an error. On existing files these show up only as *pre-existing* (69 in the opcenter wiring),
  so they don't block the agent. New references written by the agent are still flagged; the
  model can explain them away if the definition exists elsewhere.
- **Grading is substring-based.** It measures retrieval and grounding, not prose quality.
- **`groovy_syntax` needs `groovyc`.** Without it, Groovy gets only the bracket-balance check.
  The full PAC classpath is not available, so semantic compile errors are not caught.
- **Verifier rules are conventions.** For example, the `@CompileStatic` and `println` warnings
  can be argued away by the model. Errors are structural facts (naming, wiring consistency)
  that PAC enforces at deploy time.
- **PDF figures are not captioned.** The `vision` role is off by default, so figure-only content
  is not searchable.

---

## 15. Troubleshooting

| Symptom | Fix |
|---|---|
| `doctor` shows `FAIL … Connection refused` | Server not running, or wrong URL. Set `PAC_<ROLE>_URL` or `models.local.yaml` |
| 400 on chat with tools | Server started without `--enable-auto-tool-choice --tool-call-parser`. `auto` mode falls back to prompted; or set `PAC_TOOL_MODE=prompted` |
| Answers are only "retrieved evidence" | The answer/coder role is unreachable (the circuit breaker skips it for 120 s) |
| Gateway 401 every time | Token helper not found or printing extra output; check `TOKEN_HELPER_CMD` runs and the last line is the token; check the team id |
| Gateway TLS error | Set `PAC_GATEWAY_CA_BUNDLE` to the TI root CA (or `PAC_GATEWAY_INSECURE_TLS=true` temporarily) |
| Search misses something you know exists | `pac-agent search "…" --no-plan` to see raw recall. Ingest after pulls. Check the file isn't excluded by the profile (`pac-agent repos`) |
| Profile change not taking effect | `pac-agent ingest` re-processes files whose extractor changed; `--force` to rebuild everything |
| Embedding model changed | Run `pac-agent ingest` (vectors of the old model are ignored and rebuilt) |
| Too slow | Lower `limits.max_steps`/`initial_k`, use `--no-review`, or disable rerank (`PAC_RERANK_ENABLED=false`) |

---

## 16. Code map

```
src/pac_agent/
  cli.py              commands (doctor, repos, add-repo, ingest, search, ask, code, chat, eval)
  config.py           YAML loading, env expansion, profiles (extends/detect), Settings.role/limit
  llm.py              role-based client: openai | tei | local_st | ti_gateway; tools native/prompted; circuit breaker
  store.py            SQLite: files, chunks + FTS5, symbols, edges, vectors, repo_info
  retrieve.py         plan → recall (symbols/BM25/dense) → RRF → graph expand → rerank → diversify
  evaluate.py         eval runner + grader + report
  ingest/
    runner.py         walk repos, pick extractor, incremental sha/extractor cache, ref resolution, embeddings, repo cards
    jvm.py            Groovy/Java tokenizer + light parser (types, members, annotations, constants)
    extractors/       generic.py, jvm_code.py, docs.py (pdf/html/release notes/jar), pac.py (DEO, providers, wiring, SECS, …)
  agent/
    loop.py           Agent: ask/code, tool loop, nudges, compaction, review/revise
    tools.py          generic tools, Workspace overlay, toolset registry
    pac_tools.py      get_deo, trigger_chain, list_deos, global_bindings, secs_lookup
  verify/
    __init__.py       registry, run_verifiers (baseline-aware), helpers
    generic.py        syntax
    pac.py            deo_lint, wiring, groovy_syntax
config/               models.yaml, models.gateway.yaml, repos.yaml, profiles/{generic,pac,pac-docs}.yaml
eval/questions.yaml   evaluation set
tests/                offline tests (synthetic repo + FakeLLM)
```
