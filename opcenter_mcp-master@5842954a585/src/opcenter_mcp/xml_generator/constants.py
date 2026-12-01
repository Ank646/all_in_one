"""
Constants and enum mappings for Opcenter XML generation.

These values are derived from the InSiteSemi.sqlite database analysis.
"""

from enum import IntEnum, IntFlag
from typing import Dict, List, Set


# =============================================================================
# CDO Usage Mask (25-bit bitmask)
# Defines fundamental CDO characteristics
# =============================================================================

class CDOUsageMask(IntFlag):
    """CDO Usage Mask bits - defines CDO type characteristics."""
    NONE = 0
    DATA = 1                    # Bit 0: Persistent Data CDO
    NAMED = 2                   # Bit 1: Has Name field
    REVISION_BASE = 4           # Bit 2: This is a Base CDO
    CONTAINER = 8               # Bit 3: Container CDO
    REVISIONED = 16             # Bit 4: This is a Revision CDO
    WIP_MESSAGES = 32           # Bit 5: Includes WIP message definitions
    SUB_ENTITY = 64             # Bit 6: Subordinate to a Data CDO
    SERVICE = 128               # Bit 7: Service CDO
    INQUIRY_SERVICE = 256       # Bit 8: Inquiry Service CDO
    UPDATE_SERVICE = 512        # Bit 9: Update Service CDO
    SHOP_FLOOR_SERVICE = 1024   # Bit 10: Shop Floor Service CDO
    MODELING_SERVICE = 2048     # Bit 11: Modeling Service CDO
    SERVICE_DATA = 4096         # Bit 12: Subordinate to Service CDO
    SHOP_FLOOR_DATA = 8192      # Bit 13: ShopFloor Data CDO
    NON_CACHABLE = 16384        # Bit 14: CDO is non-cacheable
    REVERSIBLE = 32768          # Bit 15: CDO is reversible
    HISTORY = 65536             # Bit 16: History CDO
    COMPOUND = 131072           # Bit 17: Compound Service
    WRITE_REVERSAL_INFO = 262144  # Bit 18: Writes reversal information
    NO_AUDIT_TRAIL = 524288     # Bit 19: No audit trail
    OVERRIDE_DEF = 1048576      # Bit 20: Override definition
    OVERRIDEABLE = 2097152      # Bit 21: Can be overridden
    DOC_ATTACHMENTS = 4194304   # Bit 22: Document attachments support
    SECURABLE_OBJECT = 8388608  # Bit 23: Security support
    CONTEXTUAL_SECURITY = 16777216  # Bit 24: Contextual security


# Common CDO usage patterns
CDO_USAGE_PATTERNS = {
    'NamedDataObject': CDOUsageMask.DATA | CDOUsageMask.NAMED,  # 3
    'RevisionBase': CDOUsageMask.DATA | CDOUsageMask.NAMED | CDOUsageMask.REVISION_BASE,  # 7
    'RevisionedObject': CDOUsageMask.DATA | CDOUsageMask.REVISIONED,  # 17
    'ContainerTxn': CDOUsageMask.SERVICE | CDOUsageMask.UPDATE_SERVICE | CDOUsageMask.SHOP_FLOOR_SERVICE,  # 1664
    'Subentity': CDOUsageMask.DATA | CDOUsageMask.SUB_ENTITY | CDOUsageMask.NON_CACHABLE,  # 16449
    'NDOMaint': CDOUsageMask.SERVICE | CDOUsageMask.UPDATE_SERVICE | CDOUsageMask.MODELING_SERVICE,  # 2688
    'NDOChanges': CDOUsageMask.NAMED | CDOUsageMask.SERVICE,  # 130
}


def decode_usage_mask(mask: int) -> List[str]:
    """Decode CDOUsageMask integer to list of flag names."""
    flags = []
    for flag in CDOUsageMask:
        if flag.value != 0 and (mask & flag.value) == flag.value:
            flags.append(flag.name)
    return flags


def encode_usage_mask(flags: List[str]) -> int:
    """Encode list of flag names to CDOUsageMask integer."""
    mask = 0
    for flag_name in flags:
        try:
            flag = CDOUsageMask[flag_name.upper()]
            mask |= flag.value
        except KeyError:
            pass
    return mask


# =============================================================================
# CDO Inherit Mask (14-bit bitmask)
# Controls which CDO attributes can be overridden when subclassing
# =============================================================================

