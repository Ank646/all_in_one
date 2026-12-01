"""
High-level XML generators for Opcenter Designer import files.

These are the main functions exposed as MCP tools for generating
CDOs, fields, methods, and modifications.
"""

import logging
import os
import re
import tempfile
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

logger = logging.getLogger(__name__)

from .constants import (
    CDOUsageMask,
    StorageCategory,
    Visibility,
    Ownership,
    Serialization,
    Required,
    SelValMode,
    CPPDataType,
    SQLDataType,
    DBTableType,
    XMLAction,
    STORAGE_CATEGORY_NAMES,
    STORAGE_CATEGORY_IDS,
    CPP_DATA_TYPE_FROM_NAME,
    CPP_TO_SQL_TYPE,
    needs_table,
)

from .db_queries import CDOStructureQuery, RelatedCDOs

from .element_builders import (
    build_cdo_definition_element,
    build_cdo_definition_for_import,
    build_cdo_field_element,
    build_cdo_field_retype_element,
    build_name_field_element,
    build_field_modification_element,
    build_db_table_element,
    build_db_column_element,
    build_db_index_element,
    build_method_element,
    build_field_event_element,
    build_field_with_event_element,
    build_clf_function_element,
    build_label_category_element,
    build_label_definition_category,
    build_csi_field_label,
    build_csi_cdo_name_label,
    build_query_definition_element,
    build_xml_document,
    format_xml,
    _format_display_name,
    # New Designer-compatible builders for table creation
    build_db_table_definition_element,
    build_db_column_definition_element,
    build_db_index_def_element,
    build_complete_cdo_field_element,
    build_junction_table_element,
    get_db_column_name_for_field,
    get_sql_type_for_field,
    truncate_column_name,
    truncate_field_name,
    truncate_table_name,
    FIELD_NAME_MAX_LENGTH,
    TABLE_NAME_MAX_LENGTH,
)


# =============================================================================
# Helper Functions
# =============================================================================

def normalize_sel_val_mode(value) -> int:
    """
    Normalize sel_val_mode to integer.

    Accepts:
        - Integer: 0, 1, 2, 3
        - String: 'None', 'Static', 'Query', 'CLF' (case-insensitive)

    Returns:
        Integer sel_val_mode value (0-3)
    """
    if value is None:
        return SelValMode.NONE

    if isinstance(value, int):
        return value

    if isinstance(value, str):
        mapping = {
            'none': SelValMode.NONE,
            'static': SelValMode.STATIC,
            'query': SelValMode.QUERY,
            'clf': SelValMode.CLF,
        }
        return mapping.get(value.lower(), SelValMode.NONE)

    return SelValMode.NONE


# =============================================================================
# CLF Parser (text to function list)
# =============================================================================

def parse_clf_code(clf_code: str) -> List[Dict[str, Any]]:
    """
    Parse CLF code text into a list of function calls with parameters.

    Args:
        clf_code: CLF code in text format

    Returns:
        List of function dicts with 'name' and 'parameters'
    """
    functions = []

    # Clean up the code
    code = clf_code.strip()

    # Remove CLF wrapper if present
    clf_match = re.match(r'CLF\s+\w+\s*\(\s*\)\s*\{(.*)\}', code, re.DOTALL)
    if clf_match:
        code = clf_match.group(1).strip()

    # Split into statements (by semicolon, but handle nested braces)
    statements = _split_statements(code)

    for stmt in statements:
        stmt = stmt.strip()
        if not stmt:
            continue

        func = _parse_function_call(stmt)
        if func:
            functions.append(func)

    return functions


def _split_statements(code: str) -> List[str]:
    """Split code into statements, handling nested braces."""
    statements = []
    current = ""
    brace_count = 0

    i = 0
    while i < len(code):
        char = code[i]

        if char == '{':
            # Opening brace is its own statement
            if current.strip():
                statements.append(current.strip())
            statements.append('{')
            current = ""
            brace_count += 1
        elif char == '}':
            # Closing brace is its own statement
            if current.strip():
                statements.append(current.strip())
            statements.append('}')
            current = ""
            brace_count = max(0, brace_count - 1)
        elif char == ';' and brace_count == 0:
            # End of statement
            if current.strip():
                statements.append(current.strip())
            current = ""
        else:
            current += char

        i += 1

    if current.strip():
        statements.append(current.strip())

    return statements


def _parse_function_call(stmt: str) -> Optional[Dict[str, Any]]:
    """Parse a single function call statement."""
    stmt = stmt.strip()

    # Handle braces
    if stmt == '{' or stmt == '}':
        return {'name': stmt, 'parameters': []}

    # Handle simple keywords (like 'break', 'else')
    if re.match(r'^\w+$', stmt):
        return {'name': stmt, 'parameters': []}

    # Handle function calls: funcname(params)
    match = re.match(r'(\w+)\s*\((.*)\)\s*;?$', stmt, re.DOTALL)
    if not match:
        return None

    func_name = match.group(1)
    params_str = match.group(2).strip()

    parameters = []
    if params_str:
        # Split parameters by comma (handling nested parentheses)
        param_parts = _split_parameters(params_str)

        for param in param_parts:
            param = param.strip()
            if ':' in param:
                # Named parameter (Name: "Value")
                colon_idx = param.index(':')
                name = param[:colon_idx].strip()
                value = param[colon_idx + 1:].strip()

                # Remove quotes
                if value.startswith('"') and value.endswith('"'):
                    value = value[1:-1]

                parameters.append({
                    'name': name,
                    'value': value,
                    'dynamic': False,
                })
            else:
                # Positional parameter
                value = param
                if value.startswith('"') and value.endswith('"'):
                    value = value[1:-1]

                parameters.append({
                    'name': f'Param{len(parameters) + 1}',
                    'value': value,
                    'dynamic': False,
                })

    return {'name': func_name, 'parameters': parameters}


def _split_parameters(params_str: str) -> List[str]:
    """Split parameters by comma, respecting parentheses and quotes."""
    parameters = []
    current = ""
    paren_count = 0
    in_string = False
    escape_next = False

    for char in params_str:
        if escape_next:
            current += char
            escape_next = False
            continue

        if char == '\\':
            current += char
            escape_next = True
            continue

        if char == '"' and not escape_next:
            in_string = not in_string
            current += char
            continue

        if not in_string:
            if char == '(':
                paren_count += 1
            elif char == ')':
                paren_count -= 1
            elif char == ',' and paren_count == 0:
                if current.strip():
                    parameters.append(current.strip())
                current = ""
                continue

        current += char

    if current.strip():
        parameters.append(current.strip())

    return parameters


# =============================================================================
# High-Level Generators
# =============================================================================

