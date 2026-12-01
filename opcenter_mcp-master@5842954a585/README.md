# Opcenter MCP Server for Claude Code

A comprehensive MCP (Model Context Protocol) server that enables Claude Code to explore, analyze, and develop with the Siemens Opcenter MES codebase. Provides 35+ tools for navigating 6,000+ CDOs, 6,600+ CLFs, and 55,000+ fields.

## Table of Contents

- [Features](#features)
- [Quick Start](#quick-start)
- [Setup Instructions](#setup-instructions)
- [Available Tools](#available-tools)
- [Usage Examples](#usage-examples)
- [Configuration](#configuration)
- [Project Structure](#project-structure)
- [Troubleshooting](#troubleshooting)

---

## Features

- **Codebase Exploration**: Navigate CDOs (Configurable Data Objects), CLFs (Configurable Logic Flows), and their relationships
- **Impact Analysis**: Find all references to fields, CDOs, and CLFs across the codebase
- **CLF Authoring**: Write, validate, and export CLFs with syntax checking
- **Database Schema**: Explore table structures, columns, and CDO-to-table mappings
- **Query Analysis**: Search and analyze named queries with SQL
- **Async Job Support**: Long-running operations with progress tracking

### Codebase Statistics

| Entity | Count | Description |
|--------|-------|-------------|
| CDOs | 6,049 | Class/object definitions |
| Fields | 55,438 | Properties on classes |
| CLFs | 6,652 | Logic methods |
| Functions | 7,050 | Available APIs |
| DB Tables | 1,885 | Database tables |
| Queries | 2,373 | Named SQL queries |

---

## Quick Start

```bash
# 1. Clone/download the project
cd opcenter_mcp

# 2. Create virtual environment
python -m venv venv

# 3. Activate virtual environment
# Windows:
venv\Scripts\activate
# Linux/Mac:
source venv/bin/activate

# 4. Install dependencies
pip install -r requirements.txt

# 5. Configure Claude Code (see Setup Instructions below)
```

---

## Setup Instructions

### Prerequisites

- Python 3.10 or higher
- Claude Code CLI installed
- The `InSiteSemi.sqlite` database file

### Step 1: Install Dependencies

```bash
# Create and activate virtual environment
python -m venv venv
venv\Scripts\activate  # Windows
source venv/bin/activate  # Linux/Mac

# Install required packages
pip install -r requirements.txt
```

### Step 2: Verify Database

Ensure the SQLite database exists at:
```
data/database/InSiteSemi.sqlite
```

### Step 3: Configure Claude Code

Add the MCP server to your Claude Code configuration. The configuration file location depends on your platform:

**Location:**
- **Windows**: `%APPDATA%\Claude\claude_desktop_config.json`
- **macOS**: `~/Library/Application Support/Claude/claude_desktop_config.json`
- **Linux**: `~/.config/claude/claude_desktop_config.json`

**For Claude Code CLI**, add to your `~/.claude/settings.json` or project's `.claude/settings.json`:

```json
{
  "mcpServers": {
    "opcenter-codebase": {
      "command": "/full/path/to/opcenter_mcp/venv/Scripts/python.exe",
      "args": ["-m", "opcenter_mcp.server"],
      "cwd": "/full/path/to/opcenter_mcp",
      "env": {
        "PYTHONPATH": "src"
      }
    }
  }
}
```

**Windows Example:**
```json
{
  "mcpServers": {
    "opcenter-codebase": {
      "command": "C:\\Projects\\opcenter_mcp\\venv\\Scripts\\python.exe",
      "args": ["-m", "opcenter_mcp.server"],
      "cwd": "C:\\Projects\\opcenter_mcp",
      "env": {
        "PYTHONPATH": "src"
      }
    }
  }
}
```

**Linux/Mac Example:**
```json
{
  "mcpServers": {
    "opcenter-codebase": {
      "command": "/home/user/opcenter_mcp/venv/bin/python",
      "args": ["-m", "opcenter_mcp.server"],
      "cwd": "/home/user/opcenter_mcp",
      "env": {
        "PYTHONPATH": "src"
      }
    }
  }
}
```

### Step 4: Restart Claude Code

After updating the configuration, restart Claude Code to load the MCP server.

### Step 5: Verify Installation

In Claude Code, you should now have access to the opcenter-codebase tools. Try:

```
Ask Claude: "Get statistics for the Opcenter codebase"
```

---

## Available Tools

### CDO Tools (Class Definitions)

| Tool | Description |
|------|-------------|
| `get_cdo` | Get a CDO definition by name |
| `search_cdos` | Search CDOs by name/description pattern |
| `get_cdo_hierarchy` | Get inheritance hierarchy (ancestors + children) |
| `get_cdo_fields` | Get all fields of a CDO (with optional inherited fields) |
| `get_cdo_methods` | Get all methods attached to a CDO via events |
| `get_cdos_by_table` | Find CDOs that map to a specific database table |
| `get_abstract_cdos` | List all abstract CDOs (base definitions) |
| `get_root_cdos` | List root CDOs (no parent) |
| `get_cdo_inheritance_tree` | Build CDO inheritance tree from a root |

### CLF Tools (Logic Methods)

| Tool | Description |
|------|-------------|
| `get_clf` | Get CLF definition with pseudo-code |
| `search_clfs` | Search CLFs by name/type/description |
| `get_cdo_method` | Get a specific method on a CDO with CLF code |
| `get_event_clfs` | Get CLFs attached to a specific event on a CDO |
| `get_event_handlers` | Find CLFs that handle a specific event |

### Function Tools

| Tool | Description |
|------|-------------|
| `get_functions` | Get function definition(s) by name (comma-separated) |
| `search_functions` | Search functions by name/type/description |
| `get_function_usage` | Find CLFs that use specific function(s) |
| `get_function_types` | List all available function types |

### Database Schema Tools

| Tool | Description |
|------|-------------|
| `get_table_schema` | Get table definition with columns and indexes |
| `search_tables` | Search tables by name/description |
| `get_cdo_to_table_mapping` | Get database mapping for a CDO |
| `get_field_to_column_mapping` | Get column mapping for a CDO field |
| `get_table_types` | List all database table types |
| `get_table_categories` | List all table categories |
| `get_tables_by_category` | Get tables in a specific category |

### Query Tools

| Tool | Description |
|------|-------------|
| `get_query` | Get query definition with SQL and parameters |
| `search_queries` | Search queries by name/type/description |
| `get_queries_by_table` | Find queries that reference a specific table |

### Analysis Tools (Impact Analysis)

| Tool | Description |
|------|-------------|
| `find_field_references` | Find all usages of a CDO field |
| `find_cdo_references` | Find all references to a CDO |
| `find_clf_triggers` | Find what triggers/invokes a CLF |
| `get_clf_execution_flow` | Trace the execution flow of a method |
| `find_similar_clfs` | Find CLFs similar to a given CLF |

### Search Tools

| Tool | Description |
|------|-------------|
| `global_search` | Search across all entity types |
| `get_statistics` | Get overall codebase statistics |
| `list_enums` | List values from a lookup/enum table |
| `list_available_enums` | List all available enum tables |

### CLF Authoring Tools

| Tool | Description |
|------|-------------|
| `validate_clf` | Validate CLF code syntax |
| `add_clf_to_designer` | Generate Designer-importable XML (async) |
| `add_clfs_to_designer` | Batch generate XML for multiple CLFs |

### Job Management Tools (Async Operations)

| Tool | Description |
|------|-------------|
| `get_job_status` | Check progress of a long-running job |
| `get_job_result` | Retrieve result of a completed job |
| `list_jobs` | List all async jobs |
| `cancel_job` | Cancel a running job |
| `cleanup_old_jobs` | Remove jobs older than 24 hours |

---

## Usage Examples

### Exploring CDOs

```
"Get the fields for the Container CDO including inherited fields"
→ Uses: get_cdo_fields(name: "Container", include_inherited: true)

"What CDOs are related to MoveIn?"
→ Uses: search_cdos(pattern: "%MoveIn%")

"Show me the inheritance hierarchy for Container"
→ Uses: get_cdo_hierarchy(name: "Container")
```

### Analyzing CLFs

```
"Get the code for MoveIn_Execute CLF"
→ Uses: get_clf(clf_name: "MoveIn_Execute")

"What methods are attached to the MoveIn CDO?"
→ Uses: get_cdo_methods(name: "MoveIn")

"Find all CLFs that use the setfieldex function"
→ Uses: get_function_usage(names: "setfieldex")
```

### Impact Analysis

```
"Where is the Container.Status field used?"
→ Uses: find_field_references(cdo_name: "Container", field_name: "Status")

"What triggers the MoveIn_Execute CLF?"
→ Uses: find_clf_triggers(clf_name: "MoveIn_Execute")
```

### Writing CLFs

```
"Validate this CLF code:
setfieldex(From: \"value\", To: \"CLF::MyVar\");
if(Condition: \"CLF::MyVar == test\");
{
    call(CDO: \"\", Event: \"MyMethod\", Name1: \"\", Value1: \"\", Name2: \"\", Value2: \"\", Name3: \"\", Value3: \"\", Name4: \"\", Value4: \"\", Name5: \"\", Value5: \"\");
}"
→ Uses: validate_clf(clf_code: "...")
```

### Database Exploration

```
"What is the schema for the Container table?"
→ Uses: get_table_schema(table_name: "Container")

"How does the Container CDO map to database tables?"
→ Uses: get_cdo_to_table_mapping(class_name: "Container")
```

---

## Configuration

### Settings File

The server uses `config/settings.json` for configuration:

```json
{
  "database": {
    "path": "data/database/InSiteSemi.sqlite"
  },
  "output": {
    "path": "output"
  },
  "jobs": {
    "path": "data/jobs/async_jobs.json"
  }
}
```

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `PYTHONPATH` | Must include `src` directory | `src` |

---

## Project Structure

```
opcenter_mcp/
├── src/opcenter_mcp/           # Main Python package
│   ├── server.py               # MCP server & tool definitions
│   ├── core/
│   │   └── db.py               # SQLite database layer
│   ├── tools/                  # Tool implementations
│   │   ├── classes.py          # CDO tools
│   │   ├── methods.py          # CLF tools
│   │   ├── functions.py        # Function tools
│   │   ├── database.py         # Database schema tools
│   │   ├── queries.py          # Query tools
│   │   ├── analysis.py         # Impact analysis tools
│   │   └── search.py           # Search & statistics tools
│   ├── authoring/              # CLF authoring
│   │   ├── validator.py        # Syntax validator
│   │   ├── xml_generator.py    # Designer XML generator
│   │   └── functions_list.py   # Function definitions
│   └── jobs/
│       └── async_jobs.py       # Async job management
├── data/
│   ├── database/
│   │   └── InSiteSemi.sqlite   # Opcenter metadata database
│   └── jobs/
│       └── async_jobs.json     # Job tracking
├── config/
│   └── settings.json           # Application settings
├── output/                     # Generated XML files
├── tests/                      # Test suite
├── requirements.txt            # Python dependencies
├── pyproject.toml              # Package configuration
├── run_server.py               # Convenience run script
├── CLAUDE.md                   # Development guidelines
└── README.md                   # This file
```

---

## Troubleshooting

### Server Not Starting

**Issue**: Claude Code doesn't recognize the MCP server

**Solutions**:
1. Verify the Python path in the config is correct and points to the venv
2. Ensure `PYTHONPATH` includes `src`
3. Check that the virtual environment has all dependencies installed
4. Restart Claude Code after configuration changes

### Database Not Found

**Issue**: Error about missing database file

**Solutions**:
1. Verify `InSiteSemi.sqlite` exists in `data/database/`
2. Check the path in `config/settings.json`
3. Ensure the file is not locked by another process

### Tool Not Found

**Issue**: Claude Code can't find opcenter-codebase tools

**Solutions**:
1. Verify the MCP server name in config matches `opcenter-codebase`
2. Check Claude Code logs for connection errors
3. Try running the server manually: `python run_server.py`

### CLF Validation Errors

**Issue**: CLF code fails validation

**Common Fixes**:
1. Ensure all parameters use the format: `ParameterName: "value"`
2. Add semicolons after each function call
3. Use proper brace matching for control structures
4. Check function names and required parameters using `get_functions`

### Testing the Server Manually

```bash
# Activate virtual environment
venv\Scripts\activate  # Windows
source venv/bin/activate  # Linux/Mac

# Run the server directly
python run_server.py

# Or as a module
python -m opcenter_mcp.server
```

---

## Development Guidelines

See [CLAUDE.md](CLAUDE.md) for detailed development guidelines including:

- Naming conventions (TI_ prefix for custom objects)
- CLF development workflow
- Required documentation for new CLFs
- Validation requirements

---

## Key Concepts

### CDO (Configurable Data Object)
Business objects representing entities like Container, Employee, Factory. Support inheritance and map to database tables.

### CLF (Configurable Logic Flow)
Business logic blocks attached to CDOs via events. Triggered by events like Initialize, Validate, Execute.

### Events
System triggers that invoke CLFs:
- `Initialize` - Object creation
- `Validate` - Before execution
- `BeforeExecute` - Pre-processing
- `Execute` - Main logic
- `AfterCommit` - Post-commit actions

### Function
Building blocks called within CLFs. Include operations like `setfieldex`, `if`, `foreach`, `call`, etc.

---

## License

Internal use only - Texas Instruments

---

## Support

For issues or questions:
1. Check the troubleshooting section above
2. Review CLAUDE.md for development guidelines
3. Contact the Opcenter AI development team
