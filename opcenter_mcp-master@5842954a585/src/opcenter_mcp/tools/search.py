"""
Search and architecture tools for Opcenter MES codebase.

General search, statistics, and architecture visualization tools for
exploring CDOs, CLFs, Functions, Queries, and Database Tables.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class SearchTools(BaseTools):
    """Tools for searching and exploring the Opcenter codebase architecture."""

    def global_search(
        self,
        keyword: str,
        entity_types: Optional[List[str]] = None,
        count_only: bool = False,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 20
    ) -> Dict[str, Any]:
        """
        Search across all Opcenter entity types for a keyword.

        Args:
            keyword: Search keyword
            entity_types: Filter by types:
                - 'cdo': CDO names and descriptions
                - 'clf': CLF names and descriptions
                - 'clf_content': Search within CLF code (ValueExpression in function parameters)
                - 'function': Function names and descriptions
                - 'query': Query names and descriptions
                - 'query_content': Search within query SQL text
                - 'table': Table names and descriptions
            count_only: Return only counts per category (default False). Most token-efficient.
            names_only: Return only names per category (default False). Reduces tokens significantly.
            offset: Number of results to skip per entity type (for pagination)
            limit: Maximum results per entity type

        Returns:
            Search results grouped by entity type (counts, names, or full results)
        """
        # Only check for % as indicator of custom pattern
        # Underscore is common in names (TI_RackIn_E009) so don't treat as wildcard
        if '%' not in keyword:
            pattern = f'%{keyword}%'
        else:
            pattern = keyword

        all_types = ['cdo', 'clf', 'clf_content', 'function', 'query', 'query_content', 'table']
        types_to_search = entity_types if entity_types else all_types

        results = {}

        # COUNT ONLY MODE - most token efficient
        if count_only:
            if 'cdo' in types_to_search:
                results['cdos'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT CDOName) FROM CDODefinition
                    WHERE CDOName LIKE ? OR CDODescription LIKE ?
                """, (pattern, pattern))

            if 'clf' in types_to_search:
                results['clfs'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT CLFName) FROM CLFDefinition
                    WHERE CLFName LIKE ? OR CLFDescription LIKE ?
                """, (pattern, pattern))

            if 'function' in types_to_search:
                results['functions'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT Name) FROM FunctionDefinition
                    WHERE Name LIKE ? OR Description LIKE ?
                """, (pattern, pattern))

            if 'query' in types_to_search:
                results['queries'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT Name) FROM QueryDef
                    WHERE Name LIKE ? OR Description LIKE ?
                """, (pattern, pattern))

            if 'table' in types_to_search:
                results['tables'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT DBTableName) FROM DBTableDefinition
                    WHERE DBTableName LIKE ? OR DBTableDescription LIKE ?
                """, (pattern, pattern))

            if 'clf_content' in types_to_search:
                results['clf_content'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT A.CLFName)
                    FROM CLFDefinition A
                    JOIN CLFFunctions B ON A.CLFId = B.CLFId
                    JOIN CLFFunParm C ON B.CLFFunctionId = C.CLFFunctionId
                    WHERE C.ValueExpression LIKE ?
                """, (pattern,))

            if 'query_content' in types_to_search:
                results['query_content'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT Q.Name)
                    FROM QueryDef Q
                    JOIN QueryText T ON Q.QueryDefID = T.QueryDefID
                    WHERE T.QueryText LIKE ?
                """, (pattern,))

            results['total'] = sum(v for v in results.values() if isinstance(v, int))
            return results

        # NAMES ONLY MODE - reduced tokens
        if names_only:
            if 'cdo' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT CDOName as name FROM CDODefinition
                    WHERE CDOName LIKE ? OR CDODescription LIKE ?
                    ORDER BY CDOName LIMIT ? OFFSET ?
                """, (pattern, pattern, limit, offset))
                results['cdos'] = [r['name'] for r in rows]

            if 'clf' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT CLFName as name FROM CLFDefinition
                    WHERE CLFName LIKE ? OR CLFDescription LIKE ?
                    ORDER BY CLFName LIMIT ? OFFSET ?
                """, (pattern, pattern, limit, offset))
                results['clfs'] = [r['name'] for r in rows]

            if 'function' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT Name as name FROM FunctionDefinition
                    WHERE Name LIKE ? OR Description LIKE ?
                    ORDER BY Name LIMIT ? OFFSET ?
                """, (pattern, pattern, limit, offset))
                results['functions'] = [r['name'] for r in rows]

            if 'query' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT Name as name FROM QueryDef
                    WHERE Name LIKE ? OR Description LIKE ?
                    ORDER BY Name LIMIT ? OFFSET ?
                """, (pattern, pattern, limit, offset))
                results['queries'] = [r['name'] for r in rows]

            if 'table' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT DBTableName as name FROM DBTableDefinition
                    WHERE DBTableName LIKE ? OR DBTableDescription LIKE ?
                    ORDER BY DBTableName LIMIT ? OFFSET ?
                """, (pattern, pattern, limit, offset))
                results['tables'] = [r['name'] for r in rows]

            if 'clf_content' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT A.CLFName as name
                    FROM CLFDefinition A
                    JOIN CLFFunctions B ON A.CLFId = B.CLFId
                    JOIN CLFFunParm C ON B.CLFFunctionId = C.CLFFunctionId
                    WHERE C.ValueExpression LIKE ?
                    ORDER BY A.CLFName LIMIT ? OFFSET ?
                """, (pattern, limit, offset))
                results['clf_content'] = [r['name'] for r in rows]

            if 'query_content' in types_to_search:
                rows = self.db.fetch_all("""
                    SELECT DISTINCT Q.Name as name
                    FROM QueryDef Q
                    JOIN QueryText T ON Q.QueryDefID = T.QueryDefID
                    WHERE T.QueryText LIKE ?
                    ORDER BY Q.Name LIMIT ? OFFSET ?
                """, (pattern, limit, offset))
                results['query_content'] = [r['name'] for r in rows]

            results['total_results'] = sum(len(v) for v in results.values() if isinstance(v, list))
            return results

        # FULL RESULTS MODE - default
        if 'cdo' in types_to_search:
            results['cdos'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT CDOName as cdo, CDODescription as description
                FROM CDODefinition
                WHERE CDOName LIKE ? OR CDODescription LIKE ?
                ORDER BY CDOName LIMIT ? OFFSET ?
            """, (pattern, pattern, limit, offset)))

        if 'clf' in types_to_search:
            results['clfs'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT c.CLFName as clf, c.CLFDescription as description, ct.Name as clf_type
                FROM CLFDefinition c
                LEFT JOIN CLFTypes ct ON c.CLFType = ct.CLFTypeID
                WHERE c.CLFName LIKE ? OR c.CLFDescription LIKE ?
                ORDER BY c.CLFName LIMIT ? OFFSET ?
            """, (pattern, pattern, limit, offset)))

        if 'function' in types_to_search:
            results['functions'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT Name as function, Description as description
                FROM FunctionDefinition
                WHERE Name LIKE ? OR Description LIKE ?
                ORDER BY Name LIMIT ? OFFSET ?
            """, (pattern, pattern, limit, offset)))

        if 'query' in types_to_search:
            results['queries'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT Name as query, Description as description
                FROM QueryDef
                WHERE Name LIKE ? OR Description LIKE ?
                ORDER BY Name LIMIT ? OFFSET ?
            """, (pattern, pattern, limit, offset)))

        if 'table' in types_to_search:
            results['tables'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT DBTableName as table_name, DBTableDescription as description
                FROM DBTableDefinition
                WHERE DBTableName LIKE ? OR DBTableDescription LIKE ?
                ORDER BY DBTableName LIMIT ? OFFSET ?
            """, (pattern, pattern, limit, offset)))

        if 'clf_content' in types_to_search:
            results['clf_content'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT
                    A.CLFName as clf,
                    D.Name as function_name,
                    C.ValueExpression as matched_expression,
                    B.Sequence as sequence
                FROM CLFDefinition A
                JOIN CLFFunctions B ON A.CLFId = B.CLFId
                JOIN CLFFunParm C ON B.CLFFunctionId = C.CLFFunctionId
                JOIN FunctionDefinition D ON B.FunctionId = D.FunctionId
                WHERE C.ValueExpression LIKE ?
                ORDER BY A.CLFName, B.Sequence
                LIMIT ? OFFSET ?
            """, (pattern, limit, offset)))

        if 'query_content' in types_to_search:
            results['query_content'] = self._clean(self.db.fetch_all("""
                SELECT DISTINCT
                    Q.Name as query,
                    T.QueryText as matched_sql
                FROM QueryDef Q
                JOIN QueryText T ON Q.QueryDefID = T.QueryDefID
                WHERE T.QueryText LIKE ?
                ORDER BY Q.Name
                LIMIT ? OFFSET ?
            """, (pattern, limit, offset)))

        # Format descriptions
        for category in results.values():
            if isinstance(category, list):
                for item in category:
                    if 'description' in item:
                        item['description'] = self._format_description(item['description'])

        results['total_results'] = sum(len(v) for v in results.values() if isinstance(v, list))

        return results

    def get_statistics(self) -> Dict[str, Any]:
        """
        Get overall Opcenter codebase statistics.

        Returns:
            Counts and statistics for CDOs, CLFs, Fields, Functions, Events, and Database entities
        """
        stats = {}

        stats['cdos'] = {
            'total': self.db.fetch_scalar("SELECT COUNT(*) FROM CDODefinition"),
            'abstract': self.db.fetch_scalar("SELECT COUNT(*) FROM CDODefinition WHERE IsAbstract = 1"),
            'root_cdos': self.db.fetch_scalar(
                "SELECT COUNT(*) FROM CDODefinition WHERE ParentCDOID = 0 OR ParentCDOID IS NULL"
            )
        }

        stats['fields'] = {
            'total': self.db.fetch_scalar("SELECT COUNT(*) FROM CDOFields"),
            'required': self.db.fetch_scalar("SELECT COUNT(*) FROM CDOFields WHERE Required = 1"),
            'list_types': self.db.fetch_scalar("SELECT COUNT(*) FROM CDOFields WHERE IsListType = 1")
        }

        stats['clfs'] = {
            'total': self.db.fetch_scalar("SELECT COUNT(*) FROM CLFDefinition"),
            'by_type': self._clean(self.db.fetch_all("""
                SELECT ct.Name as clf_type, COUNT(*) as count
                FROM CLFDefinition c
                JOIN CLFTypes ct ON c.CLFType = ct.CLFTypeID
                GROUP BY ct.Name ORDER BY count DESC
            """))
        }

        stats['functions'] = {
            'total': self.db.fetch_scalar("SELECT COUNT(*) FROM FunctionDefinition"),
            'total_calls_in_clfs': self.db.fetch_scalar("SELECT COUNT(*) FROM CLFFunctions"),
            'total_parameters': self.db.fetch_scalar("SELECT COUNT(*) FROM CLFFunParm")
        }

        stats['events'] = {
            'total_event_types': self.db.fetch_scalar("SELECT COUNT(*) FROM CLFEvents"),
            'total_event_mappings': self.db.fetch_scalar("SELECT COUNT(*) FROM CLFEventMap")
        }

        stats['database'] = {
            'tables': self.db.fetch_scalar("SELECT COUNT(*) FROM DBTableDefinition"),
            'columns': self.db.fetch_scalar("SELECT COUNT(*) FROM DBColumns"),
            'indexes': self.db.fetch_scalar("SELECT COUNT(*) FROM DBIndexDefinition")
        }

        stats['queries'] = {
            'total': self.db.fetch_scalar("SELECT COUNT(*) FROM QueryDef"),
            'total_parameters': self.db.fetch_scalar("SELECT COUNT(*) FROM QueryParms")
        }

        return stats

    def get_cdo_inheritance_tree(
        self,
        root_cdo: Optional[str] = None,
        max_depth: int = 2
    ) -> Dict[str, Any]:
        """
        Build a CDO inheritance tree from a root CDO.

        CDOs support inheritance, with child CDOs inheriting fields and methods from parents.

        NOTE: Start with max_depth=1 or 2 to get overview, then call again
        with specific root_cdo to explore branches of interest.

        Args:
            root_cdo: Starting CDO (defaults to BaseObject)
            max_depth: Maximum depth (default 2, keep low to save tokens)

        Returns:
            Tree structure: {cdo, child_cdos: [{cdo, child_cdos: [...]}]}
        """
        def build_tree(cdo_id: int, cdo_name: str, depth: int) -> Dict[str, Any]:
            children = self.db.fetch_all("""
                SELECT DISTINCT CDODefID as id, CDOName as cdo
                FROM CDODefinition WHERE ParentCDOID = ?
                ORDER BY CDOName
            """, (cdo_id,))

            node = {'cdo': cdo_name}

            if depth >= max_depth:
                if children:
                    node['more'] = len(children)  # indicates truncated children
            else:
                if children:
                    node['child_cdos'] = [
                        build_tree(c['id'], c['cdo'], depth + 1) for c in children
                    ]

            return node

        # Find root
        if root_cdo:
            root = self.db.fetch_one(
                "SELECT CDODefID as id, CDOName as cdo FROM CDODefinition WHERE CDOName = ?",
                (root_cdo,)
            )
        else:
            root = self.db.fetch_one(
                "SELECT CDODefID as id, CDOName as cdo FROM CDODefinition WHERE CDOName = 'BaseObject'"
            )
            if not root:
                root = self.db.fetch_one(
                    "SELECT CDODefID as id, CDOName as cdo FROM CDODefinition WHERE ParentCDOID = 0 LIMIT 1"
                )

        if not root:
            return {'error': 'No root CDO found'}

        return self._clean(build_tree(root['id'], root['cdo'], 0))

    def list_enums(self, enum_name: str) -> List[Dict[str, Any]]:
        """
        List values from a lookup/enum table.

        These are system-defined enumeration tables used throughout Opcenter.

        Args:
            enum_name: Enum table name

        Returns:
            List of enum values
        """
        enum_tables = {
            'CLFTypes': "SELECT Name as name, Description as description FROM CLFTypes ORDER BY CLFTypeID",
            'CLFEvents': "SELECT Name as name, Description as description FROM CLFEvents ORDER BY Name",
            'CPPDataTypes': "SELECT Name as name, DataTypeDescription as description FROM CPPDataTypes ORDER BY DataTypeID",
            'FunctionTypes': "SELECT Name as name, Description as description FROM FunctionTypes ORDER BY FunctionTypeID",
            'QueryTypes': "SELECT Name as name, Description as description FROM QueryTypes ORDER BY QueryTypeID",
            'DBTableType': "SELECT Name as name, Description as description FROM DBTableType ORDER BY DBTableTypeID",
            'CDOFieldUsage': "SELECT Name as name, Description as description FROM CDOFieldUsage ORDER BY CDOFieldUsageId",
            'CDOUsage': "SELECT Name as name, Description as description FROM CDOUsage ORDER BY CDOUsageId",
            'ObjectVisibilities': "SELECT Name as name, Description as description FROM ObjectVisibilities ORDER BY ObjectVisibilityID",
            'OwnershipTypes': "SELECT Name as name, Description as description FROM OwnershipTypes ORDER BY OwnershipId",
            'SerializationTypes': "SELECT Name as name, Description as description FROM SerializationTypes ORDER BY SerializationId",
            'RequiredFlags': "SELECT Name as name, Description as description FROM RequiredFlags ORDER BY RequiredId",
            'SQLDataTypes': "SELECT SQLType as name, DataTypeDescription as description FROM SQLDataTypes ORDER BY SQLTypeValue",
            'DBColumnUsage': "SELECT Name as name, Description as description FROM DBColumnUsage ORDER BY DBColumnUsageId",
            'FunParmUsage': "SELECT Name as name, Description as description FROM FunParmUsage ORDER BY FunctionParmUsageId",
        }

        if enum_name not in enum_tables:
            return [{'error': f'Unknown enum: {enum_name}', 'available': list(enum_tables.keys())}]

        return self._clean(self.db.fetch_all(enum_tables[enum_name]))

    def list_available_enums(self) -> List[str]:
        """List all available enum/lookup tables in Opcenter."""
        return [
            'CLFTypes', 'CLFEvents', 'CPPDataTypes', 'FunctionTypes', 'QueryTypes',
            'DBTableType', 'CDOFieldUsage', 'CDOUsage', 'ObjectVisibilities',
            'OwnershipTypes', 'SerializationTypes', 'RequiredFlags', 'SQLDataTypes',
            'DBColumnUsage', 'FunParmUsage'
        ]
