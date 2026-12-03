"""
RAG Models: Structured ticket breakdown schema for knowledge base.
"""
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
from datetime import datetime
from enum import Enum


class TicketIntent(str, Enum):
    INVESTIGATION = "investigation"
    STATISTICS = "statistics"
    ERROR_DEBUG = "error_debug"
    PERFORMANCE = "performance"
    CONFIGURATION = "configuration"
    DATA_ISSUE = "data_issue"


class TicketPriority(str, Enum):
    LOW = "low"
    MEDIUM = "medium"
    HIGH = "high"
    CRITICAL = "critical"


class ExtractedEntities(BaseModel):
    """Entities extracted from ticket/query."""
    cdos: List[str] = Field(default_factory=list)
    clfs: List[str] = Field(default_factory=list)
    fields: List[str] = Field(default_factory=list)
    functions: List[str] = Field(default_factory=list)
    tables: List[str] = Field(default_factory=list)
    error_codes: List[str] = Field(default_factory=list)
    events: List[str] = Field(default_factory=list)


class TicketBreakdown(BaseModel):
    """Complete structured breakdown of a ticket for RAG storage."""
    # Identity
    ticket_id: str
    source: str = "manual"  # manual, auto_learned, imported
    created_at: datetime = Field(default_factory=datetime.now)
    updated_at: datetime = Field(default_factory=datetime.now)

    # Original ticket info
    title: str = ""
    description: str = ""
    priority: TicketPriority = TicketPriority.MEDIUM
    status: str = "open"
    assignee: Optional[str] = None
    resolved_at: Optional[datetime] = None

    # Router output (identical to query router)
    primary_intent: TicketIntent = TicketIntent.INVESTIGATION
    entities: ExtractedEntities = Field(default_factory=ExtractedEntities)
    needs_breakdown: bool = False
    sub_questions: List[str] = Field(default_factory=list)

    # Investigation findings
    root_cause: str = ""
    contributing_factors: List[str] = Field(default_factory=list)
    affected_cdos: List[str] = Field(default_factory=list)
    affected_clfs: List[str] = Field(default_factory=list)
    execution_flow_summary: str = ""

    # Solution
    solution_summary: str = ""
    solution_steps: List[str] = Field(default_factory=list)
    clf_changes: List[str] = Field(default_factory=list)
    config_changes: List[str] = Field(default_factory=list)
    validation_notes: str = ""

    # Outcome
    resolution: str = ""  # fixed, workaround, wont_fix, duplicate, pending
    verification_method: str = ""
    related_tickets: List[str] = Field(default_factory=list)

    # Metadata for retrieval
    tags: List[str] = Field(default_factory=list)
    keywords: List[str] = Field(default_factory=list)

    # Learning metadata
    learned_from_query: bool = False
    original_query: str = ""
    query_thread_id: str = ""
    confidence_at_learning: float = 0.0

    def to_search_text(self) -> str:
        """Convert to searchable text for embedding."""
        parts = [
            f"Ticket: {self.ticket_id}",
            f"Title: {self.title}",
            f"Intent: {self.primary_intent.value}",
            f"Description: {self.description}",
            f"CDOs: {', '.join(self.entities.cdos)}",
            f"CLFs: {', '.join(self.entities.clfs)}",
            f"Fields: {', '.join(self.entities.fields)}",
            f"Functions: {', '.join(self.entities.functions)}",
            f"Error Codes: {', '.join(self.entities.error_codes)}",
            f"Events: {', '.join(self.entities.events)}",
            f"Root Cause: {self.root_cause}",
            f"Contributing Factors: {'; '.join(self.contributing_factors)}",
            f"Affected CDOs: {', '.join(self.affected_cdos)}",
            f"Affected CLFs: {', '.join(self.affected_clfs)}",
            f"Execution Flow: {self.execution_flow_summary}",
            f"Solution: {self.solution_summary}",
            f"Steps: {'; '.join(self.solution_steps)}",
            f"CLF Changes: {', '.join(self.clf_changes)}",
            f"Config Changes: {', '.join(self.config_changes)}",
            f"Validation: {self.validation_notes}",
            f"Resolution: {self.resolution}",
            f"Verification: {self.verification_method}",
            f"Tags: {', '.join(self.tags)}",
            f"Keywords: {', '.join(self.keywords)}",
        ]
        return "\n".join([p for p in parts if p.split(": ")[1].strip()])

    def to_metadata(self) -> Dict[str, Any]:
        """Metadata for vector DB filtering."""
        return {
            "ticket_id": self.ticket_id,
            "source": self.source,
            "intent": self.primary_intent.value,
            "priority": self.priority.value,
            "status": self.status,
            "resolution": self.resolution,
            "cdos": self.entities.cdos,
            "clfs": self.entities.clfs,
            "fields": self.entities.fields,
            "error_codes": self.entities.error_codes,
            "created_at": self.created_at.isoformat(),
            "resolved_at": self.resolved_at.isoformat() if self.resolved_at else "",
            "learned_from_query": self.learned_from_query,
            "confidence_at_learning": self.confidence_at_learning,
        }

    def compute_similarity_key(self) -> str:
        """Key for deduplication - based on core problem signature."""
        core = [
            self.primary_intent.value,
            *sorted(self.entities.cdos),
            *sorted(self.entities.clfs),
            *sorted(self.entities.error_codes),
        ]
        return "|".join(core)


class QueryBreakdown(BaseModel):
    """Structured query breakdown (router output) for retrieval."""
    query: str
    intent: TicketIntent
    entities: ExtractedEntities
    needs_breakdown: bool
    sub_questions: List[str]
    thread_id: str
    request_id: str

    def to_retrieval_dict(self) -> Dict[str, Any]:
        """Convert to format expected by retriever."""
        return {
            "search_text": self.query,
            "intent": self.intent.value,
            "entities": {
                "cdos": self.entities.cdos,
                "clfs": self.entities.clfs,
                "fields": self.entities.fields,
                "functions": self.entities.functions,
                "error_codes": self.entities.error_codes,
                "events": self.entities.events,
            }
        }


class RetrievalResult(BaseModel):
    """Result from hybrid retrieval."""
    ticket: TicketBreakdown
    score: float
    match_type: str  # vector, keyword, metadata, hybrid
    matched_fields: List[str] = Field(default_factory=list)
    match_details: Dict[str, Any] = Field(default_factory=dict)