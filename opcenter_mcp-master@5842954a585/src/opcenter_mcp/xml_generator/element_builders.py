"""
XML Element builders for Opcenter Designer import files.

Provides functions to build individual XML elements for CDOs, fields,
tables, methods, and other Opcenter entities.
"""

import re
from typing import Any, Dict, List, Optional
from lxml import etree
from lxml.etree import Element, SubElement

from .constants import (
    Visibility,
    Ownership,
    Serialization,
    Required,
    SelValMode,
    CPPDataType,
    SQLDataType,
    DBTableType,
    XMLAction,
    VISIBILITY_NAMES,
    OWNERSHIP_NAMES,
    SERIALIZATION_NAMES,
    REQUIRED_NAMES,
    SEL_VAL_MODE_NAMES,
    CPP_DATA_TYPE_NAMES,
    SQL_DATA_TYPE_NAMES,
    DB_TABLE_TYPE_NAMES,
    STORAGE_CATEGORY_NAMES,
    CPP_TO_SQL_TYPE,
)


def create_cdata(text: str) -> str:
    """Create CDATA wrapped text."""
    return etree.CDATA(text) if text else etree.CDATA('')


# =============================================================================
# CDO Definition Elements
# =============================================================================

def build_cdo_definition_element(
    name: str,
    parent_cdo: str,
    action: str = XMLAction.CREATE,
    description: Optional[str] = None,
    usage_mask_name: Optional[str] = None,
    storage_category: Optional[str] = None,
    maintenance_cdo: Optional[str] = None,
    revision_cdo: Optional[str] = None,
    default_db_table: Optional[str] = None,
    display_name_label: Optional[str] = None,
    sel_val_query: Optional[str] = None,
    security_type: Optional[str] = None,
    ui_details: Optional[str] = None,
    visibility: str = 'Basic',
    is_abstract: bool = False,
    is_exposed_to_client_ui: bool = False,
    is_ws_exposed_std: bool = False,
    enforce_integrity: bool = False,
    use_instance_security: bool = False,
    fields: Optional[List[Element]] = None,
    methods: Optional[List[Element]] = None,
) -> Element:
    """
    Build a CDODefinition XML element with full Designer-compatible attributes.

    Args:
        name: CDO name
        parent_cdo: Parent CDO name
        action: XML action (Create, Import, etc.)
        description: CDO description
        usage_mask_name: CDO usage mask name from CDOUsage table
        storage_category: Storage category name
        maintenance_cdo: Maintenance CDO name (for bidirectional link)
        revision_cdo: Revision CDO name (for bidirectional link)
        default_db_table: Default database table name (inherited from parent)
        display_name_label: Display name label text (e.g., "TI PN")
        sel_val_query: Selection value query name
        security_type: Security type name
        ui_details: UI Details name
        visibility: Visibility level (Basic, Advanced, etc.)
        is_abstract: Is abstract CDO
        is_exposed_to_client_ui: Exposed to client UI
        is_ws_exposed_std: Web service exposed standard
        enforce_integrity: Enforce referential integrity
        use_instance_security: Use instance-level security
        fields: List of CDOFieldDefinition elements
        methods: List of Method elements

    Returns:
        CDODefinition Element
    """
    cdo_def = Element('CDODefinition')
    cdo_def.set('Name', name)
    cdo_def.set('Action', action)

    attrs = SubElement(cdo_def, 'Attributes')

    # Parent CDO
    parent_elem = SubElement(attrs, 'ParentCDO')
    parent_name = SubElement(parent_elem, 'Name')
    parent_name.text = parent_cdo

    # Enforce Integrity
    enforce_elem = SubElement(attrs, 'EnforceIntegrity')
    enforce_elem.text = 'True' if enforce_integrity else 'False'

    # Use Instance Security
    inst_sec_elem = SubElement(attrs, 'UseInstanceSecurity')
    inst_sec_elem.text = 'True' if use_instance_security else 'False'

    # UI Details
    ui_elem = SubElement(attrs, 'UIDetails')
    ui_name = SubElement(ui_elem, 'Name')
    ui_name.text = ui_details or ''

    # CDO Description
    desc_elem = SubElement(attrs, 'CDODescription')
    desc_elem.text = create_cdata(description or name)

    # Is Abstract
    abstract_elem = SubElement(attrs, 'IsAbstract')
    abstract_elem.text = 'True' if is_abstract else 'False'

    # Display Name Label
    display_elem = SubElement(attrs, 'DisplayNameLabel')
    display_text = SubElement(display_elem, 'Text')
    display_text.text = display_name_label or _format_display_name(name)

    # Maintenance CDO (bidirectional link)
    if maintenance_cdo:
        maint_elem = SubElement(attrs, 'MaintenanceCDO')
        maint_name = SubElement(maint_elem, 'Name')
        maint_name.text = maintenance_cdo

    # Selection Value Query (for revisioned objects)
    if sel_val_query:
        sel_val_elem = SubElement(attrs, 'SelValQuery')
        sel_val_name = SubElement(sel_val_elem, 'Name')
        sel_val_name.text = sel_val_query

    # Default DB Table (use parent's table)
    if default_db_table:
        db_table_elem = SubElement(attrs, 'DefaultDBTable')
        db_table_name = SubElement(db_table_elem, 'Name')
        db_table_name.text = default_db_table

    # CDO Name
    cdo_name_elem = SubElement(attrs, 'CDOName')
    cdo_name_elem.text = name

    # Is Exposed To Client UI
    exposed_elem = SubElement(attrs, 'IsExposedToClientUI')
    exposed_elem.text = 'True' if is_exposed_to_client_ui else 'False'

    # Is WS Exposed Std
    ws_elem = SubElement(attrs, 'IsWSExposedStd')
    ws_elem.text = 'True' if is_ws_exposed_std else 'False'

    # Visibility
    vis_elem = SubElement(attrs, 'Visibility')
    vis_elem.text = visibility

    # Feature Membership
    feature_elem = SubElement(attrs, 'FeatureMembership')
    feature_elem.text = 'Base'

    # Storage Category
    if storage_category:
        storage_elem = SubElement(attrs, 'StorageCategory')
        storage_name = SubElement(storage_elem, 'Name')
        storage_name.text = storage_category

    # CDO Usage Mask
    if usage_mask_name:
        usage_elem = SubElement(attrs, 'CDOUsageMask')
        usage_name_elem = SubElement(usage_elem, 'Name')
        usage_name_elem.text = usage_mask_name

    # Security Type
    sec_type_elem = SubElement(attrs, 'SecurityType')
    sec_type_name = SubElement(sec_type_elem, 'Name')
    sec_type_name.text = security_type or ''

    # Revision CDO (bidirectional link)
    rev_elem = SubElement(attrs, 'RevisionCDO')
    rev_name = SubElement(rev_elem, 'Name')
    rev_name.text = revision_cdo or ''

    # Field Definition (points to self)
    field_def_elem = SubElement(attrs, 'FieldDef')
    field_def_name = SubElement(field_def_elem, 'Name')
    field_def_name.text = name

    # CDO Field Definitions
    if fields:
        fields_elem = SubElement(cdo_def, 'CDOFieldDefinitions')
        for field in fields:
            fields_elem.append(field)

    # Events and Methods
    if methods:
        events_methods = SubElement(cdo_def, 'EventsAndMethods')
        methods_elem = SubElement(events_methods, 'Methods')
        for method in methods:
            methods_elem.append(method)

    return cdo_def


def _format_display_name(name: str) -> str:
    """
    Format a CDO name into a display name by adding spaces before word boundaries.

    Examples:
        TI_PNBase -> TI PN Base
        TI_PN -> TI PN
        PNMaint -> PN Maint
        XMLParser -> XML Parser
        TI_ElectronicProcedure9 -> TI Electronic Procedure 9
    """
    # Remove TI_ prefix if present for formatting
    if name.startswith('TI_'):
        base_name = name[3:]
        prefix = 'TI '
    else:
        base_name = name
        prefix = ''

    # Add spaces at word boundaries:
    # 1. After uppercase before uppercase+lowercase (PNBase -> PN Base, XMLParser -> XML Parser)
    # 2. After lowercase before uppercase (camelCase -> camel Case)
    # 3. After letter before digit (Procedure9 -> Procedure 9)
    # 4. After digit before uppercase (9Base -> 9 Base)
    spaced = re.sub(r'(?<=[A-Z])(?=[A-Z][a-z])|(?<=[a-z])(?=[A-Z])|(?<=[a-zA-Z])(?=[0-9])|(?<=[0-9])(?=[A-Z])', ' ', base_name)
    return prefix + spaced


def build_cdo_definition_for_import(
    name: str,
    fields: Optional[List[Element]] = None,
    methods: Optional[List[Element]] = None,
) -> Element:
    """
    Build a CDODefinition element for importing/modifying existing CDO.

    Args:
        name: CDO name
        fields: List of CDOFieldDefinition elements to modify
        methods: List of Method elements to add

    Returns:
        CDODefinition Element
    """
    cdo_def = Element('CDODefinition')
    cdo_def.set('Name', name)
    cdo_def.set('Action', XMLAction.IMPORT)

    attrs = SubElement(cdo_def, 'Attributes')
    # Empty attributes for import

    # CDO Field Definitions
    if fields:
        fields_elem = SubElement(cdo_def, 'CDOFieldDefinitions')
        for field in fields:
            fields_elem.append(field)

    # Events and Methods
    if methods:
        events_methods = SubElement(cdo_def, 'EventsAndMethods')
        methods_elem = SubElement(events_methods, 'Methods')
        for method in methods:
            methods_elem.append(method)

    return cdo_def


# =============================================================================
# CDO Field Elements
# =============================================================================

