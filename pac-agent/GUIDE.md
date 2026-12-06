# pac-agent — Simple Guide

This guide explains what pac-agent is, how it works, how to run it, and how to add a new codebase.
For deep technical detail, see `README.md`.

---

## 1. What is pac-agent?

pac-agent is an assistant that **knows your code and documents**.

- You ask a question → it searches your code and documents → it answers, with the file names it used.
- You give it a coding task → it writes the change → checks it → shows you a diff. It does **not** change your files unless you say so.

Today it knows two sources:

| Name | What it is | Can it edit? |
|---|---|---|
| `pac-common` | Our PAC project code: DEOs, wiring XML, triggers, Java services, SECS `pac.xml` | Yes (as a proposal) |
| `pac-docs` | The vendor PAC 22.2 delivery: manuals (PDF), release notes, module jars | No, read-only |

You can add more sources (see section 7).

---

## 2. Main features

| Feature | In simple words |
|---|---|
| **Ask** | Ask a question, get an answer with file references like `[pac-common:path/File.groovy:L10-40]`. |
| **Code** | Describe a change. It finds similar code, writes the change, checks it, and shows a diff. |
| **Chat** | A conversation. It remembers what you asked before, so "which trigger runs *it*?" works. |
| **Search** | Just shows the best-matching pieces of code/docs. No AI answer. Fast. |
| **Eval** | Runs a fixed set of test questions and gives a score. Use it to check quality after changes. |
| **Doctor** | Checks that the AI models and repo folders are reachable. |
| **Safe by default** | Code changes are only a *proposal* (a diff). Nothing is written until you add `--apply`. |
| **Checks (verifiers)** | After writing code, it checks DEO rules, wiring XML, and Groovy syntax. |
| **Many sources** | Add any repo or docs folder; it learns it after one indexing run. |

---

## 3. How it works (architecture)

There are two stages: **prepare once** (indexing) and **use many times** (asking).

```mermaid
flowchart LR
    subgraph Prepare["1. Prepare (run once, then after code changes)"]
        A[Your repos and docs] --> B[Read and cut into pieces]
        B --> R[Second pass:<br/>fix names across files]
        R --> C[(Index file<br/>data/index.db)]
    end
    subgraph Use["2. Use (every question)"]
        Q[Your question] --> P[Plan the search]
        P --> S[Search the index]
        C --> S
        S --> L[AI agent reads results<br/>and uses tools]
        L --> T[Answer with file references<br/>or a code diff]
    end
```

### Stage 1 — Prepare (indexing)

Command: `pac-agent ingest`

1. **Read every file** in each repo (skipping binaries, build folders, certificates, etc.).
2. **Cut each file into pieces** ("chunks"), e.g. one DEO, one wiring block, one PDF page, one Java class.
3. **Remember names** ("symbols"), e.g. DEO names, trigger names, class names, SECS event ids.
4. **Remember links** ("graph"), e.g. *this trigger runs this DEO*, *this class calls that class*.
   How it reads code:
   - **Groovy**: a fast scanner that understands classes, methods, fields and annotations.
   - **Java**: the same scanner, plus a real Java parser (`javalang`) for the calls, so it knows the
     type of every variable. Without `javalang` it uses the scanner only.
   - **Python**: Python's own parser (`ast`).
5. **Second pass (links only)**: after all files are read, names a file could only guess (e.g. `Map`
   without an import) are looked up in the whole repo's list of classes, or mapped to standard Java
   types (`java.util.Map`, `java.lang.String`…). So "who calls `Map.get`" points at the real class.
6. Optionally, **turn each chunk into numbers** ("embeddings") so it can find text with similar meaning.
7. **Save everything** into one file: `data/index.db`.

Re-running `ingest` is quick: it only re-reads files that changed.

### Stage 2 — Use (answering)

1. **Plan**: a small AI model rewrites your question into a few better search phrases and picks the right repos.
2. **Search**: it looks in the index four ways and combines the results:
   - exact names (e.g. `OpcenterNewCarrier`)
   - keywords
   - similar meaning (embeddings)
   - links (graph) — pulls in related DEO, wiring, trigger, and for "who calls / who extends X"
     the places in the code that use X
3. **Agent loop**: the main AI model reads the results and can use **tools** to dig deeper (read a file, follow a trigger, list all DEOs, etc.). It repeats until it has enough.
4. **Answer**: it writes the answer with file references.
5. **Code mode only**: it runs checks on the change and a second AI model reviews the diff.

