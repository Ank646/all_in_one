"""
Plan Resolver for Opcenter Assistant V2.
Stage 2: Uses LLM to generate execution plans when templates don't match.
Falls back to template-based execution when available.
"""
import logging
import json
from typing import Any, Dict, List, Optional

import instructor
from openai import AsyncOpenAI

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ClassificationResult,
    ExecutionStrategyResult,
    ExecutionStrategy,
    ExecutionDAG,
    DAGNode,
    EntityResolutionResult,
)
from opcenter_v2.workflows.loader import get_workflow_loader
from opcenter_v2.domain.rules import get_domain_rules

logger = logging.getLogger(__name__)


class PlanResolver:
    """
    Resolves a classification + strategy into an executable ExecutionDAG.
    Uses LLM for novel queries, templates for known patterns.
    """

    def __init__(self):
        self.settings = load_settings()
        self.workflow_loader = get_workflow_loader()
        self.domain_rules = get_domain_rules()

    async def resolve(
        self,
        classification: ClassificationResult,
        strategy: ExecutionStrategyResult,
        entity_resolution: EntityResolutionResult,
        conversation_context: Optional[Any] = None
    ) -> ExecutionDAG:
        """
        Build ExecutionDAG from classification and strategy.
        """
        logger.info(f"Resolving plan for intent={classification.intent.value}, strategy={strategy.strategy.value}")

        if strategy.strategy == ExecutionStrategy.DIRECT_TEMPLATE:
            return self._resolve_direct_template(classification, strategy, entity_resolution)
        elif strategy.strategy == ExecutionStrategy.TEMPLATE_PLAN:
            return self._resolve_template_plan(classification, strategy, entity_resolution)
        elif strategy.strategy == ExecutionStrategy.COMPOSED_PLAN:
            return await self._resolve_composed_plan(classification, strategy, entity_resolution)
        elif strategy.strategy == ExecutionStrategy.FALLBACK_PLANNER:
            return self._resolve_fallback_plan(classification, entity_resolution)
        else:
            raise ValueError(f"Unknown strategy: {strategy.strategy}")

    def _resolve_direct_template(
        self,
        classification: ClassificationResult,
        strategy: ExecutionStrategyResult,
        entity_resolution: EntityResolutionResult
    ) -> ExecutionDAG:
        """Fast path: bind params to template and execute."""
        inputs = self._build_inputs(classification, entity_resolution)
        dag = self.workflow_loader.build_dag(
            strategy.workflow_template,
            inputs,
            classification.intent.value
        )
        logger.info(f"Direct template DAG: {len(dag.nodes)} nodes")
        return dag

    def _resolve_template_plan(
        self,
        classification: ClassificationResult,
        strategy: ExecutionStrategyResult,
        entity_resolution: EntityResolutionResult
    ) -> ExecutionDAG:
        """Standard path: full plan resolution with domain rules."""
        inputs = self._build_inputs(classification, entity_resolution)
        inputs = self._apply_domain_rules(inputs, classification)
        dag = self.workflow_loader.build_dag(
            strategy.workflow_template,
            inputs,
            classification.intent.value
        )
        dag = self._optimize_dag(dag)
        logger.info(f"Template plan DAG: {len(dag.nodes)} nodes")
        return dag

    async def _resolve_composed_plan(
        self,
        classification: ClassificationResult,
        strategy: ExecutionStrategyResult,
        entity_resolution: EntityResolutionResult
    ) -> ExecutionDAG:
        """Use LLM to compose a plan for complex cross-domain queries."""
        # Try LLM-based plan generation first
        dag = await self._llm_generate_plan(classification, entity_resolution, strategy)
        if dag:
            return dag

        # Fallback to primary template
        inputs = self._build_inputs(classification, entity_resolution)
        inputs = self._apply_domain_rules(inputs, classification)
        primary_dag = self.workflow_loader.build_dag(
            strategy.workflow_template,
            inputs,
            classification.intent.value
        )
        return self._optimize_dag(primary_dag)

    async def _llm_generate_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        strategy: ExecutionStrategyResult
    ) -> Optional[ExecutionDAG]:
        """Generate a custom execution plan using LLM."""
        try:
            # Build available tools summary
            tool_registry = self.workflow_loader.registry if hasattr(self.workflow_loader, 'registry') else None

            # Use the tool registry to get tool schemas
            from opcenter_v2.mcp.registry import get_tool_registry
            registry = get_tool_registry()

            # Build tool catalog for LLM
            tools_catalog = {}
            for tool_name in registry.list_all():
                meta = registry.get_metadata(tool_name)
                tools_catalog[tool_name] = {
                    "description": meta.description,
                    "input_schema": meta.input_model,  # Already a string (class name)
                    "category": meta.category.value,
                    "side_effect": meta.side_effect.value,
                    "parallel_safe": meta.parallel_safe,
                    "cacheable": meta.cacheable,
                }

            # Build prompt for LLM
            prompt = self._build_planner_prompt(
                classification, entity_resolution, strategy, tools_catalog
            )

            # Call LLM via instructor
            client = self._get_llm_client()
            if not client:
                return None

            result = await client.chat.completions.create(
                model=self.settings.models.fallback_planner,
                messages=[{"role": "user", "content": prompt}],
                response_model=ExecutionDAG,
                temperature=0.0,
                max_retries=2,
            )

            # Validate and optimize
            result = self._validate_and_optimize_dag(result)
            logger.info(f"LLM-generated plan: {len(result.nodes)} nodes")
            return result

        except Exception as e:
            logger.warning(f"LLM plan generation failed: {e}")
            return None

    def _build_planner_prompt(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        strategy: ExecutionStrategyResult,
        tools_catalog: Dict[str, Any]
    ) -> str:
        """Build prompt for LLM plan generation."""

        # Summarize tools by category
        tools_by_category = {}
        for name, info in tools_catalog.items():
            cat = info["category"]
            if cat not in tools_by_category:
                tools_by_category[cat] = []
            tools_by_category[cat].append(f"{name}: {info['description']}")

        tools_summary = "\n".join([
            f"{cat}:\n  " + "\n  ".join(tools)
            for cat, tools in tools_by_category.items()
        ])

        entities_str = ", ".join([f"{e.type.value}:{e.name}" for e in entity_resolution.resolved])

        return f"""You are an Opcenter investigation planner. Generate an ExecutionDAG for this query.

USER QUERY: {classification.reasoning}
INTENT: {classification.intent.value}
ENTITIES: {entities_str}
CONSTRAINTS: {classification.constraints}
INVESTIGATION DEPTH: {classification.investigation_depth.value}

AVAILABLE TOOLS (by category):
{tools_summary}

REQUIREMENTS:
1. Only use tools from the catalog above
2. Include validation steps (validate_clf for CLF code, cross-references)
3. Use parallel_group for independent calls
4. Use depends_on for sequential dependencies
5. Set cacheable=true for read-only tools
6. Set dry_run=true for write tools
7. Max 20 nodes total
8. Output MUST be valid ExecutionDAG JSON

OUTPUT SCHEMA (ExecutionDAG):
{{
  "nodes": {{
    "node_id": {{
      "id": "string",
      "tool": "string",
      "params": {{}},
      "depends_on": ["node_id"],
      "parallel_group": "string|null",
      "foreach": "string|null",
      "max_parallel": 5,
      "timeout_ms": 30000,
      "cacheable": true,
      "validation": "string|null",
      "dry_run": false
    }}
  }},
  "inputs": {{}},
  "outputs": ["node_id"]
}}

Generate a plan that answers the user's question with complete evidence."""


    def _get_llm_client(self):
        """Get instructor client for LLM calls."""
        try:
            from opcenter_v2.config import load_settings
            settings = load_settings()
            if settings.llm_gateway.url and settings.llm_gateway.team_id:
                return instructor.from_openai(
                    AsyncOpenAI(
                        base_url=settings.llm_gateway.url,
                        api_key=settings.llm_gateway.team_id,
                    ),
                    mode=instructor.Mode.JSON
                )
        except Exception as e:
            logger.debug(f"LLM client not available: {e}")
        return None

    def _validate_and_optimize_dag(self, dag: ExecutionDAG) -> ExecutionDAG:
        """Validate DAG and apply optimizations."""
        # Check all tools exist
        from opcenter_v2.mcp.registry import get_tool_registry
        registry = get_tool_registry()

        for node_id, node in dag.nodes.items():
            if not registry.list_all().__contains__(node.tool):
                raise ValueError(f"Unknown tool: {node.tool}")

            # Validate params against schema
            try:
                input_model = registry.get_input_model(node.tool)
                input_model(**node.params)
            except Exception as e:
                raise ValueError(f"Invalid params for {node.tool}: {e}")

        # Check for cycles
        self._validate_acyclic(dag.nodes)

        # Deduplicate
        dag = self._optimize_dag(dag)

        return dag

    def _resolve_fallback_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult
    ) -> ExecutionDAG:
        """Fallback: use generic investigation based on fallback_plan."""
        inputs = self._build_inputs(classification, entity_resolution)
        fallback_tools = classification.fallback_plan or ["global_search"]

        nodes = {}
        for i, tool_name in enumerate(fallback_tools):
            node_id = f"fallback_{i}_{tool_name}"
            params = self._build_fallback_params(tool_name, inputs, classification)
            nodes[node_id] = DAGNode(
                id=node_id,
                tool=tool_name,
                params=params,
                depends_on=[f"fallback_{i-1}_{fallback_tools[i-1]}"] if i > 0 else [],
                cacheable=True,
            )

        return ExecutionDAG(
            nodes=nodes,
            inputs=inputs,
            outputs=list(nodes.keys())
        )

    def _build_inputs(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult
    ) -> Dict[str, Any]:
        """Build workflow inputs from classification and resolved entities."""
        inputs = {}
        inputs.update(classification.constraints)

        for entity in entity_resolution.resolved:
            if entity.type.value == "CDO":
                inputs.setdefault("cdo_name", entity.name)
            elif entity.type.value == "EVENT":
                inputs.setdefault("event_name", entity.name)
            elif entity.type.value == "FIELD":
                inputs.setdefault("field_name", entity.name)
            elif entity.type.value == "CLF":
                inputs.setdefault("clf_name", entity.name)
            elif entity.type.value == "API":
                inputs.setdefault("api_name", entity.name)
            elif entity.type.value == "TABLE":
                inputs.setdefault("table_name", entity.name)
            elif entity.type.value == "FUNCTION":
                inputs.setdefault("function_name", entity.name)

        return inputs

    def _apply_domain_rules(
        self,
        inputs: Dict[str, Any],
        classification: ClassificationResult
    ) -> Dict[str, Any]:
        """Apply domain rules to adjust inputs."""
        if "cdo_name" in inputs and classification.intent.value == "modeling_create":
            cdo_name = inputs["cdo_name"]
            if self.domain_rules.is_revisioned(cdo_name):
                pass

        if "api_name" in inputs and "params_json" in inputs:
            import json
            try:
                params = json.loads(inputs["params_json"])
                missing = self.domain_rules.check_api_params(inputs["api_name"], params)
                if missing:
                    logger.warning(f"Missing required API params for {inputs['api_name']}: {missing}")
            except json.JSONDecodeError:
                pass

        return inputs

    def _build_fallback_params(
        self,
        tool_name: str,
        inputs: Dict[str, Any],
        classification: ClassificationResult
    ) -> Dict[str, Any]:
        """Build parameters for fallback tool calls."""
        params = {}

        if tool_name == "global_search":
            params["keyword"] = inputs.get("cdo_name", "")
            params["entity_types"] = "cdo,clf,function,query,table"
            params["names_only"] = True
            params["limit"] = 20

        elif tool_name in ["get_cdo", "get_cdo_fields", "get_cdo_hierarchy"]:
            params["name"] = inputs.get("cdo_name", "")

        elif tool_name == "get_event_clfs":
            params["cdo_name"] = inputs.get("cdo_name", "")
            params["event_name"] = inputs.get("event_name", "Execute")
            params["include_inherited"] = True

        elif tool_name == "get_clf_execution_flow":
            params["cdo_name"] = inputs.get("cdo_name", "")
            params["method_name"] = inputs.get("event_name", "Execute")
            params["max_depth"] = 3

        return params

    def _optimize_dag(self, dag: ExecutionDAG) -> ExecutionDAG:
        """Optimize DAG: deduplicate, validate dependencies."""
        seen = {}
        new_nodes = {}
        id_mapping = {}

        for node_id, node in dag.nodes.items():
            key = (node.tool, tuple(sorted(node.params.items())))
            if key in seen:
                old_id = seen[key]
                id_mapping[node_id] = old_id
            else:
                seen[key] = node_id
                new_nodes[node_id] = node

        for node in new_nodes.values():
            new_deps = []
            for dep in node.depends_on:
                new_deps.append(id_mapping.get(dep, dep))
            node.depends_on = new_deps

        self._validate_acyclic(new_nodes)
        dag.nodes = new_nodes
        return dag

    def _validate_acyclic(self, nodes: Dict[str, DAGNode]):
        """Validate DAG has no cycles."""
        from collections import deque
        in_degree = {nid: 0 for nid in nodes}
        for node in nodes.values():
            for dep in node.depends_on:
                if dep in in_degree:
                    in_degree[dep] += 1

        queue = deque([nid for nid, deg in in_degree.items() if deg == 0])
        processed = 0

        while queue:
            nid = queue.popleft()
            processed += 1
            node = nodes[nid]
            for dep in node.depends_on:
                if dep in in_degree:
                    in_degree[dep] -= 1
                    if in_degree[dep] == 0:
                        queue.append(dep)

        if processed != len(nodes):
            raise ValueError("DAG contains cycles!")


# Global instance
_plan_resolver: Optional[PlanResolver] = None


def get_plan_resolver() -> PlanResolver:
    """Get global plan resolver."""
    global _plan_resolver
    if _plan_resolver is None:
        _plan_resolver = PlanResolver()
    return _plan_resolver