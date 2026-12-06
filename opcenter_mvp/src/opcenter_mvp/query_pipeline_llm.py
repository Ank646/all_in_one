"""
OpCenter Query Pipeline - Flexible LLM-Driven Approach
No hardcoded field mappings or relationship patterns.
Dynamically discovers schema and builds queries from structured plans.
"""
import json
import logging
import re
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Set, Tuple
from enum import Enum

from opcenter_mvp.mcp_client import MCPClient, ToolResult
from opcenter_mvp.config import load_config
from opcenter_mvp.llm import call_llm

logger = logging.getLogger(__name__)


# ============================================================================
# DATA CLASSES
# ============================================================================

class QueryType(Enum):
    INQUIRY = "inquiry"
    HISTORY = "history"
    SELECTION_VALUES = "selection_values"
    TRANSACTION = "transaction"
    AGGREGATION = "aggregation"
    RECURSIVE = "recursive"
    CROSS_DOMAIN = "cross_domain"
    TI_SEMICONDUCTOR = "ti_semiconductor"
    MODELING = "modeling"


@dataclass
class QueryIntent:
    query_type: QueryType
    anchor_entity: str
    display_fields: List[str]
    filters: Dict[str, Any]
    parameters: Dict[str, Any]
    needs_current_status: bool = True
    needs_history: bool = False
    needs_hierarchy: bool = False
    is_for_ui_dropdown: bool = False


@dataclass
class TableInfo:
    name: str
    columns: List[Dict[str, Any]]
    primary_key: Optional[str] = None
    foreign_keys: List[Dict[str, Any]] = field(default_factory=list)
    status_column: Optional[str] = None


@dataclass
class Relationship:
    from_table: str
    from_column: str
    to_table: str
    to_column: str
    join_type: str
    is_required: bool
    reason: str = ""


@dataclass
class ExistingQuery:
    name: str
    description: str
    sql_texts: List[Dict[str, str]]
    parameters: List[Dict[str, Any]]


@dataclass
class QueryPlan:
    """Structured query plan - LLM output, validated before SQL generation."""
    anchor_table: str
    joins: List[Dict[str, Any]]
    projections: List[Dict[str, Any]]
    filters: List[Dict[str, Any]]
    parameters: List[Dict[str, Any]]
    order_by: List[str]
    dialect: str = "Generic"


@dataclass
class BuiltQuery:
    sql: str
    parameters: List[Dict[str, Any]]
    dialect: str = "Generic"
    anchor_table: str = ""
    join_graph: List[Relationship] = field(default_factory=list)
    validation_errors: List[str] = field(default_factory=list)
    warnings: List[str] = field(default_factory=list)


# ============================================================================
# HELPER FUNCTIONS
# ============================================================================

def _parse_json_response(data: Any) -> Any:
    """Parse MCP response which may be a JSON string."""
    if isinstance(data, str):
        try:
            return json.loads(data)
        except:
            return {}
    elif isinstance(data, (dict, list)):
        return data
    return {}


def _get_query_profile_config(config: Dict[str, Any]) -> Dict[str, Any]:
    """Get query profile settings for LLM calls."""
    profile = config.get("profiles", {}).get("query", {})
    return {
        "model": profile.get("model", "nvidia/Nemotron-3-Ultra"),
        "max_tokens": profile.get("max_tokens", 1024),
        "temperature": profile.get("temperature", 0.0),
        "timeout": profile.get("timeout", 60),
    }


# ============================================================================
# STEP 1: UNDERSTAND QUESTION (LLM)
# ============================================================================