class CDOInheritMask(IntFlag):
    """CDO Inherit Mask bits - controls CDO attribute override."""
    NONE = 0
    OVERRIDE_QUERY_DEF_ID = 1
    OVERRIDE_CDO_USAGE = 2
    OVERRIDE_SECURITY_TYPE_ID = 4
    OVERRIDE_DB_TABLE_ID = 8
    OVERRIDE_PERMISSION_MASK = 16
    OVERRIDE_INHERITED_FIELD_MASK = 32
    OVERRIDE_DEFAULT_FIELD_MASK = 64
    OVERRIDE_CHANGE_FIELD_MASK = 128
    OVERRIDE_STORAGE_CATEGORY_ID = 256
    OVERRIDE_DESCRIPTION = 512
    OVERRIDE_FEATURE_ID = 1024
    OVERRIDE_VISIBILITY = 2048
    OVERRIDE_TRANSACTION_TYPE_NAME = 4096
    OVERRIDE_IS_ABSTRACT = 8192


# =============================================================================
# CDO Field Inherit Mask (30-bit bitmask)
# Controls which field properties can be overridden in subclasses
# =============================================================================

class CDOFieldInheritMask(IntFlag):
    """CDO Field Inherit Mask bits - controls field property override."""
    NONE = 0
    OVERRIDE_SEQUENCE_NUMBER = 0x1
    OVERRIDE_FIELD_DEF_ID = 0x2
    OVERRIDE_REQUIRED = 0x4
    OVERRIDE_WRITE_CURRENT_VALUE = 0x8
    OVERRIDE_WRITE_DEFAULT_VALUE = 0x10
    OVERRIDE_TABLE_CHANGE = 0x20
    OVERRIDE_DB_COLUMN_ID = 0x40
    OVERRIDE_DEFAULT_VALUE = 0x80
    OVERRIDE_DEFAULT_VALUE_EXPRESSION = 0x100
    OVERRIDE_CURRENT_VALUE_EXPRESSION = 0x200
    OVERRIDE_ALLOW_CLIENT_TO_READ = 0x400
    OVERRIDE_ALLOW_CLIENT_TO_UPDATE = 0x800
    OVERRIDE_ALLOW_CLIENT_TO_DEL = 0x1000
    OVERRIDE_CREATE_ON_INITIALIZE = 0x2000
    OVERRIDE_LABEL_ID = 0x4000
    OVERRIDE_SEL_VAL_MODE = 0x8000
    OVERRIDE_SEL_VAL_QUERY_DEF_ID = 0x10000
    OVERRIDE_REVERSE = 0x20000
    OVERRIDE_PERCENT_CHANGE = 0x40000
    OVERRIDE_SERIALIZATION = 0x80000
    OVERRIDE_SERIALIZATION_REF_ONLY = 0x100000
    OVERRIDE_DESCRIPTION = 0x200000
    OVERRIDE_OWNERSHIP = 0x400000
    OVERRIDE_IS_NON_PERSISTENT = 0x800000
    OVERRIDE_DISABLE_UI_EDITING = 0x1000000
    OVERRIDE_VISIBILITY = 0x2000000
    OVERRIDE_MISC_FLAGS = 0x4000000
    OVERRIDE_EXPOSE_TO_UI = 0x8000000
    OVERRIDE_PROCESS_TEXT_VARIABLE = 0x10000000
    OVERRIDE_IS_READ_ONLY = 0x20000000


# =============================================================================
# Storage Category
# Determines if a database table is needed
# =============================================================================

class StorageCategory(IntEnum):
    """Storage category values - determines table creation."""
    UNDEFINED = 0
    MODELING = 1
    HISTORY = 2
    SYSTEM = 5
    TRACKING = 6
    NONE = 8  # NO table needed
    HISTORY2 = 679477248
    MODELING2 = 679477249
    TRACKING2 = 679477250


STORAGE_CATEGORY_NAMES = {
    StorageCategory.UNDEFINED: 'Undefined',
    StorageCategory.MODELING: 'Modeling',
    StorageCategory.HISTORY: 'History',
    StorageCategory.SYSTEM: 'System',
    StorageCategory.TRACKING: 'Tracking',
    StorageCategory.NONE: 'None',
    StorageCategory.HISTORY2: 'History2',
    StorageCategory.MODELING2: 'Modeling2',
    StorageCategory.TRACKING2: 'Tracking2',
}

