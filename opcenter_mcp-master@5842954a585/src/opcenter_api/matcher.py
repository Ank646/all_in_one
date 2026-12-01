"""
Scenario Matcher Module

Matches user-provided parameters to the best scenario template.

Lookup Order:
1. learned_examples.yaml (user's successful patterns)
2. api_examples.yaml (seed templates)

Scoring Algorithm:
- matched_required = params user provided that are required
- total_required = all required params in scenario
- extra_params = params user provided not in scenario
- score = (matched_required / total_required) * 100
- penalty = extra_params * 5
- final_score = score - penalty

Minimum score to use a template: 70% (configurable)
"""

import logging
from typing import Any, Dict, List, Optional, Tuple
from dataclasses import dataclass, field
from pathlib import Path

import yaml

logger = logging.getLogger(__name__)


@dataclass
class MatchResult:
    """Result of matching user params to a scenario."""
    matched: bool
    api_name: str
    scenario_name: Optional[str] = None
    scenario_source: Optional[str] = None  # "learned" or "api_examples"
    score: float = 0.0
    matched_params: List[str] = field(default_factory=list)
    missing_params: List[str] = field(default_factory=list)
    extra_params: List[str] = field(default_factory=list)
    scenario_data: Optional[Dict] = None
    error: Optional[str] = None


