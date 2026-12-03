"""
Planner Node: Breaks down complex questions into dependent task DAG.
Supports both initial planning and dynamic replanning during troubleshooting.
"""
import json
import logging
from typing import Dict, Any, List, Optional, Union
from opcenter_mvp.llm import call_llm
from opcenter_mvp.agents.nodes._safe_format import safe_format
from opcenter_mvp.agents.state import (
    AgentState, ExecutionPlan, SubTask, Intent, TaskStatus,
    increment_model_calls, add_stage
)

# Union is already imported above


PLANNER_PROMPT = """
You are a task planner for an Opcenter Assistant. Break down the user's complex question into a structured execution plan.

User Question: {question}

Entities identified: {entities}

Available specialists:
- investigation: CDO/CLF structure, code, behavior, execution flow, field references
- statistics: Counts, numbers, approved queries only
- rag: Historical tickets, past solutions, documentation

Create a task plan with DEPENDENCIES. Each task should be atomic and assigned to one specialist.

Respond with JSON:
{
  "tasks": [
    {
      "id": "task_1",
      "intent": "investigation",
      "description": "Find the Container CDO and its containment-related fields",
      "inputs": {},
      "expected_output": "Container CDO fields and containment CLFs",
      "depends_on": [],
      "allowed_tools": ["get_cdo", "get_cdo_fields", "search_cdos"]
    },
    {
      "id": "task_2",
      "intent": "investigation",
      "description": "Trace the CLF execution flow for containment failure",
      "inputs": {"from_task": "task_1"},
      "expected_output": "CLF execution path and failure conditions",
      "depends_on": ["task_1"],
      "allowed_tools": ["get_clf", "get_clf_execution_flow", "find_clf_triggers"]
    },
    {
      "id": "task_3",
      "intent": "statistics",
      "description": "Count affected containers this week",
      "inputs": {"from_task": "task_2"},
      "expected_output": "Number of containers on hold",
      "depends_on": ["task_2"],
      "allowed_tools": ["run_stats_query"]
    },
    {
      "id": "task_4",
      "intent": "rag",
      "description": "Search for similar containment failure tickets",
      "inputs": {},
      "expected_output": "Similar past issues and resolutions",
      "depends_on": [],
      "allowed_tools": ["global_search", "search_clfs"]
    }
  ]
}

RULES:
- Max 6 tasks
- Each task assigned to ONE specialist (investigation, statistics, rag)
- Use depends_on for sequential dependencies
- Independent tasks (empty depends_on) run in parallel
- allowed_tools should match the specialist's capabilities
- Task descriptions should be specific and actionable
- If entities are known, use them in task descriptions
"""


DYNAMIC_PLANNER_PROMPT = """
You are a Dynamic Investigation Planner for Opcenter troubleshooting.
Based on the current investigation state, generate additional targeted investigation tasks.

Current Symptom: {symptom_description}
Operation: {operation}
Error: {error_message}

Runbook Match: {runbook_summary}

Hypotheses Being Tested:
{hypotheses_summary}

Evidence Gathered So Far:
{evidence_summary}

Evidence Gaps Identified:
{evidence_gaps}

Available Specialists:
- investigation: CDO/CLF structure, code, behavior, execution flow, field references, Opcenter API info
- statistics: Approved query catalog (run_stats_query)

Generate 1-3 NEW investigation tasks to address the evidence gaps and test hypotheses.
Each task should be specific, actionable, and assigned to ONE specialist.

Respond with JSON:
{
  "tasks": [
    {
      "id": "dyn_task_1",
      "intent": "investigation",
      "description": "Get TI_RackIn_ValidateRack CLF code to understand E005 error condition",
      "inputs": {"hypothesis_id": "h1"},
      "expected_output": "Validation logic for rack selection",
      "depends_on": [],
      "allowed_tools": ["get_clf", "get_cdo_method"]
    },
    {
      "id": "dyn_task_2",
      "intent": "statistics",
      "description": "Count containers with carrier attachment issues in last 7 days",
      "inputs": {"hypothesis_id": "h2"},
      "expected_output": "Number of similar incidents",
      "depends_on": [],
      "allowed_tools": ["run_stats_query"]
    }
  ],
  "reasoning": "Why these tasks address the evidence gaps"
}

RULES:
- Max 3 new tasks per planning cycle
- Focus on evidence gaps that are AVAILABLE or COMPOSABLE (not MISSING)
- Tasks should be atomic and testable
- Include hypothesis_id in inputs when testing specific hypotheses
- Prefer investigation over statistics unless counting is explicitly needed
"""


