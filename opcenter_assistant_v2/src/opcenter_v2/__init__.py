"""
Opcenter Assistant V2
Deterministic, evidence-based Opcenter engineering assistant.
"""
__version__ = "0.1.0"

from opcenter_v2.pipeline import (
    get_pipeline,
    OpcenterPipeline,
    process_query,
)

from opcenter_v2.domain.models import (
    ClassificationResult,
    ExecutionStrategyResult,
    EvidenceBundle,
    VerifiedEvidence,
    FinalAnswer,
    ConversationContext,
    ExecutionTrace,
    IntentType,
    InvestigationDepth,
    ExecutionStrategy,
    EntityType,
)

__all__ = [
    "get_pipeline",
    "OpcenterPipeline",
    "process_query",
    "ClassificationResult",
    "ExecutionStrategyResult",
    "EvidenceBundle",
    "VerifiedEvidence",
    "FinalAnswer",
    "ConversationContext",
    "ExecutionTrace",
    "IntentType",
    "InvestigationDepth",
    "ExecutionStrategy",
    "EntityType",
]