class ScenarioMatcher:
    """
    Matches user parameters to the best available scenario template.
    """

    def __init__(
        self,
        learned_path: Optional[str] = None,
        examples_path: Optional[str] = None,
        min_score: float = 70.0
    ):
        """
        Initialize the matcher.

        Args:
            learned_path: Path to learned_examples.yaml
            examples_path: Path to api_examples.yaml
            min_score: Minimum match score to accept (default 70)
        """
        self.min_score = min_score
        self.learned_path = self._resolve_path(learned_path, "learned_examples.yaml")
        self.examples_path = self._resolve_path(examples_path, "api_examples.yaml")

        self._learned_cache: Optional[Dict] = None
        self._examples_cache: Optional[Dict] = None
        self._cache_mtime: Dict[str, float] = {}

    def _resolve_path(self, provided_path: Optional[str], filename: str) -> str:
        """Resolve path to a data file."""
        if provided_path:
            return provided_path

        # Look in standard locations
        possible_paths = [
            Path(__file__).parent.parent.parent.parent / "data" / "api" / filename,
            Path("data") / "api" / filename,
            Path.home() / ".opcenter" / filename,
        ]

        for path in possible_paths:
            if path.exists():
                return str(path)

        # Return default location even if doesn't exist
        return str(possible_paths[0])

    def _load_yaml(self, path: str) -> Dict:
        """Load YAML file, using cache if not modified."""
        path_obj = Path(path)

        if not path_obj.exists():
            return {}

        mtime = path_obj.stat().st_mtime
        cache_key = str(path_obj)

        # Check cache
        if cache_key in self._cache_mtime and self._cache_mtime[cache_key] == mtime:
            if path == self.learned_path and self._learned_cache is not None:
                return self._learned_cache
            if path == self.examples_path and self._examples_cache is not None:
                return self._examples_cache

        # Load file
        try:
            with open(path, 'r', encoding='utf-8') as f:
                data = yaml.safe_load(f) or {}
                self._cache_mtime[cache_key] = mtime

                if path == self.learned_path:
                    self._learned_cache = data
                elif path == self.examples_path:
                    self._examples_cache = data

                return data
        except Exception as e:
            logger.warning(f"Failed to load {path}: {e}")
            return {}

    def get_api_info(self, api_name: str) -> Optional[Dict]:
        """
        Get information about an API including all scenarios.

        Args:
            api_name: Name of the API (e.g., "TI_RackIn")

        Returns:
            API definition dict or None if not found
        """
        learned = self._load_yaml(self.learned_path)
        examples = self._load_yaml(self.examples_path)

        # Combine scenarios from both sources
        api_data = None
        combined_scenarios = {}

        # Check learned first
        if api_name in learned:
            api_data = dict(learned[api_name])
            for name, scenario in api_data.get("scenarios", {}).items():
                scenario["_source"] = "learned"
                combined_scenarios[name] = scenario

        # Then check examples
        if api_name in examples:
            if api_data is None:
                api_data = dict(examples[api_name])
                # Add scenarios from examples (no learned scenarios to merge with)
                for name, scenario in api_data.get("scenarios", {}).items():
                    scenario["_source"] = "api_examples"
                    combined_scenarios[name] = scenario
            else:
                # Merge scenarios, learned takes precedence
                for name, scenario in examples[api_name].get("scenarios", {}).items():
                    if name not in combined_scenarios:
                        scenario["_source"] = "api_examples"
                        combined_scenarios[name] = scenario

        if api_data:
            api_data["scenarios"] = combined_scenarios
            return api_data

        return None

    def list_apis(self, filter_pattern: Optional[str] = None) -> List[Dict]:
        """
        List all available APIs.

        Args:
            filter_pattern: Optional pattern to filter by (case-insensitive)

        Returns:
            List of API summaries
        """
        learned = self._load_yaml(self.learned_path)
        examples = self._load_yaml(self.examples_path)

        # Combine APIs
        all_apis = {}

        for name, data in examples.items():
            if name.startswith('#'):  # Skip comments
                continue
            all_apis[name] = {
                "name": name,
                "description": data.get("description", ""),
                "endpoint": data.get("endpoint", ""),
                "scenarios": list(data.get("scenarios", {}).keys()),
                "source": "api_examples"
            }

        for name, data in learned.items():
            if name.startswith('#'):  # Skip comments
                continue
            if name in all_apis:
                # Merge scenarios
                all_apis[name]["scenarios"].extend(
                    s for s in data.get("scenarios", {}).keys()
                    if s not in all_apis[name]["scenarios"]
                )
                all_apis[name]["source"] = "both"
            else:
                all_apis[name] = {
                    "name": name,
                    "description": data.get("description", ""),
                    "endpoint": data.get("endpoint", ""),
                    "scenarios": list(data.get("scenarios", {}).keys()),
                    "source": "learned"
                }

        # Apply filter
        result = list(all_apis.values())
        if filter_pattern:
            pattern_lower = filter_pattern.lower()
            result = [
                api for api in result
                if pattern_lower in api["name"].lower()
                or pattern_lower in api.get("description", "").lower()
            ]

        return sorted(result, key=lambda x: x["name"])

    def find_best_match(
        self,
        api_name: str,
        user_params: Dict[str, Any]
    ) -> MatchResult:
        """
        Find the best matching scenario for given parameters.

        Searches learned_examples first, then api_examples.

        Args:
            api_name: Name of the API
            user_params: Dict of user-provided parameter values

        Returns:
            MatchResult with match details
        """
        user_param_names = set(user_params.keys())

        # Search learned examples first
        learned = self._load_yaml(self.learned_path)
        best_match = self._search_in_source(
            api_name, user_param_names, learned, "learned"
        )

        # If good match found, return it
        if best_match and best_match.score >= self.min_score:
            return best_match

        # Search api_examples
        examples = self._load_yaml(self.examples_path)
        example_match = self._search_in_source(
            api_name, user_param_names, examples, "api_examples"
        )

        # Return better match
        if example_match:
            if best_match is None or example_match.score > best_match.score:
                best_match = example_match

        # Check if we have a usable match
        if best_match and best_match.score >= self.min_score:
            return best_match

        # No good match found
        return MatchResult(
            matched=False,
            api_name=api_name,
            score=best_match.score if best_match else 0,
            missing_params=best_match.missing_params if best_match else [],
            extra_params=list(user_param_names),
            error=f"No template found for '{api_name}' with score >= {self.min_score}%. "
                  f"Best score: {best_match.score:.1f}%." if best_match else
                  f"No templates found for API '{api_name}'."
        )

    def _search_in_source(
        self,
        api_name: str,
        user_param_names: set,
        source_data: Dict,
        source_name: str
    ) -> Optional[MatchResult]:
        """
        Search for best match in a single source.

        Args:
            api_name: API name to find
            user_param_names: Set of parameter names user provided
            source_data: The loaded YAML data
            source_name: "learned" or "api_examples"

        Returns:
            Best MatchResult found, or None
        """
        if api_name not in source_data:
            return None

        api_data = source_data[api_name]
        scenarios = api_data.get("scenarios", {})

        best_result: Optional[MatchResult] = None

        for scenario_name, scenario in scenarios.items():
            result = self._score_scenario(
                api_name, scenario_name, scenario,
                user_param_names, source_name, api_data
            )

            if best_result is None or result.score > best_result.score:
                best_result = result

        return best_result

    def _score_scenario(
        self,
        api_name: str,
        scenario_name: str,
        scenario: Dict,
        user_param_names: set,
        source_name: str,
        api_data: Dict
    ) -> MatchResult:
        """
        Score how well a scenario matches user parameters.

        Scoring:
        - matched_required = params user provided that are required
        - total_required = all required params in scenario
        - extra_params = params user provided not in scenario
        - score = (matched_required / total_required) * 100
        - penalty = extra_params * 5
        - final_score = score - penalty
        """
        params = scenario.get("params", [])

        # Categorize params
        required_params = {p["name"] for p in params if p.get("required", True)}
        optional_params = {p["name"] for p in params if not p.get("required", True)}
        all_scenario_params = required_params | optional_params

        # Calculate matches
        matched_required = user_param_names & required_params
        missing_required = required_params - user_param_names
        extra_params = user_param_names - all_scenario_params

        # Calculate score
        if len(required_params) == 0:
            base_score = 100.0 if len(user_param_names) == 0 else 50.0
        else:
            base_score = (len(matched_required) / len(required_params)) * 100

        penalty = len(extra_params) * 5
        final_score = max(0, base_score - penalty)

        matched = final_score >= self.min_score and len(missing_required) == 0

        return MatchResult(
            matched=matched,
            api_name=api_name,
            scenario_name=scenario_name,
            scenario_source=source_name,
            score=final_score,
            matched_params=list(matched_required | (user_param_names & optional_params)),
            missing_params=list(missing_required),
            extra_params=list(extra_params),
            scenario_data={
                "description": scenario.get("description", ""),
                "params": params,
                "example": scenario.get("example", {}),
                "endpoint": api_data.get("endpoint", f"/api/{api_name}"),
                "method": api_data.get("method", "POST"),
                "success_count": scenario.get("success_count", 0),
                "created": scenario.get("created", ""),
                "source": scenario.get("source", source_name),
            }
        )

    def get_scenario(
        self,
        api_name: str,
        scenario_name: str
    ) -> Optional[Tuple[Dict, str]]:
        """
        Get a specific scenario by name.

        Args:
            api_name: API name
            scenario_name: Scenario name

        Returns:
            Tuple of (scenario_data, source_name) or None
        """
        learned = self._load_yaml(self.learned_path)
        examples = self._load_yaml(self.examples_path)

        # Check learned first
        if api_name in learned:
            scenarios = learned[api_name].get("scenarios", {})
            if scenario_name in scenarios:
                return (scenarios[scenario_name], "learned")

        # Check examples
        if api_name in examples:
            scenarios = examples[api_name].get("scenarios", {})
            if scenario_name in scenarios:
                return (scenarios[scenario_name], "api_examples")

        return None

    def invalidate_cache(self) -> None:
        """Clear the internal cache to force reload."""
        self._learned_cache = None
        self._examples_cache = None
        self._cache_mtime.clear()
