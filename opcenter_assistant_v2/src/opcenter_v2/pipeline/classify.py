"""
Classifier for Opcenter Assistant V2.
Single LLM call to extract intent, entities, and constraints from user query.
Uses structured output with Pydantic validation.
"""
import logging
import json
from typing import Any, Dict, List, Optional

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ClassificationResult,
    IntentType,
    InvestigationDepth,
    RawEntity,
    EntityType,
)
from opcenter_v2.domain.rules import get_domain_rules

logger = logging.getLogger(__name__)

# Intent descriptions for classifier prompt
INTENT_DESCRIPTIONS = {
    IntentType.CDO_DEFINITION: "User wants to understand a CDO - what it is, its parent, description, table mapping",
    IntentType.CDO_FIELDS: "User wants to see fields of a CDO - names, types, constraints, inherited fields",
    IntentType.CDO_INHERITANCE: "User wants to understand CDO hierarchy - parent, children, ancestors",
    IntentType.CDO_RELATIONSHIPS: "User wants to know CDO relationships - references, dependencies, usage",
    IntentType.CDO_DB_MAPPING: "User wants to know database mapping - which table, column mappings for fields",
    IntentType.CLF_DEFINITION: "User wants to understand a specific CLF - what it does, its code, functions called",
    IntentType.CLF_EXECUTION_FLOW: "User wants to trace CLF execution flow - nested calls, dependencies, sequence",
    IntentType.EVENT_EXECUTION: "User wants to know what happens when a CDO event fires - Initialize, Validate, Execute, etc.",
    IntentType.FUNCTION_DISCOVERY: "User wants to find or understand functions - what functions exist, what they do",
    IntentType.FUNCTION_PARAMETERS: "User wants to know function parameters - required/optional params for a function",
    IntentType.DATABASE_SCHEMA: "User wants database schema info - table columns, indexes, constraints",
    IntentType.SQL_INVESTIGATION: "User wants to find or understand named queries - SQL, parameters, related tables",
    IntentType.LIVE_DATA_QUERY: "User wants to execute a live query against Opcenter database - needs authorization",
    IntentType.API_DISCOVERY: "User wants to discover Opcenter APIs - what APIs exist, their purpose",
    IntentType.API_REQUEST_BUILD: "User wants to build an API request - parameters, payload structure",
    IntentType.MODELING_GET: "User wants to retrieve a modeling entity - Factory, Product, BOM, etc.",
    IntentType.MODELING_LIST: "User wants to list modeling entities - with filters, pagination",
    IntentType.MODELING_CREATE: "User wants to create a new modeling entity - requires confirmation",
    IntentType.MODELING_UPDATE: "User wants to update a modeling entity - requires confirmation",
    IntentType.MODELING_DELETE: "User wants to delete a modeling entity - requires confirmation",
    IntentType.MODELING_EVENT: "User wants to perform an event on a modeling entity - requires confirmation",
    IntentType.GLOBAL_SEARCH: "User wants to search across all Opcenter entities - keyword search",
    IntentType.CROSS_DOMAIN: "Question spans multiple domains - CDO + CLF + Table + Function, etc.",
    IntentType.TROUBLESHOOTING: "User is troubleshooting an issue - why something fails, error analysis",
    IntentType.IMPACT_ANALYSIS: "User wants to understand impact of a change - what breaks if field/CDO changed",
    IntentType.VALIDATION: "User wants to validate something - CLF syntax, configuration, etc.",
    IntentType.METADATA_STATISTICS: "User wants metadata statistics - counts of CDOs, CLFs, tables, fields, etc.",
}

