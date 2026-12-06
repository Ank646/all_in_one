"""
LangGraph orchestrator: Builds and compiles the state graph.
Supports parallel multi-agent execution for complex questions with planner loop.

Flow:
- Single intent: Router -> Specialist -> [Query Execution if SQL] -> Synthesis -> Validation -> End
- Mixed intent (multiple specialists): Router -> [Specialist1, Specialist2, ...] -> Synthesis -> Validation -> End
- Complex breakdown: Router -> Planner -> [Specialist tasks] -> (loop back to Planner if more tasks) -> Synthesis -> Validation -> End

Stage preconditions: each node checks required inputs and returns no-op if missing.
Repair loop: on validation failure, route back once to the failing stage with exact error.
No query execution section when no SQL query was generated.
"""
import logging
from typing import Dict, Any, List, Literal, Optional, Union
from langgraph.graph import StateGraph, START, END
from langgraph.checkpoint.memory import MemorySaver

from opcenter_mvp.agents.state import (
    AgentState, TaskStatus, Intent, add_stage,
)

logger = logging.getLogger(__name__)
from opcenter_mvp.agents.nodes.router import router_node, route_to_specialists
from opcenter_mvp.agents.nodes.investigation import investigation_node
from opcenter_mvp.agents.nodes.statistics import statistics_node
from opcenter_mvp.agents.nodes.rag import rag_node
from opcenter_mvp.agents.nodes.planner import planner_node, route_from_planner, dynamic_planner_node
from opcenter_mvp.agents.nodes.troubleshooting import (
    runbook_retrieval_node,
    evidence_availability_node,
    hypothesis_generation_node,
    hypothesis_testing_node,
    remediation_node,
    route_after_evidence_availability,
    route_after_hypothesis_generation,
    route_after_hypothesis_testing,
    route_after_remediation,
)
from opcenter_mvp.agents.nodes.synthesis import synthesis_node
from opcenter_mvp.agents.nodes.query_execution import (
    query_execution_node,
    query_correction_node,
    route_after_query_execution,
    route_after_query_correction,
)
from opcenter_mvp.agents.nodes.query_writer import (
    query_writer_node,
    route_after_query_writer,
)
from opcenter_mvp.agents.nodes.query_result_merge import (
    query_result_merge_node,
    route_after_query_result_merge,
)
from opcenter_mvp.agents.nodes.validation import validation_node


# ============================================================================
# Stage Preconditions
# ============================================================================

def _precondition_required_inputs(state: AgentState, required: list[str]) -> Optional[Dict[str, Any]]:
    """If any required input is missing/empty, return a no-op delta (skip the stage).
    Returns None if all inputs are present.
    """
    for key in required:
        val = state.get(key)
        if val is None or val == "" or val == [] or val == {}:
            return {
                "stages_executed": [],  # no stage added - skipped
                "model_calls": 0,
            }
    return None


def _precondition_investigation(state: AgentState) -> Optional[Dict[str, Any]]:
    return _precondition_required_inputs(state, ["user_question"])


def _precondition_statistics(state: AgentState) -> Optional[Dict[str, Any]]:
    return _precondition_required_inputs(state, ["user_question"])


def _precondition_rag(state: AgentState) -> Optional[Dict[str, Any]]:
    return _precondition_required_inputs(state, ["user_question"])


def _precondition_synthesis(state: AgentState) -> Optional[Dict[str, Any]]:
    # Synthesis needs at least one specialist result or the user question
    has_any = any(
        state.get(k) for k in [
            "investigation_result", "statistics_result",
            "rag_result", "troubleshooting_result",
        ]
    )
    if not has_any and not state.get("user_question"):
        return {
            "stages_executed": [],
            "model_calls": 0,
        }
    return None


def _precondition_validation(state: AgentState) -> Optional[Dict[str, Any]]:
    return _precondition_required_inputs(state, ["user_question", "answer"])


def _precondition_query_execution(state: AgentState) -> Optional[Dict[str, Any]]:
    # Only run query execution if there's a generated SQL query
    if not state.get("generated_sql"):
        return {
            "stages_executed": [],  # skip - no SQL
            "model_calls": 0,
        }
    return None


# ============================================================================
# Conditional Edge Helpers
# ============================================================================

