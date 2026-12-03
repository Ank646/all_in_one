"""
Troubleshooting Nodes: Evidence-driven diagnosis and remediation as separate graph nodes.
Matches the flowchart:
  Runbook Retrieval → Evidence Availability → Hypothesis Generation → Hypothesis Testing (loop) → Remediation
"""
import json
import logging
from typing import Dict, Any, List, Optional, Tuple, Union
from datetime import datetime

from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.config import load_config
from opcenter_mvp.agents.state import (
    AgentState, Intent, SymptomIntake, TroubleshootingResult,
    Hypothesis, RunbookMatch, ToolCallRecord, add_stage
)
from opcenter_mvp.agents.policies.tool_access import is_tool_allowed, get_allowed_tools
from opcenter_mvp.agents.nodes._safe_format import safe_format

# Try to import RAG components
try:
    from opcenter_mvp.rag.retriever import TicketRetriever, PostgresMetadataStore
    from opcenter_mvp.rag.vector_store import PgVectorStore
    from opcenter_mvp.rag.keyword_index import PostgresKeywordIndex
    from opcenter_mvp.rag.embedder import create_embedder, create_reranker
    from opcenter_mvp.rag.models import QueryBreakdown, ExtractedEntities, TicketIntent
    RAG_AVAILABLE = True
except ImportError:
    RAG_AVAILABLE = False

# Global RAG retriever (lazy init)
_rag_retriever = None
_rag_initialized = False


# ============================================================================
# Configuration
# ============================================================================

MAX_TROUBLESHOOTING_ITERATIONS = 5
MAX_TOOL_CALLS_PER_TEST = 3
MAX_HYPOTHESES = 5


# ============================================================================
# Prompts
# ============================================================================

RUNBOOK_RETRIEVAL_PROMPT = """
You are a Runbook Retrieval Specialist for Opcenter troubleshooting.
Search the knowledge base for matching runbooks (past tickets, known issues, documented resolutions).

Symptom:
- Operation: {operation}
- Error: {error_message}
- Affected Entities: {affected_entities}
- Time: {time_of_occurrence}
- Recent Changes: {recent_changes}
- Description: {symptom_description}

Available Search Tools (read-only):
- global_search: Search across CDOs, CLFs, functions, queries, tables
- search_clfs: Find CLFs by name/pattern
- search_cdos: Find CDOs by name/pattern
- search_functions: Find functions by name/pattern
- get_statistics: Codebase statistics
- get_clf: Get specific CLF with code
- get_cdo: Get specific CDO definition

Respond with JSON:
{
  "search_queries": [
    {"tool": "global_search", "args": {"keyword": "...", "entity_types": "cdo,clf,function", "names_only": true}, "purpose": "Find entities related to error"},
    {"tool": "search_clfs", "args": {"pattern": "...", "names_only": true}, "purpose": "Find CLFs for the operation"}
  ],
  "reasoning": "Why these searches"
}

Focus on: error message keywords, operation name, affected CDOs/CLFs, function names.
"""

EVIDENCE_AVAILABILITY_PROMPT = """
You are an Evidence Availability Analyst for Opcenter troubleshooting.
Given the symptom and runbook matches, determine what evidence can be gathered AND select the best tools to gather it.

Symptom: {symptom_description}
Operation: {operation}
Error: {error_message}
Affected Entities: {affected_entities}

Runbook Matches: {runbook_summary}

Available Tool Categories (read-only):
1. CDO/CLF Metadata: get_cdo, get_cdo_fields, get_cdo_methods, get_clf, get_cdo_method, get_event_clfs, get_clf_execution_flow
2. Functions: get_functions, get_clfs_by_function
3. Database Schema: get_table_schema, get_cdo_to_table_mapping, get_field_to_column_mapping
4. Cross-References: find_field_references, find_cdo_references, find_clf_triggers, find_similar_clfs
5. Opcenter API Info: list_opcenter_apis, get_opcenter_api_info, build_opcenter_api_request
6. Approved Statistics: run_stats_query (via catalog)
7. Search: global_search, search_cdos, search_clfs, search_functions
8. Transaction Logs: analyze_transaction_log, search_transaction_log, compare_transaction_logs (REQUIRE user-provided file path)
9. Modeling/Runtime Data: NOT AVAILABLE (blocked/not configured)

For each evidence type, classify as:
- AVAILABLE: Can be retrieved with current tools
- COMPOSABLE: Can be derived by combining multiple tools
- MISSING: Required tool is blocked or not available
- UNKNOWN: Uncertain without trying

ALSO: Recommend specific tool calls with arguments to gather the highest-priority evidence.
Focus on: validation CLFs, error codes, rack/carrier capacity, container-carrier attachment.

Respond with JSON:
{
  "evidence_classification": {
    "transaction_history": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN",
    "error_logs": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN",
    "current_instance_values": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN",
    "workflow_state": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN",
    "process_specification": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN",
    "similar_incidents": "AVAILABLE|COMPOSABLE|MISSING|UNKNOWN"
  },
  "recommended_tools": [
    {"tool": "tool_name", "args": {...}, "purpose": "what evidence this provides"}
  ],
  "missing_capabilities": ["list of evidence types that cannot be retrieved"],
  "reasoning": "Explanation of classifications"
}
"""

