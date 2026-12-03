"""
Router Node: Intent detection, entity extraction, entity resolution, breakdown decision.
Single LLM call classifies the question, then entities are resolved against live MCP data.
"""
import json
import re
from typing import Dict, Any, List, Optional, Tuple, Union
from opcenter_mvp.llm import call_llm
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.state import (
    AgentState, Intent, EntityReference, SymptomIntake
)
from opcenter_mvp.telemetry import get_tracer, trace_llm_call, trace_tool_call
import time

def _needs_live_query(question: str) -> bool:
    """Detect if a question requires live instance data (not just metadata)."""
    q_lower = question.lower()
    live_indicators = [
        "which container", "which rack", "which lot", "which carrier",
        "find which", "in which", "located in", "belongs to", "assigned to",
        "where is", "show me", "list", "get all", "find ", "retrieve", "fetch",
        "containers in", "racks with", "how many containers", "which containers"
    ]
    return any(p in q_lower for p in live_indicators)


def _extract_target_entities(question: str) -> Dict[str, List[str]]:
    """Extract the key entities from the question for targeted investigation."""
    q_lower = question.lower()
    entities = {"cdos": [], "tables": [], "relationships": []}

    # Common Opcenter entities
    entity_patterns = {
        "Container": ["container"],
        "Rack": ["rack"],
        "Carrier": ["carrier"],
        "Lot": ["lot"],
        "Product": ["product"],
        "Location": ["location"],
    }

    for entity, patterns in entity_patterns.items():
        if any(p in q_lower for p in patterns):
            entities["cdos"].append(entity)

    # Detect relationship queries
    rel_patterns = {
        "container_to_rack": ["container.*rack", "rack.*container", "in.*rack", "which.*rack"],
        "container_to_carrier": ["container.*carrier", "carrier.*container"],
        "lot_to_rack": ["lot.*rack", "rack.*lot"],
        "container_to_lot": ["container.*lot", "lot.*container"],
    }

    for rel, patterns in rel_patterns.items():
        if any(p in q_lower for p in patterns):
            entities["relationships"].append(rel)

    return entities
from opcenter_mvp.agents.policies.tool_access import filter_tools_for_specialist, is_tool_allowed, get_allowed_tools


ROUTER_PROMPT = """
You are a request router for an Opcenter Assistant. Analyze the user's question and classify it.

Question: {question}

Respond with a single JSON object:
{
  "primary_intent": "investigation|statistics|troubleshooting|mixed",
  "entities": {
    "CDO": ["Container", "MoveIn"],
    "CLF": ["MoveIn_Execute"],
    "query": ["ContainerInquiry_1"],
    "field": ["Status", "Product"],
    "function": ["setfieldex"],
    "table": ["Container"]
  },
  "needs_breakdown": false,
  "sub_questions": [],
  "reasoning": "Brief explanation"
}

INTENT CLASSIFICATION RULES:
- investigation: Questions about CDO/CLF structure, code, behavior, triggers, execution flow, field references, "how does X work", "why does Y happen", "what are the fields of X", "show me X CDO"
  Examples: "What is Container CDO?", "Show me MoveIn fields", "How does the RackIn CLF work?", "What are the fields of Product?", "Find CLFs for Container", "Explain MoveIn execution flow"
- statistics: Questions asking for counts, numbers, statistics, "how many", "what is the count", "statistics on", "total CDOs", "how many CLFs"
  Examples: "How many CDOs are there?", "Count of CLFs by type", "Total fields in Container", "Statistics on database tables"
- troubleshooting: Questions about a CURRENT failure, error, or problem that needs diagnosis - "why is X failing", "X is not working", "error when doing Y", "transaction failed", "not appearing", "broken", "issue with", "diagnose", "root cause"
  IMPORTANT: For troubleshooting, the system will AUTOMATICALLY check historical tickets/RAG for similar past incidents as part of the diagnosis workflow.
  Examples: "Why is my RackIn failing?", "Container not appearing in Rack R1", "MoveIn transaction failed with error", "Diagnose RackOut issue"
- mixed: Question combines multiple intents that are INDEPENDENT (can be answered separately by different specialists)
  Examples: "What is Container CDO and how many are there?", "Why is RackIn failing and how many containers affected?"

NEEDS_BREAKDOWN = true ONLY when:
- Multiple DEPENDENT sub-questions (output of one needed for next)
- Complex multi-step investigation requiring planning
- Ambiguous entities that must be resolved before proceeding
- "Why is X failing, find the CLF, check history" → dependent chain

NEEDS_BREAKDOWN = false when:
- Simple single-intent question
- Multiple INDEPENDENT questions (router will split them)
- "How many CDOs and show Container fields" → independent, split to statistics + investigation

ENTITY EXTRACTION:
- Extract mentioned CDO names, CLF names, field names, function names, table names
- Use exact names as written by user
- Don't infer - only extract what's explicitly mentioned

SYMPTOM INTAKE (for troubleshooting intent only):
- Extract operation name (e.g., RackIn, MoveIn, CollectData, ProductMaint) if mentioned
- Extract error message if mentioned
- Extract affected entities (Container ID, Lot ID, Rack ID, CDO name, CLF name, etc.)
- Extract time of occurrence if mentioned
- Extract recent changes if mentioned
- Identify any missing identifiers needed for diagnosis (Container ID, Lot ID, Rack ID are critical)
"""