def understand_question(question: str, mcp_client: MCPClient, config: Dict[str, Any]) -> QueryIntent:
    """
    Step 1: Use LLM to parse the question into structured intent.
    """
    profile = _get_query_profile_config(config)

    prompt = f"""You are an OpCenter query intent parser. Analyze the user's question and extract structured intent.

USER QUESTION: "{question}"

CONTEXT - Common OpCenter Entities:
- Containers/Lots: Container, MaterialContainer, ProductContainer
- Resources: ResourceDef, WorkCenter, Workstation, Equipment
- Specs: Spec, Workflow, WorkflowStep, Operation, Route
- Manufacturing: MfgOrder, Batch, Product, ProductFamily
- Quality: NonconformanceReport, QualityObject, Event
- Maintenance: MaintenanceReq, MaintenanceClass, ResourceStatus
- TI Semiconductor: TI_Rack, TI_Carrier, TI_LotRacks, Wafer
- History: HistoryMainline, HistoryDetail, IssueActualsHistory

Return ONLY valid JSON with EXACTLY these fields (no extra fields):
{{
  "query_type": "inquiry|history|selection_values|transaction|aggregation|recursive|cross_domain|ti_semiconductor|modeling",
  "anchor_entity": "Primary entity name (Container, Lot, Resource, Spec, etc.)",
  "display_fields": ["field1", "field2", ...] or [],
  "filters": {{"field": "value", ...}},
  "parameters": {{"param_name": "value", ...}},
  "needs_current_status": true/false,
  "needs_history": true/false,
  "needs_hierarchy": true/false,
  "is_for_ui_dropdown": true/false
}}

EXAMPLES:
- "list all racks and their containers" -> {{"query_type": "ti_semiconductor", "anchor_entity": "Container", "display_fields": ["ContainerId", "ContainerName", "TI_RackName"], "filters": {{}}, "parameters": {{}}, "needs_current_status": true, "needs_history": false, "needs_hierarchy": false, "is_for_ui_dropdown": false}}
- "get all container details for container ID ABC123" -> {{"query_type": "inquiry", "anchor_entity": "Container", "display_fields": "USE_ALL_STANDARD", "filters": {{"ContainerId": "ABC123"}}, "parameters": {{"ContainerId": "ABC123"}}, "needs_current_status": true, "needs_history": false, "needs_hierarchy": false, "is_for_ui_dropdown": false}}
- "show me containers at location F1" -> {{"query_type": "inquiry", "anchor_entity": "Container", "display_fields": "USE_ALL_STANDARD", "filters": {{"LocationName": "F1"}}, "parameters": {{}}, "needs_current_status": true, "needs_history": false, "needs_hierarchy": false, "is_for_ui_dropdown": false}}
- "get the status of container as per the container id" -> {{"query_type": "inquiry", "anchor_entity": "Container", "display_fields": ["ContainerId", "ContainerName", "Status"], "filters": {{"ContainerId": ""}}, "parameters": {{"ContainerId": ""}}, "needs_current_status": true, "needs_history": false, "needs_hierarchy": false, "is_for_ui_dropdown": false}}
- "container history for container ID ABC123" -> {{"query_type": "history", "anchor_entity": "Container", "display_fields": "USE_ALL_STANDARD", "filters": {{"ContainerId": "ABC123"}}, "parameters": {{"ContainerId": "ABC123"}}, "needs_current_status": true, "needs_history": true, "needs_hierarchy": false, "is_for_ui_dropdown": false}}
- "how many containers are there" -> {{"query_type": "aggregation", "anchor_entity": "Container", "display_fields": [], "filters": {{}}, "parameters": {{}}, "needs_current_status": false, "needs_history": false, "needs_hierarchy": false, "is_for_ui_dropdown": false}}

Guidelines for query_type:
- inquiry: "show me containers", "get container details", "list resources", "status of container"
- history: "container history", "timeline", "move history", "transaction history"
- selection_values: "dropdown", "selection list", "pick list", "values for"
- transaction: "validate before move", "check if can move", "pre-transaction"
- aggregation: "count", "how many", "total", "sum", "group by", "statistics"
- recursive: "hierarchy", "tree", "parent child", "ancestors", "BOM"
- ti_semiconductor: mentions rack, carrier, wafer, track in/out
- modeling: "how many CDOs", "list tables", "metadata questions"

Guidelines for display_fields:
- Extract EXACTLY what the user asks for:
  - "get status" -> ["ContainerId", "ContainerName", "Status"]
  - "container name and qty" -> ["ContainerId", "ContainerName", "Qty"]
  - "location of container" -> ["ContainerId", "ContainerName", "LocationName"]
  - "current step and operation" -> ["ContainerId", "ContainerName", "WorkflowStepName", "OperationName"]
  - "all details" / "full details" / "get all container details" -> USE_ALL_STANDARD
  - No specific fields mentioned -> USE_ALL_STANDARD

Standard Container fields available:
ContainerId, ContainerName, Status, Qty, LevelName, ProductName, ProductRevision,
MfgOrderName, OwnerName, ParentContainerName, PriorityCodeName, HoldReasonName,
StartReasonName, UOMName, BatchName, DueDate, OriginalStartDate, LastMoveDate,
ContainerComments, WorkflowStepName, SpecName, OperationName,
ResourceName, WorkstationName, CarrierName, FactoryName, LocationName

Guidelines for filters/parameters:
- "container ID ABC123" -> parameters: {{"ContainerId": "ABC123"}}, filters: {{"ContainerId": "ABC123"}}
- "at location F1" -> filters: {{"LocationName": "F1"}}
- "active containers" -> filters: {{"Status": "1"}}
- "for container" (no ID given) -> parameters: {{"ContainerId": ""}} (placeholder)
"""

    result = call_llm(
        messages=[
            {"role": "system", "content": "You are a query intent parser. Output ONLY a single valid JSON object. No markdown, no explanation, no text before or after."},
            {"role": "user", "content": prompt}
        ],
        model=profile["model"],
        max_tokens=profile["max_tokens"],
        temperature=profile["temperature"],
    )

    try:
        content = result.content.strip()
        if content.startswith("```"):
            content = content.split("```")[1]
            if content.startswith("json"):
                content = content[4:]
            content = content.strip()
        data = json.loads(content)

        return QueryIntent(
            query_type=QueryType(data.get("query_type", "inquiry")),
            anchor_entity=data.get("anchor_entity", "Container"),
            display_fields=data.get("display_fields", []),
            filters=data.get("filters", {}),
            parameters=data.get("parameters", {}),
            needs_current_status=data.get("needs_current_status", True),
            needs_history=data.get("needs_history", False),
            needs_hierarchy=data.get("needs_hierarchy", False),
            is_for_ui_dropdown=data.get("is_for_ui_dropdown", False),
        )
    except Exception as e:
        logger.warning(f"Failed to parse intent, using defaults: {e}")
        return QueryIntent(
            query_type=QueryType.INQUIRY,
            anchor_entity="Container",
            display_fields=[],
            filters={},
            parameters={},
        )