HYPOTHESIS_GENERATION_PROMPT = """
You are a Root Cause Hypothesis Generator for Opcenter troubleshooting.
Generate ranked candidate causes based on symptom, runbook matches, and available evidence.

Symptom: {symptom_description}
Operation: {operation}
Error: {error_message}
Affected Entities: {affected_entities}

Runbook Matches: {runbook_summary}
Evidence Available: {evidence_classification}

Generate 3-5 ranked hypotheses. For each:
- Description of the candidate cause
- Supporting evidence from runbooks or system knowledge
- What additional evidence would confirm/contradict
- Confidence category: "strongly_supported" | "plausible" | "insufficient"

Respond with JSON:
{
  "hypotheses": [
    {
      "id": "h1",
      "description": "Specific cause description",
      "supporting_evidence": ["evidence point 1", "evidence point 2"],
      "contradicting_evidence": [],
      "additional_checks_needed": ["check 1", "check 2"],
      "confidence": "strongly_supported|plausible|insufficient"
    }
  ],
  "reasoning": "Why these hypotheses in this order"
}
"""

HYPOTHESIS_TESTING_PROMPT = """
You are a Hypothesis Testing Specialist for Opcenter troubleshooting.
Evaluate a specific hypothesis against gathered evidence.

Hypothesis: {hypothesis_description}
Current Evidence: {evidence_summary}
Available Tools: {available_tools_summary}

Determine:
1. Does current evidence support, contradict, or neither?
2. What specific tool calls would provide discriminating evidence?
3. Is the hypothesis confirmed, refuted, or still uncertain?

Respond with JSON:
{
  "assessment": "supported|contradicted|uncertain",
  "supporting_evidence": ["specific finding from evidence"],
  "contradicting_evidence": ["specific finding from evidence"],
  "recommended_tool_calls": [
    {"tool": "tool_name", "args": {...}, "purpose": "what this would test"}
  ],
  "conclusion": "Updated hypothesis conclusion or 'needs more evidence'",
  "confidence": "strongly_supported|plausible|insufficient"
}
"""

REMEDIATION_PROMPT = """
You are a Remediation Advisor for Opcenter troubleshooting.
Produce an advisory, read-only recommendation based on the diagnosed root cause.

Root Cause: {root_cause}
Supporting Evidence: {evidence_summary}
Applicable Runbook: {runbook_match}
Hypotheses Tested: {hypotheses_summary}

Produce a structured remediation plan:
1. Likely cause with evidence
2. Applicable runbook/documented resolution (if any)
3. Ordered corrective steps with prerequisites
4. Verification steps to confirm recovery
5. Missing evidence or approval requirements
6. Escalation path if fix doesn't resolve

IMPORTANT: This is ADVISORY ONLY - no production changes are executed.
All steps must reference evidence or be explicitly marked as uncertain.

Respond with JSON:
{
  "likely_cause": "Root cause description with evidence reference",
  "runbook_resolution": "Applicable runbook steps or 'none found'",
  "corrective_steps": [
    {"step": 1, "action": "Specific action", "prerequisites": ["prereq 1"], "evidence_ref": "tool/finding"}
  ],
  "verification_steps": ["Verify step 1", "Verify step 2"],
  "missing_evidence": ["What couldn't be confirmed"],
  "approvals_needed": ["Any production changes requiring approval"],
  "escalation_path": "What to do if this doesn't work",
  "confidence": "strongly_supported|plausible|insufficient"
}
"""


