"""
Pydantic models for MCP tool inputs and outputs.
These will be generated/updated by the tool registry generator.
"""
from typing import Any, Dict, List, Optional, Union
from pydantic import BaseModel, Field
from enum import Enum


class ToolCategory(str, Enum):
    CDO = "cdo"
    CLF = "clf"
    FUNCTION = "function"
    QUERY = "query"
    TABLE = "table"
    API = "api"
    MODELING = "modeling"
    ENUM = "enum"
    GLOBAL = "global"
    TRANSACTION_LOG = "transaction_log"
    JOB = "job"
    DOCUMENT = "document"
    DESIGNER = "designer"


class ToolSideEffect(str, Enum):
    READ = "read"
    WRITE = "write"
    EXECUTE = "execute"


# Base models for tool I/O
class BaseToolInput(BaseModel):
    """Base class for all tool inputs."""
    pass


class FlexibleDict(BaseModel):
    """A flexible dict that accepts any JSON-serializable value."""
    model_config = {"extra": "allow"}

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls()
        if isinstance(obj, dict):
            return super().model_validate(obj, **kwargs)
        if isinstance(obj, list):
            # Wrap list in a dict with a standard key
            return cls(data=obj)
        # For any other type, wrap it
        return cls(value=obj)


class BaseToolOutput(FlexibleDict):
    """Base class for all tool outputs - accepts dict, list, or None."""
    pass


# CDO Tools
class GetCdoInput(BaseToolInput):
    name: str = Field(..., description="CDO name (e.g., 'Container', 'MoveIn', 'Product')")
    include_description: bool = Field(True, description="Include description field")


class GetCdoOutput(BaseToolOutput):
    cdo: str
    parent: Optional[str] = None
    description: Optional[str] = None
    table_name: Optional[str] = None
    is_abstract: bool = False
    usage_flags: List[str] = []

    @property
    def name(self) -> str:
        return self.cdo


