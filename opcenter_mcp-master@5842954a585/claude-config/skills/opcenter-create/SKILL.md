---
name: opcenter-create
description: Create new CDO, field, method, or CLF in Opcenter Designer. Guides through research, validation, and generation.
---

# Opcenter Create Skill

Universal creation command for Opcenter entities.

## Usage
```
/opcenter-create <type> <details>
```

## Types: cdo, field, method, clf

---

## CDO Creation (`/opcenter-create cdo`)

### Workflow

1. **Understand Requirement**
   - What is the CDO name? (must have TI_ prefix)
   - What should it extend?

2. **Research Parent**
   ```
   query_cdo_info(parent_cdo)
   ```
   - Check table creation options (must_create_table, must_share_table, can_choose)
   - Check if Maint/Changes CDOs will be auto-created
   - Understand storage category

3. **Research Similar CDOs**
   ```
   search_cdos(pattern)
   ```
   - Find similar CDOs for reference
   - Understand naming patterns

4. **Present Plan**
   ```
   ## CDO Creation Plan

   **Name**: TI_[Name]
   **Parent**: [ParentCDO]
   **Table**: [New table / Share parent table]
   **Storage Category**: [Modeling/Tracking/etc]

   **Will Auto-Create**:
   - Maint CDO: Yes/No
   - Changes CDO: Yes/No

   **Initial Fields**: (if any)
   | Field | Type | Description |

   Proceed with creation? (Yes/No)
   ```

5. **WAIT FOR USER CONFIRMATION**

6. **After Approval**
   ```
   add_cdo_to_designer(name, parent_cdo, description, ...)
   ```

7. **Poll Job**
   ```
   get_job_status(job_id)  # Repeat until completed
   get_job_result(job_id)  # Get final result
   ```

8. **Report Result & Remind User to Verify in Designer**

---

## Field Creation (`/opcenter-create field`)

### Workflow

1. **Identify Target CDO**
   ```
   query_cdo_info(target_cdo)
   ```
   - Verify CDO exists
   - Check if it has Changes CDO (field will be added there too)

2. **Research Existing Fields**
   ```
   get_cdo_fields(target_cdo, include_inherited=true)
   ```
   - Avoid duplicate names
   - Follow existing naming patterns

3. **Build Field Definition**
   ```json
   {
     "name": "TI_FieldName",
     "datatype": "String|Integer|Boolean|Object|Decimal|Timestamp",
     "object_type": "CDOName",      // Required if datatype is Object
     "description": "Field description",
     "label_text": "Display Label",
     "is_list": false,
     "sel_val_mode": 0,             // 0=None, 1=Static, 2=Query, 3=CLF
     "cve": "Container.Product"     // Current Value Expression (optional)
   }
   ```

4. **Present Plan and WAIT FOR CONFIRMATION**

5. **After Approval**
   ```
   add_fields_to_designer(target_cdo, fields_json)
   ```

6. **Poll and Report**

---

## Method Creation (`/opcenter-create method`)

### Workflow

1. **Identify Target CDO**
   ```
   get_cdo(target_cdo)
   ```

2. **Check Existing Methods**
   ```
   get_cdo_methods(target_cdo, include_inherited=true)
   ```
   - Avoid duplicate method names
   - Understand event patterns

3. **Write CLF Code**
   - Follow CLF code template
   - Use proper parameter format: `ParamName: "value"`
   - All parameter values must be quoted

4. **MANDATORY: Validate CLF**
   ```
   validate_clf(clf_code)
   ```
   - Fix ALL errors before proceeding
   - Review warnings

5. **Choose Event Type**
   - `UserDefinedCDOMethod` - Called directly (default)
   - `AfterInitialize` - After CDO initialization
   - `BeforeValidate` / `AfterValidate` - During validation
   - `BeforeExecute` / `AfterExecute` - During execution
   - `AfterCommit` - After transaction commit

6. **Present Plan and WAIT FOR CONFIRMATION**

7. **After Approval**
   ```
   add_method_to_cdo(target_cdo, method_name, clf_code, event_type, description)
   ```

8. **Poll and Report**

---

## CLF Creation (`/opcenter-create clf`)

### Workflow

1. **Research Phase**
   - Get target CDO fields: `get_cdo_fields(cdo, include_inherited=true)`
   - Find similar CLFs: `search_clfs(pattern)`
   - Get example CLF code: `get_clf(similar_clf_name)`
   - Verify function syntax: `get_functions(func_names)`

2. **Write CLF Code**
   ```
   CLF TI_[CDO]_[Action]()
   {
       // Initialize variables
       setfieldex(From: "value", To: "CLF::Variable");

       // Business logic
       if(Condition: "expression");
       {
           // Actions
       }

       // Call other methods if needed
       call(CDO: "", Event: "MethodName", Name1: "Param", Value1: "CLF::Value", ...);
   }
   ```

3. **MANDATORY: Validate**
   ```
   validate_clf(clf_code)  // Send ONLY the code body, not the CLF wrapper
   ```
   - Must pass with 0 errors
   - Review and document any warnings

4. **Present to User**
   ```
   ## CLF: TI_[Name]

   ### Code (Validated: PASS)
   [code]

   ### Variables Used
   | Variable | Type | Purpose |

   ### Functions Used
   | Function | Purpose |

   Generate XML and add to Designer? (Yes/No)
   ```

5. **WAIT FOR USER CONFIRMATION**

6. **After Approval**
   ```
   add_clfs_to_designer(clfs_json)
   ```

7. **Poll and Report**

---

## CRITICAL RULES

1. **NEVER generate XML without explicit user approval**
2. **ALWAYS validate CLF code before showing to user**
3. **ALWAYS use TI_ prefix for custom entities**
4. **ALWAYS research existing patterns before creating**
5. **ALWAYS remind user to verify in Designer after import**
