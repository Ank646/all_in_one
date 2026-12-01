---
name: opcenter-analyze
description: Analyze impact of changes, trace execution flow, or find similar implementations. Use before making modifications.
---

# Opcenter Analyze Skill

Analysis commands for understanding dependencies and impact.

## Usage
```
/opcenter-analyze <type> <target>
```

## Types: impact, trace, similar

---

## Impact Analysis (`/opcenter-analyze impact`)

Analyze the impact of changing a field or CDO.

### For Field Impact: `/opcenter-analyze impact CDO.FieldName`

1. **Find All References**
   ```
   find_field_references(cdo_name, field_name)
   ```

2. **Present Report**
   ```
   ## Impact Analysis: [CDO].[Field]

   ### Risk Level: [LOW/MEDIUM/HIGH/CRITICAL]

   ### CLFs Affected ([X] total)
   | CLF | Function Using Field |
   |-----|---------------------|

   ### Queries Affected ([Y] total)
   | Query | Usage Context |
   |-------|---------------|

   ### Recommendations
   - [List of things to update if field changes]
   ```

### For CDO Impact: `/opcenter-analyze impact CDOName`

1. **Find All References**
   ```
   find_cdo_references(cdo_name)
   get_cdo_hierarchy(cdo_name)
   ```

2. **Present Report**
   ```
   ## Impact Analysis: [CDO]

   ### Risk Level: [LOW/MEDIUM/HIGH/CRITICAL]

   ### Child CDOs ([X] total)
   - [List of CDOs that extend this one]

   ### Fields of This Type ([Y] total)
   - [List of CDO.Field that reference this CDO type]

   ### Event Mappings ([Z] total)
   | Method | CLF | Event |
   |--------|-----|-------|

   ### Function Parameters Using This CDO
   - [List of Function(Parameter)]

   ### Recommendations
   - [Impact of changes to this CDO]
   ```

### Risk Level Criteria
- **LOW**: < 5 references, no critical CLFs
- **MEDIUM**: 5-15 references, some business logic CLFs
- **HIGH**: 15-30 references, core business CLFs affected
- **CRITICAL**: > 30 references, or affects Execute/Validate events

---

## Execution Tracing (`/opcenter-analyze trace`)

Trace the execution flow of a method.

### Usage: `/opcenter-analyze trace CDO.MethodName`

1. **Get Execution Flow**
   ```
   get_clf_execution_flow(cdo_name, method_name, max_depth=3)
   ```

2. **Present Flow Diagram**
   ```
   ## Execution Flow: [CDO].[Method]

   ### Entry Point
   - Event: [event type]
   - CLF: [clf name]

   ### Call Tree
   [CDO].[Method] (Execute)
   +-- [CLF_Name]
       +-- [Called_Method_1]
       |   +-- [Sub_CLF]
       +-- [Called_Method_2]

   ### CLFs in Flow
   | Order | CLF | Description |
   |-------|-----|-------------|
   | 1     | ... | ...         |

   ### Notes
   - [Any cycles detected]
   - [Truncated branches if max_depth reached]
   ```

---

## Similarity Analysis (`/opcenter-analyze similar`)

Find CLFs similar to a given CLF.

### Usage: `/opcenter-analyze similar CLFName`

1. **Find Similar CLFs**
   ```
   find_similar_clfs(clf_name)
   ```

2. **Get Original CLF**
   ```
   get_clf(clf_name)
   ```

3. **Get Top Similar CLFs**
   ```
   get_clf(similar_clf_1)
   get_clf(similar_clf_2)
   get_clf(similar_clf_3)
   ```

4. **Present Comparison**
   ```
   ## Similarity Analysis: [CLF]

   ### Functions Used by [CLF]
   - [list of functions]

   ### Similar by Shared Functions
   | CLF | Shared Functions | Total Functions |
   |-----|------------------|-----------------|

   ### Similar by Same CDO
   - [CLFs attached to same CDO]

   ### Code Comparison

   **Original: [CLF]**
   [code snippet]

   **Similar: [Similar_CLF_1]** (X shared functions)
   [code snippet]

   ### Patterns Identified
   - [Common patterns between similar CLFs]
   - [Recommended approach for new implementations]
   ```

---

## Quick Reference

| Command | Purpose |
|---------|---------|
| `/opcenter-analyze impact Container.Status` | What uses this field? |
| `/opcenter-analyze impact MoveIn` | What depends on this CDO? |
| `/opcenter-analyze trace MoveIn.Execute` | What CLFs run when this executes? |
| `/opcenter-analyze similar MoveIn_Execute` | Find CLFs like this one |
