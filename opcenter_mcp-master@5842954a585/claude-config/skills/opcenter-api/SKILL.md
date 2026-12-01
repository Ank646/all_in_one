---
name: opcenter-api
description: Test and execute Opcenter APIs. List available APIs, build requests, execute calls, and learn from successful patterns.
---

# Opcenter API Skill

Test and execute Opcenter API calls directly.

## Usage
```
/opcenter-api <action> [options]
```

## Actions: list, info, build, run, learn

---

## List Available APIs (`/opcenter-api list`)

Show all available Opcenter APIs with their scenarios.

### Usage
```
/opcenter-api list [filter]
```

### Workflow

1. **List APIs**
   ```
   list_opcenter_apis(filter=pattern)
   ```

2. **Present Results**
   ```
   ## Available Opcenter APIs

   ### Total: [X] APIs

   | API Name | Description | Scenarios | Source |
   |----------|-------------|-----------|--------|
   | TI_RackIn | Rack in carrier(s) to a rack | single_carrier, multi_carrier | api_examples |
   | WIPMain | Track In/Out, Move Out | track_in, track_out, move_out | learned |

   ### Quick Actions
   - `/opcenter-api info <name>` - Get detailed API info
   - `/opcenter-api run <name>` - Execute an API call
   ```

---

## Get API Info (`/opcenter-api info`)

Get detailed information about a specific API and its scenarios.

### Usage
```
/opcenter-api info <api_name>
```

### Workflow

1. **Get API Details**
   ```
   get_opcenter_api_info(api_name)
   ```

2. **Present Info**
   ```
   ## API: [Name]

   **Description**: [description]
   **Endpoint**: /api/[Name]
   **Method**: POST

   ---

   ### Scenario: single_carrier
   **Description**: Rack in one carrier with container

   #### Parameters
   | Name | Path | Type | Required | Description |
   |------|------|------|----------|-------------|
   | container_name | Container.Name | string | Yes | Container/Lot name |
   | rack_name | Rack.Name | string | Yes | Target rack name |
   | carrier_name | TI_Carriers[0].Name | string | Yes | Carrier to rack in |

   #### Example Input
   ```json
   {
     "container_name": "LOT001",
     "rack_name": "R1",
     "carrier_name": "CST001"
   }
   ```

   #### Example Output (JSON sent to API)
   ```json
   {
     "Container": {"Name": "LOT001"},
     "Rack": {"Name": "R1"},
     "TI_Carriers": [{"Name": "CST001"}]
   }
   ```

   ---

   ### Scenario: multi_carrier
   [similar format]

   ---

   ### Quick Actions
   - `/opcenter-api build <name> <params>` - Preview request JSON
   - `/opcenter-api run <name> <params>` - Execute the API
   ```

---

## Build Request (`/opcenter-api build`)

Build and preview the JSON request without executing.

### Usage
```
/opcenter-api build <api_name> <params_json>
```

### Example
```
/opcenter-api build TI_RackIn {"container_name": "LOT001", "rack_name": "R1", "carrier_name": "CST001"}
```

### Workflow

1. **Build Request**
   ```
   build_opcenter_api_request(api_name, params_json)
   ```

2. **Present Preview**
   ```
   ## Request Preview: [API Name]

   ### Scenario Matched: single_carrier

   ### Parameters Provided
   | Parameter | Value |
   |-----------|-------|
   | container_name | LOT001 |
   | rack_name | R1 |
   | carrier_name | CST001 |

   ### Generated JSON
   ```json
   {
     "Container": {
       "Name": "LOT001"
     },
     "Rack": {
       "Name": "R1"
     },
     "TI_Carriers": [
       {
         "Name": "CST001"
       }
     ]
   }
   ```

   ### Warnings
   - [Any extra parameters not used]
   - [Any optional parameters not provided]

   ### Ready to Execute?
   - `/opcenter-api run TI_RackIn <same_params>` - Execute this request
   ```

---

## Execute API (`/opcenter-api run`)

Execute an API call against Opcenter.

### Usage
```
/opcenter-api run <api_name> <params_json> [--server <server_name>] [--dry-run]
```

### Examples
```
/opcenter-api run TI_RackIn {"container_name": "LOT001", "rack_name": "R1", "carrier_name": "CST001"}
/opcenter-api run TI_RackIn {"container_name": "LOT001", "rack_name": "R1"} --server dev
/opcenter-api run TI_RackIn {"container_name": "LOT001"} --dry-run
```

### Workflow

1. **Execute API**
   ```
   execute_opcenter_api(api_name, params_json, server=server, dry_run=dry_run)
   ```

2. **Present Result**

   **On Success:**
   ```
   ## API Execution: [API Name]

   ### Status: SUCCESS

   ### Request Sent
   ```json
   [request JSON]
   ```

   ### Response
   ```json
   [response JSON]
   ```

   ### Completion Message
   [success message from Opcenter]

   ### Learned
   This successful call pattern has been saved for future use.
   ```

   **On Failure:**
   ```
   ## API Execution: [API Name]

   ### Status: FAILED

   ### Request Sent
   ```json
   [request JSON]
   ```

   ### Error
   - **Message**: [error message]
   - **Code**: [error code]

   ### Troubleshooting
   - Check that all required entities exist (Container, Rack, Carrier)
   - Verify the parameter values are correct
   - Use `/opcenter-debug analyze <log>` if you have a transaction log
   ```

---

## Learn from Success (`/opcenter-api learn`)

View statistics about learned API patterns.

### Usage
```
/opcenter-api learn
```

### Workflow

1. **Get Stats**
   ```
   get_opcenter_api_stats()
   ```

2. **Present Info**
   ```
   ## Learned API Patterns

   ### Statistics
   | Metric | Value |
   |--------|-------|
   | Total APIs with learned patterns | 4 |
   | Total scenarios learned | 7 |
   | Total successful calls tracked | 10 |

   ### How Learning Works
   1. When you successfully execute an API call, the pattern is automatically saved
   2. Future calls can match against learned patterns
   3. Learned patterns show up with source: "learned" in API listings

   ### Benefits
   - More reliable parameter mapping
   - Real-world tested scenarios
   - Grows with usage
   ```

---

## Advanced: Raw JSON Execution

For cases where templates don't fit, you can send raw JSON directly.

### Usage
```
execute_opcenter_api(api_name, raw_json=<full_json>)
```

### Example
```
/opcenter-api run TI_RackIn --raw {"Container":{"Name":"LOT001"},"Rack":{"Name":"R1"},"TI_Carriers":[{"Name":"CST001"}]}
```

---

## Tips

1. **Start with list**: See what APIs are available
2. **Use info**: Understand the parameters before calling
3. **Build first**: Preview the JSON to catch issues
4. **Check dry-run**: Use `--dry-run` to validate without executing
5. **Learning improves over time**: Successful calls teach the system

---

## Common API Patterns

### Container Transactions
```
TI_RackIn, TI_RackOut, Hold, Release, WIPMain
- Usually need: Container.Name
- Often need: Additional entity references
```

### Lot Operations
```
LotStart, SplitLot, CombineLots, TerminateLot
- Need: Lot/Container identification
- Often need: Quantity, reason codes
```

### Data Collection
```
WIPData, LotBinsInProcess
- Need: Container reference
- Need: Data point values
```

---

## Server Configuration

The API execution uses server configuration from settings. Default server is typically "dev".


