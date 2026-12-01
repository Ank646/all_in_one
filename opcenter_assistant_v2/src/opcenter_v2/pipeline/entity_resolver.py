"""
Entity Resolver for Opcenter Assistant V2.
Dedicated component for resolving entity references to exact Opcenter names.
Priority: exact → normalized → alias → fuzzy → clarification.
"""
import logging
from typing import Any, Dict, List, Optional, Set
from difflib import get_close_matches

from opcenter_v2.config import load_entity_aliases, load_settings
from opcenter_v2.mcp.registry import get_tool_registry, ToolCategory
from opcenter_v2.domain.models import (
    EntityType,
    ResolvedEntity,
    AmbiguousEntity,
    UnresolvedEntity,
    EntityResolutionResult,
    RawEntity,
)

logger = logging.getLogger(__name__)


class EntityResolver:
    """
    Resolves entity references to exact Opcenter names.
    Uses multi-stage priority matching with explicit ambiguity detection.
    """

    def __init__(self):
        self.settings = load_settings()
        self.aliases = load_entity_aliases()
        self.registry = get_tool_registry()
        self._build_indices()

    def _build_indices(self):
        """Build search indices for fast lookup."""
        # Exact name indices per entity type
        self._cdo_names: Set[str] = set()
        self._clf_names: Set[str] = set()
        self._function_names: Set[str] = set()
        self._table_names: Set[str] = set()
        self._query_names: Set[str] = set()
        self._api_names: Set[str] = set()
        self._field_names: Set[str] = set()
        self._event_names: Set[str] = set()

        # Build from tool registry metadata (tools that reference entities)
        for tool_name in self.registry.list_all():
            meta = self.registry.get_metadata(tool_name)
            for entity in meta.related_entities:
                # We'll populate these from actual tool calls or known lists
                pass

        # For now, use known entities from domain rules and aliases
        from opcenter_v2.domain.rules import get_domain_rules
        domain = get_domain_rules()

        # CDOs from domain rules
        self._cdo_names = set(domain.cdo_behaviors.keys())

        # Add from aliases
        self._cdo_names.update(self.aliases.cdo_aliases.keys())
        self._clf_names.update(self.aliases.clf_aliases.keys())
        self._table_names.update(self.aliases.table_aliases.keys())
        self._api_names.update(self.aliases.api_aliases.keys())

        # Normalized indices (lowercase, no spaces/underscores)
        self._cdo_normalized = {self._normalize(n): n for n in self._cdo_names}
        self._clf_normalized = {self._normalize(n): n for n in self._clf_names}
        self._table_normalized = {self._normalize(n): n for n in self._table_names}
        self._api_normalized = {self._normalize(n): n for n in self._api_names}
        self._field_normalized = {}
        self._event_normalized = {self._normalize(n): n for n in
            ["Initialize", "Validate", "BeforeExecute", "Execute", "AfterCommit",
             "OnGetValue", "SelectValuesEx", "OnChange", "OnValidate"]}
        self._function_normalized = {}

        # Alias reverse lookup
        self._alias_to_canonical = {}
        for canonical, aliases in self.aliases.cdo_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.clf_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.table_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.api_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.field_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.event_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.function_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical
        for canonical, aliases in self.aliases.query_aliases.items():
            for alias in aliases:
                self._alias_to_canonical[self._normalize(alias)] = canonical

    @staticmethod
    def _normalize(name: str) -> str:
        """Normalize name for matching: lowercase, no spaces/underscores/hyphens."""
        return name.lower().replace(" ", "").replace("_", "").replace("-", "")

    def _get_index_for_type(self, entity_type: EntityType) -> Dict[str, str]:
        """Get the normalized index for an entity type."""
        indices = {
            EntityType.CDO: self._cdo_normalized,
            EntityType.CLF: self._clf_normalized,
            EntityType.TABLE: self._table_normalized,
            EntityType.API: self._api_normalized,
            EntityType.EVENT: self._event_normalized,
            EntityType.FIELD: self._field_normalized,
            EntityType.FUNCTION: self._function_normalized,
            EntityType.QUERY: {},  # Not populated yet
            EntityType.ENUM: {},
        }
        return indices.get(entity_type, {})

    def _get_all_names_for_type(self, entity_type: EntityType) -> Set[str]:
        """Get all canonical names for an entity type."""
        names = {
            EntityType.CDO: self._cdo_names,
            EntityType.CLF: self._clf_names,
            EntityType.TABLE: self._table_names,
            EntityType.API: self._api_names,
            EntityType.EVENT: set(self._event_normalized.values()),
            EntityType.FIELD: self._field_names,
            EntityType.FUNCTION: self._function_names,
            EntityType.QUERY: self._query_names,
            EntityType.ENUM: set(),
        }
        return names.get(entity_type, set())

    def resolve(self, raw_entities: List[RawEntity], context: Optional[Any] = None) -> EntityResolutionResult:
        """
        Resolve a list of raw entities to exact Opcenter names.
        Priority: exact → normalized → alias → fuzzy → clarification.
        """
        result = EntityResolutionResult()

        for raw in raw_entities:
            resolved = self._resolve_single(raw, context)
            if isinstance(resolved, ResolvedEntity):
                result.resolved.append(resolved)
            elif isinstance(resolved, AmbiguousEntity):
                result.ambiguous.append(resolved)
            elif isinstance(resolved, UnresolvedEntity):
                result.unresolved.append(resolved)

        return result

    def _resolve_single(self, raw: RawEntity, context: Optional[Any]) -> ResolvedEntity | AmbiguousEntity | UnresolvedEntity:
        """Resolve a single entity reference."""
        entity_type = raw.type
        name = raw.name
        normalized = self._normalize(name)

        # 1. Exact match (case-sensitive)
        if name in self._get_all_names_for_type(entity_type):
            return ResolvedEntity(
                type=entity_type,
                name=name,
                confidence=1.0,
                matched_via="exact"
            )

        # 2. Normalized exact match (case-insensitive, no spaces/underscores)
        index = self._get_index_for_type(entity_type)
        if normalized in index:
            canonical = index[normalized]
            return ResolvedEntity(
                type=entity_type,
                name=canonical,
                confidence=0.95,
                matched_via="normalized"
            )

        # 3. Alias match
        if normalized in self._alias_to_canonical:
            canonical = self._alias_to_canonical[normalized]
            return ResolvedEntity(
                type=entity_type,
                name=canonical,
                confidence=0.9,
                matched_via="alias"
            )

        # 4. Fuzzy match
        all_names = list(self._get_all_names_for_type(entity_type))
        if all_names:
            fuzzy_matches = get_close_matches(normalized,
                [self._normalize(n) for n in all_names],
                n=self.settings.entity_resolution.max_candidates_for_clarification,
                cutoff=self.settings.entity_resolution.fuzzy_threshold)

            if fuzzy_matches:
                # Map back to canonical names
                candidates = []
                for match in fuzzy_matches:
                    # Find canonical name with this normalized form
                    for n in all_names:
                        if self._normalize(n) == match:
                            candidates.append(ResolvedEntity(
                                type=entity_type,
                                name=n,
                                confidence=max(0.6, self.settings.entity_resolution.fuzzy_threshold),
                                matched_via="fuzzy"
                            ))
                            break

                if len(candidates) == 1:
                    return candidates[0]
                else:
                    # Multiple candidates - ambiguity!
                    return AmbiguousEntity(
                        original=name,
                        entity_type=entity_type,
                        candidates=candidates,
                        context_hint=f"Did you mean: {', '.join(c.name for c in candidates)}?"
                    )

        # 5. Try context-based resolution (recent entities in conversation)
        if context and hasattr(context, 'entity_refs'):
            for ref in context.entity_refs:
                if ref.type == entity_type and self._normalize(ref.name) == normalized:
                    return ResolvedEntity(
                        type=entity_type,
                        name=ref.name,
                        confidence=0.8,
                        matched_via="context"
                    )

        # 6. Unresolvable
        return UnresolvedEntity(
            original=name,
            entity_type=entity_type,
            reason=f"No matching {entity_type.value} found for '{name}'"
        )

    def resolve_with_clarification(
        self,
        raw_entities: List[RawEntity],
        context: Optional[Any],
        clarification_callback: Optional[callable] = None
    ) -> EntityResolutionResult:
        """
        Resolve entities, using clarification callback for ambiguous cases.
        The callback should present options to user and return selected canonical name.
        """
        result = self.resolve(raw_entities, context)

        # Handle ambiguous entities
        if result.has_ambiguity and clarification_callback:
            resolved_ambiguous = []
            for amb in result.ambiguous:
                selected = clarification_callback(amb)
                if selected:
                    resolved_ambiguous.append(ResolvedEntity(
                        type=amb.entity_type,
                        name=selected,
                        confidence=0.85,
                        matched_via="clarification"
                    ))
                else:
                    result.unresolved.append(UnresolvedEntity(
                        original=amb.original,
                        entity_type=amb.entity_type,
                        reason="User did not select a candidate"
                    ))
            result.resolved.extend(resolved_ambiguous)
            result.ambiguous = []

        return result


# Global instance
_resolver: Optional[EntityResolver] = None


def get_entity_resolver() -> EntityResolver:
    """Get global entity resolver."""
    global _resolver
    if _resolver is None:
        _resolver = EntityResolver()
    return _resolver