# ============================================================================
# STEP 2: DISCOVER ANCHOR TABLE (Dynamic)
# ============================================================================

def discover_anchor_table(anchor_entity: str, mcp_client: MCPClient) -> TableInfo:
    """
    Step 2: Search for tables matching the anchor entity, score candidates, pick best.
    """
    # Search for tables with case-insensitive patterns
    patterns = [
        anchor_entity,
        f"%{anchor_entity}%",
        f"{anchor_entity}%",
        f"%{anchor_entity}",
        anchor_entity.upper(),
        anchor_entity.lower(),
    ]

    all_tables = []
    seen = set()

    for pattern in patterns:
        result = mcp_client.call_tool("search_tables", {"pattern": pattern, "names_only": False})
        if not result.ok:
            continue

        tables_data = _parse_json_response(result.data)
        if isinstance(tables_data, list):
            for t in tables_data:
                name = t.get("name") if isinstance(t, dict) else str(t)
                if name and name not in seen:
                    seen.add(name)
                    all_tables.append(t if isinstance(t, dict) else {"name": str(name)})

    if not all_tables:
        raise ValueError(f"No tables found for entity: {anchor_entity}")

    # Score candidates: exact match > prefix > contains > case-insensitive
    def score_table(t: Dict) -> int:
        name = t.get("name", "")
        name_lower = name.lower()
        entity_lower = anchor_entity.lower()
        if name_lower == entity_lower:
            return 100
        if name_lower.startswith(entity_lower):
            return 80
        if name_lower.endswith(entity_lower):
            return 70
        if entity_lower in name_lower:
            return 60
        return 50

    best = max(all_tables, key=score_table)
    table_name = best.get("name", "")

    # Get schema with minimal columns to avoid truncation
    # First try with columns_full=false to get basic column info
    schema_result = mcp_client.call_tool("get_table_schema", {"table_name": table_name, "columns_full": False})
    if not schema_result.ok:
        raise ValueError(f"Failed to get schema for {table_name}: {schema_result.error}")

    schema_data = _parse_json_response(schema_result.data)
    columns = schema_data.get("columns", []) if isinstance(schema_data, dict) else []

    # If no columns returned (truncated), try with names_only
    if not columns:
        schema_result = mcp_client.call_tool("get_table_schema", {"table_name": table_name, "names_only": True})
        if schema_result.ok:
            schema_data = _parse_json_response(schema_result.data)
            columns = schema_data.get("columns", []) if isinstance(schema_data, dict) else []
            # Convert names to basic column dicts
            if isinstance(columns, list) and columns and isinstance(columns[0], str):
                columns = [{"name": c, "sql_type": "unknown", "is_primary_key": False, "usage": ""} for c in columns]

    # Extract primary key and foreign keys
    pk = None
    fks = []
    status_col = None

    for col in columns:
        if col.get("is_primary_key"):
            pk = col["name"]
        if col.get("usage") == "InstanceIdRef":
            fks.append({
                "column": col["name"],
                "referenced_table": col.get("referenced_table", ""),
                "referenced_column": col.get("referenced_column", ""),
            })
        if col["name"] in ("Status", "ContainerStatus", "StatusId"):
            status_col = col["name"]

    return TableInfo(
        name=table_name,
        columns=columns,
        primary_key=pk or "InstanceId",
        foreign_keys=fks,
        status_column=status_col,
    )


# ============================================================================
# STEP 3: EXPLORE SCHEMA GRAPH (Dynamic Relationship Discovery)
# ============================================================================