def build_cdo_field_retype_element(
    field_info: Dict[str, Any],
    new_object_type: str,
    new_list_foreign_key_cdo: Optional[str] = None,
    new_list_key_cdo: Optional[str] = None,
    new_order_by_cdo: Optional[str] = None,
) -> Element:
    """
    Build a CDOFieldDefinition element for re-typing an Object field to point to a new CDO.

    This is used when subclassing a CDO - Object fields that reference family members
    need to be re-created with the new type.

    Args:
        field_info: Dictionary with complete field info from database
        new_object_type: The new CDO type name for the FieldDef
        new_list_foreign_key_cdo: New CDO name for ListForeignKeyCDOField (for list fields)
        new_list_key_cdo: New CDO name for ListKeyCDOField (for list fields)
        new_order_by_cdo: New CDO name for OrderByCDOField (for list fields)

    Returns:
        CDOFieldDefinition Element
    """
    field_name = field_info.get('FieldName')

    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', field_name)
    field_def.set('Action', XMLAction.CREATE)

    attrs = SubElement(field_def, 'Attributes')

    # Sequence Number
    seq = SubElement(attrs, 'SequenceNumber')
    seq.text = str(field_info.get('SequenceNumber', 0))

    # Is List Type
    is_list = SubElement(attrs, 'IsListType')
    is_list.text = 'True' if field_info.get('IsListType') else 'False'

    # Is Type Unique
    is_type_unique = SubElement(attrs, 'IsTypeUnique')
    is_type_unique.text = 'True' if field_info.get('IsTypeUnique') else 'False'

    # Is Derived Unique
    is_derived_unique = SubElement(attrs, 'IsDerivedUnique')
    is_derived_unique.text = 'True' if field_info.get('IsDerivedUnique') else 'False'

    # Write Current Value
    write_cv = SubElement(attrs, 'WriteCurrentValue')
    write_cv.text = 'True' if field_info.get('WriteCurrentValue') else 'False'

    # Required
    required = SubElement(attrs, 'Required')
    required.text = str(field_info.get('Required', 0))

    # Field Description
    desc = SubElement(attrs, 'FieldDescription')
    desc.text = create_cdata(field_info.get('FieldDescription') or '')

    # Default Value
    default_val = SubElement(attrs, 'DefaultValue')
    default_val.text = create_cdata(field_info.get('DefaultValue') or '')

    # Default Value Expression
    default_expr = SubElement(attrs, 'DefaultValueExpression')
    default_expr.text = create_cdata(field_info.get('DefaultValueExpression') or '')

    # Current Value Expression
    current_expr = SubElement(attrs, 'CurrentValueExpression')
    current_expr.text = create_cdata(field_info.get('CurrentValueExpression') or '')

    # Allow Client To Read
    allow_read = SubElement(attrs, 'AllowClientToRead')
    allow_read.text = 'True' if field_info.get('AllowClientToRead') else 'False'

    # Allow Client To Update
    allow_update = SubElement(attrs, 'AllowClientToUpdate')
    allow_update.text = 'True' if field_info.get('AllowClientToUpdate') else 'False'

    # Min Item Count
    min_count = SubElement(attrs, 'MinItemCount')
    min_count.text = str(field_info.get('MinItemCount', 0))

    # Max Item Count
    max_count = SubElement(attrs, 'MaxItemCount')
    max_count.text = str(field_info.get('MaxItemCount', 0))

    # Label
    label = SubElement(attrs, 'Label')
    label_text = SubElement(label, 'Text')
    label_text.text = create_cdata(field_info.get('LabelText') or field_name)

    # CDO Field Usage Name
    # Only include known usage names - fields without special usage should have empty name
    cdo_field_usage_id = field_info.get('CDOFieldUsageId', 0)
    usage_name = field_info.get('CDOFieldUsageName', '')
    # CDOFieldUsageId = 0 means no special usage - should output empty name
    if cdo_field_usage_id == 0:
        usage_name = ''
    cdo_field_usage = SubElement(attrs, 'CDOFieldUsageName')
    usage_name_elem = SubElement(cdo_field_usage, 'Name')
    usage_name_elem.text = usage_name or ''

    # Expose To UI
    expose_ui = SubElement(attrs, 'ExposeToUI')
    expose_ui.text = 'True' if field_info.get('ExposeToUI') else 'False'

    # List Field References (for list fields)
    # ListForeignKeyCDOField
    list_fk = SubElement(attrs, 'ListForeignKeyCDOField')
    list_fk_name = SubElement(list_fk, 'Name')
    fk_field_name = field_info.get('FKFieldName') or ''
    list_fk_name.text = fk_field_name
    if fk_field_name and new_list_foreign_key_cdo:
        list_fk_cdo = SubElement(list_fk, 'CDOName')
        list_fk_cdo.text = new_list_foreign_key_cdo

    # ListKeyCDOField
    list_key = SubElement(attrs, 'ListKeyCDOField')
    list_key_name = SubElement(list_key, 'Name')
    key_field_name = field_info.get('KeyFieldName') or ''
    list_key_name.text = key_field_name
    if key_field_name and new_list_key_cdo:
        list_key_cdo = SubElement(list_key, 'CDOName')
        list_key_cdo.text = new_list_key_cdo

    # ListFieldSequence
    list_seq = SubElement(attrs, 'ListFieldSequence')
    list_seq_id = SubElement(list_seq, 'Id')
    list_seq_id.text = str(field_info.get('ListFieldSequence', 0))

    # OrderByCDOField
    order_by = SubElement(attrs, 'OrderByCDOFIeld')  # Note: Designer exports with 'FIeld' (capital I)
    order_by_name = SubElement(order_by, 'Name')
    order_field_name = field_info.get('OrderByFieldName') or ''
    order_by_name.text = order_field_name
    if order_field_name and new_order_by_cdo:
        order_by_cdo = SubElement(order_by, 'CDOName')
        order_by_cdo.text = new_order_by_cdo

    # Retain Value
    retain = SubElement(attrs, 'RetainValue')
    retain.text = 'True' if field_info.get('RetainValue') else 'False'

    # Allow ROR
    allow_ror = SubElement(attrs, 'AllowROR')
    allow_ror.text = 'True' if field_info.get('AllowROR') else 'False'

    # Is Non Persistent
    non_persist = SubElement(attrs, 'IsNonPersistent')
    non_persist.text = 'True' if field_info.get('IsNonpersistent') else 'False'

    # Visibility
    vis = SubElement(attrs, 'Visibility')
    vis.text = VISIBILITY_NAMES.get(field_info.get('Visibility', 1), 'Basic')

    # Allow Subtypes
    allow_sub = SubElement(attrs, 'AllowSubtypes')
    allow_sub.text = 'True' if field_info.get('AllowSubtypes') else 'False'

    # Ownership
    ownership = SubElement(attrs, 'Ownership')
    ownership.text = str(field_info.get('Ownership', 0))

    # Serialization
    ser = SubElement(attrs, 'Serialization')
    ser.text = str(field_info.get('Serialization', 3))

    # Reverse
    reverse = SubElement(attrs, 'Reverse')
    reverse.text = 'True' if field_info.get('Reverse') else 'False'

    # Negate
    negate = SubElement(attrs, 'Negate')
    negate.text = 'True' if field_info.get('Negate') else 'False'

    # Create On Initialize
    create_init = SubElement(attrs, 'CreateOnInitialize')
    create_init.text = 'True' if field_info.get('CreateOnInitialize') else 'False'

    # Process Text Variable
    process_text = SubElement(attrs, 'ProcessTextVariable')
    process_text.text = 'True' if field_info.get('ProcessTextVariable') else 'False'

    # CDO Field Name
    cdo_field_name = SubElement(attrs, 'CDOFieldName')
    cdo_field_name.text = field_name

    # Sel Val Mode
    sel_val_mode = field_info.get('SelValMode', 0)
    sel_val_mode_names = {0: 'None', 1: 'Static', 2: 'Query', 3: 'CLF'}
    sel_val = SubElement(attrs, 'SelValMode')
    sel_val.set('Name', sel_val_mode_names.get(sel_val_mode, 'None'))
    sel_val.text = str(sel_val_mode)

    # Field Def - pointing to the NEW object type
    field_def_elem = SubElement(attrs, 'FieldDef')
    field_def_elem.set('Datatype', 'Object')
    field_def_elem.text = new_object_type

    # DB Column - either Id=0 (no column) or Name/DBTableName
    db_col = SubElement(attrs, 'DBColumn')
    db_column_name = field_info.get('DBColumnName')
    db_table_name = field_info.get('DBTableName')
    if db_column_name and db_table_name:
        db_col_name = SubElement(db_col, 'Name')
        db_col_name.text = db_column_name
        db_col_table = SubElement(db_col, 'DBTableName')
        db_col_table.text = db_table_name
    else:
        db_col_id = SubElement(db_col, 'Id')
        db_col_id.text = '0'

    return field_def


def build_name_field_element(
    field_info: Dict[str, Any],
    new_label_text: str,
) -> Element:
    """
    Build a CDOFieldDefinition element for the Name field with updated label.

    The Name field (CDOFieldUsageId = 1) needs to be re-created with a new label
    pointing to the subclass's name.

    Args:
        field_info: Dictionary with complete field info from database
        new_label_text: The new label text for the field

    Returns:
        CDOFieldDefinition Element
    """
    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', 'Name')
    field_def.set('Action', XMLAction.CREATE)

    attrs = SubElement(field_def, 'Attributes')

    # Sequence Number
    seq = SubElement(attrs, 'SequenceNumber')
    seq.text = str(field_info.get('SequenceNumber', 0))

    # Is List Type
    is_list = SubElement(attrs, 'IsListType')
    is_list.text = 'False'

    # Is Type Unique
    is_type_unique = SubElement(attrs, 'IsTypeUnique')
    is_type_unique.text = 'True' if field_info.get('IsTypeUnique') else 'False'

    # Is Derived Unique
    is_derived_unique = SubElement(attrs, 'IsDerivedUnique')
    is_derived_unique.text = 'True' if field_info.get('IsDerivedUnique') else 'False'

    # Write Current Value
    write_cv = SubElement(attrs, 'WriteCurrentValue')
    write_cv.text = 'True' if field_info.get('WriteCurrentValue') else 'False'

    # Required
    required = SubElement(attrs, 'Required')
    required.text = str(field_info.get('Required', 0))

    # Field Description
    desc = SubElement(attrs, 'FieldDescription')
    desc.text = create_cdata(field_info.get('FieldDescription') or 'Name for this instance')

    # Default Value
    default_val = SubElement(attrs, 'DefaultValue')
    default_val.text = create_cdata(field_info.get('DefaultValue') or '')

    # Default Value Expression
    default_expr = SubElement(attrs, 'DefaultValueExpression')
    default_expr.text = create_cdata(field_info.get('DefaultValueExpression') or '')

    # Current Value Expression
    current_expr = SubElement(attrs, 'CurrentValueExpression')
    current_expr.text = create_cdata(field_info.get('CurrentValueExpression') or '')

    # Allow Client To Read
    allow_read = SubElement(attrs, 'AllowClientToRead')
    allow_read.text = 'True' if field_info.get('AllowClientToRead', True) else 'False'

    # Allow Client To Update
    allow_update = SubElement(attrs, 'AllowClientToUpdate')
    allow_update.text = 'True' if field_info.get('AllowClientToUpdate') else 'False'

    # Min Item Count
    min_count = SubElement(attrs, 'MinItemCount')
    min_count.text = str(field_info.get('MinItemCount', 0))

    # Max Item Count
    max_count = SubElement(attrs, 'MaxItemCount')
    max_count.text = str(field_info.get('MaxItemCount', 0))

    # Label - with the NEW label text
    label = SubElement(attrs, 'Label')
    label_text_elem = SubElement(label, 'Text')
    label_text_elem.text = create_cdata(new_label_text)

    # CDO Field Usage Name
    cdo_field_usage = SubElement(attrs, 'CDOFieldUsageName')
    usage_name = SubElement(cdo_field_usage, 'Name')
    usage_name.text = 'Name'

    # Expose To UI
    expose_ui = SubElement(attrs, 'ExposeToUI')
    expose_ui.text = 'True' if field_info.get('ExposeToUI') else 'False'

    # Empty list field references
    list_fk = SubElement(attrs, 'ListForeignKeyCDOField')
    list_fk_name = SubElement(list_fk, 'Name')
    list_fk_name.text = ''

    list_key = SubElement(attrs, 'ListKeyCDOField')
    list_key_name = SubElement(list_key, 'Name')
    list_key_name.text = ''

    list_seq = SubElement(attrs, 'ListFieldSequence')
    list_seq_id = SubElement(list_seq, 'Id')
    list_seq_id.text = '0'

    order_by = SubElement(attrs, 'OrderByCDOFIeld')
    order_by_name = SubElement(order_by, 'Name')
    order_by_name.text = ''

    # Retain Value
    retain = SubElement(attrs, 'RetainValue')
    retain.text = 'True' if field_info.get('RetainValue') else 'False'

    # Allow ROR
    allow_ror = SubElement(attrs, 'AllowROR')
    allow_ror.text = 'True' if field_info.get('AllowROR') else 'False'

    # Is Non Persistent
    non_persist = SubElement(attrs, 'IsNonPersistent')
    non_persist.text = 'True' if field_info.get('IsNonpersistent', True) else 'False'

    # Visibility
    vis = SubElement(attrs, 'Visibility')
    vis.text = VISIBILITY_NAMES.get(field_info.get('Visibility', 1), 'Basic')

    # Allow Subtypes
    allow_sub = SubElement(attrs, 'AllowSubtypes')
    allow_sub.text = 'True' if field_info.get('AllowSubtypes') else 'False'

    # Ownership
    ownership = SubElement(attrs, 'Ownership')
    ownership.text = str(field_info.get('Ownership', 0))

    # Serialization
    ser = SubElement(attrs, 'Serialization')
    ser.text = str(field_info.get('Serialization', 3))

    # Reverse
    reverse = SubElement(attrs, 'Reverse')
    reverse.text = 'True' if field_info.get('Reverse', True) else 'False'

    # Negate
    negate = SubElement(attrs, 'Negate')
    negate.text = 'True' if field_info.get('Negate') else 'False'

    # Create On Initialize
    create_init = SubElement(attrs, 'CreateOnInitialize')
    create_init.text = 'True' if field_info.get('CreateOnInitialize') else 'False'

    # Process Text Variable
    process_text = SubElement(attrs, 'ProcessTextVariable')
    process_text.text = 'True' if field_info.get('ProcessTextVariable') else 'False'

    # CDO Field Name
    cdo_field_name = SubElement(attrs, 'CDOFieldName')
    cdo_field_name.text = 'Name'

    # Sel Val Mode
    sel_val = SubElement(attrs, 'SelValMode')
    sel_val.set('Name', 'None')
    sel_val.text = '0'

    # Field Def - String type for Name field
    field_def_elem = SubElement(attrs, 'FieldDef')
    field_def_elem.set('Datatype', 'String')
    field_def_elem.text = 'Name'

    # DB Column - Name field is typically non-persistent
    db_col = SubElement(attrs, 'DBColumn')
    db_col_id = SubElement(db_col, 'Id')
    db_col_id.text = '0'

    return field_def


