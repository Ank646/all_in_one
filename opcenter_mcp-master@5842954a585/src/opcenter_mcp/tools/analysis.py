"""
Cross-reference and impact analysis tools for Opcenter MES codebase.

Tools for finding dependencies, references, and tracing CLF execution flows.
Critical for debugging and understanding impact of changes to CDOs, CLFs, and Fields.
"""

from typing import Any, Dict, List, Optional
from ..core.db import BaseTools, Database


class AnalysisTools(BaseTools):
    """Tools for cross-reference and impact analysis of Opcenter entities."""

    def find_field_references(
        self,
        cdo_name: str,
        field_name: str,
        category: Optional[str] = None,
        count_only: bool = False,
        offset: int = 0,
        limit: int = 100
    ) -> Dict[str, Any]:
        """
        Find all places where a CDO field is referenced.

        Searches for field usage in:
        - CLF function parameter expressions
        - Query SQL statements

        Args:
            cdo_name: CDO name
            field_name: Field name
            category: Filter to specific category - 'clfs' or 'queries' (default: both)
            count_only: Return only counts (default False)
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results per category

        Returns:
            References in CLF parameters, queries, etc.
        """
        field_query = """
            SELECT DISTINCT f.FieldID, f.FieldName, cdo.CDOName
            FROM CDOFields f
            JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
            WHERE cdo.CDOName = ? AND f.FieldName = ?
        """

        field_info = self.db.fetch_one(field_query, (cdo_name, field_name))

        if not field_info:
            return {'error': f'Field {cdo_name}.{field_name} not found'}

        result = {
            'field': f'{cdo_name}.{field_name}',
        }

        field_pattern = f'%{field_name}%'
        search_clfs = category is None or category == 'clfs'
        search_queries = category is None or category == 'queries'

        # COUNT ONLY MODE
        if count_only:
            result['counts'] = {}

            if search_clfs:
                result['counts']['clfs'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT clf.CLFName)
                    FROM CLFFunParm cp
                    JOIN CLFFunctions cf ON cp.CLFFunctionID = cf.CLFFunctionID
                    JOIN CLFDefinition clf ON cf.CLFID = clf.CLFID
                    WHERE cp.ValueExpression LIKE ?
                """, (field_pattern,))

            if search_queries:
                result['counts']['queries'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT q.Name)
                    FROM QueryDef q
                    JOIN QueryText qt ON q.QueryDefID = qt.QueryDefID
                    WHERE qt.QueryText LIKE ?
                """, (field_pattern,))

            result['total_references'] = sum(result['counts'].values())
            return result

        # FULL RESULTS MODE
        result['references'] = {}

        if search_clfs:
            clf_ref_query = """
                SELECT DISTINCT
                    clf.CLFName as clf,
                    clf.CLFDescription as description,
                    f.Name as function
                FROM CLFFunParm cp
                JOIN CLFFunctions cf ON cp.CLFFunctionID = cf.CLFFunctionID
                JOIN CLFDefinition clf ON cf.CLFID = clf.CLFID
                JOIN FunctionDefinition f ON cf.FunctionID = f.FunctionID
                WHERE cp.ValueExpression LIKE ?
                ORDER BY clf.CLFName
                LIMIT ? OFFSET ?
            """
            result['references']['clfs'] = self._clean(
                self.db.fetch_all(clf_ref_query, (field_pattern, limit, offset))
            )

        if search_queries:
            query_ref_query = """
                SELECT DISTINCT
                    q.Name as query,
                    q.Description as description
                FROM QueryDef q
                JOIN QueryText qt ON q.QueryDefID = qt.QueryDefID
                WHERE qt.QueryText LIKE ?
                ORDER BY q.Name
                LIMIT ? OFFSET ?
            """
            result['references']['queries'] = self._clean(
                self.db.fetch_all(query_ref_query, (field_pattern, limit, offset))
            )

        result['total_references'] = sum(
            len(v) for v in result['references'].values() if isinstance(v, list)
        )

        return result

    def find_cdo_references(
        self,
        cdo_name: str,
        category: Optional[str] = None,
        count_only: bool = False,
        offset: int = 0,
        limit: int = 100
    ) -> Dict[str, Any]:
        """
        Find all references to a CDO throughout the codebase.

        Searches for:
        - Child CDOs (inheritance)
        - Fields that reference this CDO type
        - Event mappings (methods/CLFs on this CDO)
        - Function parameters that use this CDO

        Args:
            cdo_name: CDO name
            category: Filter to specific category - 'children', 'fields', 'events', 'params' (default: all)
            count_only: Return only counts (default False)
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results per category

        Returns:
            All places where the CDO is referenced
        """
        cdo_info = self.db.fetch_one(
            "SELECT DISTINCT CDODefID as id FROM CDODefinition WHERE CDOName = ?",
            (cdo_name,)
        )

        if not cdo_info:
            return {'error': f'CDO {cdo_name} not found'}

        result = {'cdo': cdo_name}

        # Determine which categories to search
        search_children = category is None or category == 'children'
        search_fields = category is None or category == 'fields'
        search_events = category is None or category == 'events'
        search_params = category is None or category == 'params'

        # COUNT ONLY MODE
        if count_only:
            result['counts'] = {}

            if search_children:
                result['counts']['child_cdos'] = self.db.fetch_scalar(
                    "SELECT COUNT(*) FROM CDODefinition WHERE ParentCDOID = ?",
                    (cdo_info['id'],)
                )

            if search_fields:
                result['counts']['fields_of_type'] = self.db.fetch_scalar("""
                    SELECT COUNT(DISTINCT f.FieldID)
                    FROM CDOFields f
                    JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
                    WHERE fd.CDODefID = ?
                """, (cdo_info['id'],))

            if search_events:
                result['counts']['event_mappings'] = self.db.fetch_scalar("""
                    SELECT COUNT(*) FROM CLFEventMap WHERE CDODefID = ?
                """, (cdo_info['id'],))

            if search_params:
                result['counts']['function_params'] = self.db.fetch_scalar("""
                    SELECT COUNT(*) FROM FunParmDef WHERE CDODefId = ?
                """, (cdo_info['id'],))

            result['total_references'] = sum(result['counts'].values())
            return result

        # FULL RESULTS MODE
        if search_children:
            children = self.db.fetch_all(
                "SELECT DISTINCT CDOName FROM CDODefinition WHERE ParentCDOID = ? ORDER BY CDOName LIMIT ? OFFSET ?",
                (cdo_info['id'], limit, offset)
            )
            result['child_cdos'] = [r['CDOName'] for r in children]

        if search_fields:
            fields = self.db.fetch_all("""
                SELECT DISTINCT cdo.CDOName || '.' || f.FieldName as field_ref
                FROM CDOFields f
                JOIN CDODefinition cdo ON f.CDODefID = cdo.CDODefID
                JOIN FieldDefinitions fd ON f.FieldDefID = fd.FieldDefID
                WHERE fd.CDODefID = ?
                ORDER BY field_ref LIMIT ? OFFSET ?
            """, (cdo_info['id'], limit, offset))
            result['fields_of_type'] = [r['field_ref'] for r in fields]

        if search_events:
            events = self.db.fetch_all("""
                SELECT DISTINCT em.Name as method, clf.CLFName as clf, e.Name as event
                FROM CLFEventMap em
                JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                WHERE em.CDODefID = ?
                ORDER BY em.Name, clf.CLFName LIMIT ? OFFSET ?
            """, (cdo_info['id'], limit, offset))
            result['event_mappings'] = [
                f"{r['method']} (CLF: {r['clf']}, Event: {r['event']})" for r in events
            ]

        if search_params:
            params = self.db.fetch_all("""
                SELECT DISTINCT f.Name || '(' || fp.Name || ')' as func_param
                FROM FunParmDef fp
                JOIN FunctionDefinition f ON fp.FunctionID = f.FunctionID
                WHERE fp.CDODefId = ?
                ORDER BY func_param LIMIT ? OFFSET ?
            """, (cdo_info['id'], limit, offset))
            result['function_params'] = [r['func_param'] for r in params]

        return result

    def find_clf_triggers(
        self,
        clf_name: str,
        trigger_type: Optional[str] = None,
        count_only: bool = False,
        offset: int = 0,
        limit: int = 100
    ) -> Dict[str, Any]:
        """
        Find what triggers/invokes a specific CLF.

        A CLF can be triggered by:
        - Event mappings (attached to CDO events)
        - Derived CLFs (CLFs that inherit from this one)

        Args:
            clf_name: CLF name
            trigger_type: Filter to specific type - 'events' or 'derived' (default: both)
            count_only: Return only counts (default False)
            offset: Number of results to skip (for pagination)
            limit: Maximum number of results

        Returns:
            Event mappings and derived CLFs that reference this CLF
        """
        clf_query = """
            SELECT DISTINCT CLFID as id, CLFName as clf, CLFDescription as description
            FROM CLFDefinition WHERE CLFName = ?
        """
        clf_info = self.db.fetch_one(clf_query, (clf_name,))

        if not clf_info:
            return {'error': f'CLF {clf_name} not found'}

        result = {'clf': clf_name}

        # Determine which trigger types to search
        search_events = trigger_type is None or trigger_type == 'events'
        search_derived = trigger_type is None or trigger_type == 'derived'

        # COUNT ONLY MODE
        if count_only:
            result['counts'] = {}

            if search_events:
                result['counts']['event_mappings'] = self.db.fetch_scalar("""
                    SELECT COUNT(*) FROM CLFEventMap WHERE CLFID = ?
                """, (clf_info['id'],))

            if search_derived:
                result['counts']['derived_clfs'] = self.db.fetch_scalar("""
                    SELECT COUNT(*) FROM CLFDefinition WHERE SourceCLFID = ?
                """, (clf_info['id'],))

            result['total_triggers'] = sum(result['counts'].values())
            return result

        # FULL RESULTS MODE
        result['triggers'] = {}

        if search_events:
            event_trigger_query = """
                SELECT DISTINCT
                    cdo.CDOName as cdo,
                    e.Name as event,
                    em.Name as method,
                    clf.CLFName as clf
                FROM CLFEventMap em
                JOIN CDODefinition cdo ON em.CDODefID = cdo.CDODefID
                JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
                WHERE em.CLFID = ?
                ORDER BY cdo.CDOName, e.Name
                LIMIT ? OFFSET ?
            """
            result['triggers']['event_mappings'] = self._clean(
                self.db.fetch_all(event_trigger_query, (clf_info['id'], limit, offset))
            )

        if search_derived:
            derived_clf_query = """
                SELECT DISTINCT CLFName as clf, CLFDescription as description
                FROM CLFDefinition WHERE SourceCLFID = ?
                ORDER BY CLFName LIMIT ? OFFSET ?
            """
            result['triggers']['derived_clfs'] = self._clean(
                self.db.fetch_all(derived_clf_query, (clf_info['id'], limit, offset))
            )

        return result

    def get_clf_execution_flow(
        self,
        cdo_name: str,
        method_name: str,
        max_depth: int = 2
    ) -> Dict[str, Any]:
        """
        Trace the execution flow of a method/CLF on a CDO.

        Shows the sequence of CLFs that may be called when this method executes,
        helping understand the complete business logic flow.

        NOTE: Start with max_depth=1 or 2, increase if needed.

        Args:
            cdo_name: CDO name
            method_name: Method name (CLFEventMap.Name)
            max_depth: Maximum depth to trace (default 2)

        Returns:
            Execution flow showing CLF call hierarchy
        """
        # Get CDO info
        cdo_info = self.db.fetch_one(
            "SELECT DISTINCT CDODefID as id FROM CDODefinition WHERE CDOName = ?",
            (cdo_name,)
        )
        if not cdo_info:
            return {'error': f'CDO {cdo_name} not found'}

        # Get the specific method by name
        method_info = self.db.fetch_one("""
            SELECT DISTINCT em.Name as method, e.Name as event, clf.CLFID, clf.CLFName as clf
            FROM CLFEventMap em
            JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
            JOIN CLFDefinition clf ON em.CLFID = clf.CLFID
            WHERE em.CDODefID = ? AND em.Name = ?
        """, (cdo_info['id'], method_name))

        if not method_info:
            return {'error': f'Method {method_name} not found on CDO {cdo_name}'}

        visited = set()

        def trace(clf_name: str, depth: int) -> Dict[str, Any]:
            if clf_name in visited:
                return {'clf': clf_name, 'cycle': True}

            visited.add(clf_name)

            # Find methods called by this CLF
            # Search for method names (CLFEventMap.Name) in ValueExpression
            query = """
                SELECT DISTINCT em.Name as method_called, clf2.CLFName as clf_called, e.Name as event_called
                FROM CLFDefinition c1
                JOIN CLFFunctions cf ON c1.CLFID = cf.CLFID
                JOIN CLFFunParm cp ON cf.CLFFunctionID = cp.CLFFunctionID
                JOIN CLFEventMap em ON em.CDODefID = ?
                JOIN CLFEvents e ON em.CLFEventID = e.CLFEventID
                JOIN CLFDefinition clf2 ON em.CLFID = clf2.CLFID
                WHERE c1.CLFName = ?
                AND UPPER(cp.ValueExpression) LIKE '%' || UPPER(em.Name) || '%'
                AND clf2.CLFName != c1.CLFName
            """
            called = self.db.fetch_all(query, (cdo_info['id'], clf_name))

            node = {}

            if depth >= max_depth:
                if called:
                    node['more'] = len(called)
            else:
                if called:
                    node['calls'] = [
                        {
                            'method': c['method_called'],
                            'clf': c['clf_called'],
                            'event': c['event_called'],
                            **trace(c['clf_called'], depth + 1)
                        }
                        for c in called
                    ]

            return node

        # Build result for the specific method
        result = {
            'cdo': cdo_name,
            'method': method_info['method'],
            'clf': method_info['clf'],
            'event': method_info['event'],
            'execution_flow': trace(method_info['clf'], 0)
        }

        return self._clean(result)

    def find_similar_clfs(self, clf_name: str, offset: int = 0, limit: int = 20) -> Dict[str, Any]:
        """
        Find CLFs similar to the given CLF based on shared functions.

        Similarity is determined by:
        - Functions used in common
        - CLFs on the same CDO (via event mappings)

        Args:
            clf_name: CLF name to compare
            offset: Number of results to skip (for pagination)
            limit: Maximum results

        Returns:
            CLFs grouped by similarity type
        """
        # Get the CLF's info and functions
        clf_info = self.db.fetch_one("""
            SELECT DISTINCT c.CLFID as id, c.CLFName as clf, c.CLFType as type_id
            FROM CLFDefinition c WHERE c.CLFName = ?
        """, (clf_name,))

        if not clf_info:
            return {'error': f'CLF {clf_name} not found'}

        result = {'clf': clf_name, 'similar': {}}

        # Get functions used by this CLF
        functions_used = self.db.fetch_all("""
            SELECT DISTINCT f.FunctionID as id, f.Name as function
            FROM CLFFunctions cf
            JOIN FunctionDefinition f ON cf.FunctionID = f.FunctionID
            WHERE cf.CLFID = ?
        """, (clf_info['id'],))

        func_ids = [f['id'] for f in functions_used]
        func_names = [f['function'] for f in functions_used]

        if func_ids:
            # Find CLFs that share the most functions with this CLF
            placeholders = ','.join('?' * len(func_ids))
            shared_funcs_query = f"""
                SELECT
                    clf.CLFName as clf,
                    COUNT(DISTINCT cf.FunctionID) as shared_count
                FROM CLFFunctions cf
                JOIN CLFDefinition clf ON cf.CLFID = clf.CLFID
                WHERE cf.FunctionID IN ({placeholders})
                    AND clf.CLFName != ?
                GROUP BY clf.CLFID
                HAVING shared_count >= 2
                ORDER BY shared_count DESC
                LIMIT ? OFFSET ?
            """
            params = tuple(func_ids) + (clf_name, limit, offset)
            shared = self.db.fetch_all(shared_funcs_query, params)
            result['similar']['by_shared_functions'] = [
                f"{r['clf']} ({r['shared_count']} shared)" for r in shared
            ]

        # Find CLFs on the same CDO (via event mappings)
        same_cdo = self.db.fetch_all("""
            SELECT DISTINCT clf2.CLFName as clf
            FROM CLFEventMap em1
            JOIN CLFEventMap em2 ON em1.CDODefID = em2.CDODefID
            JOIN CLFDefinition clf2 ON em2.CLFID = clf2.CLFID
            WHERE em1.CLFID = ? AND clf2.CLFName != ?
            ORDER BY clf2.CLFName LIMIT ? OFFSET ?
        """, (clf_info['id'], clf_name, limit, offset))
        result['similar']['by_same_cdo'] = [r['clf'] for r in same_cdo]

        result['functions_used'] = func_names

        return result
