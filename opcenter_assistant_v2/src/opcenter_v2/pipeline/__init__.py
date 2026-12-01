"""
Pipeline Module for Opcenter Assistant V2.
Main orchestration of the 6-stage pipeline.
"""
import logging
import uuid
from typing import Any, Dict, List, Optional

from opcenter_v2.config import load_settings
from opcenter_v2.domain.models import (
    ClassificationResult,
    ExecutionStrategyResult,
    ExecutionStrategy,
    EntityResolutionResult,
    EvidenceBundle,
    VerifiedEvidence,
    FinalAnswer,
    ConversationContext,
    ExecutionTrace,
    IntentType,
)
from opcenter_v2.pipeline.classify import get_classifier, Classifier
from opcenter_v2.pipeline.entity_resolver import get_entity_resolver, EntityResolver
from opcenter_v2.pipeline.strategy_resolver import get_strategy_resolver, StrategyResolver
from opcenter_v2.pipeline.plan import get_plan_resolver, PlanResolver
from opcenter_v2.pipeline.execute import get_executor, DAGExecutor
from opcenter_v2.pipeline.validate import get_validator, EvidenceValidator
from opcenter_v2.pipeline.synthesize import get_synthesizer, AnswerSynthesizer
from opcenter_v2.pipeline.observe import get_telemetry, TelemetryCollector, traced

logger = logging.getLogger(__name__)


