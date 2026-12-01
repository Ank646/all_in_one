"""
Troubleshooting Agent for Opcenter Assistant V2.
Iterative evidence gathering: fetch all required → check sufficiency → fetch missing.
"""
import asyncio
import logging
from typing import Any, Dict, List, Optional, Set

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ClassificationResult,
    EntityResolutionResult,
    EvidenceBundle,
    EvidenceRecord,
    ExtractedClaim,
    RequiredInformation,
    VerificationGap,
    IntentType,
    InvestigationDepth,
    ResolvedEntity,
)
from opcenter_v2.mcp.registry import get_tool_registry, ToolCategory
from opcenter_v2.pipeline.generic_planner import get_generic_plan_builder
from opcenter_v2.pipeline.execute import get_executor
from opcenter_v2.pipeline.validate import get_validator
from opcenter_v2.domain.rules import get_domain_rules

logger = logging.getLogger(__name__)


class TroubleshootingAgent:
    """
    Iterative troubleshooting agent that:
    1. Builds initial investigation plan
    2. Executes and gathers evidence
    3. Validates if evidence is sufficient
    4. If not, identifies gaps and fetches missing evidence
    5. Repeats until sufficient or budget exhausted
    """

    def __init__(self):
        self.settings = load_settings()
        self.registry = get_tool_registry()
        self.domain_rules = get_domain_rules()
        self.plan_builder = get_generic_plan_builder()
        self.executor = get_executor()
        self.validator = get_validator()

        # Max iterations for iterative evidence gathering
        self.max_iterations = 3

        # Required evidence categories for troubleshooting
        self.required_evidence_categories = {
            "cdo_definition": ["get_cdo"],
            "event_clfs": ["get_event_clfs"],
            "execution_flow": ["get_clf_execution_flow"],
            "clf_code": ["get_clf"],
            "clf_validation": ["validate_clf"],
            "functions_used": ["get_functions"],
            "data_state": ["query_adhoc", "query_advanced"],
            "field_mappings": ["get_field_to_column_mapping", "get_table_schema"],
            "similar_cases": ["find_similar_clfs", "global_search"],
        }

    async def investigate(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        conversation_context: Optional[Any] = None,
        budget_name: str = "troubleshooting",
    ) -> EvidenceBundle:
        """
        Main entry point: run iterative troubleshooting investigation.
        """
        logger.info("Starting iterative troubleshooting investigation")

        # Track what evidence we've gathered
        all_evidence: Dict[str, EvidenceRecord] = {}
        all_provenance: Dict[str, List[str]] = {}
        iteration = 0
        total_mcp_calls = 0

        while iteration < self.max_iterations:
            iteration += 1
            logger.info(f"Troubleshooting iteration {iteration}/{self.max_iterations}")

            # Build plan for this iteration
            plan = await self._build_iteration_plan(
                classification, entity_resolution, all_evidence, iteration
            )

            if not plan.nodes:
                logger.info("No more steps to execute - stopping")
                break

            # Execute plan
            evidence_bundle = await self.executor.execute(plan, budget_name)

            # Merge new evidence
            for node_id, record in evidence_bundle.results.items():
                all_evidence[node_id] = record
                all_provenance[node_id] = evidence_bundle.provenance.get(node_id, [])

            total_mcp_calls += evidence_bundle.metrics.get("mcp_calls", 0)

            # Validate if we have sufficient evidence
            required_info = self._build_required_information(classification, entity_resolution)
            validation_result = await self.validator.validate(evidence_bundle, required_info)

            logger.info(f"Iteration {iteration} validation: passed={validation_result.passed}, confidence={validation_result.confidence:.2f}")

            if validation_result.passed and validation_result.confidence >= 0.8:
                logger.info("Sufficient evidence gathered - stopping iterations")
                break

            # Check if we can get more evidence from gaps
            if not validation_result.gaps:
                logger.info("No actionable gaps found - stopping")
                break

            # Check if we've exhausted our ability to gather more
            if not self._can_fetch_more(validation_result.gaps, all_evidence):
                logger.info("Cannot fetch more evidence for gaps - stopping")
                break

        # Build final bundle
        final_bundle = EvidenceBundle(
            results=all_evidence,
            provenance=all_provenance,
            metrics={"mcp_calls": total_mcp_calls, "iterations": iteration},
            required_information=self._build_required_information(classification, entity_resolution),
        )

        # Final validation
        final_validation = await self.validator.validate(final_bundle, final_bundle.required_information)
        final_bundle.required_information = final_bundle.required_information

        return final_bundle

    async def _build_iteration_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        existing_evidence: Dict[str, EvidenceRecord],
        iteration: int,
    ) -> "ExecutionDAG":
        """
        Build plan for this iteration, focusing on gaps from previous iterations.
        """
        # Get gaps from last validation
        # We need to pass validation result from previous iteration
        # For now, build based on what's missing

        missing_categories = self._identify_missing_categories(existing_evidence, classification)

        if iteration == 1:
            # First iteration: full initial plan
            return self.plan_builder.build_plan(classification, entity_resolution)

        # Subsequent iterations: targeted gap-filling
        return self._build_gap_filling_plan(classification, entity_resolution, missing_categories, existing_evidence)

    def _identify_missing_categories(
        self,
        existing_evidence: Dict[str, EvidenceRecord],
        classification: ClassificationResult,
    ) -> List[str]:
        """Identify which evidence categories are missing."""
        executed_tools = {record.tool for record in existing_evidence.values()}
        missing = []

        for category, tools in self.required_evidence_categories.items():
            if not any(tool in executed_tools for tool in tools):
                missing.append(category)

        return missing

    def _build_gap_filling_plan(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        missing_categories: List[str],
        existing_evidence: Dict[str, EvidenceRecord] = None,
    ) -> "ExecutionDAG":
        """Build a targeted plan to fill specific gaps."""
        from opcenter_v2.domain.models import ExecutionDAG, DAGNode

        params = self._extract_parameters(classification, entity_resolution)
        nodes = {}
        node_id = 0
        existing_evidence = existing_evidence or {}

        # Map categories to specific tool calls with parameters
        category_to_tools = {
            "cdo_definition": [("get_cdo", {"name": params.get("cdo_name", "")})],
            "event_clfs": [("get_event_clfs", {
                "cdo_name": params.get("cdo_name", ""),
                "event_name": params.get("event_name", "Execute"),
                "include_inherited": True
            })],
            "execution_flow": [("get_clf_execution_flow", {
                "cdo_name": params.get("cdo_name", ""),
                "method_name": params.get("event_name", "Execute"),
                "max_depth": 4
            })],
            "clf_code": [],  # Dynamic - needs CLF names from flow
            "clf_validation": [],  # Dynamic - needs CLF code
            "functions_used": [],  # Dynamic - needs function names from CLFs
            "data_state": [("query_adhoc", {
                "query_text": f"SELECT * FROM {params.get('cdo_name', '')} WHERE 1=0",
                "dry_run": True
            })],
            "field_mappings": [
                ("get_field_to_column_mapping", {
                    "class_name": params.get("cdo_name", ""),
                    "field_name": params.get("field_name", "")
                }),
                ("get_table_schema", {
                    "table_name": params.get("table_name", ""),
                    "include_columns": True,
                    "include_indexes": True
                }),
            ],
            "similar_cases": [
                ("find_similar_clfs", {"clf_name": params.get("clf_name", "")}),
                ("global_search", {
                    "keyword": params.get("error_message", params.get("cdo_name", "")),
                    "entity_types": "clf_content,query_content",
                    "limit": 20
                }),
            ],
        }

        for category in missing_categories:
            for tool_name, tool_params in category_to_tools.get(category, []):
                node_id += 1
                nid = f"gapfill_{category}_{node_id}_{tool_name}"
                nodes[nid] = DAGNode(
                    id=nid,
                    tool=tool_name,
                    params=tool_params,
                    depends_on=[],
                    cacheable=True,
                )

        # If we have CLF names from execution flow, add clf_code and validation steps
        clf_names = self._extract_clf_names_from_evidence(existing_evidence)
        if clf_names and ("clf_code" in missing_categories or "clf_validation" in missing_categories):
            for clf_name in clf_names:
                node_id += 1
                nid = f"gapfill_clf_{node_id}_get_clf"
                nodes[nid] = DAGNode(
                    id=nid,
                    tool="get_clf",
                    params={"clf_name": clf_name, "include_code": True, "include_description": True},
                    depends_on=[],
                    cacheable=True,
                )

                node_id += 1
                nid = f"gapfill_clf_{node_id}_validate_clf"
                nodes[nid] = DAGNode(
                    id=nid,
                    tool="validate_clf",
                    params={"clf_code": "{{steps.gapfill_clf_{node_id-1}_get_clf.result.code}}"},
                    depends_on=[f"gapfill_clf_{node_id-1}_get_clf"],
                    cacheable=True,
                )

                node_id += 1
                nid = f"gapfill_clf_{node_id}_get_functions"
                nodes[nid] = DAGNode(
                    id=nid,
                    tool="get_functions",
                    params={"names": "{{extract_function_names}}", "include_description": True, "include_parameters": True},
                    depends_on=[f"gapfill_clf_{node_id-2}_get_clf"],
                    cacheable=True,
                )

        return ExecutionDAG(
            nodes=nodes,
            inputs=params,
            outputs=list(nodes.keys()),
        )

    def _extract_clf_names_from_evidence(self, evidence: Dict[str, EvidenceRecord]) -> List[str]:
        """Extract CLF names from execution flow results."""
        clf_names = set()
        for record in evidence.values():
            if record.tool == "get_clf_execution_flow":
                flow = record.raw_result.get("flow", {})
                # Navigate flow structure to find CLF names
                clf_names.update(self._extract_clf_names_from_flow(flow))
            elif record.tool == "get_event_clfs":
                for method in record.raw_result.get("methods", []):
                    clf_name = method.get("CLFName", method.get("clf_name"))
                    if clf_name:
                        clf_names.add(clf_name)
        return list(clf_names)

    def _extract_clf_names_from_flow(self, flow: Any) -> List[str]:
        """Recursively extract CLF names from execution flow."""
        names = []
        if isinstance(flow, dict):
            if "clf_name" in flow:
                names.append(flow["clf_name"])
            if "children" in flow:
                for child in flow["children"]:
                    names.extend(self._extract_clf_names_from_flow(child))
            if "steps" in flow:
                for step in flow["steps"]:
                    names.extend(self._extract_clf_names_from_flow(step))
        elif isinstance(flow, list):
            for item in flow:
                names.extend(self._extract_clf_names_from_flow(item))
        return names

    def _extract_parameters(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
    ) -> Dict[str, Any]:
        """Extract parameters from classification and entities."""
        params = {}
        params.update(classification.constraints)

        for entity in entity_resolution.resolved:
            if entity.type.value == "CDO":
                params.setdefault("cdo_name", entity.name)
            elif entity.type.value == "EVENT":
                params.setdefault("event_name", entity.name)
            elif entity.type.value == "FIELD":
                params.setdefault("field_name", entity.name)
            elif entity.type.value == "CLF":
                params.setdefault("clf_name", entity.name)
            elif entity.type.value == "TABLE":
                params.setdefault("table_name", entity.name)

        params["investigation_depth"] = classification.investigation_depth.value
        params["requires_live_data"] = classification.requires_live_data

        return params

    def _build_required_information(
        self,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
    ) -> List[RequiredInformation]:
        """Build required information list for troubleshooting."""
        required = []

        # Required: CDO definition
        required.append(RequiredInformation(
            id="req_cdo_definition",
            description="CDO definition and structure",
            entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CDO"],
            candidate_tools=["get_cdo"],
        ))

        # Required: Event CLFs
        event_name = classification.constraints.get("event_name", "Execute")
        required.append(RequiredInformation(
            id="req_event_clfs",
            description=f"CLFs attached to {event_name} event",
            entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CDO"],
            candidate_tools=["get_event_clfs"],
        ))

        # Required: Execution flow
        required.append(RequiredInformation(
            id="req_execution_flow",
            description="Complete execution flow of event",
            entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CDO"],
            candidate_tools=["get_clf_execution_flow"],
        ))

        # Required: CLF code for each CLF in flow
        required.append(RequiredInformation(
            id="req_clf_code",
            description="CLF code for validation and analysis",
            entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CLF"],
            candidate_tools=["get_clf"],
        ))

        # Required: CLF validation
        required.append(RequiredInformation(
            id="req_clf_validation",
            description="CLF syntax validation results",
            entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CLF"],
            candidate_tools=["validate_clf"],
        ))

        # Required: Functions used
        required.append(RequiredInformation(
            id="req_functions",
            description="Functions called in CLFs",
            entity_refs=[],
            candidate_tools=["get_functions"],
        ))

        # Conditional: Data state (if live data requested)
        if classification.requires_live_data:
            required.append(RequiredInformation(
                id="req_data_state",
                description="Current data state for troubleshooting",
                entity_refs=[e for e in entity_resolution.resolved if e.type.value == "CDO"],
                candidate_tools=["query_adhoc", "query_advanced"],
            ))

        # Conditional: Field mappings (if field mentioned)
        if any(e.type.value == "FIELD" for e in entity_resolution.resolved):
            required.append(RequiredInformation(
                id="req_field_mappings",
                description="Field to database column mappings",
                entity_refs=[e for e in entity_resolution.resolved if e.type.value == "FIELD"],
                candidate_tools=["get_field_to_column_mapping", "get_table_schema"],
            ))

        # Conditional: Similar cases (if error message provided)
        if classification.constraints.get("error_message"):
            required.append(RequiredInformation(
                id="req_similar_cases",
                description="Similar error cases and resolutions",
                entity_refs=[],
                candidate_tools=["find_similar_clfs", "global_search"],
            ))

        return required

    def _can_fetch_more(
        self,
        gaps: List[VerificationGap],
        existing_evidence: Dict[str, EvidenceRecord],
    ) -> bool:
        """Check if we can fetch more evidence for the gaps."""
        executed_tools = {record.tool for record in existing_evidence.values()}

        for gap in gaps:
            # Check if we have tools that could address this gap but haven't used them
            for affected_tool in gap.affected_tools:
                if affected_tool not in executed_tools:
                    return True

            # Check gap type
            if gap.gap_type in ["missing_evidence", "partial_execution"]:
                return True

        return False


# Global instance
_troubleshooting_agent: Optional[TroubleshootingAgent] = None


def get_troubleshooting_agent() -> TroubleshootingAgent:
    """Get global troubleshooting agent."""
    global _troubleshooting_agent
    if _troubleshooting_agent is None:
        _troubleshooting_agent = TroubleshootingAgent()
    return _troubleshooting_agent