def explore_schema_graph(
    anchor_table: TableInfo,
    intent: QueryIntent,
    mcp_client: MCPClient,
    max_depth: int = 3
) -> List[Relationship]:
    """
    Step 3: Dynamically discover relationships by traversing the schema graph.
    BFS from anchor table through foreign keys to find tables needed for requested fields.
    """
    # Build set of needed entities from display_fields and filters
    needed_entities = set()
    all_fields = intent.display_fields if intent.display_fields else []
    all_fields_str = " ".join(str(f) for f in all_fields) + " " + " ".join(intent.filters.keys())

    # Map common field names to entity types
    entity_keywords = {
        "status": "CurrentStatus",
        "resource": "ResourceDef",
        "workstation": "ResourceDef",
        "carrier": "ResourceDef",
        "workflowstep": "WorkflowStep",
        "spec": "Spec",
        "operation": "Operation",
        "workcenter": "WorkCenter",
        "factory": "Factory",
        "location": "Location",
        "level": "ContainerLevel",
        "product": "Product",
        "mfgorder": "MfgOrder",
        "owner": "Owner",
        "priority": "PriorityCode",
        "hold": "HoldReason",
        "startreason": "StartReason",
        "uom": "UOM",
        "batch": "Batch",
        "bom": "BOM",
        "rack": "TI_Rack",
        "carrier": "TI_Carrier",
        "lotrack": "TI_LotRacks",
        "history": "HistoryMainline",
        "parent": "Container",
    }

    for keyword, entity in entity_keywords.items():
        if keyword in all_fields_str.lower():
            needed_entities.add(entity)

    # Add intent-based entities
    if intent.needs_current_status:
        needed_entities.add("CurrentStatus")
    if intent.needs_history:
        needed_entities.update(["HistoryMainline", "HistoryDetail"])
    if intent.query_type == QueryType.TI_SEMICONDUCTOR:
        needed_entities.update(["TI_Rack", "TI_LotRacks", "TI_Carrier"])

    # BFS from anchor table through foreign keys
    relationships = []
    visited = {anchor_table.name}
    queue = [(anchor_table.name, 0)]

    # Build adjacency from anchor's foreign keys
    while queue and len(visited) < 20:
        current_table, depth = queue.pop(0)
        if depth >= max_depth:
            continue

        # Get this table's schema to find its FKs
        if current_table != anchor_table.name:
            result = mcp_client.call_tool("get_table_schema", {"table_name": current_table})
            if not result.ok:
                continue
            schema_data = _parse_json_response(result.data)
            current_columns = schema_data.get("columns", []) if isinstance(schema_data, dict) else []
        else:
            current_columns = anchor_table.columns

        for col in current_columns:
            if col.get("usage") == "InstanceIdRef":
                ref_table = col.get("referenced_table", "")
                ref_col = col.get("referenced_column", "")
                if ref_table and ref_table not in visited:
                    # Determine if this join is needed
                    is_needed = any(
                        entity.lower() in ref_table.lower()
                        for entity in needed_entities
                    )
                    # Also check if the FK column name matches needed entities
                    if not is_needed:
                        is_needed = any(
                            entity.lower() in col["name"].lower()
                            for entity in needed_entities
                        )

                    if is_needed or depth < 2:  # Explore up to depth 2 broadly
                        join_type = "JOIN" if depth == 0 else "LEFT JOIN"
                        is_required = depth == 0
                        reason = f"Needed for {', '.join(e for e in needed_entities if e.lower() in ref_table.lower())}" if is_needed else f"Exploratory (depth {depth})"

                        relationships.append(Relationship(
                            from_table=current_table,
                            from_column=col["name"],
                            to_table=ref_table,
                            to_column=ref_col or "InstanceId",
                            join_type=join_type,
                            is_required=is_required,
                            reason=reason,
                        ))

                        visited.add(ref_table)
                        queue.append((ref_table, depth + 1))

    # If we still don't have needed entities, try direct search
    for entity in needed_entities:
        if not any(e in entity for r in relationships for e in [r.to_table, r.from_table]):
            # Try to find a path from anchor to this entity
            result = mcp_client.call_tool("search_tables", {"pattern": entity, "names_only": True})
            if result.ok:
                names = _parse_json_response(result.data)
                if isinstance(names, list) and names:
                    target_table = names[0] if isinstance(names[0], str) else names[0].get("name", "")
                    if target_table:
                        # Try to find FK path
                        for fk in anchor_table.foreign_keys:
                            if fk.get("referenced_table") == target_table:
                                relationships.append(Relationship(
                                    from_table=anchor_table.name,
                                    from_column=fk["column"],
                                    to_table=target_table,
                                    to_column=fk.get("referenced_column", "InstanceId"),
                                    join_type="LEFT JOIN",
                                    is_required=False,
                                    reason=f"Direct FK to {entity}",
                                ))
                                break

    return relationships


# ============================================================================
# STEP 4: FIND EXISTING QUERIES (Templates)
# ============================================================================

def find_existing_queries(anchor_entity: str, intent: QueryIntent, mcp_client: MCPClient) -> List[ExistingQuery]:
    """Step 4: Find similar existing queries to use as templates."""
    queries = []

    patterns = [f"%{anchor_entity}%", f"%{anchor_entity}Inquiry%", f"%{anchor_entity}Search%"]
    if intent.query_type == QueryType.HISTORY:
        patterns.append("%History%")
    elif intent.query_type == QueryType.SELECTION_VALUES:
        patterns.append("SelectionValuesEx_%")
    elif intent.query_type == QueryType.TI_SEMICONDUCTOR:
        patterns.extend(["%TI_%", "%Carrier%", "%Rack%"])

    for pattern in patterns:
        result = mcp_client.call_tool("search_queries", {"pattern": pattern, "names_only": True, "limit": 5})
        if not result.ok:
            continue

        names_data = _parse_json_response(result.data)
        names = names_data if isinstance(names_data, list) else []

        for name in names[:3]:
            q_result = mcp_client.call_tool("get_query", {"name": name})
            if not q_result.ok:
                continue

            q_data_raw = _parse_json_response(q_result.data)
            q_data = q_data_raw if isinstance(q_data_raw, dict) else {}

            queries.append(ExistingQuery(
                name=name,
                description=q_data.get("description", ""),
                sql_texts=q_data.get("sql_texts", []),
                parameters=q_data.get("parameters", []),
            ))

    return queries[:10]


# ============================================================================
# STEP 5: PLAN QUERY (LLM creates structured plan)
# ============================================================================