class OpcenterPipeline:
    """
    Main pipeline orchestrator for Opcenter Assistant V2.
    Executes the 6-stage pipeline:
    1. Classify & Extract
    2. Strategy Resolution
    3. Plan Resolution
    4. Execute
    5. Validate
    6. Synthesize
    7. Observe (always on)
    """

    def __init__(self):
        self.settings = load_settings()
        self.telemetry = get_telemetry()
        self.classifier = get_classifier()
        self.entity_resolver = get_entity_resolver()
        self.strategy_resolver = get_strategy_resolver()
        self.plan_resolver = get_plan_resolver()
        self.executor = get_executor()
        self.validator = get_validator()
        self.synthesizer = get_synthesizer()

        # Conversation context
        self.conversation_context = ConversationContext()

    async def process(
        self,
        query: str,
        context: Optional[ConversationContext] = None
    ) -> FinalAnswer:
        """
        Process a user query through the full pipeline.
        """
        trace_id = str(uuid.uuid4())[:8]
        logger.info(f"[{trace_id}] Processing query: {query[:100]}...")

        # Use provided context or internal
        ctx = context or self.conversation_context

        with self.telemetry.trace("pipeline.full", trace_id=trace_id) as span:
            span.tags["query"] = query[:200]

            try:
                # Stage 1: Classify & Extract
                with self.telemetry.trace("pipeline.classify", trace_id=trace_id):
                    classification = await self.classifier.classify(query, ctx)
                    logger.debug(f"[{trace_id}] Classification: {classification.intent.value} (conf={classification.confidence:.2f})")

                # Stage 1.5: Entity Resolution
                with self.telemetry.trace("pipeline.entity_resolution", trace_id=trace_id):
                    entity_resolution = self.entity_resolver.resolve(classification.entities, ctx)
                    logger.debug(f"[{trace_id}] Entities resolved: {len(entity_resolution.resolved)} resolved, {len(entity_resolution.ambiguous)} ambiguous")

                    # Handle ambiguity
                    if entity_resolution.has_ambiguity:
                        # For now, log and continue with resolved ones
                        for amb in entity_resolution.ambiguous:
                            logger.warning(f"[{trace_id}] Ambiguous entity: {amb.original} -> candidates: {[c.name for c in amb.candidates]}")

                # Stage 2: Strategy Resolution
                with self.telemetry.trace("pipeline.strategy", trace_id=trace_id):
                    strategy = self.strategy_resolver.resolve(classification)
                    logger.debug(f"[{trace_id}] Strategy: {strategy.strategy.value}")

                # Stage 3: Plan Resolution
                with self.telemetry.trace("pipeline.plan", trace_id=trace_id):
                    dag = await self.plan_resolver.resolve(
                        classification,
                        strategy,
                        entity_resolution,
                        ctx
                    )
                    logger.debug(f"[{trace_id}] DAG built: {len(dag.nodes)} nodes")

                # Stage 4: Execute
                with self.telemetry.trace("pipeline.execute", trace_id=trace_id):
                    # Determine budget based on depth
                    budget_name = self._get_budget_name(classification.investigation_depth)
                    evidence_bundle = await self.executor.execute(dag, budget_name, ctx)
                    logger.debug(f"[{trace_id}] Execution complete: {len(evidence_bundle.results)} evidence records")

                # Stage 5: Validate
                with self.telemetry.trace("pipeline.validate", trace_id=trace_id):
                    verified = self.validator.validate(
                        evidence_bundle,
                        classification.intent,
                        evidence_bundle.required_information
                    )
                    logger.debug(f"[{trace_id}] Validation: passed={verified.validation.passed}, confidence={verified.validation.confidence:.2f}")

                # Stage 6: Synthesize
                with self.telemetry.trace("pipeline.synthesize", trace_id=trace_id):
                    answer = await self.synthesizer.synthesize(
                        verified,
                        classification.intent,
                        query,
                        ctx
                    )
                    logger.debug(f"[{trace_id}] Synthesis complete: confidence={answer.confidence:.2f}")

                # Update conversation context
                self._update_context(ctx, classification, entity_resolution, answer)

                # Record metrics
                self.telemetry.record_llm_call("classifier", True, 0)
                self.telemetry.record_llm_call("synthesizer", True, 0)

                logger.info(f"[{trace_id}] Pipeline complete: confidence={answer.confidence:.2f}")

                return answer

            except Exception as e:
                logger.error(f"[{trace_id}] Pipeline failed: {e}")
                self.telemetry._metrics["requests_failed"] += 1
                raise

    def _get_budget_name(self, depth: str) -> str:
        """Map investigation depth to budget name."""
        mapping = {
            "shallow": "simple_query",
            "standard": "standard_query",
            "deep": "deep_query",
        }
        return mapping.get(depth, "standard_query")

    def _update_context(
        self,
        ctx: ConversationContext,
        classification: ClassificationResult,
        entity_resolution: EntityResolutionResult,
        answer: FinalAnswer
    ):
        """Update conversation context for follow-up questions."""
        # Add resolved entities
        ctx.entity_refs.extend(entity_resolution.resolved)
        # Keep only last 10
        ctx.entity_refs = ctx.entity_refs[-10:]

        ctx.last_intent = classification.intent
        ctx.turn_count += 1

        # Add key findings
        if answer.metadata.get("evidence_count", 0) > 0:
            ctx.key_findings.append(f"Turn {ctx.turn_count}: {classification.intent.value} - {answer.metadata['evidence_count']} evidence records")
        ctx.key_findings = ctx.key_findings[-5:]

    def get_trace(self, trace_id: str) -> Dict[str, Any]:
        """Get execution trace for a request."""
        return self.telemetry.export_trace(trace_id)

    def get_metrics(self) -> Dict[str, Any]:
        """Get current metrics."""
        return self.telemetry.get_metrics()

    def reset_metrics(self):
        """Reset metrics."""
        self.telemetry.reset()


# Global pipeline instance
_pipeline: Optional[OpcenterPipeline] = None


def get_pipeline() -> OpcenterPipeline:
    """Get global pipeline instance."""
    global _pipeline
    if _pipeline is None:
        _pipeline = OpcenterPipeline()
    return _pipeline


async def process_query(query: str, context: Optional[ConversationContext] = None) -> FinalAnswer:
    """Convenience function to process a query."""
    pipeline = get_pipeline()
    return await pipeline.process(query, context)