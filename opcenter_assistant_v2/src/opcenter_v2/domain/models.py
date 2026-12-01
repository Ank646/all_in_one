"""
Domain models for Opcenter Assistant V2.
Core entity definitions used throughout the pipeline.
"""
from typing import Any, Dict, List, Optional, Literal, Union
from pydantic import BaseModel, Field
from enum import Enum
from datetime import datetime
from dataclasses import dataclass, field


class EntityType(str, Enum):
    CDO = "CDO"
    CLF = "CLF"
    FUNCTION = "FUNCTION"
    TABLE = "TABLE"
    QUERY = "QUERY"
    API = "API"
    FIELD = "FIELD"
    EVENT = "EVENT"
    ENUM = "ENUM"


class IntentType(str, Enum):
    # CDO
    CDO_DEFINITION = "cdo_definition"
    CDO_FIELDS = "cdo_fields"
    CDO_INHERITANCE = "cdo_inheritance"
    CDO_RELATIONSHIPS = "cdo_relationships"
    CDO_DB_MAPPING = "cdo_db_mapping"
    # CLF
    CLF_DEFINITION = "clf_definition"
    CLF_EXECUTION_FLOW = "clf_execution_flow"
    EVENT_EXECUTION = "event_execution"
    # Functions
    FUNCTION_DISCOVERY = "function_discovery"
    FUNCTION_PARAMETERS = "function_parameters"
    # Database
    DATABASE_SCHEMA = "database_schema"
    SQL_INVESTIGATION = "sql_investigation"
    LIVE_DATA_QUERY = "live_data_query"
    # API
    API_DISCOVERY = "api_discovery"
    API_REQUEST_BUILD = "api_request_build"
    # Modeling
    MODELING_GET = "modeling_get"
    MODELING_LIST = "modeling_list"
    MODELING_CREATE = "modeling_create"
    MODELING_UPDATE = "modeling_update"
    MODELING_DELETE = "modeling_delete"
    MODELING_EVENT = "modeling_event"
    # Global
    GLOBAL_SEARCH = "global_search"
    CROSS_DOMAIN = "cross_domain"
    TROUBLESHOOTING = "troubleshooting"
    IMPACT_ANALYSIS = "impact_analysis"
    VALIDATION = "validation"
    # Metadata statistics
    METADATA_STATISTICS = "metadata_statistics"


class InvestigationDepth(str, Enum):
    SHALLOW = "shallow"
    STANDARD = "standard"
    DEEP = "deep"


class ExecutionStrategy(str, Enum):
    DIRECT_TEMPLATE = "direct_template"      # Simple: bind params → execute
    TEMPLATE_PLAN = "template_plan"           # Standard: full plan resolver
    COMPOSED_PLAN = "composed_plan"           # Complex: compose multiple templates
    FALLBACK_PLANNER = "fallback_planner"     # Novel: LLM generates JSON plan


class ToolSideEffect(str, Enum):
    READ = "read"
    WRITE = "write"
    EXECUTE = "execute"


class EvidenceSupportLevel(str, Enum):
    DIRECT = "direct"           # Evidence directly states the claim
    INDIRECT = "indirect"       # Evidence implies the claim
    INFERRED = "inferred"       # Claim inferred from multiple evidence
    UNSUPPORTED = "unsupported" # No evidence found


class ResolvedEntity(BaseModel):
    """A successfully resolved entity with exact Opcenter name."""
    type: EntityType
    name: str  # Exact Opcenter name
    confidence: float = Field(ge=0.0, le=1.0)
    matched_via: str  # "exact", "normalized", "alias", "fuzzy"


class AmbiguousEntity(BaseModel):
    """An entity reference with multiple candidates."""
    original: str
    entity_type: EntityType
    candidates: List[ResolvedEntity]
    context_hint: Optional[str] = None


class UnresolvedEntity(BaseModel):
    """An entity reference that couldn't be matched."""
    original: str
    entity_type: EntityType
    reason: str


class EntityResolutionResult(BaseModel):
    """Result of entity resolution."""
    resolved: List[ResolvedEntity] = []
    ambiguous: List[AmbiguousEntity] = []
    unresolved: List[UnresolvedEntity] = []

    @property
    def has_ambiguity(self) -> bool:
        return len(self.ambiguous) > 0

    @property
    def all_resolved(self) -> bool:
        return len(self.ambiguous) == 0 and len(self.unresolved) == 0


class RawEntity(BaseModel):
    """Entity as extracted from user query (before resolution)."""
    type: EntityType
    name: str
    confidence: float = 1.0


class ClassificationResult(BaseModel):
    """Result of query classification (Stage 1)."""
    intent: IntentType
    confidence: float = Field(ge=0.0, le=1.0)
    entities: List[RawEntity] = []
    constraints: Dict[str, Any] = Field(default_factory=dict)
    requires_live_data: bool = False
    requires_write: bool = False
    investigation_depth: InvestigationDepth = InvestigationDepth.STANDARD
    suggested_workflow: Optional[str] = None
    fallback_plan: Optional[List[str]] = None
    reasoning: str = ""


class ExecutionStrategyResult(BaseModel):
    """Result of strategy resolution (Stage 1.5)."""
    strategy: ExecutionStrategy
    workflow_template: Optional[str] = None
    composed_templates: List[str] = []
    reasoning: str = ""


