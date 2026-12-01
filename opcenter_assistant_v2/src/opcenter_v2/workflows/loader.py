"""
Workflow Loader for Opcenter Assistant V2.
Loads YAML workflow templates and converts them to ExecutionDAGs.
Supports composition, extension, and parameter binding.
"""
import logging
import yaml
from pathlib import Path
from typing import Any, Dict, List, Optional, Set
from copy import deepcopy

from opcenter_v2.config import get_workflows_dir
from opcenter_v2.domain.models import (
    ExecutionDAG,
    DAGNode,
    ExecutionStrategy,
)
from opcenter_v2.mcp.registry import get_tool_registry

logger = logging.getLogger(__name__)


class WorkflowTemplate:
    """Represents a loaded workflow template."""

    def __init__(self, name: str, data: Dict[str, Any]):
        self.name = name
        self.version = data.get("version", "1.0")
        self.description = data.get("description", "")
        self.intent_types = data.get("intent_types", [])
        self.inputs = data.get("inputs", [])
        self.steps = data.get("steps", [])
        self.outputs = data.get("outputs", [])
        self.answer_contract = data.get("answer_contract", "")
        self.extends = data.get("extends", [])

    def get_input_defaults(self) -> Dict[str, Any]:
        """Get default values for inputs."""
        defaults = {}
        for inp in self.inputs:
            if "default" in inp:
                defaults[inp["name"]] = inp["default"]
        return defaults