### The AI models (each has one job)

| Role | Job | Model (in config) |
|---|---|---|
| `router` | Plans the search | gemma-4-26B |
| `answer` | Answers questions | Nemotron-3.5-Super-VL |
| `coder` | Writes code | Nemotron-3-Ultra |
| `repair` | Fixes code after a review | Muse-Glimmer-30B |
| `reviewer` | Reviews code changes | gpt-oss-120b |
| `embed` | Turns text into numbers for meaning search | embeddinggemma-300m |
| `rerank` | Re-sorts search results by relevance | mxbai-rerank-large |

You can change any model in `config/models.yaml` without touching code.
If a model is down, pac-agent keeps working with less (e.g. keyword search only).

### Tools the agent can use

| Tool | What it does |
|---|---|
| `search` | Search code and docs |
| `lookup_symbol` | Find a name exactly (class, DEO, trigger, key…) |
| `list_symbols` | List **all** items of one type (all providers, all GLOBAL parameters…) |
| `read_file` | Read a file, a jar member, or PDF pages |
| `list_dir` | List a folder |
| `grep` | Find exact text in all files |
| `graph` / `find_usages` | Follow links: who calls / runs / uses something |
| `get_deo` | Everything about one DEO: bindings, which triggers run it, source |
| `trigger_chain` | A trigger and the ordered list of DEOs it runs |
| `list_deos` | List DEOs by category |
| `global_bindings` | GLOBAL binding parameters and who uses them |
| `secs_lookup` | SECS config: events (CEID), reports, variables, alarms |
| `write_file` / `edit_file` / `insert_after` | Propose changes (code mode only) |
| `new_uuid` | Make real UUIDs for wiring XML (code mode only) |
| `verify` / `show_diff` | Check and show the proposed change (code mode only) |

### Main files

| File / folder | What is inside |
|---|---|
| `config/repos.yaml` | List of repos it knows |
| `config/models.yaml` | Which AI model does which job, limits, timeouts |
| `config/models.gateway.yaml` | Same, but through the TI LLM gateway |
| `config/profiles/*.yaml` | Rules per type of repo (which files to read, coding conventions, checks) |
| `src/pac_agent/ingest/` | Stage 1: reading and cutting files |
| `src/pac_agent/retrieve.py` | Search |
| `src/pac_agent/agent/` | The agent loop and its tools |
| `src/pac_agent/verify/` | Code checks |
| `eval/questions.yaml` | Test questions |
| `data/index.db` | The index (created by `ingest`, not in git) |

---

## 4. Install (one time)

```bash
cd pac-agent
python3 -m venv .venv
.venv/bin/pip install -e '.[dev,java]'     # java = exact Java call graph (optional)
```

After this, the command is `.venv/bin/pac-agent` (or run `source .venv/bin/activate` and then just `pac-agent`).

---

## 5. Connect to the AI models

### Option A — TI LLM gateway (what we use today)

```bash
cp config/models.gateway.yaml config/models.local.yaml
export PAC_GATEWAY_TEAM_ID=<your team id>            # e.g. DAP_TMG_SMA_AT_SFC worked in testing
export PAC_TOKEN_HELPER_NODE=<path to node>
export PAC_TOKEN_HELPER_SCRIPT=<path to get-token.js>
```

- `models.local.yaml` is only on your machine (not in git). Delete it to go back to Option B.
- If rerank is very slow on the gateway, turn it off: `export PAC_RERANK_ENABLED=false`.

### Option B — your own model servers

Set the server addresses, for example:

```bash
export PAC_ROUTER_URL=http://gpu1:8001/v1 PAC_ANSWER_URL=http://gpu1:8002/v1
# ...one per role, see config/models.yaml
```

### Check the connection

```bash
pac-agent doctor
```

Every line should say `OK`. If a model says `FAIL`, that feature is skipped, not broken.

---

## 6. How to run

### Build the index (first time, and after `git pull`)

```bash
pac-agent ingest               # full, with meaning search
pac-agent ingest --no-embed    # faster, keyword + names + links only
```

### Ask a question

```bash
pac-agent ask "Which trigger runs OpcenterNewCarrier and where do its bindings come from?"
pac-agent ask "List the DEOs in the secs category." --repo pac-common
pac-agent -v ask "..."         # -v shows each tool it uses (good for understanding / debugging)
```