# Few-shot examples for classifier
CLASSIFIER_EXAMPLES = [
    {
        "query": "What is the Container CDO?",
        "result": {
            "intent": "cdo_definition",
            "confidence": 0.99,
            "entities": [{"type": "CDO", "name": "Container", "confidence": 0.99}],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "shallow",
            "suggested_workflow": "cdo_investigation",
            "fallback_plan": ["get_cdo"],
            "reasoning": "Direct lookup of CDO definition"
        }
    },
    {
        "query": "Show me Container fields",
        "result": {
            "intent": "cdo_fields",
            "confidence": 0.99,
            "entities": [{"type": "CDO", "name": "Container", "confidence": 0.99}],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "shallow",
            "suggested_workflow": "cdo_investigation",
            "fallback_plan": ["get_cdo_fields"],
            "reasoning": "Request for CDO fields"
        }
    },
    {
        "query": "What happens when Container is initialized?",
        "result": {
            "intent": "event_execution",
            "confidence": 0.98,
            "entities": [
                {"type": "CDO", "name": "Container", "confidence": 0.99},
                {"type": "EVENT", "name": "Initialize", "confidence": 0.99}
            ],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "event_execution",
            "fallback_plan": ["get_event_clfs", "get_clf_execution_flow", "get_clf"],
            "reasoning": "Event execution investigation for Container Initialize"
        }
    },
    {
        "query": "Explain MoveIn_Execute CLF",
        "result": {
            "intent": "clf_definition",
            "confidence": 0.95,
            "entities": [{"type": "CLF", "name": "MoveIn_Execute", "confidence": 0.95}],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "clf_investigation",
            "fallback_plan": ["get_clf", "get_functions"],
            "reasoning": "CLF definition request"
        }
    },
    {
        "query": "Why does MoveIn fail when carrier has no slots?",
        "result": {
            "intent": "troubleshooting",
            "confidence": 0.9,
            "entities": [
                {"type": "CDO", "name": "MoveIn", "confidence": 0.95},
                {"type": "CDO", "name": "Carrier", "confidence": 0.9}
            ],
            "constraints": {},
            "requires_live_data": True,
            "requires_write": False,
            "investigation_depth": "deep",
            "suggested_workflow": "troubleshooting",
            "fallback_plan": ["get_event_clfs", "get_clf_execution_flow", "get_clf", "query_adhoc"],
            "reasoning": "Troubleshooting failure scenario with live data check"
        }
    },
    {
        "query": "Where is Container.CurrentStatus stored in database?",
        "result": {
            "intent": "cdo_db_mapping",
            "confidence": 0.98,
            "entities": [
                {"type": "CDO", "name": "Container", "confidence": 0.99},
                {"type": "FIELD", "name": "CurrentStatus", "confidence": 0.95}
            ],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "field_mapping",
            "fallback_plan": ["get_cdo_fields", "get_field_to_column_mapping", "get_table_schema"],
            "reasoning": "Field to database column mapping"
        }
    },
    {
        "query": "Find all CLFs that call GetContainer",
        "result": {
            "intent": "clf_execution_flow",
            "confidence": 0.92,
            "entities": [{"type": "FUNCTION", "name": "GetContainer", "confidence": 0.9}],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "clf_investigation",
            "fallback_plan": ["get_clfs_by_function", "get_clf"],
            "reasoning": "Find CLFs by function usage"
        }
    },
    {
        "query": "How to use TI_RackIn API?",
        "result": {
            "intent": "api_request_build",
            "confidence": 0.95,
            "entities": [{"type": "API", "name": "TI_RackIn", "confidence": 0.95}],
            "constraints": {},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "api_investigation",
            "fallback_plan": ["get_opcenter_api_info", "build_opcenter_api_request"],
            "reasoning": "API request building"
        }
    },
    {
        "query": "Create a new Factory called Acme",
        "result": {
            "intent": "modeling_create",
            "confidence": 0.95,
            "entities": [
                {"type": "CDO", "name": "Factory", "confidence": 0.99},
                {"type": "FIELD", "name": "Name", "confidence": 0.9}
            ],
            "constraints": {"entity_name": "Acme"},
            "requires_live_data": False,
            "requires_write": True,
            "investigation_depth": "standard",
            "suggested_workflow": "modeling_crud",
            "fallback_plan": ["query_cdo_info", "modeling_create"],
            "reasoning": "Modeling entity creation"
        }
    },
    {
        "query": "Compare Container vs Product initialization",
        "result": {
            "intent": "cross_domain",
            "confidence": 0.9,
            "entities": [
                {"type": "CDO", "name": "Container", "confidence": 0.95},
                {"type": "CDO", "name": "Product", "confidence": 0.95},
                {"type": "EVENT", "name": "Initialize", "confidence": 0.99}
            ],
            "constraints": {"compare": True},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "deep",
            "suggested_workflow": "compare_event_execution",
            "fallback_plan": ["get_event_clfs", "get_clf_execution_flow"],
            "reasoning": "Cross-domain comparison of event execution"
        }
    },
    {
        "query": "Search for SlotQty in CLF code",
        "result": {
            "intent": "global_search",
            "confidence": 0.9,
            "entities": [
                {"type": "FIELD", "name": "SlotQty", "confidence": 0.9}
            ],
            "constraints": {"search_in": "clf_content"},
            "requires_live_data": False,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "global_search",
            "fallback_plan": ["global_search"],
            "reasoning": "Global search for field in CLF code"
        }
    },
    {
        "query": "which container is in which rack",
        "result": {
            "intent": "live_data_query",
            "confidence": 0.95,
            "entities": [
                {"type": "CDO", "name": "Container", "confidence": 0.99},
                {"type": "CDO", "name": "Rack", "confidence": 0.9}
            ],
            "constraints": {},
            "requires_live_data": True,
            "requires_write": False,
            "investigation_depth": "standard",
            "suggested_workflow": "container_rack_query",
            "fallback_plan": ["query_adhoc", "get_table_schema"],
            "reasoning": "Container to rack mapping query"
        }
    }
]