def generate_cdo_subclass_xml(
    db_path: str,
    name: str,
    parent_cdo: str,
    description: Optional[str] = None,
    storage_category: Optional[str] = None,
    output_path: Optional[str] = None,
    create_new_table: Optional[bool] = None,
    is_abstract: bool = False,
) -> Dict[str, Any]:
    """
    Generate XML for creating a new CDO by subclassing an existing CDO.

    This is the main tool for creating new CDOs. It automatically detects
    what related CDOs (Maint, Changes, Base) and tables need to be created
    based on the parent CDO's structure.

    To add fields to the CDO, use generate_add_fields_xml after creating the CDO.

    This enhanced version matches Designer's behavior:
    - Uses parent's DefaultDBTable instead of creating new tables
    - Creates CDOFieldDefinitions for Object fields referencing family members
    - Uses proper CDOUsageMask names from CDOUsage table
    - Uses CSIField and CSICDOName label categories

    Table Creation Behavior:
    - If parent has NO table (abstract): Always creates new table
    - If parent has table + Container/ShopFloorData flag: Must share parent table
    - If parent has table + no blocking flags: User choice (default: share parent table)

    Args:
        db_path: Path to InSiteSemi.sqlite database
        name: Name for the new CDO (e.g., "TI_MyObject")
        parent_cdo: Parent CDO to subclass (e.g., "NamedDataObject")
        description: Optional description for the CDO
        storage_category: Optional override for storage category
        output_path: Optional output file path (defaults to temp folder)
        create_new_table: Optional flag to create new table instead of sharing parent's table.
                          - None (default): Share parent's table if parent has one
                          - True: Create new table (only if allowed by CDO flags)
                          - False: Share parent's table
        is_abstract: Whether the new CDO should be abstract (default: False).
                     Abstract CDOs cannot be instantiated directly and serve as base classes.

    Returns:
        Dictionary with:
            - file_path: Path to generated XML file
            - summary: Dictionary with cdos_created, tables_created, tables_used, table_mode, labels_created
    """
    with CDOStructureQuery(db_path) as query:
        # Check if CDO already exists
        if query.cdo_exists(name):
            raise ValueError(f"CDO already exists: {name}")

        # Get parent CDO structure
        parent = query.get_cdo_by_name(parent_cdo)
        if not parent:
            raise ValueError(f"Parent CDO not found: {parent_cdo}")

        # Determine what CDOs need to be created
        related = query.determine_related_cdos(parent_cdo, name)

        # Build the parent CDO's family (for finding fields needing retype)
        parent_family = query.build_cdo_family(parent_cdo)
        parent_family_ids = list(parent_family.values())

        # Build extended family mapping that includes ALL ancestor CDOs
        # This is needed because inherited list fields like 'Revisions' reference
        # ancestor CDOs (RevisionedObject, BaseObject) not just the immediate parent
        new_family = query.build_extended_family_mapping(
            parent_cdo=parent_cdo,
            new_cdo=name,
            parent_base_cdo=related.base_cdo['parent'] if related.base_cdo else None,
            new_base_cdo=related.base_cdo['name'] if related.base_cdo else None,
            parent_maint_cdo=related.maint_cdo['parent'] if related.maint_cdo else None,
            new_maint_cdo=related.maint_cdo['name'] if related.maint_cdo else None,
            parent_changes_cdo=related.changes_cdo['parent'] if related.changes_cdo else None,
            new_changes_cdo=related.changes_cdo['name'] if related.changes_cdo else None,
        )

        # === Determine Storage Category First ===
        # User can override storage category (especially important for Subentity)
        if storage_category:
            final_storage_category = storage_category
            final_storage_category_id = STORAGE_CATEGORY_IDS.get(storage_category, 0)
        else:
            final_storage_category_id = parent.storage_category_id
            final_storage_category = STORAGE_CATEGORY_NAMES.get(final_storage_category_id, 'Modeling')

        # === Determine Table Creation Behavior ===
        # We need to know this before building field definitions, because when creating
        # new tables, we need to export ALL inherited fields, not just retype fields
        should_create_tables = False
        table_mode = 'none'
        tables_used = []

        if parent.default_table_id == 0:
            # Parent has no table (abstract CDO like Subentity, ServiceData, etc.)
            # Table creation depends on the chosen storage category
            if needs_table(final_storage_category_id):
                should_create_tables = True
                table_mode = 'created_new'
            else:
                should_create_tables = False
                table_mode = 'none'
        else:
            # Parent has a table - use existing logic
            table_options = query.get_table_creation_options(parent_cdo)

            if table_options.get('must_create_table'):
                should_create_tables = True
                table_mode = 'created_new'
            elif table_options.get('must_share_table'):
                if create_new_table is True:
                    blocking_flags = ', '.join(table_options.get('blocking_flags', []))
                    raise ValueError(
                        f"Cannot create new table for '{name}': Parent CDO '{parent_cdo}' has "
                        f"blocking flags ({blocking_flags}). CDOs with Container or ShopFloorData "
                        f"flags must share the parent's table."
                    )
                should_create_tables = False
                table_mode = 'shared_parent'
                if table_options.get('parent_table_name'):
                    tables_used.append(table_options['parent_table_name'])
            elif table_options.get('can_choose'):
                if create_new_table is True:
                    should_create_tables = True
                    table_mode = 'created_new'
                else:
                    should_create_tables = False
                    table_mode = 'shared_parent'
                    if table_options.get('parent_table_name'):
                        tables_used.append(table_options['parent_table_name'])

        # Build CDO definitions
        cdo_definitions = []
        csi_cdo_name_labels = []
        csi_field_labels = []
        junction_tables = []  # Junction tables for persistent list fields

        # === Main Data CDO (Revision CDO for RDO pattern) ===
        main_cdo_fields = []

        # When creating new tables, export ALL inherited fields with DBColumn pointing to new table
        # When sharing parent table, only export fields needing Object type re-typing
        if should_create_tables:
            # Export ALL inherited fields
            # Table name is truncated to 30 chars for SQL Server/Designer limit
            truncated_table_name = truncate_table_name(name)
            main_cdo_fields, main_junction_tables, main_field_labels = _create_all_field_definitions_for_new_table(
                query=query,
                new_cdo_name=name,
                parent_cdo_name=parent_cdo,
                new_table_name=truncated_table_name,
                new_family=new_family,
                parent_family_ids=parent_family_ids,
                base_cdo_name=related.base_cdo['name'] if related.base_cdo else None,
                category=final_storage_category,
            )
            junction_tables.extend(main_junction_tables)
            # Add CSIField labels (we'll handle name field label separately)
            for label_info in main_field_labels:
                csi_field_labels.append(build_csi_field_label(
                    label_info['cdo_name'],
                    label_info['field_name'],
                    label_info['label_text'],
                ))
        else:
            # Only export fields needing Object type re-typing
            # - Data CDOs: no Object fields (returns empty), only Name field needs label update
            # - Revision CDOs (RDO pattern): Base field needs retyping
            main_cdo_type = 'revision' if related.base_cdo else 'data'
            parent_retype_fields = query.get_fields_needing_retype(parent_cdo, parent_family_ids, new_family, cdo_type=main_cdo_type)
            for field_info in parent_retype_fields:
                # Map the old object type to the new object type
                old_type = field_info.get('ObjectTypeCDOName')
                new_type = new_family.get(old_type, old_type)

                # Determine list field CDO references (now embedded in query result)
                new_list_fk_cdo = None
                new_list_key_cdo = None
                new_order_by_cdo = None

                if field_info.get('IsListType'):
                    # Map list field CDO references to new family
                    old_fk_cdo = field_info.get('FKCDOName')
                    new_list_fk_cdo = new_family.get(old_fk_cdo, old_fk_cdo) if old_fk_cdo else None

                    old_key_cdo = field_info.get('KeyCDOName')
                    new_list_key_cdo = new_family.get(old_key_cdo, old_key_cdo) if old_key_cdo else None

                    # OrderBy CDO is typically same as FK CDO for Revisions field
                    new_order_by_cdo = new_list_fk_cdo

                field_elem = build_cdo_field_retype_element(
                    field_info=field_info,
                    new_object_type=new_type,
                    new_list_foreign_key_cdo=new_list_fk_cdo,
                    new_list_key_cdo=new_list_key_cdo,
                    new_order_by_cdo=new_order_by_cdo,
                )
                main_cdo_fields.append(field_elem)

            # Get Name field for label update (CDOFieldUsageId = 1) - only when NOT creating tables
            # (when creating tables, all fields including Name are already in main_cdo_fields)
            name_field_info = query.get_name_field_info(parent_cdo)
            if name_field_info:
                # Create Name field with new label
                new_label_text = _format_display_name(name) + ' Name'
                name_field_elem = build_name_field_element(
                    field_info=name_field_info,
                    new_label_text=new_label_text,
                )
                main_cdo_fields.append(name_field_elem)

                # Add CSIField label for Name field
                csi_field_labels.append(build_csi_field_label(name, 'Name', new_label_text))

        # Get CDOUsageMask name from database
        usage_mask_name = query.get_cdo_usage_mask_name(parent.cdo_usage_mask)

        # Determine revision CDO link (for Base/Revision CDO pattern)
        revision_cdo_link = None
        if related.base_cdo:
            revision_cdo_link = related.base_cdo['name']

        # Determine default DB table:
        # - If creating new table, use the new CDO name as table name
        # - If sharing parent table, use parent's table name
        # - If no table needed, leave empty
        if should_create_tables:
            default_db_table = name  # New table name = CDO name
        elif table_mode == 'shared_parent' and parent.default_table_name:
            default_db_table = parent.default_table_name
        else:
            default_db_table = None  # No table

        # Build main CDO definition
        main_cdo = build_cdo_definition_element(
            name=name,
            parent_cdo=parent_cdo,
            description=description or name,
            usage_mask_name=usage_mask_name,
            storage_category=final_storage_category,
            maintenance_cdo=f"{name}Maint" if related.maint_cdo else None,
            revision_cdo=revision_cdo_link,
            default_db_table=default_db_table,
            display_name_label=_format_display_name(name),
            sel_val_query='SelectionValuesEx_RDO' if parent.revision_type_id != 0 else None,
            security_type=parent.security_type_name,
            is_abstract=is_abstract,
            is_ws_exposed_std=parent.is_ws_exposed_std,
            fields=main_cdo_fields if main_cdo_fields else None,
        )
        cdo_definitions.append(main_cdo)
        csi_cdo_name_labels.append(build_csi_cdo_name_label(name, _format_display_name(name)))

        # === Base CDO (for RDO pattern - when parent is Revisioned) ===
        if related.base_cdo:
            base_parent = query.get_cdo_by_name(related.base_cdo['parent'])
            base_cdo_fields = []

            # When creating new tables, export ALL inherited fields
            # When sharing parent table, only export fields needing Object type re-typing
            if should_create_tables:
                # Base table name truncated to 30 chars for SQL Server/Designer limit
                base_table_name = truncate_table_name(related.base_cdo['name'])
                base_cdo_fields, base_junction_tables, base_field_labels = _create_all_field_definitions_for_new_table(
                    query=query,
                    new_cdo_name=related.base_cdo['name'],
                    parent_cdo_name=related.base_cdo['parent'],
                    new_table_name=base_table_name,
                    new_family=new_family,
                    parent_family_ids=parent_family_ids,
                    base_cdo_name=None,  # Base CDO doesn't have its own base
                    category=final_storage_category,
                    create_name_label=False,  # Only main CDO gets Name label, not Base CDO
                )
                junction_tables.extend(base_junction_tables)
                for label_info in base_field_labels:
                    csi_field_labels.append(build_csi_field_label(
                        label_info['cdo_name'],
                        label_info['field_name'],
                        label_info['label_text'],
                    ))
            else:
                # Only export fields needing retype for Base CDO (Revisions, RevOfRcd)
                base_retype_fields = query.get_fields_needing_retype(related.base_cdo['parent'], parent_family_ids, new_family, cdo_type='base')
                for field_info in base_retype_fields:
                    old_type = field_info.get('ObjectTypeCDOName')
                    new_type = new_family.get(old_type, old_type)

                    # Handle list field references for Base CDO (embedded in query result)
                    new_list_fk_cdo = None
                    new_list_key_cdo = None
                    new_order_by_cdo = None

                    if field_info.get('IsListType'):
                        old_fk_cdo = field_info.get('FKCDOName')
                        new_list_fk_cdo = new_family.get(old_fk_cdo, old_fk_cdo) if old_fk_cdo else None
                        old_key_cdo = field_info.get('KeyCDOName')
                        new_list_key_cdo = new_family.get(old_key_cdo, old_key_cdo) if old_key_cdo else None
                        # OrderBy CDO is typically same as FK CDO
                        new_order_by_cdo = new_list_fk_cdo

                    field_elem = build_cdo_field_retype_element(
                        field_info=field_info,
                        new_object_type=new_type,
                        new_list_foreign_key_cdo=new_list_fk_cdo,
                        new_list_key_cdo=new_list_key_cdo,
                        new_order_by_cdo=new_order_by_cdo,
                    )
                    base_cdo_fields.append(field_elem)

            base_usage_mask_name = query.get_cdo_usage_mask_name(base_parent.cdo_usage_mask) if base_parent else None

            base_cdo = build_cdo_definition_element(
                name=related.base_cdo['name'],
                parent_cdo=related.base_cdo['parent'],
                description=description or name,
                usage_mask_name=base_usage_mask_name,
                storage_category=STORAGE_CATEGORY_NAMES.get(related.base_cdo.get('storage_category_id'), 'Modeling'),
                maintenance_cdo=f"{name}Maint" if related.maint_cdo else None,
                revision_cdo=name,  # Link to revision CDO
                default_db_table=base_parent.default_table_name if base_parent else None,
                display_name_label=_format_display_name(related.base_cdo['name']),
                fields=base_cdo_fields if base_cdo_fields else None,
            )
            cdo_definitions.insert(0, base_cdo)  # Base CDO should come first
            csi_cdo_name_labels.append(build_csi_cdo_name_label(
                related.base_cdo['name'],
                _format_display_name(related.base_cdo['name'])
            ))

        # === Maint CDO ===
        if related.maint_cdo:
            maint_parent = query.get_cdo_by_name(related.maint_cdo['parent'])
            maint_cdo_fields = []

            # Get fields needing retype from parent Maint CDO (ObjectChanges, ObjectListInquiry, ObjectToChange, BaseToChange)
            maint_retype_fields = query.get_fields_needing_retype(related.maint_cdo['parent'], parent_family_ids, new_family, cdo_type='maint')
            for field_info in maint_retype_fields:
                old_type = field_info.get('ObjectTypeCDOName')
                new_type = new_family.get(old_type, old_type)

                new_list_fk_cdo = None
                new_list_key_cdo = None
                new_order_by_cdo = None

                if field_info.get('IsListType'):
                    old_fk_cdo = field_info.get('FKCDOName')
                    new_list_fk_cdo = new_family.get(old_fk_cdo, old_fk_cdo) if old_fk_cdo else None
                    old_key_cdo = field_info.get('KeyCDOName')
                    new_list_key_cdo = new_family.get(old_key_cdo, old_key_cdo) if old_key_cdo else None
                    # OrderBy CDO is typically same as FK CDO
                    new_order_by_cdo = new_list_fk_cdo

                field_elem = build_cdo_field_retype_element(
                    field_info=field_info,
                    new_object_type=new_type,
                    new_list_foreign_key_cdo=new_list_fk_cdo,
                    new_list_key_cdo=new_list_key_cdo,
                    new_order_by_cdo=new_order_by_cdo,
                )
                maint_cdo_fields.append(field_elem)

            maint_usage_mask_name = query.get_cdo_usage_mask_name(maint_parent.cdo_usage_mask) if maint_parent else None

            maint_cdo = build_cdo_definition_element(
                name=related.maint_cdo['name'],
                parent_cdo=related.maint_cdo['parent'],
                description=description or name,
                usage_mask_name=maint_usage_mask_name,
                storage_category='None',  # Maint CDOs have no storage
                maintenance_cdo=name,  # Bidirectional link back to data CDO
                ui_details=parent_cdo.replace('Maint', '') if 'Maint' in parent_cdo else None,
                security_type='ModelingService' if final_storage_category == 'Modeling' else None,
                is_exposed_to_client_ui=True,
                is_ws_exposed_std=True,
                display_name_label=_format_display_name(related.maint_cdo['name']),
                fields=maint_cdo_fields if maint_cdo_fields else None,
            )
            cdo_definitions.append(maint_cdo)
            csi_cdo_name_labels.append(build_csi_cdo_name_label(
                related.maint_cdo['name'],
                _format_display_name(related.maint_cdo['name'])
            ))

        # === Changes CDO ===
        if related.changes_cdo:
            changes_parent = query.get_cdo_by_name(related.changes_cdo['parent'])
            changes_cdo_fields = []

            # Get fields needing retype from parent Changes CDO (ObjectToChange, Base)
            changes_retype_fields = query.get_fields_needing_retype(related.changes_cdo['parent'], parent_family_ids, new_family, cdo_type='changes')
            for field_info in changes_retype_fields:
                old_type = field_info.get('ObjectTypeCDOName')
                new_type = new_family.get(old_type, old_type)

                field_elem = build_cdo_field_retype_element(
                    field_info=field_info,
                    new_object_type=new_type,
                )
                changes_cdo_fields.append(field_elem)

            # Get Name field for Changes CDO
            changes_name_field = query.get_name_field_info(related.changes_cdo['parent'])
            if changes_name_field:
                new_label_text = _format_display_name(name) + ' Name'
                changes_name_elem = build_name_field_element(
                    field_info=changes_name_field,
                    new_label_text=new_label_text,
                )
                changes_cdo_fields.append(changes_name_elem)

            changes_usage_mask_name = query.get_cdo_usage_mask_name(changes_parent.cdo_usage_mask) if changes_parent else None

            changes_cdo = build_cdo_definition_element(
                name=related.changes_cdo['name'],
                parent_cdo=related.changes_cdo['parent'],
                description=description or name,
                usage_mask_name=changes_usage_mask_name,
                storage_category='None',  # Changes CDOs have no storage
                visibility='Advanced',
                display_name_label=_format_display_name(related.changes_cdo['name']),
                fields=changes_cdo_fields if changes_cdo_fields else None,
            )
            cdo_definitions.append(changes_cdo)
            csi_cdo_name_labels.append(build_csi_cdo_name_label(
                related.changes_cdo['name'],
                _format_display_name(related.changes_cdo['name'])
            ))

        # Build label categories (Designer format)
        label_categories = []

        # CSIField labels (for field labels like Name)
        if csi_field_labels:
            csi_field_cat = build_label_definition_category(
                category_name='CSIField',
                labels=csi_field_labels,
            )
            label_categories.append(csi_field_cat)

        # CSICDOName labels (for CDO display names)
        if csi_cdo_name_labels:
            csi_cdo_name_cat = build_label_definition_category(
                category_name='CSICDOName',
                labels=csi_cdo_name_labels,
            )
            label_categories.append(csi_cdo_name_cat)

        # === Table Creation Logic ===
        # Note: should_create_tables, table_mode, and tables_used were determined earlier
        db_table_definitions = []
        tables_created = []

        # Add junction tables (for persistent list fields) collected during field building
        for jt in junction_tables:
            db_table_definitions.append(jt)

        # Create main instance tables if needed
        if should_create_tables:
            # Create tables for Data CDO and Base CDO (if RDO pattern)
            tables_created = _create_tables_for_cdo(
                query=query,
                name=name,
                parent_cdo=parent_cdo,
                related=related,
                new_family=new_family,
                parent_family_ids=parent_family_ids,
                cdo_definitions=cdo_definitions,
                csi_field_labels=csi_field_labels,
                final_storage_category=final_storage_category,
            )

            # Build table definition elements
            for table_info in tables_created:
                table_elem = build_db_table_definition_element(
                    name=table_info['name'],
                    table_type_name='InstanceTable',
                    category_name=table_info.get('category', 'Modeling'),
                    description=table_info.get('description', table_info['name']),
                    propagate=True,
                    columns=table_info.get('column_elements', []),
                    indexes=table_info.get('index_elements', []),
                )
                db_table_definitions.append(table_elem)

        # Build complete document
        document = build_xml_document(
            cdo_definitions=cdo_definitions,
            db_table_definitions=db_table_definitions if db_table_definitions else None,
            label_categories=label_categories if label_categories else None,
        )

        # Format XML
        xml_content = format_xml(document)

        # Determine output path
        if not output_path:
            output_path = os.path.join(tempfile.gettempdir(), f"{name}_import.xml")

        # Write file in binary mode to prevent Windows from converting \n to \r\n
        # (database descriptions already contain \r\n, text mode would create \r\r\n)
        Path(output_path).parent.mkdir(parents=True, exist_ok=True)
        with open(output_path, 'wb') as f:
            f.write(xml_content.encode('utf-8'))

        # Build summary
        summary = {
            'cdos_created': [name],
            'tables_created': [t['name'] for t in tables_created],
            'tables_used': tables_used,  # Parent tables being shared
            'table_mode': table_mode,  # 'created_new', 'shared_parent', or 'none'
            'labels_created': {
                'CSIField': [l['name'] for l in csi_field_labels],
                'CSICDOName': [l['name'] for l in csi_cdo_name_labels],
            },
            'fields_retyped': [],
        }

        if related.base_cdo:
            summary['cdos_created'].insert(0, related.base_cdo['name'])
        if related.maint_cdo:
            summary['cdos_created'].append(related.maint_cdo['name'])
        if related.changes_cdo:
            summary['cdos_created'].append(related.changes_cdo['name'])

        return {
            'file_path': output_path,
            'summary': summary,
        }