def build_cdo_field_element(
    name: str,
    action: str = XMLAction.CREATE,
    datatype: str = 'String',
    field_def_name: Optional[str] = None,
    description: Optional[str] = None,
    label_text: Optional[str] = None,
    db_column_name: Optional[str] = None,
    db_table_name: Optional[str] = None,
    visibility: int = Visibility.BASIC,
    ownership: int = Ownership.NONE,
    serialization: int = Serialization.DEFAULT,
    required: int = Required.NOT_REQUIRED,
    allow_client_read: bool = True,
    allow_client_update: bool = True,
    expose_to_ui: bool = True,
    is_list_type: bool = False,
    default_value: Optional[str] = None,
    default_value_expression: Optional[str] = None,
    current_value_expression: Optional[str] = None,
    sel_val_mode: int = SelValMode.NONE,
    sel_val_query_name: Optional[str] = None,
    object_type: Optional[str] = None,  # For Object datatype
) -> Element:
    """
    Build a CDOFieldDefinition XML element.

    Args:
        name: Field name
        action: XML action
        datatype: Data type name (String, Integer, Object, etc.)
        field_def_name: Field definition name (template)
        description: Field description
        label_text: Label text for UI
        db_column_name: Database column name
        db_table_name: Database table name
        visibility: Visibility level
        ownership: Ownership type
        serialization: Serialization type
        required: Required flag
        allow_client_read: Allow client to read
        allow_client_update: Allow client to update
        expose_to_ui: Expose to UI
        is_list_type: Is this a list field
        default_value: Default value
        default_value_expression: Default value expression
        current_value_expression: Current value expression
        sel_val_mode: Selection value mode
        sel_val_query_name: Selection value query name
        object_type: Object type CDO name (for Object datatype)

    Returns:
        CDOFieldDefinition Element
    """
    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', name)
    field_def.set('Action', action)

    attrs = SubElement(field_def, 'Attributes')

    # Normalize datatype names to match Designer conventions
    datatype_normalized = {
        'timestamp': 'TimeStamp',
        'Timestamp': 'TimeStamp',
        'boolean': 'Boolean',
        'integer': 'Integer',
        'string': 'String',
        'decimal': 'Decimal',
        'float': 'Float',
        'fixed': 'Fixed',
        'object': 'Object',
    }.get(datatype, datatype)

    # Field attributes matching Designer export format (order matters!)
    # SequenceNumber
    seq_elem = SubElement(attrs, 'SequenceNumber')
    seq_elem.text = '0'

    # IsListType
    list_elem = SubElement(attrs, 'IsListType')
    list_elem.text = 'True' if is_list_type else 'False'

    # IsTypeUnique
    type_unique_elem = SubElement(attrs, 'IsTypeUnique')
    type_unique_elem.text = 'False'

    # IsDerivedUnique
    derived_unique_elem = SubElement(attrs, 'IsDerivedUnique')
    derived_unique_elem.text = 'False'

    # WriteCurrentValue
    write_cur_elem = SubElement(attrs, 'WriteCurrentValue')
    write_cur_elem.text = 'False'

    # Required (numeric: 0=NotRequired, 1=SystemRequired, 2=UserRequired)
    req_elem = SubElement(attrs, 'Required')
    req_elem.text = str(required)

    # FieldDescription (not Description)
    desc_elem = SubElement(attrs, 'FieldDescription')
    desc_elem.text = create_cdata(description if description else '')

    # DefaultValue
    def_val_elem = SubElement(attrs, 'DefaultValue')
    def_val_elem.text = create_cdata(default_value if default_value else '')

    # DefaultValueExpression
    def_expr_elem = SubElement(attrs, 'DefaultValueExpression')
    def_expr_elem.text = create_cdata(default_value_expression if default_value_expression else '')

    # CurrentValueExpression
    cur_expr_elem = SubElement(attrs, 'CurrentValueExpression')
    cur_expr_elem.text = create_cdata(current_value_expression if current_value_expression else '')

    # AllowClientToRead
    read_elem = SubElement(attrs, 'AllowClientToRead')
    read_elem.text = 'True' if allow_client_read else 'False'

    # AllowClientToUpdate
    update_elem = SubElement(attrs, 'AllowClientToUpdate')
    update_elem.text = 'True' if allow_client_update else 'False'

    # MinItemCount / MaxItemCount
    min_elem = SubElement(attrs, 'MinItemCount')
    min_elem.text = '0'
    max_elem = SubElement(attrs, 'MaxItemCount')
    max_elem.text = '0'

    # Label
    label_elem = SubElement(attrs, 'Label')
    label_text_elem = SubElement(label_elem, 'Text')
    label_text_elem.text = create_cdata(label_text if label_text else name)

    # CDOFieldUsageName
    usage_elem = SubElement(attrs, 'CDOFieldUsageName')
    usage_name = SubElement(usage_elem, 'Name')
    usage_name.text = ''

    # ExposeToUI
    ui_elem = SubElement(attrs, 'ExposeToUI')
    ui_elem.text = 'True' if expose_to_ui else 'False'

    # List field elements (empty defaults)
    list_fk_elem = SubElement(attrs, 'ListForeignKeyCDOField')
    list_fk_name = SubElement(list_fk_elem, 'Name')
    list_fk_name.text = ''

    list_key_elem = SubElement(attrs, 'ListKeyCDOField')
    list_key_name = SubElement(list_key_elem, 'Name')
    list_key_name.text = ''

    list_seq_elem = SubElement(attrs, 'ListFieldSequence')
    list_seq_id = SubElement(list_seq_elem, 'Id')
    list_seq_id.text = '0'

    order_elem = SubElement(attrs, 'OrderByCDOFIeld')
    order_name = SubElement(order_elem, 'Name')
    order_name.text = ''

    # Boolean flags
    retain_elem = SubElement(attrs, 'RetainValue')
    retain_elem.text = 'False'

    ror_elem = SubElement(attrs, 'AllowROR')
    ror_elem.text = 'False'

    nonpers_elem = SubElement(attrs, 'IsNonPersistent')
    nonpers_elem.text = 'False'

    # Visibility (direct text, not nested Name)
    vis_elem = SubElement(attrs, 'Visibility')
    vis_elem.text = VISIBILITY_NAMES.get(visibility, 'Basic')

    # AllowSubtypes
    subtypes_elem = SubElement(attrs, 'AllowSubtypes')
    subtypes_elem.text = 'False'

    # Ownership (numeric: 0=None, 1=CurrentUser, etc.)
    own_elem = SubElement(attrs, 'Ownership')
    own_elem.text = str(ownership)

    # Serialization (numeric: 0=None, 1=All, 2=NameOnly, 3=Default)
    ser_elem = SubElement(attrs, 'Serialization')
    ser_elem.text = str(serialization)

    # Reverse / Negate
    reverse_elem = SubElement(attrs, 'Reverse')
    reverse_elem.text = 'True'

    negate_elem = SubElement(attrs, 'Negate')
    negate_elem.text = 'False'

    # CreateOnInitialize
    create_init_elem = SubElement(attrs, 'CreateOnInitialize')
    create_init_elem.text = 'False'

    # ProcessTextVariable
    proc_text_elem = SubElement(attrs, 'ProcessTextVariable')
    proc_text_elem.text = 'False'

    # CDOFieldName (at the end as in export)
    field_name_elem = SubElement(attrs, 'CDOFieldName')
    field_name_elem.text = name

    # SelValMode with Name attribute and text content
    sel_mode_elem = SubElement(attrs, 'SelValMode')
    sel_mode_name = SEL_VAL_MODE_NAMES.get(sel_val_mode, 'None')
    sel_mode_elem.set('Name', sel_mode_name)
    sel_mode_elem.text = str(sel_val_mode)

    # FieldDef (type) - comes after SelValMode in export format
    if datatype_normalized == 'Object' and object_type:
        # Object field - reference to another CDO
        field_def_elem = SubElement(attrs, 'FieldDef')
        field_def_elem.set('Datatype', 'Object')
        field_def_elem.text = object_type
    elif field_def_name:
        # Custom FieldDefinition provided - use as-is
        field_def_elem = SubElement(attrs, 'FieldDef')
        field_def_elem.set('Datatype', datatype_normalized)
        field_def_elem.text = field_def_name
    else:
        # Generic primitive type - wrap in brackets as per Designer convention
        field_def_elem = SubElement(attrs, 'FieldDef')
        field_def_elem.set('Datatype', datatype_normalized)
        field_def_elem.text = f"[{datatype_normalized}]"

    # DBColumn - comes last
    if db_column_name and db_table_name:
        db_col_elem = SubElement(attrs, 'DBColumn')
        col_name = SubElement(db_col_elem, 'Name')
        col_name.text = db_column_name
        table_name = SubElement(db_col_elem, 'DBTableName')
        table_name.text = db_table_name

    return field_def


