"""
Database query functions for Opcenter XML generation.

Provides functions to query CDO structure, relationships, and metadata
from the InSiteSemi.sqlite database.
"""

import sqlite3
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple
from dataclasses import dataclass, field

from .constants import (
    CDOUsageMask,
    StorageCategory,
    Visibility,
    Ownership,
    Serialization,
    Required,
    CPPDataType,
    decode_usage_mask,
    needs_table,
    STORAGE_CATEGORY_NAMES,
    VISIBILITY_NAMES,
    OWNERSHIP_NAMES,
    SERIALIZATION_NAMES,
    REQUIRED_NAMES,
    CPP_DATA_TYPE_NAMES,
)


@dataclass
class CDOStructure:
    """Data class representing a CDO's structure and relationships."""
    cdo_def_id: int
    cdo_name: str
    parent_cdo_id: int
    parent_cdo_name: Optional[str]
    cdo_usage_mask: int
    usage_flags: List[str]
    maintenance_type_id: int
    maintenance_cdo_name: Optional[str]
    revision_type_id: int
    revision_cdo_name: Optional[str]
    storage_category_id: int
    storage_category_name: str
    needs_table: bool
    default_table_id: int
    default_table_name: Optional[str]
    inherit_mask: int
    description: Optional[str] = None
    is_abstract: bool = False
    security_type_id: int = 0
    security_type_name: Optional[str] = None
    is_ws_exposed_std: bool = False


@dataclass
class CDOFieldStructure:
    """Data class representing a CDO field's structure."""
    field_id: int
    cdo_def_id: int
    field_name: str
    cpp_data_type_id: int
    cpp_data_type_name: str
    field_def_id: int
    field_def_name: Optional[str]
    is_list_type: bool
    db_table_id: int
    db_column_id: int
    db_column_name: Optional[str]
    visibility: int
    ownership: int
    serialization: int
    required: int
    allow_client_read: bool
    allow_client_update: bool
    expose_to_ui: bool
    is_non_persistent: bool
    default_value: Optional[str]
    default_value_expression: Optional[str]
    current_value_expression: Optional[str]
    sel_val_mode: int
    sel_val_query_def_id: int
    description: Optional[str] = None
    inherit_mask: int = 0
    sequence_number: int = 0
    cdo_field_usage_id: int = 0
    object_type_cdo_id: Optional[int] = None  # For Object fields


@dataclass
class RelatedCDOs:
    """Data class representing CDOs that should be created together."""
    data_cdo: Dict[str, Any]
    maint_cdo: Optional[Dict[str, Any]] = None
    changes_cdo: Optional[Dict[str, Any]] = None
    base_cdo: Optional[Dict[str, Any]] = None
    revision_cdo: Optional[Dict[str, Any]] = None
    tables: List[Dict[str, Any]] = field(default_factory=list)