# Reverse mapping: name -> id
STORAGE_CATEGORY_IDS = {
    'Undefined': 0,
    'None': 0,  # Both 'None' and 'Undefined' map to 0 (no table)
    'Modeling': 1,
    'Tracking': 2,
    'Modeling2': 4,
    'Tracking2': 5,
    'System': 6,
    'History': 2,  # History is same as Tracking
    'History2': 5,  # History2 is same as Tracking2
}


def needs_table(storage_category_id: int) -> bool:
    """Check if storage category requires a database table.

    Storage categories that need tables: Modeling(1), Tracking(2), Modeling2(4), Tracking2(5), System(6)
    Storage categories that don't: None/Undefined(0), Service context(8)
    """
    return storage_category_id != StorageCategory.NONE and storage_category_id != StorageCategory.UNDEFINED


# =============================================================================
# Object Visibility
# =============================================================================

class Visibility(IntEnum):
    """Object visibility levels."""
    BASIC = 1
    ADVANCED = 2
    HIDDEN = 3


VISIBILITY_NAMES = {
    Visibility.BASIC: 'Basic',
    Visibility.ADVANCED: 'Advanced',
    Visibility.HIDDEN: 'Hidden',
}


# =============================================================================
# Ownership Types
# =============================================================================

class Ownership(IntEnum):
    """Ownership types for field relationships."""
    NONE = 0       # Association (no lifecycle dependency)
    WEAK = 1       # Shared aggregation (shared lifecycle)
    STRONG = 2     # Composition (same lifecycle)


OWNERSHIP_NAMES = {
    Ownership.NONE: 'None',
    Ownership.WEAK: 'Weak',
    Ownership.STRONG: 'Strong',
}


# =============================================================================
# Serialization Types
# =============================================================================

class Serialization(IntEnum):
    """Serialization types for XML export."""
    NONE = 0       # Exclude from XML
    SHALLOW = 1    # Include OID only
    DEEP = 2       # Include full object
    DEFAULT = 3    # Based on ownership


SERIALIZATION_NAMES = {
    Serialization.NONE: 'None',
    Serialization.SHALLOW: 'Shallow',
    Serialization.DEEP: 'Deep',
    Serialization.DEFAULT: 'Default',
}


# =============================================================================
# Required Flags
# =============================================================================

class Required(IntEnum):
    """Required flags for fields."""
    NOT_REQUIRED = 0
    SYSTEM_REQUIRED = 1
    USER_REQUIRED = 2


REQUIRED_NAMES = {
    Required.NOT_REQUIRED: 'NotRequired',
    Required.SYSTEM_REQUIRED: 'SystemRequired',
    Required.USER_REQUIRED: 'UserRequired',
}


# =============================================================================
# Selection Value Modes
# =============================================================================

class SelValMode(IntEnum):
    """Selection value modes for fields."""
    NONE = 0
    STATIC = 1
    QUERY = 2
    CLF = 3


SEL_VAL_MODE_NAMES = {
    SelValMode.NONE: 'None',
    SelValMode.STATIC: 'Static',
    SelValMode.QUERY: 'Query',
    SelValMode.CLF: 'CLF',
}


# =============================================================================
# CPP Data Types
# =============================================================================

class CPPDataType(IntEnum):
    """C++ data types for fields and parameters."""
    INTEGER = 1
    FLOAT = 2
    FIXED = 3
    STRING = 4
    OBJECT = 5
    TIMESTAMP = 6
    BOOLEAN = 7
    NONE = 8
    DECIMAL = 9
    PARAMETERS = 10
    RESULTSET = 11
    VARIABLE = 98
    FIXED_OR_OBJECT = 99
    TYPE_CLASS = 100
    NUMERIC = 101
    TRIVIAL = 102
    FUNDAMENTAL = 103
    ANY = 104


CPP_DATA_TYPE_NAMES = {
    CPPDataType.INTEGER: 'Integer',
    CPPDataType.FLOAT: 'Float',
    CPPDataType.FIXED: 'Fixed',
    CPPDataType.STRING: 'String',
    CPPDataType.OBJECT: 'Object',
    CPPDataType.TIMESTAMP: 'TimeStamp',
    CPPDataType.BOOLEAN: 'Boolean',
    CPPDataType.NONE: 'None',
    CPPDataType.DECIMAL: 'Decimal',
    CPPDataType.PARAMETERS: 'Parameters',
    CPPDataType.RESULTSET: 'Resultset',
    CPPDataType.VARIABLE: 'Variable',
}