def build_field_modification_element(
    field_name: str,
    modifications: Dict[str, Dict[str, Any]],
) -> Element:
    """
    Build a CDOFieldDefinition element for modifying existing field attributes.

    Args:
        field_name: Name of the field to modify
        modifications: Dictionary of attribute modifications
            {
                'AttributeName': {
                    'new_value': ...,
                    'expected_value': ...,
                    'new_name': ... (optional, for named values)
                    'expected_name': ... (optional)
                }
            }

    Returns:
        CDOFieldDefinition Element
    """
    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', field_name)
    field_def.set('Action', XMLAction.IMPORT)

    attrs = SubElement(field_def, 'Attributes')

    for attr_name, change in modifications.items():
        attr_elem = SubElement(attrs, attr_name)

        new_value = change.get('new_value')
        expected_value = change.get('expected_value')

        # Handle specific attribute types FIRST (before generic type checks)
        if attr_name == 'SelValQuery':
            # SelValQuery uses <Name> as child element: <NewValue><Name>query_name</Name></NewValue>
            new_elem = SubElement(attr_elem, 'NewValue')
            query_name_elem = SubElement(new_elem, 'Name')
            if isinstance(new_value, dict):
                query_name_elem.text = str(new_value.get('name', ''))
            else:
                query_name_elem.text = str(new_value) if new_value else ''

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            exp_query_name = SubElement(exp_elem, 'Name')
            if isinstance(expected_value, dict):
                exp_query_name.text = str(expected_value.get('name', ''))
            else:
                exp_query_name.text = str(expected_value) if expected_value else ''

        elif attr_name == 'SelValCLF':
            # SelValCLF uses <Name> as child element like SelValQuery
            new_elem = SubElement(attr_elem, 'NewValue')
            clf_name_elem = SubElement(new_elem, 'Name')
            if isinstance(new_value, dict):
                clf_name_elem.text = str(new_value.get('name', ''))
            else:
                clf_name_elem.text = str(new_value) if new_value else ''

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            exp_clf_name = SubElement(exp_elem, 'Name')
            if isinstance(expected_value, dict):
                exp_clf_name.text = str(expected_value.get('name', ''))
            else:
                exp_clf_name.text = str(expected_value) if expected_value else ''

        elif attr_name == 'CurrentValueExpression':
            # CDATA for expressions
            new_elem = SubElement(attr_elem, 'NewValue')
            new_elem.text = create_cdata(str(new_value) if new_value else '')

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            exp_elem.text = create_cdata(str(expected_value) if expected_value else '')

        elif attr_name in ('SelValMode', 'Visibility', 'Required', 'Ownership'):
            # Named values use Name as attribute: <NewValue Name="Query">2</NewValue>
            new_elem = SubElement(attr_elem, 'NewValue')
            if isinstance(new_value, dict):
                if 'name' in new_value:
                    new_elem.set('Name', str(new_value['name']))
                new_elem.text = str(new_value.get('value', ''))
            else:
                new_elem.text = str(new_value) if new_value is not None else ''

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            if isinstance(expected_value, dict):
                if 'name' in expected_value:
                    exp_elem.set('Name', str(expected_value['name']))
                exp_elem.text = str(expected_value.get('value', ''))
            else:
                exp_elem.text = str(expected_value) if expected_value is not None else ''

        elif isinstance(new_value, bool) or isinstance(expected_value, bool):
            # Boolean values
            new_elem = SubElement(attr_elem, 'NewValue')
            if isinstance(new_value, bool):
                new_elem.text = 'True' if new_value else 'False'
            else:
                new_elem.text = str(new_value) if new_value is not None else ''

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            if isinstance(expected_value, bool):
                exp_elem.text = 'True' if expected_value else 'False'
            else:
                exp_elem.text = str(expected_value) if expected_value is not None else ''

        else:
            # Generic handling for other attributes
            new_elem = SubElement(attr_elem, 'NewValue')
            new_elem.text = str(new_value) if new_value is not None else ''

            exp_elem = SubElement(attr_elem, 'ExpectedValue')
            exp_elem.text = str(expected_value) if expected_value is not None else ''

    return field_def


# =============================================================================
# Database Table Elements
# =============================================================================

def build_db_table_element(
    name: str,
    action: str = XMLAction.CREATE,
    table_type: int = DBTableType.INSTANCE_TABLE,
    category_name: str = 'Modeling2',
    description: Optional[str] = None,
    columns: Optional[List[Element]] = None,
    indexes: Optional[List[Element]] = None,
) -> Element:
    """
    Build a DBTableDefinition XML element.

    Args:
        name: Table name
        action: XML action
        table_type: Table type
        category_name: Storage category name
        description: Table description
        columns: List of DBColumnDefinition elements
        indexes: List of DBIndex elements

    Returns:
        DBTableDefinition Element
    """
    table_def = Element('DBTableDefinition')
    table_def.set('Name', name)
    table_def.set('Action', action)

    # Only add Attributes for Create action, not for Import (adding columns to existing table)
    if action == XMLAction.CREATE:
        attrs = SubElement(table_def, 'Attributes')

        # Table Name
        table_name_elem = SubElement(attrs, 'DBTableName')
        table_name_elem.text = name

        # Table Type
        type_elem = SubElement(attrs, 'DBTableType')
        type_name = SubElement(type_elem, 'Name')
        type_name.text = DB_TABLE_TYPE_NAMES.get(table_type, 'InstanceTable')

        # Category
        cat_elem = SubElement(attrs, 'DBCategory')
        cat_name = SubElement(cat_elem, 'Name')
        cat_name.text = category_name

        # Description
        if description:
            desc_elem = SubElement(attrs, 'TableDescription')
            desc_elem.text = create_cdata(description)

    # Columns - Designer uses <Columns> not <DBColumns>
    if columns:
        columns_elem = SubElement(table_def, 'Columns')
        for col in columns:
            columns_elem.append(col)

    # Indexes
    if indexes:
        indexes_elem = SubElement(table_def, 'DBIndexDefinitions')
        for idx in indexes:
            indexes_elem.append(idx)

    return table_def


# SQL type names as used in Designer XML (description values from SQLDataTypes table)
SQL_TYPE_XML_NAMES = {
    SQLDataType.SQL_WLONGVARCHAR: 'Long String',
    SQLDataType.SQL_BIT: 'Boolean',
    SQLDataType.SQL_LONGVARBINARY: 'SecurityDescriptor',
    SQLDataType.SQL_CHAR: 'Fixed Length String',
    SQLDataType.SQL_DECIMAL: 'Decimal',
    SQLDataType.SQL_INTEGER: 'Integer',
    SQLDataType.SQL_DOUBLE: 'Float',
    SQLDataType.SQL_VARCHAR: 'Variable Length String',
    SQLDataType.SQL_TIMESTAMP: 'TimeStamp',
}


def build_db_column_element(
    name: str,
    action: str = XMLAction.CREATE,
    sql_type: int = SQLDataType.SQL_VARCHAR,
    precision: int = 0,
    scale: int = 0,
    primary_key_sequence: int = 0,
    allow_null: bool = True,
    is_object_ref: bool = False,
    description: Optional[str] = None,
) -> Element:
    """
    Build a DBColumnDefinition XML element.

    Args:
        name: Column name
        action: XML action
        sql_type: SQL data type
        precision: Precision for string types (0 = default)
        scale: Scale for decimal types
        primary_key_sequence: Primary key sequence (0 = not PK)
        allow_null: Allow NULL values
        is_object_ref: True if this is an Object reference column (uses InstanceIdRef)
        description: Column description

    Returns:
        DBColumnDefinition Element
    """
    # Designer uses DBColumnDefinition, not DBColumn
    col_def = Element('DBColumnDefinition')
    col_def.set('Name', name)
    col_def.set('Action', action)

    attrs = SubElement(col_def, 'Attributes')

    # Column Name
    col_name_elem = SubElement(attrs, 'DBColumnName')
    col_name_elem.text = name

    # Description
    if description:
        desc_elem = SubElement(attrs, 'DBColumnDescription')
        desc_elem.text = create_cdata(description)

    # SQL Type - use Designer-friendly names (description values)
    type_elem = SubElement(attrs, 'SQLType')
    type_name = SubElement(type_elem, 'Name')
    type_name.text = SQL_TYPE_XML_NAMES.get(sql_type, 'Variable Length String')

    # Primary Key Sequence (always include, 0 = not PK)
    pk_elem = SubElement(attrs, 'PrimaryKeySequence')
    pk_elem.text = str(primary_key_sequence)

    # System permissions
    allow_update = SubElement(attrs, 'AllowSystemToUpdate')
    allow_update.text = 'True'
    allow_delete = SubElement(attrs, 'AllowSystemToDelete')
    allow_delete.text = 'True'

    # DBColumnUsage - InstanceIdRef for Object reference columns
    usage_elem = SubElement(attrs, 'DBColumnUsage')
    usage_name = SubElement(usage_elem, 'Name')
    usage_name.text = 'InstanceIdRef' if is_object_ref else ''

    # Precision (for string types)
    prec_elem = SubElement(attrs, 'Precision')
    prec_elem.text = str(precision)

    # Scale (for decimal types)
    scale_elem = SubElement(attrs, 'Scale')
    scale_elem.text = str(scale)

    return col_def


def build_db_index_element(
    name: str,
    action: str = XMLAction.CREATE,
    is_unique: bool = False,
    columns: Optional[List[str]] = None,
) -> Element:
    """
    Build a DBIndexDefinition XML element.

    Args:
        name: Index name
        action: XML action
        is_unique: Is unique index
        columns: List of column names

    Returns:
        DBIndexDefinition Element
    """
    idx_def = Element('DBIndexDefinition')
    idx_def.set('Name', name)
    idx_def.set('Action', action)

    attrs = SubElement(idx_def, 'Attributes')

    # Index Name
    idx_name_elem = SubElement(attrs, 'DBIndexName')
    idx_name_elem.text = name

    # Is Unique
    unique_elem = SubElement(attrs, 'IsUnique')
    unique_elem.text = 'True' if is_unique else 'False'

    # Index Entries (columns)
    if columns:
        entries_elem = SubElement(idx_def, 'DBIndexEntries')
        for i, col_name in enumerate(columns, 1):
            entry = SubElement(entries_elem, 'DBIndexEntry')
            entry.set('Action', action)

            entry_attrs = SubElement(entry, 'Attributes')

            col_elem = SubElement(entry_attrs, 'DBColumn')
            col_name_elem = SubElement(col_elem, 'Name')
            col_name_elem.text = col_name

            sort_elem = SubElement(entry_attrs, 'SortOrder')
            sort_elem.text = str(i)

    return idx_def


# =============================================================================
# Method and CLF Elements
# =============================================================================

def build_method_element(
    name: str,
    action: str = XMLAction.CREATE,
    event_type: str = 'UserDefinedCDOMethod',
    description: Optional[str] = None,
    permission_mask: int = 0,
    clf_functions: Optional[List[Element]] = None,
    clf_name: Optional[str] = None,
) -> Element:
    """
    Build a Method XML element with embedded CLF.

    Args:
        name: Method name
        action: XML action
        event_type: CLF event type name
        description: Method description
        permission_mask: Permission mask value
        clf_functions: List of CLFFunction elements
        clf_name: CLF definition name (if different from method name)

    Returns:
        Method Element
    """
    method = Element('Method')
    method.set('Name', name)
    method.set('Action', action)

    attrs = SubElement(method, 'Attributes')

    # Description
    if description:
        desc_elem = SubElement(attrs, 'Description')
        desc_elem.text = create_cdata(description)

    # Permission Mask
    perm_elem = SubElement(attrs, 'PermissionMask')
    mask_val = SubElement(perm_elem, 'MaskValue')
    mask_val.text = str(permission_mask)
    new_val = SubElement(perm_elem, 'NewValue')
    new_mask_val = SubElement(new_val, 'MaskValue')
    new_mask_val.text = str(permission_mask)
    mask_entries = SubElement(new_val, 'MaskEntries')

    # CLF Event
    event_elem = SubElement(attrs, 'CLFEventId')
    event_name = SubElement(event_elem, 'Name')
    event_name.text = event_type

    # Feature Membership
    feature_elem = SubElement(attrs, 'FeatureMembership')
    feature_elem.text = 'Base'

    # CLF Definition
    clf_def = SubElement(attrs, 'CLFDefinition')
    clf_def.set('Name', clf_name if clf_name else name)
    clf_def.set('Action', action)

    clf_attrs = SubElement(clf_def, 'Attributes')

    # CLF Functions
    if clf_functions:
        funcs_elem = SubElement(clf_attrs, 'CLFFunctions')
        for func in clf_functions:
            funcs_elem.append(func)

    return method