def _resolve_entities_against_mcp(
    mcp_client: MCPClient,
    entities: Dict[str, List[EntityReference]]
) -> Dict[str, List[EntityReference]]:
    """
    Verify extracted CDO/CLF/entity names exist in the live MCP database.
    Marks entities as resolved if found, adds candidates if not found.
    """
    resolved = {}

    for entity_type, refs in entities.items():
        resolved_refs = []
        for ref in refs:
            name = ref.name
            is_resolved = False
            candidates = list(ref.candidates)

            if entity_type == "CDO":
                result = mcp_client.call_tool("get_cdo", {"name": name, "include_description": False})
                if result.ok and result.data:
                    is_resolved = True
                else:
                    search_result = mcp_client.call_tool("search_cdos", {"pattern": name, "names_only": True, "limit": 5})
                    if search_result.ok and search_result.data:
                        candidates = search_result.data if isinstance(search_result.data, list) else []

            elif entity_type == "CLF":
                result = mcp_client.call_tool("get_clf", {"clf_name": name, "include_code": False, "include_description": False})
                if result.ok and result.data:
                    is_resolved = True
                else:
                    search_result = mcp_client.call_tool("search_clfs", {"pattern": name, "names_only": True, "limit": 5})
                    if search_result.ok and search_result.data:
                        candidates = search_result.data if isinstance(search_result.data, list) else []

            elif entity_type == "field":
                is_resolved = False  # Will be resolved during investigation

            elif entity_type == "function":
                result = mcp_client.call_tool("get_functions", {"names": name, "include_description": False, "include_parameters": False})
                if result.ok and result.data:
                    is_resolved = True
                else:
                    search_result = mcp_client.call_tool("search_functions", {"pattern": name, "names_only": True, "limit": 5})
                    if search_result.ok and search_result.data:
                        candidates = search_result.data if isinstance(search_result.data, list) else []

            elif entity_type == "table":
                result = mcp_client.call_tool("search_tables", {"pattern": name, "names_only": True, "limit": 5})
                if result.ok and result.data:
                    is_resolved = True
                    candidates = result.data if isinstance(result.data, list) else []

            elif entity_type == "query":
                result = mcp_client.call_tool("get_query", {"name": name, "include_sql": False, "include_parameters": False})
                if result.ok and result.data:
                    is_resolved = True
                else:
                    search_result = mcp_client.call_tool("search_queries", {"pattern": name, "names_only": True, "limit": 5})
                    if search_result.ok and search_result.data:
                        candidates = search_result.data if isinstance(search_result.data, list) else []

            resolved_ref = EntityReference(
                type=ref.type,
                name=ref.name,
                resolved=is_resolved,
                resolved_id=ref.resolved_id,
                candidates=candidates
            )
            resolved_refs.append(resolved_ref)

        resolved[entity_type] = resolved_refs

    return resolved


