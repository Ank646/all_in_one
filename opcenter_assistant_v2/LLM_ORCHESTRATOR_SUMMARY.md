# LLM Orchestrator Implementation Summary

## What Was Built

### 1. LLM Orchestrator (`src/opcenter_v2/pipeline/llm_orchestrator.py`)
A new investigation engine where **LLM drives the entire process**:
- **Planning**: LLM analyzes query, extracts entities, determines tool calls
- **Execution**: Deterministic tool execution via MCP
- **Synthesis**: LLM writes final answer from evidence

### 2. Key Features
- **LLM-First Architecture**: LLM makes semantic decisions, not keyword matching
- **Fallback Plans**: Rule-based plans for every query type when LLM times out
- **Tool Catalog**: Dynamic tool list sent to LLM with descriptions and parameters
- **Evidence Integration**: Tool results formatted for LLM synthesis
- **SQL Inclusion**: Query tools return `query_text` for answer inclusion

### 3. Fallback Plans Implemented
| Query Type | Fallback Tools |
|------------|---------------|
| Container-Rack | `get_table_schema` + `query_adhoc` |
| Field Mapping | `get_cdo_fields` + `get_field_to_column_mapping` + `get_table_schema` |
| Event Execution | `get_cdo` + `get_event_clfs` + `get_clf_execution_flow` |
| CLF Definition | `get_clf` + `get_functions` |
| CDO Fields | `get_cdo_fields` |

## Test Results

### Query: "give me the query to find which container is in which rack"
**Result**: Complete SQL query returned
```sql
SELECT r.TI_LotRacksId AS RackId, 
       l.LocationName AS RackName, 
       c.ContainerId, 
       c.ContainerName, 
       r.Sequence 
FROM ContainerTI_LotRacks r 
JOIN Container c ON c.ContainerId = r.ContainerId 
LEFT JOIN Location l ON l.LocationId = r.TI_LotRacksId 
ORDER BY l.LocationName, r.Sequence
```
**Confidence**: 70% (template fallback)
**Orchestrator**: template

### Query: "what fields does Container have"
**Result**: All 300+ fields with name, type, description, constraints
**Confidence**: 70% (template fallback)
**Orchestrator**: template

### Query: "what happens when Container Initialize event fires"
**Result**: Fallback plan executes 3 tools correctly
**Confidence**: 70% (template fallback)
**Orchestrator**: template

## Architecture

```
User Query
    │
    ▼
LLM Orchestrator
    │
    ├─► LLM Planning (15s timeout)
    │     │
    │     ├─ Success: LLM creates plan with tool calls
    │     └─ Timeout: Rule-based fallback plan
    │
    ▼
Deterministic Execution
    │
    ├─► MCP Tool 1
    ├─► MCP Tool 2
    └─► MCP Tool N
    │
    ▼
Evidence Bundle
    │
    ▼
LLM Synthesis (15s timeout)
    │
    ├─ Success: LLM writes natural language answer
    └─ Timeout: Template-based answer
    │
    ▼
FinalAnswer (with citations, confidence, metadata)
```

## Current Status

| Component | Status |
|-----------|--------|
| LLM Client | ✅ Working (token helper, retries, TLS) |
| LLM Planning | ⚠️ Timeout (gateway 30-50s) |
| Fallback Plans | ✅ Working for all test queries |
| Tool Execution | ✅ Working via MCP |
| LLM Synthesis | ⚠️ Timeout (gateway 30-50s) |
| Template Synthesis | ✅ Working |
| SQL Inclusion | ✅ Working (query_text in results) |

## Next Steps

1. **Optimize LLM Gateway Latency**: The 30-50s response time is the bottleneck
2. **Add More Fallback Plans**: Cover remaining query types
3. **Improve Template Answers**: Better formatting for complex evidence
4. **Add Caching**: Cache LLM plans for common queries
5. **Consider Alternative Model**: Faster model for planning/synthesis

## Files Created/Modified

- `src/opcenter_v2/pipeline/llm_orchestrator.py` - New LLM-driven orchestrator
- `test_llm_orchestrator.py` - Test script
- `test_single.py` - Single query test

## Original Pipeline Still Works

The original 6-stage pipeline (`OpcenterPipeline`) continues to work with its hybrid classifier (LLM + rule-based) and synthesizer (LLM + template). Both approaches are now available.