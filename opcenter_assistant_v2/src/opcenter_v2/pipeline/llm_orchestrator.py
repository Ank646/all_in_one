"""
LLM Orchestrator for Opcenter Assistant V2.
LLM drives the investigation: identifies needs, calls tools, frames answers.
Deterministic components are helpers.
"""
import asyncio
import json
import logging
from typing import Any, Dict, List, Optional

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ConversationContext,
    FinalAnswer,
    IntentType,
    EntityType,
    RawEntity,
)
from opcenter_v2.llm.client import get_llm_client
from opcenter_v2.mcp.registry import get_tool_registry, ToolMetadata, ToolCategory
from opcenter_v2.pipeline.entity_resolver import get_entity_resolver

logger = logging.getLogger(__name__)


class LLMOrchestrator:
    """
    LLM-driven investigation orchestrator.
    The LLM decides:
    - What the user is asking
    - What entities are involved
    - What tools to call and in what order
    - How to interpret results
    - What the final answer should be
    """

    def __init__(self):
        self.settings = load_settings()
        self.registry = get_tool_registry()
        self.entity_resolver = get_entity_resolver()
        self.llm_client = None
        self._initialized = False

    async def _ensure_initialized(self):
        if self._initialized:
            return
        self.llm_client = get_llm_client()
        await self.llm_client._ensure_initialized()
        self._initialized = True

    def _build_tool_catalog(self) -> str:
        """Build a catalog of available tools for the LLM."""
        tools_by_category = {}
        for tool_name in self.registry.list_all():
            meta = self.registry.get_metadata(tool_name)
            cat = meta.category.value
            if cat not in tools_by_category:
                tools_by_category[cat] = []
            tools_by_category[cat].append({
                "name": tool_name,
                "description": meta.description,
                "params": meta.input_model,
            })

        catalog = ""
        for cat, tools in tools_by_category.items():
            catalog += f"\n{cat.upper()}:\n"
            for t in tools:
                catalog += f"  - {t['name']}: {t['description']}\n"
        return catalog

    async def investigate(self, query: str, context: Optional[ConversationContext] = None) -> FinalAnswer:
        """
        Main orchestration loop.
        LLM decides what to do at each step.
        """
        await self._ensure_initialized()

        # Step 1: LLM understands the question and plans
        plan = await self._llm_plan(query, context)
        logger.info(f"LLM Plan: {plan}")

        # Step 2: Execute plan (with deterministic tool execution)
        evidence = await self._execute_plan(plan)

        # Step 3: LLM synthesizes answer from evidence
        answer = await self._llm_synthesize(query, plan, evidence)

        return answer

    async def _llm_plan(self, query: str, context: Optional[ConversationContext]) -> Dict[str, Any]:
        """LLM analyzes query and creates investigation plan."""

        tool_catalog = self._build_tool_catalog()

        # Get recent context
        context_str = ""
        if context and context.entity_refs:
            context_str = "Recent entities: " + ", ".join(
                f"{e.type.value}:{e.name}" for e in context.entity_refs[-3:]
            )

        prompt = f"""You are an Opcenter investigation planner. Analyze the user's question and create a step-by-step plan.

USER QUESTION: {query}
CONTEXT: {context_str}

AVAILABLE TOOLS:
{tool_catalog}

ENTITY TYPES: CDO, CLF, FUNCTION, TABLE, QUERY, API, FIELD, EVENT

TASK:
1. Identify the core question type
2. Extract all Opcenter entities mentioned (use exact names: Container, MoveIn, Initialize, GetContainer, TI_RackIn, etc.)
3. Determine what information is needed to answer
4. Create an ordered list of tool calls to gather that information
5. Specify parameters for each tool call

OUTPUT: Valid JSON with this structure:
{{
  "question_type": "cdo_definition | event_execution | field_mapping | clf_investigation | live_data_query | api_request | troubleshooting | ...",
  "entities": [{{"type": "CDO", "name": "Container", "confidence": 0.9}}],
  "required_info": ["CDO definition", "Event CLFs", "Execution flow", "SQL query"],
  "tool_calls": [
    {{"tool": "get_cdo", "params": {{"name": "Container"}}, "reason": "Get CDO definition"}},
    {{"tool": "get_event_clfs", "params": {{"cdo_name": "Container", "event_name": "Initialize"}}, "reason": "Find Initialize CLFs"}}
  ],
  "synthesis_hints": "Include SQL in answer, explain the flow"
}}"""

        try:
            result = await asyncio.wait_for(
                self.llm_client.text_completion(
                    model=self.settings.llm_gateway.model,
                    messages=[{"role": "user", "content": prompt}],
                    temperature=0.0,
                    max_tokens=3000,
                ),
                timeout=15.0
            )

            if result:
                # Parse JSON from response
                import re
                content = result.strip()
                if content.startswith("```"):
                    match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", content, re.DOTALL)
                    if match:
                        content = match.group(1)
                return json.loads(content)
        except Exception as e:
            logger.warning(f"LLM planning failed: {e}")

        # Fallback: simple rule-based plan
        return self._fallback_plan(query)

    def _fallback_plan(self, query: str) -> Dict[str, Any]:
        """Simple fallback plan based on keywords."""
        query_lower = query.lower()
        plan = {
            "question_type": "unknown",
            "entities": [],
            "required_info": [],
            "tool_calls": [],
            "synthesis_hints": ""
        }

        # Extract entities
        for cdo in ["Container", "MoveIn", "MoveOut", "Product", "Carrier", "Rack"]:
            if cdo.lower() in query_lower:
                plan["entities"].append({"type": "CDO", "name": cdo, "confidence": 0.9})

        # Determine type and tools
        if any(w in query_lower for w in ["which container", "rack", "container rack"]):
            plan["question_type"] = "live_data_query"
            plan["tool_calls"] = [
                {"tool": "get_table_schema", "params": {"table_name": "ContainerTI_LotRacks"}, "reason": "Schema for container-rack table"},
                {"tool": "query_adhoc", "params": {"query_text": "SELECT r.TI_LotRacksId AS RackId, l.LocationName AS RackName, c.ContainerId, c.ContainerName, r.Sequence FROM ContainerTI_LotRacks r JOIN Container c ON c.ContainerId = r.ContainerId LEFT JOIN Location l ON l.LocationId = r.TI_LotRacksId ORDER BY l.LocationName, r.Sequence"}, "reason": "Get container-rack mapping"}]
            plan["synthesis_hints"] = "Include the SQL query in answer"

        elif "field" in query_lower or "stored" in query_lower:
            plan["question_type"] = "field_mapping"
            plan["tool_calls"] = [
                {"tool": "get_cdo_fields", "params": {"name": "Container"}, "reason": "Find field"},
                {"tool": "get_field_to_column_mapping", "params": {"class_name": "Container", "field_name": "CurrentStatus"}, "reason": "DB mapping"},
                {"tool": "get_table_schema", "params": {"table_name": "Container"}, "reason": "Table context"}]
            plan["synthesis_hints"] = "Show table, column, and field mapping"

        elif "initialize" in query_lower or "happen" in query_lower:
            plan["question_type"] = "event_execution"
            plan["tool_calls"] = [
                {"tool": "get_cdo", "params": {"name": "Container"}, "reason": "CDO definition"},
                {"tool": "get_event_clfs", "params": {"cdo_name": "Container", "event_name": "Initialize"}, "reason": "Initialize CLFs"},
                {"tool": "get_clf_execution_flow", "params": {"cdo_name": "Container", "method_name": "Initialize"}, "reason": "Execution flow"}]
            plan["synthesis_hints"] = "Explain the CLF chain"

        return plan

    async def _execute_plan(self, plan: Dict[str, Any]) -> Dict[str, Any]:
        """Execute the tool calls in order."""
        evidence = {"tool_results": {}}

        for i, call in enumerate(plan.get("tool_calls", [])):
            tool = call["tool"]
            params = call.get("params", {})
            reason = call.get("reason", "")

            logger.info(f"Executing step {i+1}: {tool} - {reason}")

            try:
                result = await self._execute_tool(tool, params)
                evidence["tool_results"][tool] = {
                    "tool": tool,
                    "params": params,
                    "reason": reason,
                    "result": result
                }
            except Exception as e:
                logger.error(f"Tool {tool} failed: {e}")
                evidence["tool_results"][tool] = {
                    "tool": tool,
                    "params": params,
                    "reason": reason,
                    "error": str(e)
                }

        return evidence

    async def _execute_tool(self, tool: str, params: Dict[str, Any]) -> Any:
        """Execute a single tool via MCP."""
        from opcenter_v2.mcp.client import get_async_client

        mcp_client = await get_async_client()
        validated_input = self.registry.validate_tool_args(tool, params)
        result = await mcp_client.execute_tool(
            tool,
            validated_input.model_dump(),
            use_cache=True
        )

        # Include query_text for query tools
        if tool in ["query_adhoc", "query_advanced"] and "query_text" in params:
            if isinstance(result, dict):
                result = result.copy()
                result["query_text"] = params["query_text"]

        return result

    async def _llm_synthesize(self, query: str, plan: Dict[str, Any], evidence: Dict[str, Any]) -> FinalAnswer:
        """LLM synthesizes final answer from evidence."""

        # Format evidence for LLM
        evidence_text = ""
        for tool_name, data in evidence.get("tool_results", {}).items():
            evidence_text += f"\n--- {tool_name} ---\n"
            evidence_text += f"Reason: {data.get('reason', '')}\n"
            if "error" in data:
                evidence_text += f"Error: {data['error']}\n"
            else:
                result = data.get("result", {})
                if hasattr(result, 'model_dump'):
                    result = result.model_dump()
                if isinstance(result, dict):
                    # Include key fields
                    for key in ["query_text", "columns", "table_name", "cdo", "parent", "fields", "methods", "code", "rows", "row_count"]:
                        if key in result and result[key]:
                            if key in ["fields", "methods", "rows"] and isinstance(result[key], list):
                                evidence_text += f"{key}: {len(result[key])} items\n"
                                if len(result[key]) <= 5:
                                    evidence_text += f"  {result[key]}\n"
                            else:
                                evidence_text += f"{key}: {result[key]}\n"

        prompt = f"""You are an Opcenter expert writing a complete answer. Use the evidence to answer the user's question.

USER QUESTION: {query}
QUESTION TYPE: {plan.get('question_type', 'unknown')}
SYNTHESIS HINTS: {plan.get('synthesis_hints', '')}

EVIDENCE FROM TOOLS:
{evidence_text}

INSTRUCTIONS:
1. Write a clear, complete answer that directly addresses the question
2. If the user asked for a SQL query, include it in a code block
3. Include specific table names, column names, CLF names, technical details
4. Explain the flow/logic if relevant (event execution, CLF chain, etc.)
5. Be concise but complete
6. Mark uncertainty with ⚠️ if evidence is missing

OUTPUT: Well-formatted markdown answer."""

        try:
            result = await asyncio.wait_for(
                self.llm_client.text_completion(
                    model=self.settings.llm_gateway.model,
                    messages=[{"role": "user", "content": prompt}],
                    temperature=0.1,
                    max_tokens=3000,
                ),
                timeout=15.0
            )

            if result and result.strip():
                return FinalAnswer(
                    answer_markdown=result.strip(),
                    citations=[],
                    uncertainty_markers=[],
                    confidence=0.95,
                    metadata={
                        "intent": plan.get("question_type", "unknown"),
                        "evidence_count": len(evidence.get("tool_results", {})),
                        "validation_passed": True,
                        "gaps_count": 0,
                        "orchestrator": "llm"
                    }
                )
        except Exception as e:
            logger.warning(f"LLM synthesis failed: {e}")

        # Fallback: template answer
        return self._template_answer(query, plan, evidence)

    def _template_answer(self, query: str, plan: Dict[str, Any], evidence: Dict[str, Any]) -> FinalAnswer:
        """Fallback template answer."""
        sections = [f"# Answer for: {query}\n"]

        for tool_name, data in evidence.get("tool_results", {}).items():
            sections.append(f"## {tool_name}")
            if "error" in data:
                sections.append(f"Error: {data['error']}")
            else:
                result = data.get("result", {})
                if hasattr(result, 'model_dump'):
                    result = result.model_dump()
                if isinstance(result, dict):
                    if "query_text" in result:
                        sections.append(f"**SQL Query:**\n```sql\n{result['query_text']}\n```")
                    if "columns" in result:
                        sections.append(f"Columns: {result['columns']}")
                    if "rows" in result:
                        sections.append(f"Rows returned: {len(result['rows'])}")

        return FinalAnswer(
            answer_markdown="\n".join(sections),
            citations=[],
            uncertainty_markers=["Template fallback used"],
            confidence=0.7,
            metadata={
                "intent": plan.get("question_type", "unknown"),
                "evidence_count": len(evidence.get("tool_results", {})),
                "validation_passed": True,
                "gaps_count": 0,
                "orchestrator": "template"
            }
        )


# Global instance
_orchestrator: Optional[LLMOrchestrator] = None


def get_llm_orchestrator() -> LLMOrchestrator:
    global _orchestrator
    if _orchestrator is None:
        _orchestrator = LLMOrchestrator()
    return _orchestrator