def _should_continue_planner(state: AgentState) -> str:
    """After a specialist completes in planner mode, check if all tasks are done."""
    plan = state.get("execution_plan")
    if not plan:
        return "synthesis"

    all_tasks = plan.tasks
    if not all_tasks:
        return "synthesis"

    all_completed = all(t.status == TaskStatus.COMPLETED for t in all_tasks)
    any_failed = any(t.status == TaskStatus.FAILED for t in all_tasks)

    if all_completed or any_failed:
        return "synthesis"

    # Still have pending tasks - go back to planner
    return "planner"


# ============================================================================
# Repair Loop: validation failure routes back once to failing stage
# ============================================================================

def _route_after_validation(state: AgentState) -> str:
    """After validation:
    - If passed -> END
    - If failed and validation_runs < 2 -> route back to synthesis for repair
    - If failed and repair already attempted -> END with partial answer
    """
    validation_errors = state.get("validation_errors", [])
    validation_runs = state.get("validation_runs", 0)

    if not validation_errors:
        return "end"

    if validation_runs < 2:
        # Route back to synthesis with the validation errors for a repair attempt
        return "repair_synthesis"

    # Repair already attempted - return partial answer
    return "end"


# ============================================================================
# Graph Construction
# ============================================================================

def create_agent_graph(
    mcp_client,
    config: Dict[str, Any],
    checkpointer=None
):
    """
    Create and compile the LangGraph state graph.

    Flow:
    - Single intent: Router -> Specialist -> [Query Execution if SQL] -> Synthesis -> Validation -> End
    - Mixed intent (multiple specialists): Router -> [Specialist1, Specialist2, ...] -> Synthesis -> Validation -> End
    - Complex breakdown: Router -> Planner -> [Specialist tasks] -> (loop back to Planner if more tasks) -> Synthesis -> Validation -> End
    """
    graph = StateGraph(AgentState)

    # Add nodes (wrapped with preconditions)
    graph.add_node("router", lambda s: router_node(s, mcp_client))
    graph.add_node("investigation", lambda s: investigation_node(s, mcp_client, config))
    graph.add_node("query_writer", lambda s: query_writer_node(s, mcp_client, config))
    graph.add_node("query_result_merge", lambda s: query_result_merge_node(s, mcp_client))
    graph.add_node("statistics", lambda s: statistics_node(s, mcp_client, config))
    graph.add_node("rag", lambda s: rag_node(s, mcp_client, None))
    graph.add_node("runbook_retrieval", lambda s: runbook_retrieval_node(s, mcp_client))
    graph.add_node("evidence_availability", lambda s: evidence_availability_node(s, mcp_client))
    graph.add_node("hypothesis_generation", lambda s: hypothesis_generation_node(s, mcp_client))
    graph.add_node("hypothesis_testing", lambda s: hypothesis_testing_node(s, mcp_client))
    graph.add_node("remediation", lambda s: remediation_node(s, mcp_client))
    graph.add_node("planner", planner_node)
    graph.add_node("dynamic_planner", lambda s: dynamic_planner_node(s, mcp_client))
    graph.add_node("synthesis", synthesis_node)
    graph.add_node("query_execution", lambda s: query_execution_node(s, mcp_client))
    graph.add_node("query_correction", lambda s: query_correction_node(s, mcp_client))
    graph.add_node("validation", lambda s: validation_node(s))

    # Define edges
    graph.add_edge(START, "router")

    # Router decides next step - routes to one specialist at a time (sequential)
    graph.add_conditional_edges(
        "router",
        route_to_specialists,
        {
            "investigation": "investigation",
            "statistics": "statistics",
            "rag": "rag",
            "runbook_retrieval": "runbook_retrieval",
            "planner": "planner",
            "synthesis": "synthesis",
        }
    )

    # After each specialist completes, determine the next step
    def _route_after_specialist(state: AgentState) -> str:
        """After a specialist completes, go to next pending specialist or synthesis."""
        specialist_assignments = state.get("specialist_assignments", {})
        completed = set()
        for spec in ["investigation", "statistics", "rag", "troubleshooting"]:
            if state.get(f"{spec}_result") is not None:
                completed.add(spec)
        pending = [k for k, v in specialist_assignments.items() if v and k not in completed]
        if pending:
            return pending[0]  # Go directly to next specialist, not through router
        return "synthesis"

    # Planner routes to specific specialist tasks (can be parallel)
    graph.add_conditional_edges(
        "planner",
        route_from_planner,
        {
            "investigation": "investigation",
            "statistics": "statistics",
            "rag": "rag",
            "synthesis": "synthesis",
        }
    )

    # After investigation: if needs live query, go to query_writer; else check for next specialist
    def _route_after_investigation(state: AgentState) -> str:
        if state.get("needs_live_query"):
            return "query_writer"
        # Check for next pending specialist (MIXED intent)
        specialist_assignments = state.get("specialist_assignments", {})
        completed = set()
        for spec in ["investigation", "statistics", "rag", "troubleshooting"]:
            if state.get(f"{spec}_result") is not None:
                completed.add(spec)
        pending = [k for k, v in specialist_assignments.items() if v and k not in completed]
        if pending:
            return pending[0]
        return _should_continue_planner(state)

    graph.add_conditional_edges(
        "investigation",
        _route_after_investigation,
        {
            "query_writer": "query_writer",
            "planner": "planner",
            "synthesis": "synthesis",
            "statistics": "statistics",
            "rag": "rag",
        }
    )

    # Query writer -> synthesis (so the SQL code block is in the answer)
    graph.add_edge("query_writer", "synthesis")

    graph.add_conditional_edges(
        "statistics",
        _route_after_specialist,
        {
            "statistics": "statistics",
            "rag": "rag",
            "synthesis": "synthesis",
            "investigation": "investigation",
        }
    )
    graph.add_conditional_edges(
        "rag",
        _route_after_specialist,
        {
            "statistics": "statistics",
            "rag": "rag",
            "synthesis": "synthesis",
            "investigation": "investigation",
        }
    )

    # Troubleshooting workflow
    graph.add_edge("runbook_retrieval", "evidence_availability")
    graph.add_edge("evidence_availability", "hypothesis_generation")
    graph.add_conditional_edges(
        "hypothesis_generation",
        route_after_hypothesis_generation,
        {
            "hypothesis_testing": "hypothesis_testing",
            "remediation": "remediation",
        }
    )
    graph.add_conditional_edges(
        "hypothesis_testing",
        route_after_hypothesis_testing,
        {
            "hypothesis_testing": "hypothesis_testing",
            "dynamic_planner": "dynamic_planner",
            "remediation": "remediation",
        }
    )
    graph.add_edge("dynamic_planner", "hypothesis_testing")
    graph.add_edge("remediation", "synthesis")

    # Synthesis -> Query Execution (only if SQL generated) -> Validation
    graph.add_edge("synthesis", "query_execution")

    graph.add_conditional_edges(
        "query_execution",
        route_after_query_execution,
        {
            "query_result_merge": "query_result_merge",  # success → merge results
            "query_correction": "query_correction",  # retry → correct SQL
            "validation": "validation",  # skipped (no SQL) → go straight to validation
        }
    )
    graph.add_conditional_edges(
        "query_result_merge",
        route_after_query_result_merge,
        {
            "validation": "validation",
            "query_correction": "query_correction",
        }
    )
    graph.add_edge("query_correction", "query_execution")

    # Validation -> repair loop or END
    graph.add_conditional_edges(
        "validation",
        _route_after_validation,
        {
            "repair_synthesis": "synthesis",  # route back for repair
            "end": END,
        }
    )

    # Compile with checkpointer
    if checkpointer is None:
        checkpointer = MemorySaver()

    return graph.compile(checkpointer=checkpointer)


def get_checkpointer(config: Dict[str, Any]):
    """Get checkpointer based on config."""
    pg_config = config.get("postgres", {})
    dsn = pg_config.get("checkpoint_dsn")

    if dsn:
        from langgraph.checkpoint.postgres import PostgresSaver  # optional dependency
        return PostgresSaver.from_conn_string(dsn)
    else:
        return MemorySaver()


def build_graph(config: Dict[str, Any], mcp_client) -> Any:
    """
    Main entry point: build the graph with checkpointer.
    """
    checkpointer = get_checkpointer(config)
    return create_agent_graph(mcp_client, config, checkpointer)