def _create_tables_for_cdo(
    query: 'CDOStructureQuery',
    name: str,
    parent_cdo: str,
    related: 'RelatedCDOs',
    new_family: Dict[str, str],
    parent_family_ids: List[int],
    cdo_definitions: List,
    csi_field_labels: List,
    final_storage_category: str,
) -> List[Dict[str, Any]]:
    """
    Create table definitions when subclassing an abstract CDO.

    Returns list of table info dicts with column and index elements.
    """
    tables = []

    # For RDO pattern: Create Base table and Revision (Data) table
    if related.base_cdo:
        # Create Base table
        base_table = _create_table_for_cdo(
            query=query,
            new_cdo_name=related.base_cdo['name'],
            parent_cdo_name=related.base_cdo['parent'],
            new_family=new_family,
            parent_family_ids=parent_family_ids,
            is_base=True,
            category=final_storage_category,
        )
        if base_table:
            tables.append(base_table)

            # Update Base CDO definition to use new table
            _update_cdo_with_table(
                cdo_definitions=cdo_definitions,
                cdo_name=related.base_cdo['name'],
                table_name=base_table['name'],
            )

        # Create Revision (Data) table
        data_table = _create_table_for_cdo(
            query=query,
            new_cdo_name=name,
            parent_cdo_name=parent_cdo,
            new_family=new_family,
            parent_family_ids=parent_family_ids,
            is_base=False,
            base_cdo_name=related.base_cdo['name'] if related.base_cdo else None,
            category=final_storage_category,
        )
        if data_table:
            tables.append(data_table)

            # Update Data CDO definition to use new table
            _update_cdo_with_table(
                cdo_definitions=cdo_definitions,
                cdo_name=name,
                table_name=data_table['name'],
            )
    else:
        # Non-RDO pattern: Just create Data table
        data_table = _create_table_for_cdo(
            query=query,
            new_cdo_name=name,
            parent_cdo_name=parent_cdo,
            new_family=new_family,
            parent_family_ids=parent_family_ids,
            is_base=False,
            category=final_storage_category,
        )
        if data_table:
            tables.append(data_table)

            # Update Data CDO definition to use new table
            _update_cdo_with_table(
                cdo_definitions=cdo_definitions,
                cdo_name=name,
                table_name=data_table['name'],
            )

    return tables


