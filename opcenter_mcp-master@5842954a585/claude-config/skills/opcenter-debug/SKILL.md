---
name: opcenter-debug
description: Debug Opcenter transactions by analyzing transaction logs. Trace CLF execution, find errors, compare executions.
---

# Opcenter Debug Skill

Debug failed transactions and trace execution flow using transaction logs.

## Usage
```
/opcenter-debug <action> <log_path> [options]
```

## Actions: analyze, trace, search, compare

---

## Analyze Transaction (`/opcenter-debug analyze`)

Get a complete analysis of a transaction log.

### Usage
```
/opcenter-debug analyze C:\path\to\transaction.log
```

### Workflow

1. **Analyze the Log**
   ```
   analyze_transaction_log(file_path, include_request=true, include_response=true)
   ```

2. **Present Analysis**
   ```
   ## Transaction Analysis: [filename]

   ### Summary
   | Property | Value |
   |----------|-------|
   | Service | [service name] |
   | User | [username] |
   | Status | SUCCESS / FAILED |
   | Duration | [X] ms |
   | Start Time | [timestamp] |
   | End Time | [timestamp] |

   ### Input Data
   | Field | Value |
   |-------|-------|
   | Container | LOT001 |
   | ... | ... |

   ### Result
   - **Success**: [completion message]
   - **OR Error**: [error message]

   ### Error Details (if failed)
   | Line | Type | Message |
   |------|------|---------|
   | 130 | csiXMLException | "Lot not found" |

   ### Exception Info
   - **Failure Context**: [where it failed]
   - **Error Code**: [code]
   - **Error Source**: [file/line in C++ code]

   ### Entities Involved
   - **CDOs**: [list of CDOs used]
   - **CLFs**: [list of CLFs executed]

   ### Next Steps
   - `/opcenter-debug trace <log> <clf_name>` - Trace specific CLF
   - `/opcenter-debug search <log> throw` - Find all errors
   ```

---

## Trace CLF Execution (`/opcenter-debug trace`)

Trace a specific CLF's execution within a transaction.

### Usage
```
/opcenter-debug trace C:\path\to\transaction.log <CLF_name>
```

### Workflow

1. **Search for CLF**
   ```
   search_transaction_log(file_path, clf_name=clf_name, include_nested=true)
   ```

2. **Present Trace**
   ```
   ## CLF Trace: [CLF_name]

   ### Execution Summary
   - **Times Called**: [X]
   - **Line Range**: [start] - [end]

   ### Call Chain (how we got here)
   ```
   Service: TI_RackIn
   +-- Initialize
       +-- TI_RackIn_AfterInitialize
           +-- [CLF_name]  <-- HERE
   ```

   ### Function Calls Within CLF
   | Line | Function | Parameters | Values |
   |------|----------|------------|--------|
   | 45 | setfieldex | From, To | "value", "Target.Field" |
   | 48 | if | Condition | "Status == 'Active'" |
   | 52 | call | Event | "ProcessItem" |

   ### Variables Set
   | Variable | Value | Line |
   |----------|-------|------|
   | CLF::Status | "Active" | 45 |

   ### Notes
   - [Any errors within this CLF]
   - [Nested calls made]
   ```

---

## Search Transaction Log (`/opcenter-debug search`)

Search for specific patterns in a transaction log.

### Usage
```
/opcenter-debug search C:\path\to\transaction.log <pattern>
```

### Common Searches

| Pattern | Purpose |
|---------|---------|
| `throw` | Find all errors/exceptions |
| `setfieldex` | Find all field assignments |
| `ExecuteService` | Find service calls |
| `call` | Find method calls |
| `CLF::VariableName` | Find usage of specific variable |

### Workflow

1. **Search by Function**
   ```
   search_transaction_log(file_path, function_name="throw")
   ```

2. **Search by Value**
   ```
   search_transaction_log(file_path, value_pattern="LOT001")
   ```

3. **Present Results**
   ```
   ## Search Results: [pattern]

   ### Matches Found ([X] total)
   | Line | CLF | Function | Context |
   |------|-----|----------|---------|
   | 130 | TI_RackIn_Validate | throw | "Lot not found" |

   ### Details
   **Line 130** in `TI_RackIn_Validate`:
   ```
   throw(ErrorMsg: "Lot \"TLAK01\" not found")
   ```
   ```

---

## Compare Transactions (`/opcenter-debug compare`)

Compare two transaction logs to understand differences.

### Usage
```
/opcenter-debug compare C:\path\to\success.log C:\path\to\failure.log
```

### Workflow

1. **Compare Logs**
   ```
   compare_transaction_logs(log_path_1, log_path_2)
   ```

2. **Present Comparison**
   ```
   ## Transaction Comparison

   ### Log 1: [filename1]
   - **Status**: SUCCESS
   - **Duration**: 45ms
   - **CDOs Used**: 5
   - **CLFs Executed**: 12

   ### Log 2: [filename2]
   - **Status**: FAILED
   - **Duration**: 10ms
   - **CDOs Used**: 2
   - **CLFs Executed**: 4
   - **Error**: "Lot not found"

   ### Differences

   #### CDOs Only in Log 1
   - Container
   - ContainerHistory
   - Product

   #### CDOs Only in Log 2
   (none)

   #### CLFs Only in Log 1
   - TI_RackIn_Execute
   - TI_RackIn_AfterCommit

   #### CLFs Only in Log 2
   (none)

   ### Divergence Point
   - **Line**: 45
   - **CLF**: TI_RackIn_Validate
   - **Reason**: Log 2 threw exception, Log 1 continued

   ### Analysis
   Log 2 failed during validation because [explanation].
   Log 1 succeeded because [explanation].
   ```

---

## Tips

1. **Start with analyze**: Get the big picture first
2. **Trace errors**: If analyze shows an error, trace the CLF that threw it
3. **Compare success/failure**: When debugging, compare a working transaction with a failing one
4. **Search for patterns**: Use search to find all occurrences of specific functions or values
5. **Check nested calls**: Use `include_nested=true` to see CLFs called by other CLFs

---

## Common Debug Scenarios

### Scenario 1: Transaction Failed with Error
```
1. /opcenter-debug analyze <failed_log>
2. Note the error message and CLF
3. /opcenter-debug trace <failed_log> <error_clf>
4. Examine the function calls leading to the error
```

### Scenario 2: Works Sometimes, Fails Sometimes
```
1. /opcenter-debug compare <success_log> <failure_log>
2. Find the divergence point
3. /opcenter-debug trace <failure_log> <divergence_clf>
4. Compare input data between logs
```

### Scenario 3: Unexpected Behavior
```
1. /opcenter-debug analyze <log>
2. /opcenter-debug search <log> setfieldex
3. Check if field values are being set correctly
4. /opcenter-debug trace <log> <suspect_clf>
```