def plan_query(
    anchor_table: TableInfo,
    relationships: List[Relationship],
    existing_queries: List[ExistingQuery],
    intent: QueryIntent,
    mcp_client: MCPClient,
    config: Dict[str, Any]
) -> QueryPlan:
    """
    Step 5: LLM creates a structured query plan (not SQL).
    This is validated before SQL generation.
    """
    profile = _get_query_profile_config(config)

    # Build context for LLM
    fk_info = []
    for fk in anchor_table.foreign_keys:
        fk_info.append(f"  - {fk['column']} -> {fk.get('referenced_table', '?')}.{fk.get('referenced_column', 'InstanceId')}")

    for rel in relationships:
        fk_info.append(f"  - {rel.from_table}.{rel.from_column} -> {rel.to_table}.{rel.to_column} ({rel.join_type})")

    # Determine needed columns from display_fields and filters
    requested_fields = intent.display_fields if intent.display_fields else []
    if "USE_ALL_STANDARD" in str(requested_fields) or not requested_fields:
        requested_fields = "ALL_STANDARD"

    # Build reference query examples
    ref_examples = []
    for eq in existing_queries[:3]:
        for st in eq.sql_texts[:1]:
            if st.get("sql"):
                ref_examples.append(f"-- {eq.name}: {st.get('sql', '')[:200]}")

    prompt = f"""You are an OpCenter query planner. Create a structured query plan (NOT SQL).

ANCHOR TABLE: {anchor_table.name} (PK: {anchor_table.primary_key})
Status column: {anchor_table.status_column}

AVAILABLE RELATIONSHIPS (FK paths discovered):
{chr(10).join(fk_info)}

REQUESTED FIELDS: {requested_fields}
FILTERS: {intent.filters}
PARAMETERS: {intent.parameters}
NEEDS CURRENT STATUS: {intent.needs_current_status}
NEEDS HISTORY: {intent.needs_history}
QUERY TYPE: {intent.query_type.value}

REFERENCE QUERIES:
{chr(10).join(ref_examples) if ref_examples else "None"}

OPERATIONAL CONTEXT:
- OpCenter uses conditional SQL: <{{?param}}>?<{{ AND table.col = ?param }}>
- InstanceId is the universal PK (Object/uniqueidentifier)
- Only add a Status filter if the user explicitly asked for active/open/closed items
- Use table aliases: anchor='a', then short aliases
- Multiple ResourceDef joins need distinct aliases (Resource, Workstation, Carrier)

Return ONLY valid JSON:
{{
  "anchor_table": "{anchor_table.name}",
  "joins": [
    {{"from_table": "...", "from_column": "...", "to_table": "...", "to_column": "...", "join_type": "JOIN|LEFT JOIN", "alias": "...", "reason": "..."}}
  ],
  "projections": [
    {{"alias": "...", "column": "...", "output_name": "...", "datatype": "String|Integer|Object|TimeStamp|Fixed|Boolean"}}
  ],
  "filters": [
    {{"table_alias": "...", "column": "...", "operator": "=|IN|LIKE", "value": "...", "is_parameter": false}}
  ],
  "parameters": [
    {{"name": "...", "position": 1, "data_type": "Object|String|Integer|TimeStamp|Fixed|Boolean", "table_alias": "...", "column": "..."}}
  ],
  "order_by": ["alias.column"],
  "dialect": "Generic"
}}

RULES:
1. Include anchor PK as first projection (InstanceId)
2. Only include joins needed for projections/filters
3. Use LEFT JOIN for optional relationships, JOIN for required
4. Generate parameter definitions for user-provided values
5. Map field names to actual table aliases and columns
"""

    result = call_llm(
        messages=[
            {"role": "system", "content": "You are an OpCenter query planner. Output ONLY a single valid JSON object. No markdown, no explanation."},
            {"role": "user", "content": prompt}
        ],
        model=profile["model"],
        max_tokens=profile["max_tokens"],
        temperature=profile["temperature"],
    )

    try:
        content = result.content.strip()
        if not content:
            raise ValueError("Empty LLM response")
        if content.startswith("```"):
            content = content.split("```")[1]
            if content.startswith("json"):
                content = content[4:]
            content = content.strip()
        if not content:
            raise ValueError("Empty LLM response after markdown stripping")
        data = json.loads(content)

        return QueryPlan(
            anchor_table=data.get("anchor_table", anchor_table.name),
            joins=data.get("joins", []),
            projections=data.get("projections", []),
            filters=data.get("filters", []),
            parameters=data.get("parameters", []),
            order_by=data.get("order_by", []),
            dialect=data.get("dialect", "Generic"),
        )
    except Exception as e:
        logger.warning(f"Failed to parse plan, using fallback: {e}")
        # Try to extract JSON from the response
        import re
        json_match = re.search(r'\{.*\}', content, re.DOTALL)
        if json_match:
            try:
                data = json.loads(json_match.group())
                return QueryPlan(
                    anchor_table=data.get("anchor_table", anchor_table.name),
                    joins=data.get("joins", []),
                    projections=data.get("projections", []),
                    filters=data.get("filters", []),
                    parameters=data.get("parameters", []),
                    order_by=data.get("order_by", []),
                    dialect=data.get("dialect", "Generic"),
                )
            except:
                pass
        return _fallback_plan(anchor_table, relationships, intent)