### Ask for a code change

```bash
pac-agent code "Add a DEO OpcenterLogCarrierId that logs the CarrierId and wire it to TI-Outbound/Opcenter/NewCarrier"
```

- You get: a summary, the **diff**, and the **check results**.
- The diff is saved in `data/proposal-<time>.diff`.
- To write it into the repo: add `--apply`, or run `git apply data/proposal-<time>.diff` inside the repo.
- **Always build and test the change yourself.** The checks do not compile against Camstar/Opcenter.

### Chat (multi-turn)

```bash
pac-agent chat
> What does the OpcenterNewCarrier DEO do?
> Which trigger runs it?
> /code add a log line with the carrier id to it
> /diff        # show the proposed change
> /apply       # write it to disk
> /reset       # start over
> /quit
```

### Search only (no AI answer)

```bash
pac-agent search "carrier check in" -k 10
```

### Check quality

```bash
pac-agent eval --retrieval-only                # search only, fast, no answer model needed
pac-agent eval --only deo,trigger,listing      # full answers for some question types
```

### All commands

| Command | What it does |
|---|---|
| `pac-agent doctor` | Check models and repo folders |
| `pac-agent repos` | Show the repos and their index size |
| `pac-agent add-repo NAME PATH` | Add a new repo |
| `pac-agent ingest` | Build / update the index |
| `pac-agent search "..."` | Search only |
| `pac-agent ask "..."` | Answer a question |
| `pac-agent code "..."` | Propose a code change |
| `pac-agent chat` | Conversation |
| `pac-agent eval` | Run the test questions |

Useful options: `--repo NAME` (limit to one repo), `-v` (show steps), `--no-review` (skip reviewer, faster), `--max-steps N` (limit tool steps).

---

## 7. How to add a new codebase

### Step 1 — Register it

```bash
pac-agent add-repo my-repo /path/to/my-repo \
    --kind code \
    --description "What this repo is, its main parts, and words people will use in questions"
```

- `--kind code` = it may propose edits. `--kind docs` = read-only (manuals, vendor folders).
- **Write a good description.** The planner uses it to decide which repo a question is about.
- `--depends-on pac-common` = always search that repo too (for example, a project built on a framework).
- This writes `config/repos.local.yaml` (your machine only). Copy the entry into `config/repos.yaml` to share it with the team.

### Step 2 — Index it

```bash
pac-agent ingest --repo my-repo
pac-agent repos                       # check: files, chunks, symbols
```

### Step 3 — Test search first

```bash
pac-agent search "a typical question about my-repo" --repo my-repo
```

If the right files do not appear here, the agent will not find them either. Improve the description or the profile (step 4) first.

### Step 4 — Teach it your rules (a profile)

Create `config/profiles/my-profile.yaml`:

```yaml
name: my-profile
extends: generic                       # start from the default rules
detect: ["**/some/file/only/this/repo/has"]   # optional: auto-pick this profile
exclude: ["**/generated/**"]           # folders not worth reading
extractors:                            # which reader handles which files (first match wins)
  - {name: java,       glob: "**/*.java"}
  - {name: python,     glob: "**/*.py"}
  - {name: text,       glob: "**/*.md"}
conventions: |
  - Where new code goes: ...
  - Naming: ...
  - Every new X must also be registered in ...
  - Errors and logging: ...
  - Do not ...
exemplars:                             # optional: good files to copy from
  - "src/main/java/com/example/good/*.java"
verify: []                             # optional: names of checks to run on new code
```

Then set `profile: my-profile` for the repo in `repos.yaml` / `repos.local.yaml`, and re-run `pac-agent ingest --repo my-repo`.

**`conventions` is the most important part.** It goes straight into the agent's instructions for every question on that repo.
Write the rules a senior developer would tell a new team member. This is how pac-common gets the agent to always wire new DEOs in `DeoWiringConfig`.

### What each language gets

| Language / files | How well it is understood |
|---|---|
| Java | Best: classes, methods, calls, extends/implements. With `javalang` installed (`pip install -e '.[java]'`) calls come from a real parser and know the type of every variable |
| Groovy | Best: same, from a fast scanner (calls are linked when the receiver is a field) |
| Python | Good: real parser (`ast`): modules, classes, functions, methods, imports, calls, inheritance |
| JS/TS, Go, C#, SQL, YAML, XML… | Basic: cut into line blocks; search works, but no exact names or links |