def build_field_event_element(
    event_name: str,
    action: str = XMLAction.CREATE,
    description: Optional[str] = None,
    permission_mask: int = 0,
    clf_functions: Optional[List[Element]] = None,
    clf_name: Optional[str] = None,
) -> Element:
    """
    Build a field-level Event XML element with embedded CLF.

    This creates an Event element to be nested inside a CDOFieldDefinition's Events section.
    Field-level events include: OnGetValue, SelectValuesEx, AfterUpdate, Validate, etc.

    Args:
        event_name: Event type name (e.g., 'OnGetValue', 'SelectValuesEx')
        action: XML action (Create, Import, etc.)
        description: Event description
        permission_mask: Permission mask value
        clf_functions: List of CLFFunction elements
        clf_name: CLF definition name

    Returns:
        Event Element for field-level event
    """
    event = Element('Event')
    event.set('Name', event_name)
    event.set('Action', action)

    attrs = SubElement(event, 'Attributes')

    # Description
    if description:
        desc_elem = SubElement(attrs, 'Description')
        desc_elem.text = create_cdata(description)

    # Permission Mask
    perm_elem = SubElement(attrs, 'PermissionMask')
    mask_val = SubElement(perm_elem, 'MaskValue')
    mask_val.text = str(permission_mask)
    new_val = SubElement(perm_elem, 'NewValue')
    new_mask_val = SubElement(new_val, 'MaskValue')
    new_mask_val.text = str(permission_mask)
    mask_entries = SubElement(new_val, 'MaskEntries')

    # CLF Event ID
    event_id_elem = SubElement(attrs, 'CLFEventId')
    event_id_name = SubElement(event_id_elem, 'Name')
    event_id_name.text = event_name

    # Feature Membership
    feature_elem = SubElement(attrs, 'FeatureMembership')
    feature_elem.text = 'Base'

    # CLF Definition
    clf_def = SubElement(attrs, 'CLFDefinition')
    clf_def.set('Name', clf_name if clf_name else event_name)
    clf_def.set('Action', action)

    clf_attrs = SubElement(clf_def, 'Attributes')

    # CLF Functions
    if clf_functions:
        funcs_elem = SubElement(clf_attrs, 'CLFFunctions')
        for func in clf_functions:
            funcs_elem.append(func)

    return event


def build_field_with_event_element(
    field_name: str,
    events: List[Element],
    action: str = XMLAction.IMPORT,
) -> Element:
    """
    Build a CDOFieldDefinition element with Events for importing field-level methods.

    This creates a minimal field definition that only contains Events, used when
    adding methods to existing fields.

    Args:
        field_name: Name of the existing field
        events: List of Event elements to add to the field
        action: XML action (default Import for existing fields)

    Returns:
        CDOFieldDefinition Element with Events
    """
    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', field_name)
    field_def.set('Action', action)

    # Empty Attributes (required for structure but not modifying field attributes)
    attrs = SubElement(field_def, 'Attributes')

    # Events section
    if events:
        events_elem = SubElement(field_def, 'Events')
        for event in events:
            events_elem.append(event)

    return field_def


def build_clf_function_element(
    function_name: str,
    sequence: int,
    action: str = XMLAction.CREATE,
    is_active: bool = True,
    parameters: Optional[List[Dict[str, Any]]] = None,
) -> Element:
    """
    Build a CLFFunction XML element.

    Args:
        function_name: Function name (e.g., 'setfieldex', 'if', 'call')
        sequence: Execution sequence number
        action: XML action
        is_active: Is function active
        parameters: List of parameter dicts with 'name', 'value', 'dynamic'

    Returns:
        CLFFunction Element
    """
    clf_func = Element('CLFFunction')
    clf_func.set('Name', function_name)
    clf_func.set('Action', action)

    attrs = SubElement(clf_func, 'Attributes')

    # Sequence
    seq_elem = SubElement(attrs, 'Sequence')
    seq_elem.text = str(sequence)

    # Is Active
    active_elem = SubElement(attrs, 'IsActive')
    active_elem.text = 'True' if is_active else 'False'

    # Function Parameters
    if parameters:
        params_elem = SubElement(attrs, 'FunctionParameters')
        for param in parameters:
            param_elem = SubElement(params_elem, 'FunctionParameter')
            param_elem.set('Name', param.get('name', ''))
            param_elem.set('Action', action)

            param_attrs = SubElement(param_elem, 'Attributes')

            # Value with CDATA
            value_elem = SubElement(param_attrs, 'Value')
            value_elem.text = create_cdata(str(param.get('value', '')))

            # Dynamic Parameter
            dynamic_elem = SubElement(param_attrs, 'DynamicParm')
            dynamic_elem.text = 'True' if param.get('dynamic', False) else 'False'

    return clf_func


# =============================================================================
# Label Elements
# =============================================================================

def build_label_category_element(
    category_name: str,
    labels: Optional[List[Dict[str, str]]] = None,
) -> Element:
    """
    Build a LabelCategory XML element.

    Args:
        category_name: Label category name
        labels: List of label dicts with 'name' and 'text'

    Returns:
        LabelCategory Element
    """
    cat_elem = Element('LabelCategory')
    cat_elem.set('Name', category_name)
    cat_elem.set('Action', XMLAction.IMPORT)

    attrs = SubElement(cat_elem, 'Attributes')

    if labels:
        labels_elem = SubElement(cat_elem, 'Labels')
        for label in labels:
            label_elem = SubElement(labels_elem, 'Label')
            label_elem.set('Name', label.get('name', ''))
            label_elem.set('Action', XMLAction.CREATE)

            label_attrs = SubElement(label_elem, 'Attributes')

            # Label Name
            name_elem = SubElement(label_attrs, 'LabelName')
            name_elem.text = label.get('name', '')

            # Label Text
            text_elem = SubElement(label_attrs, 'LabelText')
            text_elem.text = create_cdata(label.get('text', ''))

    return cat_elem


def build_label_definition_category(
    category_name: str,
    labels: Optional[List[Dict[str, str]]] = None,
) -> Element:
    """
    Build a LabelCategory XML element with LabelDefinitions (Designer export format).

    This is the format Designer uses for CSIField and CSICDOName categories.

    Args:
        category_name: Label category name (e.g., "CSIField", "CSICDOName")
        labels: List of label dicts with 'name' and 'default_value'

    Returns:
        LabelCategory Element
    """
    cat_elem = Element('LabelCategory')
    cat_elem.set('Name', category_name)
    cat_elem.set('Action', XMLAction.IMPORT)

    if labels:
        labels_elem = SubElement(cat_elem, 'LabelDefinitions')
        for label in labels:
            label_elem = SubElement(labels_elem, 'LabelDefinition')
            label_elem.set('Name', label.get('name', ''))
            label_elem.set('Action', XMLAction.CREATE)

            label_attrs = SubElement(label_elem, 'Attributes')

            # Name
            name_elem = SubElement(label_attrs, 'Name')
            name_elem.text = label.get('name', '')

            # Default Label Value
            value_elem = SubElement(label_attrs, 'DefaultLabelValue')
            value_elem.text = create_cdata(label.get('default_value', ''))

    return cat_elem


def build_csi_field_label(cdo_name: str, field_name: str, label_text: str) -> Dict[str, str]:
    """
    Build a CSIField label definition dict.

    Args:
        cdo_name: CDO name (e.g., "TI_PN")
        field_name: Field name (e.g., "Name")
        label_text: Label text (e.g., "TI PN Name")

    Returns:
        Dict for use with build_label_definition_category
    """
    return {
        'name': f"{cdo_name}_{field_name}",
        'default_value': label_text,
    }


def build_csi_cdo_name_label(cdo_name: str, display_name: str) -> Dict[str, str]:
    """
    Build a CSICDOName label definition dict.

    Args:
        cdo_name: CDO name (e.g., "TI_PN")
        display_name: Display name (e.g., "TI PN")

    Returns:
        Dict for use with build_label_definition_category
    """
    return {
        'name': f"CSICDOName_{cdo_name}",
        'default_value': display_name,
    }


# =============================================================================
# Query Definition Elements
# =============================================================================

def build_query_definition_element(
    name: str,
    query_text: str,
    action: str = XMLAction.CREATE,
    description: Optional[str] = None,
    query_type: str = "AdvancedQuery",
    query_category_id: int = 1,
    db_type: str = "Oracle",
    parameters: Optional[List[Dict[str, Any]]] = None,
) -> Element:
    """
    Build a QueryDefinition XML element.

    Args:
        name: Query name (e.g., "TI_TestQuery")
        query_text: SQL query text with parameters like ?paramName
        action: XML action (Create for new, Import for update)
        description: Query description (defaults to name)
        query_type: Query type (AdvancedQuery, SimpleQuery)
        query_category_id: Query category ID (1 = default)
        db_type: Database type for QueryText (Oracle, SQLServer)
        parameters: List of query parameters, each dict with:
            - name: Parameter name (e.g., "lot")
            - datatype: CPP data type (String, Integer, Boolean, etc.)
            - is_input: True if input parameter (default True)
            - is_list: True if list parameter (default False)
            - sequence: Parameter sequence (auto-incremented if not provided)

    Returns:
        QueryDefinition Element

    Example:
        build_query_definition_element(
            name="TI_GetLotByName",
            query_text="select * from containers where name = ?lot",
            description="Get lot by name",
            parameters=[
                {"name": "lot", "datatype": "String", "is_input": True}
            ]
        )
    """
    query_def = Element('QueryDefinition')
    query_def.set('Name', name)
    query_def.set('Action', action)

    attrs = SubElement(query_def, 'Attributes')

    # QueryCategoryId
    cat_id = SubElement(attrs, 'QueryCategoryId')
    cat_id.text = str(query_category_id)

    # Name
    q_name = SubElement(attrs, 'Name')
    q_name.text = name

    # Description
    desc = SubElement(attrs, 'Description')
    desc.text = create_cdata(description or name)

    # QueryType
    q_type = SubElement(attrs, 'QueryType')
    q_type.text = query_type

    # QueryTexts section
    query_texts = SubElement(query_def, 'QueryTexts')

    # Map db_type to DBTypeId
    db_type_ids = {
        "Oracle": 2,
        "SQLServer": 1,
    }

    query_text_elem = Element('QueryText')
    query_text_elem.set('Name', db_type)
    query_text_elem.set('Action', action)

    qt_attrs = SubElement(query_text_elem, 'Attributes')

    # QueryDefId reference
    query_def_id = SubElement(qt_attrs, 'QueryDefId')
    query_def_name = SubElement(query_def_id, 'Name')
    query_def_name.text = name

    # QueryText content
    qt_text = SubElement(qt_attrs, 'QueryText')
    qt_text.text = create_cdata(query_text)

    # DBTypeId
    db_type_elem = SubElement(qt_attrs, 'DBTypeId')
    db_type_elem.set('Name', db_type)
    db_type_elem.text = str(db_type_ids.get(db_type, 2))

    query_texts.append(query_text_elem)

    # Parameters section
    if parameters:
        params_elem = SubElement(query_def, 'Parameters')

        for idx, param in enumerate(parameters):
            param_name = param.get('name', f'Param{idx}')
            param_datatype = param.get('datatype', 'String')
            param_is_input = param.get('is_input', True)
            param_is_list = param.get('is_list', False)
            param_sequence = param.get('sequence', idx)

            param_elem = Element('QueryDefParm')
            param_elem.set('Name', param_name)
            param_elem.set('Action', action)

            p_attrs = SubElement(param_elem, 'Attributes')

            # Sequence
            seq = SubElement(p_attrs, 'Sequence')
            seq.text = str(param_sequence)

            # IsInputParm
            is_input = SubElement(p_attrs, 'IsInputParm')
            is_input.text = 'True' if param_is_input else 'False'

            # IsList
            is_list = SubElement(p_attrs, 'IsList')
            is_list.text = 'True' if param_is_list else 'False'

            # CPPDataType
            cpp_type = SubElement(p_attrs, 'CPPDataType')
            cpp_type.text = param_datatype

            # QueryDef reference
            q_def_ref = SubElement(p_attrs, 'QueryDef')
            q_def_ref_name = SubElement(q_def_ref, 'Name')
            q_def_ref_name.text = name

            params_elem.append(param_elem)

    return query_def