def _fallback_plan(
    anchor_table: TableInfo,
    relationships: List[Relationship],
    intent: QueryIntent
) -> QueryPlan:
    """Fallback plan using hardcoded logic."""
    joins = []
    for rel in relationships:
        joins.append({
            "from_table": rel.from_table,
            "from_column": rel.from_column,
            "to_table": rel.to_table,
            "to_column": rel.to_column,
            "join_type": rel.join_type,
            "alias": rel.to_table[:3].lower(),
            "reason": rel.reason,
        })

    projections = [{
        "alias": "a",
        "column": anchor_table.primary_key,
        "output_name": "InstanceId",
        "datatype": "Object"
    }]

    # Add standard fields for USE_ALL_STANDARD or empty display_fields
    requested_fields = intent.display_fields if intent.display_fields else []
    use_all = "USE_ALL_STANDARD" in str(requested_fields) or not requested_fields

    if use_all and anchor_table.name == "Container":
        standard_fields = [
            ("a", "ContainerId", "ContainerId", "Object"),
            ("a", "ContainerName", "ContainerName", "String"),
            ("a", "Status", "Status", "Integer"),
            ("a", "LevelId", "LevelId", "Object"),
            ("a", "ProductId", "ProductId", "Object"),
            ("a", "Qty", "Qty", "Fixed"),
            ("a", "MfgOrderId", "MfgOrderId", "Object"),
            ("a", "OwnerId", "OwnerId", "Object"),
            ("a", "ParentContainerId", "ParentContainerId", "Object"),
            ("a", "LocationId", "LocationId", "Object"),
            ("a", "CarrierId", "CarrierId", "Object"),
            ("a", "WorkstationId", "WorkstationId", "Object"),
            ("a", "WorkflowStepId", "WorkflowStepId", "Object"),
            ("a", "SpecId", "SpecId", "Object"),
            ("a", "OperationId", "OperationId", "Object"),
            ("a", "PriorityCodeId", "PriorityCodeId", "Object"),
            ("a", "HoldReasonId", "HoldReasonId", "Object"),
            ("a", "StartReasonId", "StartReasonId", "Object"),
            ("a", "UOMId", "UOMId", "Object"),
            ("a", "BatchId", "BatchId", "Object"),
            ("a", "DueDate", "DueDate", "TimeStamp"),
            ("a", "LastMoveDate", "LastMoveDate", "TimeStamp"),
        ]
        for alias, col, out_name, dtype in standard_fields:
            projections.append({
                "alias": alias,
                "column": col,
                "output_name": out_name,
                "datatype": dtype
            })
    elif not use_all:
        # Use explicitly requested fields
        for field in requested_fields:
            projections.append({
                "alias": "a",
                "column": field,
                "output_name": field,
                "datatype": "String"
            })

    filters = []

    # Add user filters (not status - that's added in build_sql_from_plan)
    for field, value in intent.filters.items():
        if value is None or value == "":
            continue
        filters.append({
            "table_alias": "a",
            "column": field,
            "operator": "=",
            "value": value,
            "is_parameter": False
        })

    parameters = []
    for i, (param_name, param_value) in enumerate(intent.parameters.items(), 1):
        # Include all parameters - those with empty filter values become conditional params
        parameters.append({
            "name": param_name,
            "position": i,
            "data_type": "Object",
            "table_alias": "a",
            "column": param_name
        })

    return QueryPlan(
        anchor_table=anchor_table.name,
        joins=joins,
        projections=projections,
        filters=filters,
        parameters=parameters,
        order_by=["a.ContainerName"],
        dialect="Generic",
    )


# ============================================================================
# STEP 6: BUILD SQL FROM PLAN (Deterministic)
# ============================================================================

