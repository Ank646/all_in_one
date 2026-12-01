"""
Evidence Validator for Opcenter Assistant V2.
Stage 4: Validates evidence against answer contracts and performs deterministic checks.
"""
import logging
import re
from typing import Any, Dict, List, Optional, Set

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    EvidenceBundle,
    EvidenceRecord,
    VerifiedEvidence,
    ValidationResult,
    VerificationGap,
    AnswerContract,
    IntentType,
    ExtractedClaim,
)
from opcenter_v2.workflows.contracts import get_contract_loader
from opcenter_v2.mcp.registry import get_tool_registry
from opcenter_v2.domain.rules import get_domain_rules

logger = logging.getLogger(__name__)


class EvidenceValidator:
    """
    Validates evidence against answer contracts.
    Performs deterministic checks and optional LLM gap analysis.
    """

    def __init__(self):
        self.settings = load_settings()
        self.contract_loader = get_contract_loader()
        self.registry = get_tool_registry()
        self.domain_rules = get_domain_rules()

    def validate(
        self,
        bundle: EvidenceBundle,
        classification_intent: IntentType,
        required_information: List[Any] = None,
        dag_inputs: Dict[str, Any] = None
    ) -> VerifiedEvidence:
        """
        Validate evidence bundle against contract for the intent.
        Returns VerifiedEvidence with validation result.
        """
        contract = self.contract_loader.get_contract_for_intent(classification_intent)
        if not contract:
            logger.warning(f"No answer contract for intent {classification_intent.value}")
            # Create a minimal passing validation
            validation = ValidationResult(
                passed=True,
                confidence=0.5,
                required_evidence_satisfied=True,
            )
            return VerifiedEvidence(evidence=bundle, validation=validation)

        # Run deterministic checks
        gaps = []

        # 1. Check required evidence
        gaps.extend(self._check_required_evidence(bundle, contract, classification_intent, dag_inputs))

        # 2. Check cross-references
        gaps.extend(self._check_cross_references(bundle))

        # 3. Check for conflicting results
        gaps.extend(self._check_conflicting_results(bundle))

        # 4. Check entity mismatches
        gaps.extend(self._check_entity_mismatches(bundle))

        # 5. Check stale cache
        gaps.extend(self._check_stale_cache(bundle))

        # 6. Check partial execution
        gaps.extend(self._check_partial_execution(bundle))

        # 7. Check evidence freshness
        gaps.extend(self._check_freshness(bundle))

        # 8. Check claim support
        gaps.extend(self._check_claim_support(bundle, contract))

        # 9. Check not found vs not checked
        gaps.extend(self._check_not_found_vs_not_checked(bundle, contract, classification_intent, dag_inputs))

        # 10. Check forbidden claims
        gaps.extend(self._check_forbidden_claims(bundle, contract))

        # Determine overall result
        passed = len([g for g in gaps if g.gap_type != "warning"]) == 0
        required_satisfied = len([g for g in gaps if g.gap_type == "missing_evidence"]) == 0
        cross_refs_valid = len([g for g in gaps if g.gap_type == "cross_reference"]) == 0
        forbidden_absent = len([g for g in gaps if g.gap_type == "forbidden_claim"]) == 0

        # Calculate confidence based on gaps
        confidence = self._calculate_confidence(gaps, contract)

        validation = ValidationResult(
            passed=passed,
            confidence=confidence,
            required_evidence_satisfied=required_satisfied,
            cross_references_valid=cross_refs_valid,
            forbidden_claims_absent=forbidden_absent,
            gaps=gaps,
        )

        # Generate re-plan if gaps exist and auto-replan enabled
        re_plan = None
        auto_replan = getattr(self.settings.evaluation, "auto_replan", False)
        if gaps and auto_replan:
            re_plan = self._generate_replan(gaps, bundle, classification_intent)

        return VerifiedEvidence(
            evidence=bundle,
            validation=validation,
        )

    def _check_required_evidence(
        self,
        bundle: EvidenceBundle,
        contract: AnswerContract,
        classification_intent: IntentType = None,
        dag_inputs: Dict[str, Any] = None
    ) -> List[VerificationGap]:
        """Check that all required evidence from contract is present."""
        gaps = []

        # Build context for condition evaluation
        context = {"intent": classification_intent}
        if dag_inputs:
            context.update(dag_inputs)

        for req in contract.required_evidence:
            tool = req.get("tool")
            min_count = req.get("min_count", 1)
            condition = req.get("condition", "true")

            # Evaluate condition with context
            if not self._eval_condition(condition, context):
                continue

            # Count evidence records for this tool
            count = sum(1 for r in bundle.results.values() if r.tool == tool)

            if count < min_count:
                gaps.append(VerificationGap(
                    gap_type="missing_evidence",
                    description=f"Required tool '{tool}' called {count} times, minimum {min_count} required",
                    affected_tools=[tool],
                    suggested_replan={"add_tools": [tool], "min_count": min_count}
                ))

        return gaps

    def _check_cross_references(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check cross-references between tools (field↔column, CDO↔table, etc.)."""
        gaps = []

        # Build index of results by tool
        by_tool = {}
        for record in bundle.results.values():
            if record.tool not in by_tool:
                by_tool[record.tool] = []
            by_tool[record.tool].append(record)

        # Helper to get dict from result
        def get_result_dict(record):
            raw = record.raw_result
            if hasattr(raw, 'model_dump'):
                return raw.model_dump()
            elif isinstance(raw, dict):
                return raw
            return {}

        # Check field → column mapping consistency
        if "get_cdo_fields" in by_tool and "get_field_to_column_mapping" in by_tool:
            fields_records = by_tool["get_cdo_fields"]
            mapping_records = by_tool["get_field_to_column_mapping"]

            for fields_rec in fields_records:
                fields_data = get_result_dict(fields_rec)
                fields = fields_data.get("fields", [])
                for mapping_rec in mapping_records:
                    mapping_data = get_result_dict(mapping_rec)
                    mapping = mapping_data.get("mapping", {})
                    # mapping could be a list
                    if isinstance(mapping, list) and mapping:
                        mapping = mapping[0]
                    if isinstance(mapping, dict) and mapping.get("field_name"):
                        field_names = [f.get("field", f.get("FieldName", f.get("name", ""))) for f in fields if isinstance(f, dict)]
                        if mapping["field_name"] not in field_names:
                            gaps.append(VerificationGap(
                                gap_type="cross_reference",
                                description=f"Field {mapping['field_name']} in column mapping not found in CDO fields",
                                affected_tools=["get_cdo_fields", "get_field_to_column_mapping"]
                            ))

        # Check CDO → table mapping consistency
        if "get_cdo" in by_tool and "get_cdo_to_table_mapping" in by_tool:
            cdo_records = by_tool["get_cdo"]
            mapping_records = by_tool["get_cdo_to_table_mapping"]

            for cdo_rec in cdo_records:
                cdo_data = get_result_dict(cdo_rec)
                cdo_table = cdo_data.get("table_name")
                for mapping_rec in mapping_records:
                    mapping_data = get_result_dict(mapping_rec)
                    mapping = mapping_data.get("mapping", {})
                    if isinstance(mapping, list) and mapping:
                        mapping = mapping[0]
                    mapping_table = mapping.get("table_name") if isinstance(mapping, dict) else ""
                    if cdo_table and mapping_table and cdo_table != mapping_table:
                        gaps.append(VerificationGap(
                            gap_type="cross_reference",
                            description=f"CDO table '{cdo_table}' differs from mapping table '{mapping_table}'",
                            affected_tools=["get_cdo", "get_cdo_to_table_mapping"]
                        ))

        return gaps

    def _check_conflicting_results(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check for conflicting results from different tools."""
        gaps = []

        def get_result_dict(record):
            raw = record.raw_result
            if hasattr(raw, 'model_dump'):
                return raw.model_dump()
            elif isinstance(raw, dict):
                return raw
            return {}

        # Group by tool
        by_tool = {}
        for record in bundle.results.values():
            if record.tool not in by_tool:
                by_tool[record.tool] = []
            by_tool[record.tool].append(record)

        # Check for same fact from different tools with different values
        if "get_cdo" in by_tool and "get_cdo_hierarchy" in by_tool:
            for cdo_rec in by_tool["get_cdo"]:
                cdo_data = get_result_dict(cdo_rec)
                cdo_parent = cdo_data.get("parent")
                for hier_rec in by_tool["get_cdo_hierarchy"]:
                    hier_data = get_result_dict(hier_rec)
                    ancestors = hier_data.get("ancestors", [])
                    if cdo_parent and ancestors and cdo_parent != ancestors[0]:
                        gaps.append(VerificationGap(
                            gap_type="conflicting_results",
                            description=f"CDO parent mismatch: get_cdo says '{cdo_parent}', hierarchy says '{ancestors[0]}'",
                            affected_tools=["get_cdo", "get_cdo_hierarchy"]
                        ))

        return gaps

    def _check_entity_mismatches(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check for entity mismatches in tool calls vs results."""
        gaps = []

        def get_result_dict(record):
            raw = record.raw_result
            if hasattr(raw, 'model_dump'):
                return raw.model_dump()
            elif isinstance(raw, dict):
                return raw
            return {}

        for record in bundle.results.values():
            params = record.params
            result = get_result_dict(record)

            # Common entity fields to check
            for entity_field in ["cdo_name", "clf_name", "table_name", "api_name"]:
                if entity_field in params:
                    param_value = params[entity_field]
                    # Look for corresponding field in result
                    result_field = entity_field.replace("_name", "")
                    if result_field in result:
                        result_value = result[result_field]
                        if param_value != result_value:
                            gaps.append(VerificationGap(
                                gap_type="entity_mismatch",
                                description=f"Tool called for {entity_field}='{param_value}' but result has {result_field}='{result_value}'",
                                affected_tools=[record.tool]
                            ))

        return gaps

    def _check_stale_cache(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check for stale cache entries."""
        gaps = []

        for record in bundle.results.values():
            # Check if tool is marked non-cacheable but cache was hit
            # This would need metadata from executor - simplified check
            if record.raw_result.get("_cache_hit"):
                meta = self.registry.get_metadata(record.tool)
                if not meta.cacheable:
                    gaps.append(VerificationGap(
                        gap_type="stale_cache",
                        description=f"Tool '{record.tool}' is not cacheable but cache was used",
                        affected_tools=[record.tool]
                    ))

        return gaps

    def _check_partial_execution(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check for partial execution (budget exceeded, errors)."""
        gaps = []

        # Check for failed executions
        failed = [r for r in bundle.results.values() if r.execution_status != "success"]
        if failed:
            gaps.append(VerificationGap(
                gap_type="partial_execution",
                description=f"{len(failed)} tool(s) failed during execution",
                affected_tools=[r.tool for r in failed]
            ))

        # Check metrics for budget utilization
        metrics = bundle.metrics
        if metrics.get("budget_utilization", {}).get("exceeded"):
            gaps.append(VerificationGap(
                gap_type="partial_execution",
                description="Budget exceeded during execution - results may be incomplete",
                affected_tools=[]
            ))

        return gaps

    def _check_freshness(self, bundle: EvidenceBundle) -> List[VerificationGap]:
        """Check evidence freshness timestamps."""
        gaps = []

        from datetime import datetime, timedelta
        max_age = timedelta(hours=24)  # Configurable

        for record in bundle.results.values():
            age = datetime.now() - record.freshness_ts
            if age > max_age:
                gaps.append(VerificationGap(
                    gap_type="stale_cache",
                    description=f"Evidence from '{record.tool}' is {age} old (max {max_age})",
                    affected_tools=[record.tool]
                ))

        return gaps

    def _check_claim_support(self, bundle: EvidenceBundle, contract: AnswerContract) -> List[VerificationGap]:
        """Check that claims in evidence are supported."""
        gaps = []

        # Check that extracted claims have sufficient support
        all_claims = []
        for record in bundle.results.values():
            all_claims.extend(record.extracted_claims)

        unsupported = [c for c in all_claims if c.confidence < 0.5]
        if unsupported:
            gaps.append(VerificationGap(
                gap_type="claim_unsupported",
                description=f"{len(unsupported)} claims have low confidence (<0.5)",
                affected_claims=[c.id for c in unsupported]
            ))

        return gaps

    def _check_not_found_vs_not_checked(self, bundle: EvidenceBundle, contract: AnswerContract, classification_intent: IntentType = None, dag_inputs: Dict[str, Any] = None) -> List[VerificationGap]:
        """Distinguish between 'not found' (tool called, empty result) vs 'not checked' (tool not called)."""
        gaps = []

        # Build context for condition evaluation
        context = {"intent": classification_intent}
        if dag_inputs:
            context.update(dag_inputs)

        for req in contract.required_evidence:
            tool = req.get("tool")
            condition = req.get("condition", "true")

            # Evaluate condition with context
            if not self._eval_condition(condition, context):
                continue

            called = any(r.tool == tool for r in bundle.results.values())

            if not called:
                gaps.append(VerificationGap(
                    gap_type="missing_evidence",
                    description=f"Required tool '{tool}' was not executed (not checked)",
                    affected_tools=[tool],
                    suggested_replan={"add_tools": [tool]}
                ))
            else:
                # Tool was called - check if result was empty
                records = [r for r in bundle.results.values() if r.tool == tool]
                empty_results = [r for r in records if not r.raw_result or r.raw_result == {}]
                if empty_results:
                    gaps.append(VerificationGap(
                        gap_type="not_found",
                        description=f"Tool '{tool}' was executed but returned empty results (checked, not found)",
                        affected_tools=[tool]
                    ))

        return gaps

    def _check_forbidden_claims(self, bundle: EvidenceBundle, contract: AnswerContract) -> List[VerificationGap]:
        """Check for forbidden claims in evidence."""
        gaps = []

        all_claims_text = " ".join(
            c.claim_text for r in bundle.results.values() for c in r.extracted_claims
        )

        for forbidden in contract.forbidden_claims:
            if forbidden.lower() in all_claims_text.lower():
                gaps.append(VerificationGap(
                    gap_type="forbidden_claim",
                    description=f"Forbidden claim detected: '{forbidden}'",
                    affected_claims=[]
                ))

        return gaps

    def _eval_condition(self, condition: str, context: Dict[str, Any]) -> bool:
        """Evaluate a condition string."""
        if condition == "true" or condition == "True":
            return True
        if condition == "false" or condition == "False":
            return False

        # Evaluate simple conditions
        # Supported patterns:
        # - intent == 'value'
        # - intent in ['val1', 'val2']
        # - key provided
        # - key == 'value'
        # - key1 == 'val1' and key2 == 'val2'

        condition = condition.strip()

        # Handle "intent in [...]"
        if "intent in" in condition:
            match = re.search(r"intent\s+in\s+(\[.*?\])", condition)
            if match:
                try:
                    values = eval(match.group(1))
                    intent = context.get("intent")
                    if intent and hasattr(intent, 'value'):
                        intent = intent.value
                    return intent in values
                except:
                    pass
            return False

        # Handle "intent == 'value'" or "intent == 'value' and key provided"
        if "intent ==" in condition:
            # Split by " and "
            parts = [p.strip() for p in condition.split(" and ")]
            all_true = True
            for part in parts:
                if "intent ==" in part:
                    match = re.search(r"intent\s*==\s*['\"]([^'\"]+)['\"]", part)
                    if match:
                        expected = match.group(1)
                        intent = context.get("intent")
                        if intent and hasattr(intent, 'value'):
                            intent = intent.value
                        all_true = all_true and (intent == expected)
                    else:
                        all_true = False
                elif "provided" in part:
                    # Check if key is provided in context
                    key_match = re.search(r"(\w+)\s+provided", part)
                    if key_match:
                        key = key_match.group(1)
                        all_true = all_true and (key in context and context[key] is not None)
                    else:
                        all_true = False
                elif "workflow_template ==" in part:
                    # Check workflow template
                    match = re.search(r"workflow_template\s*==\s*['\"]([^'\"]+)['\"]", part)
                    if match:
                        expected = match.group(1)
                        all_true = all_true and (context.get("workflow_template") == expected)
                    else:
                        all_true = False
            return all_true

        # Handle "key provided"
        if "provided" in condition:
            match = re.search(r"(\w+)\s+provided", condition)
            if match:
                key = match.group(1)
                return key in context and context[key] is not None

        # Handle "key == 'value'"
        if "==" in condition and "intent" not in condition:
            match = re.search(r"(\w+)\s*==\s*['\"]([^'\"]+)['\"]", condition)
            if match:
                key = match.group(1)
                expected = match.group(2)
                return context.get(key) == expected

        # Default to true for unknown conditions
        return True

    def _calculate_confidence(self, gaps: List[VerificationGap], contract: AnswerContract) -> float:
        """Calculate confidence score based on gaps."""
        if not gaps:
            return 1.0

        # Weight by gap type
        weights = {
            "missing_evidence": 0.3,
            "cross_reference": 0.2,
            "conflicting_results": 0.25,
            "entity_mismatch": 0.2,
            "stale_cache": 0.1,
            "partial_execution": 0.3,
            "claim_unsupported": 0.15,
            "not_found": 0.1,
            "forbidden_claim": 0.4,
        }

        total_penalty = sum(weights.get(g.gap_type, 0.1) for g in gaps)
        confidence = max(0.0, 1.0 - total_penalty)

        # Apply contract thresholds
        if confidence >= contract.confidence_thresholds.get("high", 0.9):
            return confidence
        elif confidence >= contract.confidence_thresholds.get("medium", 0.7):
            return confidence
        else:
            return confidence

    def _generate_replan(
        self,
        gaps: List[VerificationGap],
        bundle: EvidenceBundle,
        intent: IntentType
    ) -> Optional[Dict[str, Any]]:
        """Generate a minimal re-plan to fill gaps."""
        # Collect suggested tools from gaps
        add_tools = set()
        for gap in gaps:
            if gap.suggested_replan and "add_tools" in gap.suggested_replan:
                add_tools.update(gap.suggested_replan["add_tools"])

        if not add_tools:
            return None

        # Build a simple re-plan DAG
        return {
            "type": "replan",
            "tools": list(add_tools),
            "reason": f"Fill {len(gaps)} validation gaps",
        }


# Global instance
_validator: Optional[EvidenceValidator] = None


def get_validator() -> EvidenceValidator:
    """Get global evidence validator."""
    global _validator
    if _validator is None:
        _validator = EvidenceValidator()
    return _validator