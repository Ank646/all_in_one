"""
Answer Synthesizer for Opcenter Assistant V2.
Stage 5: Converts verified evidence into final answer with citations.
"""
import asyncio
import logging
from typing import Any, Dict, List, Optional

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    VerifiedEvidence,
    FinalAnswer,
    Citation,
    EvidenceRecord,
    ExtractedClaim,
    AnswerContract,
    IntentType,
)
from opcenter_v2.workflows.contracts import get_contract_loader
from opcenter_v2.domain.rules import get_domain_rules

logger = logging.getLogger(__name__)


class AnswerSynthesizer:
    """
    Synthesizes final answer from verified evidence.
    Uses evidence-only context (no raw JSON) with contract-driven template.
    """

    def __init__(self):
        self.settings = load_settings()
        self.contract_loader = get_contract_loader()
        self.domain_rules = get_domain_rules()
        self._model_name = self.settings.models.synthesizer

    async def synthesize(
        self,
        verified: VerifiedEvidence,
        classification_intent: IntentType,
        original_query: str,
        conversation_context: Optional[Any] = None
    ) -> FinalAnswer:
        """
        Synthesize final answer from verified evidence using LLM.
        Falls back to template-based synthesis if LLM unavailable.
        """
        contract = self.contract_loader.get_contract_for_intent(classification_intent)

        # Compress evidence for LLM context
        evidence_summary = self._compress_evidence(verified.evidence)

        # Build citations from evidence
        citations = self._build_citations(verified.evidence)

        # Determine uncertainty markers
        uncertainty_markers = list(verified.validation.gaps) if hasattr(verified.validation, 'gaps') else []
        uncertainty_text = [g.description for g in verified.validation.gaps if g.gap_type != "warning"]

        # Try LLM synthesis first
        answer_markdown = await self._synthesize_with_llm(
            original_query,
            classification_intent,
            evidence_summary,
            contract,
            verified.validation.confidence,
            uncertainty_text
        )

        # Fallback to template-based if LLM fails
        if answer_markdown is None:
            answer_markdown = self._generate_answer(
                original_query,
                classification_intent,
                evidence_summary,
                contract,
                verified.validation.confidence,
                uncertainty_text
            )

        return FinalAnswer(
            answer_markdown=answer_markdown,
            citations=citations,
            uncertainty_markers=uncertainty_text,
            confidence=verified.validation.confidence,
            metadata={
                "intent": classification_intent.value,
                "evidence_count": len(verified.evidence.results),
                "validation_passed": verified.validation.passed,
                "gaps_count": len(verified.validation.gaps),
            }
        )

    def _compress_evidence(self, bundle: Any) -> Dict[str, Any]:
        """Compress evidence bundle into summary for LLM."""
        summary = {
            "tool_results": {},
            "key_claims": [],
            "tools_executed": [],
        }

        for node_id, record in bundle.results.items():
            tool = record.tool
            summary["tools_executed"].append(tool)

            # Get raw result as dict
            raw = record.raw_result
            if hasattr(raw, 'model_dump'):
                raw = raw.model_dump()
            elif not isinstance(raw, dict):
                raw = {"data": raw}

            # Summarize result based on tool type
            result_summary = self._summarize_tool_result(tool, raw)
            summary["tool_results"][node_id] = {
                "tool": tool,
                "summary": result_summary,
                "claims": [c.claim_text for c in record.extracted_claims],
            }

            # Collect key claims
            for claim in record.extracted_claims:
                if claim.confidence >= 0.7:
                    summary["key_claims"].append({
                        "claim": claim.claim_text,
                        "source": f"{tool}:{node_id}",
                        "confidence": claim.confidence,
                    })

        return summary

    def _summarize_tool_result(self, tool: str, result: Dict[str, Any]) -> str:
        """Create a human-readable summary of a tool result."""
        if not result:
            return "No data returned"

        if tool == "get_cdo":
            name = result.get("cdo") or result.get("name", "unknown")
            parent = result.get("parent", "none")
            table = result.get("table_name", "none")
            return f"CDO: {name}, Parent: {parent}, Table: {table}"

        elif tool == "get_cdo_fields":
            count = len(result.get("fields", []))
            return f"{count} fields retrieved"

        elif tool == "get_cdo_hierarchy":
            ancestors = result.get("ancestors", [])
            children = result.get("children", [])
            return f"Ancestors: {ancestors}, Children: {children}"

        elif tool == "get_cdo_to_table_mapping":
            mapping = result.get("mapping", [])
            if isinstance(mapping, list) and mapping:
                mapping = mapping[0]
            if isinstance(mapping, dict):
                table = mapping.get("table_name", "unknown")
                cols = [m.get("column_name", "unknown") for m in result.get("mapping", []) if isinstance(m, dict)]
                return f"Maps to table '{table}' with {len(cols)} column mappings"
            return "No table mapping found"

        elif tool == "get_event_clfs":
            methods = result.get("methods", [])
            clf_names = [m.get("CLFName", m.get("clf_name", "unknown")) for m in methods]
            return f"Event CLFs: {clf_names}"

        elif tool == "get_clf_execution_flow":
            flow = result.get("flow", {})
            return f"Execution flow traced"

        elif tool == "get_clf":
            name = result.get("clf_name", "unknown")
            ctype = result.get("clf_type", "unknown")
            has_code = bool(result.get("code"))
            return f"CLF: {name} ({ctype}), Code: {'yes' if has_code else 'no'}"

        elif tool == "validate_clf":
            valid = result.get("valid", False)
            errors = result.get("error_count", 0)
            return f"Validation: {'PASS' if valid else 'FAIL'} ({errors} errors)"

        elif tool == "get_field_to_column_mapping":
            mapping = result.get("mapping", {})
            col = mapping.get("column_name", "unknown")
            table = mapping.get("table_name", "unknown")
            return f"Maps to column '{col}' in table '{table}'"

        elif tool == "get_table_schema":
            cols = result.get("columns", [])
            return f"Table has {len(cols)} columns"

        elif tool in ["query_adhoc", "query_advanced"]:
            rows = result.get("rows", [])
            query_text = result.get("query_text", "")
            if query_text:
                return f"Query returned {len(rows)} rows\nSQL: {query_text}"
            return f"Query returned {len(rows)} rows"

        elif tool == "get_functions":
            funcs = result.get("functions", [])
            names = [f.get("name", "unknown") for f in funcs]
            return f"Functions: {names}"

        elif tool == "list_opcenter_apis":
            apis = result.get("apis", [])
            names = [a.get("name", "unknown") for a in apis]
            return f"APIs: {names}"

        elif tool == "get_opcenter_api_info":
            return f"API info retrieved with scenarios and parameters"

        elif tool == "build_opcenter_api_request":
            return f"Request preview built"

        elif tool == "global_search":
            res = result.get("results", {})
            return f"Search results across {len(res)} categories"

        return "Result retrieved"

    def _build_citations(self, bundle: Any) -> List[Citation]:
        """Build citations from evidence records."""
        citations = []

        for node_id, record in bundle.results.items():
            for claim in record.extracted_claims:
                if claim.confidence >= 0.7:
                    # Create excerpt from raw result
                    excerpt = self._create_excerpt(record.raw_result, claim.claim_text)
                    citations.append(Citation(
                        claim=claim.claim_text,
                        evidence_node=node_id,
                        tool=record.tool,
                        excerpt=excerpt,
                    ))

        return citations

    def _create_excerpt(self, result: Dict[str, Any], claim: str) -> str:
        """Create a short excerpt from result supporting the claim."""
        # Simple excerpt - take relevant fields
        if isinstance(result, dict):
            # Try to find relevant key
            for key in ["name", "clf_name", "column_name", "table_name", "fields", "methods", "code"]:
                if key in result:
                    val = result[key]
                    if isinstance(val, (str, int, float)):
                        return f"{key}: {val}"
                    elif isinstance(val, list) and len(val) <= 5:
                        return f"{key}: {val}"

        return str(result)[:200]

    def _generate_answer(
        self,
        query: str,
        intent: IntentType,
        evidence: Dict[str, Any],
        contract: Optional[AnswerContract],
        confidence: float,
        uncertainty_markers: List[str]
    ) -> str:
        """Generate final answer markdown."""
        sections = []
        seen_sections = set()

        # Header
        sections.append(f"# Answer for: {query}\n")
        sections.append(f"**Intent:** {intent.value}  \n**Confidence:** {confidence:.0%}\n")

        # Required sections from contract (deduplicated)
        if contract:
            for section in contract.required_sections:
                if section in seen_sections:
                    continue
                seen_sections.add(section)
                content = self._generate_section(section, evidence, intent)
                if content:
                    sections.append(f"## {section.replace('_', ' ').title()}\n{content}\n")

        # Key findings (deduplicated by claim text)
        seen_claims = set()
        if evidence.get("key_claims"):
            sections.append("## Key Findings\n")
            for claim in evidence["key_claims"][:10]:
                if claim["claim"] in seen_claims:
                    continue
                seen_claims.add(claim["claim"])
                sections.append(f"- {claim['claim']}  \n  *Source: {claim['source']} (confidence: {claim['confidence']:.0%})*")

        # Tools executed (deduplicated)
        if evidence.get("tools_executed"):
            sections.append("## Tools Executed\n")
            seen_tools = set()
            for tool in evidence["tools_executed"]:
                if tool in seen_tools:
                    continue
                seen_tools.add(tool)
                sections.append(f"- `{tool}`")

        # Uncertainty markers (deduplicated)
        seen_markers = set()
        if uncertainty_markers:
            sections.append("\n## Uncertainty & Limitations\n")
            for marker in uncertainty_markers:
                if marker in seen_markers:
                    continue
                seen_markers.add(marker)
                sections.append(f"- ⚠️ {marker}")

        # Confidence explanation
        sections.append(f"\n---\n*Answer confidence: {confidence:.0%} based on evidence completeness and validation.*")

        return "\n".join(sections)

    def _generate_section(
        self,
        section: str,
        evidence: Dict[str, Any],
        intent: IntentType
    ) -> str:
        """Generate content for a specific section."""
        tool_results = evidence.get("tool_results", {})

        if section == "cdo_identity":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdo":
                    return tr["summary"]

        elif section == "inheritance":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdo_hierarchy":
                    return tr["summary"]

        elif section == "fields_summary":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdo_fields":
                    return tr["summary"]

        elif section == "database_mapping":
            for node_id, tr in tool_results.items():
                if tr["tool"] in ["get_cdo_to_table_mapping", "get_field_to_column_mapping"]:
                    return tr["summary"]

        elif section == "event_and_cdo":
            parts = []
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdo":
                    parts.append(f"CDO: {tr['summary']}")
                if tr["tool"] == "get_event_clfs":
                    parts.append(f"Event CLFs: {tr['summary']}")
            return "\n".join(parts)

        elif section == "attached_clfs":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_event_clfs":
                    return tr["summary"]

        elif section == "execution_sequence":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_clf_execution_flow":
                    return tr["summary"]

        elif section == "key_functions_called":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_functions":
                    return tr["summary"]

        elif section == "conditional_logic_noted":
            return "Execution flow analysis shows potential conditional branches. Full trace recommended for production use."

        elif section == "data_impact":
            return "Event execution may modify entity state. Review CLF code for write operations."

        elif section == "field_definition":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdo_fields":
                    return tr["summary"]

        elif section == "column_mapping":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_field_to_column_mapping":
                    return tr["summary"]

        elif section == "table_context":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_table_schema":
                    return tr["summary"]

        elif section == "related_cdos":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_cdos_by_table":
                    return tr["summary"]

        elif section == "clf_identity":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_clf":
                    return tr["summary"]

        elif section == "code_summary":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_clf" and "code" in tr.get("summary", "").lower():
                    return "CLF code retrieved and validated"

        elif section == "functions_called":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_functions":
                    return tr["summary"]

        elif section == "validation_status":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "validate_clf":
                    return tr["summary"]

        elif section == "related_clfs":
            for node_id, tr in tool_results.items():
                if tr["tool"] in ["get_clfs_by_function", "find_similar_clfs"]:
                    return tr["summary"]

        elif section == "api_identity":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_opcenter_api_info":
                    return tr["summary"]

        elif section == "scenarios":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_opcenter_api_info":
                    return "API scenarios and parameters documented"

        elif section == "parameters":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_opcenter_api_info":
                    return "Parameters detailed in API info"

        elif section == "request_preview":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "build_opcenter_api_request":
                    return tr["summary"]

        elif section == "authorization_notice":
            return "⚠️ API execution requires explicit authorization. Always use dry_run first."

        elif section == "table_schema":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_table_schema":
                    return tr["summary"]

        elif section == "query_definition":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "get_query":
                    return tr["summary"]

        elif section == "results_summary":
            for node_id, tr in tool_results.items():
                if tr["tool"] in ["query_adhoc", "query_advanced"]:
                    return tr["summary"]

        elif section == "safety_notes":
            return "⚠️ Live queries execute against production database. Verify WHERE clauses for large tables."

        elif section == "cdo_info":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "query_cdo_info":
                    return tr["summary"]

        elif section == "operation_performed":
            for node_id, tr in tool_results.items():
                if tr["tool"].startswith("modeling_"):
                    return tr["summary"]

        elif section == "result":
            for node_id, tr in tool_results.items():
                if tr["tool"].startswith("modeling_"):
                    return tr["summary"]

        elif section == "dry_run_status":
            return "Operation executed in dry-run mode. No changes persisted."

        elif section == "search_summary":
            for node_id, tr in tool_results.items():
                if tr["tool"] == "global_search":
                    return tr["summary"]

        elif section == "top_results":
            for node_id, tr in tool_results.items():
                if tr["tool"] in ["get_cdo", "get_clf", "get_table_schema"]:
                    return tr["summary"]

        elif section == "refinement_suggestions":
            return "Try more specific search terms or use targeted search tools (search_cdos, search_clfs, etc.)."

        return ""

    async def _synthesize_with_llm(
        self,
        query: str,
        intent: IntentType,
        evidence: Dict[str, Any],
        contract: Optional[Any],
        confidence: float,
        uncertainty_text: List[str]
    ) -> Optional[str]:
        """
        Use LLM to synthesize a natural language answer from evidence.
        Returns None if LLM unavailable or times out (caller uses template fallback).
        """
        try:
            from opcenter_v2.llm.client import get_llm_client

            llm_client = get_llm_client()
            await llm_client._ensure_initialized()

            if not llm_client.is_available():
                return None

            # Build synthesis prompt
            prompt = self._build_synthesis_prompt(
                query, intent, evidence, contract, confidence, uncertainty_text
            )

            # Use shorter timeout for synthesis
            result = await asyncio.wait_for(
                llm_client.text_completion(
                    model=self.settings.llm_gateway.model,
                    messages=[{"role": "user", "content": prompt}],
                    temperature=0.1,
                    max_tokens=1500,
                ),
                timeout=15.0  # 15 second max for synthesis
            )

            if result and result.strip():
                return result.strip()

        except asyncio.TimeoutError:
            logger.warning("LLM synthesis timed out, using template fallback")
        except Exception as e:
            logger.warning(f"LLM synthesis failed: {e}")

        return None

    def _build_synthesis_prompt(
        self,
        query: str,
        intent: IntentType,
        evidence: Dict[str, Any],
        contract: Optional[Any],
        confidence: float,
        uncertainty_text: List[str]
    ) -> str:
        """Build prompt for LLM answer synthesis."""

        # Format evidence for LLM
        evidence_text = ""
        for node_id, tr in evidence.get("tool_results", {}).items():
            evidence_text += f"\n--- Tool: {tr['tool']} ---\n"
            evidence_text += f"Summary: {tr['summary']}\n"
            if tr.get("claims"):
                evidence_text += "Key findings:\n"
                for claim in tr["claims"]:
                    evidence_text += f"  - {claim}\n"

        # Get required sections from contract
        required_sections = contract.required_sections if contract else []

        return f"""You are an Opcenter expert writing a technical answer. Use the evidence below to answer the user's question.

USER QUESTION: {query}
INTENT: {intent.value}
EVIDENCE CONFIDENCE: {confidence:.0%}

EVIDENCE FROM TOOLS:
{evidence_text}

UNCERTAINTY/NOTES:
{chr(10).join(f"- {u}" for u in uncertainty_text) if uncertainty_text else "None"}

REQUIRED SECTIONS: {', '.join(required_sections) if required_sections else 'Auto-detect'}

INSTRUCTIONS:
1. Write a clear, complete answer that directly addresses the user's question
2. Include the actual SQL query if the user asked for it
3. Include table names, column names, and technical details from evidence
4. Use sections matching required sections where applicable
5. Be concise but complete - no fluff
6. If evidence contains SQL, include it in a code block
7. Mark uncertainty with ⚠️ where applicable

OUTPUT: Well-formatted markdown answer."""


# Global instance
_synthesizer: Optional[AnswerSynthesizer] = None


def get_synthesizer() -> AnswerSynthesizer:
    """Get global answer synthesizer."""
    global _synthesizer
    if _synthesizer is None:
        _synthesizer = AnswerSynthesizer()
    return _synthesizer