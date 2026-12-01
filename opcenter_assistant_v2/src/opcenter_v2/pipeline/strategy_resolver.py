"""
Strategy Resolver for Opcenter Assistant V2.
Stage 1.5: Routes classified queries to appropriate execution strategy.
Determines: DIRECT_TEMPLATE, TEMPLATE_PLAN, COMPOSED_PLAN, or FALLBACK_PLANNER.
"""
import logging
from typing import Any, Dict, List, Optional

from opcenter_v2.domain.models import (
    ClassificationResult,
    ExecutionStrategyResult,
    ExecutionStrategy,
    InvestigationDepth,
)
from opcenter_v2.workflows.loader import get_workflow_loader

logger = logging.getLogger(__name__)


class StrategyResolver:
    """
    Resolves execution strategy from classification result.
    Optimizes for minimum necessary MCP calls without compromising completeness.
    """

    # Simple intents that can use DIRECT_TEMPLATE
    SIMPLE_INTENTS = {
        "cdo_definition",
        "cdo_fields",
        "cdo_inheritance",
        "clf_definition",
        "function_discovery",
        "function_parameters",
        "database_schema",
        "api_discovery",
        "modeling_get",
        "modeling_list",
        "global_search",
    }

    # Standard intents with known workflow templates
    STANDARD_WORKFLOWS = {
        "cdo_definition": "cdo_investigation",
        "cdo_fields": "cdo_investigation",
        "cdo_inheritance": "cdo_investigation",
        "cdo_db_mapping": "field_mapping",
        "clf_definition": "clf_investigation",
        "clf_execution_flow": "clf_investigation",
        "event_execution": "event_execution",
        "function_discovery": "clf_investigation",
        "function_parameters": "clf_investigation",
        "database_schema": "data_query",
        "sql_investigation": "data_query",
        "api_discovery": "api_investigation",
        "api_request_build": "api_investigation",
        "modeling_get": "modeling_crud",
        "modeling_list": "modeling_crud",
        "modeling_create": "modeling_crud",
        "modeling_update": "modeling_crud",
        "modeling_delete": "modeling_crud",
        "modeling_event": "modeling_crud",
        "global_search": "global_search",
        "live_data_query": "container_rack_query",
    }

    # Complex intents that need composition
    COMPLEX_INTENTS = {
        "cross_domain",
        "troubleshooting",
        "impact_analysis",
        "live_data_query",
        "validation",
    }

    def __init__(self):
        self.workflow_loader = get_workflow_loader()

    def resolve(self, classification: ClassificationResult) -> ExecutionStrategyResult:
        """
        Determine execution strategy from classification.
        """
        intent = classification.intent.value
        depth = classification.investigation_depth
        has_template = classification.suggested_workflow is not None

        # Check if workflow template exists
        template_exists = False
        if has_template:
            template_exists = self.workflow_loader.template_exists(classification.suggested_workflow)

        # Strategy decision logic
        if intent in self.SIMPLE_INTENTS and depth == InvestigationDepth.SHALLOW and has_template and template_exists:
            # Direct template - bind params and execute, no planner overhead
            return ExecutionStrategyResult(
                strategy=ExecutionStrategy.DIRECT_TEMPLATE,
                workflow_template=classification.suggested_workflow,
                reasoning=f"Simple intent ({intent}) with shallow depth and available template"
            )

        elif intent in self.STANDARD_WORKFLOWS and has_template and template_exists:
            # Standard template plan
            return ExecutionStrategyResult(
                strategy=ExecutionStrategy.TEMPLATE_PLAN,
                workflow_template=classification.suggested_workflow,
                reasoning=f"Standard intent ({intent}) with known workflow template"
            )

        elif intent in self.COMPLEX_INTENTS or depth == InvestigationDepth.DEEP:
            # Complex - may need composed plan
            if has_template and template_exists:
                # Has a primary template but may need composition
                return ExecutionStrategyResult(
                    strategy=ExecutionStrategy.COMPOSED_PLAN,
                    workflow_template=classification.suggested_workflow,
                    composed_templates=self._get_composed_templates(classification),
                    reasoning=f"Complex intent ({intent}) or deep investigation - composing templates"
                )
            else:
                # No template - fallback planner
                return ExecutionStrategyResult(
                    strategy=ExecutionStrategy.FALLBACK_PLANNER,
                    reasoning=f"Complex/novel intent ({intent}) without matching template - using fallback planner"
                )

        elif not has_template or not template_exists:
            # No template match - fallback
            return ExecutionStrategyResult(
                strategy=ExecutionStrategy.FALLBACK_PLANNER,
                reasoning=f"No workflow template for intent {intent} - using fallback planner"
            )

        else:
            # Default to template plan
            return ExecutionStrategyResult(
                strategy=ExecutionStrategy.TEMPLATE_PLAN,
                workflow_template=classification.suggested_workflow,
                reasoning=f"Default template plan for {intent}"
            )

    def _get_composed_templates(self, classification: ClassificationResult) -> List[str]:
        """Determine additional templates to compose for complex queries."""
        composed = []
        intent = classification.intent.value

        # Cross-domain compositions
        if intent == "cross_domain":
            # Check for comparison patterns
            entities = classification.entities
            cdo_entities = [e for e in entities if e.type.value == "CDO"]
            if len(cdo_entities) > 1 and classification.constraints.get("compare"):
                composed.append("compare_event_execution")
            # Add relevant single-entity templates
            for entity in cdo_entities:
                if classification.constraints.get("event"):
                    composed.append("event_execution")

        elif intent == "troubleshooting":
            composed.extend(["event_execution", "clf_investigation", "data_query"])

        elif intent == "impact_analysis":
            composed.extend(["cdo_investigation", "clf_investigation", "field_mapping"])

        elif intent == "live_data_query":
            composed.append("data_query")

        return composed


# Global instance
_strategy_resolver: Optional[StrategyResolver] = None


def get_strategy_resolver() -> StrategyResolver:
    """Get global strategy resolver."""
    global _strategy_resolver
    if _strategy_resolver is None:
        _strategy_resolver = StrategyResolver()
    return _strategy_resolver