# Mapping from string names to CPPDataType
CPP_DATA_TYPE_FROM_NAME = {v: k for k, v in CPP_DATA_TYPE_NAMES.items()}


# =============================================================================
# SQL Data Types
# =============================================================================

class SQLDataType(IntEnum):
    """SQL data types for database columns."""
    SQL_WLONGVARCHAR = -10      # Long String
    SQL_BIT = -7                # Boolean
    SQL_LONGVARBINARY = -4     # SecurityDescriptor
    SQL_CHAR = 1               # Fixed Length String
    SQL_DECIMAL = 3            # Decimal
    SQL_INTEGER = 4            # Integer
    SQL_DOUBLE = 8             # Float
    SQL_VARCHAR = 12           # Variable Length String
    SQL_TIMESTAMP = 93         # TimeStamp


SQL_DATA_TYPE_NAMES = {
    SQLDataType.SQL_WLONGVARCHAR: 'SQL_WLONGVARCHAR',
    SQLDataType.SQL_BIT: 'SQL_BIT',
    SQLDataType.SQL_LONGVARBINARY: 'SQL_LONGVARBINARY',
    SQLDataType.SQL_CHAR: 'SQL_CHAR',
    SQLDataType.SQL_DECIMAL: 'SQL_DECIMAL',
    SQLDataType.SQL_INTEGER: 'SQL_INTEGER',
    SQLDataType.SQL_DOUBLE: 'SQL_DOUBLE',
    SQLDataType.SQL_VARCHAR: 'SQL_VARCHAR',
    SQLDataType.SQL_TIMESTAMP: 'SQL_TIMESTAMP',
}

# Mapping from CPPDataType to SQLDataType
CPP_TO_SQL_TYPE = {
    CPPDataType.INTEGER: SQLDataType.SQL_INTEGER,
    CPPDataType.FLOAT: SQLDataType.SQL_DOUBLE,
    CPPDataType.FIXED: SQLDataType.SQL_DECIMAL,
    CPPDataType.STRING: SQLDataType.SQL_VARCHAR,
    CPPDataType.OBJECT: SQLDataType.SQL_VARCHAR,  # OID stored as string
    CPPDataType.TIMESTAMP: SQLDataType.SQL_TIMESTAMP,
    CPPDataType.BOOLEAN: SQLDataType.SQL_BIT,
    CPPDataType.DECIMAL: SQLDataType.SQL_DECIMAL,
}


# =============================================================================
# Database Table Types
# =============================================================================

class DBTableType(IntEnum):
    """Database table types."""
    INSTANCE_TABLE = 1    # Primary, keyed by InstanceID
    LIST_TABLE = 2        # Keyed by InstanceID, FieldID, Sequence
    RI_TABLE = 3          # ReversalInfo table
    SYSTEM_TABLE = 4      # Generic, no constraints


DB_TABLE_TYPE_NAMES = {
    DBTableType.INSTANCE_TABLE: 'InstanceTable',
    DBTableType.LIST_TABLE: 'ListTable',
    DBTableType.RI_TABLE: 'RITable',
    DBTableType.SYSTEM_TABLE: 'SystemTable',
}


# =============================================================================
# Database Column Usage
# =============================================================================

class DBColumnUsage(IntEnum):
    """Database column usage types."""
    DEFAULT = 0
    INSTANCE_ID = 1
    FIELD_ID = 2
    SEQUENCE_NUMBER = 3
    BASE_ID = 4
    REVISION_ID = 5
    INSTANCE_ID_REF = 6


DB_COLUMN_USAGE_NAMES = {
    DBColumnUsage.DEFAULT: 'Default',
    DBColumnUsage.INSTANCE_ID: 'InstanceId',
    DBColumnUsage.FIELD_ID: 'FieldId',
    DBColumnUsage.SEQUENCE_NUMBER: 'SequenceNumber',
    DBColumnUsage.BASE_ID: 'BaseID',
    DBColumnUsage.REVISION_ID: 'RevisionID',
    DBColumnUsage.INSTANCE_ID_REF: 'InstanceIdRef',
}