def _is_service_history_summary_child(query: 'CDOStructureQuery', parent_cdo_name: str) -> bool:
    """
    Check if a CDO is ServiceHistorySummary or inherits from it.

    ServiceHistorySummary CDOs have a special Parent field that references HistoryMainline,
    and their tables use 'HistoryMainlineId' column instead of 'ParentId'.

    Args:
        query: CDOStructureQuery instance
        parent_cdo_name: Parent CDO name to check

    Returns:
        True if the CDO is or inherits from ServiceHistorySummary
    """
    # Walk up the parent chain to check for ServiceHistorySummary
    current_name = parent_cdo_name
    visited = set()  # Prevent infinite loops

    while current_name and current_name not in visited:
        if current_name == 'ServiceHistorySummary':
            return True

        visited.add(current_name)
        cdo_info = query.get_cdo_by_name(current_name)
        if not cdo_info or not cdo_info.parent_cdo_name:
            break
        current_name = cdo_info.parent_cdo_name

    return False


def _create_table_for_cdo(
    query: 'CDOStructureQuery',
    new_cdo_name: str,
    parent_cdo_name: str,
    new_family: Dict[str, str],
    parent_family_ids: List[int],
    is_base: bool = False,
    base_cdo_name: Optional[str] = None,
    category: str = 'Modeling',
) -> Optional[Dict[str, Any]]:
    """
    Create a table definition for a CDO.

    Returns table info dict with column and index elements.
    """
    # Truncate table name to 30 characters (SQL Server/Designer limit)
    table_name = truncate_table_name(new_cdo_name)

    # Get all inherited fields for this CDO
    all_fields = query.get_all_inherited_fields_for_table(
        cdo_name=parent_cdo_name,
        family_cdo_ids=parent_family_ids,
        new_family_mapping=new_family,
    )

    if not all_fields:
        return None

    # Build columns
    columns = []
    column_sequence = 1
    created_columns = set()  # Track columns we've created to avoid duplicates

    # Standard field usages that ALWAYS need columns (even if parent marked non-persistent due to abstract-ness)
    # CDOFieldUsageName values: InstanceID, Name, BaseId, RORId, ChangeCount, etc.
    # NOTE: For RDO Revision CDOs (is_base=False with base_cdo_name set), Name is non-persistent
    # because the name is stored only in the Base table, not the Revision table.
    # For NamedDataObject (has NAMED bit), Name IS persistent.
    # For Subentity/HistoryDetails (no NAMED bit), there is no Name field - they use Parent instead.
    standard_persistent_usages = {'InstanceID', 'BaseId', 'RORId', 'ChangeCount', 'CDOType'}

    # Check if parent CDO has the NAMED bit to determine if Name column should be created
    parent_info = query.get_cdo_by_name(parent_cdo_name)
    parent_has_named_bit = parent_info and (parent_info.cdo_usage_mask & CDOUsageMask.NAMED)

    if is_base or (base_cdo_name is None and parent_has_named_bit):
        # Base CDO or NamedDataObject pattern needs Name column
        standard_persistent_usages.add('Name')

    for field_info in all_fields:
        field_name = field_info.get('FieldName')
        is_non_persistent = field_info.get('IsNonpersistent', False)
        is_list_type = field_info.get('IsListType', False)
        cdo_field_usage_name = field_info.get('CDOFieldUsageName', '')

        # Skip list fields (no DB column for lists)
        if is_list_type:
            continue

        # Standard fields should always get columns (even if abstract parent marked non-persistent)
        # Other fields: Skip if non-persistent
        if is_non_persistent and cdo_field_usage_name not in standard_persistent_usages:
            continue

        # Determine column name
        col_name = get_db_column_name_for_field(
            field_name=field_name,
            field_info=field_info,
            new_cdo_name=new_cdo_name,
            new_base_cdo_name=base_cdo_name,
        )

        # Skip if we already created this column (deduplication)
        if col_name in created_columns:
            continue
        created_columns.add(col_name)

        # Get SQL type info
        sql_type_name, precision, scale, column_usage_name = get_sql_type_for_field(field_info)

        # Check if this is a primary key (InstanceID field)
        cdo_field_usage = field_info.get('CDOFieldUsageName', '')
        pk_sequence = 1 if cdo_field_usage == 'InstanceID' else 0

        # For Object fields (references), use Fixed Length String for the ID
        cpp_type_id = field_info.get('CPPDataTypeID', 0)
        if cpp_type_id == 5:  # Object type
            sql_type_name = 'Fixed Length String'
            precision = 0
            scale = 0
            column_usage_name = 'InstanceIdRef'

        col_elem = build_db_column_definition_element(
            name=col_name,
            sequence=column_sequence,
            description=field_info.get('FieldDescription') or col_name,
            sql_type_name=sql_type_name,
            primary_key_sequence=pk_sequence,
            allow_system_to_update=True,
            allow_system_to_delete=True,
            column_usage_name=column_usage_name if cdo_field_usage == 'InstanceID' else '',
            precision=precision,
            scale=scale,
        )
        columns.append(col_elem)
        column_sequence += 1

    # Build indexes
    indexes = []

    if is_base:
        # Base table: Index on Name column (unique)
        name_col = truncate_column_name(new_cdo_name, 'Name')
        index_elem = build_db_index_def_element(
            name=f"{table_name}1",
            table_name=table_name,
            description=f"{table_name} unique index",
            is_unique=True,
            columns=[{
                'name': name_col,
                'sequence': 1,
                'sort_order': 'Ascending',
            }],
        )
        indexes.append(index_elem)
    else:
        # Revision table: Index on BaseId + Revision (unique)
        if base_cdo_name:
            base_id_col = truncate_column_name(base_cdo_name, 'Id')
            index_elem = build_db_index_def_element(
                name=f"{table_name}1",
                table_name=table_name,
                description=f"{table_name} unique index",
                is_unique=True,
                columns=[
                    {
                        'name': base_id_col,
                        'sequence': 1,
                        'sort_order': 'Ascending',
                    },
                    {
                        'name': 'Revision',
                        'sequence': 2,
                        'sort_order': 'Ascending',
                    },
                ],
            )
            indexes.append(index_elem)
        else:
            # Determine index strategy based on parent CDO type
            # parent_info and parent_has_named_bit are already computed above
            if parent_has_named_bit:
                # NamedDataObject pattern: Unique index on Name column
                name_col = truncate_column_name(new_cdo_name, 'Name')
                index_elem = build_db_index_def_element(
                    name=f"{table_name}1",
                    table_name=table_name,
                    description=f"{table_name} by name",
                    is_unique=True,
                    columns=[{
                        'name': name_col,
                        'sequence': 1,
                        'sort_order': 'Ascending',
                    }],
                )
                indexes.append(index_elem)
            elif parent_info and (parent_info.cdo_usage_mask & CDOUsageMask.SUB_ENTITY):
                # Subentity/HistoryDetails pattern: Non-unique index on parent reference column
                # ServiceHistorySummary children use HistoryMainlineId (Parent references HistoryMainline)
                # Other Subentity CDOs use ParentId
                is_service_history_summary = _is_service_history_summary_child(query, parent_cdo_name)
                parent_col = 'HistoryMainlineId' if is_service_history_summary else 'ParentId'
                index_elem = build_db_index_def_element(
                    name=f"{table_name}1",
                    table_name=table_name,
                    description=f"{table_name} by parent",
                    is_unique=False,  # Non-unique for Subentity patterns
                    columns=[{
                        'name': parent_col,
                        'sequence': 1,
                        'sort_order': 'Ascending',
                    }],
                )
                indexes.append(index_elem)
            # else: No default index for other patterns (e.g., Service CDOs without tables)

    return {
        'name': table_name,
        'category': category,
        'description': new_cdo_name,
        'column_elements': columns,
        'index_elements': indexes,
    }