def build_sql_from_plan(plan: QueryPlan, anchor_table: TableInfo) -> BuiltQuery:
    """
    Step 6: Deterministically build SQL from validated plan.
    No LLM involved - pure Python string building.
    """
    # Build SELECT clause
    select_parts = []

    # Anchor PK
    pk_col = anchor_table.primary_key
    select_parts.append(f'a.{pk_col} as @header:name="InstanceId":datatype=Object')

    # Other projections
    for proj in plan.projections:
        if proj.get("output_name") == "InstanceId":
            continue  # Already added
        alias = proj.get("alias", "a")
        col = proj.get("column", "")
        out_name = proj.get("output_name", col)
        datatype = proj.get("datatype", "String")
        if col:
            select_parts.append(f'{alias}.{col} as @header:name="{out_name}":datatype={datatype}')

    # Build FROM + JOINs
    from_clause = f"FROM {plan.anchor_table} a"
    join_clauses = []
    alias_map = {plan.anchor_table: "a"}

    for join in plan.joins:
        from_alias = alias_map.get(join["from_table"])
        if not from_alias:
            continue

        to_alias = join.get("alias", join["to_table"][:3].lower())
        if to_alias in alias_map.values():
            # Make unique
            base = to_alias
            i = 2
            while to_alias in alias_map.values():
                to_alias = f"{base}{i}"
                i += 1

        alias_map[join["to_table"]] = to_alias

        join_sql = f'{join["join_type"]} {join["to_table"]} {to_alias} ON {from_alias}.{join["from_column"]} = {to_alias}.{join["to_column"]}'
        join_clauses.append(join_sql)

    # Build WHERE clause
    where_parts = []

    # No implicit status filter: only filter on what the user asked for (plan.filters).

    # User filters
    for filt in plan.filters:
        alias = filt.get("table_alias", "a")
        col = filt.get("column", "")
        op = filt.get("operator", "=")
        val = filt.get("value", "")
        is_param = filt.get("is_parameter", False)

        if col:
            if is_param:
                param_name = val if isinstance(val, str) else f"param_{len(where_parts)}"
                where_parts.append(f'<{{?{param_name}}}>?<{{ AND {alias}.{col} {op} ?{param_name} }}>')
            else:
                if isinstance(val, str):
                    where_parts.append(f'{alias}.{col} {op} \'{val}\'')
                else:
                    where_parts.append(f'{alias}.{col} {op} {val}')

    # Parameters from plan (with conditional syntax)
    param_defs = []
    for i, param in enumerate(plan.parameters, 1):
        param_defs.append({
            "position": param.get("position", i),
            "name": param.get("name", f"param_{i}"),
            "is_input": True,
            "data_type": param.get("data_type", "Object"),
            "is_list": False,
            "direction": "IN"
        })

    # Add parameter filters to WHERE clause
    for param in plan.parameters:
        alias = param.get("table_alias", "a")
        col = param.get("column", param.get("name", ""))
        if col:
            param_name = param.get("name", f"param_{len(where_parts)}")
            where_parts.append(f'<{{?{param_name}}}>?<{{ AND {alias}.{col} = ?{param_name} }}>')

    where_clause = ""
    if where_parts:
        where_clause = "WHERE " + " AND ".join(where_parts)

    # ORDER BY
    order_by = ", ".join(plan.order_by) if plan.order_by else ""

    # Assemble
    sql = f"SELECT {', '.join(select_parts)}\n{from_clause}"
    if join_clauses:
        sql += "\n" + "\n".join(join_clauses)
    if where_clause:
        sql += f"\n{where_clause}"
    if order_by:
        sql += f"\nORDER BY {order_by}"

    return BuiltQuery(
        sql=sql,
        parameters=param_defs,
        dialect=plan.dialect,
        anchor_table=plan.anchor_table,
    )


# ============================================================================
# STEP 7: VALIDATE & ITERATE (Test + Auto-repair)
# ============================================================================

def validate_and_iterate(
    built_query: BuiltQuery,
    mcp_client: MCPClient,
    max_retries: int = 2,
    anchor_table: Optional[TableInfo] = None,
) -> Tuple[bool, str, Any]:
    """
    Step 7: Test query, if fails, attempt auto-repair up to max_retries.
    """
    for attempt in range(max_retries + 1):
        # Build test parameters
        test_params = {}
        for p in built_query.parameters:
            param_name = p["name"]
            if param_name not in test_params:
                if p["data_type"] == "Object":
                    test_params[param_name] = "000000000000000000000000000000000000"
                elif p["data_type"] == "String":
                    test_params[param_name] = "%"
                elif p["data_type"] == "Integer":
                    test_params[param_name] = 1
                elif p["data_type"] == "TimeStamp":
                    test_params[param_name] = "2024-01-01"
                elif p["data_type"] == "Fixed":
                    test_params[param_name] = 0
                elif p["data_type"] == "Boolean":
                    test_params[param_name] = True

        test_sql = built_query.sql
        for param_name, param_value in test_params.items():
            placeholder = f"?{param_name}"
            if isinstance(param_value, str):
                escaped = param_value.replace("'", "''")
                test_sql = test_sql.replace(placeholder, f"'{escaped}'")
            else:
                test_sql = test_sql.replace(placeholder, str(param_value))

        # Remove conditional parameter syntax
        test_sql = re.sub(r'<\{[^}]+\}>\?<\{[^}]+\}>', '', test_sql)

        logger.info(f"Testing query (attempt {attempt + 1}/{max_retries + 1})")
        result = mcp_client.call_tool("query_adhoc", {"query_text": test_sql})

        if not result.ok:
            error = result.error
            logger.warning(f"Query test failed: {error}")

            if attempt < max_retries:
                # Try to auto-repair common issues
                repaired = _auto_repair_sql(built_query.sql, error, anchor_table, test_params) if anchor_table else None
                if repaired and repaired != built_query.sql:
                    logger.info(f"Auto-repaired SQL, retrying...")
                    built_query.sql = repaired
                    continue

            return False, f"Query validation failed: {error}", None

        data = result.data
        if isinstance(data, str):
            try:
                data = json.loads(data)
            except:
                pass

        row_count = 0
        if isinstance(data, dict):
            row_count = len(data.get("rows", []))
        elif isinstance(data, list):
            row_count = len(data)

        if row_count == 0:
            return True, f"Query executed successfully but returned 0 rows (may need real parameters)", data

        return True, f"Query validated: {row_count} rows returned", data

    return False, "Max retries exceeded", None