### Step 5 (optional) — Go deeper for one framework

Only if a repo is used a lot:

| Add | Where | Gives you |
|---|---|---|
| A **reader** (extractor) | `src/pac_agent/ingest/extractors/`, mark with `@register("name")` | Exact names and links for that language/framework |
| **Tools** (toolset) | `src/pac_agent/agent/`, mark with `@toolset("name")`, enable with `toolsets: [name]` | Special tools like `get_deo` |
| **Checks** (verifier) | `src/pac_agent/verify/`, mark with `@verifier("name")`, enable with `verify: [name]` | Automatic checks on generated code |

### Step 6 — Measure

Add 5–10 real questions for the new repo to `eval/questions.yaml`:

```yaml
  - id: myrepo-login
    kind: concept
    question: How does login work in my-repo?
    expect:
      paths: [src/auth/Login]          # a file the answer should use
      facts: [token, [session, cookie]]   # words the answer must contain (a list = any one of them)
```

Then run `pac-agent eval --only myrepo-login`. Change the description / conventions and run again to see if it improves.

---

## 8. Good questions to ask

**Works best** (has special tools):
- "What does the OpcenterNewCarrier DEO do and what are its bindings?"
- "How is TI-Outbound/Opcenter/NewCarrier wired? List the steps in order."
- "Which GLOBAL binding parameters are registered in pac-common?"
- "What is CEID 9520 and which variables are reported with it?"

**Works well:**
- "My DEO fails because a binding is null. What should I check in the wiring?"
- "Is the EngDB MSSQL deadlock (error 1205) a known issue?"
- "How do I write my own DEO trigger according to the PAC 22.2 documentation?"

**Code tasks that work well** (follow an existing pattern):
- "Add a DEO OpcenterLogCarrierId that logs the CarrierId and wire it to NewCarrier."
- "Make version _2 of OpcenterGetLotData that also returns the product. Keep _1."

**Not good for:**
- Things outside the repos: deployment, Kubernetes, live servers, database contents, your logs.
- Very vague questions ("how does carrier stuff work?") — slower and less precise.
- Big features across many files — use it for a first draft only.

### Tips for better and faster answers

1. Use **exact names**: `OpcenterNewCarrier`, `TI-Outbound/Opcenter/NewCarrier`, `CEID 9520`, `PAC-5666`.
2. Ask **one thing at a time**.
3. Use **chat** for follow-up questions.
4. Add `--repo` when you know where the answer is.
5. Use `-v` to see what it is doing.

---

## 9. Settings you may want to change

All in `config/models.yaml` (or override in `config/models.local.yaml`):

| Setting | Default | Meaning |
|---|---|---|
| `limits.answer.max_steps` | 12 | Max tool steps for a question (lower = faster) |
| `limits.code.max_steps` | 36 | Max tool steps for a code task |
| `limits.initial_k` | 10 | How many search results the agent starts with |
| `limits.context_chars` | 90000 | How much history it keeps (bigger = slower) |
| `limits.review_answers` | false | Also review question answers (slower, sometimes more correct) |
| `roles.<role>.timeout_s` | 300 (rerank 30, router 60) | Seconds before a model call gives up |
| `PAC_EMBED_ENABLED` / `PAC_RERANK_ENABLED` | true | Turn meaning search / re-sorting off (env var) |

---

## 10. Problems and fixes

| Problem | What to do |
|---|---|
| Answer says "model server … not reachable" | Run `pac-agent doctor`. Check gateway token / team id, or server URLs. |
| Gateway says 403 "does not resolve to a team id" | Set the right `PAC_GATEWAY_TEAM_ID`. |
| Very slow answers | Set `PAC_RERANK_ENABLED=false`; use `--no-review`; lower `max_steps`; ask with exact names. |
| Answer misses items in a list | Ask "list all …" — it should use `list_symbols`. Check with `-v`. |
| Answer is about the wrong repo | Add `--repo NAME`, or improve the repo `description`. |
| New code is not found | Run `pac-agent ingest` again after `git pull`. |
| Code edit keeps failing | Normal for large XML; it switches to `insert_after`. Check the diff and fix by hand if needed. |
| Tests: `.venv/bin/python -m pytest -q` | All should pass. They run offline (no models needed). |
