"""
OpCenter Query Pipeline - General Purpose Query Builder (Synchronous)
Implements the complete flow for writing any OpCenter query from natural language.
"""
import json
import logging
import re
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Tuple
from enum import Enum

from opcenter_mvp.mcp_client import MCPClient, ToolResult
from opcenter_mvp.config import load_config

logger = logging.getLogger(__name__)


# ============================================================================
# QUERY TYPE CLASSIFICATION
# ============================================================================

class QueryType(Enum):
    INQUIRY = "inquiry"                    # Single entity + lookups (Container, Lot, Resource)
    HISTORY = "history"                    # Timeline/history for an entity
    SELECTION_VALUES = "selection_values"  # UI dropdowns (SelectionValuesEx)
    TRANSACTION = "transaction"            # Validation/pre-transaction logic
    AGGREGATION = "aggregation"            # Counts, sums, group by
    RECURSIVE = "recursive"                # Hierarchy traversal (BOM, container tree)
    CROSS_DOMAIN = "cross_domain"          # Multiple anchors (Container + Quality + Maint)
    TI_SEMICONDUCTOR = "ti_semiconductor"  # TI extensions (racks, carriers, wafers)
    MODELING = "modeling"                  # Metadata/setup queries


@dataclass
class QueryIntent:
    """Parsed understanding of what the user wants."""
    query_type: QueryType
    anchor_entity: str              # Primary entity (Container, Lot, Resource, etc.)
    display_fields: List[str]       # What columns to show
    filters: Dict[str, Any]         # Filter conditions
    parameters: Dict[str, Any]      # User-provided parameters
    needs_current_status: bool = True
    needs_history: bool = False
    needs_hierarchy: bool = False
    is_for_ui_dropdown: bool = False


@dataclass
class TableSchema:
    """Table schema info for query building."""
    name: str
    columns: List[Dict[str, Any]]
    primary_key: str
    fk_columns: List[Dict[str, Any]]  # Columns with InstanceIdRef usage
    status_column: Optional[str] = None


@dataclass
class Relationship:
    """Discovered relationship between tables."""
    from_table: str
    from_column: str
    to_table: str
    to_column: str
    join_type: str  # "JOIN" or "LEFT JOIN"
    is_required: bool


@dataclass
class ExistingQuery:
    """Reference query from codebase."""
    name: str
    description: str
    sql_texts: List[Dict[str, str]]
    parameters: List[Dict[str, Any]]
    join_patterns: List[str]


@dataclass
class BuiltQuery:
    """Final constructed query."""
    sql: str
    parameters: List[Dict[str, Any]]
    dialect: str = "Generic"
    anchor_table: str = ""
    join_graph: List[Relationship] = field(default_factory=list)
    validation_errors: List[str] = field(default_factory=list)
    warnings: List[str] = field(default_factory=list)


# ============================================================================
# TYPE MAPPING
# ============================================================================

SQL_TYPE_TO_OPCENTER = {
    "SQL_CHAR": "Object",
    "SQL_VARCHAR": "String",
    "SQL_INTEGER": "Integer",
    "SQL_SMALLINT": "Integer",
    "SQL_TINYINT": "Integer",
    "SQL_BIGINT": "Integer",
    "SQL_BIT": "Boolean",
    "SQL_TIMESTAMP": "TimeStamp",
    "SQL_DATETIME": "TimeStamp",
    "SQL_DATE": "TimeStamp",
    "SQL_DOUBLE": "Fixed",
    "SQL_FLOAT": "Fixed",
    "SQL_DECIMAL": "Fixed",
    "SQL_NUMERIC": "Fixed",
    "SQL_REAL": "Fixed",
}

# Core FK patterns in OpCenter
FK_PATTERNS = {
    "CurrentStatusId": ("CurrentStatus", "CurrentStatusId", "JOIN", True),
    "LevelId": ("ContainerLevel", "ContainerLevelId", "JOIN", True),
    "ProductId": ("Product", "ProductId", "LEFT JOIN", False),
    "MfgOrderId": ("MfgOrder", "MfgOrderId", "LEFT JOIN", False),
    "OwnerId": ("Owner", "OwnerId", "LEFT JOIN", False),
    "ParentContainerId": ("Container", "ContainerId", "LEFT JOIN", False),
    "ParentContainer": ("Container", "ContainerId", "LEFT JOIN", False),
    "UOMId": ("UOM", "UOMId", "LEFT JOIN", False),
    "UOM2Id": ("UOM", "UOMId", "LEFT JOIN", False),
    "FactoryStartUOMId": ("UOM", "UOMId", "LEFT JOIN", False),
    "FactoryStartUOM2Id": ("UOM", "UOMId", "LEFT JOIN", False),
    "OriginalUOMId": ("UOM", "UOMId", "LEFT JOIN", False),
    "OriginalUOM2Id": ("UOM", "UOMId", "LEFT JOIN", False),
    "PlannedQtyUOMId": ("UOM", "UOMId", "LEFT JOIN", False),
    "PlannedQtyUOM2Id": ("UOM", "UOMId", "LEFT JOIN", False),
    "PriorityCodeId": ("PriorityCode", "PriorityCodeId", "LEFT JOIN", False),
    "HoldReasonId": ("HoldReason", "HoldReasonId", "LEFT JOIN", False),
    "StartReasonId": ("StartReason", "StartReasonId", "LEFT JOIN", False),
    "BatchId": ("Batch", "BatchId", "LEFT JOIN", False),
    "BOMId": ("BOM", "BOMId", "LEFT JOIN", False),
    "SalesOrderId": ("SalesOrder", "SalesOrderId", "LEFT JOIN", False),
    "CustomerId": ("Customer", "CustomerId", "LEFT JOIN", False),
    "DetailId": ("Detail", "DetailId", "LEFT JOIN", False),
    "MasterRecipeId": ("MasterRecipe", "MasterRecipeId", "LEFT JOIN", False),
    "SpecStatusId": ("SpecStatus", "SpecStatusId", "LEFT JOIN", False),
    "SplitFromId": ("Container", "ContainerId", "LEFT JOIN", False),
    "OriginalContainerId": ("Container", "ContainerId", "LEFT JOIN", False),
    "OriginalFactoryId": ("Factory", "FactoryId", "LEFT JOIN", False),
    "VendorItemId": ("VendorItem", "VendorItemId", "LEFT JOIN", False),
    "WIPMsgDefMgrId": ("WIPMsgDefMgr", "WIPMsgDefMgrId", "LEFT JOIN", False),
    "BillOfProcessId": ("BillOfProcess", "BillOfProcessId", "LEFT JOIN", False),
}


# ============================================================================
# STEP 1: QUESTION UNDERSTANDING (LLM + LOCAL FALLBACK)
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