def planner_node(state: AgentState) -> Dict[str, Any]:
    """
    Create execution plan for complex questions.
    Returns only delta updates for proper state merging.
    """
    question = state["user_question"]
    entities = state.get("entities", {})

    # Format entities for prompt
    entity_str = ""
    for entity_type, refs in entities.items():
        if refs:
            names = [r.name if hasattr(r, 'name') else str(r) for r in refs]
            entity_str += f"\n{entity_type}: {', '.join(names)}"

    if not entity_str:
        entity_str = "None identified"

    # Call LLM for planning
    result = call_llm(
        messages=[
            {"role": "system", "content": PLANNER_PROMPT},
            {"role": "user", "content": f"Question: {question}\nEntities:{entity_str}"}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1000,
    )

    # Parse response
    try:
        plan_data = json.loads(result.content)
        tasks_data = plan_data.get("tasks", [])
    except json.JSONDecodeError:
        # Fallback: single investigation task
        tasks_data = [{
            "id": "task_1",
            "intent": "investigation",
            "description": question,
            "inputs": {},
            "expected_output": "Investigation findings",
            "depends_on": [],
            "allowed_tools": []
        }]

    # Convert to SubTask objects
    tasks = []
    for task_data in tasks_data:
        try:
            intent = Intent(task_data.get("intent", "investigation"))
        except ValueError:
            intent = Intent.INVESTIGATION

        task = SubTask(
            id=task_data.get("id", f"task_{len(tasks)+1}"),
            intent=intent,
            description=task_data.get("description", ""),
            inputs=task_data.get("inputs", {}),
            expected_output=task_data.get("expected_output", ""),
            depends_on=task_data.get("depends_on", []),
            allowed_tools=task_data.get("allowed_tools", []),
            status=TaskStatus.PENDING,
        )
        tasks.append(task)

    # Create execution plan
    plan = ExecutionPlan(
        tasks=tasks,
        original_question=question
    )

    # Return only delta updates
    return {
        "execution_plan": plan,
        "model_calls": 1,
        "stages_executed": ["planner"],
    }


def dynamic_planner_node(state: AgentState) -> Dict[str, Any]:
    """
    Dynamic replanning during troubleshooting: generates additional investigation tasks
    based on evidence gaps and hypotheses that need testing.
    """
    question = state["user_question"]
    entities = state.get("entities", {})
    symptom_intake = state.get("symptom_intake")
    result = state.get("troubleshooting_result")
    evidence = state.get("evidence", [])

    if not symptom_intake or not result:
        return {"errors": ["Missing troubleshooting state for dynamic planning"], "stages_executed": ["dynamic_planner_error"]}

    # Format entities
    entity_str = ""
    for entity_type, refs in entities.items():
        if refs:
            names = [r.name if hasattr(r, 'name') else str(r) for r in refs]
            entity_str += f"\n{entity_type}: {', '.join(names)}"

    # Format runbook summary
    runbook_summary = "No runbook match"
    if result.runbook_match:
        rm = result.runbook_match
        runbook_summary = f"{rm.title} (ID: {rm.runbook_id})\nSymptom Match: {rm.symptom_match}\nFix Steps: {'; '.join(rm.fix_steps)}\nApplicability Verified: {rm.applicability_verified}"

    # Format hypotheses
    hypotheses_summary = "No hypotheses"
    if result.hypotheses:
        lines = []
        for h in result.hypotheses:
            lines.append(f"- [{h.id}] {h.description} (confidence: {h.confidence})")
            if h.supporting_evidence:
                lines.append(f"  Supporting: {'; '.join(h.supporting_evidence)}")
            if h.additional_checks_needed:
                lines.append(f"  Checks needed: {'; '.join(h.additional_checks_needed)}")
        hypotheses_summary = "\n".join(lines)

    # Format evidence
    evidence_summary = "No evidence gathered"
    if evidence:
        lines = []
        for i, ev in enumerate(evidence, 1):
            finding = ev.get("finding", {})
            if isinstance(finding, dict):
                summary = finding.get("summary", str(finding)[:200])
                lines.append(f"{i}. {summary}")
            else:
                lines.append(f"{i}. {str(finding)[:200]}")
        evidence_summary = "\n".join(lines)

    # Format evidence gaps
    evidence_gaps = result.evidence_gaps or []
    gaps_str = "\n".join(f"- {g}" for g in evidence_gaps) if evidence_gaps else "None identified"

    # Call LLM for dynamic planning
    prompt = safe_format(DYNAMIC_PLANNER_PROMPT,
        symptom_description=symptom_intake.symptom_description,
        operation=symptom_intake.operation or "unknown",
        error_message=symptom_intake.error_message or "none",
        runbook_summary=runbook_summary,
        hypotheses_summary=hypotheses_summary,
        evidence_summary=evidence_summary,
        evidence_gaps=gaps_str
    )

    llm_result = call_llm(
        messages=[
            {"role": "system", "content": DYNAMIC_PLANNER_PROMPT},
            {"role": "user", "content": prompt}
        ],
        response_format={"type": "json_object"},
        temperature=0.0,
        reasoning="off",
        max_tokens=1500,
    )

    # Parse response
    try:
        plan_data = json.loads(llm_result.content)
        tasks_data = plan_data.get("tasks", [])
        reasoning = plan_data.get("reasoning", "")
    except json.JSONDecodeError:
        tasks_data = []
        reasoning = "Failed to parse dynamic planning response"

    # Add dynamic tasks to existing execution plan
    plan = state.get("execution_plan")
    if not plan:
        plan = ExecutionPlan(tasks=[], original_question=question)

    for task_data in tasks_data[:3]:  # Max 3 dynamic tasks
        try:
            intent = Intent(task_data.get("intent", "investigation"))
        except ValueError:
            intent = Intent.INVESTIGATION

        task = SubTask(
            id=task_data.get("id", f"dyn_task_{len(plan.tasks)+1}"),
            intent=intent,
            description=task_data.get("description", ""),
            inputs=task_data.get("inputs", {}),
            expected_output=task_data.get("expected_output", ""),
            depends_on=task_data.get("depends_on", []),
            allowed_tools=task_data.get("allowed_tools", []),
            status=TaskStatus.PENDING,
        )
        plan.tasks.append(task)

    # Log the dynamic planning
    logging.getLogger(__name__).info(f"Dynamic planning added {len(tasks_data)} tasks: {reasoning}")

    return {
        "execution_plan": plan,
        "model_calls": 1,
        "stages_executed": ["dynamic_planner"],
    }


def route_from_planner(state: AgentState) -> Union[str, List[str]]:
    """
    Conditional edge: determine which tasks are ready to execute.
    Returns a single node name or a list of node names for parallel execution.

    For the initial run, returns all tasks that have no dependencies.
    For subsequent runs (after tasks complete), returns newly-ready tasks.
    """
    plan = state.get("execution_plan")
    if not plan:
        return ["investigation"]  # Fallback

    # Find tasks with no dependencies or all dependencies completed
    completed_task_ids = {t.id for t in plan.tasks if t.status == TaskStatus.COMPLETED}

    ready_tasks = []
    for task in plan.tasks:
        if task.status == TaskStatus.PENDING:
            deps_met = all(dep in completed_task_ids for dep in task.depends_on)
            if deps_met:
                ready_tasks.append(task)

    if not ready_tasks:
        # All tasks done or blocked - go to synthesis
        return "synthesis"

    # Mark ready tasks as RUNNING
    for task in ready_tasks:
        task.status = TaskStatus.RUNNING

    # Map tasks to specialist nodes
    specialist_nodes = []
    for task in ready_tasks:
        if task.intent == Intent.INVESTIGATION:
            specialist_nodes.append("investigation")
        elif task.intent == Intent.STATISTICS:
            specialist_nodes.append("statistics")
        elif task.intent == Intent.RAG:
            specialist_nodes.append("rag")

    return specialist_nodes if specialist_nodes else ["synthesis"]


def update_task_results(state: AgentState, specialist: str, result: Dict[str, Any]) -> Dict[str, Any]:
    """
    Update task status after specialist completes.
    Returns only delta updates.
    """
    plan = state.get("execution_plan")
    if not plan:
        return {}

    # Find the task that was just completed
    for task in plan.tasks:
        if task.status == TaskStatus.RUNNING and task.intent.value == specialist:
            # Mark as completed
            task.status = TaskStatus.COMPLETED
            task.result = result
            break

    # Return delta update
    return {
        "execution_plan": plan,
    }
