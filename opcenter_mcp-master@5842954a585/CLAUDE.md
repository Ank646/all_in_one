# Opcenter Development Instructions

> Instructions for Claude Code when working with the Opcenter codebase.
> Last updated: 2026-04-15

---

## Project Configuration

| Setting | Value |
|---------|-------|
| Project Name | Opcenter AI Development |
| Custom Prefix | `TI_` (for all custom objects, CLFs, fields) |
| MCP Server | `opcenter-codebase` |

---

## Rules

### Always Do

- **Validate CLF syntax** using `validate_clf` before presenting code to user
- **Ask for user confirmation** before calling ANY Designer import tool:
  - `add_cdo_to_designer`
  - `add_fields_to_designer`
  - `add_method_to_cdo`
  - `add_clfs_to_designer`
  - `add_field_modification_to_designer`
- **Verify before coding** - Use MCP tools to check CDO structures, field names, and function parameters
- **Research first** - Search for similar existing CLFs as reference before creating new ones
- **Search for existing queries first** - Before writing ad-hoc SQL, search for existing User Queries and System Queries that may already do what you need
- **Document variables** - Include type information for all CLF variables
- **Remind user to verify** - After Designer import, remind user to check results in Designer

### Never Do

- **Never output CLF code without validating it first**
- **Never call Designer import tools without explicit user approval**
- **Never assume field names or function parameters** - always verify via MCP tools
- **Never create CLFs without understanding the CDO structure first**
- **Never use hardcoded values** where CDO references should be used
- **Never use `skip_validation=True`** unless explicitly requested by user

---

## Quick Reference: Skills

Use these slash commands for guided workflows. Skills handle research, validation, and user confirmation automatically.

| Skill | Purpose | Example |
|-------|---------|---------|
| `/opcenter-research` | Research any entity | `/opcenter-research cdo Container` |
| `/opcenter-create` | Create CDO, field, method, or CLF | `/opcenter-create clf TI_MyLogic` |
| `/opcenter-analyze` | Impact analysis, tracing, similarity | `/opcenter-analyze impact Container.Status` |
| `/opcenter-query` | Find, analyze, or write queries | `/opcenter-query find %Container%` |
| `/opcenter-plan` | Create implementation plan | `/opcenter-plan lot containment feature` |
| `/opcenter-cd` | Process CD documents | `/opcenter-cd parse C:\doc.docx` |
| `/opcenter-debug` | Debug using transaction logs | `/opcenter-debug analyze C:\log.log` |
| `/opcenter-api` | Test and execute APIs | `/opcenter-api list` |

### Agent

| Agent | Purpose |
|-------|---------|
| `opcenter-validator` | Automatic CLF syntax validation (runs before presenting code) |

---

## Quick Reference: Naming Conventions

| Type | Convention | Example |
|------|------------|---------|
| Custom CDO | `TI_[Name]` | `TI_SpecAndSequence` |
| Custom CLF | `TI_[CDO]_[Action]` | `TI_LotContainment_AddSupplementarySpecs` |
| Custom Field | `TI_[Name]` | `TI_ScheduleGroup` |
| CLF Variable | `CLF::[Name]` | `CLF::MainWorkFlowStep` |

---

## Quick Reference: Common Functions

| Function | Parameters | Purpose |
|----------|------------|---------|
| `setfieldex` | From, To | Set field value |
| `setfieldconditional` | Condition, ThenFrom, ElseFrom, To | Conditional assignment |
| `foreach` | Var, List | Loop through list |
| `if` | Condition | Conditional check |
| `elseif` | Condition | Else-if check |
| `else` | (none) | Else block |
| `call` | CDO, Event, Name1-5, Value1-5 | Call another method |
| `ClearList` | ListCDO, ListField | Clear a list |
| `CreateListItem` | ListCDO, ListField, ItemType, ItemValue, ItemIndex | Create list item |
| `AddListItem` | ListField, Item, Result | Add item to list |
| `findlistitem` | List, ListKey, KeyValue, Result, ListIndex | Find item in list |
| `FilterList` | List, FilterKey, FilterValue, Result | Filter a list |
| `GetListCount` | ListExpr, ListCountLoc | Get list count |
| `break` | (none) | Exit loop |
| `ObjectExists` | Object, Result | Check if object exists |
| `ExecuteService` | ServiceName, InputFields... | Execute a service CDO |
| `ExecuteQuery` | QueryName, Parameters... | Execute a named query |
| `throw` | ErrorMsg | Throw validation error |

> **Note:** Always verify exact parameters using `get_functions(names: "func1,func2")` before use.

