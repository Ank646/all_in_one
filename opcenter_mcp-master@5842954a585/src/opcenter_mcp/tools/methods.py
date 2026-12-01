"""
CLF (Configurable Logic Flow) tools for Opcenter MES codebase.

CLFs are sequences of functions that implement user-configurable business processes.
They define the behavior of CDOs and are triggered via events or methods.

A CLF contains function calls that execute sequentially to perform tasks like:
- Data validation
- Database queries
- Business logic execution
- Report writing
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class CLFTools(BaseTools):
    """Tools for working with CLF (Configurable Logic Flow) definitions."""

    # ==================== CLF Tools ====================

    def get_clf(
        self,
        clf_name: str,
        include_code: bool = True,
        include_description: bool = True
    ) -> Optional[Dict[str, Any]]:
        """
        Get a CLF definition with its function sequence (pseudo-code).

        A CLF is a sequence of functions performing one or more tasks.
        Functions within the CLF have access to the system's internal object design.

        Args:
            clf_name: CLF name (e.g., 'MoveIn_Execute', 'ShopFloor_AfterCommit')
            include_code: Include pseudo-code generation (default True). Set False for metadata only.
            include_description: Include description fields (default True)

        Returns:
            CLF definition with metadata and optionally generated pseudo-code showing function calls
        """
        meta_query = """
            SELECT DISTINCT
                c.CLFID as id,
                c.CLFName as clf,
                c.CLFDescription as description,
                ct.Name as clf_type,
                ct.Description as type_description,
                sc.CLFName as source_clf
            FROM CLFDefinition c
            LEFT JOIN CLFTypes ct ON c.CLFType = ct.CLFTypeID
            LEFT JOIN CLFDefinition sc ON c.SourceCLFID = sc.CLFID
            WHERE c.CLFName = ?
        """

        clf_info = self.db.fetch_one(meta_query, (clf_name,))
        if not clf_info:
            return None

        result = {
            'clf': clf_info['clf'],
            'clf_type': clf_info['clf_type'],
            'source_clf': clf_info['source_clf'],
        }

        if include_description:
            result['description'] = self._format_description(clf_info['description'])
            result['type_description'] = clf_info['type_description']

        if include_code:
            result['code'] = self._generate_clf_code(clf_info['id'], clf_name)

        return self._clean(result)

    def search_clfs(
        self,
        pattern: str,
        clf_type: Optional[str] = None,
        include_description: bool = True,
        names_only: bool = False,
        offset: int = 0,
        limit: int = 50
    ) -> List[Dict[str, Any]] | List[str]:
        """
        Search for CLFs by name, type, or description.

        Args:
            pattern: Search pattern (supports SQL LIKE wildcards)
            clf_type: Filter by CLF type (e.g., 'ServiceProcessing', 'DataMethod')
            include_description: Also search in description field
            names_only: Return only CLF names (default False). Significantly reduces tokens.
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of matching CLF definitions, or list of CLF names if names_only=True
        """
        if '%' not in pattern and '_' not in pattern:
            pattern = f'%{pattern}%'

        params = []
        conditions = []

        if include_description:
            conditions.append("(c.CLFName LIKE ? OR c.CLFDescription LIKE ?)")
            params.extend([pattern, pattern])
        else:
            conditions.append("c.CLFName LIKE ?")
            params.append(pattern)

        if clf_type:
            conditions.append("ct.Name = ?")
            params.append(clf_type)

        params.append(limit)
        params.append(offset)

        if names_only:
            query = f"""
                SELECT DISTINCT c.CLFName as clf
                FROM CLFDefinition c
                LEFT JOIN CLFTypes ct ON c.CLFType = ct.CLFTypeID
                WHERE {' AND '.join(conditions)}
                ORDER BY c.CLFName
                LIMIT ? OFFSET ?
            """
            results = self.db.fetch_all(query, tuple(params))
            return [r['clf'] for r in results]

        query = f"""
            SELECT DISTINCT
                c.CLFName as clf,
                c.CLFDescription as description,
                ct.Name as clf_type
            FROM CLFDefinition c
            LEFT JOIN CLFTypes ct ON c.CLFType = ct.CLFTypeID
            WHERE {' AND '.join(conditions)}
            ORDER BY c.CLFName
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, tuple(params))

        for r in results:
            r['description'] = self._format_description(r['description'])

        return self._clean(results)


    # ==================== Method Tools (CDO + Event context) ====================

    def get_cdo_method(
        self,
        cdo_name: str,
        method_name: str,
        include_code: bool = True,
        include_description: bool = True
    ) -> Optional[Dict[str, Any]]:
        """
        Get a method attached to a CDO by method name, including the CLF code.

        A method is a delegate that references a CLF. Methods are attached to CDOs
        and triggered by events or called directly from client applications.

        Args:
            cdo_name: CDO name (e.g., 'MoveIn', 'Container', 'Product')
            method_name: Method name (from CLFEventMap.Name)
            include_code: Include CLF pseudo-code (default True). Set False for metadata only.
            include_description: Include description fields (default True)

        Returns:
            Method definition with event binding, CLF reference, and optionally code
        """
        query = """
            SELECT DISTINCT
                cdo.CDOName as cdo,
                e.Name as event,
                em.Name as method,
                em.CLFEventMapID as clf_event_map_id,
                clf.CLFID as clf_id,
                clf.CLFName as clf,
                clf.CLFDescription as description,
                ct.Name as clf_type,
                em.IsHidden as is_hidden
            FROM CLFEventMap em
            JOIN CDODefinition cdo ON em.CDODefID = cdo.CDODefID
            JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
            JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
            LEFT JOIN CLFTypes ct ON clf.CLFType = ct.CLFTypeID
            WHERE cdo.CDOName = ? AND em.Name = ?
        """

        row = self.db.fetch_one(query, (cdo_name, method_name))

        if not row:
            return None

        result = {
            'cdo': row['cdo'],
            'event': row['event'],
            'method': row['method'],
            'clf': row['clf'],
            'clf_type': row['clf_type'],
            'is_hidden': bool(row['is_hidden'])
        }

        if include_description:
            result['description'] = self._format_description(row['description'])

        if include_code:
            # Use method-level parameters (CLFEventMapID) if available
            result['code'] = self._generate_clf_code(row['clf_id'], row['clf'], row['clf_event_map_id'])

        return self._clean(result)

    def _generate_clf_code(self, clf_id: int, clf_name: str, clf_event_map_id: int = 0) -> str:
        """Generate pseudo-code for a CLF showing its function sequence.

        Args:
            clf_id: CLF definition ID
            clf_name: CLF name for display
            clf_event_map_id: If > 0, use method-level parameters; if 0, use CLF-level parameters
        """
        # CLFEventMapID determines which parameter values to use:
        # - 0: CLF-level parameters (standalone CLF or when reading CLF directly)
        # - >0: Method-level parameters (when CLF is attached to a CDO method)
        if clf_event_map_id and clf_event_map_id > 0:
            # Method-level: use the specific CLFEventMapID
            code_query = """
                SELECT DISTINCT
                    cf.Sequence as sequence,
                    f.Name as function_name,
                    fp.Name as param_name,
                    cp.ValueExpression as param_value,
                    fp.ParmNumber as param_order
                FROM CLFFunctions cf
                JOIN FunctionDefinition f ON cf.FunctionID = f.FunctionID
                LEFT JOIN CLFFunParm cp ON cf.CLFFunctionID = cp.CLFFunctionID
                    AND cp.CLFEventMapID = ?
                LEFT JOIN FunParmDef fp ON cp.FunctionParmID = fp.FunctionParmID
                WHERE cf.CLFID = ?
                ORDER BY cf.Sequence, fp.ParmNumber
            """
            rows = self.db.fetch_all(code_query, (clf_event_map_id, clf_id))
        else:
            # CLF-level: use CLFEventMapID = 0
            code_query = """
                SELECT DISTINCT
                    cf.Sequence as sequence,
                    f.Name as function_name,
                    fp.Name as param_name,
                    cp.ValueExpression as param_value,
                    fp.ParmNumber as param_order
                FROM CLFFunctions cf
                JOIN FunctionDefinition f ON cf.FunctionID = f.FunctionID
                LEFT JOIN CLFFunParm cp ON cf.CLFFunctionID = cp.CLFFunctionID
                    AND (cp.CLFEventMapID = 0 OR cp.CLFEventMapID IS NULL)
                LEFT JOIN FunParmDef fp ON cp.FunctionParmID = fp.FunctionParmID
                WHERE cf.CLFID = ?
                ORDER BY cf.Sequence, fp.ParmNumber
            """
            rows = self.db.fetch_all(code_query, (clf_id,))

        if not rows:
            return f"CLF {clf_name}()\n{{\n    // No function calls defined\n}}\n"

        # Group rows by sequence, avoiding duplicate parameters
        grouped_rows = {}
        for row in rows:
            seq = row['sequence']
            if seq not in grouped_rows:
                grouped_rows[seq] = {'function_name': row['function_name'], 'params': {}}
            if row['param_name'] and row['param_name'] not in grouped_rows[seq]['params']:
                grouped_rows[seq]['params'][row['param_name']] = row['param_value'] or ''

        # Build code
        indent_level = 0
        code = f"CLF {clf_name}()\n"
        code += "{\n"
        indent_level += 1

        for seq in sorted(grouped_rows.keys()):
            func_data = grouped_rows[seq]
            function_name = func_data['function_name']

            if function_name == '{':
                code += "    " * indent_level + "{\n"
                indent_level += 1
            elif function_name == '}':
                indent_level -= 1
                code += "    " * indent_level + "}\n"
            else:
                params = [f"{name}: \"{value}\"" for name, value in func_data['params'].items()]
                if params:
                    code += "    " * indent_level + f"{function_name}({', '.join(params)});\n"
                else:
                    code += "    " * indent_level + f"{function_name}();\n"

        code += "}\n"
        return code

    def get_event_clfs(
        self,
        cdo_name: str,
        event_name: str,
        include_inherited: bool = False
    ) -> List[Dict[str, Any]]:
        """
        Get all CLFs attached to a specific event on a CDO.

        Events are predefined delegates that are automatically triggered by the system.
        Examples: Initialize, Validate, BeforeExecute, Execute, AfterCommit

        Args:
            cdo_name: CDO name
            event_name: Event name (e.g., 'Initialize', 'BeforeExecute', 'Execute')
            include_inherited: Include CLFs from parent CDOs

        Returns:
            List of methods/CLFs attached to the event
        """
        cdo_info = self.db.fetch_one(
            "SELECT CDODefID as id, CDOName as cdo, ParentCDOID as parent_id FROM CDODefinition WHERE LOWER(CDOName) = LOWER(?)",
            (cdo_name,)
        )
        if not cdo_info:
            return []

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
        for cdo_id, owner_cdo in cdo_ids:
            query = """
                SELECT DISTINCT
                    em.Name as method,
                    clf.CLFName as clf,
                    clf.CLFDescription as description,
                    ct.Name as clf_type,
                    em.IsHidden as is_hidden
                FROM CLFEventMap em
                JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                LEFT JOIN CLFTypes ct ON clf.CLFType = ct.CLFTypeID
                WHERE em.CDODefID = ? AND e.Name = ?
                ORDER BY em.Name
            """

            results = self.db.fetch_all(query, (cdo_id, event_name))

            for r in results:
                r['is_hidden'] = bool(r['is_hidden'])
                r['description'] = self._format_description(r['description'])
                r['defined_on_cdo'] = owner_cdo
                r['is_inherited'] = owner_cdo != cdo_name

            all_results.extend(results)

        return self._clean(all_results)

    def get_event_handlers(
        self,
        event_name: Optional[str] = None,
        cdo_name: Optional[str] = None,
        offset: int = 0,
        limit: int = 100
    ) -> List[Dict[str, Any]]:
        """
        Find CLFs that handle a specific event, optionally filtered by CDO.

        Use this to discover which CLFs are triggered by system events like
        Validate, Initialize, Execute, etc.

        Args:
            event_name: Event name (e.g., 'Initialize', 'BeforeExecute', 'Validate')
            cdo_name: Filter by CDO name
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            List of event-to-CLF mappings
        """
        conditions = []
        params = []

        if event_name:
            conditions.append("e.Name = ?")
            params.append(event_name)

        if cdo_name:
            conditions.append("cdo.CDOName = ?")
            params.append(cdo_name)

        if not conditions:
            conditions.append("1=1")

        params.append(limit)
        params.append(offset)

        query = f"""
            SELECT DISTINCT
                cdo.CDOName as cdo,
                e.Name as event,
                em.Name as method,
                clf.CLFName as clf,
                clf.CLFDescription as description,
                ct.Name as clf_type,
                em.IsHidden as is_hidden
            FROM CLFEventMap em
            JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
            JOIN CDODefinition cdo ON em.CDODefID = cdo.CDODefID
            JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
            LEFT JOIN CLFTypes ct ON clf.CLFType = ct.CLFTypeID
            WHERE {' AND '.join(conditions)}
            ORDER BY cdo.CDOName, e.Name, em.Name
            LIMIT ? OFFSET ?
        """

        results = self.db.fetch_all(query, tuple(params))

        for r in results:
            r['is_hidden'] = bool(r['is_hidden'])
            r['description'] = self._format_description(r['description'])

        return self._clean(results)