class Classifier:
    """
    Classifies user queries into structured intent with entities and constraints.
    Single LLM call with structured output.
    """

    def __init__(self):
        self.settings = load_settings()
        self.domain_rules = get_domain_rules()
        self._model_name = self.settings.models.classifier
        self._prompt = self._build_prompt()

    def _build_prompt(self) -> str:
        """Build the classifier prompt with all intent types and examples."""
        intent_list = "\n".join([f"- {k.value}: {v}" for k, v in INTENT_DESCRIPTIONS.items()])

        examples_str = ""
        for ex in CLASSIFIER_EXAMPLES:
            examples_str += f"\nUser: {ex['query']}\n"
            examples_str += f"Result: {json.dumps(ex['result'], indent=2)}\n"

        return f"""You are an Opcenter expert classifying user questions. Output ONLY valid JSON matching the ClassificationResult schema.

INTENT TYPES (choose ONE primary):
{intent_list}

ENTITY TYPES: CDO, CLF, FUNCTION, TABLE, QUERY, API, FIELD, EVENT, ENUM

EXTRACT ALL Opcenter entities mentioned. Use EXACT Opcenter naming (Container, MoveIn, Initialize, GetContainer, TI_RackIn, etc.).
If uncertain about exact name, include with lower confidence.

CONSTRAINTS: Note explicit constraints (e.g., "only current revision", "dry run only", "max 10 rows", "compare X vs Y").

INVESTIGATION DEPTH:
- shallow: Direct lookup, single tool (get_cdo, get_clf, search_cdos)
- standard: Known multi-step workflow (event_execution, field_mapping, clf_investigation)
- deep: Cross-domain, troubleshooting, comparison, impact analysis

OUTPUT: Valid JSON ONLY. No explanations, no markdown, no text before or after.

EXAMPLES:
{examples_str}

Now classify:
User: {{user_query}}
Conversation context: {{context}}
"""

    def _format_context(self, context: Optional[Any]) -> str:
        """Format conversation context for prompt."""
        if not context:
            return "None"

        parts = []
        if hasattr(context, 'entity_refs') and context.entity_refs:
            entities = ", ".join([f"{e.type.value}:{e.name}" for e in context.entity_refs[-3:]])
            parts.append(f"Recent entities: {entities}")
        if hasattr(context, 'last_intent') and context.last_intent:
            parts.append(f"Last intent: {context.last_intent.value}")
        if hasattr(context, 'last_workflow') and context.last_workflow:
            parts.append(f"Last workflow: {context.last_workflow}")
        if hasattr(context, 'turn_count'):
            parts.append(f"Turn: {context.turn_count}")

        return "; ".join(parts) if parts else "None"

    async def classify(self, query: str, context: Optional[Any] = None) -> ClassificationResult:
        """
        Classify a user query using LLM (primary) with rule-based fallback.
        LLM provides semantic understanding beyond keyword matching.
        Falls back to rule-based if LLM confidence is low.
        """
        # Try LLM first (primary) - semantic understanding
        try:
            from opcenter_v2.llm.client import get_llm_client

            llm_client = get_llm_client()
            await llm_client._ensure_initialized()

            if llm_client.is_available():
                prompt = self._build_prompt()
                formatted_prompt = prompt.replace("{{user_query}}", query).replace("{{context}}", self._format_context(context))

                result = await llm_client.text_completion(
                    model=self.settings.llm_gateway.model,
                    messages=[{"role": "user", "content": formatted_prompt}],
                    temperature=0.0,
                    max_tokens=2048,
                )
                if result is not None:
                    import json
                    try:
                        content = result.strip()
                        if content.startswith("```"):
                            import re
                            match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", content, re.DOTALL)
                            if match:
                                content = match.group(1)
                        parsed = json.loads(content)
                        if "intent" in parsed and "entities" in parsed:
                            llm_result = ClassificationResult(**parsed)
                            # Only use LLM if confident
                            if llm_result.confidence >= 0.5:
                                logger.info(f"LLM classification: intent={llm_result.intent}, confidence={llm_result.confidence}")
                                return llm_result
                            logger.warning(f"LLM low confidence ({llm_result.confidence}), falling back to rule-based")
                    except Exception as e:
                        logger.warning(f"Failed to parse LLM classification response: {e}")
        except Exception as e:
            logger.warning(f"LLM classification failed: {e}")

        # Fallback to rule-based (deterministic safety net)
        logger.debug("Using rule-based classification fallback")
        return self._rule_based_classify(query, context)

    def _rule_based_classify(self, query: str, context: Optional[Any] = None) -> ClassificationResult:
        """Rule-based classifier for testing without LLM."""
        query_lower = query.lower()

        # Extract entities using simple keyword matching
        entities = self._extract_entities(query)

        # Determine intent
        intent, confidence, depth, workflow, fallback, constraints = self._determine_intent(query_lower, entities, query)

        return ClassificationResult(
            intent=intent,
            confidence=confidence,
            entities=entities,
            constraints=constraints,
            requires_live_data=self._requires_live_data(query_lower),
            requires_write=self._requires_write(query_lower),
            investigation_depth=depth,
            suggested_workflow=workflow,
            fallback_plan=fallback,
            reasoning=f"Rule-based classification: {intent.value}"
        )

    def _extract_entities(self, query: str) -> List[RawEntity]:
        """Extract entities from query using domain knowledge."""
        entities = []
        query_lower = query.lower()

        # Known CDOs
        from opcenter_v2.domain.rules import get_domain_rules
        domain = get_domain_rules()
        for cdo in domain.cdo_behaviors.keys():
            if cdo.lower() in query_lower:
                entities.append(RawEntity(type=EntityType.CDO, name=cdo, confidence=0.9))

        # Known events
        for event in domain.get_common_events_list():
            if event.lower() in query_lower:
                entities.append(RawEntity(type=EntityType.EVENT, name=event, confidence=0.9))

        # Known fields
        for field in ["ContainerId", "ContainerName", "CurrentStatus", "CarrierId", "CarrierName",
                      "ProductId", "ProductName", "Revision", "SlotQty", "Qty", "Description", "fields"]:
            if field.lower() in query_lower:
                entities.append(RawEntity(type=EntityType.FIELD, name=field, confidence=0.85))

        # Known APIs
        for api in domain.api_patterns.keys():
            if api.lower() in query_lower or api.replace("_", " ").lower() in query_lower:
                entities.append(RawEntity(type=EntityType.API, name=api, confidence=0.9))

        # Known functions
        for func in ["GetContainer", "GetCarrier", "setfieldex", "throw", "call", "if", "map", "filter", "getvalue"]:
            if func.lower() in query_lower:
                entities.append(RawEntity(type=EntityType.FUNCTION, name=func, confidence=0.85))

        # Known CLFs (partial)
        for clf in ["ContainerMaint_Initialize", "ContainerMaint_Validate", "MoveIn_Execute", "MoveOut_Execute"]:
            if clf.lower() in query_lower or clf.replace("_", " ").lower() in query_lower:
                entities.append(RawEntity(type=EntityType.CLF, name=clf, confidence=0.85))

        return entities

    def _determine_intent(
        self,
        query_lower: str,
        entities: List[RawEntity],
        query: str = ""
    ) -> tuple[IntentType, float, InvestigationDepth, Optional[str], Optional[List[str]], Dict[str, Any]]:
        """Determine intent from query and entities."""

        has_cdo = any(e.type == EntityType.CDO for e in entities)
        has_event = any(e.type == EntityType.EVENT for e in entities)
        has_clf = any(e.type == EntityType.CLF for e in entities)
        has_function = any(e.type == EntityType.FUNCTION for e in entities)
        has_field = any(e.type == EntityType.FIELD for e in entities)
        has_api = any(e.type == EntityType.API for e in entities)
        has_table = any(e.type == EntityType.TABLE for e in entities)

        # Troubleshooting
        if any(w in query_lower for w in ["why", "fail", "error", "not working", "broken", "issue", "problem", "debug"]):
            # Extract error message from query if present
            constraints = {}
            if "error" in query_lower or "fail" in query_lower:
                # Use the full query as error context
                constraints["error_message"] = query
            return IntentType.TROUBLESHOOTING, 0.85, InvestigationDepth.DEEP, "troubleshooting", [
                "get_event_clfs", "get_clf_execution_flow", "get_clf", "query_adhoc"
            ], constraints

        # Impact analysis
        if any(w in query_lower for w in ["impact", "what breaks", "affect", "change"]):
            return IntentType.IMPACT_ANALYSIS, 0.85, InvestigationDepth.DEEP, "impact_analysis", [
                "find_cdo_references", "find_field_references", "get_clfs_by_function"
            ], {}

        # CLF investigation - check BEFORE event execution (MoveIn_Execute has CDO and EVENT in name)
        if has_clf:
            if any(w in query_lower for w in ["flow", "trace", "sequence", "call", "nested"]):
                return IntentType.CLF_EXECUTION_FLOW, 0.9, InvestigationDepth.STANDARD, "clf_investigation", [
                    "get_clf_execution_flow", "get_clf", "get_functions"
                ], {}
            return IntentType.CLF_DEFINITION, 0.9, InvestigationDepth.STANDARD, "clf_investigation", [
                "get_clf", "get_functions"
            ], {}

        # Event execution
        if has_cdo and has_event and any(w in query_lower for w in ["happen", "when", "trigger", "initialize", "execute", "validate"]):
            return IntentType.EVENT_EXECUTION, 0.95, InvestigationDepth.STANDARD, "event_execution", [
                "get_event_clfs", "get_clf_execution_flow", "get_clf"
            ], {}

        # Field mapping
        if has_cdo and has_field and any(w in query_lower for w in ["where", "stored", "database", "column", "table", "mapping"]):
            return IntentType.CDO_DB_MAPPING, 0.95, InvestigationDepth.STANDARD, "field_mapping", [
                "get_cdo_fields", "get_field_to_column_mapping", "get_table_schema"
            ], {}

        # Function discovery
        if has_function:
            return IntentType.FUNCTION_DISCOVERY, 0.85, InvestigationDepth.STANDARD, "clf_investigation", [
                "get_clfs_by_function", "get_functions"
            ], {}

        # API
        if has_api:
            if any(w in query_lower for w in ["build", "request", "payload", "parameter", "call", "execute", "how to use", "how do i use", "usage"]):
                return IntentType.API_REQUEST_BUILD, 0.9, InvestigationDepth.STANDARD, "api_investigation", [
                    "get_opcenter_api_info", "build_opcenter_api_request"
                ], {}
            return IntentType.API_DISCOVERY, 0.9, InvestigationDepth.SHALLOW, "api_investigation", [
                "list_opcenter_apis", "get_opcenter_api_info"
            ], {}

        # Container rack query - check BEFORE modeling because "find" + "container" triggers modeling_get
        container_rack_patterns = [
            "which container", "container in which rack", "rack container",
            "container rack mapping", "containers in racks", "what rack is each container",
            "which container is in which rack", "container rack query", "find container rack",
            "rack and container", "container is in which rack", "rack query",
            "which rack", "containers and racks", "rack container mapping"
        ]
        if any(w in query_lower for w in container_rack_patterns):
            return IntentType.LIVE_DATA_QUERY, 0.95, InvestigationDepth.STANDARD, "container_rack_query", [
                "query_adhoc", "get_table_schema"
            ], {}

        # SQL query validation - check before modeling
        if any(w in query_lower for w in ["validate sql", "validate query", "check query", "check sql", "run query", "execute query", "run sql", "execute sql", "write a sql query", "write sql query", "write query"]):
            return IntentType.LIVE_DATA_QUERY, 0.9, InvestigationDepth.STANDARD, "sql_query_validation", [
                "query_adhoc", "get_table_schema"
            ], {}

        # CDO fields - check BEFORE generic "show" patterns
        if has_cdo and has_field:
            return IntentType.CDO_FIELDS, 0.9, InvestigationDepth.SHALLOW, "cdo_investigation", [
                "get_cdo_fields"
            ], {}

        # Live data query - but NOT for metadata questions like "how many CDOs"
        if any(w in query_lower for w in ["query", "select", "records", "data", "runtime"]):
            return IntentType.LIVE_DATA_QUERY, 0.75, InvestigationDepth.STANDARD, "data_query", [
                "query_adhoc", "get_table_schema"
            ], {}

        # Modeling CRUD
        if any(w in query_lower for w in ["create", "add", "new", "insert"]):
            return IntentType.MODELING_CREATE, 0.85, InvestigationDepth.STANDARD, "modeling_crud", [
                "query_cdo_info", "modeling_create"
            ], {}
        if any(w in query_lower for w in ["update", "modify", "change", "edit"]):
            return IntentType.MODELING_UPDATE, 0.85, InvestigationDepth.STANDARD, "modeling_crud", [
                "modeling_get", "modeling_update"
            ], {}
        if any(w in query_lower for w in ["delete", "remove", "drop"]):
            return IntentType.MODELING_DELETE, 0.85, InvestigationDepth.STANDARD, "modeling_crud", [
                "modeling_get", "modeling_delete"
            ], {}
        if any(w in query_lower for w in ["get ", "show ", "retrieve ", "list "]):
            if has_cdo:
                return IntentType.MODELING_GET, 0.8, InvestigationDepth.SHALLOW, "modeling_crud", [
                    "modeling_get"
                ], {}

        # Count questions about metadata (CDOs, CLFs, tables, etc.) - use metadata
        if any(w in query_lower for w in ["how many", "count", "total number"]):
            # Check if it's about metadata entities
            if any(e in query_lower for e in ["cdo", "clf", "table", "field", "function", "query", "api"]):
                return IntentType.METADATA_STATISTICS, 0.9, InvestigationDepth.SHALLOW, "metadata_statistics", ["get_statistics"], {}

        # CDO definition
        if has_cdo and not has_event and not has_field:
            return IntentType.CDO_DEFINITION, 0.9, InvestigationDepth.SHALLOW, "cdo_investigation", [
                "get_cdo"
            ], {}

        # Global search
        if any(w in query_lower for w in ["search", "find all", "references"]):
            return IntentType.GLOBAL_SEARCH, 0.8, InvestigationDepth.STANDARD, "global_search", [
                "global_search"
            ], {}

        # Default to CDO investigation if CDO present
        if has_cdo:
            return IntentType.CDO_DEFINITION, 0.7, InvestigationDepth.STANDARD, "cdo_investigation", [
                "get_cdo", "get_cdo_fields"
            ], {}

        # Fallback
        return IntentType.GLOBAL_SEARCH, 0.5, InvestigationDepth.STANDARD, "global_search", [
            "global_search"
        ], {}

    def _requires_live_data(self, query_lower: str) -> bool:
        return any(w in query_lower for w in ["record", "data", "actual", "current", "live", "runtime", "query", "select"])

    def _requires_write(self, query_lower: str) -> bool:
        return any(w in query_lower for w in ["create", "add", "new", "insert", "update", "modify", "change", "edit", "delete", "remove", "drop", "execute", "call", "run", "perform"])


# Global instance
_classifier: Optional[Classifier] = None


def get_classifier() -> Classifier:
    """Get global classifier."""
    global _classifier
    if _classifier is None:
        _classifier = Classifier()
    return _classifier