def _create_all_field_definitions_for_new_table(
    query: 'CDOStructureQuery',
    new_cdo_name: str,
    parent_cdo_name: str,
    new_table_name: str,
    new_family: Dict[str, str],
    parent_family_ids: List[int],
    base_cdo_name: Optional[str] = None,
    category: str = 'Modeling',
    create_name_label: bool = True,
) -> Tuple[List, List, List]:
    """
    Create CDOFieldDefinition elements for ALL inherited fields when creating new tables.

    When subclassing a CDO with create_new_table=True, Designer exports ALL inherited
    fields as CDOFieldDefinitions with DBColumn pointing to the new tables. This
    function replicates that behavior.

    Args:
        query: CDOStructureQuery instance
        new_cdo_name: New CDO name (e.g., 'TI_PN')
        parent_cdo_name: Parent CDO name (e.g., 'PN')
        new_table_name: New table name for DBColumn mapping
        new_family: Dict mapping parent family CDO names to new CDO names
        parent_family_ids: List of parent family CDO IDs
        base_cdo_name: Base CDO name for RDO pattern (for BaseId column naming)
        category: Storage category name
        create_name_label: Whether to create CSIField label for Name field (default True).
                          Set to False for Base CDOs since Designer only creates
                          Name label for the main Revision CDO.

    Returns:
        Tuple of:
            - List of CDOFieldDefinition elements
            - List of junction table definition elements
            - List of CSIField label dicts
    """
    # Get ALL inherited fields
    all_fields = query.get_all_inherited_fields_for_table(
        cdo_name=parent_cdo_name,
        family_cdo_ids=parent_family_ids,
        new_family_mapping=new_family,
    )

    if not all_fields:
        return [], [], []

    field_elements = []
    junction_tables = []
    csi_field_labels = []
    processed_fields = set()

    for field_info in all_fields:
        field_name = field_info.get('FieldName')
        if field_name in processed_fields:
            continue
        processed_fields.add(field_name)

        is_non_persistent = field_info.get('IsNonpersistent', False)
        is_list_type = field_info.get('IsListType', False)

        # Check if this field needs Object type re-typing (needed for skip decision)
        needs_retype = field_info.get('NeedsRetype', False)

        # Also check list fields - they may need FieldDef type mapping
        if not needs_retype and is_list_type:
            old_obj_type = field_info.get('ObjectTypeCDOName')
            if old_obj_type and old_obj_type in new_family:
                needs_retype = True

        # Skip non-persistent inherited fields unless:
        # 1. They need Object type re-typing for the new family
        # 2. They have IsTypeUnique = 1 (type-level uniqueness constraint must be defined)
        #    Example: Name field on Revision CDOs is non-persistent but has IsTypeUnique=1
        is_type_unique = field_info.get('IsTypeUnique', False)
        if is_non_persistent and not needs_retype and not is_type_unique:
            continue

        # Skip subentity-based list fields (ListFieldParent > 0) UNLESS they need retyping
        # These lists are populated via reverse lookup from subentities that have a
        # Parent field pointing to the owner. They don't need to be redefined for
        # subclasses because the subentity's Parent field will automatically find
        # all parents including subclasses.
        # EXCEPTION: If the list item type needs retyping (e.g., Revisions field where
        # PN → TI_PN), we must include it to update the FieldDef reference.
        list_field_parent = field_info.get('ListFieldParent', 0) or 0
        if is_list_type and list_field_parent > 0 and not needs_retype:
            continue

        # Determine if this field needs Object type re-typing
        new_object_type = None
        cdo_field_usage_name = field_info.get('CDOFieldUsageName', '')

        # Standard retyping logic - map parent family types to new family types
        # Note: The query (get_all_inherited_fields_for_table) now correctly returns
        # the CLOSEST ancestor's field definition, so we get the right types:
        # - InstanceID: 'RevisionBase' (stays same, not in family mapping)
        # - Revisions: Parent's Revision CDO (needs mapping to new Revision CDO)
        # - RevOfRcd: Parent's Revision CDO (needs mapping to new Revision CDO)
        if field_info.get('NeedsRetype'):
            new_object_type = field_info.get('NewObjectType')
        elif is_list_type:
            # List fields also need FieldDef type mapping (the list item type)
            old_obj_type = field_info.get('ObjectTypeCDOName')
            if old_obj_type and old_obj_type in new_family:
                new_object_type = new_family[old_obj_type]

        # Map list field CDO references to new family
        # Use ObjectTypeCDOName (the list item type) which is already in the family mapping
        # NOT FKCDOName/KeyCDOName which point to generic ancestors (BaseObject, RevisionedObject)
        new_list_fk_cdo = None
        new_list_key_cdo = None
        new_order_by_cdo = None

        if is_list_type:
            # Get the list item type from ObjectTypeCDOName (correct source!)
            list_item_type = field_info.get('ObjectTypeCDOName')
            # Note: cdo_field_usage_name already defined above

            if list_item_type and list_item_type in new_family:
                # ListForeignKeyCDOField = field on list ITEM (e.g., "Base" field on Data CDO)
                # CDOName should be the list item type mapped to new family
                new_list_fk_cdo = new_family[list_item_type]

                # ListKeyCDOField = field on PARENT (e.g., "InstanceID" field on Base CDO)
                # For RevisionList (Revisions field on Base CDO), the parent is the Base CDO
                if cdo_field_usage_name == 'RevisionList':
                    # Revisions list is on Base CDO, so ListKeyCDOField.CDOName = Base CDO
                    new_list_key_cdo = new_cdo_name  # This is the Base CDO we're creating
                else:
                    # For other list types, try to use the parent CDO from family mapping
                    # or fall back to the current CDO
                    new_list_key_cdo = new_cdo_name

                # OrderBy CDO - for Revisions it's the Data CDO (where "Revision" field lives)
                new_order_by_cdo = new_list_fk_cdo

        # Determine column name
        column_name = get_db_column_name_for_field(
            field_name=field_name,
            field_info=field_info,
            new_cdo_name=new_cdo_name,
            new_base_cdo_name=base_cdo_name,
        )

        # Handle junction tables for persistent list fields
        # Create junction tables (ListTables) when:
        # 1. Parent already has a ListTable, OR
        # 2. ServiceHistorySummary's HistoryDetails field (references ServiceHistoryDetail)
        junction_table_name = None
        junction_column_name = None
        parent_table_type = field_info.get('DBTableTypeName')  # 'ListTable' or 'InstanceTable'
        field_def_name = field_info.get('FieldDefName', '')

        # Check if this needs a ListTable
        needs_list_table = False
        if is_list_type and not is_non_persistent:
            if parent_table_type == 'ListTable':
                # Parent already has ListTable - inherit it
                needs_list_table = True
            elif field_name == 'HistoryDetails' and field_def_name == 'ServiceHistoryDetail':
                # ServiceHistorySummary's HistoryDetails field needs a ListTable
                needs_list_table = True

        if needs_list_table:
            # Create junction table with truncated name (30 char limit)
            full_junction_name = f"{new_cdo_name}{field_name}"
            junction_table_name = truncate_table_name(full_junction_name)
            junction_column_name = f"{field_name}Id"

            # Create junction table element
            junction_table = build_junction_table_element(
                cdo_name=new_cdo_name,
                field_name=field_name,
                field_description=field_info.get('FieldDescription') or field_name,
                category_name=category,
            )
            junction_tables.append(junction_table)

        # Build the complete field definition element
        field_elem = build_complete_cdo_field_element(
            field_info=field_info,
            new_table_name=new_table_name,
            new_column_name=column_name,
            new_object_type=new_object_type,
            new_list_fk_cdo=new_list_fk_cdo,
            new_list_key_cdo=new_list_key_cdo,
            new_order_by_cdo=new_order_by_cdo,
            junction_table_name=junction_table_name,
            junction_column_name=junction_column_name,
        )
        field_elements.append(field_elem)

        # Add CSIField label ONLY for Name field on main CDO (Designer behavior)
        # Inherited fields reuse parent's labels; only main CDO's Name field needs custom label
        # Base CDO doesn't get a Name label - only the main Revision CDO does
        if cdo_field_usage_name == 'Name' and create_name_label:
            # Create display-friendly label: "TI Electronic Procedure 7 Name"
            label_text = _format_display_name(new_cdo_name) + ' Name'
            csi_field_labels.append({
                'cdo_name': new_cdo_name,
                'field_name': field_name,
                'label_text': label_text,
            })

    return field_elements, junction_tables, csi_field_labels