class SearchCdosInput(BaseToolInput):
    pattern: str = Field(..., description="Search pattern (e.g., 'Container', 'Move%', '%Data%')")
    include_description: bool = Field(True, description="Also search in description field")
    names_only: bool = Field(False, description="Return only CDO names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class SearchCdosOutput(BaseToolOutput):
    results: List[Dict[str, Any]]
    total: int


class GetCdoHierarchyInput(BaseToolInput):
    name: str = Field(..., description="CDO name")


class GetCdoHierarchyOutput(BaseToolOutput):
    cdo: str
    ancestors: List[str] = []
    children: List[str] = []
    depth: int = 0


class GetCdoFieldsInput(BaseToolInput):
    name: str = Field(..., description="CDO name")
    include_inherited: bool = Field(False, description="Include fields from parent CDOs")
    fields_only: bool = Field(False, description="Return only field name, type, is_list, is_inherited")
    include_methods: bool = Field(True, description="Include event/method bindings for each field")


class GetCdoFieldsOutput(BaseToolOutput):
    # MCP returns list directly
    fields: List[Dict[str, Any]] = []
    count: int = 0

    @classmethod
    def __pydantic_init_subclass__(cls, **kwargs):
        super().__pydantic_init_subclass__(**kwargs)

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(fields=obj, count=len(obj))
        return super().model_validate(obj, **kwargs)


class GetCdoMethodsInput(BaseToolInput):
    name: str = Field(..., description="CDO name")
    include_inherited: bool = Field(False, description="Include methods from parent CDOs")
    include_field_methods: bool = Field(False, description="Include field-level methods")


class GetCdoMethodsOutput(BaseToolOutput):
    methods: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(methods=obj)
        elif isinstance(obj, dict) and "methods" in obj:
            return cls(methods=obj["methods"])
        return super().model_validate(obj, **kwargs)


class GetCdoToTableMappingInput(BaseToolInput):
    class_name: str = Field(..., description="Class/CDO name")


class GetCdoToTableMappingOutput(BaseToolOutput):
    class_name: str = Field(..., alias="class")
    mapping: List[Dict[str, Any]] = []

    @property
    def table_name(self) -> str:
        if self.mapping and isinstance(self.mapping[0], dict):
            return self.mapping[0].get("table_name", "")
        return ""


class GetCdosByTableInput(BaseToolInput):
    table_name: str = Field(..., description="Database table name")


class GetCdosByTableOutput(BaseToolOutput):
    cdos: List[str] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(cdos=obj)
        return super().model_validate(obj, **kwargs)


class GetAbstractCdosInput(BaseToolInput):
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum number of results")


class GetAbstractCdosOutput(BaseToolOutput):
    cdos: List[Dict[str, Any]] = []


class GetRootCdosInput(BaseToolInput):
    pass


class GetRootCdosOutput(BaseToolOutput):
    cdos: List[Dict[str, Any]] = []


class GetCdoInheritanceTreeInput(BaseToolInput):
    root_cdo: Optional[str] = Field("BaseObject", description="Starting CDO")
    max_depth: int = Field(2, description="Maximum depth")


class GetCdoInheritanceTreeOutput(BaseToolOutput):
    tree: Dict[str, Any]


class QueryCdoInfoInput(BaseToolInput):
    cdo_name: str = Field(..., description="Name of CDO to query")


class QueryCdoInfoOutput(BaseToolOutput):
    cdo_name: str
    cdo_def_id: int
    parent_cdo: Optional[str] = None
    usage_flags: List[str] = []
    has_maint_cdo: bool = False
    maint_cdo_name: Optional[str] = None
    has_changes_cdo: bool = False
    changes_cdo_name: Optional[str] = None
    has_revision: bool = False
    revision_cdo_name: Optional[str] = None
    storage_category: Optional[str] = None
    needs_table: bool = False
    table_name: Optional[str] = None
    table_creation_options: Dict[str, Any] = {}


class FindCdoReferencesInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    category: Optional[str] = Field(None, description="Filter: children, fields, events, params")
    count_only: bool = Field(False, description="Return only counts")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum results per category")


class FindCdoReferencesOutput(BaseToolOutput):
    cdo: str
    references: Dict[str, Any] = {}


class FindFieldReferencesInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    field_name: str = Field(..., description="Field name")
    category: Optional[str] = Field(None, description="Filter: clfs or queries")
    count_only: bool = Field(False, description="Return only counts")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum results per category")


class FindFieldReferencesOutput(BaseToolOutput):
    references: Dict[str, Any] = {}


# CLF Tools
class GetClfInput(BaseToolInput):
    clf_name: str = Field(..., description="CLF name (e.g., 'MoveIn_Execute', 'ShopFloor_AfterCommit')")
    include_code: bool = Field(True, description="Include pseudo-code generation")
    include_description: bool = Field(True, description="Include description fields")


class GetClfOutput(BaseToolOutput):
    clf_name: str = ""
    clf_type: str = ""
    description: Optional[str] = None
    clf_code: Optional[str] = Field(default=None, alias="code")
    functions: List[str] = []

    @property
    def code(self) -> Optional[str]:
        return self.clf_code


class SearchClfsInput(BaseToolInput):
    pattern: str = Field(..., description="Search pattern (e.g., 'MoveIn%', '%Execute%')")
    clf_type: Optional[str] = Field(None, description="Filter by CLF type")
    include_description: bool = Field(True, description="Also search in description field")
    names_only: bool = Field(False, description="Return only CLF names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class SearchClfsOutput(BaseToolOutput):
    results: List[Dict[str, Any]] = []
    total: int = 0

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(results=obj, total=len(obj))
        return super().model_validate(obj, **kwargs)


class GetCdoMethodInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name (e.g., 'MoveIn', 'Container')")
    method_name: str = Field(..., description="Method name (from CLFEventMap.Name)")
    include_code: bool = Field(True, description="Include CLF pseudo-code")
    include_description: bool = Field(True, description="Include description fields")


class GetCdoMethodOutput(BaseToolOutput):
    method_name: str
    event_name: str
    clf_name: str
    code: Optional[str] = None


class GetEventClfsInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    event_name: str = Field(..., description="Event name (e.g., 'Initialize', 'Execute', 'Validate')")
    include_inherited: bool = Field(False, description="Include CLFs from parent CDOs")


class GetEventClfsOutput(BaseToolOutput):
    methods: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(methods=obj)
        return super().model_validate(obj, **kwargs)


class GetEventHandlersInput(BaseToolInput):
    event_name: Optional[str] = Field(None, description="Event name")
    cdo_name: Optional[str] = Field(None, description="Filter by CDO name")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum number of results")


class GetEventHandlersOutput(BaseToolOutput):
    handlers: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(handlers=obj)
        return super().model_validate(obj, **kwargs)


class GetClfExecutionFlowInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    method_name: str = Field(..., description="Method name (CLFEventMap.Name)")
    max_depth: int = Field(2, description="Maximum depth to trace")


class GetClfExecutionFlowOutput(BaseToolOutput):
    cdo: str = ""
    method: str = ""
    depth: int = 0
    execution_flow: Dict[str, Any] = Field(default_factory=dict, alias="flow")
    clfs: List[Dict[str, Any]] = []
    clf: Optional[str] = None
    event: Optional[str] = None

    @property
    def flow(self) -> Dict[str, Any]:
        return self.execution_flow


class FindClfTriggersInput(BaseToolInput):
    clf_name: str = Field(..., description="CLF name")
    trigger_type: Optional[str] = Field(None, description="Filter: events or derived")
    count_only: bool = Field(False, description="Return only counts")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum number of results")


class FindClfTriggersOutput(BaseToolOutput):
    triggers: Dict[str, Any]


class FindSimilarClfsInput(BaseToolInput):
    clf_name: str = Field(..., description="CLF name to compare")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(20, description="Maximum results")


class FindSimilarClfsOutput(BaseToolOutput):
    similar_clfs: Dict[str, Any] = {}


class ValidateClfInput(BaseToolInput):
    clf_code: str = Field(..., description="The CLF code body to validate (no wrapper)")


class ValidateClfOutput(BaseToolOutput):
    valid: bool
    error_count: int
    warning_count: int
    errors: List[Dict[str, Any]] = []
    warnings: List[Dict[str, Any]] = []
    summary: str


# Function Tools
class GetFunctionsInput(BaseToolInput):
    names: str = Field(..., description="Function name(s) - single or comma-separated")
    include_description: bool = Field(True, description="Include description fields")
    include_parameters: bool = Field(True, description="Include parameter definitions")


class GetFunctionsOutput(BaseToolOutput):
    functions: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(functions=obj)
        return super().model_validate(obj, **kwargs)


class SearchFunctionsInput(BaseToolInput):
    pattern: str = Field(..., description="Search pattern (e.g., 'Get%', '%Container%')")
    type_name: Optional[str] = Field(None, description="Filter by function type")
    include_description: bool = Field(True, description="Also search in description field")
    names_only: bool = Field(False, description="Return only function names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class SearchFunctionsOutput(BaseToolOutput):
    results: List[Dict[str, Any]] = []
    total: int = 0

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(results=obj, total=len(obj))
        return super().model_validate(obj, **kwargs)


class GetFunctionTypesInput(BaseToolInput):
    pass


class GetFunctionTypesOutput(BaseToolOutput):
    function_types: List[Dict[str, Any]] = []


class GetClfsByFunctionInput(BaseToolInput):
    names: str = Field(..., description="Comma-separated function names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum number of results")


class GetClfsByFunctionOutput(BaseToolOutput):
    clfs: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(clfs=obj)
        return super().model_validate(obj, **kwargs)


# Query Tools
class GetQueryInput(BaseToolInput):
    name: str = Field(..., description="Query name")
    include_description: bool = Field(True, description="Include description field")
    include_sql: bool = Field(True, description="Include SQL text")
    include_parameters: bool = Field(True, description="Include parameter definitions")


class GetQueryOutput(BaseToolOutput):
    name: str
    query_type: str
    description: Optional[str] = None
    sql: Optional[str] = None
    parameters: List[Dict[str, Any]] = []


class SearchQueriesInput(BaseToolInput):
    pattern: str = Field(..., description="Search pattern (e.g., 'Get%', '%Container%')")
    type_name: Optional[str] = Field(None, description="Filter by query type")
    include_description: bool = Field(True, description="Also search in description field")
    names_only: bool = Field(False, description="Return only query names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class SearchQueriesOutput(BaseToolOutput):
    results: List[Dict[str, Any]] = []
    total: int = 0

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(results=obj, total=len(obj))
        return super().model_validate(obj, **kwargs)


class GetQueryOutput(BaseToolOutput):
    name: str
    query_type: str
    description: Optional[str] = None
    sql: Optional[str] = None
    parameters: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(name="", query_type="")
        return super().model_validate(obj, **kwargs)


class GetQueriesByTableInput(BaseToolInput):
    table_name: str = Field(..., description="Table name to search for in query SQL")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class GetQueriesByTableOutput(BaseToolOutput):
    queries: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(queries=obj)
        return super().model_validate(obj, **kwargs)


class QueryAdhocInput(BaseToolInput):
    query_text: str = Field(..., description="SQL query text")
    parameters_json: Optional[str] = Field(None, description="Optional JSON array of parameters")
    max_rows: Optional[int] = Field(None, description="Maximum rows to return")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class QueryAdhocOutput(BaseToolOutput):
    rows: List[Dict[str, Any]] = []
    columns: List[str] = []
    row_count: int = 0
    truncated: bool = False

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls()
        if isinstance(obj, dict) and obj.get("row_count") is None:
            obj = obj.copy()
            obj["row_count"] = 0
        return super().model_validate(obj, **kwargs)


class QueryAdvancedInput(BaseToolInput):
    query_name: str = Field(..., description="Name of the query")
    query_type: str = Field("system", description="'system' for Designer queries, 'user' for user queries")
    parameters_json: Optional[str] = Field(None, description="Optional JSON array of parameters")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class QueryAdvancedOutput(BaseToolOutput):
    rows: List[Dict[str, Any]] = []
    columns: List[str] = []
    row_count: int = 0

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls()
        return super().model_validate(obj, **kwargs)


# Table Tools
class GetTableSchemaInput(BaseToolInput):
    table_name: str = Field(..., description="Database table name")
    include_columns: bool = Field(True, description="Include column definitions")
    include_indexes: bool = Field(True, description="Include index definitions")
    columns_full: bool = Field(True, description="Include full column details")
    indexes_full: bool = Field(True, description="Include full index definitions")


class GetTableSchemaOutput(BaseToolOutput):
    table_name: str = ""
    columns: List[Dict[str, Any]] = []
    indexes: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, dict) and "columns" in obj:
            return super().model_validate(obj, **kwargs)
        return super().model_validate(obj, **kwargs)


class SearchTablesInput(BaseToolInput):
    pattern: str = Field(..., description="Search pattern (e.g., 'Container%', '%History%')")
    names_only: bool = Field(False, description="Return only table names")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(50, description="Maximum number of results")


class SearchTablesOutput(BaseToolOutput):
    results: List[Dict[str, Any]] = []
    total: int = 0

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(results=obj, total=len(obj))
        return super().model_validate(obj, **kwargs)


class GetTableTypesInput(BaseToolInput):
    pass


class GetTableTypesOutput(BaseToolOutput):
    table_types: List[Dict[str, Any]] = []


class GetTableCategoriesInput(BaseToolInput):
    pass


class GetTableCategoriesOutput(BaseToolOutput):
    categories: List[str] = []


class GetTablesByCategoryInput(BaseToolInput):
    category_name: str = Field(..., description="Category name/description")
    offset: int = Field(0, description="Number of results to skip")
    limit: int = Field(100, description="Maximum number of results")


class GetTablesByCategoryOutput(BaseToolOutput):
    tables: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(tables=obj)
        return super().model_validate(obj, **kwargs)


class GetFieldToColumnMappingInput(BaseToolInput):
    class_name: str = Field(..., description="Class/CDO name")
    field_name: str = Field(..., description="Field name")


class GetFieldToColumnMappingOutput(BaseToolOutput):
    mapping: Dict[str, Any] = {}


# API Tools
class ListOpcenterApisInput(BaseToolInput):
    filter: Optional[str] = Field(None, description="Optional pattern to filter by")


class ListOpcenterApisOutput(BaseToolOutput):
    apis: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(apis=obj)
        return super().model_validate(obj, **kwargs)


class GetOpcenterApiInfoInput(BaseToolInput):
    api_name: str = Field(..., description="Name of the API (e.g., 'TI_RackIn')")


class GetOpcenterApiInfoOutput(BaseToolOutput):
    api_info: Dict[str, Any] = {}


class BuildOpcenterApiRequestInput(BaseToolInput):
    api_name: str = Field(..., description="API name (e.g., 'TI_RackIn')")
    params_json: str = Field(..., description="JSON string of flat parameters")
    extra_fields_json: Optional[str] = Field(None, description="Optional JSON string of extra fields to merge")


class BuildOpcenterApiRequestOutput(BaseToolOutput):
    request_json: Dict[str, Any]


class ExecuteOpcenterApiInput(BaseToolInput):
    api_name: str = Field(..., description="API name")
    params_json: Optional[str] = Field(None, description="JSON string of flat parameters")
    extra_fields_json: Optional[str] = Field(None, description="Optional extra fields to merge")
    raw_json: Optional[str] = Field(None, description="Raw JSON to send directly")
    dry_run: bool = Field(False, description="If True, build JSON but don't send")
    server: Optional[str] = Field(None, description="Server name from config")


class ExecuteOpcenterApiOutput(BaseToolOutput):
    success: bool
    request_json: Dict[str, Any]
    scenario_used: Optional[str] = None
    response: Optional[Dict[str, Any]] = None
    completion_message: Optional[str] = None
    learned: bool = False
    error: Optional[str] = None


class GetOpcenterApiStatsInput(BaseToolInput):
    pass


class GetOpcenterApiStatsOutput(BaseToolOutput):
    stats: Dict[str, Any] = {}


class SaveOpcenterApiExampleInput(BaseToolInput):
    api_name: str
    scenario_name: str
    description: str
    params_json: str
    example_input_json: str
    example_output_json: str


class SaveOpcenterApiExampleOutput(BaseToolOutput):
    success: bool
    saved_to: str


# Modeling Tools
class ModelingCreateInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name (e.g., 'Factory', 'Product')")
    data_json: str = Field(..., description="JSON string with entity data including Name")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingCreateOutput(BaseToolOutput):
    success: bool
    entity: Optional[Dict[str, Any]] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(success=False)
        return super().model_validate(obj, **kwargs)


class ModelingGetInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    name: str = Field(..., description="Entity name")
    revision: Optional[str] = Field(None, description="Specific revision number")
    use_ror: bool = Field(False, description="Use Revision of Record")
    select: Optional[str] = Field(None, description="Comma-separated fields to return")
    expand: Optional[str] = Field(None, description="Comma-separated related entities to include")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingGetOutput(BaseToolOutput):
    entity: Optional[Dict[str, Any]] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls()
        return super().model_validate(obj, **kwargs)


class ModelingListInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    filter: Optional[str] = Field(None, description="OData $filter expression")
    select: Optional[str] = Field(None, description="Comma-separated fields to return")
    expand: Optional[str] = Field(None, description="Comma-separated related entities")
    orderby: Optional[str] = Field(None, description="Sort order")
    top: Optional[int] = Field(None, description="Maximum number of results")
    skip: Optional[int] = Field(None, description="Number of records to skip")
    count: bool = Field(False, description="Include total count")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingListOutput(BaseToolOutput):
    entities: List[Dict[str, Any]] = []
    total_count: Optional[int] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(entities=obj)
        return super().model_validate(obj, **kwargs)


class ModelingUpdateInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    name: str = Field(..., description="Entity name to update")
    data_json: str = Field(..., description="JSON string with fields to update")
    revision: Optional[str] = Field(None, description="Specific revision")
    sync: bool = Field(False, description="Create if not exists (upsert)")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingUpdateOutput(BaseToolOutput):
    success: bool
    entity: Optional[Dict[str, Any]] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(success=False)
        return super().model_validate(obj, **kwargs)


class ModelingDeleteInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    name: str = Field(..., description="Entity name to delete")
    delete_all_revisions: bool = Field(False, description="Delete all revisions")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingDeleteOutput(BaseToolOutput):
    success: bool

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(success=False)
        return super().model_validate(obj, **kwargs)


class ModelingCreateRevisionInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    data_json: str = Field(..., description="JSON string with Name, Revision, and optional fields")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingCreateRevisionOutput(BaseToolOutput):
    success: bool
    entity: Optional[Dict[str, Any]] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(success=False)
        return super().model_validate(obj, **kwargs)


class ModelingPerformEventInput(BaseToolInput):
    cdo_name: str = Field(..., description="CDO name")
    name: str = Field(..., description="Entity name")
    event_name: str = Field(..., description="Event to perform")
    data_json: Optional[str] = Field(None, description="Optional JSON string with event payload")
    dry_run: bool = Field(False, description="If True, show request details without executing")


class ModelingPerformEventOutput(BaseToolOutput):
    success: bool
    result: Optional[Dict[str, Any]] = None

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if obj is None:
            return cls(success=False)
        return super().model_validate(obj, **kwargs)


# Enum Tools
class ListAvailableEnumsInput(BaseToolInput):
    pass


class ListAvailableEnumsOutput(BaseToolOutput):
    enums: List[str] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(enums=obj)
        return super().model_validate(obj, **kwargs)


class ListEnumsInput(BaseToolInput):
    enum_name: str = Field(..., description="Enum table name")


class ListEnumsOutput(BaseToolOutput):
    values: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(values=obj)
        return super().model_validate(obj, **kwargs)


# Global Search & Stats
class GlobalSearchInput(BaseToolInput):
    keyword: str = Field(..., description="Search keyword")
    entity_types: Optional[str] = Field(None, description="Comma-separated: cdo,clf,function,query,table,clf_content,query_content")
    count_only: bool = Field(False, description="Return only counts per category")
    names_only: bool = Field(False, description="Return only names per category")
    offset: int = Field(0, description="Number of results to skip per entity type")
    limit: int = Field(20, description="Maximum results per entity type")


class GlobalSearchOutput(BaseToolOutput):
    results: Dict[str, Any] = {}


class GetStatisticsInput(BaseToolInput):
    pass


class GetStatisticsOutput(BaseToolOutput):
    statistics: Dict[str, Any] = {}


# Transaction Log Tools
class AnalyzeTransactionLogInput(BaseToolInput):
    file_path: str = Field(..., description="Absolute path to transaction log file")
    include_request: bool = Field(True, description="Include request XML")
    include_response: bool = Field(True, description="Include response XML")
    include_trace: bool = Field(False, description="Include execution trace")
    trace_limit: int = Field(500, description="Max trace entries")


class AnalyzeTransactionLogOutput(BaseToolOutput):
    analysis: Dict[str, Any] = {}


class SearchTransactionLogInput(BaseToolInput):
    file_path: str = Field(..., description="Absolute path to transaction log file")
    clf_name: Optional[str] = Field(None, description="Trace a specific CLF")
    function_name: Optional[str] = Field(None, description="Filter by function name")
    parameter_pattern: Optional[str] = Field(None, description="Filter by parameter name pattern")
    value_pattern: Optional[str] = Field(None, description="Filter by value pattern")
    include_nested: bool = Field(False, description="Include nested CLF/CDO executions")
    limit: int = Field(100, description="Max results")


class SearchTransactionLogOutput(BaseToolOutput):
    results: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(results=obj)
        return super().model_validate(obj, **kwargs)


class CompareTransactionLogsInput(BaseToolInput):
    log_path_1: str = Field(..., description="Path to first transaction log")
    log_path_2: str = Field(..., description="Path to second transaction log")


class CompareTransactionLogsOutput(BaseToolOutput):
    comparison: Dict[str, Any] = {}


# Document Tools
class ParseCdDocumentInput(BaseToolInput):
    document_path: str = Field(..., description="Absolute path to .docx file")
    content_types: List[str] = Field(default_factory=lambda: ["all"], description="Types: cdos, clfs, queries, mappings, all")
    offset: int = Field(0, description="Skip first N items per type")
    limit: int = Field(10, description="Max items per type")
    brief: bool = Field(False, description="Return brief summaries only")


class ParseCdDocumentOutput(BaseToolOutput):
    parsed: Dict[str, Any] = {}


# Designer Tools
class GetDesignerConfigStatusInput(BaseToolInput):
    pass


class GetDesignerConfigStatusOutput(BaseToolOutput):
    status: Dict[str, Any] = {}


# Job Tools
class GetJobStatusInput(BaseToolInput):
    job_id: str = Field(..., description="The job identifier")


class GetJobStatusOutput(BaseToolOutput):
    status: Dict[str, Any] = {}


class GetJobResultInput(BaseToolInput):
    job_id: str = Field(..., description="The job identifier")
    delete_after: bool = Field(False, description="Remove job from memory after retrieval")


class GetJobResultOutput(BaseToolOutput):
    result: Dict[str, Any] = {}


class ListJobsInput(BaseToolInput):
    job_type: Optional[str] = Field(None, description="Filter by job type")
    status: Optional[str] = Field(None, description="Filter by status")
    limit: int = Field(50, description="Maximum jobs to return")


class ListJobsOutput(BaseToolOutput):
    jobs: List[Dict[str, Any]] = []

    @classmethod
    def model_validate(cls, obj: Any, **kwargs):
        if isinstance(obj, list):
            return cls(jobs=obj)
        return super().model_validate(obj, **kwargs)


# Tool metadata
class ToolMetadata(BaseModel):
    """Complete metadata for a registered MCP tool."""
    name: str
    category: ToolCategory
    side_effect: ToolSideEffect
    description: str
    input_model: str  # Pydantic model class name
    output_model: str  # Pydantic model class name
    latency_p50_ms: int
    latency_p99_ms: int
    estimated_output_tokens: int
    parallel_safe: bool
    cacheable: bool
    requires_auth: bool
    dry_run_supported: bool
    # Enhanced capability fields (from domain_rules.yaml)
    related_entities: List[str] = []
    example_questions: List[str] = []
    tool_dependencies: List[str] = []
    similar_tools: List[str] = []
    contraindications: str = ""


# Registry of all tool input/output models
TOOL_IO_MODELS = {
    # CDO
    "get_cdo": (GetCdoInput, GetCdoOutput),
    "search_cdos": (SearchCdosInput, SearchCdosOutput),
    "get_cdo_hierarchy": (GetCdoHierarchyInput, GetCdoHierarchyOutput),
    "get_cdo_fields": (GetCdoFieldsInput, GetCdoFieldsOutput),
    "get_cdo_methods": (GetCdoMethodsInput, GetCdoMethodsOutput),
    "get_cdo_to_table_mapping": (GetCdoToTableMappingInput, GetCdoToTableMappingOutput),
    "get_cdos_by_table": (GetCdosByTableInput, GetCdosByTableOutput),
    "get_abstract_cdos": (GetAbstractCdosInput, GetAbstractCdosOutput),
    "get_root_cdos": (GetRootCdosInput, GetRootCdosOutput),
    "get_cdo_inheritance_tree": (GetCdoInheritanceTreeInput, GetCdoInheritanceTreeOutput),
    "query_cdo_info": (QueryCdoInfoInput, QueryCdoInfoOutput),
    "find_cdo_references": (FindCdoReferencesInput, FindCdoReferencesOutput),
    "find_field_references": (FindFieldReferencesInput, FindFieldReferencesOutput),
    # CLF
    "get_clf": (GetClfInput, GetClfOutput),
    "search_clfs": (SearchClfsInput, SearchClfsOutput),
    "get_cdo_method": (GetCdoMethodInput, GetCdoMethodOutput),
    "get_event_clfs": (GetEventClfsInput, GetEventClfsOutput),
    "get_event_handlers": (GetEventHandlersInput, GetEventHandlersOutput),
    "get_clf_execution_flow": (GetClfExecutionFlowInput, GetClfExecutionFlowOutput),
    "find_clf_triggers": (FindClfTriggersInput, FindClfTriggersOutput),
    "find_similar_clfs": (FindSimilarClfsInput, FindSimilarClfsOutput),
    "validate_clf": (ValidateClfInput, ValidateClfOutput),
    # Functions
    "get_functions": (GetFunctionsInput, GetFunctionsOutput),
    "search_functions": (SearchFunctionsInput, SearchFunctionsOutput),
    "get_function_types": (GetFunctionTypesInput, GetFunctionTypesOutput),
    "get_clfs_by_function": (GetClfsByFunctionInput, GetClfsByFunctionOutput),
    # Queries
    "get_query": (GetQueryInput, GetQueryOutput),
    "search_queries": (SearchQueriesInput, SearchQueriesOutput),
    "get_queries_by_table": (GetQueriesByTableInput, GetQueriesByTableOutput),
    "query_adhoc": (QueryAdhocInput, QueryAdhocOutput),
    "query_advanced": (QueryAdvancedInput, QueryAdvancedOutput),
    # Tables
    "get_table_schema": (GetTableSchemaInput, GetTableSchemaOutput),
    "search_tables": (SearchTablesInput, SearchTablesOutput),
    "get_table_types": (GetTableTypesInput, GetTableTypesOutput),
    "get_table_categories": (GetTableCategoriesInput, GetTableCategoriesOutput),
    "get_tables_by_category": (GetTablesByCategoryInput, GetTablesByCategoryOutput),
    "get_field_to_column_mapping": (GetFieldToColumnMappingInput, GetFieldToColumnMappingOutput),
    # APIs
    "list_opcenter_apis": (ListOpcenterApisInput, ListOpcenterApisOutput),
    "get_opcenter_api_info": (GetOpcenterApiInfoInput, GetOpcenterApiInfoOutput),
    "build_opcenter_api_request": (BuildOpcenterApiRequestInput, BuildOpcenterApiRequestOutput),
    "execute_opcenter_api": (ExecuteOpcenterApiInput, ExecuteOpcenterApiOutput),
    "get_opcenter_api_stats": (GetOpcenterApiStatsInput, GetOpcenterApiStatsOutput),
    "save_opcenter_api_example": (SaveOpcenterApiExampleInput, SaveOpcenterApiExampleOutput),
    # Modeling
    "modeling_create": (ModelingCreateInput, ModelingCreateOutput),
    "modeling_get": (ModelingGetInput, ModelingGetOutput),
    "modeling_list": (ModelingListInput, ModelingListOutput),
    "modeling_update": (ModelingUpdateInput, ModelingUpdateOutput),
    "modeling_delete": (ModelingDeleteInput, ModelingDeleteOutput),
    "modeling_create_revision": (ModelingCreateRevisionInput, ModelingCreateRevisionOutput),
    "modeling_perform_event": (ModelingPerformEventInput, ModelingPerformEventOutput),
    # Enums
    "list_available_enums": (ListAvailableEnumsInput, ListAvailableEnumsOutput),
    "list_enums": (ListEnumsInput, ListEnumsOutput),
    # Global
    "global_search": (GlobalSearchInput, GlobalSearchOutput),
    "get_statistics": (GetStatisticsInput, GetStatisticsOutput),
    # Transaction Log
    "analyze_transaction_log": (AnalyzeTransactionLogInput, AnalyzeTransactionLogOutput),
    "search_transaction_log": (SearchTransactionLogInput, SearchTransactionLogOutput),
    "compare_transaction_logs": (CompareTransactionLogsInput, CompareTransactionLogsOutput),
    # Document
    "parse_cd_document": (ParseCdDocumentInput, ParseCdDocumentOutput),
    # Designer
    "get_designer_config_status": (GetDesignerConfigStatusInput, GetDesignerConfigStatusOutput),
    # Jobs
    "get_job_status": (GetJobStatusInput, GetJobStatusOutput),
    "get_job_result": (GetJobResultInput, GetJobResultOutput),
    "list_jobs": (ListJobsInput, ListJobsOutput),
}


def get_tool_io_models(tool_name: str) -> tuple[type[BaseToolInput], type[BaseToolOutput]]:
    """Get the input/output model classes for a tool."""
    if tool_name not in TOOL_IO_MODELS:
        raise ValueError(f"Unknown tool: {tool_name}")
    return TOOL_IO_MODELS[tool_name]