# Local intent patterns for fallback when LLM is unavailable
INTENT_PATTERNS = {
    "ti_semiconductor": [
        r"\brack\b", r"\bcarrier\b", r"\bwafer\b", r"\btrack\s*in\b", r"\btrack\s*out\b",
        r"\blot\s*rack\b", r"\bti_lotrack\b", r"\bti_rack\b", r"\bslot\b", r"\bposition\b"
    ],
    "history": [
        r"\bhistory\b", r"\btimeline\b", r"\bmove\s*history\b", r"\btransaction\s*history\b",
        r"\baudit\s*trail\b", r"\bpast\s*moves\b", r"\bwhere\s*was\b", r"\bprevious\s*steps\b"
    ],
    "selection_values": [
        r"\bdropdown\b", r"\bselection\s*list\b", r"\bpick\s*list\b", r"\bvalues\s*for\b",
        r"\benum\b", r"\boptions\b", r"\bchoose\s*from\b"
    ],
    "aggregation": [
        r"\bcount\b", r"\bhow\s*many\b", r"\btotal\b", r"\bsum\b", r"\bgroup\s*by\b",
        r"\bstatistics\b", r"\bmetrics\b", r"\baverage\b", r"\bmax\b", r"\bmin\b"
    ],
    "recursive": [
        r"\bhierarchy\b", r"\btree\b", r"\bparent\s*child\b", r"\bancestors\b", r"\bdescendants\b",
        r"\bbom\b", r"\bbill\s*of\s*material\b", r"\bcontainment\b"
    ],
    "modeling": [
        r"\bhow\s*many\s*cdos\b", r"\blist\s*tables\b", r"\bmetadata\b", r"\bschema\b",
        r"\bdefinitions\b", r"\bmodeling\b"
    ],
}

# Entity detection patterns (more specific for TI entities)
ENTITY_PATTERNS = {
    "Container": [r"\bcontainer\b", r"\blot\b", r"\bproduct\s*container\b", r"\bmaterial\s*container\b"],
    "ResourceDef": [r"\bresource\b", r"\bmachine\b", r"\bequipment\b", r"\bworkstation\b", r"\bwork\s*center\b"],
    "Spec": [r"\bspec\b", r"\bprocess\s*spec\b", r"\bspecification\b"],
    "WorkflowStep": [r"\bstep\b", r"\bworkflow\s*step\b"],
    "Operation": [r"\boperation\b", r"\bop\b"],
    "MfgOrder": [r"\bmfg\s*order\b", r"\bmanufacturing\s*order\b", r"\bmo\b"],
    "Product": [r"\bproduct\b", r"\bpart\b"],
    "TI_Rack": [r"\bti_rack\b", r"\brack\s*(?:type|definition|master)\b"],  # Only if explicitly "ti_rack" or "rack type/definition"
    "TI_Carrier": [r"\bti_carrier\b", r"\bcarrier\s*(?:type|definition)\b"],
    # Note: HistoryMainline removed - history queries should anchor on Container
}

# Field display patterns for common entities
DEFAULT_DISPLAY_FIELDS = {
    "Container": [
        "ContainerId", "ContainerName", "Status", "Qty", "LevelName",
        "ProductName", "ProductRevision", "MfgOrderName", "OwnerName",
        "ParentContainerName", "PriorityCodeName", "HoldReasonName",
        "StartReasonName", "UOMName", "BatchName", "DueDate",
        "OriginalStartDate", "LastMoveDate", "ContainerComments"
    ],
    "ResourceDef": [
        "ResourceId", "ResourceName", "ResourceType", "FactoryName",
        "WorkCenterName", "Status", "Description"
    ],
    "Spec": [
        "SpecId", "SpecName", "SpecRevision", "OperationName",
        "WorkflowName", "Description"
    ],
    "WorkflowStep": [
        "WorkflowStepId", "WorkflowStepName", "SpecName", "StepSequence",
        "Description"
    ],
    "Operation": [
        "OperationId", "OperationName", "WorkCenterName", "Description"
    ],
    "MfgOrder": [
        "MfgOrderId", "MfgOrderName", "ProductName", "Qty", "Status",
        "StartDate", "DueDate"
    ],
    "TI_Rack": [
        "TI_RackId", "TI_RackName", "RackTypeName", "MaxCarrier",
        "CarrierCount", "FactoryName", "LocationName"
    ],
}

def _local_parse_intent(question: str) -> QueryIntent:
    """
    Parse question intent using local keyword/regex matching.
    Used as fallback when LLM is unavailable.
    """
    q_lower = question.lower()

    # Detect query type
    query_type = QueryType.INQUIRY
    for qt, patterns in INTENT_PATTERNS.items():
        for pattern in patterns:
            if re.search(pattern, q_lower):
                query_type = QueryType(qt)
                break
        if query_type != QueryType.INQUIRY:
            break

    # Detect anchor entity
    anchor_entity = "Container"  # default
    for entity, patterns in ENTITY_PATTERNS.items():
        for pattern in patterns:
            if re.search(pattern, q_lower):
                anchor_entity = entity
                break
        if anchor_entity != "Container":
            break

    # Special case: "which container is in which rack" -> anchor on Container
    if query_type == QueryType.TI_SEMICONDUCTOR and "container" in q_lower and "rack" in q_lower:
        anchor_entity = "Container"

    # Detect display fields
    display_fields = DEFAULT_DISPLAY_FIELDS.get(anchor_entity, [])

    # Check for minimal/specific field requests
    minimal_fields = None
    if re.search(r'\b(?:just\s+)?status\b', q_lower):
        minimal_fields = ["ContainerId", "ContainerName", "Status"]
    elif re.search(r'\b(?:just\s+)?(?:name|id)\b', q_lower):
        minimal_fields = ["ContainerId", "ContainerName"]
    elif re.search(r'\b(?:just\s+)?(?:qty|quantity)\b', q_lower):
        minimal_fields = ["ContainerId", "ContainerName", "Qty"]
    elif re.search(r'\b(?:just\s+)?(?:location|loc)\b', q_lower):
        minimal_fields = ["ContainerId", "ContainerName", "LocationName"]
    elif re.search(r'\b(?:just\s+)?(?:step|operation)\b', q_lower):
        minimal_fields = ["ContainerId", "ContainerName", "WorkflowStepName", "OperationName"]

    if minimal_fields:
        display_fields = minimal_fields

    # Extract parameters (container ID, rack ID, etc.)
    parameters = {}
    filters = {}

    # Container ID patterns
    id_match = re.search(r'(?:container\s*id|id\s*[:=]\s*)([A-Z0-9]{8,})', q_lower)
    if id_match:
        parameters["ContainerId"] = id_match.group(1).upper()
        filters["ContainerId"] = id_match.group(1).upper()
    elif "given container" in q_lower or "for container" in q_lower or "specific container" in q_lower:
        # User mentions a container ID but doesn't provide one - add parameter placeholder
        parameters["ContainerId"] = ""
        filters["ContainerId"] = ""

    # Name patterns
    name_match = re.search(r'(?:container\s*name|name\s*[:=]\s*)([A-Z0-9_\-]+)', q_lower)
    if name_match:
        parameters["ContainerName"] = name_match.group(1).upper()
        filters["ContainerName"] = name_match.group(1).upper()

    # Rack patterns
    rack_match = re.search(r'(?:rack\s*[:=]\s*)([A-Z0-9_\-]+)', q_lower)
    if rack_match:
        parameters["RackName"] = rack_match.group(1).upper()
        filters["RackName"] = rack_match.group(1).upper()

    # Location/factory
    loc_match = re.search(r'(?:location|factory|loc)\s*[:=]?\s*([a-zA-Z0-9_\-]+)', q_lower)
    if loc_match:
        parameters["Location"] = loc_match.group(1).upper()
        filters["Location"] = loc_match.group(1).upper()
    else:
        # Try "at location X" or "at factory X" patterns
        at_match = re.search(r'\bat\s+(?:location|factory|loc)\s+([a-zA-Z0-9_\-]+)', q_lower)
        if at_match:
            parameters["Location"] = at_match.group(1).upper()
            filters["Location"] = at_match.group(1).upper()

    # Status filters
    if re.search(r'\bactive\b', q_lower):
        filters["Status"] = "1"
    elif re.search(r'\binactive\b', q_lower):
        filters["Status"] = "2"

    # Needs flags
    needs_current_status = query_type in (QueryType.INQUIRY, QueryType.TI_SEMICONDUCTOR)
    needs_history = query_type == QueryType.HISTORY
    needs_hierarchy = query_type == QueryType.RECURSIVE
    is_for_ui_dropdown = query_type == QueryType.SELECTION_VALUES

    return QueryIntent(
        query_type=query_type,
        anchor_entity=anchor_entity,
        display_fields=display_fields,
        filters=filters,
        parameters=parameters,
        needs_current_status=needs_current_status,
        needs_history=needs_history,
        needs_hierarchy=needs_hierarchy,
        is_for_ui_dropdown=is_for_ui_dropdown,
    )


