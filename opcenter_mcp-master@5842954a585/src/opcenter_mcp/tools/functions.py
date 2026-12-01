"""
Function/API tools for Opcenter MES codebase.

Functions are the building blocks called within CLFs (methods).
They represent available APIs and operations.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class FunctionTools(BaseTools):
    """Tools for working with Function definitions (APIs)."""

    def get_function(
        self,
        names: str | List[str],
        include_description: bool = True,
        include_parameters: bool = True
    ) -> Dict[str, Any] | List[Dict[str, Any]]:
        """
        Get function definition(s) by name.

        Args:
            names: Single function name or list of names (e.g., 'if', ['if', 'call', 'map'])
            include_description: Include description fields (default True)
            include_parameters: Include parameter definitions (default True)

        Returns:
            Single function definition if one name given, list if multiple names given
        """
        # Handle single name
        if isinstance(names, str):
            return self._get_single_function(names, include_description, include_parameters)

        # Handle multiple names
        return [self._get_single_function(name, include_description, include_parameters) for name in names]

    def _get_single_function(
        self,
        name: str,
        include_description: bool = True,
        include_parameters: bool = True
    ) -> Optional[Dict[str, Any]]:
        """Get a single function definition by name."""
        query = """
            SELECT
                f.FunctionID as id,
                f.Name as name,
                f.Description as description,
                ft.Name as type,
                ft.Description as type_description
            FROM FunctionDefinition f
            LEFT JOIN FunctionTypes ft ON f.FunctionTypeID = ft.FunctionTypeID
            WHERE f.Name = ?
        """

        row = self.db.fetch_one(query, (name,))

        if not row:
            return None

        result = {
            'name': row['name'],
            'type': row['type']
        }

        if include_description:
            result['description'] = self._format_description(row['description'])
            result['type_description'] = self._format_description(row['type_description'])

        if include_parameters:
            result['parameters'] = self.get_function_parameters(name)

        return self._clean(result)

    def get_function_parameters(self, function_name: str) -> List[Dict[str, Any]]:
        """
        Get parameter definitions for a function.

        Args:
            function_name: Function name

        Returns:
            List of parameter definitions
        """
        query = """
            SELECT
                fp.ParmNumber as position,
                fp.Name as name,
                fp.ParmDescription as description,
                fp.Direction as direction,
                dt.Name as data_type,
                cdo.CDOName as cdo_type,
                fp.IsList as is_list
            FROM FunParmDef fp
            JOIN FunctionDefinition f ON fp.FunctionID = f.FunctionID
            LEFT JOIN CPPDataTypes dt ON fp.DataTypeID = dt.DataTypeID
            LEFT JOIN CDODefinition cdo ON fp.CDODefId = cdo.CDODefID
            LEFT JOIN FunParmUsage pu ON fp.FunctionParmUsageId = pu.FunctionParmUsageId
            WHERE f.Name = ?
            ORDER BY fp.ParmNumber
        """

        results = self.db.fetch_all(query, (function_name,))

        for r in results:
            r['is_list'] = bool(r['is_list'])
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def search_functions(
        self,
        pattern: str,
        type_name: Optional[str] = None,
        include_description: bool = True,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 50
    ) -> List[Dict[str, Any]] | List[str]:
        """
        Search for functions by name, type, or description.

        Args:
            pattern: Search pattern (supports SQL LIKE wildcards)
            type_name: Filter by function type
            include_description: Also search in description field
            names_only: Return only function names (default False). Significantly reduces tokens.
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of matching function definitions, or list of function names if names_only=True
        """
        if '%' not in pattern and '_' not in pattern:
            pattern = f'%{pattern}%'

        params = []
        conditions = []

        if include_description:
            conditions.append("(f.Name LIKE ? OR f.Description LIKE ?)")
            params.extend([pattern, pattern])
        else:
            conditions.append("f.Name LIKE ?")
            params.append(pattern)

        if type_name:
            conditions.append("ft.Name = ?")
            params.append(type_name)

        params.append(limit)
        params.append(offset)

        # Names only - return just function names
        if names_only:
            query = f"""
                SELECT DISTINCT f.Name as name
                FROM FunctionDefinition f
                LEFT JOIN FunctionTypes ft ON f.FunctionTypeID = ft.FunctionTypeID
                WHERE {' AND '.join(conditions)}
                ORDER BY f.Name
                LIMIT ? OFFSET ?
            """
            results = self.db.fetch_all(query, tuple(params))
            return [r['name'] for r in results]

        # Full results
        query = f"""
            SELECT
                f.Name as name,
                f.Description as description,
                ft.Name as type,
                (SELECT COUNT(*) FROM FunParmDef WHERE FunctionID = f.FunctionID) as param_count
            FROM FunctionDefinition f
            LEFT JOIN FunctionTypes ft ON f.FunctionTypeID = ft.FunctionTypeID
            WHERE {' AND '.join(conditions)}
            ORDER BY f.Name
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, tuple(params))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)

    def get_function_usage(self, names: str | List[str], offset: int = 0, limit: int = 100) -> Dict[str, Any]:
        """
        Find CLFs that use specified function(s).

        Args:
            names: Single function name or list of names
                   - Single: returns CLFs using that function
                   - Multiple: returns CLFs using ALL specified functions
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            Functions searched and list of CLFs that use them
        """
        # Normalize to list
        if isinstance(names, str):
            names = [names]

        # Get function IDs
        placeholders = ','.join('?' * len(names))
        func_query = f"""
            SELECT FunctionID as id, Name as name
            FROM FunctionDefinition
            WHERE Name IN ({placeholders})
        """
        func_infos = self.db.fetch_all(func_query, tuple(names))

        if not func_infos:
            return {'error': f'No functions found for: {names}'}

        found_names = [f['name'] for f in func_infos]
        func_ids = [f['id'] for f in func_infos]

        # Find CLFs that use ALL specified functions
        id_placeholders = ','.join('?' * len(func_ids))
        query = f"""
            SELECT clf.CLFName as name
            FROM CLFDefinition clf
            WHERE clf.CLFID IN (
                SELECT cf.CLFID
                FROM CLFFunctions cf
                WHERE cf.FunctionID IN ({id_placeholders})
                GROUP BY cf.CLFID
                HAVING COUNT(DISTINCT cf.FunctionID) = ?
            )
            ORDER BY clf.CLFName
            LIMIT ? OFFSET ?
        """

        params = tuple(func_ids) + (len(func_ids), limit, offset)
        usages = self.db.fetch_all(query, params)

        return {
            'functions': found_names,
            'clfs': [u['name'] for u in usages]
        }

    def get_function_types(self) -> List[Dict[str, Any]]:
        """
        Get all available function types (building blocks for CLFs).

        Returns:
            List of function types with descriptions and counts
        """
        query = """
            SELECT
                ft.Name as name,
                ft.Description as description,
                (SELECT COUNT(*) FROM FunctionDefinition WHERE FunctionTypeID = ft.FunctionTypeID) as function_count
            FROM FunctionTypes ft
            ORDER BY ft.FunctionTypeID
        """
        return self._clean(self.db.fetch_all(query))