def _classify_sub_question_intent(sub_question: str) -> str:
    """
    Classify a single sub-question into an intent category.
    Used to route each sub-question to the correct specialist.
    """
    q_lower = sub_question.lower()

    # Statistics indicators
    stats_patterns = ["how many", "count of", "number of", "statistics", "total", "count", "sum", "average", "max", "min"]
    has_stats = any(p in q_lower for p in stats_patterns)

    # Troubleshooting indicators
    troubleshooting_patterns = ["why is", "failing", "failure", "error", "not working", "broken", "issue with", "not appearing", "transaction failed", "problem with", "diagnose", "root cause"]
    has_troubleshooting = any(p in q_lower for p in troubleshooting_patterns)

    # Investigation indicators
    inv_patterns = ["show", "find", "get", "what is", "explain", "how does", "why", "fields of", "what are", "structure", "behavior", "trigger"]
    has_inv = any(p in q_lower for p in inv_patterns)

    # Determine primary intent
    if has_troubleshooting and not has_stats:
        return "troubleshooting"
    if has_stats and not has_inv and not has_troubleshooting:
        return "statistics"
    elif has_inv and not has_stats and not has_troubleshooting:
        return "investigation"
    elif has_troubleshooting and has_inv:
        return "troubleshooting"  # Troubleshooting takes precedence over investigation
    elif has_stats and has_inv:
        stats_count = sum(1 for p in stats_patterns if p in q_lower)
        inv_count = sum(1 for p in inv_patterns if p in q_lower)
        if stats_count > inv_count:
            return "statistics"
        else:
            return "investigation"
    else:
        return "investigation"


def _assign_sub_questions_to_specialists(
    sub_questions: List[str],
    intent: Intent,
    entities: Dict[str, Any],
    main_question: str = ""
) -> Dict[str, List[str]]:
    """
    Assign each sub-question to the appropriate specialist based on intent.
    Returns a dict mapping specialist name -> list of sub-questions.
    """
    assignments = {
        "investigation": [],
        "statistics": [],
        "troubleshooting": [],
    }

    # Use sub-questions if provided, otherwise the main question
    questions = sub_questions if sub_questions else ([main_question] if main_question else [])

    if intent == Intent.MIXED:
        # Classify each sub-question individually
        for sq in questions:
            sq_intent = _classify_sub_question_intent(sq)
            if sq_intent in assignments:
                assignments[sq_intent].append(sq)
            else:
                assignments["investigation"].append(sq)
    else:
        # Single intent - all questions go to that specialist
        specialist_key = intent.value
        if specialist_key in assignments:
            assignments[specialist_key] = questions
        else:
            assignments["investigation"] = questions

    # Remove empty lists
    return {k: v for k, v in assignments.items() if v}


