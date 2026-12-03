
import operator
from typing import TypedDict, List, Dict, Any, Optional, Annotated
from datetime import datetime
from pydantic import BaseModel, Field
from enum import Enum


class Intent(str, Enum):
    INVESTIGATION = "investigation"
    STATISTICS = "statistics"
    TROUBLESHOOTING = "troubleshooting"
    MIXED = "mixed"


class NodeStatus(str, Enum):
    OK = "ok"
    NO_EVIDENCE = "no_evidence"
    TRUNCATED = "truncated"
    TOOL_ERROR = "tool_error"
    OUT_OF_SCOPE = "out_of_scope"


class EntityReference(BaseModel):
    """A referenced entity (CDO, CLF, field, function, table)."""
    type: str
    name: str
    resolved: bool = False
    resolved_id: Optional[str] = None
    candidates: list[str] = Field(default_factory=list)


class EvidenceItem(BaseModel):
    """One recorded tool call result in the shared ledger."""
    id: str  # E1, E2, E3...
    tool: str
    args: dict[str, Any]
    result: Any
    status: NodeStatus
    timestamp: str


class Finding(BaseModel):
    """A specialist finding that cites evidence IDs."""
    claim: str
    evidence_ids: list[str] = Field(default_factory=list)


class SpecialistResult(BaseModel):
    """Result from a specialist agent."""
    specialist: str
    status: NodeStatus = NodeStatus.OK
    findings: list[Finding] = Field(default_factory=list)
    tool_calls: list[EvidenceItem] = Field(default_factory=list)
    errors: list[str] = Field(default_factory=list)


class TaskStatus(str, Enum):
    PENDING = "pending"
    RUNNING = "running"
    COMPLETED = "completed"
    FAILED = "failed"


class SubTask(BaseModel):
    """One atomic task in an execution plan."""
    id: str
    intent: Intent
    description: str
    inputs: dict[str, Any] = Field(default_factory=dict)
    expected_output: str = ""
    depends_on: list[str] = Field(default_factory=list)
    allowed_tools: list[str] = Field(default_factory=list)
    status: TaskStatus = TaskStatus.PENDING
    result: Optional[dict[str, Any]] = None


class ExecutionPlan(BaseModel):
    """A task execution plan with dependencies."""
    tasks: list[SubTask] = Field(default_factory=list)
    original_question: str = ""


class ToolCallRecord(BaseModel):
    """Record of a tool call for the ledger."""
    step: int
    tool: str
    args: dict[str, Any]
    result: dict[str, Any]
    ok: bool
    specialist: str
    timestamp: str = Field(default_factory=lambda: datetime.now().isoformat())


class Hypothesis(BaseModel):
    """A candidate root cause hypothesis."""
    id: str
    description: str
    supporting_evidence: list[str] = Field(default_factory=list)
    contradicting_evidence: list[str] = Field(default_factory=list)
    confidence: str = "insufficient_evidence"
    conclusion: Optional[str] = None
    additional_checks_needed: list[str] = Field(default_factory=list)


class RunbookMatch(BaseModel):
    runbook_id: str
    title: str
    symptom_match: str
    transaction_type: Optional[str] = None
    affected_entities: list[str] = Field(default_factory=list)
    prerequisites: list[str] = Field(default_factory=list)
    fix_steps: list[str] = Field(default_factory=list)
    verification_steps: list[str] = Field(default_factory=list)
    applicability_verified: bool = False
    applicability_notes: str = ""


class SymptomIntake(BaseModel):
    operation: Optional[str] = None
    error_message: Optional[str] = None
    affected_entities: list[str] = Field(default_factory=list)
    time_of_occurrence: Optional[str] = None
    recent_changes: Optional[str] = None
    symptom_description: str = ""
    missing_identifiers: list[str] = Field(default_factory=list)


class TroubleshootingResult(BaseModel):
    symptom_intake: Optional[SymptomIntake] = None
    runbook_match: Optional[RunbookMatch] = None
    hypotheses: list[Hypothesis] = Field(default_factory=list)
    root_cause: Optional[str] = None
    remediation: Optional[str] = None
    verification_steps: list[str] = Field(default_factory=list)
    confidence: str = "insufficient_evidence"
    evidence_gaps: list[str] = Field(default_factory=list)


# ============================================================================
# LangGraph State
# ============================================================================