def _auto_repair_sql(sql: str, error: str, anchor_table: TableInfo, test_params: Dict) -> Optional[str]:
    """Attempt to auto-repair common SQL errors."""
    repaired = sql

    # Fix: ORDER BY references undefined alias
    if "ORDER BY" in repaired and "unknown" in error.lower():
        # Try to replace with anchor table name column
        order_match = re.search(r'ORDER BY\s+([\w\.]+)', repaired, re.IGNORECASE)
        if order_match:
            bad_col = order_match.group(1)
            # Replace with anchor table's name column
            repaired = re.sub(r'ORDER BY\s+[\w\.]+', f'ORDER BY a.{anchor_table.name}Name', repaired)

    # Fix: Ambiguous column name
    if "ambiguous" in error.lower():
        # Prefix all unqualified columns in WHERE/SELECT
        # This is complex; for now just log
        pass

    # Fix: Invalid column name
    if "invalid column" in error.lower() or "not found" in error.lower():
        # Could try to query actual schema, but complex
        pass

    return repaired if repaired != sql else None


# ============================================================================
# MAIN PIPELINE ORCHESTRATOR
# ============================================================================

class QueryPipeline:
    """Orchestrates the complete flexible query building flow."""

    def __init__(self, mcp_client: MCPClient, config: Dict[str, Any] = None):
        self.mcp_client = mcp_client
        self.config = config or load_config()

    def build_from_question(self, question: str) -> Dict[str, Any]:
        logger.info(f"Starting flexible query pipeline for: {question}")

        # Step 1: Understand question
        intent = understand_question(question, self.mcp_client, self.config)
        logger.info(f"Step 1 - Intent: {intent.query_type.value}, Anchor: {intent.anchor_entity}, Fields: {intent.display_fields}")

        # Step 2: Discover anchor table
        anchor_table = discover_anchor_table(intent.anchor_entity, self.mcp_client)
        logger.info(f"Step 2 - Anchor table: {anchor_table.name} (PK: {anchor_table.primary_key})")

        # Step 3: Explore schema graph (dynamic relationships)
        relationships = explore_schema_graph(anchor_table, intent, self.mcp_client)
        logger.info(f"Step 3 - Discovered {len(relationships)} relationships")

        # Step 4: Find existing queries
        existing_queries = find_existing_queries(intent.anchor_entity, intent, self.mcp_client)
        logger.info(f"Step 4 - Found {len(existing_queries)} reference queries")

        # Step 5: Plan query (LLM creates structured plan)
        plan = plan_query(anchor_table, relationships, existing_queries, intent, self.mcp_client, self.config)
        logger.info(f"Step 5 - Plan: {len(plan.joins)} joins, {len(plan.projections)} projections")

        # Step 6: Build SQL from plan
        built_query = build_sql_from_plan(plan, anchor_table)
        logger.info(f"Step 6 - Built SQL ({len(built_query.sql)} chars)")

        # Step 7: Validate & iterate
        test_ok, test_msg, test_data = validate_and_iterate(built_query, self.mcp_client, anchor_table=anchor_table)
        logger.info(f"Step 7 - Validation: {test_msg}")

        return {
            "intent": {
                "query_type": intent.query_type.value,
                "anchor_entity": intent.anchor_entity,
                "display_fields": intent.display_fields,
                "filters": intent.filters,
                "parameters": intent.parameters,
            },
            "anchor_table": {
                "name": anchor_table.name,
                "primary_key": anchor_table.primary_key,
                "columns_count": len(anchor_table.columns),
                "foreign_keys": anchor_table.foreign_keys,
            },
            "relationships": [
                {
                    "from": f"{r.from_table}.{r.from_column}",
                    "to": f"{r.to_table}.{r.to_column}",
                    "join_type": r.join_type,
                    "required": r.is_required,
                    "reason": r.reason,
                }
                for r in relationships
            ],
            "reference_queries": [eq.name for eq in existing_queries],
            "plan": {
                "joins": plan.joins,
                "projections": plan.projections,
                "filters": plan.filters,
                "parameters": plan.parameters,
                "order_by": plan.order_by,
                "dialect": plan.dialect,
            },
            "built_query": {
                "sql": built_query.sql,
                "parameters": built_query.parameters,
                "dialect": built_query.dialect,
            },
            "validation": {
                "test_passed": test_ok,
                "test_message": test_msg,
                "test_row_count": len(test_data.get("rows", [])) if isinstance(test_data, dict) else (len(test_data) if isinstance(test_data, list) else 0),
            },
            "warnings": built_query.warnings,
        }


def run_query_pipeline(question: str, mcp_client: MCPClient, config: Dict[str, Any] = None) -> Dict[str, Any]:
    """Entry point for the agent to use."""
    pipeline = QueryPipeline(mcp_client, config)
    return pipeline.build_from_question(question)


if __name__ == "__main__":
    import re
    from opcenter_mvp.mcp_client import MCPClient

    config = load_config()
    mcp = MCPClient(config)
    mcp.start()

    result = run_query_pipeline("get the status of container as per the container id", mcp, config)
    print(json.dumps(result, indent=2, default=str)[:8000])

    mcp.stop()