# =============================================================================
# Document Structure
# =============================================================================

def build_xml_document(
    cdo_definitions: Optional[List[Element]] = None,
    clf_definitions: Optional[List[Element]] = None,
    field_definitions: Optional[List[Element]] = None,
    db_table_definitions: Optional[List[Element]] = None,
    label_categories: Optional[List[Element]] = None,
    function_definitions: Optional[List[Element]] = None,
    query_definitions: Optional[List[Element]] = None,
    insite_features: Optional[List[Element]] = None,
    workspace_code: int = 200,
) -> Element:
    """
    Build complete InSiteMetaData XML document.

    Args:
        cdo_definitions: List of CDODefinition elements
        clf_definitions: List of CLFDefinition elements
        field_definitions: List of FieldDefinition elements
        db_table_definitions: List of DBTableDefinition elements
        label_categories: List of LabelCategory elements
        function_definitions: List of FunctionDefinition elements
        query_definitions: List of QueryDefinition elements
        insite_features: List of InSiteFeature elements
        workspace_code: Workspace code

    Returns:
        InSiteMetaData Element (root)
    """
    root = Element('InSiteMetaData')

    # Header
    header = SubElement(root, 'Header')

    version = SubElement(header, 'Version')
    version.text = '1.0'

    defaults = SubElement(header, 'Defaults')

    expected_values = SubElement(defaults, 'ExpectedValues')

    action_diff = SubElement(expected_values, 'ActionIfDifferent')
    action_diff.text = 'Prompt'

    action_desc = SubElement(expected_values, 'ActionIfDifferentForDescriptions')
    action_desc.text = 'Accept'

    action_query = SubElement(expected_values, 'ActionIfDifferentForQueryText')
    action_query.text = 'Prompt'

    action_label = SubElement(expected_values, 'ActionIfDifferentForLabelText')
    action_label.text = 'Prompt'

    label_proc = SubElement(defaults, 'LabelProcessing')
    assign_ids = SubElement(label_proc, 'AssignIDs')
    assign_ids.text = 'False'

    ws_code = SubElement(header, 'WorkspaceCode')
    ws_code.text = str(workspace_code)

    # Import section
    import_section = SubElement(root, 'Import')

    # CDO Definitions
    cdo_defs_elem = SubElement(import_section, 'CDODefinitions')
    if cdo_definitions:
        for cdo in cdo_definitions:
            cdo_defs_elem.append(cdo)

    # CLF Definitions
    clf_defs_elem = SubElement(import_section, 'CLFDefinitions')
    if clf_definitions:
        for clf in clf_definitions:
            clf_defs_elem.append(clf)

    # Field Definitions
    field_defs_elem = SubElement(import_section, 'FieldDefinitions')
    if field_definitions:
        for field in field_definitions:
            field_defs_elem.append(field)

    # DB Table Definitions
    table_defs_elem = SubElement(import_section, 'DBTableDefinitions')
    if db_table_definitions:
        for table in db_table_definitions:
            table_defs_elem.append(table)

    # Label Categories
    label_cats_elem = SubElement(import_section, 'LabelCategories')
    if label_categories:
        for cat in label_categories:
            label_cats_elem.append(cat)

    # Function Definitions
    func_defs_elem = SubElement(import_section, 'FunctionDefinitions')
    if function_definitions:
        for func in function_definitions:
            func_defs_elem.append(func)

    # Query Definitions
    query_defs_elem = SubElement(import_section, 'QueryDefinitions')
    if query_definitions:
        for query in query_definitions:
            query_defs_elem.append(query)

    # InSite Features
    features_elem = SubElement(import_section, 'InSiteFeatures')
    if insite_features:
        for feature in insite_features:
            features_elem.append(feature)

    return root


def format_xml(element: Element, encoding: str = 'UTF-8') -> str:
    """
    Format XML element to string with proper declaration and formatting.

    Args:
        element: Root XML element
        encoding: XML encoding

    Returns:
        Formatted XML string
    """
    xml_str = etree.tostring(
        element,
        pretty_print=True,
        xml_declaration=True,
        encoding=encoding,
    )
    return xml_str.decode(encoding)


# =============================================================================
# Enhanced Database Table Elements (Designer-compatible format)
# =============================================================================

def build_db_table_definition_element(
    name: str,
    action: str = XMLAction.CREATE,
    table_type_name: str = 'InstanceTable',
    category_name: str = 'Modeling',
    description: Optional[str] = None,
    propagate: bool = True,
    columns: Optional[List[Element]] = None,
    indexes: Optional[List[Element]] = None,
) -> Element:
    """
    Build a DBTableDefinition XML element in Designer-compatible format.

    Args:
        name: Table name
        action: XML action
        table_type_name: Table type name (e.g., 'InstanceTable')
        category_name: Storage category name (e.g., 'Modeling')
        description: Table description
        propagate: Propagate flag
        columns: List of DBColumnDefinition elements
        indexes: List of DBIndexDef elements

    Returns:
        DBTableDefinition Element
    """
    table_def = Element('DBTableDefinition')
    table_def.set('Name', name)
    table_def.set('Action', action)

    attrs = SubElement(table_def, 'Attributes')

    # Table Type
    type_elem = SubElement(attrs, 'DBTableType')
    type_name = SubElement(type_elem, 'Name')
    type_name.text = table_type_name

    # Table Category
    cat_elem = SubElement(attrs, 'DBTableCategory')
    cat_name = SubElement(cat_elem, 'Name')
    cat_name.text = category_name

    # Table Name
    table_name_elem = SubElement(attrs, 'DBTableName')
    table_name_elem.text = name

    # Table Description
    desc_elem = SubElement(attrs, 'DBTableDescription')
    desc_elem.text = create_cdata(description or name)

    # Propagate
    prop_elem = SubElement(attrs, 'Propagate')
    prop_elem.text = 'True' if propagate else 'False'

    # Columns
    if columns:
        columns_elem = SubElement(table_def, 'Columns')
        for col in columns:
            columns_elem.append(col)

    # Indexes
    if indexes:
        indexes_elem = SubElement(table_def, 'Indexes')
        for idx in indexes:
            indexes_elem.append(idx)

    return table_def


def build_junction_table_element(
    cdo_name: str,
    field_name: str,
    field_description: str,
    category_name: str = 'Modeling',
) -> Element:
    """
    Build a junction table (ListTable) for a persistent list field.

    Junction tables have a standard structure with 4 columns:
    - {CDOName}Id - FK to parent CDO (InstanceId, PK sequence 1)
    - FieldId - Integer, PK sequence 2
    - Sequence - Integer, PK sequence 3
    - {FieldName}Id - FK to list item type (InstanceIdRef)

    Args:
        cdo_name: Name of the CDO that owns the list field (e.g., 'TI_PN')
        field_name: Name of the list field (e.g., 'ss_InstructionVariable')
        field_description: Description of the list field
        category_name: Storage category name (e.g., 'Modeling')

    Returns:
        DBTableDefinition Element for the junction table
    """
    # Truncate table name to 30 characters (SQL Server/Designer limit)
    full_table_name = f"{cdo_name}{field_name}"
    table_name = truncate_table_name(full_table_name)

    # Build the 4 standard columns for junction tables
    columns = []

    # Column 1: {CDOName}Id - FK to parent CDO (truncate column name to 30 chars)
    pk_col_name = truncate_column_name(cdo_name, 'Id')
    col1 = build_db_column_definition_element(
        name=pk_col_name,
        sequence=1,
        description='InstanceId',
        sql_type_name='Fixed Length String',
        primary_key_sequence=1,
        allow_system_to_update=True,
        allow_system_to_delete=True,
        column_usage_name='InstanceId',
        precision=0,
        scale=0,
    )
    columns.append(col1)

    # Column 2: FieldId - Integer, PK
    col2 = build_db_column_definition_element(
        name='FieldId',
        sequence=2,
        description='FieldId',
        sql_type_name='Integer',
        primary_key_sequence=2,
        allow_system_to_update=True,
        allow_system_to_delete=True,
        column_usage_name='FieldId',
        precision=0,
        scale=0,
    )
    columns.append(col2)

    # Column 3: Sequence - Integer, PK
    col3 = build_db_column_definition_element(
        name='Sequence',
        sequence=3,
        description='Sequence',
        sql_type_name='Integer',
        primary_key_sequence=3,
        allow_system_to_update=True,
        allow_system_to_delete=True,
        column_usage_name='SequenceNumber',
        precision=0,
        scale=0,
    )
    columns.append(col3)

    # Column 4: {FieldName}Id - FK to list item type
    col4 = build_db_column_definition_element(
        name=f"{field_name}Id",
        sequence=4,
        description=field_description,
        sql_type_name='Fixed Length String',
        primary_key_sequence=0,
        allow_system_to_update=True,
        allow_system_to_delete=True,
        column_usage_name='InstanceIdRef',
        precision=0,
        scale=0,
    )
    columns.append(col4)

    # Build the table definition
    table_def = build_db_table_definition_element(
        name=table_name,
        table_type_name='ListTable',
        category_name=category_name,
        description=field_description,
        propagate=True,
        columns=columns,
        indexes=[],  # Junction tables typically don't have explicit indexes
    )

    return table_def