class AgentState(TypedDict):
    request_id: str
    thread_id: str
    user_question: str

    # Router output
    intent: Optional[Intent]
    sources_needed: list[str]      # codebase|metadata_db|live_data|knowledge|none
    complexity: str                # simple|multi
    specialists: list[str]
    parallel: bool

    # Specialist results
    investigation_result: Optional[SpecialistResult]
    statistics_result: Optional[SpecialistResult]
    rag_result: Optional[SpecialistResult]
    troubleshooting_result: Optional[TroubleshootingResult]

    # Shared evidence ledger (all tool calls across specialists)
    # Annotated with operator.add so parallel specialists can each append their items
    evidence_ledger: Annotated[list[EvidenceItem], operator.add]

    # Tool ledger for /trace compatibility (ToolCallRecord items)
    tool_ledger: Annotated[list[ToolCallRecord], operator.add]

    # Query execution
    generated_sql: Annotated[Optional[str], _last_value]
    query_execution_result: Optional[dict[str, Any]]
    query_execution_success: bool
    query_execution_skipped: Annotated[bool, _last_value]

    # Validation & quality
    validation_errors: list[str]
    validation_warnings: list[str]
    # confidence_score: qualitative string or float; last non-default value wins
    confidence_score: Annotated[Any, _merge_confidence]

    # Final answer
    answer: str
    answer_structured: dict[str, Any]

    # Telemetry
    # Annotated so sequential nodes can each increment/merge without conflict
    model_calls: Annotated[int, operator.add]
    tool_calls: Annotated[int, operator.add]
    stages_executed: Annotated[list[str], operator.add]
    # Annotated so each node can add its own timing entry
    stage_timings: Annotated[dict[str, float], operator.or_]
    errors: Annotated[list[str], operator.add]
    started_at: str
    completed_at: Optional[str]

    # Router / planner extensions
    entities: dict[str, list[EntityReference]]
    needs_breakdown: bool
    sub_questions: list[str]
    specialist_assignments: dict[str, list[str]]
    specialists_completed: list[str]
    symptom_intake: Optional[SymptomIntake]
    # Annotated so router and query_writer can each set it without conflict
    needs_live_query: Annotated[bool, _last_value]
    target_entities: dict[str, list[str]]
    execution_plan: Optional[ExecutionPlan]
    query_execution_max_iterations: int
    query_execution_iterations: int
    query_last_sql: Optional[str]
    query_last_error: Optional[str]
    query_execution_stop_reason: Optional[str]
    query_execution_all_done: bool
    query_execution_needs_retry: bool
    query_execution_skipped: Annotated[bool, _last_value]
    troubleshooting_iterations: int
    troubleshooting_all_tested: bool
    troubleshooting_max_iterations: int


def create_initial_state(
    user_question: str,
    request_id: str,
    thread_id: str,
) -> AgentState:
    now = datetime.now().isoformat()
    return AgentState(
        request_id=request_id,
        thread_id=thread_id,
        user_question=user_question,
        intent=None,
        sources_needed=[],
        complexity="simple",
        specialists=[],
        parallel=False,
        investigation_result=None,
        statistics_result=None,
        rag_result=None,
        troubleshooting_result=None,
        evidence_ledger=[],
        tool_ledger=[],
        generated_sql=None,
        query_execution_result=None,
        query_execution_success=False,
        validation_errors=[],
        validation_warnings=[],
        confidence_score=0.0,
        answer="",
        answer_structured={},
        model_calls=0,
        tool_calls=0,
        stages_executed=[],
        stage_timings={},
        errors=[],
        started_at=now,
        completed_at=None,
        # Router / planner extensions
        entities={},
        needs_breakdown=False,
        sub_questions=[],
        specialist_assignments={},
        specialists_completed=[],
        symptom_intake=None,
        needs_live_query=False,
        target_entities={},
        execution_plan=None,
        query_execution_max_iterations=3,
        query_execution_iterations=0,
        query_last_sql=None,
        query_last_error=None,
        query_execution_stop_reason=None,
        query_execution_all_done=False,
        query_execution_needs_retry=False,
        query_execution_skipped=False,
        troubleshooting_iterations=0,
        troubleshooting_all_tested=False,
        troubleshooting_max_iterations=5,
    )


def increment_model_calls(state: AgentState, count: int = 1) -> int:
    """Increment model call counter and return new total."""
    state["model_calls"] = state.get("model_calls", 0) + count
    return state["model_calls"]


def merge_dicts(*dicts: dict) -> dict:
    """Merge multiple dicts into one (for backward compatibility)."""
    result: dict = {}
    for d in dicts:
        if d:
            result.update(d)
    return result


def merge_lists(*lists: list) -> list:
    """Merge multiple lists into one (for backward compatibility)."""
    result: list = []
    for l in lists:
        if l:
            result.extend(l)
    return result


def _merge_confidence(existing: Any, new: Any) -> Any:
    """Reducer for confidence_score: prefer a non-empty qualitative string over 0.0."""
    if new is None or new == 0.0 or new == "":
        return existing
    if existing is None or existing == 0.0 or existing == "":
        return new
    return new  # last value wins for non-defaults


def _last_value(existing: Any, new: Any) -> Any:
    """Reducer: last non-None value wins."""
    if new is not None:
        return new
    return existing


def make_evidence_item(
    state: AgentState,
    tool: str,
    args: dict[str, Any],
    result: dict[str, Any],
    status: NodeStatus = NodeStatus.OK,
) -> EvidenceItem:
    """Create an EvidenceItem with the next ID. Does NOT mutate state."""
    eid = f"E{len(state.get('evidence_ledger', [])) + 1}"
    return EvidenceItem(
        id=eid,
        tool=tool,
        args=args,
        result=result,
        status=status,
        timestamp=datetime.now().isoformat(),
    )


def add_evidence(
    state: AgentState,
    tool: str,
    args: dict[str, Any],
    result: dict[str, Any],
    status: NodeStatus = NodeStatus.OK,
) -> str:
    """Record a tool call result in the shared ledger (mutates state in-place). Returns the evidence ID."""
    item = make_evidence_item(state, tool, args, result, status)
    state["evidence_ledger"] = state.get("evidence_ledger", []) + [item]
    state["tool_calls"] = state.get("tool_calls", 0) + 1
    return item.id


def evidence_delta(
    state: AgentState,
    tool: str,
    args: dict[str, Any],
    result: dict[str, Any],
    status: NodeStatus = NodeStatus.OK,
) -> EvidenceItem:
    """Create an EvidenceItem for parallel-safe return (LangGraph concatenates via Annotated)."""
    return make_evidence_item(state, tool, args, result, status)


def add_stage(state: AgentState, stage_name: str, duration_s: float) -> Dict[str, Any]:
    """Return a stage delta for the node's return dict (LangGraph concatenates via Annotated)."""
    return {
        "stages_executed": [stage_name],
        "stage_timings": {stage_name: duration_s},
    }