def understand_question(
    question: str,
    mcp_client: MCPClient,
    config: Dict[str, Any]
) -> QueryIntent:
    """
    Step 1: Use LLM to parse the question into structured intent.
    Falls back to local pattern matching if LLM fails.
    """
    # First try local parsing (fast, no network)
    local_intent = _local_parse_intent(question)
    logger.info(f"Local intent: type={local_intent.query_type.value}, anchor={local_intent.anchor_entity}, fields={len(local_intent.display_fields)}, params={local_intent.parameters}")

    # If local parsing found good signals, use it directly
    if (local_intent.query_type != QueryType.INQUIRY or
        local_intent.parameters or
        local_intent.display_fields or
        local_intent.anchor_entity != "Container"):
        logger.info("Using local intent parsing (sufficient signals detected)")
        return local_intent

    # Try LLM for more nuanced understanding
    try:
        # Get available entities for context
        tables_result = mcp_client.call_tool("get_table_categories", {})
        table_categories = _parse_json_response(tables_result.data) if tables_result.ok else {}

        cdo_result = mcp_client.call_tool("get_root_cdos", {})
        root_cdos = _parse_json_response(cdo_result.data) if cdo_result.ok else []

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

Return ONLY valid JSON:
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

Guidelines:
- inquiry: "show me containers", "get container details", "list resources"
- history: "container history", "timeline", "move history", "transaction history"
- selection_values: "dropdown", "selection list", "pick list", "values for"
- transaction: "validate before move", "check if can move", "pre-transaction"
- aggregation: "count", "sum", "group by", "how many", "statistics"
- recursive: "hierarchy", "tree", "parent child", "BOM", "ancestors"
- cross_domain: combines multiple domains (container + quality + maintenance)
- ti_semiconductor: mentions rack, carrier, wafer, track in/out
- modeling: "how many CDOs", "list tables", "metadata questions"

For display_fields: Extract EXACTLY what the user asks for. Examples:
  - "get status" -> ["ContainerId", "ContainerName", "Status"]
  - "container name and qty" -> ["ContainerId", "ContainerName", "Qty"]
  - "location of container" -> ["ContainerId", "ContainerName", "LocationName"]
  - "current step and operation" -> ["ContainerId", "ContainerName", "WorkflowStepName", "OperationName"]
  - "all details" / "full details" / "get all container details" -> USE ALL standard fields
  - No specific fields mentioned -> USE ALL standard fields

  Standard Container fields: ContainerId, ContainerName, Status, Qty, LevelName, ProductName, ProductRevision, MfgOrderName, OwnerName, ParentContainerName, PriorityCodeName, HoldReasonName, StartReasonName, UOMName, BatchName, DueDate, OriginalStartDate, LastMoveDate, ContainerComments, WorkflowStepName, SpecName, OperationName