class RequiredInformation(BaseModel):
    """Information required to answer the question."""
    id: str
    description: str
    entity_refs: List[ResolvedEntity] = []
    candidate_tools: List[str] = []
    satisfied: bool = False
    evidence_records: List[str] = []  # EvidenceRecord IDs


class ExtractedClaim(BaseModel):
    """Atomic fact extracted from tool output."""
    id: str
    claim_text: str
    source_tool: str
    source_node: str
    supports: List[str] = []  # RequiredInformation IDs
    confidence: float = Field(ge=0.0, le=1.0)
    source_location: Optional[str] = None  # e.g., "CLF code line 42"


class EvidenceRecord(BaseModel):
    """Normalized tool result with extracted claims."""
    id: str
    node_id: str
    tool: str
    params: Dict[str, Any]
    raw_result: Dict[str, Any]
    extracted_claims: List[ExtractedClaim] = []
    relevance_score: float = Field(ge=0.0, le=1.0, default=1.0)
    freshness_ts: datetime = Field(default_factory=datetime.now)
    execution_status: str = "success"  # success, failed, timeout
    error: Optional[str] = None


class FinalClaim(BaseModel):
    """A claim in the final answer with full traceability."""
    claim_text: str
    evidence_chain: List[str] = []  # EvidenceRecord IDs
    support_level: EvidenceSupportLevel = EvidenceSupportLevel.UNSUPPORTED
    uncertainty: Optional[str] = None
    required_info_ids: List[str] = []  # Which RequiredInformation this satisfies


class VerificationGap(BaseModel):
    """A gap found during validation."""
    gap_type: str  # missing_evidence, conflicting_results, entity_mismatch, stale_cache, partial_execution, claim_unsupported
    description: str
    affected_tools: List[str] = []
    affected_claims: List[str] = []
    suggested_replan: Optional[Dict[str, Any]] = None


class ValidationResult(BaseModel):
    """Result of evidence validation (Stage 4)."""
    passed: bool
    confidence: float = Field(ge=0.0, le=1.0)
    required_evidence_satisfied: bool = False
    cross_references_valid: bool = True
    forbidden_claims_absent: bool = True
    gaps: List[VerificationGap] = []
    re_plan: Optional[Dict[str, Any]] = None


class AnswerContract(BaseModel):
    """Contract defining what constitutes a complete answer for an intent type."""
    intent_types: List[IntentType]
    required_evidence: List[Dict[str, Any]] = []  # [{"tool": "...", "min_count": 1, "key_fields": [...]}]
    forbidden_claims: List[str] = []
    required_sections: List[str] = []
    uncertainty_markers: List[str] = []
    confidence_thresholds: Dict[str, float] = Field(default_factory=lambda: {"high": 0.9, "medium": 0.7, "low": 0.4})


class Citation(BaseModel):
    """Citation linking a claim to evidence."""
    claim: str
    evidence_node: str
    tool: str
    excerpt: str


class FinalAnswer(BaseModel):
    """Final synthesized answer."""
    answer_markdown: str
    citations: List[Citation] = []
    uncertainty_markers: List[str] = []
    confidence: float = Field(ge=0.0, le=1.0)
    metadata: Dict[str, Any] = Field(default_factory=dict)


# DAG Models
class DAGNode(BaseModel):
    """A node in the execution DAG."""
    id: str
    tool: str
    params: Dict[str, Any] = Field(default_factory=dict)
    depends_on: List[str] = Field(default_factory=list)
    parallel_group: Optional[str] = None
    foreach: Optional[str] = None  # Reference to upstream list result
    max_parallel: int = 5
    timeout_ms: int = 30000
    cacheable: bool = True
    validation: Optional[str] = None  # AnswerContract rule to apply
    dry_run: bool = False


class ExecutionDAG(BaseModel):
    """Complete execution DAG."""
    nodes: Dict[str, DAGNode] = Field(default_factory=dict)
    inputs: Dict[str, Any] = Field(default_factory=dict)
    outputs: List[str] = Field(default_factory=list)  # Node IDs to include in EvidenceBundle


class EvidenceBundle(BaseModel):
    """Bundle of all evidence collected during execution."""
    results: Dict[str, EvidenceRecord] = Field(default_factory=dict)
    provenance: Dict[str, List[str]] = Field(default_factory=dict)  # node_id -> upstream node_ids
    metrics: Dict[str, Any] = Field(default_factory=dict)
    required_information: List[RequiredInformation] = Field(default_factory=list)
    inputs: Dict[str, Any] = Field(default_factory=dict)  # DAG inputs for validation


class VerifiedEvidence(BaseModel):
    """Evidence that has passed validation."""
    evidence: EvidenceBundle
    validation: ValidationResult


class ConversationContext(BaseModel):
    """Conversation context for follow-up questions."""
    entity_refs: List[ResolvedEntity] = []  # Last 3 turns
    last_intent: Optional[IntentType] = None
    last_workflow: Optional[str] = None
    key_findings: List[str] = []  # Summarized
    turn_count: int = 0


class ExecutionTrace(BaseModel):
    """Complete trace of a request for observability."""
    trace_id: str
    timestamp: datetime = Field(default_factory=datetime.now)
    user_query: str
    classification: ClassificationResult
    strategy: ExecutionStrategyResult
    dag: ExecutionDAG
    evidence_bundle: EvidenceBundle
    validation: ValidationResult
    final_answer: FinalAnswer
    total_latency_ms: float
    total_mcp_calls: int
    total_llm_calls: int
    budget_utilization: Dict[str, Any]
    user_feedback: Optional[Dict[str, Any]] = None