# =============================================================================
# CLF Types
# =============================================================================

class CLFType(IntEnum):
    """CLF type classifications."""
    SYSTEM_FUNCTIONS = 1
    HIDDEN = 5
    DATA_METHOD = 10
    SERVICE_VALIDATIONS = 20
    SERVICE_PROCESSING = 30
    ON_GET_VALUE = 40
    SELECTION_VALUES = 50
    OTHER_FIELD_EVENTS = 60
    TEMPLATE_PROCESSING = 70
    HIGH_PERFORMANCE = 200
    USER_FUNCTIONS = 890
    OBSOLETE = 990


CLF_TYPE_NAMES = {
    CLFType.SYSTEM_FUNCTIONS: 'SystemFunctions',
    CLFType.HIDDEN: 'Hidden',
    CLFType.DATA_METHOD: 'DataMethod',
    CLFType.SERVICE_VALIDATIONS: 'ServiceValidations',
    CLFType.SERVICE_PROCESSING: 'ServiceProcessing',
    CLFType.ON_GET_VALUE: 'OnGetValue',
    CLFType.SELECTION_VALUES: 'SelectionValues',
    CLFType.OTHER_FIELD_EVENTS: 'OtherFieldEvents',
    CLFType.TEMPLATE_PROCESSING: 'TemplateProcessing',
    CLFType.HIGH_PERFORMANCE: 'HighPerformance',
    CLFType.USER_FUNCTIONS: 'UserFunctions',
    CLFType.OBSOLETE: 'Obsolete',
}


# =============================================================================
# CLF Events
# =============================================================================

class CLFEvent(IntEnum):
    """CLF event types."""
    USER_DEFINED_CDO_METHOD = 1
    BEFORE_INITIALIZE = 2
    AFTER_INITIALIZE = 3
    BEFORE_VALIDATE = 4
    AFTER_VALIDATE = 5
    BEFORE_EXECUTE = 6
    AFTER_EXECUTE = 7
    BEFORE_SAVE = 8
    AFTER_SAVE = 9
    BEFORE_OPEN = 10
    AFTER_OPEN = 11
    BEFORE_CLOSE = 12
    AFTER_CLOSE = 13
    AFTER_COMMIT = 14
    AFTER_COMMIT_EVENT_FAILURE = 15
    ON_GET_VALUE = 20
    ON_SET_VALUE = 21
    ON_VALUE_CHANGED = 22
    ON_VALUE_CHANGING = 23
    SELECT_VALUES = 24
    SELECT_VALUES_EX = 25
    AFTER_UPDATE = 26


CLF_EVENT_NAMES = {
    CLFEvent.USER_DEFINED_CDO_METHOD: 'UserDefinedCDOMethod',
    CLFEvent.BEFORE_INITIALIZE: 'BeforeInitialize',
    CLFEvent.AFTER_INITIALIZE: 'AfterInitialize',
    CLFEvent.BEFORE_VALIDATE: 'BeforeValidate',
    CLFEvent.AFTER_VALIDATE: 'AfterValidate',
    CLFEvent.BEFORE_EXECUTE: 'BeforeExecute',
    CLFEvent.AFTER_EXECUTE: 'AfterExecute',
    CLFEvent.BEFORE_SAVE: 'BeforeSave',
    CLFEvent.AFTER_SAVE: 'AfterSave',
    CLFEvent.BEFORE_OPEN: 'BeforeOpen',
    CLFEvent.AFTER_OPEN: 'AfterOpen',
    CLFEvent.BEFORE_CLOSE: 'BeforeClose',
    CLFEvent.AFTER_CLOSE: 'AfterClose',
    CLFEvent.AFTER_COMMIT: 'AfterCommit',
    CLFEvent.AFTER_COMMIT_EVENT_FAILURE: 'AfterCommitEventFailure',
    CLFEvent.ON_GET_VALUE: 'OnGetValue',
    CLFEvent.ON_SET_VALUE: 'OnSetValue',
    CLFEvent.ON_VALUE_CHANGED: 'OnValueChanged',
    CLFEvent.ON_VALUE_CHANGING: 'OnValueChanging',
    CLFEvent.SELECT_VALUES: 'SelectValues',
    CLFEvent.SELECT_VALUES_EX: 'SelectValuesEx',
    CLFEvent.AFTER_UPDATE: 'AfterUpdate',
}

