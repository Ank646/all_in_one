---
name: opcenter-cd
description: Parse Component Design documents and implement CDOs, fields, CLFs from them. Complete CD workflow.
---

# Opcenter CD Document Skill

Complete workflow for Component Design document processing.

## Usage
```
/opcenter-cd <action> <path_or_options>
```

## Actions: parse, implement, status

---

## CRITICAL: User Approval Required Before Designer Import

**NEVER call any Designer import tool without explicit user approval.**

This applies to ALL of these tools:
- `add_cdo_to_designer`
- `add_fields_to_designer`
- `add_method_to_cdo`
- `add_clfs_to_designer`
- `add_field_modification_to_designer`

### Required Workflow

1. **Present a detailed summary** of what will be added
2. **Ask for explicit approval**
3. **Wait for user confirmation** (Yes/No/Modify)
4. **Only after "Yes"** - proceed with the Designer import tools

---

## Parse CD Document (`/opcenter-cd parse`)

### Usage
```
/opcenter-cd parse C:\path\to\document.docx
```

### Workflow

1. **Initial Parse (Brief Overview)**
   ```
   parse_cd_document(path, content_types=["all"], brief=true, limit=50)
   ```

2. **Present Summary**
   ```
   ## CD Document: [filename]

   ### Contents Overview
   | Type | Count |
   |------|-------|
   | CDOs | X     |
   | CLFs | Y     |
   | Queries | Z  |
   | Mappings | N |

   ### CDOs Found
   | CDO Name | Source Section | Fields | CLFs |
   |----------|----------------|--------|------|

   ### CLFs to Implement
   | CLF Name | Parent CDO | Has Logic Table |
   |----------|------------|-----------------|

   ### Queries Defined
   | Query Name | Parameters | Columns |
   |------------|------------|---------|

   ### Next Steps
   - Use `/opcenter-cd implement <path>` to start implementation
   - Or implement specific items with `/opcenter-create` commands
   ```

3. **Handle Pagination**
   - If `has_more: true`, note that more items exist
   - Use offset/limit to get additional batches

---

## Implement from CD (`/opcenter-cd implement`)

### Usage
```
/opcenter-cd implement C:\path\to\document.docx
```

### Workflow

1. **Parse Document**
   ```
   parse_cd_document(path, content_types=["all"], brief=false)
   ```

2. **Create Implementation Task List**
   ```
   ## Implementation Plan

   ### Phase 1: CDO Creation
   - [ ] Create CDO: TI_CDOName1
   - [ ] Create CDO: TI_CDOName2

   ### Phase 2: Field Addition
   - [ ] Add fields to TI_CDOName1 (5 fields)
   - [ ] Add fields to TI_CDOName2 (3 fields)

   ### Phase 3: CLF Implementation
   - [ ] TI_CDOName1_Method1 (has logic table)
   - [ ] TI_CDOName1_Method2 (has logic table)
   - [ ] TI_CDOName2_Validate

   ### Phase 4: Queries
   - [ ] TI_Query1
   - [ ] TI_Query2

   Proceed with implementation? (Yes/No/Select specific items)
   ```

3. **Check What Exists**
   - For each CDO in the document, check if it exists: `get_cdo(cdo_name)`
   - For each CLF, check if it exists: `search_clfs(pattern)`
   - Report what needs to be created vs what already exists

4. **Present CDO Summary & Get Approval** (if CDOs needed)
   ```
   ## CDOs to Create

   | CDO Name | Parent | Description |
   |----------|--------|-------------|
   | TI_NewCDO | NamedDataObject | Description from CD |

   Should I create these CDOs in Designer?
   ```
   **WAIT FOR USER APPROVAL**

5. **Present Field Summary & Get Approval** (if fields needed)
   ```
   ## Fields to Add

   ### TI_CDOName1 (X fields)
   | Field | Type | Sel Val | CVE | Description |
   |-------|------|---------|-----|-------------|
   | FieldA | String | - | - | Description |
   | FieldB | Object (Product) | Static | Container.Product | Description |

   Should I add these fields to Designer?
   ```
   **WAIT FOR USER APPROVAL**

6. **Present CLF Summary & Get Approval** (if CLFs needed)

   a. **Research & Write CLF Code**
      - Get target CDO fields: `get_cdo_fields(cdo, include_inherited=true)`
      - Find similar CLFs: `search_clfs(pattern)`
      - Get function definitions: `get_functions(names)`
      - Translate logic table to CLF code

   b. **Validate** (MANDATORY)
      ```
      validate_clf(clf_code)
      ```
      - Must pass before presenting to user

   c. **Present for Approval**
      ```
      ## CLFs to Add

      ### TI_CDO_MethodName
      - **Target CDO:** TI_CDO
      - **Method Name:** MethodName
      - **Event Type:** UserDefinedCDOMethod

      [validated CLF code here]

      Should I add these CLFs to Designer?
      ```
   **WAIT FOR USER APPROVAL**

7. **For Queries**
   - Note: Query creation tool not available in MCP
   - Present SQL for manual entry into Designer
   - Include: name, input params, output columns, SQL

8. **Progress Tracking**
   - Update task list as items complete
   - Mark failures for retry
   - Report final status

---

## Implementation Status (`/opcenter-cd status`)

Show current implementation progress if a CD implementation is in progress.

```
## CD Implementation Status

### Document: [filename]

### Progress
- CDOs: 2/3 complete
- Fields: 8/12 complete
- CLFs: 5/15 complete
- Queries: 0/2 (manual)

### Completed
- [x] TI_CDO1
- [x] TI_CDO1 fields
- [x] TI_CDO1_Method1
...

### Pending
- [ ] TI_CDO2_Method3
- [ ] TI_Query1

### Failed (needs retry)
- TI_CDO1_Method2: Validation error - [details]
```

---

## Field Attribute Mapping Reference

When parsing CD documents, map these attributes:

| CD Document | Tool Parameter | Values |
|-------------|----------------|--------|
| `selection_values: "Static"` | `sel_val_mode: 1` | 0=None, 1=Static, 2=Query, 3=CLF |
| `selection_values: "Query"` | `sel_val_mode: 2` | |
| `field_logic: "CVE: X.Y"` | `cve: "X.Y"` | Current Value Expression |
| `field_logic: "IsList:True"` | `is_list: true` | |
| `required: "Yes"` | `required: 1` | 0=NotRequired, 1=UserRequired |

---

## Tips

1. **Large Documents**: Use pagination (offset/limit) for documents with many items
2. **Batch CLFs**: Collect multiple validated CLFs and use `add_clfs_to_designer` for efficiency
3. **Dependencies**: Create CDOs before adding fields/methods to them
4. **Validation First**: Always validate CLF code before attempting to add to Designer
