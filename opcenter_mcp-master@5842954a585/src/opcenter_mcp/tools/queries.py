"""
Query tools for Opcenter MES codebase.

Tools for exploring named queries, their SQL, and parameters.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class QueryTools(BaseTools):
    """Tools for working with Query definitions."""

    def get_query(
        self,
        name: str,
        include_description: bool = True,
        include_sql: bool = True,
        include_parameters: bool = True
    ) -> Optional[Dict[str, Any]]:
        """
        Get a query definition by name.

        Args:
            name: Query name
            include_description: Include description field (default True)
            include_sql: Include SQL text (default True)
            include_parameters: Include parameter definitions (default True)

        Returns:
            Query definition with optionally SQL and parameters
        """
        query = """
            SELECT
                q.QueryDefID as id,
                q.Name as name,
                q.Description as description,
                qt.Name as type,
                qc.Name as category
            FROM QueryDef q
            LEFT JOIN QueryTypes qt ON q.QueryTypeID = qt.QueryTypeID
            LEFT JOIN QueryCategory qc ON q.QueryCategoryID = qc.QueryCategoryID
            WHERE q.Name = ?
        """

        row = self.db.fetch_one(query, (name,))

        if not row:
            return None

        result = {
            'name': row['name'],
            'type': row['type'],
            'category': row['category']
        }

        if include_description:
            result['description'] = row['description']

        if include_sql:
            result['sql_texts'] = self.get_query_sql(name)

        if include_parameters:
            result['parameters'] = self.get_query_parameters(name)

        return self._clean(result)

    def get_query_sql(self, query_name: str) -> List[Dict[str, Any]]:
        """
        Get SQL text for a query (may have multiple versions for different DB types).

        Args:
            query_name: Query name

        Returns:
            List of SQL texts with DB type info
        """
        query = """
            SELECT
                dt.DBTypeName as db_type,
                qt.QueryText as sql
            FROM QueryText qt
            JOIN QueryDef q ON qt.QueryDefID = q.QueryDefID
            LEFT JOIN DBType dt ON qt.DBTypeID = dt.DBTypeID
            WHERE q.Name = ?
            ORDER BY qt.DBTypeID
        """
        return self._clean(self.db.fetch_all(query, (query_name,)))

    def get_query_parameters(self, query_name: str) -> List[Dict[str, Any]]:
        """
        Get parameters for a query.

        Args:
            query_name: Query name

        Returns:
            List of parameter definitions
        """
        query = """
            SELECT
                qp.Sequence as position,
                qp.Name as name,
                qp.IsInputParm as is_input,
                dt.Name as data_type,
                qp.IsList as is_list
            FROM QueryParms qp
            JOIN QueryDef q ON qp.QueryDefID = q.QueryDefID
            LEFT JOIN CPPDataTypes dt ON qp.CPPDataTypeID = dt.DataTypeID
            WHERE q.Name = ?
            ORDER BY qp.Sequence
        """

        results = self.db.fetch_all(query, (query_name,))

        for r in results:
            r['is_input'] = bool(r['is_input'])
            r['is_list'] = bool(r['is_list'])
            r['direction'] = 'IN' if r['is_input'] else 'OUT'

        return self._clean(results)

    def search_queries(
        self,
        pattern: str,
        type_name: Optional[str] = None,
        include_description: bool = True,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 50
    ) -> List[Dict[str, Any]] | List[str]:
        """
        Search for queries by name, type, or description.

        Args:
            pattern: Search pattern (supports SQL LIKE wildcards)
            type_name: Filter by query type
            include_description: Also search in description field
            names_only: Return only query names (default False). Significantly reduces tokens.
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of matching query definitions, or list of query names if names_only=True
        """
        if '%' not in pattern and '_' not in pattern:
            pattern = f'%{pattern}%'

        params = []
        conditions = []

        if include_description:
            conditions.append("(q.Name LIKE ? OR q.Description LIKE ?)")
            params.extend([pattern, pattern])
        else:
            conditions.append("q.Name LIKE ?")
            params.append(pattern)

        if type_name:
            conditions.append("qt.Name = ?")
            params.append(type_name)

        params.append(limit)
        params.append(offset)

        # Names only - return just query names
        if names_only:
            query = f"""
                SELECT DISTINCT q.Name as name
                FROM QueryDef q
                LEFT JOIN QueryTypes qt ON q.QueryTypeID = qt.QueryTypeID
                WHERE {' AND '.join(conditions)}
                ORDER BY q.Name
                LIMIT ? OFFSET ?
            """
            results = self.db.fetch_all(query, tuple(params))
            return [r['name'] for r in results]

        # Full results
        query = f"""
            SELECT
                q.Name as name,
                q.Description as description,
                qt.Name as type,
                (SELECT COUNT(*) FROM QueryParms WHERE QueryDefID = q.QueryDefID) as param_count
            FROM QueryDef q
            LEFT JOIN QueryTypes qt ON q.QueryTypeID = qt.QueryTypeID
            WHERE {' AND '.join(conditions)}
            ORDER BY q.Name
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, tuple(params))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_queries_by_table(self, table_name: str, offset: int = 0, limit: int = 50) -> List[Dict[str, Any]]:
        """
        Find queries that reference a specific table.

        Args:
            table_name: Table name to search for
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of queries referencing the table
        """
        pattern = f'%{table_name}%'

        query = """
            SELECT DISTINCT
                q.Name as name,
                q.Description as description,
                qt.Name as type
            FROM QueryDef q
            JOIN QueryText qtext ON q.QueryDefID = qtext.QueryDefID
            LEFT JOIN QueryTypes qt ON q.QueryTypeID = qt.QueryTypeID
            WHERE qtext.QueryText LIKE ?
            ORDER BY q.Name
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, (pattern, limit, offset))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)