class CDOStructureQuery:
    """Query class for CDO structure and relationships from SQLite database."""

    def __init__(self, db_path: str):
        """
        Initialize with database path.

        Args:
            db_path: Path to the InSiteSemi.sqlite database file
        """
        self.db_path = Path(db_path)
        if not self.db_path.exists():
            raise FileNotFoundError(f"Database not found: {db_path}")
        self._connection: Optional[sqlite3.Connection] = None

    @property
    def connection(self) -> sqlite3.Connection:
        """Get or create database connection."""
        if self._connection is None:
            self._connection = sqlite3.connect(str(self.db_path))
            self._connection.row_factory = sqlite3.Row
        return self._connection

    def close(self):
        """Close database connection."""
        if self._connection:
            self._connection.close()
            self._connection = None

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.close()

    def _fetch_one(self, query: str, params: Tuple = ()) -> Optional[Dict[str, Any]]:
        """Execute query and fetch one result as dictionary."""
        cursor = self.connection.execute(query, params)
        row = cursor.fetchone()
        return dict(row) if row else None

    def _fetch_all(self, query: str, params: Tuple = ()) -> List[Dict[str, Any]]:
        """Execute query and fetch all results as list of dictionaries."""
        cursor = self.connection.execute(query, params)
        return [dict(row) for row in cursor.fetchall()]

    def get_cdo_by_name(self, cdo_name: str) -> Optional[CDOStructure]:
        """
        Get CDO structure by name.

        Args:
            cdo_name: Name of the CDO

        Returns:
            CDOStructure object or None if not found
        """
        query = """
            SELECT
                c.CDODefID,
                c.CDOName,
                c.ParentCDOID,
                p.CDOName as ParentCDOName,
                c.CDOUsageMask,
                c.MaintenanceTypeID,
                m.CDOName as MaintenanceCDOName,
                c.RevisionTypeId,
                r.CDOName as RevisionCDOName,
                c.StorageCategoryId,
                c.DefaultTableID,
                t.DBTableName as DefaultTableName,
                c.InheritMask,
                c.CDODescription,
                c.IsAbstract,
                c.SecurityTypeID,
                s.Name as SecurityTypeName,
                c.IsWSExposedStd
            FROM CDODefinition c
            LEFT JOIN CDODefinition p ON c.ParentCDOID = p.CDODefID
            LEFT JOIN CDODefinition m ON c.MaintenanceTypeID = m.CDODefID
            LEFT JOIN CDODefinition r ON c.RevisionTypeId = r.CDODefID
            LEFT JOIN DBTableDefinition t ON c.DefaultTableID = t.DBTableID
            LEFT JOIN SecurityMaskDefinition s ON c.SecurityTypeID = s.SecurityMaskId
            WHERE c.CDOName = ?
        """
        row = self._fetch_one(query, (cdo_name,))
        if not row:
            return None

        storage_category_id = row['StorageCategoryId'] or 0

        return CDOStructure(
            cdo_def_id=row['CDODefID'],
            cdo_name=row['CDOName'],
            parent_cdo_id=row['ParentCDOID'] or 0,
            parent_cdo_name=row['ParentCDOName'],
            cdo_usage_mask=row['CDOUsageMask'] or 0,
            usage_flags=decode_usage_mask(row['CDOUsageMask'] or 0),
            maintenance_type_id=row['MaintenanceTypeID'] or 0,
            maintenance_cdo_name=row['MaintenanceCDOName'],
            revision_type_id=row['RevisionTypeId'] or 0,
            revision_cdo_name=row['RevisionCDOName'],
            storage_category_id=storage_category_id,
            storage_category_name=STORAGE_CATEGORY_NAMES.get(storage_category_id, 'Unknown'),
            needs_table=needs_table(storage_category_id),
            default_table_id=row['DefaultTableID'] or 0,
            default_table_name=row['DefaultTableName'],
            inherit_mask=row['InheritMask'] or 0,
            description=row['CDODescription'],
            is_abstract=bool(row['IsAbstract']),
            security_type_id=row['SecurityTypeID'] or 0,
            security_type_name=row['SecurityTypeName'],
            is_ws_exposed_std=bool(row['IsWSExposedStd']),
        )

    def get_cdo_by_id(self, cdo_def_id: int) -> Optional[CDOStructure]:
        """
        Get CDO structure by ID.

        Args:
            cdo_def_id: CDO Definition ID

        Returns:
            CDOStructure object or None if not found
        """
        query = """
            SELECT CDOName FROM CDODefinition WHERE CDODefID = ?
        """
        row = self._fetch_one(query, (cdo_def_id,))
        if not row:
            return None
        return self.get_cdo_by_name(row['CDOName'])

    def get_cdo_fields(self, cdo_name: str, include_inherited: bool = False) -> List[CDOFieldStructure]:
        """
        Get all fields of a CDO.

        Args:
            cdo_name: Name of the CDO
            include_inherited: Include fields from parent CDOs

        Returns:
            List of CDOFieldStructure objects
        """
        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return []

        if include_inherited:
            # Get all CDO IDs in inheritance chain
            cdo_ids = self._get_inheritance_chain(cdo.cdo_def_id)
            placeholders = ','.join(['?' for _ in cdo_ids])
            # Use workspace priority - prefer higher Sequence numbers
            # Same FieldID can have different FieldDefID in different workspaces:
            # - "csi" (Sequence=1) = base platform = generic types like [String]
            # - "40" (Sequence=40) = SemiSuite = specific types like String30
            query = f"""
                WITH RankedFields AS (
                    SELECT f.*, w.Sequence as WorkspaceSequence,
                           ROW_NUMBER() OVER (PARTITION BY f.FieldID ORDER BY w.Sequence DESC) as rn
                    FROM CDOFields f
                    JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                    WHERE f.CDODefID IN ({placeholders})
                )
                SELECT
                    f.FieldID,
                    f.CDODefID,
                    f.FieldName,
                    f.CPPDataTypeID,
                    f.FieldDefID,
                    fd.FieldDefName,
                    f.IsListType,
                    f.DBTableID,
                    f.DBColumnID,
                    col.ColumnName,
                    f.Visibility,
                    f.Ownership,
                    f.Serialization,
                    f.Required,
                    f.AllowClientToRead,
                    f.AllowClientToUpdate,
                    f.ExposeToUI,
                    f.IsNonpersistent,
                    f.DefaultValue,
                    f.DefaultValueExpression,
                    f.CurrentValueExpression,
                    f.SelValMode,
                    f.SelValQueryDefId,
                    f.FieldDescription,
                    f.InheritMask,
                    f.SequenceNumber,
                    f.CDOFieldUsageId
                FROM RankedFields f
                LEFT JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
                LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
                WHERE f.rn = 1
                ORDER BY f.SequenceNumber
            """
            rows = self._fetch_all(query, tuple(cdo_ids))
        else:
            # Use workspace priority - prefer higher Sequence numbers
            query = """
                WITH RankedFields AS (
                    SELECT f.*, w.Sequence as WorkspaceSequence,
                           ROW_NUMBER() OVER (PARTITION BY f.FieldID ORDER BY w.Sequence DESC) as rn
                    FROM CDOFields f
                    JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                    WHERE f.CDODefID = ?
                )
                SELECT
                    f.FieldID,
                    f.CDODefID,
                    f.FieldName,
                    f.CPPDataTypeID,
                    f.FieldDefID,
                    fd.FieldDefName,
                    f.IsListType,
                    f.DBTableID,
                    f.DBColumnID,
                    col.ColumnName,
                    f.Visibility,
                    f.Ownership,
                    f.Serialization,
                    f.Required,
                    f.AllowClientToRead,
                    f.AllowClientToUpdate,
                    f.ExposeToUI,
                    f.IsNonpersistent,
                    f.DefaultValue,
                    f.DefaultValueExpression,
                    f.CurrentValueExpression,
                    f.SelValMode,
                    f.SelValQueryDefId,
                    f.FieldDescription,
                    f.InheritMask,
                    f.SequenceNumber,
                    f.CDOFieldUsageId
                FROM RankedFields f
                LEFT JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
                LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
                WHERE f.rn = 1
                ORDER BY f.SequenceNumber
            """
            rows = self._fetch_all(query, (cdo.cdo_def_id,))

        fields = []
        for row in rows:
            cpp_type_id = row['CPPDataTypeID'] or 0
            fields.append(CDOFieldStructure(
                field_id=row['FieldID'],
                cdo_def_id=row['CDODefID'],
                field_name=row['FieldName'],
                cpp_data_type_id=cpp_type_id,
                cpp_data_type_name=CPP_DATA_TYPE_NAMES.get(cpp_type_id, 'Unknown'),
                field_def_id=row['FieldDefID'] or 0,
                field_def_name=row['FieldDefName'],
                is_list_type=bool(row['IsListType']),
                db_table_id=row['DBTableID'] or 0,
                db_column_id=row['DBColumnID'] or 0,
                db_column_name=row['ColumnName'],
                visibility=row['Visibility'] or 1,
                ownership=row['Ownership'] or 0,
                serialization=row['Serialization'] or 3,
                required=row['Required'] or 0,
                allow_client_read=bool(row['AllowClientToRead']),
                allow_client_update=bool(row['AllowClientToUpdate']),
                expose_to_ui=bool(row['ExposeToUI']),
                is_non_persistent=bool(row['IsNonpersistent']),
                default_value=row['DefaultValue'],
                default_value_expression=row['DefaultValueExpression'],
                current_value_expression=row['CurrentValueExpression'],
                sel_val_mode=row['SelValMode'] or 0,
                sel_val_query_def_id=row['SelValQueryDefId'] or 0,
                description=row['FieldDescription'],
                inherit_mask=row['InheritMask'] or 0,
                sequence_number=row['SequenceNumber'] or 0,
                cdo_field_usage_id=row['CDOFieldUsageId'] or 0,
            ))

        return fields

    def _get_inheritance_chain(self, cdo_def_id: int) -> List[int]:
        """Get list of CDO IDs in inheritance chain (from child to root)."""
        chain = [cdo_def_id]
        current_id = cdo_def_id

        while True:
            query = "SELECT ParentCDOID FROM CDODefinition WHERE CDODefID = ?"
            row = self._fetch_one(query, (current_id,))
            if not row or not row['ParentCDOID']:
                break
            parent_id = row['ParentCDOID']
            chain.append(parent_id)
            current_id = parent_id

        return chain

    def get_field_by_name(self, cdo_name: str, field_name: str, include_inherited: bool = True) -> Optional[CDOFieldStructure]:
        """
        Get a specific field of a CDO by name.

        Args:
            cdo_name: Name of the CDO
            field_name: Name of the field
            include_inherited: Include fields from parent CDOs (default True)

        Returns:
            CDOFieldStructure object or None if not found
        """
        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return None

        # Get CDO IDs to search - either just this CDO or full inheritance chain
        if include_inherited:
            cdo_ids = self._get_inheritance_chain(cdo.cdo_def_id)
        else:
            cdo_ids = [cdo.cdo_def_id]

        placeholders = ','.join(['?' for _ in cdo_ids])

        # Use workspace priority - prefer higher Sequence numbers
        query = f"""
            WITH RankedFields AS (
                SELECT f.*, w.Sequence as WorkspaceSequence,
                       ROW_NUMBER() OVER (PARTITION BY f.FieldID ORDER BY w.Sequence DESC) as rn
                FROM CDOFields f
                JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                WHERE f.CDODefID IN ({placeholders}) AND f.FieldName = ?
            )
            SELECT
                f.FieldID,
                f.CDODefID,
                f.FieldName,
                f.CPPDataTypeID,
                f.FieldDefID,
                fd.FieldDefName,
                fd.CDODefID as ObjectTypeCDOId,
                f.IsListType,
                f.DBTableID,
                f.DBColumnID,
                col.ColumnName,
                f.Visibility,
                f.Ownership,
                f.Serialization,
                f.Required,
                f.AllowClientToRead,
                f.AllowClientToUpdate,
                f.ExposeToUI,
                f.IsNonpersistent,
                f.DefaultValue,
                f.DefaultValueExpression,
                f.CurrentValueExpression,
                f.SelValMode,
                f.SelValQueryDefId,
                f.FieldDescription,
                f.InheritMask,
                f.SequenceNumber,
                f.CDOFieldUsageId
            FROM RankedFields f
            LEFT JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
            LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
            WHERE f.rn = 1
        """
        row = self._fetch_one(query, tuple(cdo_ids) + (field_name,))
        if not row:
            return None

        cpp_type_id = row['CPPDataTypeID'] or 0
        return CDOFieldStructure(
            field_id=row['FieldID'],
            cdo_def_id=row['CDODefID'],
            field_name=row['FieldName'],
            cpp_data_type_id=cpp_type_id,
            cpp_data_type_name=CPP_DATA_TYPE_NAMES.get(cpp_type_id, 'Unknown'),
            field_def_id=row['FieldDefID'] or 0,
            field_def_name=row['FieldDefName'],
            is_list_type=bool(row['IsListType']),
            db_table_id=row['DBTableID'] or 0,
            db_column_id=row['DBColumnID'] or 0,
            db_column_name=row['ColumnName'],
            visibility=row['Visibility'] or 1,
            ownership=row['Ownership'] or 0,
            serialization=row['Serialization'] or 3,
            required=row['Required'] or 0,
            allow_client_read=bool(row['AllowClientToRead']),
            allow_client_update=bool(row['AllowClientToUpdate']),
            expose_to_ui=bool(row['ExposeToUI']),
            is_non_persistent=bool(row['IsNonpersistent']),
            default_value=row['DefaultValue'],
            default_value_expression=row['DefaultValueExpression'],
            current_value_expression=row['CurrentValueExpression'],
            sel_val_mode=row['SelValMode'] or 0,
            sel_val_query_def_id=row['SelValQueryDefId'] or 0,
            description=row['FieldDescription'],
            inherit_mask=row['InheritMask'] or 0,
            sequence_number=row['SequenceNumber'] or 0,
            cdo_field_usage_id=row['CDOFieldUsageId'] or 0,
            object_type_cdo_id=row['ObjectTypeCDOId'],
        )

    def get_changes_cdo_type(self, maint_cdo_name: str) -> Optional[str]:
        """
        Get the Changes CDO type from a Maint CDO's ObjectChanges field.

        Args:
            maint_cdo_name: Name of the Maint CDO

        Returns:
            Name of the Changes CDO type or None
        """
        # Find ObjectChanges field on the Maint CDO
        object_changes_field = self.get_field_by_name(maint_cdo_name, 'ObjectChanges')
        if not object_changes_field or not object_changes_field.field_def_id:
            return None

        # Get the CDO type from the FieldDefinition
        query = """
            SELECT c.CDOName
            FROM FieldDefinitions fd
            JOIN CDODefinition c ON fd.CDODefID = c.CDODefID
            WHERE fd.FieldDefID = ?
        """
        row = self._fetch_one(query, (object_changes_field.field_def_id,))
        return row['CDOName'] if row else None

    def determine_related_cdos(self, parent_cdo_name: str, new_name: str) -> RelatedCDOs:
        """
        Determine what CDOs need to be created when subclassing a parent CDO.

        This is the core metadata-driven logic that replicates what Designer does.

        Args:
            parent_cdo_name: Name of the parent CDO to subclass
            new_name: Name for the new CDO

        Returns:
            RelatedCDOs object containing all CDOs and tables to create
        """
        parent = self.get_cdo_by_name(parent_cdo_name)
        if not parent:
            raise ValueError(f"Parent CDO not found: {parent_cdo_name}")

        result = RelatedCDOs(
            data_cdo={
                'name': new_name,
                'parent': parent_cdo_name,
                'usage_mask': parent.cdo_usage_mask,
                'storage_category_id': parent.storage_category_id,
            }
        )

        # Check if table is needed for the main CDO
        if parent.needs_table:
            result.tables.append({
                'name': new_name,
                'category_id': parent.storage_category_id,
                'category_name': parent.storage_category_name,
            })

        # Check for Maint CDO
        if parent.maintenance_type_id != 0:
            maint_parent = self.get_cdo_by_id(parent.maintenance_type_id)
            if maint_parent:
                result.maint_cdo = {
                    'name': f"{new_name}Maint",
                    'parent': maint_parent.cdo_name,
                    'usage_mask': maint_parent.cdo_usage_mask,
                    'storage_category_id': maint_parent.storage_category_id,
                }

                # Find Changes CDO type from Maint's ObjectChanges field
                changes_parent_name = self.get_changes_cdo_type(maint_parent.cdo_name)
                if changes_parent_name:
                    changes_parent = self.get_cdo_by_name(changes_parent_name)
                    if changes_parent:
                        result.changes_cdo = {
                            'name': f"{new_name}Changes",
                            'parent': changes_parent_name,
                            'usage_mask': changes_parent.cdo_usage_mask,
                            'storage_category_id': changes_parent.storage_category_id,
                        }

        # Check for Base/Revision CDO (RDO pattern)
        if parent.revision_type_id != 0:
            # Check if parent is RevisionBase or Revisioned
            if parent.cdo_usage_mask & CDOUsageMask.REVISION_BASE:
                # Parent is Base, need to create Revision
                revision_parent = self.get_cdo_by_id(parent.revision_type_id)
                if revision_parent:
                    result.revision_cdo = {
                        'name': new_name,  # Revision has same base name
                        'parent': revision_parent.cdo_name,
                        'usage_mask': revision_parent.cdo_usage_mask,
                        'storage_category_id': revision_parent.storage_category_id,
                    }
                    # Revision CDO might need a table
                    if revision_parent.needs_table:
                        result.tables.append({
                            'name': new_name,
                            'category_id': revision_parent.storage_category_id,
                            'category_name': revision_parent.storage_category_name,
                            'is_revision': True,
                        })

            elif parent.cdo_usage_mask & CDOUsageMask.REVISIONED:
                # Parent is Revision, need to create Base
                base_parent = self.get_cdo_by_id(parent.revision_type_id)
                if base_parent:
                    result.base_cdo = {
                        'name': f"{new_name}Base",
                        'parent': base_parent.cdo_name,
                        'usage_mask': base_parent.cdo_usage_mask,
                        'storage_category_id': base_parent.storage_category_id,
                    }
                    # Base CDO might need a table
                    if base_parent.needs_table:
                        result.tables.append({
                            'name': f"{new_name}Base",
                            'category_id': base_parent.storage_category_id,
                            'category_name': base_parent.storage_category_name,
                            'is_base': True,
                        })

        return result

    def get_table_structure(self, table_name: str) -> Optional[Dict[str, Any]]:
        """
        Get database table structure including columns and indexes.

        Args:
            table_name: Name of the database table

        Returns:
            Dictionary with table structure or None
        """
        query = """
            SELECT
                t.DBTableID,
                t.DBTableName,
                t.DBTableType,
                t.DBCategoryID,
                t.Propagate,
                t.TableDescription
            FROM DBTableDefinition t
            WHERE t.DBTableName = ?
        """
        table_row = self._fetch_one(query, (table_name,))
        if not table_row:
            return None

        # Get columns
        columns_query = """
            SELECT
                c.DBColumnID,
                c.DBColumnName,
                c.SQLTypeValue,
                c.PrimaryKeySequence,
                c.ColumnUsageId,
                c.PrecisionValue,
                c.Scale,
                c.AllowSystemToUpdate,
                c.AllowSystemToDelete,
                c.ColumnSequence
            FROM DBColumns c
            WHERE c.DBTableID = ?
            ORDER BY c.ColumnSequence
        """
        columns = self._fetch_all(columns_query, (table_row['DBTableID'],))

        # Get indexes
        indexes_query = """
            SELECT
                i.DBIndexID,
                i.DBIndexName,
                i.IsUnique,
                i.IsDisable
            FROM DBIndexDefinition i
            WHERE i.DBTableDefId = ?
        """
        indexes = self._fetch_all(indexes_query, (table_row['DBTableID'],))

        # Get index entries for each index
        for idx in indexes:
            entries_query = """
                SELECT
                    e.DBColumnId,
                    c.DBColumnName,
                    e.SortOrder
                FROM DBIndexEntries e
                JOIN DBColumns c ON e.DBColumnId = c.DBColumnID
                WHERE e.DBIndexID = ?
                ORDER BY e.SortOrder
            """
            idx['columns'] = self._fetch_all(entries_query, (idx['DBIndexID'],))

        return {
            'table_id': table_row['DBTableID'],
            'table_name': table_row['DBTableName'],
            'table_type': table_row['DBTableType'],
            'category_id': table_row['DBCategoryID'],
            'propagate': table_row['Propagate'],
            'description': table_row['TableDescription'],
            'columns': columns,
            'indexes': indexes,
        }

    def get_label_category(self, cdo_name: str) -> Optional[Dict[str, Any]]:
        """
        Get the label category for a CDO.

        Args:
            cdo_name: Name of the CDO

        Returns:
            Dictionary with label category info or None
        """
        # Labels are typically stored in categories matching CDO name patterns
        query = """
            SELECT
                LabelCategoryID,
                LabelCategory,
                LabelCategoryDescription
            FROM LabelCategory
            WHERE LabelCategory LIKE ?
            LIMIT 1
        """
        return self._fetch_one(query, (f"%{cdo_name}%",))

    def get_query_by_name(self, query_name: str) -> Optional[Dict[str, Any]]:
        """
        Get query definition by name.

        Args:
            query_name: Name of the query

        Returns:
            Dictionary with query info or None
        """
        query = """
            SELECT
                QueryDefID,
                Name,
                Description,
                QueryTypeID
            FROM QueryDef
            WHERE Name = ?
        """
        return self._fetch_one(query, (query_name,))

    def cdo_exists(self, cdo_name: str) -> bool:
        """Check if a CDO with the given name exists."""
        query = "SELECT 1 FROM CDODefinition WHERE CDOName = ?"
        return self._fetch_one(query, (cdo_name,)) is not None

    def table_exists(self, table_name: str) -> bool:
        """Check if a database table with the given name exists."""
        query = "SELECT 1 FROM DBTableDefinition WHERE DBTableName = ?"
        return self._fetch_one(query, (table_name,)) is not None

    def get_cdo_usage_mask_name(self, usage_mask: int) -> Optional[str]:
        """
        Get the name for a CDOUsageMask value from CDOUsage table.

        Args:
            usage_mask: The CDOUsageMask integer value

        Returns:
            Name string like 'RevisionedDataWIPMsg' or None
        """
        query = "SELECT Name FROM CDOUsage WHERE CDOUsageId = ?"
        row = self._fetch_one(query, (usage_mask,))
        return row['Name'] if row else None

    def build_cdo_family(self, data_cdo_name: str) -> Dict[str, int]:
        """
        Build a mapping of CDO family members to their CDODefIDs.

        The family includes:
        - Data CDO (the main CDO)
        - Maint CDO (via MaintenanceTypeID)
        - Base CDO (via RevisionTypeId if revisioned)
        - Changes CDO (via Maint.ObjectChanges field)

        Args:
            data_cdo_name: Name of the data CDO

        Returns:
            Dict mapping CDO names to their CDODefIDs
        """
        family = {}

        data_cdo = self.get_cdo_by_name(data_cdo_name)
        if not data_cdo:
            return family

        family[data_cdo_name] = data_cdo.cdo_def_id

        # Add Maint CDO
        if data_cdo.maintenance_type_id:
            maint_cdo = self.get_cdo_by_id(data_cdo.maintenance_type_id)
            if maint_cdo:
                family[maint_cdo.cdo_name] = maint_cdo.cdo_def_id

                # Find Changes CDO via ObjectChanges field
                changes_name = self.get_changes_cdo_type(maint_cdo.cdo_name)
                if changes_name:
                    changes_cdo = self.get_cdo_by_name(changes_name)
                    if changes_cdo:
                        family[changes_name] = changes_cdo.cdo_def_id

        # Add Base/Revision CDO
        if data_cdo.revision_type_id:
            rev_cdo = self.get_cdo_by_id(data_cdo.revision_type_id)
            if rev_cdo:
                family[rev_cdo.cdo_name] = rev_cdo.cdo_def_id

        return family

    def build_extended_family_mapping(
        self,
        parent_cdo: str,
        new_cdo: str,
        parent_base_cdo: Optional[str],
        new_base_cdo: Optional[str],
        parent_maint_cdo: Optional[str] = None,
        new_maint_cdo: Optional[str] = None,
        parent_changes_cdo: Optional[str] = None,
        new_changes_cdo: Optional[str] = None,
    ) -> Dict[str, str]:
        """
        Build a family mapping for DIRECT family members and RDO pattern types.

        Maps the specific parent CDOs to their new counterparts.
        For most generic ancestors (like Product, BaseObject), fields keep their
        original references to allow polymorphic behavior.

        EXCEPTION for RDO Pattern:
        When subclassing a Revisioned CDO, 'RevisionedObject' is mapped to the
        new Revision CDO. This is required for:
        - RevOfRcd field on Base CDO (must reference actual Revision CDO)
        - Revisions list field on Base CDO (list items must be actual Revision CDO)

        For example, when subclassing ElectronicProcedure to TI_ElectronicProcedure:
        - ElectronicProcedure -> TI_ElectronicProcedure (direct family member)
        - ElectronicProcedureBase -> TI_ElectronicProcedureBase (direct family member)
        - ElectronicProcedureMaint -> TI_ElectronicProcedureMaint (direct family member)
        - ElectronicProcedureChanges -> TI_ElectronicProcedureChanges (direct family member)
        - RevisionedObject -> TI_ElectronicProcedure (RDO pattern special case)

        NOT mapped (intentionally):
        - Product, BaseObject, etc. (generic ancestors for polymorphic fields)
        - Fields like 'Substitutes' (type=Product) should keep Product

        Args:
            parent_cdo: Parent data/revision CDO name (e.g., 'PN')
            new_cdo: New data/revision CDO name (e.g., 'TI_PN')
            parent_base_cdo: Parent base CDO name (e.g., 'PNBase')
            new_base_cdo: New base CDO name (e.g., 'TI_PNBase')
            parent_maint_cdo: Optional parent maint CDO name
            new_maint_cdo: Optional new maint CDO name
            parent_changes_cdo: Optional parent changes CDO name
            new_changes_cdo: Optional new changes CDO name

        Returns:
            Dict mapping direct family CDO names to new CDO names
        """
        mapping = {}

        # Only map DIRECT family members - not ancestors
        # This preserves polymorphic behavior for fields referencing generic types

        # Map main CDO (revision CDO for RDO pattern)
        if parent_cdo and new_cdo:
            mapping[parent_cdo] = new_cdo

        # Map base CDO (for RDO pattern)
        if parent_base_cdo and new_base_cdo:
            mapping[parent_base_cdo] = new_base_cdo

        # Map maint CDO
        if parent_maint_cdo and new_maint_cdo:
            mapping[parent_maint_cdo] = new_maint_cdo

        # Map changes CDO
        if parent_changes_cdo and new_changes_cdo:
            mapping[parent_changes_cdo] = new_changes_cdo

        return mapping

    def get_fields_needing_retype(
        self,
        cdo_name: str,
        family_cdo_ids: List[int],
        family_mapping: Optional[Dict[str, str]] = None,
        cdo_type: str = 'data',
    ) -> List[Dict[str, Any]]:
        """
        Find Object-type fields on a CDO that reference family members and need re-typing.

        IMPORTANT: When sharing parent table, the rule for which fields to export is:
        - Data CDOs: NO Object fields (only Name field needs label update, handled separately)
        - Maint CDOs: Only specific polymorphic fields (ObjectChanges, ObjectListInquiry,
                      ObjectToChange, BaseToChange)
        - Changes CDOs: Only specific polymorphic fields (ObjectToChange, Base)

        This rule was verified by analyzing manual XML exports from Opcenter Designer.
        Fields defined on the parent CDO (like OverridesSurvType on TI_SurveillanceType)
        should NOT be re-exported because they already exist in the shared table.

        Args:
            cdo_name: Name of the CDO to check
            family_cdo_ids: List of CDODefIDs that are in the family (legacy, used if family_mapping not provided)
            family_mapping: Dict mapping parent family CDO names to new CDO names
                           (preferred method - filters by name instead of ID)
            cdo_type: Type of CDO being created ('data', 'maint', 'changes', 'base', 'revision')
                     Controls which fields are returned based on verified Designer rules.

        Returns:
            List of field info dicts for fields that need re-typing
        """
        # Verified field names that need retyping for each CDO type (from Designer XML exports)
        MAINT_POLYMORPHIC_FIELDS = {'ObjectChanges', 'ObjectListInquiry', 'ObjectToChange', 'BaseToChange'}
        CHANGES_POLYMORPHIC_FIELDS = {'ObjectToChange', 'Base'}
        # RDO fields by CDOFieldUsageId:
        # - Base = 3 (BaseId)
        # - RevOfRcd = 4 (RORId)
        # - Revisions = 25 (RevisionList)
        RDO_BASE_USAGE_IDS = {25, 4}  # Revisions, RevOfRcd
        RDO_REVISION_USAGE_IDS = {3, 1}  # Base, Name

        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return []

        # For Data CDOs sharing table: no Object fields need retyping
        # (only Name field needs label update, which is handled separately)
        if cdo_type == 'data':
            return []

        # Get ALL Object-type fields and filter by name in Python
        # This handles inherited fields that point to ancestor types
        # Use workspace priority - prefer higher Sequence numbers
        query = """
            WITH RankedFields AS (
                SELECT f.*, w.Sequence as WorkspaceSequence,
                       ROW_NUMBER() OVER (PARTITION BY f.FieldID ORDER BY w.Sequence DESC) as rn
                FROM CDOFields f
                JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                WHERE f.CDODefID = ?
            )
            SELECT DISTINCT
                f.FieldID,
                f.FieldName,
                f.SequenceNumber,
                f.IsListType,
                f.IsTypeUnique,
                f.IsDerivedUnique,
                f.WriteCurrentValue,
                f.Required,
                f.FieldDescription,
                f.DefaultValue,
                f.DefaultValueExpression,
                f.CurrentValueExpression,
                f.AllowClientToRead,
                f.AllowClientToUpdate,
                f.MinItemCount,
                f.MaxItemCount,
                f.LabelID,
                l.LabelValue as LabelText,
                f.CDOFieldUsageId,
                usage.Name as CDOFieldUsageName,
                f.ExposeToUI,
                f.ListFieldParent,
                f.ListFieldReferenced,
                f.ListFieldSequence,
                f.RetainValue,
                f.AllowROR,
                f.IsNonpersistent,
                f.Visibility,
                f.AllowSubtypes,
                f.Ownership,
                f.Serialization,
                f.Reverse,
                f.Negate,
                f.CreateOnInitialize,
                f.ProcessTextVariable,
                f.SelValMode,
                f.DBColumnID,
                col.ColumnName as DBColumnName,
                t.DBTableName,
                fd.FieldDefName,
                fd.CDODefID as ObjectTypeCDOID,
                objcdo.CDOName as ObjectTypeCDOName,
                fd.CPPDataTypeID,
                -- Get list field reference info
                fk_field.FieldName as FKFieldName,
                fk_cdo.CDOName as FKCDOName,
                key_field.FieldName as KeyFieldName,
                key_cdo.CDOName as KeyCDOName
            FROM RankedFields f
            JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
            LEFT JOIN CDODefinition objcdo ON fd.CDODefID = objcdo.CDODefID
            LEFT JOIN Labels l ON f.LabelID = l.LabelID
            LEFT JOIN CDOFieldUsage usage ON f.CDOFieldUsageId = usage.CDOFieldUsageId
            LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
            LEFT JOIN DBTableDefinition t ON col.DBTableID = t.DBTableID
            LEFT JOIN CDOFields fk_field ON f.ListFieldReferenced = fk_field.FieldID
            LEFT JOIN CDODefinition fk_cdo ON fk_field.CDODefID = fk_cdo.CDODefID
            LEFT JOIN CDOFields key_field ON f.ListFieldParent = key_field.FieldID
            LEFT JOIN CDODefinition key_cdo ON key_field.CDODefID = key_cdo.CDODefID
            WHERE f.rn = 1
              AND fd.CPPDataTypeID = 5  -- Object type only
            ORDER BY f.SequenceNumber
        """
        all_object_fields = self._fetch_all(query, (cdo.cdo_def_id,))

        # Filter by family membership first
        if family_mapping:
            family_fields = [
                field for field in all_object_fields
                if field.get('ObjectTypeCDOName') in family_mapping
            ]
        else:
            unique_family_ids = set(family_cdo_ids)
            family_fields = [
                field for field in all_object_fields
                if field.get('ObjectTypeCDOID') in unique_family_ids
            ]

        # Now filter by CDO type rules (verified from Designer XML exports)
        if cdo_type == 'maint':
            # Maint CDOs: only specific polymorphic field names
            return [
                field for field in family_fields
                if field.get('FieldName') in MAINT_POLYMORPHIC_FIELDS
            ]
        elif cdo_type == 'changes':
            # Changes CDOs: only specific polymorphic field names
            return [
                field for field in family_fields
                if field.get('FieldName') in CHANGES_POLYMORPHIC_FIELDS
            ]
        elif cdo_type == 'base':
            # RDO Base CDOs: Revisions (25), RevOfRcd (4) by CDOFieldUsageId
            return [
                field for field in family_fields
                if field.get('CDOFieldUsageId') in RDO_BASE_USAGE_IDS
            ]
        elif cdo_type == 'revision':
            # RDO Revision CDOs: Base (3) by CDOFieldUsageId
            # Note: Name (1) is handled separately via get_name_field_info()
            return [
                field for field in family_fields
                if field.get('CDOFieldUsageId') == 3  # Base field only
            ]
        else:
            # Unknown type - return empty (safe default)
            return []

    def get_name_field_info(self, cdo_name: str) -> Optional[Dict[str, Any]]:
        """
        Get the Name field info for a CDO (CDOFieldUsageId = 1).

        The Name field needs special handling for label updates.

        Args:
            cdo_name: Name of the CDO

        Returns:
            Field info dict or None
        """
        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return None

        # Use workspace priority - prefer higher Sequence numbers
        query = """
            WITH RankedFields AS (
                SELECT f.*, w.Sequence as WorkspaceSequence,
                       ROW_NUMBER() OVER (PARTITION BY f.FieldID ORDER BY w.Sequence DESC) as rn
                FROM CDOFields f
                JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                WHERE f.CDODefID = ? AND f.CDOFieldUsageId = 1
            )
            SELECT
                f.FieldID,
                f.FieldName,
                f.SequenceNumber,
                f.IsListType,
                f.IsTypeUnique,
                f.IsDerivedUnique,
                f.WriteCurrentValue,
                f.Required,
                f.FieldDescription,
                f.DefaultValue,
                f.DefaultValueExpression,
                f.CurrentValueExpression,
                f.AllowClientToRead,
                f.AllowClientToUpdate,
                f.MinItemCount,
                f.MaxItemCount,
                f.LabelID,
                l.LabelValue as LabelText,
                f.CDOFieldUsageId,
                usage.Name as CDOFieldUsageName,
                f.ExposeToUI,
                f.RetainValue,
                f.AllowROR,
                f.IsNonpersistent,
                f.Visibility,
                f.AllowSubtypes,
                f.Ownership,
                f.Serialization,
                f.Reverse,
                f.Negate,
                f.CreateOnInitialize,
                f.ProcessTextVariable,
                f.SelValMode,
                f.DBColumnID,
                fd.FieldDefName,
                fd.CPPDataTypeID
            FROM RankedFields f
            JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
            LEFT JOIN Labels l ON f.LabelID = l.LabelID
            LEFT JOIN CDOFieldUsage usage ON f.CDOFieldUsageId = usage.CDOFieldUsageId
            WHERE f.rn = 1
        """
        return self._fetch_one(query, (cdo.cdo_def_id,))

    def get_list_field_references(self, cdo_name: str, field_name: str) -> Dict[str, Any]:
        """
        Get list field reference info (ListForeignKeyCDOField, ListKeyCDOField, OrderByCDOField).

        Args:
            cdo_name: Name of the CDO
            field_name: Name of the field

        Returns:
            Dict with list field reference info
        """
        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return {}

        query = """
            SELECT
                f.ListFieldParent,
                f.ListFieldReferenced,
                f.ListFieldSequence,
                -- Get foreign key field info
                fk_field.FieldName as FKFieldName,
                fk_cdo.CDOName as FKCDOName,
                -- Get key field info
                key_field.FieldName as KeyFieldName,
                key_cdo.CDOName as KeyCDOName
            FROM CDOFields f
            LEFT JOIN CDOFields fk_field ON f.ListFieldReferenced = fk_field.FieldID
            LEFT JOIN CDODefinition fk_cdo ON fk_field.CDODefID = fk_cdo.CDODefID
            LEFT JOIN CDOFields key_field ON f.ListFieldParent = key_field.FieldID
            LEFT JOIN CDODefinition key_cdo ON key_field.CDODefID = key_cdo.CDODefID
            WHERE f.CDODefID = ? AND f.FieldName = ?
        """
        return self._fetch_one(query, (cdo.cdo_def_id, field_name)) or {}

    def get_all_inherited_fields_for_table(
        self,
        cdo_name: str,
        family_cdo_ids: List[int],
        new_family_mapping: Dict[str, str],
    ) -> List[Dict[str, Any]]:
        """
        Get ALL inherited fields from a CDO and its parents for table creation.

        This is used when subclassing an abstract CDO that has no table.
        Returns all persistent fields that need DB columns in the new table.

        Args:
            cdo_name: Name of the parent CDO to get fields from
            family_cdo_ids: List of CDODefIDs that are in the parent's family
            new_family_mapping: Dict mapping parent family CDO names to new CDO names

        Returns:
            List of field info dicts with all necessary attributes for XML generation
        """
        cdo = self.get_cdo_by_name(cdo_name)
        if not cdo:
            return []

        # Get all CDO IDs in inheritance chain (child first, then ancestors)
        cdo_ids = self._get_inheritance_chain(cdo.cdo_def_id)
        placeholders = ','.join(['?' for _ in cdo_ids])

        # Build CASE statement to order by inheritance depth (child first)
        # This ensures we pick the most-derived field definition when deduplicating
        case_parts = [f"WHEN f.CDODefID = {cdo_id} THEN {idx}" for idx, cdo_id in enumerate(cdo_ids)]
        inheritance_order_case = "CASE " + " ".join(case_parts) + " ELSE 999 END"

        # Get all fields from the inheritance chain
        # CRITICAL: When partitioning by FieldName for deduplication, we must consider:
        # 1. INHERITANCE DEPTH first - child CDO's field definition takes priority
        # 2. WORKSPACE SEQUENCE second - within same CDO, higher workspace sequence wins
        #
        # The inheritance order is crucial because:
        # - A child CDO may OVERRIDE a field's type (e.g., RevOfRcd type changes from
        #   RevisionedObject to the specific Revision CDO)
        # - We want the CLOSEST ancestor's version, not necessarily the highest workspace
        # - Example: BaseObject.InstanceID (workspace=40) should NOT override
        #   ElectronicProcedureBase.InstanceID (workspace=1) just because 40 > 1
        query = f"""
            WITH RankedFields AS (
                -- Rank fields by inheritance depth FIRST, then workspace sequence
                -- PARTITION BY FieldName so we get one version per field across all ancestors
                -- ORDER BY inheritance_depth ASC (child=0 first), then workspace DESC
                SELECT
                    f.*,
                    w.Sequence as WorkspaceSequence,
                    ROW_NUMBER() OVER (
                        PARTITION BY f.FieldName
                        ORDER BY {inheritance_order_case}, w.Sequence DESC
                    ) as rn
                FROM CDOFields f
                JOIN Workspace w ON f.WorkspaceCode = w.WorkspaceCode
                WHERE f.CDODefID IN ({placeholders})
            )
            SELECT
                f.FieldID,
                f.FieldName,
                f.SequenceNumber,
                f.CDODefID,
                f.IsListType,
                f.IsTypeUnique,
                f.IsDerivedUnique,
                f.WriteCurrentValue,
                f.Required,
                f.FieldDescription,
                f.DefaultValue,
                f.DefaultValueExpression,
                f.CurrentValueExpression,
                f.AllowClientToRead,
                f.AllowClientToUpdate,
                f.MinItemCount,
                f.MaxItemCount,
                f.LabelID,
                l.LabelValue as LabelText,
                f.CDOFieldUsageId,
                usage.Name as CDOFieldUsageName,
                f.ExposeToUI,
                f.ListFieldParent,
                f.ListFieldReferenced,
                f.ListFieldSequence,
                f.RetainValue,
                f.AllowROR,
                f.IsNonpersistent,
                f.Visibility,
                f.AllowSubtypes,
                f.Ownership,
                f.Serialization,
                f.Reverse,
                f.Negate,
                f.CreateOnInitialize,
                f.ProcessTextVariable,
                f.SelValMode,
                f.DBColumnID,
                col.ColumnName as DBColumnName,
                col.SQLTypeValue,
                col.PrimaryKeySequence,
                col.ColumnUsageId,
                col.PrecisionValue,
                col.Scale,
                col.ForceToUpper,
                col.ForceToLower,
                col.CaseSensitive,
                -- Get table name for the column (important for junction tables)
                col.DBTableID,
                coltbl.DBTableName as DBTableName,
                coltbl.DBTableType as DBTableTypeId,
                tbltype.Name as DBTableTypeName,
                fd.FieldDefName,
                fd.CDODefID as ObjectTypeCDOID,
                objcdo.CDOName as ObjectTypeCDOName,
                fd.CPPDataTypeID,
                dt.Name as CPPDataTypeName,
                -- Get list field reference info
                fk_field.FieldName as FKFieldName,
                fk_cdo.CDOName as FKCDOName,
                key_field.FieldName as KeyFieldName,
                key_cdo.CDOName as KeyCDOName
            FROM RankedFields f
            JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
            LEFT JOIN CDODefinition objcdo ON fd.CDODefID = objcdo.CDODefID
            LEFT JOIN Labels l ON f.LabelID = l.LabelID
            LEFT JOIN CDOFieldUsage usage ON f.CDOFieldUsageId = usage.CDOFieldUsageId
            LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
            LEFT JOIN DBTableDefinition coltbl ON col.DBTableID = coltbl.DBTableID
            LEFT JOIN DBTableType tbltype ON coltbl.DBTableType = tbltype.DBTableTypeId
            LEFT JOIN CPPDataTypes dt ON fd.CPPDataTypeID = dt.DataTypeID
            LEFT JOIN CDOFields fk_field ON f.ListFieldReferenced = fk_field.FieldID
            LEFT JOIN CDODefinition fk_cdo ON fk_field.CDODefID = fk_cdo.CDODefID
            LEFT JOIN CDOFields key_field ON f.ListFieldParent = key_field.FieldID
            LEFT JOIN CDODefinition key_cdo ON key_field.CDODefID = key_cdo.CDODefID
            WHERE f.rn = 1  -- Only take highest priority workspace version
            ORDER BY {inheritance_order_case}, f.SequenceNumber
        """
        raw_fields = self._fetch_all(query, tuple(cdo_ids))

        # Deduplicate fields by FieldName - keep the first occurrence (closest to child in inheritance)
        seen_field_names = set()
        fields = []
        for field in raw_fields:
            field_name = field.get('FieldName')
            if field_name not in seen_field_names:
                seen_field_names.add(field_name)
                fields.append(field)

        # Process fields to add family mapping info
        # IMPORTANT: For inherited fields, FieldDefinition.CDODefID points to GENERIC
        # ancestor types (like RevisionBase, BaseObject), not the specific parent types.
        # We need to check by NAME in new_family_mapping, not by ID in family_cdo_ids.
        for field in fields:
            # Check if this is an Object field that needs re-typing
            cpp_type_id = field.get('CPPDataTypeID', 0)
            old_type = field.get('ObjectTypeCDOName')  # The type name from FieldDefinition

            # Object fields (CPPDataTypeID=5) need retype if their type is in the family mapping
            if cpp_type_id == 5 and old_type and old_type in new_family_mapping:
                field['NewObjectType'] = new_family_mapping[old_type]
                field['NeedsRetype'] = True
            else:
                field['NeedsRetype'] = False

            # For list fields, map the FK and Key CDO references
            if field.get('IsListType'):
                fk_cdo = field.get('FKCDOName')
                if fk_cdo and fk_cdo in new_family_mapping:
                    field['NewFKCDOName'] = new_family_mapping[fk_cdo]
                key_cdo = field.get('KeyCDOName')
                if key_cdo and key_cdo in new_family_mapping:
                    field['NewKeyCDOName'] = new_family_mapping[key_cdo]

        return fields

    def get_field_definition_info(self, field_def_name: str) -> Optional[Dict[str, Any]]:
        """
        Get FieldDefinition info by name.

        Args:
            field_def_name: Name of the field definition

        Returns:
            Dict with field definition info or None
        """
        query = """
            SELECT
                fd.FieldDefID,
                fd.FieldDefName,
                fd.CDODefID,
                c.CDOName,
                fd.CPPDataTypeID,
                dt.CPPDataTypeName
            FROM FieldDefinitions fd
            LEFT JOIN CDODefinition c ON fd.CDODefID = c.CDODefID
            LEFT JOIN CPPDataTypes dt ON fd.CPPDataTypeID = dt.CPPDataTypeID
            WHERE fd.FieldDefName = ?
        """
        return self._fetch_one(query, (field_def_name,))

    def should_create_table(self, parent_cdo_name: str) -> bool:
        """
        Determine if a new table should be created when subclassing a CDO.

        A new table is needed when:
        1. The parent's storage_category requires a table (not None/8 or Undefined/0)
        2. AND the parent has no existing table (default_table_id = 0, meaning it's abstract)

        Args:
            parent_cdo_name: Name of the parent CDO

        Returns:
            True if a new table should be created
        """
        parent = self.get_cdo_by_name(parent_cdo_name)
        if not parent:
            return False

        # If parent already has a table, use it (don't create new)
        if parent.default_table_id != 0:
            return False

        # If storage category requires a table, we need to create one
        return parent.needs_table

    def get_table_creation_options(self, parent_cdo_name: str) -> Dict[str, Any]:
        """
        Determine table creation options when subclassing a CDO.

        Based on analysis of Opcenter Designer behavior:
        - Container flag (bit 8) blocks new table creation
        - ShopFloorData flag (bit 8192) blocks new table creation
        - If parent has no table (abstract), must create new table
        - Otherwise, user has choice to create new or share parent table

        Args:
            parent_cdo_name: Name of the parent CDO

        Returns:
            Dict with:
                - parent_has_table: bool - Whether parent has an existing table
                - parent_table_name: str - Name of parent's table (if exists)
                - must_create_table: bool - True if parent is abstract (no choice)
                - must_share_table: bool - True if blocked by Container/ShopFloorData flags
                - can_choose: bool - True if user has option to create or share
                - blocking_flags: list - Flags that block new table creation
                - child_usage_mask: int - The usage mask child will inherit
        """
        # Container and ShopFloorData flags that block new table creation
        CONTAINER_FLAG = 8
        SHOPFLOOR_DATA_FLAG = 8192

        parent = self.get_cdo_by_name(parent_cdo_name)
        if not parent:
            return {
                'parent_has_table': False,
                'parent_table_name': None,
                'must_create_table': False,
                'must_share_table': False,
                'can_choose': False,
                'blocking_flags': [],
                'child_usage_mask': 0,
                'error': f"Parent CDO '{parent_cdo_name}' not found"
            }

        parent_has_table = parent.default_table_id != 0
        parent_table_name = parent.default_table_name

        # Child inherits parent's usage mask
        child_usage_mask = parent.cdo_usage_mask

        # Check for blocking flags
        blocking_flags = []
        if child_usage_mask & CONTAINER_FLAG:
            blocking_flags.append('Container')
        if child_usage_mask & SHOPFLOOR_DATA_FLAG:
            blocking_flags.append('ShopFloorData')

        # Determine the scenarios
        if not parent_has_table and parent.needs_table:
            # Parent is abstract with storage category that needs table
            # -> MUST create new table
            return {
                'parent_has_table': False,
                'parent_table_name': None,
                'must_create_table': True,
                'must_share_table': False,
                'can_choose': False,
                'blocking_flags': [],
                'child_usage_mask': child_usage_mask,
            }
        elif not parent_has_table and not parent.needs_table:
            # Parent has no table and doesn't need one (Service CDO, etc.)
            return {
                'parent_has_table': False,
                'parent_table_name': None,
                'must_create_table': False,
                'must_share_table': False,
                'can_choose': False,
                'blocking_flags': [],
                'child_usage_mask': child_usage_mask,
            }
        elif parent_has_table and blocking_flags:
            # Parent has table AND child has blocking flags
            # -> MUST share parent table (no option)
            return {
                'parent_has_table': True,
                'parent_table_name': parent_table_name,
                'must_create_table': False,
                'must_share_table': True,
                'can_choose': False,
                'blocking_flags': blocking_flags,
                'child_usage_mask': child_usage_mask,
            }
        else:
            # Parent has table, no blocking flags
            # -> User has choice
            return {
                'parent_has_table': True,
                'parent_table_name': parent_table_name,
                'must_create_table': False,
                'must_share_table': False,
                'can_choose': True,
                'blocking_flags': [],
                'child_usage_mask': child_usage_mask,
            }