For filters: extract explicit filters from question (status=active, factory=F1, etc.)
For parameters: extract values user provides (container name, ID, date range, etc.)"""

        from opcenter_mvp.llm import call_llm

        # Use query profile settings + smaller model for intent parsing
        query_profile = config.get("profiles", {}).get("query", {})
        max_tokens = query_profile.get("max_tokens", 512)
        temperature = query_profile.get("temperature", 0.0)
        timeout = query_profile.get("timeout", 30)
        # Use faster model for intent parsing
        model = query_profile.get("model", "nvidia/Nemotron-3-Ultra")

        result = call_llm(
            messages=[
                {"role": "system", "content": "You are a query intent parser. Return ONLY the JSON object."},
                {"role": "user", "content": prompt}
            ],
            model=model,
            max_tokens=max_tokens,
            temperature=temperature,
            timeout=timeout,
        )

        content = result.content.strip()
        if content.startswith("```"):
            content = content.split("```")[1]
            if content.startswith("json"):
                content = content[4:]
            content = content.strip()
        data = json.loads(content)

        llm_intent = QueryIntent(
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

        # Merge: prefer LLM but keep local's display_fields if LLM returns empty
        if not llm_intent.display_fields and local_intent.display_fields:
            llm_intent.display_fields = local_intent.display_fields
        if not llm_intent.parameters and local_intent.parameters:
            llm_intent.parameters = local_intent.parameters
        if not llm_intent.filters and local_intent.filters:
            llm_intent.filters = local_intent.filters

        return llm_intent

    except Exception as e:
        logger.warning(f"LLM intent parsing failed, using local: {e}")
        return local_intent


# ============================================================================
# STEP 2: FIND ANCHOR TABLE
# ============================================================================

def find_anchor_table(
    anchor_entity: str,
    mcp_client: MCPClient
) -> TableSchema:
    """
    Step 2: Search for the exact table name and get its schema.
    """
    # Try exact match first - use names_only=False to get full objects
    search_result = mcp_client.call_tool("search_tables", {"pattern": anchor_entity, "names_only": False})
    if not search_result.ok:
        raise ValueError(f"Failed to search tables: {search_result.error}")

    # Handle string JSON response
    tables_data = search_result.data
    if isinstance(tables_data, str):
        try:
            tables = json.loads(tables_data)
        except:
            tables = []
    elif isinstance(tables_data, list):
        tables = tables_data
    else:
        tables = []

    # Find best match
    exact_match = None
    for t in tables:
        name = t.get("name") if isinstance(t, dict) else t
        if str(name).lower() == anchor_entity.lower():
            exact_match = t if isinstance(t, dict) else {"name": str(name)}
            break

    if not exact_match and tables:
        # Try partial match
        for t in tables:
            name = t.get("name") if isinstance(t, dict) else t
            if anchor_entity.lower() in str(name).lower():
                exact_match = t if isinstance(t, dict) else {"name": str(name)}
                break

    if not exact_match and tables:
        first = tables[0]
        exact_match = first if isinstance(first, dict) else {"name": str(first)}

    if not exact_match:
        raise ValueError(f"No table found for entity: {anchor_entity}")

    table_name = exact_match.get("name") if isinstance(exact_match, dict) else str(exact_match)

    # Get full schema
    schema_result = mcp_client.call_tool("get_table_schema", {"table_name": table_name})
    if not schema_result.ok:
        raise ValueError(f"Failed to get schema for {table_name}: {schema_result.error}")

    schema_data = _parse_json_response(schema_result.data)
    columns = schema_data.get("columns", []) if isinstance(schema_data, dict) else []

    # Identify primary key and FK columns
    pk = None
    fk_columns = []

    for col in columns:
        if col.get("is_primary_key"):
            pk = col["name"]
        if col.get("usage") == "InstanceIdRef":
            fk_columns.append(col)

    # Find status column
    status_col = None
    for col in columns:
        if col["name"] in ("Status", "ContainerStatus", "StatusId"):
            status_col = col["name"]
            break

    return TableSchema(
        name=table_name,
        columns=columns,
        primary_key=pk or "InstanceId",
        fk_columns=fk_columns,
        status_column=status_col,
    )


# ============================================================================
# STEP 3: MAP RELATIONSHIPS
# ============================================================================

def map_relationships(
    anchor_schema: TableSchema,
    intent: QueryIntent,
    mcp_client: MCPClient
) -> List[Relationship]:
    """
    Step 3: Discover relationships from anchor table - ONLY those needed for requested display_fields.
    """
    relationships = []

    # Determine which tables are needed based on display_fields
    requested_fields = set(intent.display_fields) if intent.display_fields else set()
    needs_full_details = len(requested_fields) == 0 or len(requested_fields) > 5  # All fields requested

    # Map fields to required tables
    field_to_table = {
        # Anchor table fields (no join needed)
        "ContainerId": "Container", "ContainerName": "Container", "Status": "Container",
        "Qty": "Container", "LevelId": "Container", "LevelName": "ContainerLevel",
        "ProductId": "Container", "MfgOrderId": "Container", "OwnerId": "Container",
        "ParentContainerId": "Container", "PriorityCodeId": "Container",
        "HoldReasonId": "Container", "StartReasonId": "Container",
        "UOMId": "Container", "BatchId": "Container", "DueDate": "Container",
        "OriginalStartDate": "Container", "ContainerComments": "Container",

        # CurrentStatus fields
        "CurrentStatusId": "CurrentStatus", "InProcess": "CurrentStatus",
        "InRework": "CurrentStatus", "LastMoveDate": "CurrentStatus",
        "LastMoveDateGMT": "CurrentStatus", "CurrentStepPass": "CurrentStatus",
        "ReworkLoopCount": "CurrentStatus", "ReworkTotalCount": "CurrentStatus",
        "TimersCount": "CurrentStatus", "StepEntryTxnId": "CurrentStatus",
        "LastRevTxnId": "CurrentStatus", "LastCompletedTaskId": "CurrentStatus",
        "LastSpecPass": "CurrentStatus", "CurrentSpecPass": "CurrentStatus",
        "LoopPass": "CurrentStatus", "InQueueTime": "CurrentStatus",

        # CurrentStatus -> ResourceDef
        "ResourceId": "ResourceDef", "ResourceName": "ResourceDef",
        "WorkstationId": "ResourceDef", "WorkstationName": "ResourceDef",
        "CarrierId": "ResourceDef", "CarrierName": "ResourceDef",

        # CurrentStatus -> WorkflowStep
        "WorkflowStepId": "WorkflowStep", "WorkflowStepName": "WorkflowStep",
        "WorkflowStepSequence": "WorkflowStep",

        # WorkflowStep -> Spec
        "SpecId": "Spec", "SpecName": "Spec", "SpecRevision": "Spec",

        # Spec -> Operation
        "OperationId": "Operation", "OperationName": "Operation",

        # Operation -> WorkCenter
        "WorkCenterId": "WorkCenter", "WorkCenterName": "WorkCenter",

        # CurrentStatus -> Factory
        "FactoryId": "Factory", "FactoryName": "Factory",

        # CurrentStatus -> Location
        "LocationId": "Location", "LocationName": "Location",

        # Lookup tables
        "LevelName": "ContainerLevel", "ContainerLevelName": "ContainerLevel",
        "ProductName": "Product", "ProductRevision": "Product",
        "ProductDescription": "Product", "Description": "Product",
        "MfgOrderName": "MfgOrder", "OwnerName": "Owner",
        "PriorityCodeName": "PriorityCode", "HoldReasonName": "HoldReason",
        "StartReasonName": "StartReason", "UOMName": "UOM",
        "BatchName": "Batch",
    }

    # Determine which tables are needed
    needed_tables = set()
    for field in requested_fields:
        if field in field_to_table:
            needed_tables.add(field_to_table[field])

    # Always need CurrentStatus if any status/process fields requested
    cs_fields = {"InProcess", "InRework", "LastMoveDate", "CurrentStepPass", "ReworkLoopCount",
                 "ReworkTotalCount", "TimersCount", "ResourceId", "WorkstationId", "CarrierId",
                 "WorkflowStepId", "FactoryId", "LocationId"}
    if any(f in requested_fields for f in cs_fields) or needs_full_details:
        needed_tables.add("CurrentStatus")

    # 1. Always add anchor table's direct FK relationships (ContainerLevel, Product, etc.)
    for col in anchor_schema.columns:
        col_name = col["name"]
        if col_name in FK_PATTERNS:
            to_table, to_col, join_type, required = FK_PATTERNS[col_name]
            if needs_full_details or to_table in needed_tables:
                relationships.append(Relationship(
                    from_table=anchor_schema.name,
                    from_column=col_name,
                    to_table=to_table,
                    to_column=to_col,
                    join_type=join_type,
                    is_required=required,
                ))

    # 2. CurrentStatus expansion - ONLY if needed
    if "CurrentStatus" in needed_tables or needs_full_details:
        # Always need CurrentStatus JOIN
        relationships.append(Relationship("Container", "CurrentStatusId", "CurrentStatus", "CurrentStatusId", "JOIN", True))

        # ResourceDef - only if resource/workstation/carrier fields requested
        resource_fields = {"ResourceId", "ResourceName", "WorkstationId", "WorkstationName", "CarrierId", "CarrierName"}
        if any(f in requested_fields for f in resource_fields) or needs_full_details:
            relationships.append(Relationship("CurrentStatus", "ResourceId", "ResourceDef", "ResourceId", "LEFT JOIN", False))
            relationships.append(Relationship("CurrentStatus", "WorkstationId", "ResourceDef", "ResourceId", "LEFT JOIN", False))
            relationships.append(Relationship("CurrentStatus", "CarrierId", "ResourceDef", "ResourceId", "LEFT JOIN", False))

        # WorkflowStep chain - only if workflow/process fields requested
        workflow_fields = {"WorkflowStepId", "WorkflowStepName", "WorkflowStepSequence",
                           "SpecId", "SpecName", "SpecRevision",
                           "OperationId", "OperationName",
                           "WorkCenterId", "WorkCenterName"}
        if any(f in requested_fields for f in workflow_fields) or needs_full_details:
            relationships.append(Relationship("CurrentStatus", "WorkflowStepId", "WorkflowStep", "WorkflowStepId", "JOIN", True))
            relationships.append(Relationship("WorkflowStep", "SpecId", "Spec", "SpecId", "JOIN", True))
            relationships.append(Relationship("Spec", "OperationId", "Operation", "OperationId", "JOIN", True))
            relationships.append(Relationship("Operation", "WorkCenterId", "WorkCenter", "WorkCenterId", "LEFT JOIN", False))

        # Factory/Location - only if location fields requested
        location_fields = {"FactoryId", "FactoryName", "LocationId", "LocationName"}
        if any(f in requested_fields for f in location_fields) or needs_full_details:
            relationships.append(Relationship("CurrentStatus", "FactoryId", "Factory", "FactoryId", "LEFT JOIN", False))
            relationships.append(Relationship("CurrentStatus", "LocationId", "Location", "LocationId", "LEFT JOIN", False))

    # 3. TI Semiconductor extensions
    if intent.query_type == QueryType.TI_SEMICONDUCTOR:
        ti_relationships = [
            Relationship("Container", "ContainerId", "ContainerTI_LotRacks", "ContainerId", "LEFT JOIN", False),
            Relationship("ContainerTI_LotRacks", "TI_LotRacksId", "TI_LotRacks", "TI_LotRacksId", "LEFT JOIN", False),
            Relationship("TI_LotRacks", "RackId", "TI_Rack", "TI_RackId", "LEFT JOIN", False),
            Relationship("TI_LotRacks", "CarrierId", "ResourceDef", "ResourceId", "LEFT JOIN", False),
        ]
        relationships.extend(ti_relationships)

    # 4. History expansion
    if intent.needs_history:
        hist_relationships = [
            Relationship(anchor_schema.name, anchor_schema.primary_key, "HistoryMainline", "ContainerId", "LEFT JOIN", False),
            Relationship("HistoryMainline", "TxnId", "HistoryDetail", "TxnId", "LEFT JOIN", False),
            Relationship("HistoryMainline", "TxnId", "IssueActualsHistory", "TxnId", "LEFT JOIN", False),
        ]
        relationships.extend(hist_relationships)

    # 5. Hierarchy/Recursive
    if intent.needs_hierarchy:
        if anchor_schema.name == "Container":
            relationships.append(Relationship(
                "Container", "ParentContainerId", "Container", "ContainerId", "LEFT JOIN", False
            ))
        elif anchor_schema.name == "Spec":
            relationships.append(Relationship(
                "Spec", "ParentSpecId", "Spec", "SpecId", "LEFT JOIN", False
            ))

    # Deduplicate
    seen = set()
    unique = []
    for r in relationships:
        key = (r.from_table, r.from_column, r.to_table, r.to_column)
        if key not in seen:
            seen.add(key)
            unique.append(r)

    return unique


# ============================================================================
# STEP 4: CHECK EXISTING QUERIES
# ============================================================================

def find_existing_queries(
    anchor_entity: str,
    intent: QueryIntent,
    mcp_client: MCPClient
) -> List[ExistingQuery]:
    """
    Step 4: Find similar existing queries to use as templates.
    """
    queries = []

    # Search patterns based on intent
    patterns = [
        f"%{anchor_entity}%",
        f"%{anchor_entity}Inquiry%",
        f"%{anchor_entity}Search%",
    ]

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

        # Handle string JSON response
        names_data = result.data
        if isinstance(names_data, str):
            try:
                names = json.loads(names_data)
            except:
                names = []
        elif isinstance(names_data, list):
            names = names_data
        else:
            names = []

        for name in names[:3]:  # Limit per pattern
            q_result = mcp_client.call_tool("get_query", {"name": name})
            if not q_result.ok:
                continue

            # Handle string JSON response
            q_data_raw = q_result.data
            if isinstance(q_data_raw, str):
                try:
                    q_data = json.loads(q_data_raw)
                except:
                    q_data = {}
            elif isinstance(q_data_raw, dict):
                q_data = q_data_raw
            else:
                q_data = {}

            queries.append(ExistingQuery(
                name=name,
                description=q_data.get("description", ""),
                sql_texts=q_data.get("sql_texts", []),
                parameters=q_data.get("parameters", []),
                join_patterns=_extract_join_patterns(q_data.get("sql_texts", [])),
            ))

    return queries[:10]  # Limit total


def _extract_join_patterns(sql_texts: List[Dict]) -> List[str]:
    """Extract JOIN patterns from SQL for learning."""
    patterns = []
    for st in sql_texts:
        sql = st.get("sql", "")
        # Find JOIN ... ON patterns
        joins = re.findall(r'(JOIN|LEFT JOIN)\s+(\w+)\s+ON\s+([^;]+)', sql, re.IGNORECASE)
        for j in joins:
            patterns.append(f"{j[0]} {j[1]} ON {j[2][:80]}")
    return patterns


# ============================================================================
# STEP 5: BUILD THE QUERY
# ============================================================================

def build_query(
    anchor_schema: TableSchema,
    relationships: List[Relationship],
    existing_queries: List[ExistingQuery],
    intent: QueryIntent,
    config: Dict[str, Any]
) -> BuiltQuery:
    """
    Step 5: Construct the SQL query from all gathered information.
    """
    # Determine primary dialect (prefer Generic, fallback to first available)
    dialect = "Generic"
    if existing_queries:
        for eq in existing_queries:
            for st in eq.sql_texts:
                if st.get("db_type") and st["db_type"] != "Generic":
                    dialect = st["db_type"]
                    break

    # Build SELECT clause
    select_parts = []
    param_defs = []
    param_position = 1

    # Anchor PK as InstanceId
    pk_col = anchor_schema.primary_key
    select_parts.append(f'a.{pk_col} as @header:name="InstanceId":datatype=Object')

    # Add display fields from intent
    for field in intent.display_fields:
        # Map to appropriate table/column
        table_alias, col = _resolve_field(field, relationships, anchor_schema.name)
        if table_alias and col:
            select_parts.append(f'{table_alias}.{col} as @header:name="{field}":datatype=String')

    # Add standard lookup fields based on relationships
    added_lookups = set()
    for rel in relationships:
        if rel.join_type == "JOIN" and rel.to_table not in added_lookups:
            # Add name/description from lookup table
            lookup_col = _get_lookup_column(rel.to_table)
            if lookup_col:
                alias = _get_alias(rel.to_table)
                select_parts.append(f'{alias}.{lookup_col} as @header:name="{rel.to_table}Name":datatype=String')
                added_lookups.add(rel.to_table)

    # Build FROM + JOINs
    from_clause = f"FROM {anchor_schema.name} a"
    join_clauses = []

    # Sort relationships: required JOINs first, then LEFT JOINs
    sorted_rels = sorted(relationships, key=lambda r: (0 if r.join_type == "JOIN" else 1, r.from_table))

    alias_map = {anchor_schema.name: "a"}
    alias_counter = {}

    for rel in sorted_rels:
        from_alias = alias_map.get(rel.from_table)
        if not from_alias:
            continue

        # Handle multiple ResourceDef joins with distinct aliases
        if rel.to_table == "ResourceDef":
            if rel.from_column == "ResourceId":
                to_alias = _get_or_create_alias("ResourceDef", alias_map, alias_counter)
                # Force unique alias for Resource
                if "r" in alias_map.values() and to_alias == "r":
                    alias_counter["r"] = alias_counter.get("r", 0) + 1
                    to_alias = f"r{alias_counter['r']}"
            elif rel.from_column == "WorkstationId":
                to_alias = _get_or_create_alias("ResourceDef_Workstation", alias_map, alias_counter)
                # Force unique alias for Workstation
                if "ws" in alias_map.values() and to_alias == "ws":
                    alias_counter["ws"] = alias_counter.get("ws", 0) + 1
                    to_alias = f"ws{alias_counter['ws']}"
            elif rel.from_column == "CarrierId":
                to_alias = _get_or_create_alias("ResourceDef_Carrier", alias_map, alias_counter)
                # Force unique alias for Carrier
                if "cr" in alias_map.values() and to_alias == "cr":
                    alias_counter["cr"] = alias_counter.get("cr", 0) + 1
                    to_alias = f"cr{alias_counter['cr']}"
            else:
                to_alias = _get_or_create_alias(rel.to_table, alias_map, alias_counter)
        else:
            to_alias = _get_or_create_alias(rel.to_table, alias_map, alias_counter)

        join_sql = f'{rel.join_type} {rel.to_table} {to_alias} ON {from_alias}.{rel.from_column} = {to_alias}.{rel.to_column}'
        join_clauses.append(join_sql)

    # Build WHERE clause
    where_parts = []

    # Status filter
    if anchor_schema.status_column:
        where_parts.append(f'a.{anchor_schema.status_column} IN (1, 3)')

    # User filters (only non-empty values)
    for field, value in intent.filters.items():
        if value is None or value == "":
            continue  # Skip empty values - they'll be handled as conditional params
        table_alias, col = _resolve_field(field, relationships, anchor_schema.name)
        if table_alias and col:
            if isinstance(value, str):
                where_parts.append(f'{table_alias}.{col} = \'{value}\'')
            else:
                where_parts.append(f'{table_alias}.{col} = {value}')

    # Parameterized filters (for conditional SQL)
    param_filters = []
    for param_name, param_value in intent.parameters.items():
        if param_name in intent.filters and (intent.filters.get(param_name) is None or intent.filters.get(param_name) == ""):
            # Empty filter value - use conditional block instead
            pass
        elif param_name not in intent.filters:
            # Not a direct filter - use conditional block
            pass
        else:
            # Has a direct filter value - skip conditional
            continue

        table_alias, col = _resolve_field(param_name, relationships, anchor_schema.name)
        if table_alias and col:
            # Create parameter definition
            param_defs.append({
                "position": param_position,
                "name": param_name,
                "is_input": True,
                "data_type": _infer_data_type(param_value) if param_value else "Object",
                "is_list": False,
                "direction": "IN"
            })
            # Conditional SQL block
            param_filters.append(f'<{{?{param_name}}}>?<{{ AND {table_alias}.{col} = ?{param_name} }}>')
            param_position += 1

    where_clause = ""
    if where_parts or param_filters:
        all_where = where_parts + param_filters
        where_clause = "WHERE " + " AND ".join(all_where)

    # ORDER BY
    order_by = _build_order_by(intent, relationships, anchor_schema.name)

    # Assemble final SQL
    sql = f"SELECT {', '.join(select_parts)}\n{from_clause}\n"
    if join_clauses:
        sql += "\n" + "\n".join(join_clauses)
    if where_clause:
        sql += f"\n{where_clause}"
    if order_by:
        sql += f"\nORDER BY {order_by}"

    # Add remaining parameter definitions
    for pf in intent.parameters:
        if pf not in [p["name"] for p in param_defs]:
            param_defs.append({
                "position": param_position,
                "name": pf,
                "is_input": True,
                "data_type": _infer_data_type(intent.parameters[pf]),
                "is_list": False,
                "direction": "IN"
            })
            param_position += 1

    return BuiltQuery(
        sql=sql,
        parameters=param_defs,
        dialect=dialect,
        anchor_table=anchor_schema.name,
        join_graph=relationships,
    )


def _resolve_field(field: str, relationships: List[Relationship], anchor: str) -> Tuple[Optional[str], Optional[str]]:
    """Map a field name to table alias and column."""
    field_lower = field.lower()

    # Comprehensive field to (table_alias, column) mapping
    field_mapping = {
        # Container anchor fields (alias 'a')
        "containerid": ("a", "ContainerId"),
        "containername": ("a", "ContainerName"),
        "name": ("a", "Name"),
        "qty": ("a", "Qty"),
        "qty2": ("a", "Qty2"),
        "status": ("a", "Status"),
        "levelid": ("a", "LevelId"),
        "level": ("a", "LevelId"),
        "productid": ("a", "ProductId"),
        "mfgorderid": ("a", "MfgOrderId"),
        "ownerid": ("a", "OwnerId"),
        "parentcontainerid": ("a", "ParentContainerId"),
        "prioritycodeid": ("a", "PriorityCodeId"),
        "holdreasonid": ("a", "HoldReasonId"),
        "startreasonid": ("a", "StartReasonId"),
        "uomid": ("a", "UOMId"),
        "uom2id": ("a", "UOM2Id"),
        "batchid": ("a", "BatchId"),
        "bomid": ("a", "BOMId"),
        "salesorderid": ("a", "SalesOrderId"),
        "customerid": ("a", "CustomerId"),
        "duedate": ("a", "DueDate"),
        "duedategmt": ("a", "DueDateGMT"),
        "originalstartdate": ("a", "OriginalStartDate"),
        "originalstartdategmt": ("a", "OriginalStartDateGMT"),
        "factorystartdate": ("a", "FactoryStartDate"),
        "factorystartdategmt": ("a", "FactoryStartDateGMT"),
        "lastactivitydate": ("a", "LastActivityDate"),
        "lastactivitydategmt": ("a", "LastActivityDateGMT"),
        "lastcompletiondate": ("a", "LastCompletionDate"),
        "lastcompletiondategmt": ("a", "LastCompletionDateGMT"),
        "expirationdate": ("a", "ExpirationDate"),
        "expirationdategmt": ("a", "ExpirationDateGMT"),
        "plannedstartdate": ("a", "PlannedStartDate"),
        "plannedstartdategmt": ("a", "PlannedStartDateGMT"),
        "plannedqty": ("a", "PlannedQty"),
        "plannedqty2": ("a", "PlannedQty2"),
        "originalqty": ("a", "OriginalQty"),
        "originalqty2": ("a", "OriginalQty2"),
        "factorystartqty": ("a", "FactoryStartQty"),
        "factorystartqty2": ("a", "FactoryStartQty2"),
        "relativepriority": ("a", "RelativePriority"),
        "unitcount": ("a", "UnitCount"),
        "childcount": ("a", "ChildCount"),
        "containercomments": ("a", "ContainerComments"),
        "batchcomments": ("a", "BatchComments"),

        # ContainerLevel (alias 'cl')
        "levelname": ("cl", "ContainerLevelName"),
        "containerlevelname": ("cl", "ContainerLevelName"),

        # Product (alias 'p') + ProductBase (alias 'pb')
        "productname": ("p", "ProductName"),
        "productrevision": ("p", "ProductRevision"),
        "productdescription": ("p", "Description"),
        "description": ("p", "Description"),

        # MfgOrder (alias 'mo')
        "mfgordername": ("mo", "MfgOrderName"),
        "mfgordernumber": ("mo", "MfgOrderName"),

        # Owner (alias 'own')
        "ownername": ("own", "OwnerName"),

        # PriorityCode (alias 'pc')
        "prioritycodename": ("pc", "PriorityCodeName"),
        "priority": ("pc", "PriorityCodeName"),

        # HoldReason (alias 'hr')
        "holdreasonname": ("hr", "HoldReasonName"),
        "holdreason": ("hr", "HoldReasonName"),

        # StartReason (alias 'sr')
        "startreasonname": ("sr", "StartReasonName"),
        "startreason": ("sr", "StartReasonName"),

        # UOM (alias 'u')
        "uomname": ("u", "UOMName"),
        "uom": ("u", "UOMName"),

        # Batch (alias 'b')
        "batchname": ("b", "BatchName"),

        # CurrentStatus (alias 'cs')
        "currentstatusid": ("cs", "CurrentStatusId"),
        "inprocess": ("cs", "InProcess"),
        "inrework": ("cs", "InRework"),
        "lastmovedate": ("cs", "LastMoveDate"),
        "lastmovedategmt": ("cs", "LastMoveDateGMT"),
        "currentsteppass": ("cs", "CurrentStepPass"),
        "reworkloopcount": ("cs", "ReworkLoopCount"),
        "reworktotalcount": ("cs", "ReworkTotalCount"),
        "timerscount": ("cs", "TimersCount"),
        "steptxnid": ("cs", "StepEntryTxnId"),
        "lastrevtxnid": ("cs", "LastRevTxnId"),
        "lastcompletedtaskid": ("cs", "LastCompletedTaskId"),
        "lastspecpass": ("cs", "LastSpecPass"),
        "currentspecpass": ("cs", "CurrentSpecPass"),
        "looppass": ("cs", "LoopPass"),
        "inqueuetime": ("cs", "InQueueTime"),

        # ResourceDef (alias 'r' for Resource, 'ws' for Workstation, 'cr' for Carrier)
        "resourceid": ("r", "ResourceId"),
        "resourcename": ("r", "ResourceName"),
        "workstationid": ("ws", "ResourceId"),
        "workstationname": ("ws", "ResourceName"),
        "carrierid": ("cr", "ResourceId"),
        "carriername": ("cr", "ResourceName"),

        # WorkflowStep (alias 'wfs')
        "workflowstepid": ("wfs", "WorkflowStepId"),
        "workflowstepname": ("wfs", "WorkflowStepName"),
        "workflowstepsequence": ("wfs", "WorkflowStepSequence"),

        # Spec (alias 's')
        "specid": ("s", "SpecId"),
        "specname": ("s", "SpecName"),
        "specrevision": ("s", "SpecRevision"),

        # Operation (alias 'o')
        "operationid": ("o", "OperationId"),
        "operationname": ("o", "OperationName"),
        "workcenterid": ("wc", "WorkCenterId"),
        "workcentername": ("wc", "WorkCenterName"),

        # Factory (alias 'f')
        "factoryid": ("f", "FactoryId"),
        "factoryname": ("f", "FactoryName"),

        # Location (alias 'l')
        "locationid": ("l", "LocationId"),
        "locationname": ("l", "LocationName"),
    }

    if field_lower in field_mapping:
        return field_mapping[field_lower]

    # Check related tables as fallback
    for rel in relationships:
        if rel.to_table.lower() in field_lower:
            alias = _get_alias(rel.to_table)
            lookup_col = _get_lookup_column(rel.to_table)
            if lookup_col:
                return (alias, lookup_col)

    return (None, None)


def _get_alias(table: str) -> str:
    """Generate table alias."""
    aliases = {
        "CurrentStatus": "cs",
        "ResourceDef": "r",
        "WorkflowStep": "wfs",
        "Spec": "s",
        "Operation": "o",
        "WorkCenter": "wc",
        "Factory": "f",
        "Location": "l",
        "ContainerLevel": "cl",
        "Product": "p",
        "ProductBase": "pb",
        "MfgOrder": "mo",
        "Owner": "own",
        "PriorityCode": "pc",
        "HoldReason": "hr",
        "StartReason": "sr",
        "UOM": "u",
        "Batch": "b",
        "BOM": "bom",
        "TI_LotRacks": "tlr",
        "TI_Rack": "rack",
        "TI_RackType": "rt",
        "TI_RackTypeDetails": "rtd",
        "HistoryMainline": "hm",
        "HistoryDetail": "hd",
        "IssueActualsHistory": "iah",
        "Container": "c",
    }
    return aliases.get(table, table[:3].lower())


def _get_or_create_alias(table: str, alias_map: Dict, counter: Dict) -> str:
    if table in alias_map:
        return alias_map[table]
    base = _get_alias(table)
    if base in alias_map.values():
        counter[base] = counter.get(base, 0) + 1
        alias = f"{base}{counter[base]}"
    else:
        alias = base
    alias_map[table] = alias
    return alias


def _get_lookup_column(table: str) -> Optional[str]:
    """Get the display name column for a lookup table."""
    lookup_cols = {
        "ContainerLevel": "ContainerLevelName",
        "Product": "ProductName",
        "ProductBase": "ProductName",
        "MfgOrder": "MfgOrderName",
        "Owner": "OwnerName",
        "PriorityCode": "PriorityCodeName",
        "HoldReason": "HoldReasonName",
        "StartReason": "StartReasonName",
        "UOM": "UOMName",
        "Batch": "BatchName",
        "BOM": "BOMName",
        "ResourceDef": "ResourceName",
        "WorkCenter": "WorkCenterName",
        "Operation": "OperationName",
        "WorkflowStep": "WorkflowStepName",
        "Spec": "SpecName",
        "Factory": "FactoryName",
        "Location": "LocationName",
        "TI_Rack": "TI_RackName",
        "TI_RackType": "TI_RackTypeName",
    }
    return lookup_cols.get(table)


def _infer_data_type(value: Any) -> str:
    if isinstance(value, bool):
        return "Boolean"
    elif isinstance(value, int):
        return "Integer"
    elif isinstance(value, float):
        return "Fixed"
    elif isinstance(value, str):
        # Check if it looks like an ID (36 chars, hex)
        if len(value) == 36 and all(c in "0123456789abcdefABCDEF-" for c in value):
            return "Object"
        return "String"
    return "String"


def _build_order_by(intent: QueryIntent, relationships: List[Relationship], anchor: str) -> str:
    """Build ORDER BY clause."""
    # Default: order by name if available
    for rel in relationships:
        if rel.to_table in ("ContainerLevel", "Product", "MfgOrder", "Operation"):
            alias = _get_alias(rel.to_table)
            lookup = _get_lookup_column(rel.to_table)
            if lookup:
                return f"{alias}.{lookup}"
    return f"a.{anchor}Name" if anchor != "Container" else "a.ContainerName"


# ============================================================================
# STEP 7: TEST & VALIDATE
# ============================================================================

def test_query(
    built_query: BuiltQuery,
    mcp_client: MCPClient,
    test_params: Dict[str, Any] = None
) -> Tuple[bool, str, Any]:
    """
    Step 7: Execute query via query_adhoc to validate.
    """
    if test_params is None:
        test_params = {}

    # Provide defaults for required params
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

    # Replace parameters in SQL for query_adhoc
    test_sql = built_query.sql
    for param_name, param_value in test_params.items():
        placeholder = f"?{param_name}"
        if isinstance(param_value, str):
            escaped = param_value.replace("'", "''")
            test_sql = test_sql.replace(placeholder, f"'{escaped}'")
        else:
            test_sql = test_sql.replace(placeholder, str(param_value))

    # Remove conditional blocks for testing
    test_sql = re.sub(r'<\{[^}]+\}>\?<\{[^}]+\}>', '', test_sql)

    result = mcp_client.call_tool("query_adhoc", {"query_text": test_sql})

    if not result.ok:
        return False, result.error, None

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
        return True, "Query executed successfully but returned 0 rows (may need real parameters)", data

    return True, f"Query validated: {row_count} rows returned", data


# ============================================================================
# MAIN PIPELINE ORCHESTRATOR
# ============================================================================

class QueryPipeline:
    """Orchestrates the complete query building flow."""

    def __init__(self, mcp_client: MCPClient, config: Dict[str, Any] = None):
        self.mcp_client = mcp_client
        self.config = config or load_config()

    def build_from_question(self, question: str) -> Dict[str, Any]:
        """Run the complete pipeline from natural language question."""
        logger.info(f"Starting query pipeline for: {question}")

        # Step 1: Understand question
        intent = understand_question(question, self.mcp_client, self.config)
        logger.info(f"Intent: {intent.query_type.value}, Anchor: {intent.anchor_entity}")

        # Step 2: Find anchor table
        anchor_schema = find_anchor_table(intent.anchor_entity, self.mcp_client)
        logger.info(f"Anchor table: {anchor_schema.name} (PK: {anchor_schema.primary_key})")

        # Step 3: Map relationships
        relationships = map_relationships(anchor_schema, intent, self.mcp_client)
        logger.info(f"Discovered {len(relationships)} relationships")

        # Step 4: Find existing queries
        existing_queries = find_existing_queries(intent.anchor_entity, intent, self.mcp_client)
        logger.info(f"Found {len(existing_queries)} reference queries")

        # Step 5: Build query
        built_query = build_query(anchor_schema, relationships, existing_queries, intent, self.config)
        logger.info(f"Built query with {len(built_query.parameters)} parameters")

        # Step 6: Parameters already defined in build_query

        # Step 7: Test query
        test_ok, test_msg, test_data = test_query(built_query, self.mcp_client)
        logger.info(f"Test result: {test_msg}")

        return {
            "intent": {
                "query_type": intent.query_type.value,
                "anchor_entity": intent.anchor_entity,
                "display_fields": intent.display_fields,
                "filters": intent.filters,
                "parameters": intent.parameters,
            },
            "anchor_table": {
                "name": anchor_schema.name,
                "primary_key": anchor_schema.primary_key,
                "columns_count": len(anchor_schema.columns),
            },
            "relationships": [
                {
                    "from": f"{r.from_table}.{r.from_column}",
                    "to": f"{r.to_table}.{r.to_column}",
                    "join_type": r.join_type,
                    "required": r.is_required,
                }
                for r in relationships
            ],
            "reference_queries": [eq.name for eq in existing_queries],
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


# ============================================================================
# CONVENIENCE FUNCTION (SYNC)
# ============================================================================

def run_query_pipeline(question: str, mcp_client: MCPClient, config: Dict[str, Any] = None) -> Dict[str, Any]:
    """Entry point for the agent to use - synchronous version."""
    pipeline = QueryPipeline(mcp_client, config)
    return pipeline.build_from_question(question)


if __name__ == "__main__":
    # Quick test
    from opcenter_mvp.mcp_client import MCPClient

    config = load_config()
    mcp = MCPClient(config)
    mcp.start()

    result = run_query_pipeline(
        "which container is in which rack",
        mcp,
        config
    )
    print(json.dumps(result, indent=2, default=str))

    mcp.stop()