def _update_cdo_with_table(
    cdo_definitions: List,
    cdo_name: str,
    table_name: str,
) -> None:
    """
    Update a CDO definition element to reference the new table.

    Finds the CDO definition in the list and updates its DefaultDBTable attribute.
    """
    from lxml.etree import Element, SubElement

    for cdo_def in cdo_definitions:
        if cdo_def.get('Name') == cdo_name:
            attrs = cdo_def.find('Attributes')
            if attrs is not None:
                # Find or create DefaultDBTable
                db_table_elem = attrs.find('DefaultDBTable')
                if db_table_elem is None:
                    db_table_elem = SubElement(attrs, 'DefaultDBTable')
                    db_table_name = SubElement(db_table_elem, 'Name')
                    db_table_name.text = table_name
                else:
                    db_table_name = db_table_elem.find('Name')
                    if db_table_name is not None:
                        db_table_name.text = table_name
                    else:
                        db_table_name = SubElement(db_table_elem, 'Name')
                        db_table_name.text = table_name
            break


def generate_field_xml(
    db_path: str,
    target_cdo: str,
    fields: List[Dict[str, Any]],
    output_path: Optional[str] = None,
) -> Dict[str, Any]:
    """
    Generate XML for adding fields to an existing CDO.

    Automatically detects if the CDO has a Changes CDO and adds fields there too.
    Also creates DB columns if the CDO has a table.

    Args:
        db_path: Path to InSiteSemi.sqlite database
        target_cdo: Name of the CDO to add fields to
        fields: List of field configurations
        output_path: Optional output file path

    Returns:
        Dictionary with file_path and summary
    """
    with CDOStructureQuery(db_path) as query:
        cdo = query.get_cdo_by_name(target_cdo)
        if not cdo:
            raise ValueError(f"CDO not found: {target_cdo}")

        cdo_definitions = []
        tables = []
        labels = []

        # Build field elements for main CDO
        main_fields = []
        changes_fields = []

        for field_config in fields:
            # Truncate field name if it exceeds the 32-character limit
            original_name = field_config.get('name', '')
            field_name = truncate_field_name(original_name)
            if len(original_name) > FIELD_NAME_MAX_LENGTH:
                logging.warning(f"Field name '{original_name}' truncated to '{field_name}' (max {FIELD_NAME_MAX_LENGTH} chars)")

            # For Object fields, the DB column name needs 'Id' suffix
            datatype = field_config.get('datatype', 'String')
            is_object = (datatype == 'Object')
            if cdo.needs_table:
                db_col_name = field_name + 'Id' if is_object else field_name
            else:
                db_col_name = None

            field_elem = build_cdo_field_element(
                name=field_name,
                datatype=datatype,
                description=field_config.get('description'),
                label_text=field_config.get('label_text'),
                db_column_name=db_col_name,
                db_table_name=cdo.default_table_name if cdo.needs_table else None,
                visibility=field_config.get('visibility', Visibility.BASIC),
                ownership=field_config.get('ownership', Ownership.NONE),
                serialization=field_config.get('serialization', Serialization.DEFAULT),
                required=field_config.get('required', Required.NOT_REQUIRED),
                allow_client_read=field_config.get('allow_client_read', True),
                allow_client_update=field_config.get('allow_client_update', True),
                expose_to_ui=field_config.get('expose_to_ui', True),
                object_type=field_config.get('object_type'),
                field_def_name=field_config.get('field_def_name'),
                # Additional field attributes
                is_list_type=field_config.get('is_list', False),
                current_value_expression=field_config.get('cve'),
                sel_val_mode=normalize_sel_val_mode(field_config.get('sel_val_mode')),
                sel_val_query_name=field_config.get('sel_val_query_name'),
                default_value=field_config.get('default_value'),
                default_value_expression=field_config.get('default_value_expression'),
            )
            main_fields.append(field_elem)

            # Add CSIField label with proper naming: {CDOName}_{FieldName}
            label_text = field_config.get('label_text', field_name)
            labels.append(build_csi_field_label(target_cdo, field_name, label_text))

            # If CDO has Maint/Changes, add field to Changes too
            if cdo.maintenance_type_id != 0:
                changes_cdo_name = query.get_changes_cdo_type(cdo.maintenance_cdo_name)
                if changes_cdo_name:
                    # Changes CDO field (typically no DB column)
                    changes_field = build_cdo_field_element(
                        name=field_name,
                        datatype=field_config.get('datatype', 'String'),
                        description=field_config.get('description'),
                        label_text=field_config.get('label_text'),
                        visibility=field_config.get('visibility', Visibility.BASIC),
                        ownership=field_config.get('ownership', Ownership.NONE),
                        serialization=field_config.get('serialization', Serialization.DEFAULT),
                        required=field_config.get('required', Required.NOT_REQUIRED),
                        allow_client_read=field_config.get('allow_client_read', True),
                        allow_client_update=field_config.get('allow_client_update', True),
                        expose_to_ui=field_config.get('expose_to_ui', True),
                        object_type=field_config.get('object_type'),
                        field_def_name=field_config.get('field_def_name'),
                        # Additional field attributes
                        is_list_type=field_config.get('is_list', False),
                        current_value_expression=field_config.get('cve'),
                        sel_val_mode=normalize_sel_val_mode(field_config.get('sel_val_mode')),
                        sel_val_query_name=field_config.get('sel_val_query_name'),
                        default_value=field_config.get('default_value'),
                        default_value_expression=field_config.get('default_value_expression'),
                    )
                    changes_fields.append(changes_field)

        # Main CDO definition (for import)
        main_cdo_def = build_cdo_definition_for_import(
            name=target_cdo,
            fields=main_fields,
        )
        cdo_definitions.append(main_cdo_def)

        # Changes CDO definition (if applicable)
        if changes_fields and cdo.maintenance_cdo_name:
            changes_cdo_name = f"{target_cdo}Changes"
            changes_cdo_def = build_cdo_definition_for_import(
                name=changes_cdo_name,
                fields=changes_fields,
            )
            cdo_definitions.append(changes_cdo_def)

        # Add DB columns if CDO has table
        if cdo.needs_table and cdo.default_table_name:
            columns = []
            for field_config in fields:
                # Truncate field name for DB column (same as field name limit)
                col_field_name = truncate_field_name(field_config.get('name', ''))
                datatype = field_config.get('datatype', 'String')
                cpp_type = CPP_DATA_TYPE_FROM_NAME.get(datatype, CPPDataType.STRING)

                # Object reference columns need special handling
                is_object_ref = (cpp_type == CPPDataType.OBJECT)
                if is_object_ref:
                    # Object columns: use Fixed Length String, add Id suffix
                    sql_type = SQLDataType.SQL_CHAR
                    col_field_name = col_field_name + 'Id'
                    precision = 0  # Default precision for Fixed Length String
                else:
                    sql_type = CPP_TO_SQL_TYPE.get(cpp_type, SQLDataType.SQL_VARCHAR)
                    # String fields need precision from field_def_name (e.g., String100 = 100)
                    precision = field_config.get('precision', 0)

                col = build_db_column_element(
                    name=col_field_name,
                    sql_type=sql_type,
                    precision=precision,
                    is_object_ref=is_object_ref,
                    description=field_config.get('description'),
                )
                columns.append(col)

            if columns:
                table = build_db_table_element(
                    name=cdo.default_table_name,
                    action=XMLAction.IMPORT,
                    columns=columns,
                )
                tables.append(table)

        # Build label category (CSIField format, matching Designer export)
        label_categories = []
        if labels:
            label_cat = build_label_definition_category(
                category_name='CSIField',
                labels=labels,
            )
            label_categories.append(label_cat)

        # Build document
        document = build_xml_document(
            cdo_definitions=cdo_definitions,
            db_table_definitions=tables if tables else None,
            label_categories=label_categories if label_categories else None,
        )

        # Format and write
        xml_content = format_xml(document)

        if not output_path:
            output_path = os.path.join(tempfile.gettempdir(), f"{target_cdo}_add_fields.xml")

        # Write file in binary mode to prevent Windows line ending conversion
        Path(output_path).parent.mkdir(parents=True, exist_ok=True)
        with open(output_path, 'wb') as f:
            f.write(xml_content.encode('utf-8'))

        return {
            'file_path': output_path,
            'summary': {
                'fields_added': [f.get('name') for f in fields],
                'target_cdo': target_cdo,
                'columns_added': [f.get('name') for f in fields] if cdo.needs_table else [],
                'labels_created': [l['name'] for l in labels],
            },
        }