def build_db_column_definition_element(
    name: str,
    action: str = XMLAction.CREATE,
    sequence: int = 1,
    description: Optional[str] = None,
    sql_type_name: str = 'Variable Length String',
    primary_key_sequence: int = 0,
    allow_system_to_update: bool = True,
    allow_system_to_delete: bool = True,
    column_usage_name: Optional[str] = None,
    precision: int = 50,
    scale: int = 0,
    force_to_upper: bool = False,
    force_to_lower: bool = False,
    case_sensitive: bool = False,
) -> Element:
    """
    Build a DBColumnDefinition XML element in Designer-compatible format.

    Args:
        name: Column name
        action: XML action
        sequence: Column sequence number
        description: Column description
        sql_type_name: SQL type name (e.g., 'Integer', 'Variable Length String', 'Fixed Length String')
        primary_key_sequence: Primary key sequence (0 = not PK, 1+ = PK position)
        allow_system_to_update: Allow system to update
        allow_system_to_delete: Allow system to delete
        column_usage_name: Column usage name (e.g., 'InstanceId', 'InstanceIdRef')
        precision: Precision value
        scale: Scale value
        force_to_upper: Force to upper case
        force_to_lower: Force to lower case
        case_sensitive: Case sensitive

    Returns:
        DBColumnDefinition Element
    """
    col_def = Element('DBColumnDefinition')
    col_def.set('Name', name)
    col_def.set('Action', action)

    attrs = SubElement(col_def, 'Attributes')

    # Sequence
    seq_elem = SubElement(attrs, 'DBColumnSequence')
    seq_elem.text = str(sequence)

    # Column Name
    col_name_elem = SubElement(attrs, 'DBColumnName')
    col_name_elem.text = name

    # Description
    desc_elem = SubElement(attrs, 'DBColumnDescription')
    desc_elem.text = create_cdata(description or name)

    # SQL Type
    sql_elem = SubElement(attrs, 'SQLType')
    sql_name = SubElement(sql_elem, 'Name')
    sql_name.text = sql_type_name

    # Primary Key Sequence
    pk_elem = SubElement(attrs, 'PrimaryKeySequence')
    pk_elem.text = str(primary_key_sequence)

    # Allow System To Update
    update_elem = SubElement(attrs, 'AllowSystemToUpdate')
    update_elem.text = 'True' if allow_system_to_update else 'False'

    # Allow System To Delete
    delete_elem = SubElement(attrs, 'AllowSystemToDelete')
    delete_elem.text = 'True' if allow_system_to_delete else 'False'

    # Column Usage
    usage_elem = SubElement(attrs, 'DBColumnUsage')
    usage_name = SubElement(usage_elem, 'Name')
    usage_name.text = column_usage_name or ''

    # Precision
    prec_elem = SubElement(attrs, 'Precision')
    prec_elem.text = str(precision)

    # Scale
    scale_elem = SubElement(attrs, 'Scale')
    scale_elem.text = str(scale)

    # Force To Upper
    upper_elem = SubElement(attrs, 'ForceToUpper')
    upper_elem.text = 'True' if force_to_upper else 'False'

    # Force To Lower
    lower_elem = SubElement(attrs, 'ForceToLower')
    lower_elem.text = 'True' if force_to_lower else 'False'

    # Case Sensitive
    case_elem = SubElement(attrs, 'CaseSensitive')
    case_elem.text = 'True' if case_sensitive else 'False'

    # Associated DB Column
    assoc_elem = SubElement(attrs, 'AssociatedDBColumn')
    assoc_id = SubElement(assoc_elem, 'Id')
    assoc_id.text = '0'

    return col_def


def build_db_index_def_element(
    name: str,
    table_name: str,
    action: str = XMLAction.CREATE,
    description: Optional[str] = None,
    is_unique: bool = True,
    is_disabled: bool = False,
    columns: Optional[List[Dict[str, Any]]] = None,
) -> Element:
    """
    Build a DBIndexDef XML element in Designer-compatible format.

    Args:
        name: Index name
        table_name: Table name
        action: XML action
        description: Index description
        is_unique: Is unique index
        is_disabled: Is disabled index
        columns: List of column dicts with 'name', 'sequence', 'sort_order'

    Returns:
        DBIndexDef Element
    """
    idx_def = Element('DBIndexDef')
    idx_def.set('Name', name)
    idx_def.set('Action', action)

    attrs = SubElement(idx_def, 'Attributes')

    # Index Name
    name_elem = SubElement(attrs, 'Name')
    name_elem.text = name

    # Description
    desc_elem = SubElement(attrs, 'DBIndexDescription')
    desc_elem.text = create_cdata(description or f"{table_name} index")

    # Is Unique
    unique_elem = SubElement(attrs, 'IsUnique')
    unique_elem.text = 'True' if is_unique else 'False'

    # Is Disabled
    disable_elem = SubElement(attrs, 'IsDisable')
    disable_elem.text = 'True' if is_disabled else 'False'

    # DB Table
    table_elem = SubElement(attrs, 'DBTable')
    table_name_elem = SubElement(table_elem, 'Name')
    table_name_elem.text = table_name

    # Index Entries
    if columns:
        entries_elem = SubElement(idx_def, 'IndexEntries')
        for col in columns:
            entry_elem = SubElement(entries_elem, 'DBIndexEntry')
            entry_elem.set('Name', col.get('name', ''))
            entry_elem.set('Action', action)

            entry_attrs = SubElement(entry_elem, 'Attributes')

            # Sequence
            seq_elem = SubElement(entry_attrs, 'Sequence')
            seq_elem.text = str(col.get('sequence', 1))

            # Sort Order
            sort_elem = SubElement(entry_attrs, 'SortOrder')
            sort_elem.text = col.get('sort_order', 'Ascending')

            # DB Column reference
            col_elem = SubElement(entry_attrs, 'DBColumn')
            col_name = SubElement(col_elem, 'Name')
            col_name.text = col.get('name', '')
            col_table = SubElement(col_elem, 'DBTableName')
            col_table.text = table_name

    return idx_def


def build_complete_cdo_field_element(
    field_info: Dict[str, Any],
    new_table_name: str,
    new_column_name: str,
    new_object_type: Optional[str] = None,
    new_list_fk_cdo: Optional[str] = None,
    new_list_key_cdo: Optional[str] = None,
    new_order_by_cdo: Optional[str] = None,
    junction_table_name: Optional[str] = None,
    junction_column_name: Optional[str] = None,
) -> Element:
    """
    Build a complete CDOFieldDefinition element for inherited fields with DB column mapping.

    Used when subclassing an abstract CDO - all inherited fields need to be
    recreated with their DB column mappings pointing to the new table.

    Args:
        field_info: Dictionary with complete field info from database
        new_table_name: New table name for DB column mapping
        new_column_name: New column name for DB column mapping
        new_object_type: New object type name (for Object fields needing retype)
        new_list_fk_cdo: New CDO name for ListForeignKeyCDOField (for list fields)
        new_list_key_cdo: New CDO name for ListKeyCDOField (for list fields)
        new_order_by_cdo: New CDO name for OrderByCDOField (for list fields)
        junction_table_name: Junction table name for persistent list fields
        junction_column_name: Junction column name for persistent list fields

    Returns:
        CDOFieldDefinition Element
    """
    field_name = field_info.get('FieldName')
    is_non_persistent = field_info.get('IsNonpersistent', False)
    is_list_type = field_info.get('IsListType', False)

    field_def = Element('CDOFieldDefinition')
    field_def.set('Name', field_name)
    field_def.set('Action', XMLAction.CREATE)

    attrs = SubElement(field_def, 'Attributes')

    # Sequence Number
    seq = SubElement(attrs, 'SequenceNumber')
    seq.text = str(field_info.get('SequenceNumber', 0))

    # Is List Type
    is_list = SubElement(attrs, 'IsListType')
    is_list.text = 'True' if is_list_type else 'False'

    # Is Type Unique
    is_type_unique = SubElement(attrs, 'IsTypeUnique')
    is_type_unique.text = 'True' if field_info.get('IsTypeUnique') else 'False'

    # Is Derived Unique
    is_derived_unique = SubElement(attrs, 'IsDerivedUnique')
    is_derived_unique.text = 'True' if field_info.get('IsDerivedUnique') else 'False'

    # Write Current Value
    write_cv = SubElement(attrs, 'WriteCurrentValue')
    write_cv.text = 'True' if field_info.get('WriteCurrentValue') else 'False'

    # Required
    required = SubElement(attrs, 'Required')
    required.text = str(field_info.get('Required', 0))

    # Field Description
    desc = SubElement(attrs, 'FieldDescription')
    desc.text = create_cdata(field_info.get('FieldDescription') or '')

    # Default Value
    default_val = SubElement(attrs, 'DefaultValue')
    default_val.text = create_cdata(field_info.get('DefaultValue') or '')

    # Default Value Expression
    default_expr = SubElement(attrs, 'DefaultValueExpression')
    default_expr.text = create_cdata(field_info.get('DefaultValueExpression') or '')

    # Current Value Expression
    current_expr = SubElement(attrs, 'CurrentValueExpression')
    current_expr.text = create_cdata(field_info.get('CurrentValueExpression') or '')

    # Allow Client To Read
    allow_read = SubElement(attrs, 'AllowClientToRead')
    allow_read.text = 'True' if field_info.get('AllowClientToRead') else 'False'

    # Allow Client To Update
    allow_update = SubElement(attrs, 'AllowClientToUpdate')
    allow_update.text = 'True' if field_info.get('AllowClientToUpdate') else 'False'

    # Min Item Count
    min_count = SubElement(attrs, 'MinItemCount')
    min_count.text = str(field_info.get('MinItemCount', 0))

    # Max Item Count
    max_count = SubElement(attrs, 'MaxItemCount')
    max_count.text = str(field_info.get('MaxItemCount', 0))

    # Label
    label = SubElement(attrs, 'Label')
    label_text = SubElement(label, 'Text')
    label_text.text = create_cdata(field_info.get('LabelText') or field_name)

    # CDO Field Usage Name
    # Only include known usage names - fields without special usage should have empty name
    # Known usage names: InstanceID, Name, BaseId, RORId, ChangeCount, CDOType, etc.
    cdo_field_usage_id = field_info.get('CDOFieldUsageId', 0)
    usage_name = field_info.get('CDOFieldUsageName', '')
    # CDOFieldUsageId = 0 means no special usage - should output empty name
    if cdo_field_usage_id == 0:
        usage_name = ''
    cdo_field_usage = SubElement(attrs, 'CDOFieldUsageName')
    usage_name_elem = SubElement(cdo_field_usage, 'Name')
    usage_name_elem.text = usage_name or ''

    # Expose To UI
    expose_ui = SubElement(attrs, 'ExposeToUI')
    expose_ui.text = 'True' if field_info.get('ExposeToUI') else 'False'

    # List Field References (for list fields)
    # IMPORTANT: Database naming is OPPOSITE to XML naming:
    # - DB "FKFieldName" (ListFieldReferenced) = field on PARENT = XML "ListKeyCDOField"
    # - DB "KeyFieldName" (ListFieldParent) = field on LIST ITEM = XML "ListForeignKeyCDOField"
    list_fk = SubElement(attrs, 'ListForeignKeyCDOField')
    list_fk_name = SubElement(list_fk, 'Name')
    fk_field_name = field_info.get('KeyFieldName') or ''  # Note: swapped - uses KeyFieldName for FK
    list_fk_name.text = fk_field_name
    if fk_field_name and new_list_fk_cdo:
        list_fk_cdo = SubElement(list_fk, 'CDOName')
        list_fk_cdo.text = new_list_fk_cdo

    # ListKeyCDOField
    list_key = SubElement(attrs, 'ListKeyCDOField')
    list_key_name = SubElement(list_key, 'Name')
    key_field_name = field_info.get('FKFieldName') or ''  # Note: swapped - uses FKFieldName for Key
    list_key_name.text = key_field_name
    if key_field_name and new_list_key_cdo:
        list_key_cdo = SubElement(list_key, 'CDOName')
        list_key_cdo.text = new_list_key_cdo

    # ListFieldSequence
    list_seq = SubElement(attrs, 'ListFieldSequence')
    list_seq_id = SubElement(list_seq, 'Id')
    list_seq_id.text = str(field_info.get('ListFieldSequence', 0))

    # OrderByCDOFIeld
    order_by = SubElement(attrs, 'OrderByCDOFIeld')  # Note: Designer exports with 'FIeld' (capital I)
    order_by_name = SubElement(order_by, 'Name')
    # OrderBy field is usually 'Revision' for RDO pattern
    order_field_name = field_info.get('OrderByFieldName', '')
    if is_list_type and not order_field_name:
        # For Revisions list, the OrderBy is typically 'Revision' on the FK CDO
        order_field_name = 'Revision' if field_name == 'Revisions' else ''
    order_by_name.text = order_field_name
    if order_field_name and new_order_by_cdo:
        order_by_cdo = SubElement(order_by, 'CDOName')
        order_by_cdo.text = new_order_by_cdo

    # Retain Value
    retain = SubElement(attrs, 'RetainValue')
    retain.text = 'True' if field_info.get('RetainValue') else 'False'

    # Allow ROR
    allow_ror = SubElement(attrs, 'AllowROR')
    allow_ror.text = 'True' if field_info.get('AllowROR') else 'False'

    # Is Non Persistent
    non_persist = SubElement(attrs, 'IsNonPersistent')
    non_persist.text = 'True' if is_non_persistent else 'False'

    # Visibility
    vis = SubElement(attrs, 'Visibility')
    vis.text = VISIBILITY_NAMES.get(field_info.get('Visibility', 1), 'Basic')

    # Allow Subtypes
    allow_sub = SubElement(attrs, 'AllowSubtypes')
    allow_sub.text = 'True' if field_info.get('AllowSubtypes') else 'False'

    # Ownership
    ownership = SubElement(attrs, 'Ownership')
    ownership.text = str(field_info.get('Ownership', 0))

    # Serialization
    ser = SubElement(attrs, 'Serialization')
    ser.text = str(field_info.get('Serialization', 3))

    # Reverse
    reverse = SubElement(attrs, 'Reverse')
    reverse.text = 'True' if field_info.get('Reverse', True) else 'False'

    # Negate
    negate = SubElement(attrs, 'Negate')
    negate.text = 'True' if field_info.get('Negate') else 'False'

    # Create On Initialize
    create_init = SubElement(attrs, 'CreateOnInitialize')
    create_init.text = 'True' if field_info.get('CreateOnInitialize') else 'False'

    # Process Text Variable
    process_text = SubElement(attrs, 'ProcessTextVariable')
    process_text.text = 'True' if field_info.get('ProcessTextVariable') else 'False'

    # CDO Field Name
    cdo_field_name = SubElement(attrs, 'CDOFieldName')
    cdo_field_name.text = field_name

    # Sel Val Mode
    sel_val_mode = field_info.get('SelValMode', 0)
    sel_val_mode_names = {0: 'None', 1: 'Static', 2: 'Query', 3: 'CLF'}
    sel_val = SubElement(attrs, 'SelValMode')
    sel_val.set('Name', sel_val_mode_names.get(sel_val_mode, 'None'))
    sel_val.text = str(sel_val_mode)

    # Field Def - use new_object_type if provided, otherwise use original FieldDefName
    cpp_type_id = field_info.get('CPPDataTypeID', 0)
    cpp_type_name = field_info.get('CPPDataTypeName', 'String')
    field_def_name = field_info.get('FieldDefName', '')

    field_def_elem = SubElement(attrs, 'FieldDef')
    if cpp_type_id == 5:  # Object type
        field_def_elem.set('Datatype', 'Object')
        # Use new_object_type if this field needs retyping, otherwise use original type
        # The FieldDefName for Object fields IS the CDO type name
        field_def_elem.text = new_object_type if new_object_type else field_def_name
    else:
        # Map CPPDataType to XML datatype name
        # CPPDataTypeID values from CPPDataTypes table:
        # 1=Integer, 2=Float, 3=Fixed, 4=String, 5=Object, 6=TimeStamp, 7=Boolean, 9=Decimal
        datatype_map = {
            1: 'Integer',    # Integer
            2: 'Float',      # Float
            3: 'Fixed',      # Fixed
            4: 'String',     # String
            6: 'TimeStamp',  # TimeStamp (capital S)
            7: 'Boolean',    # Boolean
            9: 'Decimal',    # Decimal
        }
        field_def_elem.set('Datatype', datatype_map.get(cpp_type_id, 'String'))
        field_def_elem.text = field_def_name

    # DB Column - either Name/DBTableName (persistent) or Id=0 (non-persistent)
    db_col = SubElement(attrs, 'DBColumn')
    if is_list_type:
        # List fields: use junction table if persistent, otherwise Id=0
        if not is_non_persistent and junction_table_name and junction_column_name:
            db_col_name = SubElement(db_col, 'Name')
            db_col_name.text = junction_column_name
            db_col_table = SubElement(db_col, 'DBTableName')
            db_col_table.text = junction_table_name
        else:
            db_col_id = SubElement(db_col, 'Id')
            db_col_id.text = '0'
    elif not is_non_persistent and new_column_name and new_table_name:
        # Regular fields: use the main table
        db_col_name = SubElement(db_col, 'Name')
        db_col_name.text = new_column_name
        db_col_table = SubElement(db_col, 'DBTableName')
        db_col_table.text = new_table_name
    else:
        db_col_id = SubElement(db_col, 'Id')
        db_col_id.text = '0'

    return field_def


