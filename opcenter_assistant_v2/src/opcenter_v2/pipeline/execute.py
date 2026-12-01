"""
DAG Executor for Opcenter Assistant V2.
Stage 3: Executes ExecutionDAG with parallelism, caching, budget enforcement.
"""
import asyncio
import logging
import time
from collections import defaultdict, deque
from typing import Any, Dict, List, Optional, Set

from opcenter_v2.config import load_settings
from opcenter_v2.mcp.client import get_async_client, BudgetTracker
from opcenter_v2.domain.models import (
    ExecutionDAG,
    DAGNode,
    EvidenceBundle,
    EvidenceRecord,
    ExtractedClaim,
)
from opcenter_v2.mcp.registry import get_tool_registry, ToolMetadata, ToolSideEffect

logger = logging.getLogger(__name__)


class DAGExecutor:
    """
    Executes an ExecutionDAG with:
    - Topological ordering
    - Parallel group execution
    - Dynamic foreach expansion
    - Budget enforcement
    - Cache integration
    - Metrics collection
    """

    def __init__(self):
        self.settings = load_settings()
        self.registry = get_tool_registry()
        self.mcp_client = None  # Set at runtime
        self.budget = None  # Set per execution

    async def execute(
        self,
        dag: ExecutionDAG,
        budget_name: str = "standard_query",
        conversation_context: Optional[Any] = None
    ) -> EvidenceBundle:
        """
        Execute a DAG and return EvidenceBundle.
        """
        # Initialize budget
        self.budget = BudgetTracker(budget_name)

        # Initialize MCP client
        self.mcp_client = await get_async_client()

        # Expand foreach nodes
        expanded_dag = await self._expand_foreach(dag)

        # Topological sort
        execution_order = self._topological_sort(expanded_dag.nodes)

        # Group by parallel_group
        groups = self._group_by_parallel(expanded_dag.nodes, execution_order)

        # Execute groups
        results = {}  # node_id -> tool result
        evidence_records = {}  # node_id -> EvidenceRecord
        provenance = defaultdict(list)

        for group_id, node_ids in groups:
            if group_id is None:
                # Sequential execution
                for node_id in node_ids:
                    result = await self._execute_node(node_id, expanded_dag.nodes[node_id], results)
                    results[node_id] = result
                    evidence_records[node_id] = self._create_evidence_record(
                        node_id, expanded_dag.nodes[node_id], result
                    )
                    provenance[node_id] = expanded_dag.nodes[node_id].depends_on
            else:
                # Parallel execution
                group_results = await self._execute_parallel_group(node_ids, expanded_dag, results)
                results.update(group_results["results"])
                evidence_records.update(group_results["evidence"])
                provenance.update(group_results["provenance"])

            # Budget check after each group
            budget_status = self.budget.check_budget()
            if not budget_status["ok"]:
                logger.warning(f"Budget exceeded after group {group_id}: {budget_status}")
                # Return partial results
                break

        # Build EvidenceBundle - include dag inputs for validation
        return EvidenceBundle(
            results=evidence_records,
            provenance=dict(provenance),
            metrics=self.budget.get_summary(),
            required_information=[],  # Filled by caller
            inputs=dag.inputs,  # Add dag inputs for validation conditions
        )

    async def _expand_foreach(self, dag: ExecutionDAG) -> ExecutionDAG:
        """Expand foreach nodes based on upstream results (requires partial execution)."""
        # For simplicity, we'll handle foreach at execution time
        # This is a placeholder - full implementation would need partial execution
        return dag

    def _topological_sort(self, nodes: Dict[str, DAGNode]) -> List[str]:
        """Kahn's algorithm for topological sort."""
        in_degree = {nid: 0 for nid in nodes}
        for node in nodes.values():
            for dep in node.depends_on:
                if dep in in_degree:
                    in_degree[dep] += 1

        queue = deque([nid for nid, deg in in_degree.items() if deg == 0])
        order = []

        while queue:
            nid = queue.popleft()
            order.append(nid)
            node = nodes[nid]
            for dep in node.depends_on:
                if dep in in_degree:
                    in_degree[dep] -= 1
                    if in_degree[dep] == 0:
                        queue.append(dep)

        if len(order) != len(nodes):
            raise ValueError("DAG contains cycles!")

        return order

    def _group_by_parallel(
        self,
        nodes: Dict[str, DAGNode],
        order: List[str]
    ) -> List[tuple[Optional[str], List[str]]]:
        """Group nodes by parallel_group, maintaining topological order."""
        groups = []
        current_group = None
        current_group_nodes = []

        for nid in order:
            node = nodes[nid]
            pg = node.parallel_group

            if pg != current_group:
                if current_group_nodes:
                    groups.append((current_group, current_group_nodes))
                current_group = pg
                current_group_nodes = [nid]
            else:
                current_group_nodes.append(nid)

        if current_group_nodes:
            groups.append((current_group, current_group_nodes))

        return groups

    async def _execute_parallel_group(
        self,
        node_ids: List[str],
        dag: ExecutionDAG,
        upstream_results: Dict[str, Any]
    ) -> Dict[str, Any]:
        """Execute a parallel group of nodes."""
        # Determine max parallelism for this group
        max_parallel = min(
            max((dag.nodes[nid].max_parallel for nid in node_ids), default=5),
            self.settings.execution.max_parallel_global
        )

        semaphore = asyncio.Semaphore(max_parallel)

        async def execute_one(nid: str):
            async with semaphore:
                node = dag.nodes[nid]
                # Resolve params with upstream results
                resolved_params = self._resolve_params(node.params, upstream_results, dag.inputs)
                result = await self._execute_tool(node, resolved_params)
                evidence = self._create_evidence_record(nid, node, result)
                return nid, result, evidence, node.depends_on

        tasks = [execute_one(nid) for nid in node_ids]
        completed = await asyncio.gather(*tasks, return_exceptions=True)

        results = {}
        evidence = {}
        provenance = {}

        for item in completed:
            if isinstance(item, Exception):
                logger.error(f"Parallel execution error: {item}")
                # Create failed evidence
                continue
            nid, result, ev, deps = item
            results[nid] = result
            evidence[nid] = ev
            provenance[nid] = deps

        return {"results": results, "evidence": evidence, "provenance": provenance}

    async def _execute_node(
        self,
        node_id: str,
        node: DAGNode,
        upstream_results: Dict[str, Any]
    ) -> Dict[str, Any]:
        """Execute a single node with param resolution."""
        resolved_params = self._resolve_params(node.params, upstream_results, dag_inputs={})
        return await self._execute_tool(node, resolved_params)

    def _resolve_params(
        self,
        params: Dict[str, Any],
        upstream_results: Dict[str, Any],
        dag_inputs: Dict[str, Any]
    ) -> Dict[str, Any]:
        """Resolve parameter templates like {{steps.xxx.result.yyy}}."""
        resolved = {}
        for key, value in params.items():
            resolved[key] = self._resolve_value(value, upstream_results, dag_inputs)
        return resolved

    def _resolve_value(
        self,
        value: Any,
        upstream_results: Dict[str, Any],
        dag_inputs: Dict[str, Any]
    ) -> Any:
        """Resolve a single value that may contain template expressions."""
        if isinstance(value, str) and value.startswith("{{") and value.endswith("}}"):
            expr = value[2:-2].strip()

            # Handle inputs.xxx
            if expr.startswith("inputs."):
                return dag_inputs.get(expr[7:])

            # Handle steps.xxx.result.yyy
            if expr.startswith("steps."):
                parts = expr.split(".")
                if len(parts) >= 3:
                    step_id = parts[1]
                    if step_id in upstream_results:
                        result = upstream_results[step_id]
                        # Navigate to nested field
                        for part in parts[3:]:  # skip "steps", "step_id", "result"
                            if isinstance(result, dict):
                                result = result.get(part)
                            else:
                                result = None
                                break
                        return result

            # Handle extract_function_names (special function)
            if expr.startswith("extract_function_names"):
                return self._extract_function_names(upstream_results)

        elif isinstance(value, dict):
            return {k: self._resolve_value(v, upstream_results, dag_inputs) for k, v in value.items()}
        elif isinstance(value, list):
            return [self._resolve_value(v, upstream_results, dag_inputs) for v in value]

        return value

    def _extract_function_names(self, upstream_results: Dict[str, Any]) -> str:
        """Extract function names from CLF results."""
        function_names = set()
        for result in upstream_results.values():
            if isinstance(result, dict):
                # Check for functions in CLF result
                if "functions" in result:
                    for f in result["functions"]:
                        function_names.add(f)
                if "function_calls" in result:
                    for f in result["function_calls"]:
                        function_names.add(f)
        return ",".join(sorted(function_names))

    async def _execute_tool(self, node: DAGNode, params: Dict[str, Any]) -> Dict[str, Any]:
        """Execute a tool via MCP client."""
        tool_name = node.tool

        # Validate input against registry
        try:
            validated_input = self.registry.validate_tool_args(tool_name, params)
        except Exception as e:
            raise ValueError(f"Invalid arguments for {tool_name}: {e}")

        # Execute via MCP client
        try:
            result = await self.mcp_client.execute_tool(
                tool_name,
                validated_input.model_dump(),
                budget=self.budget,
                use_cache=node.cacheable,
                dry_run=node.dry_run
            )
            # Include query_text in result for query tools so synthesis can use it
            if tool_name in ["query_adhoc", "query_advanced"] and "query_text" in params:
                if isinstance(result, dict):
                    result = result.copy()
                    result["query_text"] = params["query_text"]
            return result
        except Exception as e:
            logger.error(f"Tool {tool_name} failed: {e}")
            raise

    def _create_evidence_record(
        self,
        node_id: str,
        node: DAGNode,
        result: Dict[str, Any]
    ) -> EvidenceRecord:
        """Create EvidenceRecord from tool result."""
        # Extract claims from result (simplified)
        claims = self._extract_claims(node.tool, result)

        return EvidenceRecord(
            id=node_id,
            node_id=node_id,
            tool=node.tool,
            params=node.params,
            raw_result=result,
            extracted_claims=claims,
            relevance_score=1.0,
            execution_status="success",
        )

    def _extract_claims(self, tool_name: str, result: Any) -> List[ExtractedClaim]:
        """Extract atomic claims from tool result."""
        claims = []
        claim_id = 0

        def add_claim(text: str, source_location: str = None):
            nonlocal claim_id
            claims.append(ExtractedClaim(
                id=f"{tool_name}_claim_{claim_id}",
                claim_text=text,
                source_tool=tool_name,
                source_node="",
                confidence=0.9,
                source_location=source_location,
            ))
            claim_id += 1

        # Handle both dict and model results
        if hasattr(result, 'model_dump'):
            result = result.model_dump()
        elif not isinstance(result, dict):
            result = {"data": result}

        # Tool-specific claim extraction
        if tool_name == "get_cdo":
            cdo_name = result.get("cdo") or result.get("name", "unknown")
            if cdo_name:
                add_claim(f"CDO {cdo_name} exists", "CDO definition")
            parent = result.get("parent")
            if parent:
                add_claim(f"CDO {cdo_name} inherits from {parent}", "parent field")
            table = result.get("table_name")
            if table:
                add_claim(f"CDO {cdo_name} maps to table {table}", "table mapping")

        elif tool_name == "get_cdo_fields":
            fields = result.get("fields", [])
            if isinstance(fields, list) and fields:
                # Check structure of first field
                first = fields[0]
                fname_key = "field" if "field" in first else ("FieldName" if "FieldName" in first else "name")
                ftype_key = "type" if "type" in first else ("DataType" if "DataType" in first else "data_type")

                for field in fields[:10]:  # Limit claims
                    fname = field.get(fname_key, "unknown")
                    ftype = field.get(ftype_key, "unknown")
                    add_claim(f"Field {fname} is of type {ftype}", "field definition")
            else:
                add_claim(f"Retrieved {len(fields) if isinstance(fields, list) else 0} fields", "field count")

        elif tool_name == "get_event_clfs":
            for method in result.get("methods", []):
                clf_name = method.get("CLFName", method.get("clf_name", "unknown"))
                add_claim(f"Event has CLF {clf_name}", "event CLF mapping")

        elif tool_name == "get_clf":
            if result.get("clf_name"):
                add_claim(f"CLF {result['clf_name']} exists", "CLF definition")
            if result.get("code"):
                add_claim(f"CLF {result['clf_name']} has executable code", "CLF code")

        elif tool_name == "validate_clf":
            if result.get("valid"):
                add_claim(f"CLF syntax is valid", "validation result")
            else:
                for err in result.get("errors", []):
                    add_claim(f"CLF validation error: {err.get('message', 'unknown')}", "validation error")

        elif tool_name == "get_clf_execution_flow":
            if result.get("flow"):
                add_claim(f"Execution flow traced for {result.get('cdo_name', 'unknown')}.{result.get('method_name', 'unknown')}", "execution flow")

        elif tool_name == "get_field_to_column_mapping":
            if result.get("mapping", {}).get("column_name"):
                add_claim(f"Field maps to column {result['mapping']['column_name']} in table {result['mapping'].get('table_name', 'unknown')}", "column mapping")

        elif tool_name == "get_table_schema":
            cols = result.get("columns", [])
            add_claim(f"Table {result.get('table_name', 'unknown')} has {len(cols)} columns", "table schema")

        elif tool_name == "query_adhoc" or tool_name == "query_advanced":
            rows = result.get("rows", [])
            add_claim(f"Query returned {len(rows)} rows", "query result")

        return claims


# Global instance
_executor: Optional[DAGExecutor] = None


def get_executor() -> DAGExecutor:
    """Get global DAG executor."""
    global _executor
    if _executor is None:
        _executor = DAGExecutor()
    return _executor