def generate_method_xml(
    db_path: str,
    target_cdo: str,
    method_name: str,
    clf_code: str,
    event_type: str = 'UserDefinedCDOMethod',
    description: Optional[str] = None,
    output_path: Optional[str] = None,
    clf_name: Optional[str] = None,
    target_field: Optional[str] = None,
) -> Dict[str, Any]:
    """
    Generate XML for adding a method with CLF to a CDO or field.

    Args:
        db_path: Path to InSiteSemi.sqlite database
        target_cdo: Name of the CDO to add method to
        method_name: Name for the method (used as Event Name for field-level methods)
        clf_code: CLF code in text format
        event_type: Event type. For CDO-level: UserDefinedCDOMethod, AfterInitialize, etc.
                   For field-level: OnGetValue, SelectValuesEx, AfterUpdate, Validate, etc.
        description: Optional method description
        output_path: Optional output file path
        clf_name: CLF definition name (if different from method_name)
        target_field: If specified, adds method to this field instead of the CDO.
                     Field-level events include: OnGetValue, SelectValuesEx, AfterUpdate,
                     BeforeUpdate, Validate, Initialize, AddItem, RemoveItem, etc.

    Returns:
        Dictionary with file_path and summary
    """
    # Import the working CLF parser from authoring module
    from ..authoring.xml_generator import CLFParserAndXMLGenerator

    with CDOStructureQuery(db_path) as query:
        cdo = query.get_cdo_by_name(target_cdo)
        if not cdo:
            raise ValueError(f"CDO not found: {target_cdo}")

        # If target_field specified, validate field exists
        if target_field:
            field_info = query.get_field_by_name(target_cdo, target_field)
            if not field_info:
                raise ValueError(f"Field '{target_field}' not found on CDO '{target_cdo}'")

        # Use CLFParserAndXMLGenerator to parse CLF code (same as add_clfs_to_designer)
        parser = CLFParserAndXMLGenerator()
        formatted_code, _ = parser.format_and_extract_function(clf_code)
        lines = [line.strip() for line in formatted_code.strip().split('\n') if line.strip()]

        # Parse each line and build CLF function elements using parser's method (strips quotes)
        clf_functions = []
        parser.sequence_counter = 1  # Reset sequence counter
        for line in lines:
            func_data = parser.parse_function_call(line)
            if func_data:
                # Use parser's create_clf_function_element which properly strips quotes
                clf_func = parser.create_clf_function_element(func_data)
                clf_functions.append(clf_func)

        if target_field:
            # Field-level method - create Event inside CDOFieldDefinition
            field_event = build_field_event_element(
                event_name=event_type,
                description=description or clf_name or method_name,
                clf_functions=clf_functions,
                clf_name=clf_name or method_name,
            )

            # Build field definition with the event
            field_def = build_field_with_event_element(
                field_name=target_field,
                events=[field_event],
            )

            # Build CDO definition for import with field
            cdo_def = build_cdo_definition_for_import(
                name=target_cdo,
                fields=[field_def],
            )
        else:
            # CDO-level method
            method = build_method_element(
                name=method_name,
                event_type=event_type,
                description=description or method_name,
                clf_functions=clf_functions,
                clf_name=clf_name,
            )

            # Build CDO definition for import
            cdo_def = build_cdo_definition_for_import(
                name=target_cdo,
                methods=[method],
            )

        # Build document
        document = build_xml_document(
            cdo_definitions=[cdo_def],
        )

        # Format and write
        xml_content = format_xml(document)

        if not output_path:
            if target_field:
                output_path = os.path.join(tempfile.gettempdir(), f"{target_cdo}_{target_field}_{event_type}.xml")
            else:
                output_path = os.path.join(tempfile.gettempdir(), f"{target_cdo}_{method_name}.xml")

        # Write file in binary mode to prevent Windows line ending conversion
        Path(output_path).parent.mkdir(parents=True, exist_ok=True)
        with open(output_path, 'wb') as f:
            f.write(xml_content.encode('utf-8'))

        summary = {
            'method_name': method_name,
            'target_cdo': target_cdo,
            'event_type': event_type,
            'function_count': len(clf_functions),
        }
        if target_field:
            summary['target_field'] = target_field
            summary['method_type'] = 'field'
        else:
            summary['method_type'] = 'cdo'

        return {
            'file_path': output_path,
            'summary': summary,
        }


