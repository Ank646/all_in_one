"""
Database schema tools for Opcenter MES codebase.

Tools for exploring database tables, columns, and indexes
that back the CDO (class) definitions.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class DatabaseSchemaTools(BaseTools):
    """Tools for working with database schema definitions."""

    def get_table_schema(
        self,
        table_name: str,
        include_columns: bool = True,
        include_indexes: bool = True,
        columns_full: bool = True,
        indexes_full: bool = True
    ) -> Optional[Dict[str, Any]]:
        """
        Get complete table schema including columns and indexes.

        Args:
            table_name: Database table name
            include_columns: Include column definitions (default True)
            include_indexes: Include index definitions (default True)
            columns_full: Include full column details - description, precision, scale, usage (default True).
                         When False, returns only: name, sql_type, is_primary_key
            indexes_full: Include full index details - description, columns list (default True).
                         When False, returns only: name, is_unique, is_disabled

        Returns:
            Table definition with optionally columns and indexes
        """
        table_query = """
            SELECT
                t.DBTableID as id,
                t.DBTableName as name,
                t.DBTableDescription as description,
                tt.Name as type,
                c.DBCategoryDescription as category,
                t.Propagate as propagate,
                t.ChangeCount as change_count
            FROM DBTableDefinition t
            LEFT JOIN DBTableType tt ON t.DBTableType = tt.DBTableTypeID
            LEFT JOIN DBCategories c ON t.DBCategoryID = c.DBCategoryID
            WHERE t.DBTableName = ?
        """

        table = self.db.fetch_one(table_query, (table_name,))
        if not table:
            return None

        result = {
            'name': table['name'],
            'description': table['description'],
            'type': table['type'],
            'category': table['category'],
            'propagate': bool(table['propagate']),
            'change_count': table['change_count']
        }

        # Get columns
        if include_columns:
            if columns_full:
                columns_query = """
                    SELECT
                        c.ColumnSequence as sequence,
                        c.ColumnName as name,
                        c.ColumnDescription as description,
                        st.SQLType as sql_type,
                        c.PrimaryKeySequence as pk_sequence,
                        c.PrecisionValue as precision,
                        c.Scale as scale,
                        c.ForceToUpper as force_upper,
                        c.CaseSensitive as case_sensitive,
                        cu.Name as usage
                    FROM DBColumns c
                    LEFT JOIN SQLDataTypes st ON c.SQLTypeValue = st.SQLTypeValue
                    LEFT JOIN DBColumnUsage cu ON c.ColumnUsageId = cu.DBColumnUsageId
                    WHERE c.DBTableID = ?
                    ORDER BY c.ColumnSequence
                """
                columns = self.db.fetch_all(columns_query, (table['id'],))

                for col in columns:
                    pk_seq = col['pk_sequence']
                    col['is_primary_key'] = pk_seq is not None
                    try:
                        col['is_primary_key'] = col['is_primary_key'] and int(pk_seq) > 0
                    except (ValueError, TypeError):
                        pass
                    col['force_upper'] = bool(col['force_upper'])
                    col['case_sensitive'] = bool(col['case_sensitive'])
                    col['description'] = self._format_description(col['description'])
                    del col['pk_sequence']
            else:
                # Minimal column info
                columns_query = """
                    SELECT
                        c.ColumnName as name,
                        st.SQLType as sql_type,
                        c.PrimaryKeySequence as pk_sequence
                    FROM DBColumns c
                    LEFT JOIN SQLDataTypes st ON c.SQLTypeValue = st.SQLTypeValue
                    WHERE c.DBTableID = ?
                    ORDER BY c.ColumnSequence
                """
                columns = self.db.fetch_all(columns_query, (table['id'],))

                for col in columns:
                    pk_seq = col['pk_sequence']
                    col['is_primary_key'] = pk_seq is not None
                    try:
                        col['is_primary_key'] = col['is_primary_key'] and int(pk_seq) > 0
                    except (ValueError, TypeError):
                        pass
                    del col['pk_sequence']

            result['columns'] = columns
            result['column_count'] = len(columns)

        # Get indexes
        if include_indexes:
            indexes_query = """
                SELECT
                    i.DBIndexID as idx_id,
                    i.DBIndexName as name,
                    i.DBIndexDescription as description,
                    i.IsUnique as is_unique,
                    i.IsDisable as is_disabled
                FROM DBIndexDefinition i
                WHERE i.DBTableDefId = ?
                ORDER BY i.DBIndexName
            """
            indexes = self.db.fetch_all(indexes_query, (table['id'],))

            for idx in indexes:
                idx['is_unique'] = bool(idx['is_unique'])
                idx['is_disabled'] = bool(idx['is_disabled'])

                if indexes_full:
                    # Get index columns
                    idx_cols_query = """
                        SELECT
                            c.ColumnName as column,
                            CASE WHEN e.SortOrder = 0 THEN 'ASC' ELSE 'DESC' END as sort
                        FROM DBIndexEntries e
                        JOIN DBColumns c ON e.DBColumnId = c.DBColumnID
                        WHERE e.DBIndexID = ?
                        ORDER BY e.Sequence
                    """
                    idx['columns'] = self.db.fetch_all(idx_cols_query, (idx['idx_id'],))
                else:
                    # Remove description in minimal mode
                    del idx['description']

                del idx['idx_id']  # Remove internal id

            result['indexes'] = indexes
            result['index_count'] = len(indexes)

        return self._clean(result)

    def search_tables(
        self,
        pattern: str,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 50
    ) -> List[Dict[str, Any]] | List[str]:
        """
        Search for tables by name or description.

        Args:
            pattern: Search pattern (supports SQL LIKE wildcards)
            names_only: Return only table names (default False). Significantly reduces tokens.
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of matching table definitions, or list of table names if names_only=True
        """
        if '%' not in pattern and '_' not in pattern:
            pattern = f'%{pattern}%'

        # Names only - return just table names
        if names_only:
            query = """
                SELECT DISTINCT t.DBTableName as name
                FROM DBTableDefinition t
                WHERE t.DBTableName LIKE ? OR t.DBTableDescription LIKE ?
                ORDER BY t.DBTableName
                LIMIT ? OFFSET ?
            """
            results = self.db.fetch_all(query, (pattern, pattern, limit, offset))
            return [r['name'] for r in results]

        # Full results
        query = """
            SELECT
                t.DBTableName as name,
                t.DBTableDescription as description,
                tt.Name as type,
                c.DBCategoryDescription as category,
                (SELECT COUNT(*) FROM DBColumns WHERE DBTableID = t.DBTableID) as column_count
            FROM DBTableDefinition t
            LEFT JOIN DBTableType tt ON t.DBTableType = tt.DBTableTypeID
            LEFT JOIN DBCategories c ON t.DBCategoryID = c.DBCategoryID
            WHERE t.DBTableName LIKE ? OR t.DBTableDescription LIKE ?
            ORDER BY t.DBTableName
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, (pattern, pattern, limit, offset))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_cdo_to_table_mapping(self, class_name: str) -> Optional[Dict[str, Any]]:
        """
        Get the database table mapping for a class.

        Args:
            class_name: Class/CDO name

        Returns:
            Mapping information including table details
        """
        query = """
            SELECT
                cdo.CDOName as class,
                cdo.CDODescription as class_description,
                t.DBTableName as table_name,
                t.DBTableDescription as table_description
            FROM CDODefinition cdo
            LEFT JOIN DBTableDefinition t ON cdo.DefaultTableID = t.DBTableID
            WHERE cdo.CDOName = ?
        """

        result = self.db.fetch_one(query, (class_name,))

        if result and result['table_name']:
            field_mappings = """
                SELECT
                    f.FieldName as field,
                    c.ColumnName as column,
                    dt.Name as data_type,
                    st.SQLType as sql_type
                FROM CDOFields f
                JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
                JOIN DBColumns c ON f.DBColumnID = c.DBColumnID
                LEFT JOIN CPPDataTypes dt ON f.CPPDataTypeID = dt.DataTypeID
                LEFT JOIN SQLDataTypes st ON c.SQLTypeValue = st.SQLTypeValue
                WHERE cdo.CDOName = ? AND f.DBColumnID IS NOT NULL
                ORDER BY f.SequenceNumber
            """
            result['field_mappings'] = self.db.fetch_all(field_mappings, (class_name,))

        return self._clean(result)

    def get_field_to_column_mapping(self, class_name: str, field_name: str) -> Optional[Dict[str, Any]]:
        """
        Get the database column mapping for a specific class field.

        Args:
            class_name: Class/CDO name
            field_name: Field name

        Returns:
            Detailed mapping information
        """
        query = """
            SELECT
                cdo.CDOName as class,
                f.FieldName as field,
                f.FieldDescription as field_description,
                dt.Name as data_type,
                t.DBTableName as table_name,
                c.ColumnName as column,
                c.ColumnDescription as column_description,
                st.SQLType as sql_type,
                c.PrecisionValue as precision,
                c.Scale as scale,
                c.PrimaryKeySequence as pk_sequence,
                c.ForceToUpper as force_upper,
                c.CaseSensitive as case_sensitive
            FROM CDOFields f
            JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
            LEFT JOIN DBColumns c ON f.DBColumnID = c.DBColumnID
            LEFT JOIN DBTableDefinition t ON f.DBTableID = t.DBTableID
            LEFT JOIN CPPDataTypes dt ON f.CPPDataTypeID = dt.DataTypeID
            LEFT JOIN SQLDataTypes st ON c.SQLTypeValue = st.SQLTypeValue
            WHERE cdo.CDOName = ? AND f.FieldName = ?
        """

        result = self.db.fetch_one(query, (class_name, field_name))

        if result:
            pk_seq = result['pk_sequence']
            result['is_primary_key'] = pk_seq is not None
            try:
                result['is_primary_key'] = result['is_primary_key'] and int(pk_seq) > 0
            except (ValueError, TypeError):
                pass
            result['force_upper'] = bool(result['force_upper'])
            result['case_sensitive'] = bool(result['case_sensitive'])
            del result['pk_sequence']

        return self._clean(result)

    def get_table_types(self) -> List[Dict[str, Any]]:
        """
        Get all database table types.

        Returns:
            List of table types
        """
        query = """
            SELECT
                Name as name,
                Description as description,
                (SELECT COUNT(*) FROM DBTableDefinition WHERE DBTableType = DBTableTypeID) as table_count
            FROM DBTableType
            ORDER BY DBTableTypeID
        """
        return self._clean(self.db.fetch_all(query))

    def get_table_categories(self) -> List[str]:
        """
        Get all database table categories.

        Returns:
            List of category names
        """
        query = "SELECT DBCategoryDescription as name FROM DBCategories ORDER BY DBCategoryID"
        results = self.db.fetch_all(query)
        return [r['name'] for r in results]

    def get_tables_by_category(self, category_name: str, offset: int = 0, limit: int = 100) -> List[Dict[str, Any]]:
        """
        Get all tables in a specific category.

        Args:
            category_name: Category name/description
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of tables in the category
        """
        query = """
            SELECT
                t.DBTableName as name,
                t.DBTableDescription as description,
                tt.Name as type,
                (SELECT COUNT(*) FROM DBColumns WHERE DBTableID = t.DBTableID) as column_count
            FROM DBTableDefinition t
            JOIN DBCategories c ON t.DBCategoryID = c.DBCategoryID
            LEFT JOIN DBTableType tt ON t.DBTableType = tt.DBTableTypeID
            WHERE c.DBCategoryDescription LIKE ?
            ORDER BY t.DBTableName
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, (f'%{category_name}%', limit, offset))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_column_usages(self) -> List[Dict[str, Any]]:
        """
        Get all column usage types.

        Returns:
            List of column usage definitions
        """
        query = """
            SELECT
                Name as name,
                Description as description
            FROM DBColumnUsage
            ORDER BY DBColumnUsageId
        """
        return self._clean(self.db.fetch_all(query))