# ============================================================================
# RAG Retriever Factory (lazy init)
# ============================================================================

def _get_rag_retriever(config: Dict[str, Any]):
    """Lazily initialize and return the hybrid RAG retriever."""
    global _rag_retriever, _rag_initialized

    if _rag_initialized:
        return _rag_retriever

    _rag_initialized = True

    if not RAG_AVAILABLE:
        return None

    pg_config = config.get("postgres", {})
    dsn = pg_config.get("checkpoint_dsn") or config.get("rag", {}).get("dsn", "")

    if not dsn:
        return None

    try:
        import asyncio
        vector_store = PgVectorStore(dsn=dsn)
        keyword_index = PostgresKeywordIndex(dsn=dsn)
        metadata_store = PostgresMetadataStore(dsn=dsn)
        embedder = create_embedder(config)
        reranker = create_reranker(config)

        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        loop.run_until_complete(vector_store.initialize())
        loop.run_until_complete(keyword_index.initialize())
        loop.run_until_complete(metadata_store.initialize())

        _rag_retriever = TicketRetriever(
            vector_store=vector_store,
            keyword_index=keyword_index,
            metadata_store=metadata_store,
            embedder=embedder,
            reranker=reranker,
            rerank_top_k=10,
        )
        return _rag_retriever
    except Exception as e:
        logging.getLogger(__name__).warning(f"Failed to initialize RAG retriever: {e}")
        _rag_retriever = None
        return None


# ============================================================================
# Helper Functions
# ============================================================================

def _call_tool(mcp_client: MCPClient, tool: str, args: dict) -> Tuple[bool, Any, str]:
    """Execute a tool and return (ok, data, error)."""
    result = mcp_client.call_tool(tool, args)
    return result.ok, result.data, result.error if not result.ok else ""


def _format_evidence_summary(evidence: List[Dict]) -> str:
    """Format evidence list for prompts."""
    if not evidence:
        return "No evidence gathered yet."
    lines = []
    for i, ev in enumerate(evidence, 1):
        finding = ev.get("finding", {})
        if isinstance(finding, dict):
            summary = finding.get("summary", str(finding)[:200])
            source = ev.get("source", "unknown")
            lines.append(f"{i}. [{source}] {summary}")
        else:
            lines.append(f"{i}. {str(finding)[:200]}")
    return "\n".join(lines)


def _format_runbook_matches(runbook_match: Optional[RunbookMatch]) -> str:
    """Format runbook match for prompts."""
    if not runbook_match:
        return "No runbook match found."
    return (f"Runbook: {runbook_match.title} (ID: {runbook_match.runbook_id})\n"
            f"Symptom Match: {runbook_match.symptom_match}\n"
            f"Transaction Type: {runbook_match.transaction_type}\n"
            f"Affected Entities: {', '.join(runbook_match.affected_entities)}\n"
            f"Fix Steps: {'; '.join(runbook_match.fix_steps)}\n"
            f"Applicability Verified: {runbook_match.applicability_verified} - {runbook_match.applicability_notes}")


def _format_evidence_classification(classification: Dict) -> str:
    """Format evidence classification for prompts."""
    if not classification:
        return "No classification yet."
    ec = classification.get("evidence_classification", {})
    lines = [f"- {k}: {v}" for k, v in ec.items()]
    missing = classification.get("missing_capabilities", [])
    if missing:
        lines.append(f"Missing capabilities: {', '.join(missing)}")
    return "\n".join(lines)


def _format_hypotheses(hypotheses: List[Hypothesis]) -> str:
    """Format hypotheses for prompts."""
    if not hypotheses:
        return "No hypotheses yet."
    lines = []
    for h in hypotheses:
        lines.append(f"- [{h.id}] {h.description} (confidence: {h.confidence})")
        if h.supporting_evidence:
            lines.append(f"  Supporting: {'; '.join(h.supporting_evidence)}")
        if h.additional_checks_needed:
            lines.append(f"  Checks needed: {'; '.join(h.additional_checks_needed)}")
    return "\n".join(lines)