def generate_field_modification_xml(
    db_path: str,
    target_cdo: str,
    field_modifications: List[Dict[str, Any]],
    output_path: Optional[str] = None,
) -> Dict[str, Any]:
    """
    Generate XML for modifying existing field attributes.

    Args:
        db_path: Path to InSiteSemi.sqlite database
        target_cdo: Name of the CDO containing the fields
        field_modifications: List of field modification configs
            Each config: {
                'field_name': str,
                'changes': {
                    'AttributeName': {
                        'new_value': ...,
                        'expected_value': ...
                    }
                }
            }
        output_path: Optional output file path

    Returns:
        Dictionary with file_path and summary
    """
    with CDOStructureQuery(db_path) as query:
        cdo = query.get_cdo_by_name(target_cdo)
        if not cdo:
            raise ValueError(f"CDO not found: {target_cdo}")

        # Build field modification elements
        field_elements = []
        for mod in field_modifications:
            field_name = mod.get('field_name')
            changes = mod.get('changes', {}).copy()  # Make a copy to avoid modifying original

            # Auto-calculate InheritMask if SelValMode or SelValQuery is being changed
            # and InheritMask is not explicitly provided
            if ('SelValMode' in changes or 'SelValQuery' in changes) and 'InheritMask' not in changes:
                # Query current field structure to get current InheritMask
                field_struct = query.get_field_by_name(target_cdo, field_name)
                if field_struct:
                    current_mask = field_struct.inherit_mask or 0

                    # Calculate new mask by setting appropriate override bits
                    new_mask = current_mask

                    # When changing SelValMode to Query/CLF and setting SelValQuery/SelValCLF,
                    # Designer uses 0x80000 bit (observed from Designer exports)
                    if 'SelValMode' in changes and 'SelValQuery' in changes:
                        new_mask |= 0x80000  # Bit used by Designer for SelValMode+Query change
                    elif 'SelValMode' in changes and 'SelValCLF' in changes:
                        new_mask |= 0x80000  # Same bit for CLF
                    elif 'SelValMode' in changes:
                        new_mask |= 0x8000  # OVERRIDE_SEL_VAL_MODE only
                    elif 'SelValQuery' in changes:
                        new_mask |= 0x10000  # OVERRIDE_SEL_VAL_QUERY_DEF_ID only

                    # Add InheritMask and InheritMaskRaw to changes
                    changes['InheritMask'] = {
                        'new_value': str(new_mask),
                        'expected_value': str(current_mask)
                    }
                    changes['InheritMaskRaw'] = {
                        'new_value': str(new_mask),
                        'expected_value': str(current_mask)
                    }

            # Reorder changes to match Designer's expected order:
            # SelValQuery/SelValCLF -> InheritMask -> InheritMaskRaw -> SelValMode -> others
            ordered_changes = {}
            priority_order = ['SelValQuery', 'SelValCLF', 'InheritMask', 'InheritMaskRaw', 'SelValMode']
            for key in priority_order:
                if key in changes:
                    ordered_changes[key] = changes.pop(key)
            # Add remaining changes
            ordered_changes.update(changes)

            field_elem = build_field_modification_element(
                field_name=field_name,
                modifications=ordered_changes,
            )
            field_elements.append(field_elem)

        # Build CDO definition for import
        cdo_def = build_cdo_definition_for_import(
            name=target_cdo,
            fields=field_elements,
        )

        # Build document
        document = build_xml_document(
            cdo_definitions=[cdo_def],
        )

        # Format and write
        xml_content = format_xml(document)

        if not output_path:
            output_path = os.path.join(tempfile.gettempdir(), f"{target_cdo}_modify_fields.xml")

        # Write file in binary mode to prevent Windows line ending conversion
        Path(output_path).parent.mkdir(parents=True, exist_ok=True)
        with open(output_path, 'wb') as f:
            f.write(xml_content.encode('utf-8'))

        return {
            'file_path': output_path,
            'summary': {
                'target_cdo': target_cdo,
                'fields_modified': [m.get('field_name') for m in field_modifications],
            },
        }


# =============================================================================
# Utility Functions
# =============================================================================

def query_cdo_structure(db_path: str, cdo_name: str) -> Dict[str, Any]:
    """
    Query CDO structure from database.

    Utility function to understand a CDO's structure before generating XML.

    Args:
        db_path: Path to InSiteSemi.sqlite database
        cdo_name: Name of the CDO to query

    Returns:
        Dictionary with CDO structure information including table creation options
    """
    with CDOStructureQuery(db_path) as query:
        cdo = query.get_cdo_by_name(cdo_name)
        if not cdo:
            return {'error': f"CDO not found: {cdo_name}"}

        # Get table creation options for when subclassing this CDO
        table_options = query.get_table_creation_options(cdo_name)

        return {
            'cdo_def_id': cdo.cdo_def_id,
            'cdo_name': cdo.cdo_name,
            'parent_cdo_id': cdo.parent_cdo_id,
            'parent_cdo_name': cdo.parent_cdo_name,
            'cdo_usage_mask': cdo.cdo_usage_mask,
            'usage_flags': cdo.usage_flags,
            'maintenance_type_id': cdo.maintenance_type_id,
            'maintenance_cdo_name': cdo.maintenance_cdo_name,
            'revision_type_id': cdo.revision_type_id,
            'revision_cdo_name': cdo.revision_cdo_name,
            'storage_category_id': cdo.storage_category_id,
            'storage_category_name': cdo.storage_category_name,
            'needs_table': cdo.needs_table,
            'default_table_id': cdo.default_table_id,
            'default_table_name': cdo.default_table_name,
            'inherit_mask': cdo.inherit_mask,
            'description': cdo.description,
            'is_abstract': cdo.is_abstract,
            # Table creation options when subclassing this CDO
            'table_creation_options': {
                'parent_has_table': table_options.get('parent_has_table'),
                'parent_table_name': table_options.get('parent_table_name'),
                'must_create_table': table_options.get('must_create_table'),
                'must_share_table': table_options.get('must_share_table'),
                'can_choose': table_options.get('can_choose'),
                'blocking_flags': table_options.get('blocking_flags'),
            },
        }


def generate_query_xml(
    name: str,
    query_text: str,
    action: str = 'Create',
    description: Optional[str] = None,
    query_type: str = "AdvancedQuery",
    query_category_id: int = 1,
    db_type: str = "Oracle",
    parameters: Optional[List[Dict[str, Any]]] = None,
    output_path: Optional[str] = None,
) -> Dict[str, Any]:
    """
    Generate XML for adding a query to Designer.

    Args:
        name: Query name (e.g., "TI_GetLotByName")
        query_text: SQL query text with parameters like ?paramName
        action: XML action - "Create" for new queries, "Import" for updating existing queries
        description: Query description (defaults to name)
        query_type: Query type (AdvancedQuery, SimpleQuery)
        query_category_id: Query category ID (1 = default)
        db_type: Database type for QueryText (Oracle, SQLServer)
        parameters: List of query parameters, each dict with:
            - name: Parameter name (e.g., "lot")
            - datatype: CPP data type (String, Integer, Boolean, Decimal, Timestamp, Object)
            - is_input: True if input parameter (default True)
            - is_list: True if list parameter (default False)
        output_path: Optional output file path (defaults to temp folder)

    Returns:
        Dictionary with file_path and summary

    Example:
        generate_query_xml(
            name="TI_GetLotByName",
            query_text="select * from containers where name = ?lot",
            description="Get lot by name",
            parameters=[
                {"name": "lot", "datatype": "String"}
            ]
        )
    """
    # Build query definition element
    query_def = build_query_definition_element(
        name=name,
        query_text=query_text,
        action=action,
        description=description,
        query_type=query_type,
        query_category_id=query_category_id,
        db_type=db_type,
        parameters=parameters,
    )

    # Build document with query definition
    document = build_xml_document(
        query_definitions=[query_def],
    )

    # Format and write
    xml_content = format_xml(document)

    if not output_path:
        output_path = os.path.join(tempfile.gettempdir(), f"{name}_query.xml")

    # Write file in binary mode to prevent Windows line ending conversion
    Path(output_path).parent.mkdir(parents=True, exist_ok=True)
    with open(output_path, 'wb') as f:
        f.write(xml_content.encode('utf-8'))

    return {
        'file_path': output_path,
        'summary': {
            'query_name': name,
            'action': action,
            'query_type': query_type,
            'db_type': db_type,
            'parameters': [p.get('name') for p in (parameters or [])],
        },
    }
