"""
CDO (Configurable Data Object) tools for Opcenter MES codebase.

CDOs are business objects in Opcenter that can be configured to meet factory model needs.
- Data CDOs: Persistent entities like Product, Workflow, Container
- Service CDOs: Units of work like MoveIn, CollectData, ProductMaint

CDOs support inheritance and map to database tables.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class CDOTools(BaseTools):
    """Tools for working with CDO (Configurable Data Object) definitions."""

    def get_cdo(
        self,
        name: str,
        include_description: bool = True
    ) -> Optional[Dict[str, Any]]:
        """
        Get a CDO definition by name.

        Args:
            name: CDO name (e.g., 'Container', 'MoveIn', 'Product')
            include_description: Include description field (default True)

        Returns:
            CDO definition with metadata, or None if not found
        """
        query = """
            SELECT DISTINCT
                c.CDODefID as id,
                c.CDOName as cdo,
                c.CDODescription as description,
                c.ParentCDOID as parent_id,
                p.CDOName as parent_cdo,
                c.IsAbstract as is_abstract,
                c.DefaultTableID as default_table_id,
                t.DBTableName as default_table
            FROM CDODefinition c
            LEFT JOIN CDODefinition p ON c.ParentCDOID = p.CDODefID
            LEFT JOIN DBTableDefinition t ON c.DefaultTableID = t.DBTableID
            WHERE LOWER(c.CDOName) = LOWER(?)
        """

        row = self.db.fetch_one(query, (name,))
        if not row:
            return None

        result = {
            'cdo': row['cdo'],
            'parent_cdo': row['parent_cdo'],
            'is_abstract': bool(row['is_abstract']),
            'default_table': row['default_table']
        }

        if include_description:
            result['description'] = row['description']

        return self._clean(result)

    def search_cdos(
        self,
        pattern: str,
        include_description: bool = True,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 50
    ) -> List[Dict[str, Any]] | List[str]:
        """
        Search for CDOs by name or description pattern.

        Args:
            pattern: Search pattern (supports SQL LIKE wildcards)
            include_description: Also search in description field
            names_only: Return only CDO names (default False). Significantly reduces tokens.
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of matching CDO definitions, or list of CDO names if names_only=True
        """
        if '%' not in pattern and '_' not in pattern:
            pattern = f'%{pattern}%'

        # Build WHERE clause based on include_description
        if include_description:
            where_clause = "c.CDOName LIKE ? OR c.CDODescription LIKE ?"
            base_params = (pattern, pattern)
        else:
            where_clause = "c.CDOName LIKE ?"
            base_params = (pattern,)

        # Names only - return just CDO names
        if names_only:
            query = f"""
                SELECT DISTINCT c.CDOName as cdo
                FROM CDODefinition c
                WHERE {where_clause}
                ORDER BY c.CDOName
                LIMIT ? OFFSET ?
            """
            results = self.db.fetch_all(query, base_params + (limit, offset))
            return [r['cdo'] for r in results]

        # Full results
        query = f"""
            SELECT DISTINCT
                c.CDOName as cdo,
                c.CDODescription as description,
                p.CDOName as parent_cdo,
                c.IsAbstract as is_abstract
            FROM CDODefinition c
            LEFT JOIN CDODefinition p ON c.ParentCDOID = p.CDODefID
            WHERE {where_clause}
            ORDER BY c.CDOName
            LIMIT ? OFFSET ?
        """
        results = self.db.fetch_all(query, base_params + (limit, offset))

        for r in results:
            r['is_abstract'] = bool(r['is_abstract'])
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_cdo_hierarchy(self, name: str) -> Dict[str, Any]:
        """
        Get the inheritance hierarchy for a CDO.

        Args:
            name: CDO name

        Returns:
            Dictionary with 'ancestors' (parent chain) and 'children' (direct child CDOs)
        """
        cdo_info = self.db.fetch_one(
            "SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id FROM CDODefinition WHERE LOWER(CDOName) = LOWER(?)",
            (name,)
        )
        if not cdo_info:
            return {'error': f'CDO {name} not found'}

        # Get ancestors (parent chain)
        ancestors = []
        current_parent_id = cdo_info['parent_id']
        while current_parent_id:
            try:
                if int(current_parent_id) <= 0:
                    break
            except (ValueError, TypeError):
                break
            parent = self.db.fetch_one("""
                SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id
                FROM CDODefinition WHERE CDODefID = ?
            """, (current_parent_id,))
            if parent:
                ancestors.append(parent['cdo'])
                current_parent_id = parent['parent_id']
            else:
                break

        # Get direct children
        children = self.db.fetch_all("""
            SELECT DISTINCT CDOName as cdo, IsAbstract as is_abstract
            FROM CDODefinition
            WHERE ParentCDOID = ?
            ORDER BY CDOName
        """, (cdo_info['id'],))

        for c in children:
            c['is_abstract'] = bool(c['is_abstract'])

        return self._clean({
            'cdo': cdo_info['cdo'],
            'ancestors': ancestors,
            'child_cdos': [c['cdo'] for c in children],
            'depth': len(ancestors)
        })

    def get_cdo_fields(
        self,
        name: str,
        include_inherited: bool = False,
        fields_only: bool = False,
        include_methods: bool = True
    ) -> List[Dict[str, Any]]:
        """
        Get all fields of a CDO.

        Fields are data elements associated with a CDO. They can be:
        - Simple types: String, Integer, Decimal, Boolean, Timestamp
        - Complex types: Object (reference to another CDO)
        - Scalar or List

        Args:
            name: CDO name
            include_inherited: Include fields from parent CDOs
            fields_only: Return only field name, type, is_list, is_inherited (default False).
                        Significantly reduces tokens by omitting descriptions, DB mappings, constraints.
            include_methods: Include event/method bindings for each field (default True).
                           Shows which CLFs are triggered by field events like OnGetValue, SelectValuesEx, etc.

        Returns:
            List of field definitions with types, metadata, and optional method bindings
        """
        cdo_info = self.db.fetch_one(
            "SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id FROM CDODefinition WHERE LOWER(CDOName) = LOWER(?)",
            (name,)
        )
        if not cdo_info:
            return []

        cdo_ids = [cdo_info['id']]

        if include_inherited:
            current_parent_id = cdo_info['parent_id']
            while current_parent_id:
                try:
                    if int(current_parent_id) <= 0:
                        break
                except (ValueError, TypeError):
                    break
                cdo_ids.append(current_parent_id)
                parent = self.db.fetch_one(
                    "SELECT ParentCDOID FROM CDODefinition WHERE CDODefID = ?",
                    (current_parent_id,)
                )
                current_parent_id = parent['ParentCDOID'] if parent else None

        placeholders = ','.join('?' * len(cdo_ids))

        # Get field-level event mappings if requested
        field_methods = {}
        if include_methods:
            # Query for field-level events on this CDO
            # CallerID references the FieldID where the event is defined, which may be
            # in a parent CDO. We join through field name to map back to current CDO's fields.
            methods_query = f"""
                SELECT
                    current_field.FieldName,
                    e.Name as event,
                    em.Name as method,
                    clf.CLFName as clf
                FROM CLFEventMap em
                JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID AND e.CallerType = 2
                JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                JOIN CDOFields source_field ON em.CallerID = source_field.FieldID
                JOIN CDOFields current_field ON current_field.FieldName = source_field.FieldName
                    AND current_field.CDODefID IN ({placeholders})
                WHERE em.CDODefID IN ({placeholders})
                ORDER BY current_field.FieldName, e.Name
            """
            # Pass cdo_ids twice - once for current_field, once for em.CDODefID
            method_results = self.db.fetch_all(methods_query, tuple(cdo_ids) + tuple(cdo_ids))

            # Group methods by field name
            for m in method_results:
                field_name = m['FieldName']
                if field_name not in field_methods:
                    field_methods[field_name] = []
                # Avoid duplicates
                method_entry = {
                    'event': m['event'],
                    'method': m['method'],
                    'clf': m['clf']
                }
                if method_entry not in field_methods[field_name]:
                    field_methods[field_name].append(method_entry)

        # Minimal query for fields_only - just name, type, and inheritance info
        if fields_only:
            query = f"""
                SELECT DISTINCT
                    f.FieldName as field,
                    cdo.CDOName as owner_cdo,
                    dt.Name as data_type,
                    ref_cdo.CDOName as referenced_cdo,
                    f.IsListType as is_list
                FROM CDOFields f
                JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
                LEFT JOIN CPPDataTypes dt ON f.CPPDataTypeID = dt.DataTypeID
                LEFT JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
                LEFT JOIN CDODefinition ref_cdo ON fd.CDODefID = ref_cdo.CDODefID
                WHERE f.CDODefID IN ({placeholders})
                ORDER BY cdo.CDOName, f.SequenceNumber
            """

            results = self.db.fetch_all(query, tuple(cdo_ids))

            for r in results:
                is_list = bool(r['is_list'])
                # Build type string
                if r['referenced_cdo']:
                    r['type'] = f"{r['referenced_cdo']}{'[]' if is_list else ''}"
                elif r['data_type']:
                    r['type'] = f"{r['data_type']}{'[]' if is_list else ''}"
                else:
                    r['type'] = 'Unknown'

                r['is_list'] = is_list
                r['is_inherited'] = r['owner_cdo'] != name

                # Add methods if available
                if include_methods and r['field'] in field_methods:
                    r['methods'] = field_methods[r['field']]

                # Remove intermediate fields
                del r['data_type']
                del r['referenced_cdo']
                del r['owner_cdo']

            return self._clean(results)

        # Full query with all metadata
        query = f"""
            SELECT DISTINCT
                f.FieldName as field,
                f.FieldDescription as description,
                cdo.CDOName as owner_cdo,
                dt.Name as data_type,
                ref_cdo.CDOName as referenced_cdo,
                fd.FieldDefName as field_def,
                f.IsListType as is_list,
                f.DefaultValue as default_value,
                f.Required as required,
                f.AllowClientToRead as allow_read,
                f.AllowClientToUpdate as allow_update,
                f.IsNonpersistent as is_nonpersistent,
                col.ColumnName as db_column,
                tbl.DBTableName as db_table
            FROM CDOFields f
            JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
            LEFT JOIN CPPDataTypes dt ON f.CPPDataTypeID = dt.DataTypeID
            LEFT JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
            LEFT JOIN CDODefinition ref_cdo ON fd.CDODefID = ref_cdo.CDODefID
            LEFT JOIN DBColumns col ON f.DBColumnID = col.DBColumnID
            LEFT JOIN DBTableDefinition tbl ON f.DBTableID = tbl.DBTableID
            WHERE f.CDODefID IN ({placeholders})
            ORDER BY cdo.CDOName, f.SequenceNumber
        """

        results = self.db.fetch_all(query, tuple(cdo_ids))

        for r in results:
            r['is_list'] = bool(r['is_list'])
            r['required'] = bool(r['required'])
            r['allow_read'] = bool(r['allow_read'])
            r['allow_update'] = bool(r['allow_update'])
            r['is_nonpersistent'] = bool(r['is_nonpersistent'])
            r['is_inherited'] = r['owner_cdo'] != name
            r['description'] = self._format_description(r['description'])

            # Build a clear type string
            if r['referenced_cdo']:
                r['type'] = f"{r['referenced_cdo']}{'[]' if r['is_list'] else ''}"
            elif r['data_type']:
                r['type'] = f"{r['data_type']}{'[]' if r['is_list'] else ''}"
            else:
                r['type'] = 'Unknown'

            # Add methods if available
            if include_methods and r['field'] in field_methods:
                r['methods'] = field_methods[r['field']]

        return self._clean(results)

    def get_cdo_methods(
        self,
        name: str,
        include_inherited: bool = False,
        include_field_methods: bool = False
    ) -> List[Dict[str, Any]]:
        """
        Get all methods attached to a CDO via event mappings.

        Methods are delegates that reference CLFs. They can be:
        - Triggered by events (system-defined like Validate, Initialize)
        - Called directly from client applications or other CLFs

        Args:
            name: CDO name
            include_inherited: Include methods from parent CDOs
            include_field_methods: Include field-level methods (default False).
                                  If True, returns both CDO and field methods with 'field' indicator.
                                  If False, returns only CDO-level methods.

        Returns:
            List of methods with event bindings and CLF references.
            Each method includes 'method_type' ('cdo' or 'field') and 'field' name if field-level.
        """
        cdo_info = self.db.fetch_one(
            "SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id FROM CDODefinition WHERE LOWER(CDOName) = LOWER(?)",
            (name,)
        )
        if not cdo_info:
            return []

        # Build list of CDO IDs to query
        cdo_ids = [(cdo_info['id'], cdo_info['cdo'])]

        if include_inherited:
            current_parent_id = cdo_info['parent_id']
            while current_parent_id:
                try:
                    if int(current_parent_id) <= 0:
                        break
                except (ValueError, TypeError):
                    break
                parent = self.db.fetch_one(
                    "SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id FROM CDODefinition WHERE CDODefID = ?",
                    (current_parent_id,)
                )
                if parent:
                    cdo_ids.append((parent['id'], parent['cdo']))
                    current_parent_id = parent['parent_id']
                else:
                    break

        all_results = []
        for cdo_id, cdo_name in cdo_ids:
            # Build query based on include_field_methods
            if include_field_methods:
                # Include both CDO-level and field-level methods
                query = """
                    SELECT DISTINCT
                        e.Name as event,
                        em.Name as method,
                        clf.CLFName as clf,
                        clf.CLFDescription as description,
                        ct.Name as clf_type,
                        em.IsHidden as is_hidden,
                        e.CallerType as caller_type,
                        CASE WHEN e.CallerType = 2 THEN f.FieldName ELSE NULL END as field
                    FROM CLFEventMap em
                    JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                    JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                    LEFT JOIN CLFTypes ct ON clf.CLFType = ct.CLFTypeID
                    LEFT JOIN CDOFields f ON em.CallerID = f.FieldID AND e.CallerType = 2
                    WHERE em.CDODefID = ?
                    ORDER BY e.CallerType, e.Name, em.Name
                """
            else:
                # Only CDO-level methods (CallerType = 1)
                query = """
                    SELECT DISTINCT
                        e.Name as event,
                        em.Name as method,
                        clf.CLFName as clf,
                        clf.CLFDescription as description,
                        ct.Name as clf_type,
                        em.IsHidden as is_hidden,
                        1 as caller_type,
                        NULL as field
                    FROM CLFEventMap em
                    JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                    JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                    LEFT JOIN CLFTypes ct ON clf.CLFType = ct.CLFTypeID
                    WHERE em.CDODefID = ? AND e.CallerType = 1
                    ORDER BY e.Name, em.Name
                """

            results = self.db.fetch_all(query, (cdo_id,))

            for r in results:
                r['is_hidden'] = bool(r['is_hidden'])
                r['description'] = self._format_description(r['description'])
                r['defined_on_cdo'] = cdo_name
                r['is_inherited'] = cdo_name != name
                r['method_type'] = 'cdo' if r['caller_type'] == 1 else 'field'
                del r['caller_type']  # Remove internal field

            all_results.extend(results)

        # Sort by method_type (cdo first), then event name, then method name
        all_results.sort(key=lambda x: (0 if x['method_type'] == 'cdo' else 1, x['event'], x['method']))

        return self._clean(all_results)

    def get_cdos_by_table(self, table_name: str) -> List[Dict[str, Any]]:
        """
        Find all CDOs that map to a specific database table.

        Args:
            table_name: Database table name

        Returns:
            List of CDOs using this table
        """
        query = """
            SELECT DISTINCT
                c.CDOName as cdo,
                c.CDODescription as description,
                p.CDOName as parent_cdo
            FROM CDODefinition c
            JOIN DBTableDefinition t ON c.DefaultTableID = t.DBTableID
            LEFT JOIN CDODefinition p ON c.ParentCDOID = p.CDODefID
            WHERE t.DBTableName = ?
            ORDER BY c.CDOName
        """
        results = self.db.fetch_all(query, (table_name,))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_abstract_cdos(self, offset: int = 0, limit: int = 100) -> List[Dict[str, Any]]:
        """
        Get all abstract CDOs.

        Abstract CDOs serve as base definitions that cannot be instantiated directly.

        Args:
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of abstract CDO definitions
        """
        query = """
            SELECT DISTINCT
                c.CDOName as cdo,
                c.CDODescription as description,
                p.CDOName as parent_cdo,
                (SELECT COUNT(*) FROM CDODefinition ch WHERE ch.ParentCDOID = c.CDODefID) as child_count
            FROM CDODefinition c
            LEFT JOIN CDODefinition p ON c.ParentCDOID = p.CDODefID
            WHERE c.IsAbstract = 1
            ORDER BY c.CDOName
            LIMIT ? OFFSET ?
        """
        results = self.db.fetch_all(query, (limit, offset))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_root_cdos(self) -> List[Dict[str, Any]]:
        """
        Get all root CDOs (CDOs with no parent).

        Root CDOs are the top of the inheritance hierarchy.

        Returns:
            List of root CDO definitions
        """
        query = """
            SELECT DISTINCT
                c.CDOName as cdo,
                c.CDODescription as description,
                c.IsAbstract as is_abstract,
                (SELECT COUNT(*) FROM CDODefinition ch WHERE ch.ParentCDOID = c.CDODefID) as child_count
            FROM CDODefinition c
            WHERE c.ParentCDOID = 0 OR c.ParentCDOID IS NULL
            ORDER BY c.CDOName
        """
        results = self.db.fetch_all(query)

        for r in results:
            r['is_abstract'] = bool(r['is_abstract'])
            r['description'] = self._format_description(r['description'])

        return self._clean(results)