---

## Quick Reference: CLF Code Template

```
CLF TI_[CDO]_[Action]()
{
    // Initialize variables
    setfieldex(From: "value", To: "CLF::Variable");

    // Loop example
    foreach(Var: "CLF::Iterator", List: "CDO.ListField");
    {
        if(Condition: "CLF::Iterator.Field == value");
        {
            setfieldex(From: "CLF::Iterator.Field", To: "CLF::Target");
        }
        else();
        {
            // Alternative action
        }
    }

    // Call another method
    call(CDO: "", Event: "MethodName", Name1: "Param", Value1: "CLF::Value", Name2: "", Value2: "", Name3: "", Value3: "", Name4: "", Value4: "", Name5: "", Value5: "");
}
```

### Key Syntax Rules

- All parameter values must be **quoted strings**: `Param: "value"`
- Statements end with **semicolon**: `func(...);`
- Braces `{ }` define blocks

---

## Quick Reference: MCP Tools

### Research Tools

| Task | Tool |
|------|------|
| Get CDO definition | `get_cdo(name)` |
| Get CDO fields | `get_cdo_fields(name, include_inherited)` |
| Get CDO methods | `get_cdo_methods(name, include_inherited)` |
| Get CDO hierarchy | `get_cdo_hierarchy(name)` |
| Query CDO structure | `query_cdo_info(cdo_name)` |
| Search CDOs | `search_cdos(pattern)` |
| Get CLF code | `get_clf(clf_name)` |
| Search CLFs | `search_clfs(pattern)` |
| Get function params | `get_functions(names)` |
| Search functions | `search_functions(pattern)` |
| Get query | `get_query(name)` |
| Search queries | `search_queries(pattern)` |
| Get table schema | `get_table_schema(table_name)` |
| Global search | `global_search(keyword)` |

### Analysis Tools

| Task | Tool |
|------|------|
| Find field references | `find_field_references(cdo_name, field_name)` |
| Find CDO references | `find_cdo_references(cdo_name)` |
| Find CLF triggers | `find_clf_triggers(clf_name)` |
| Trace execution flow | `get_clf_execution_flow(cdo, method)` |
| Find similar CLFs | `find_similar_clfs(clf_name)` |

### Creation Tools (Require User Approval)

| Task | Tool |
|------|------|
| Validate CLF syntax | `validate_clf(clf_code)` |
| Add CDO to Designer | `add_cdo_to_designer(name, parent_cdo)` |
| Add fields to CDO | `add_fields_to_designer(target_cdo, fields_json)` |
| Add method to CDO | `add_method_to_cdo(target_cdo, method_name, clf_code)` |
| Batch add CLFs | `add_clfs_to_designer(clfs_json)` |
| Modify field attributes | `add_field_modification_to_designer(target_cdo, modifications_json)` |

### CD Document Tools

| Task | Tool |
|------|------|
| Parse CD document | `parse_cd_document(document_path)` |

### Debug Tools

| Task | Tool |
|------|------|
| Analyze transaction log | `analyze_transaction_log(file_path)` |
| Search transaction log | `search_transaction_log(file_path, ...)` |
| Compare transaction logs | `compare_transaction_logs(log1, log2)` |

### Shop Floor API Tools (Transactions)

| Task | Tool |
|------|------|
| List APIs | `list_opcenter_apis(filter)` |
| Get API info | `get_opcenter_api_info(api_name)` |
| Build API request | `build_opcenter_api_request(api_name, params_json)` |
| Execute API | `execute_opcenter_api(api_name, params_json)` |

### Modeling API Tools (CRUD Operations)

| Task | Tool |
|------|------|
| List all entities | `modeling_list(cdo_name, filter?, select?, expand?, top?, skip?)` |
| Get entity by name | `modeling_get(cdo_name, name, revision?, select?, expand?)` |
| Create entity | `modeling_create(cdo_name, data_json)` |
| Update entity | `modeling_update(cdo_name, name, data_json)` |
| Delete entity | `modeling_delete(cdo_name, name, delete_all_revisions?)` |
| Create revision | `modeling_create_revision(cdo_name, data_json)` |
| Perform event | `modeling_perform_event(cdo_name, name, event_name, data_json?)` |

**Token-saving parameters:**
- `top`: Limit number of results (e.g., `top=10` returns max 10 records)
- `select`: Return only specific fields (e.g., `select="Name,Description"`)
- `filter`: Filter results server-side (e.g., `filter="Name eq 'Acme'"`)