def router_node(state: AgentState, mcp_client: Optional[MCPClient] = None) -> Dict[str, Any]:
    """
    Route the request: classify intent, extract entities, resolve entities against MCP,
    decide if breakdown needed, and assign sub-questions to specialists.
    """
    tracer = get_tracer()
    question = state["user_question"]

    start_time = time.time()

    # Call LLM for classification
    result = call_llm(
        messages=[
            {"role": "system", "content": ROUTER_PROMPT},
            {"role": "user", "content": question}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=500,
    )

    latency_ms = (time.time() - start_time) * 1000

    # Parse response
    try:
        routing = json.loads(result.content)
    except json.JSONDecodeError:
        routing = {
            "primary_intent": "investigation",
            "entities": {},
            "needs_breakdown": False,
            "sub_questions": [],
            "reasoning": "Failed to parse router response, defaulting to investigation"
        }

    # Trace LLM call
    trace_llm_call(
        node_name="router",
        model=result.model if hasattr(result, 'model') else "unknown",
        usage=result.usage if hasattr(result, 'usage') else None,
        latency_ms=latency_ms,
        temperature=0.0,
        reasoning="off",
        max_tokens=500,
    )

    # PATTERN-BASED FALLBACK: If LLM classification seems unreliable, use pattern matching
    # This ensures RAG, troubleshooting, statistics get correctly classified even under rate limits
    llm_intent = routing.get("primary_intent", "investigation")
    pattern_intent = _classify_sub_question_intent(question)

    # Override LLM with pattern matching for key intents that are easily confused
    if pattern_intent in ("statistics", "troubleshooting", "rag") and llm_intent != pattern_intent:
        # Pattern matching is more reliable for these distinct patterns
        routing["primary_intent"] = pattern_intent
        routing["reasoning"] = routing.get("reasoning", "") + f" (pattern override: {llm_intent} -> {pattern_intent})"

    # Convert entities to EntityReference objects
    entities = {}
    for entity_type, names in routing.get("entities", {}).items():
        entities[entity_type] = [
            EntityReference(type=entity_type, name=name, resolved=False)
            for name in names
        ]

    # Resolve entities against live MCP data if client available
    if mcp_client is not None:
        try:
            entities = _resolve_entities_against_mcp(mcp_client, entities)
        except Exception as e:
            import logging
            logger = logging.getLogger(__name__)
            logger.warning(f"Entity resolution failed: {e}")

    # Determine intent enum
    intent_str = routing.get("primary_intent", "mixed")
    try:
        intent = Intent(intent_str)
    except ValueError:
        intent = Intent.MIXED

    # PATTERN-BASED MIXED INTENT DETECTION: Force MIXED if multiple independent intents detected
    # This catches cases where LLM misses the mixed classification
    q_lower = question.lower()
    has_stats = any(p in q_lower for p in ["how many", "count of", "number of", "statistics", "total"])
    has_inv = any(p in q_lower for p in ["what is", "show", "find", "get", "explain", "how does", "fields of"])
    has_troubleshooting = any(p in q_lower for p in ["why is", "failing", "failure", "error", "not working", "broken", "not appearing"])

    # Count distinct intents
    intent_count = sum([has_stats, has_inv, has_troubleshooting])
    if intent_count >= 2 and intent != Intent.TROUBLESHOOTING:
        # Multiple independent intents - force MIXED
        intent = Intent.MIXED
        routing["primary_intent"] = "mixed"
        routing["reasoning"] = (routing.get("reasoning", "") + " (pattern: forced MIXED)").strip()

    # Extract symptom intake for troubleshooting intent
    symptom_intake = None
    if intent == Intent.TROUBLESHOOTING:
        symptom_intake = _extract_symptom_intent(routing, question)

    # Get sub-questions
    sub_questions = routing.get("sub_questions", [])
    needs_breakdown = routing.get("needs_breakdown", False)

    # If mixed intent without breakdown, split into sub-questions
    if intent == Intent.MIXED and not needs_breakdown:
        sub_questions = _split_mixed_intent(question, routing.get("entities", {}))

    # Assign sub-questions to specialists
    specialist_assignments = _assign_sub_questions_to_specialists(
        sub_questions, intent, routing.get("entities", {}), question
    )

    # If troubleshooting intent, ensure it's in assignments
    if intent == Intent.TROUBLESHOOTING and "troubleshooting" not in specialist_assignments:
        specialist_assignments["troubleshooting"] = sub_questions or [question]

    # If only one specialist has assignments and it's not mixed, simplify
    if len(specialist_assignments) == 1:
        # Single specialist - direct route
        pass

    # Determine sources needed based on intent
    sources_map = {
        Intent.INVESTIGATION: ["metadata_db", "codebase"],
        Intent.STATISTICS: ["live_data"],
        Intent.TROUBLESHOOTING: ["knowledge", "metadata_db"],
        Intent.MIXED: ["codebase", "metadata_db", "live_data", "knowledge"],
    }
    sources_needed = sources_map.get(intent, ["metadata_db"])

    # Complexity: multi if breakdown needed or multiple specialists
    complexity = "multi" if (needs_breakdown or len(specialist_assignments) > 1) else "simple"

    # Specialist list from assignments
    specialist_list = [k for k, v in specialist_assignments.items() if v]
    if not specialist_list:
        specialist_list = ["investigation"]

    # Parallel: multiple independent specialists
    parallel = len(specialist_list) > 1 and not needs_breakdown

    # Return ONLY delta updates
    target_entities = _extract_target_entities(question)
    return {
        "intent": intent,
        "sources_needed": sources_needed,
        "complexity": complexity,
        "specialists": specialist_list,
        "parallel": parallel,
        "entities": entities,
        "needs_breakdown": needs_breakdown,
        "sub_questions": sub_questions,
        "specialist_assignments": specialist_assignments,
        "symptom_intake": symptom_intake,
        "needs_live_query": _needs_live_query(question),
        "target_entities": target_entities,
        "stages_executed": ["router"],
        "model_calls": 1,
    }


def _split_mixed_intent(question: str, entities: Dict[str, List[str]]) -> List[str]:
    """
    Split a mixed-intent question into independent sub-questions.
    Each sub-question is tailored to a specific intent.
    """
    sub_questions = []
    q_lower = question.lower()

    # Detect intent patterns
    stats_patterns = ["how many", "count of", "number of", "statistics", "total"]
    has_stats = any(p in q_lower for p in stats_patterns)

    inv_patterns = ["show", "find", "get", "what is", "explain", "how does", "why", "fields of"]
    has_inv = any(p in q_lower for p in inv_patterns)

    rag_patterns = ["have we seen", "similar", "previous", "historical", "past ticket", "known issue"]
    has_rag = any(p in q_lower for p in rag_patterns)

    troubleshooting_patterns = ["why is", "failing", "failure", "error", "not working", "broken",
                                "issue with", "not appearing", "transaction failed", "problem with", "diagnose"]
    has_troubleshooting = any(p in q_lower for p in troubleshooting_patterns)

    # Helper: strip statistics/count phrases to leave the investigation-specific part
    def _strip_stats_phrases(q: str) -> str:
        q = re.sub(r'\bhow many\b.*?(?=\b(and|with|in|for|of)\b|$)', '', q, flags=re.I)
        q = re.sub(r'\bcount of\b.*', '', q, flags=re.I)
        q = re.sub(r'\bnumber of\b.*', '', q, flags=re.I)
        q = re.sub(r'\bstatistics\b.*', '', q, flags=re.I)
        q = re.sub(r'\btotal\b.*', '', q, flags=re.I)
        return q.strip(" ,.and")

    # Helper: extract the entity being counted from a statistics question
    def _extract_stats_entity(q: str) -> str:
        """Extract what entity the user is asking to count (CDOs, CLFs, fields, etc.)"""
        q_lower = q.lower()
        # Check for specific entity types in the question
        if "clf" in q_lower:
            return "CLFs"
        elif "field" in q_lower:
            return "fields"
        elif "cdo" in q_lower:
            return "CDOs"
        elif "table" in q_lower:
            return "tables"
        elif "query" in q_lower:
            return "queries"
        elif "function" in q_lower:
            return "functions"
        return "CDOs"  # default fallback

    # Build intent-specific sub-questions
    # Extract what entity the user wants to count for statistics sub-questions
    stats_entity = _extract_stats_entity(question) if has_stats else "CDOs"
    stats_question = f"How many {stats_entity} are there?"

    if has_troubleshooting and has_stats and has_inv:
        sub_questions.append(f"Troubleshooting: {question}")
        sub_questions.append(stats_question)
        inv_part = _strip_stats_phrases(question) or question
        sub_questions.append(f"Investigation: {inv_part}")
    elif has_troubleshooting and has_stats:
        sub_questions.append(f"Troubleshooting: {question}")
        sub_questions.append(stats_question)
    elif has_troubleshooting and has_inv:
        sub_questions.append(f"Troubleshooting: {question}")
        sub_questions.append(f"Investigation: {question}")
    elif has_troubleshooting and has_rag:
        sub_questions.append(f"Troubleshooting: {question}")
        sub_questions.append(f"RAG: historical {question}")
    elif has_troubleshooting:
        sub_questions.append(f"Troubleshooting: {question}")
    elif has_stats and has_inv:
        sub_questions.append(stats_question)
        inv_part = _strip_stats_phrases(question) or question
        sub_questions.append(f"Investigation: {inv_part}")
    elif has_stats and has_rag:
        sub_questions.append(f"Statistics: {question}")
        sub_questions.append(f"RAG: historical {question}")
    elif has_inv and has_rag:
        sub_questions.append(f"Investigation: {question}")
        sub_questions.append(f"RAG: historical {question}")
    elif has_stats:
        sub_questions.append(f"Statistics: {question}")
    elif has_inv:
        sub_questions.append(f"Investigation: {question}")
    elif has_rag:
        sub_questions.append(f"RAG: {question}")
    else:
        sub_questions = [question]

    return sub_questions


def _extract_symptom_intent(routing: Dict[str, Any], question: str) -> Optional[SymptomIntake]:
    """
    Extract structured symptom intake from router LLM response and question.
    Used for troubleshooting intent to capture what failed, when, and affected entities.
    """
    entities = routing.get("entities", {})

    # Collect affected entities from all entity types
    affected = []
    for entity_type, names in entities.items():
        if names:
            affected.extend(names)

    # Extract operation name from question context
    operation = None
    q_lower = question.lower()
    common_operations = ["rackin", "movein", "collectdata", "productmaint", "ship", "receive", "transact"]
    for op in common_operations:
        if op in q_lower:
            operation = op.title()
            break

    # Look for error message patterns in question
    error_message = None
    error_indicators = ["error", "failed", "failure", "exception", "invalid", "not found"]
    for indicator in error_indicators:
        if indicator in q_lower:
            # Use full question as error context for now
            error_message = question
            break

    # Extract time of occurrence (simple pattern matching)
    time_of_occurrence = None
    time_indicators = ["today", "yesterday", "this morning", "this afternoon", "at ", "on ", "time"]
    for indicator in time_indicators:
        if indicator in q_lower:
            time_of_occurrence = question  # Store full context; refine later
            break

    # Extract recent changes
    recent_changes = None
    change_indicators = ["changed", "modified", "updated", "recent", "new", "upgrade", "patch"]
    for indicator in change_indicators:
        if indicator in q_lower:
            recent_changes = question
            break

    # Identify missing identifiers
    missing = []
    if not any("container" in str(e).lower() for e in affected):
        missing.append("Container ID")
    if not any("rack" in str(e).lower() for e in affected):
        missing.append("Rack ID")
    if not any("lot" in str(e).lower() for e in affected):
        missing.append("Lot ID")

    return SymptomIntake(
        operation=operation,
        error_message=error_message,
        affected_entities=affected,
        time_of_occurrence=time_of_occurrence,
        recent_changes=recent_changes,
        symptom_description=question,
        missing_identifiers=missing,
    )


def route_to_specialists(state: AgentState) -> Union[str, List[str]]:
    """
    Conditional edge function: determine which specialist(s) to route to.

    Returns a single specialist name at a time (sequential execution to avoid
    concurrent state update issues). Checks which specialist results are already
    present in state to avoid re-running completed specialists.
    """
    intent = state.get("intent", Intent.MIXED)
    needs_breakdown = state.get("needs_breakdown", False)
    specialist_assignments = state.get("specialist_assignments", {})

    if needs_breakdown:
        return "planner"

    # Determine which specialists have already completed (result present in state)
    completed = set()
    for spec in ["investigation", "statistics", "rag", "troubleshooting"]:
        if state.get(f"{spec}_result") is not None:
            completed.add(spec)

    # Troubleshooting intent routes to the runbook_retrieval node (start of troubleshooting workflow)
    if intent == Intent.TROUBLESHOOTING:
        if "troubleshooting" in specialist_assignments and specialist_assignments["troubleshooting"]:
            if "troubleshooting" not in completed:
                return "runbook_retrieval"
            # Troubleshooting done, check for other specialists
            active_specialists = [k for k, v in specialist_assignments.items() if v and k != "troubleshooting" and k not in completed]
            if active_specialists:
                return active_specialists[0]
            return "synthesis"

    # Build ordered list of active specialists not yet completed
    active_specialists = [k for k, v in specialist_assignments.items() if v and k not in completed]

    if len(active_specialists) == 0:
        # No assignments - default to investigation with full question
        if "investigation" not in completed:
            return "investigation"
        return "synthesis"

    # Return the first remaining specialist (sequential)
    return active_specialists[0]