class WorkflowLoader:
    """
    Loads and manages workflow templates.
    Supports template inheritance (extends) and composition.
    """

    def __init__(self):
        self._templates: Dict[str, WorkflowTemplate] = {}
        self._load_all_templates()

    def _load_all_templates(self):
        """Load all YAML workflow templates from config/workflows."""
        workflows_dir = get_workflows_dir()
        if not workflows_dir.exists():
            logger.warning(f"Workflows directory not found: {workflows_dir}")
            return

        for yaml_file in workflows_dir.glob("*.yaml"):
            try:
                with open(yaml_file, "r") as f:
                    data = yaml.safe_load(f)
                name = data.get("name") or yaml_file.stem
                self._templates[name] = WorkflowTemplate(name, data)
                logger.debug(f"Loaded workflow template: {name}")
            except Exception as e:
                logger.error(f"Failed to load workflow {yaml_file}: {e}")

        # Resolve extends
        self._resolve_extends()

        logger.info(f"Loaded {len(self._templates)} workflow templates")

    def _resolve_extends(self):
        """Resolve template inheritance."""
        # Process in dependency order
        processed = set()

        def process(name: str):
            if name in processed:
                return
            template = self._templates.get(name)
            if not template:
                return

            for parent_name in template.extends:
                process(parent_name)
                parent = self._templates.get(parent_name)
                if parent:
                    # Merge steps (parent steps first, then child overrides/adds)
                    parent_steps = {s["id"]: s for s in parent.steps}
                    child_steps = {s["id"]: s for s in template.steps}
                    # Parent steps not overridden by child
                    merged_steps = list(parent.steps)
                    for step in template.steps:
                        if step["id"] in parent_steps:
                            # Override - replace
                            merged_steps = [s for s in merged_steps if s["id"] != step["id"]]
                        merged_steps.append(step)
                    template.steps = merged_steps

                    # Merge inputs
                    parent_inputs = {i["name"]: i for i in parent.inputs}
                    for inp in template.inputs:
                        parent_inputs[inp["name"]] = inp
                    template.inputs = list(parent_inputs.values())

                    # Merge outputs
                    parent_outputs = {o["name"]: o for o in parent.outputs}
                    for out in template.outputs:
                        parent_outputs[out["name"]] = out
                    template.outputs = list(parent_outputs.values())

                    # Use child's answer_contract if specified, else parent's
                    if not template.answer_contract and parent.answer_contract:
                        template.answer_contract = parent.answer_contract

            processed.add(name)

        for name in list(self._templates.keys()):
            process(name)

    def template_exists(self, name: str) -> bool:
        """Check if a template exists."""
        return name in self._templates

    def get_template(self, name: str) -> Optional[WorkflowTemplate]:
        """Get a workflow template by name."""
        return self._templates.get(name)

    def list_templates(self) -> List[str]:
        """List all template names."""
        return list(self._templates.keys())

    def get_templates_for_intent(self, intent: str) -> List[str]:
        """Get templates that handle a specific intent."""
        return [
            name for name, t in self._templates.items()
            if intent in t.intent_types
        ]

    def build_dag(
        self,
        template_name: str,
        inputs: Dict[str, Any],
        intent: Optional[str] = None
    ) -> ExecutionDAG:
        """
        Build an ExecutionDAG from a template with bound inputs.
        Handles foreach, depends_on, parallel_group, condition.
        """
        template = self.get_template(template_name)
        if not template:
            raise ValueError(f"Template not found: {template_name}")

        # Merge inputs with defaults
        merged_inputs = template.get_input_defaults()
        merged_inputs.update(inputs)
        # Add intent to inputs for condition evaluation
        if intent:
            merged_inputs["intent"] = intent
        # Add workflow template name for contract conditions
        merged_inputs["workflow_template"] = template_name

        # Build nodes
        nodes = {}
        node_outputs = {}  # Track node IDs for output references

        for step in template.steps:
            # Check condition
            if "condition" in step:
                if not self._evaluate_condition(step["condition"], merged_inputs, nodes):
                    logger.debug(f"Skipping step {step['id']} due to condition")
                    continue

            # Handle foreach
            if "foreach" in step:
                # This will be expanded at execution time
                # For now, create a single node with foreach marker
                node = self._create_node(step, merged_inputs, template_name)
                nodes[node.id] = node
            else:
                node = self._create_node(step, merged_inputs, template_name)
                nodes[node.id] = node

            # Track outputs
            for output in template.outputs:
                if output["from"] == step["id"] or output["from"].startswith(f"steps.{step['id']}."):
                    node_outputs[output["name"]] = step["id"]

        return ExecutionDAG(
            nodes=nodes,
            inputs=merged_inputs,
            outputs=list(node_outputs.keys())
        )

    def _create_node(self, step: Dict[str, Any], inputs: Dict[str, Any], template_name: str) -> DAGNode:
        """Create a DAGNode from a workflow step."""
        # Bind parameters
        params = {}
        for key, value in step.get("params", {}).items():
            params[key] = self._bind_param(value, inputs, template_name)

        return DAGNode(
            id=step["id"],
            tool=step["tool"],
            params=params,
            depends_on=step.get("depends_on", []),
            parallel_group=step.get("parallel_group"),
            foreach=step.get("foreach"),
            max_parallel=step.get("max_parallel", 5),
            timeout_ms=step.get("timeout_ms", 30000),
            cacheable=step.get("cacheable", True),
            validation=step.get("validation"),
            dry_run=params.get("dry_run", False),
        )

    def _bind_param(self, value: Any, inputs: Dict[str, Any], template_name: str) -> Any:
        """Bind a parameter value, resolving {{...}} templates."""
        if isinstance(value, str) and value.startswith("{{") and value.endswith("}}"):
            expr = value[2:-2].strip()
            return self._evaluate_expression(expr, inputs, template_name)
        elif isinstance(value, dict):
            return {k: self._bind_param(v, inputs, template_name) for k, v in value.items()}
        elif isinstance(value, list):
            return [self._bind_param(v, inputs, template_name) for v in value]
        return value

    def _evaluate_expression(self, expr: str, inputs: Dict[str, Any], template_name: str) -> Any:
        """Evaluate a template expression."""
        # Simple expressions: inputs.xxx, steps.yyy.result.zzz
        if expr.startswith("inputs."):
            key = expr[7:]
            return inputs.get(key)
        elif expr.startswith("steps."):
            # This would need execution-time resolution
            # For now return the expression as-is for later resolution
            return f"__EXPR__{expr}__"
        return expr

    def _evaluate_condition(self, condition: str, inputs: Dict[str, Any], nodes: Dict[str, DAGNode]) -> bool:
        """Evaluate a condition expression."""
        # Simple condition evaluation
        if condition.startswith("{{") and condition.endswith("}}"):
            expr = condition[2:-2].strip()

            # Handle simple comparisons - split only on first occurrence
            if "==" in expr:
                left, right = expr.split("==", 1)
                left_val = self._get_value(left.strip(), inputs, nodes)
                right_val = self._get_value(right.strip(), inputs, nodes)
                return left_val == right_val
            elif "!=" in expr:
                left, right = expr.split("!=", 1)
                left_val = self._get_value(left.strip(), inputs, nodes)
                right_val = self._get_value(right.strip(), inputs, nodes)
                return left_val != right_val
            elif "contains" in expr:
                left, right = expr.split("contains", 1)
                left_val = self._get_value(left.strip(), inputs, nodes)
                right_val = self._get_value(right.strip(), inputs, nodes)
                return right_val in str(left_val) if left_val else False
            else:
                # Boolean evaluation
                val = self._get_value(expr, inputs, nodes)
                return bool(val)

        return True

    def _get_value(self, expr: str, inputs: Dict[str, Any], nodes: Dict[str, DAGNode]) -> Any:
        """Get value from inputs or node results."""
        expr = expr.strip()
        if expr.startswith("inputs."):
            return inputs.get(expr[7:])
        elif expr.startswith("steps."):
            # Would need execution results - return placeholder
            return None
        return expr


# Global instance
_loader: Optional[WorkflowLoader] = None


def get_workflow_loader() -> WorkflowLoader:
    """Get global workflow loader."""
    global _loader
    if _loader is None:
        _loader = WorkflowLoader()
    return _loader