def _synthesize_runbook_match(symptom_intake: SymptomIntake, findings: List[Dict]) -> Optional[RunbookMatch]:
    """Synthesize a runbook match from search findings."""
    if not findings:
        return None
    best = findings[0]
    return RunbookMatch(
        runbook_id=f"AUTO-{datetime.now().strftime('%Y%m%d-%H%M%S')}",
        title=f"Auto-matched: {symptom_intake.operation or 'Opcenter'} issue",
        symptom_match=symptom_intake.symptom_description[:200],
        transaction_type=symptom_intake.operation,
        affected_entities=symptom_intake.affected_entities,
        prerequisites=["Verify environment matches"],
        fix_steps=["Review matched findings for applicable resolution"],
        verification_steps=["Confirm symptom resolved"],
        applicability_verified=False,
        applicability_notes="Auto-matched from search - requires manual verification"
    )


# ============================================================================
# Node 1: Runbook Retrieval
# ============================================================================

def runbook_retrieval_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Step 2: Search for matching runbooks using RAG pipeline (PostgreSQL) or MCP search tools fallback.
    """
    symptom_intake = state.get("symptom_intake")
    if not symptom_intake:
        return {"errors": ["No symptom intake available"], "stages_executed": ["runbook_retrieval_error"]}

    result = state.get("troubleshooting_result") or TroubleshootingResult(symptom_intake=symptom_intake)
    evidence_delta = []
    tool_ledger_delta = []
    model_calls = 0

    config = load_config()

    # Try RAG pipeline first (PostgreSQL ticket KB)
    rag_retriever = _get_rag_retriever(config)
    rag_findings = []

    if rag_retriever is not None:
        try:
            import asyncio
            from opcenter_mvp.rag.models import QueryBreakdown, ExtractedEntities, TicketIntent

            # Build QueryBreakdown from symptom intake
            ext_entities = ExtractedEntities()
            if symptom_intake.affected_entities:
                # Heuristic: first entity is likely a CDO/CLF
                for e in symptom_intake.affected_entities:
                    if "container" in e.lower() or "rack" in e.lower() or "lot" in e.lower():
                        ext_entities.cdos.append(e)
                    else:
                        ext_entities.clfs.append(e)

            query_bd = QueryBreakdown(
                query=symptom_intake.symptom_description,
                intent=TicketIntent.ERROR_DEBUG,
                entities=ext_entities,
                needs_breakdown=False,
                sub_questions=[symptom_intake.symptom_description],
                thread_id=state.get("thread_id", ""),
                request_id=state.get("request_id", ""),
            )

            # Run hybrid retrieval
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
            retrieval_results = loop.run_until_complete(rag_retriever.retrieve(query_bd, top_k=5, min_score=0.3))

            for r in retrieval_results:
                rag_findings.append({
                    "ticket_id": r.ticket.ticket_id,
                    "title": r.ticket.title,
                    "score": r.score,
                    "match_type": r.match_type,
                    "matched_fields": r.matched_fields,
                    "root_cause": r.ticket.root_cause,
                    "contributing_factors": r.ticket.contributing_factors,
                    "solution_steps": r.ticket.solution_steps,
                    "verification_method": r.ticket.verification_method,
                    "resolution": r.ticket.resolution,
                    "cdos": r.ticket.entities.cdos,
                    "clfs": r.ticket.entities.clfs,
                    "error_codes": r.ticket.entities.error_codes,
                })
                evidence_delta.append({
                    "source": "troubleshooting",
                    "finding": {
                        "summary": f"RAG runbook: {r.ticket.title} (score: {r.score:.2f})",
                        "ticket_id": r.ticket.ticket_id,
                        "score": r.score,
                        "match_type": r.match_type,
                        "type": "rag_runbook_match"
                    },
                    "confidence": min(0.5 + r.score * 0.5, 0.95),
                    "timestamp": datetime.now().isoformat()
                })

        except Exception as e:
            logging.getLogger(__name__).warning(f"RAG retrieval failed, falling back to MCP search: {e}")

    # If RAG not available or no results, fall back to MCP search tools
    if not rag_findings:
        # Plan search queries via LLM
        prompt = safe_format(RUNBOOK_RETRIEVAL_PROMPT,
            operation=symptom_intake.operation or "unknown",
            error_message=symptom_intake.error_message or "none",
            affected_entities=", ".join(symptom_intake.affected_entities) if symptom_intake.affected_entities else "none",
            time_of_occurrence=symptom_intake.time_of_occurrence or "unknown",
            recent_changes=symptom_intake.recent_changes or "unknown",
            symptom_description=symptom_intake.symptom_description
        )

        llm_result = call_llm(
            messages=[
                {"role": "system", "content": RUNBOOK_RETRIEVAL_PROMPT},
                {"role": "user", "content": prompt}
            ],
            response_format={"type": "json_object"},
            temperature=0.0,
            reasoning="off",
            max_tokens=1000,
        )
        model_calls += 1

        try:
            search_plan = json.loads(llm_result.content)
            search_queries = search_plan.get("search_queries", [])
        except json.JSONDecodeError:
            search_queries = []

        # Execute searches
        all_findings = []
        for sq in search_queries[:5]:
            tool = sq.get("tool", "")
            args = sq.get("args", {})
            if not is_tool_allowed("rag", tool):
                continue
            ok, data, error = _call_tool(mcp_client, tool, args)
            record = ToolCallRecord(
                step=state.get("tool_calls", 0) + len(tool_ledger_delta) + 1,
                tool=tool,
                args=args,
                result={"ok": ok, "data": data, "error": error, "truncated": False, "purpose": sq.get("purpose", "")},
                ok=ok,
                specialist="troubleshooting"
            )
            tool_ledger_delta.append(record)

            if ok and data:
                all_findings.append({"tool": tool, "args": args, "data": data})
                evidence_delta.append({
                    "source": "troubleshooting",
                    "finding": {"summary": f"Runbook search: {tool} with {args}", "tool": tool, "data": data, "type": "runbook_search"},
                    "confidence": 0.7,
                    "timestamp": datetime.now().isoformat()
                })

    # Synthesize runbook match from RAG findings or MCP findings
    findings = rag_findings if rag_findings else all_findings
    runbook_match = _synthesize_runbook_match(symptom_intake, findings)
    result.runbook_match = runbook_match

    if runbook_match:
        evidence_delta.append({
            "source": "troubleshooting",
            "finding": {
                "summary": f"Runbook match: {runbook_match.title} ({runbook_match.runbook_id})",
                "runbook": runbook_match.model_dump(),
                "type": "runbook_match"
            },
            "confidence": 0.8 if runbook_match.applicability_verified else 0.6,
            "timestamp": datetime.now().isoformat()
        })

    return {
        "troubleshooting_result": result,
        "evidence": evidence_delta,
        "tool_ledger": tool_ledger_delta,
        "model_calls": model_calls,
        "stages_executed": ["runbook_retrieval"],
    }


# ============================================================================
# Node 2: Evidence Availability Check
# ============================================================================

def evidence_availability_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Step 3: Classify what evidence can be gathered and fetch initial evidence.
    """
    symptom_intake = state.get("symptom_intake")
    result = state.get("troubleshooting_result")
    if not symptom_intake or not result:
        return {"errors": ["Missing state for evidence availability"], "stages_executed": ["evidence_availability_error"]}

    evidence_delta = []
    tool_ledger_delta = []
    model_calls = 0

    runbook_summary = _format_runbook_matches(result.runbook_match)

    prompt = safe_format(EVIDENCE_AVAILABILITY_PROMPT,
        symptom_description=symptom_intake.symptom_description,
        operation=symptom_intake.operation or "unknown",
        error_message=symptom_intake.error_message or "none",
        affected_entities=", ".join(symptom_intake.affected_entities) if symptom_intake.affected_entities else "none",
        runbook_summary=runbook_summary
    )

    llm_result = call_llm(
        messages=[
            {"role": "system", "content": EVIDENCE_AVAILABILITY_PROMPT},
            {"role": "user", "content": prompt}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1500,
    )
    model_calls += 1

    try:
        classification = json.loads(llm_result.content)
    except json.JSONDecodeError:
        classification = {
            "evidence_classification": {},
            "recommended_tools": [],
            "missing_capabilities": ["Could not parse evidence availability response"],
            "reasoning": "Parse failed"
        }

    # Store classification in result
    result.evidence_gaps = classification.get("missing_capabilities", [])

    # Execute recommended tool calls (limit)
    for tc in classification.get("recommended_tools", [])[:3]:
        tool = tc.get("tool", "")
        args = tc.get("args", {})
        allowed = is_tool_allowed("investigation", tool) or is_tool_allowed("rag", tool)
        if not allowed:
            continue
        ok, data, error = _call_tool(mcp_client, tool, args)
        record = ToolCallRecord(
            step=state.get("tool_calls", 0) + len(tool_ledger_delta) + 1,
            tool=tool,
            args=args,
            result={"ok": ok, "data": data, "error": error, "truncated": False, "purpose": tc.get("purpose", "")},
            ok=ok,
            specialist="troubleshooting"
        )
        tool_ledger_delta.append(record)

        if ok and data:
            evidence_delta.append({
                "source": "troubleshooting",
                "finding": {"summary": f"Evidence check: {tool}", "tool": tool, "data": data, "type": "evidence_availability"},
                "confidence": 0.9,
                "timestamp": datetime.now().isoformat()
            })

    # Add classification as evidence
    evidence_delta.append({
        "source": "troubleshooting",
        "finding": {"summary": "Evidence availability classification", "classification": classification, "type": "evidence_classification"},
        "confidence": 0.7,
        "timestamp": datetime.now().isoformat()
    })

    return {
        "troubleshooting_result": result,
        "evidence": evidence_delta,
        "tool_ledger": tool_ledger_delta,
        "model_calls": model_calls,
        "stages_executed": ["evidence_availability"],
    }


# ============================================================================
# Node 3: Hypothesis Generation
# ============================================================================

def hypothesis_generation_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Step 5: Generate ranked hypotheses based on symptom, runbooks, and evidence.
    """
    symptom_intake = state.get("symptom_intake")
    result = state.get("troubleshooting_result")
    if not symptom_intake or not result:
        return {"errors": ["Missing state for hypothesis generation"], "stages_executed": ["hypothesis_generation_error"]}

    model_calls = 0

    evidence_summary = _format_evidence_summary(state.get("evidence", []))
    runbook_summary = _format_runbook_matches(result.runbook_match)

    prompt = safe_format(HYPOTHESIS_GENERATION_PROMPT,
        symptom_description=symptom_intake.symptom_description,
        operation=symptom_intake.operation or "unknown",
        error_message=symptom_intake.error_message or "none",
        affected_entities=", ".join(symptom_intake.affected_entities) if symptom_intake.affected_entities else "none",
        runbook_summary=runbook_summary,
        evidence_classification=_format_evidence_classification({"evidence_classification": {}, "missing_capabilities": result.evidence_gaps})
    )

    llm_result = call_llm(
        messages=[
            {"role": "system", "content": HYPOTHESIS_GENERATION_PROMPT},
            {"role": "user", "content": prompt}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=2000,
    )
    model_calls += 1

    try:
        hyp_data = json.loads(llm_result.content)
        hypotheses = []
        for h in hyp_data.get("hypotheses", [])[:MAX_HYPOTHESES]:
            hypotheses.append(Hypothesis(
                id=h.get("id", f"h{len(hypotheses)+1}"),
                description=h.get("description", ""),
                supporting_evidence=h.get("supporting_evidence", []),
                contradicting_evidence=h.get("contradicting_evidence", []),
                additional_checks_needed=h.get("additional_checks_needed", []),
                confidence=h.get("confidence", "insufficient"),
                conclusion=h.get("conclusion")
            ))
        result.hypotheses = hypotheses
    except json.JSONDecodeError:
        result.hypotheses = [Hypothesis(
            id="h1",
            description="Could not generate hypotheses - parse error",
            confidence="insufficient",
            additional_checks_needed=["Retry hypothesis generation"]
        )]

    return {
        "troubleshooting_result": result,
        "model_calls": model_calls,
        "stages_executed": ["hypothesis_generation"],
    }


# ============================================================================
# Node 4: Hypothesis Testing (with loop)
# ============================================================================

def hypothesis_testing_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Step 6: Test hypotheses by gathering targeted evidence.
    This node tests ONE hypothesis per invocation; the graph loops back if more need testing.
    """
    symptom_intake = state.get("symptom_intake")
    result = state.get("troubleshooting_result")
    if not symptom_intake or not result:
        return {"errors": ["Missing state for hypothesis testing"], "stages_executed": ["hypothesis_testing_error"]}

    evidence = state.get("evidence", [])
    evidence_summary = _format_evidence_summary(evidence)
    available_tools = get_allowed_tools("investigation") + get_allowed_tools("rag")

    # Find next hypothesis to test (first with confidence=insufficient and checks needed)
    hypothesis_to_test = None
    for h in result.hypotheses:
        if h.confidence == "insufficient" and h.additional_checks_needed:
            hypothesis_to_test = h
            break

    if not hypothesis_to_test:
        # No hypothesis needs testing
        return {
            "troubleshooting_result": result,
            "stages_executed": ["hypothesis_testing_complete"],
            "troubleshooting_all_tested": True,
        }

    evidence_delta = []
    tool_ledger_delta = []
    model_calls = 0

    prompt = safe_format(HYPOTHESIS_TESTING_PROMPT,
        hypothesis_description=hypothesis_to_test.description,
        evidence_summary=evidence_summary,
        available_tools_summary=", ".join(available_tools[:20])
    )

    llm_result = call_llm(
        messages=[
            {"role": "system", "content": HYPOTHESIS_TESTING_PROMPT},
            {"role": "user", "content": prompt}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1500,
    )
    model_calls += 1

    try:
        test_result = json.loads(llm_result.content)

        # Execute recommended tool calls
        for tc in test_result.get("recommended_tool_calls", [])[:MAX_TOOL_CALLS_PER_TEST]:
            tool = tc.get("tool", "")
            args = tc.get("args", {})
            allowed = is_tool_allowed("investigation", tool) or is_tool_allowed("rag", tool)
            if not allowed:
                continue
            ok, data, error = _call_tool(mcp_client, tool, args)
            record = ToolCallRecord(
                step=state.get("tool_calls", 0) + len(tool_ledger_delta) + 1,
                tool=tool,
                args=args,
                result={"ok": ok, "data": data, "error": error, "truncated": False, "purpose": tc.get("purpose", "")},
                ok=ok,
                specialist="troubleshooting"
            )
            tool_ledger_delta.append(record)

            if ok and data:
                evidence_delta.append({
                    "source": "troubleshooting",
                    "finding": {"summary": f"Hypothesis test: {tool} for {hypothesis_to_test.id}", "tool": tool, "data": data, "type": "hypothesis_test", "hypothesis_id": hypothesis_to_test.id},
                    "confidence": 0.9,
                    "timestamp": datetime.now().isoformat()
                })

        # Update the hypothesis in result
        for h in result.hypotheses:
            if h.id == hypothesis_to_test.id:
                h.supporting_evidence = test_result.get("supporting_evidence", h.supporting_evidence)
                h.contradicting_evidence = test_result.get("contradicting_evidence", h.contradicting_evidence)
                assessment = test_result.get("assessment", "uncertain")
                if assessment in ("supported", "contradicted", "uncertain"):
                    # Clear checks after any definitive assessment to prevent infinite re-testing
                    h.additional_checks_needed = []
                h.confidence = test_result.get("confidence", h.confidence)
                h.conclusion = test_result.get("conclusion", h.conclusion)
                break

    except json.JSONDecodeError:
        pass

    # Increment troubleshooting iteration counter
    current_iterations = state.get("troubleshooting_iterations", 0)

    return {
        "troubleshooting_result": result,
        "evidence": evidence_delta,
        "tool_ledger": tool_ledger_delta,
        "model_calls": model_calls,
        "stages_executed": ["hypothesis_testing"],
        "troubleshooting_all_tested": False,
        "troubleshooting_iterations": current_iterations + 1,
    }


# ============================================================================
# Node 5: Remediation Recommendation
# ============================================================================

def remediation_node(state: AgentState, mcp_client: MCPClient) -> Dict[str, Any]:
    """
    Step 7: Generate advisory remediation recommendation.
    """
    symptom_intake = state.get("symptom_intake")
    result = state.get("troubleshooting_result")
    if not symptom_intake or not result:
        return {"errors": ["Missing state for remediation"], "stages_executed": ["remediation_error"]}

    model_calls = 0

    evidence_summary = _format_evidence_summary(state.get("evidence", []))
    runbook_summary = _format_runbook_matches(result.runbook_match)
    hypotheses_summary = _format_hypotheses(result.hypotheses)

    prompt = safe_format(REMEDIATION_PROMPT,
        root_cause=result.root_cause or "Under investigation",
        evidence_summary=evidence_summary,
        runbook_match=runbook_summary,
        hypotheses_summary=hypotheses_summary
    )

    llm_result = call_llm(
        messages=[
            {"role": "system", "content": REMEDIATION_PROMPT},
            {"role": "user", "content": prompt}
        ],
        response_format={"type": "json_object"},
        temperature=0.1,
        reasoning="off",
        max_tokens=2000,
    )
    model_calls += 1

    try:
        remediation = json.loads(llm_result.content)
        result.root_cause = remediation.get("likely_cause", result.root_cause)
        result.remediation = remediation.get("corrective_steps", "")
        result.verification_steps = remediation.get("verification_steps", [])
        result.confidence = remediation.get("confidence", "insufficient")
        result.evidence_gaps = remediation.get("missing_evidence", result.evidence_gaps)
    except json.JSONDecodeError:
        result.root_cause = "Could not generate remediation - parse error"
        result.confidence = "insufficient"

    return {
        "troubleshooting_result": result,
        "model_calls": model_calls,
        "stages_executed": ["remediation"],
    }


# ============================================================================
# Conditional Edge Functions for Troubleshooting Loop
# ============================================================================

def route_after_evidence_availability(state: AgentState) -> str:
    """After evidence availability: go to hypothesis generation."""
    return "hypothesis_generation"


def route_after_hypothesis_generation(state: AgentState) -> str:
    """After hypothesis generation: go to hypothesis testing if hypotheses exist, else remediation."""
    result = state.get("troubleshooting_result")
    if result and result.hypotheses:
        return "hypothesis_testing"
    return "remediation"


def route_after_hypothesis_testing(state: AgentState) -> str:
    """After hypothesis testing:
    - if all hypotheses tested → remediation
    - if budget exhausted → remediation
    - if more hypotheses need testing and budget allows → dynamic_planner (for replanning)
    - if same hypothesis needs more testing → hypothesis_testing
    """
    all_tested = state.get("troubleshooting_all_tested", False)
    if all_tested:
        return "remediation"

    # Check budget limits
    max_iterations = state.get("troubleshooting_max_iterations", MAX_TROUBLESHOOTING_ITERATIONS)
    current_iterations = state.get("troubleshooting_iterations", 0)
    if current_iterations >= max_iterations:
        # Budget exhausted - mark and go to remediation
        result = state.get("troubleshooting_result")
        if result:
            result.troubleshooting_budget_exhausted = True
            result.troubleshooting_stop_reason = f"Max iterations ({max_iterations}) reached"
        return "remediation"

    # Check if we need replanning (more hypotheses with insufficient evidence)
    result = state.get("troubleshooting_result")
    if result and result.hypotheses:
        # Count hypotheses that still need testing
        needs_testing = [h for h in result.hypotheses if h.confidence == "insufficient" and h.additional_checks_needed]
        if len(needs_testing) > 1:
            # Multiple hypotheses need testing - trigger dynamic replanning
            return "dynamic_planner"
        elif len(needs_testing) == 1:
            # Single hypothesis needs more testing - continue testing
            return "hypothesis_testing"

    return "remediation"


def route_after_remediation(state: AgentState) -> str:
    """After remediation: go to synthesis."""
    return "synthesis"