# =============================================================================
# Column Name Mapping Utilities
# =============================================================================

# Database identifier maximum length (Oracle/SQL Server limit)
DB_IDENTIFIER_MAX_LENGTH = 30

# Field name maximum length (Designer limit)
FIELD_NAME_MAX_LENGTH = 32

# Table name maximum length (Designer limit)
TABLE_NAME_MAX_LENGTH = 30


def truncate_field_name(field_name: str, max_length: int = FIELD_NAME_MAX_LENGTH) -> str:
    """
    Truncate field name to fit within Designer's field name length limit.

    Args:
        field_name: The field name to truncate
        max_length: Maximum allowed length (default 32)

    Returns:
        Truncated field name
    """
    if len(field_name) <= max_length:
        return field_name
    return field_name[:max_length]


def truncate_table_name(table_name: str, max_length: int = TABLE_NAME_MAX_LENGTH) -> str:
    """
    Truncate table name to fit within Designer's table name length limit.

    Args:
        table_name: The table name to truncate
        max_length: Maximum allowed length (default 30)

    Returns:
        Truncated table name
    """
    if len(table_name) <= max_length:
        return table_name
    return table_name[:max_length]


def truncate_column_name(base_part: str, suffix: str, max_length: int = DB_IDENTIFIER_MAX_LENGTH) -> str:
    """
    Truncate column name to fit within database identifier length limit.

    Designer truncates from the END of the base part (table name portion)
    to fit the total within the limit while preserving the suffix.

    Example:
        base='ElectronicProcedure_ManuallBas', suffix='Name' (34 chars)
        -> 'ElectronicProcedure_ManualName' (30 chars)

    Args:
        base_part: The base/table name part of the column name
        suffix: The suffix to append (e.g., 'Id', 'Name')
        max_length: Maximum allowed length (default 30)

    Returns:
        Truncated column name
    """
    full_name = base_part + suffix
    if len(full_name) <= max_length:
        return full_name

    # Calculate how many chars to remove from base part
    chars_to_remove = len(full_name) - max_length
    truncated_base = base_part[:-chars_to_remove]
    return truncated_base + suffix


def get_db_column_name_for_field(
    field_name: str,
    field_info: Dict[str, Any],
    new_cdo_name: str,
    new_base_cdo_name: Optional[str] = None,
) -> str:
    """
    Determine the correct DB column name for a field in a new table.

    Designer uses specific naming patterns:
    - InstanceID field -> [CDOName]Id (primary key)
    - Name field (on Base) -> [CDOName]Name
    - Base field (on Revision) -> [BaseCDOName]Id
    - Object reference fields -> [FieldName]Id
    - Other fields -> Same as FieldName

    Args:
        field_name: Field name
        field_info: Field info dict
        new_cdo_name: New CDO name
        new_base_cdo_name: New Base CDO name (for Revision CDOs)

    Returns:
        Column name string
    """
    cdo_field_usage_name = field_info.get('CDOFieldUsageName', '')

    # InstanceID field -> [CDOName]Id (truncated if needed)
    if cdo_field_usage_name == 'InstanceID':
        return truncate_column_name(new_cdo_name, 'Id')

    # Name field -> [CDOName]Name (for Base CDOs and new tables)
    # Always rename Name field when creating table, even if parent had no column
    if cdo_field_usage_name == 'Name':
        return truncate_column_name(new_cdo_name, 'Name')

    # Base field (BaseId) -> [BaseCDOName]Id
    if cdo_field_usage_name == 'BaseId' and new_base_cdo_name:
        return truncate_column_name(new_base_cdo_name, 'Id')

    # RORId (RevOfRcd) field -> RevOfRcdId
    if cdo_field_usage_name == 'RORId':
        return 'RevOfRcdId'

    # Object reference fields -> [FieldName]Id
    cpp_type_id = field_info.get('CPPDataTypeID', 0)
    if cpp_type_id == 5:  # Object type
        # Special case: ServiceHistorySummary's Parent field references HistoryMainline
        # The column should be named after the referenced type (HistoryMainlineId), not the field (ParentId)
        field_def_name = field_info.get('FieldDefName', '')
        if field_name == 'Parent' and field_def_name == 'HistoryMainline':
            return 'HistoryMainlineId'

        # Preserve specific column names from parent if available
        orig_col_name = field_info.get('DBColumnName', '')
        if orig_col_name:
            # Check if it ends with 'Id' and matches a pattern
            if orig_col_name.endswith('Id'):
                return truncate_column_name(field_name, 'Id')
            # Truncate original column name if too long
            if len(orig_col_name) > DB_IDENTIFIER_MAX_LENGTH:
                return orig_col_name[:DB_IDENTIFIER_MAX_LENGTH]
            return orig_col_name
        return truncate_column_name(field_name, 'Id')

    # Default: use field name as column name (truncate if needed)
    if len(field_name) > DB_IDENTIFIER_MAX_LENGTH:
        return field_name[:DB_IDENTIFIER_MAX_LENGTH]
    return field_name


def get_sql_type_for_field(field_info: Dict[str, Any]) -> tuple:
    """
    Get SQL type name and precision for a field.

    Args:
        field_info: Field info dict

    Returns:
        Tuple of (sql_type_name, precision, scale, column_usage_name)
    """
    cpp_type_id = field_info.get('CPPDataTypeID', 0)
    sql_type_value = field_info.get('SQLTypeValue')  # Don't default to 0
    precision = field_info.get('PrecisionValue') or 0
    scale = field_info.get('Scale') or 0
    column_usage = field_info.get('ColumnUsageId') or 0

    # Column usage names
    column_usage_names = {
        1: 'InstanceId',
        2: 'InstanceIdRef',
        3: 'ChangeCount',
    }
    column_usage_name = column_usage_names.get(column_usage, '')

    # If we have SQLTypeValue from the database column, use it
    if sql_type_value is not None and sql_type_value > 0:
        sql_type_names = {
            1: 'Integer',
            2: 'Decimal',
            3: 'Integer',  # Boolean stored as Integer (0/1)
            4: 'Fixed Length String',
            5: 'Variable Length String',
            6: 'DateTime',
            7: 'Binary',
        }
        sql_type_name = sql_type_names.get(sql_type_value, 'Variable Length String')
        return (sql_type_name, precision, scale, column_usage_name)

    # Otherwise infer from CPP type
    # CPPDataTypeID values from CPPDataTypes table:
    # 1=Integer, 2=Float, 3=Fixed, 4=String, 5=Object, 6=TimeStamp, 7=Boolean, 9=Decimal
    cpp_to_sql = {
        1: ('Integer', 10, 0),                   # Integer -> INTEGER
        2: ('Decimal', 18, 4),                   # Float -> DECIMAL
        3: ('Decimal', 18, 4),                   # Fixed -> DECIMAL
        4: ('Variable Length String', 50, 0),    # String -> VARCHAR
        5: ('Fixed Length String', 0, 0),        # Object -> CHAR (GUID reference)
        6: ('DateTime', 0, 0),                   # TimeStamp -> DATETIME
        7: ('Integer', 1, 0),                    # Boolean -> INTEGER (stored as 0/1)
        9: ('Decimal', 18, 4),                   # Decimal -> DECIMAL
    }

    default = ('Variable Length String', 50, 0)
    type_info = cpp_to_sql.get(cpp_type_id, default)
    return (type_info[0], precision or type_info[1], scale or type_info[2], column_usage_name)