# Reverse mapping
CLF_EVENT_FROM_NAME = {v: k for k, v in CLF_EVENT_NAMES.items()}


# =============================================================================
# CDO Field Usage
# =============================================================================

class CDOFieldUsage(IntEnum):
    """CDO field usage/role categories."""
    DEFAULT = 0
    NAME = 1
    REVISION = 2
    BASE_ID = 3
    ROR_ID = 4
    IS_ROR = 5
    DESCRIPTION = 6
    NOTES = 7
    PARENT = 8
    HISTORY_MAIN_LINE = 9
    TXN_ID = 10
    HISTORY_CONTAINER = 11
    HISTORY_EMPLOYEE = 12
    HISTORY_WORKSTATION = 13
    CHANGE_COUNT = 14
    CHANGE_STAMP = 15
    CREATED_EMPLOYEE = 16
    CREATED_TIME = 17
    LAST_UPDATED_EMPLOYEE = 18
    LAST_UPDATED_TIME = 19
    ICON_ID = 21
    IS_FROZEN = 22
    CHANGE_STATUS = 23
    INSTANCE_ID = 24
    REVISION_LIST = 25
    CDO_TYPE_ID = 31


CDO_FIELD_USAGE_NAMES = {
    CDOFieldUsage.DEFAULT: 'Default',
    CDOFieldUsage.NAME: 'Name',
    CDOFieldUsage.REVISION: 'Revision',
    CDOFieldUsage.BASE_ID: 'BaseId',
    CDOFieldUsage.ROR_ID: 'RORId',
    CDOFieldUsage.IS_ROR: 'IsROR',
    CDOFieldUsage.DESCRIPTION: 'Description',
    CDOFieldUsage.NOTES: 'Notes',
    CDOFieldUsage.PARENT: 'Parent',
    CDOFieldUsage.HISTORY_MAIN_LINE: 'HistoryMainLine',
    CDOFieldUsage.TXN_ID: 'TxnId',
    CDOFieldUsage.HISTORY_CONTAINER: 'HistoryContainer',
    CDOFieldUsage.HISTORY_EMPLOYEE: 'HistoryEmployee',
    CDOFieldUsage.HISTORY_WORKSTATION: 'HistoryWorkstation',
    CDOFieldUsage.CHANGE_COUNT: 'ChangeCount',
    CDOFieldUsage.CHANGE_STAMP: 'ChangeStamp',
    CDOFieldUsage.CREATED_EMPLOYEE: 'CreatedEmployee',
    CDOFieldUsage.CREATED_TIME: 'CreatedTime',
    CDOFieldUsage.LAST_UPDATED_EMPLOYEE: 'LastUpdatedEmployee',
    CDOFieldUsage.LAST_UPDATED_TIME: 'LastUpdatedTime',
    CDOFieldUsage.ICON_ID: 'IconId',
    CDOFieldUsage.IS_FROZEN: 'IsFrozen',
    CDOFieldUsage.CHANGE_STATUS: 'ChangeStatus',
    CDOFieldUsage.INSTANCE_ID: 'InstanceID',
    CDOFieldUsage.REVISION_LIST: 'RevisionList',
    CDOFieldUsage.CDO_TYPE_ID: 'CDOTypeId',
}


# =============================================================================
# Key Base CDOs (from KeyUseCDODefs table)
# =============================================================================

KEY_BASE_CDOS = {
    'BaseNDO': 1020,
    'BaseRO': 1050,
    'BaseSubEntity': 1070,
    'BaseDCService': 2360,
    'BaseDCHistory': 2550,
    'BaseStartService': 2400,
    'BaseEnumeration': 7054,
}


# =============================================================================
# Default Field Attributes
# =============================================================================

DEFAULT_FIELD_ATTRIBUTES = {
    'visibility': Visibility.BASIC,
    'ownership': Ownership.NONE,
    'serialization': Serialization.DEFAULT,
    'required': Required.NOT_REQUIRED,
    'allow_client_read': True,
    'allow_client_update': True,
    'expose_to_ui': True,
    'is_non_persistent': False,
    'create_on_initialize': False,
}


# =============================================================================
# XML Action Types
# =============================================================================

class XMLAction:
    """XML Action attribute values."""
    CREATE = 'Create'
    IMPORT = 'Import'
    UPDATE = 'Update'
    DELETE = 'Delete'