### Query API Tools (Inquiries & SQL)

| Task | Tool |
|------|------|
| Advanced/User query | `query_advanced(query_name, query_type, parameters_json?)` |
| Ad-hoc SQL | `query_adhoc(query_text, max_rows?, parameters_json?)` |

**Token-saving parameters:**
- `max_rows`: Limit SQL results (adds Oracle `FETCH FIRST N ROWS ONLY`)

**Before writing ad-hoc SQL, always search for existing queries first:**
1. Search User Queries: `modeling_list(cdo_name="UserQuery", filter="contains(Name, 'keyword')", select="Name,Description")`
2. Search System Queries: `search_queries(pattern="%keyword%", names_only=true)`
3. Only use `query_adhoc` if no suitable existing query is found

**How to discover available queries:**

| Query Type | Source | How to List | Tool |
|------------|--------|-------------|------|
| **User Queries** | Server (runtime) | List from Modeling API | `modeling_list(cdo_name="UserQuery", select="Name,Description")` |
| **System Queries** | Local DB (Designer export) | Search local SQLite database | `search_queries(pattern="%", names_only=true)` |

> **Important distinction:**
> - **User Queries** are created at runtime via Modeling API and stored on the server. Use `query_type="user"` when executing.
> - **System Queries** (Advanced Queries) are defined in Designer and exported to the local SQLite database. Use `query_type="system"` when executing.
> - The local database may not have the latest queries if Designer metadata hasn't been re-exported.

---

## Quick Reference: Modeling API URL Patterns

| Method | URL Pattern | Purpose |
|--------|-------------|---------|
| GET | `/modeling/api/{CDOs}/` | Get all entities |
| GET | `/modeling/api/{CDOs}/{name}` | Get by name |
| POST | `/modeling/api/{CDOs}/` | Create entity |
| PUT | `/modeling/api/{CDOs}/{name}` | Update entity |
| PATCH | `/modeling/api/{CDOs}` | Create revision |
| DELETE | `/modeling/api/{CDOs}/{name}` | Delete entity |

**OData Query Parameters:** `$top`, `$select`, `$expand`, `$filter`, `$orderby`, `$skip`, `$count`, `revision`, `useROR`

**CDO Name Pluralization:** Factory→Factories, BOM→BOMs, Status→Statuses

---

## Quick Reference: Query API URL Patterns

| Method | URL Pattern | Purpose |
|--------|-------------|---------|
| POST | `/query/api/{CDOname}` | Execute Inquiry CDO |
| POST | `/query/api/AdvancedQuery/{name}` | Named query |
| POST | `/query/api/Adhoc` | Ad-hoc SQL |
| PUT | `/query/api/{CDO}/GetListValuesFor(field)` | Selection values |

**Query Types:** `system` (Designer queries), `user` (User-defined queries)

---

## Quick Reference: Field Definition JSON

When adding fields, use this structure:

```json
{
  "name": "TI_FieldName",
  "datatype": "String|Integer|Boolean|Object|Decimal|Timestamp",
  "object_type": "CDOName",
  "description": "Field description",
  "label_text": "Display Label",
  "is_list": false,
  "sel_val_mode": 0,
  "cve": "Container.Product"
}
```

### SelValMode Values

| Value | Name | When to Use |
|-------|------|-------------|
| `0` | None | No selection values |
| `1` | Static | Static list from referenced CDO |
| `2` | Query | Selection from query results |
| `3` | CLF | Selection populated by CLF |

---

## Troubleshooting

### Common Validation Errors

| Error | Cause | Fix |
|-------|-------|-----|
| "Unknown function" | Function name misspelled | Verify with `get_functions(name)` |
| "Missing parameter" | Required parameter not provided | Check function definition |
| "Unquoted parameter" | Parameter value not in quotes | Use `Param: "value"` |

### When Entity Not Found

1. Check spelling (case-sensitive)
2. Search with wildcard: `search_cdos(pattern: "%PartialName%")`
3. Check if it's a custom entity (TI_ prefix) that needs to be created
4. For fields, check inherited: `get_cdo_fields(name, include_inherited: true)`

### When Similar CLF Not Found

1. Broaden search pattern: `%keyword%`
2. Search by function usage: `get_clfs_by_function(names: "ExecuteService")`
3. Check parent CDO for inherited methods

### Debug Failed Transactions

1. Use `/opcenter-debug analyze <log_path>` to get overview
2. Check error message and CLF that threw it
3. Use `/opcenter-debug trace <log_path> <clf_name>` to trace execution
4. Compare with successful transaction if available
