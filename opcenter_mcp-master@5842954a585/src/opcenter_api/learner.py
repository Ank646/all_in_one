"""
Example Learner Module

Automatically saves successful API calls as learned examples for future use.

Learning Flow:
1. After successful API call, check if scenario already exists
2. If exists: increment success_count, update last_success
3. If not: create new scenario with extracted params
4. Save to learned_examples.yaml
"""

import logging
from datetime import datetime
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple
from dataclasses import dataclass
import threading

import yaml

from .builder import JSONBuilder

logger = logging.getLogger(__name__)


@dataclass
class LearnResult:
    """Result of learning from an API call."""
    learned: bool
    scenario_name: Optional[str]
    is_new: bool
    message: str


class ExampleLearner:
    """
    Learns from successful API calls and saves as templates.
    """

    def __init__(self, learned_path: Optional[str] = None):
        """
        Initialize the learner.

        Args:
            learned_path: Path to learned_examples.yaml
        """
        self.learned_path = self._resolve_path(learned_path)
        self.builder = JSONBuilder()
        self._lock = threading.Lock()

    def _resolve_path(self, provided_path: Optional[str]) -> str:
        """Resolve path to learned_examples.yaml."""
        if provided_path:
            return provided_path

        possible_paths = [
            Path(__file__).parent.parent.parent.parent / "data" / "api" / "learned_examples.yaml",
            Path("data") / "api" / "learned_examples.yaml",
            Path.home() / ".opcenter" / "learned_examples.yaml",
        ]

        for path in possible_paths:
            if path.exists():
                return str(path)

        # Return first option even if doesn't exist (will be created)
        return str(possible_paths[0])

    def _load_learned(self) -> Dict:
        """Load learned examples file."""
        path = Path(self.learned_path)
        if not path.exists():
            return {}

        try:
            with open(path, 'r', encoding='utf-8') as f:
                data = yaml.safe_load(f)
                return data if data else {}
        except Exception as e:
            logger.warning(f"Failed to load learned examples: {e}")
            return {}

    def _save_learned(self, data: Dict) -> None:
        """Save learned examples file."""
        path = Path(self.learned_path)

        # Ensure directory exists
        path.parent.mkdir(parents=True, exist_ok=True)

        with open(path, 'w', encoding='utf-8') as f:
            yaml.dump(data, f, default_flow_style=False, sort_keys=False, allow_unicode=True)

    def _generate_signature(self, param_names: List[str]) -> str:
        """Generate a unique signature from parameter names."""
        return ",".join(sorted(param_names))

    def _find_matching_scenario(
        self,
        api_data: Dict,
        param_names: List[str]
    ) -> Optional[str]:
        """
        Find an existing scenario with the same parameter signature.

        Args:
            api_data: API data from learned examples
            param_names: List of parameter names used

        Returns:
            Scenario name if found, None otherwise
        """
        target_signature = self._generate_signature(param_names)

        for scenario_name, scenario in api_data.get("scenarios", {}).items():
            scenario_param_names = [p["name"] for p in scenario.get("params", [])]
            if self._generate_signature(scenario_param_names) == target_signature:
                return scenario_name

        return None

    def learn_from_call(
        self,
        api_name: str,
        endpoint: str,
        method: str,
        params_used: Dict[str, Any],
        json_sent: Dict,
        description: Optional[str] = None
    ) -> LearnResult:
        """
        Learn from a successful API call.

        Args:
            api_name: Name of the API (e.g., "TI_RackIn")
            endpoint: API endpoint used
            method: HTTP method used
            params_used: Dictionary of parameter names to values
            json_sent: The actual JSON that was sent
            description: Optional description for new scenario

        Returns:
            LearnResult indicating what was learned
        """
        with self._lock:
            learned = self._load_learned()
            param_names = list(params_used.keys())

            # Ensure API entry exists
            if api_name not in learned:
                learned[api_name] = {
                    "description": f"Auto-learned from successful call",
                    "endpoint": endpoint,
                    "method": method,
                    "scenarios": {}
                }

            api_data = learned[api_name]

            # Check for existing scenario with same signature
            existing_scenario = self._find_matching_scenario(api_data, param_names)

            if existing_scenario:
                # Update existing scenario
                scenario = api_data["scenarios"][existing_scenario]
                scenario["success_count"] = scenario.get("success_count", 0) + 1
                scenario["last_success"] = datetime.now().isoformat()

                self._save_learned(learned)
                return LearnResult(
                    learned=True,
                    scenario_name=existing_scenario,
                    is_new=False,
                    message=f"Updated existing scenario '{existing_scenario}' (success_count: {scenario['success_count']})"
                )

            else:
                # Create new scenario
                scenario_name = self._generate_scenario_name(api_data)

                # Build param definitions from JSON
                param_defs = self._extract_param_definitions(params_used, json_sent)

                scenario = {
                    "description": description or f"Learned scenario with params: {param_names}",
                    "created": datetime.now().isoformat(),
                    "source": "learned",
                    "success_count": 1,
                    "last_success": datetime.now().isoformat(),
                    "params": param_defs,
                    "example": {
                        "input": params_used,
                        "output": json_sent
                    }
                }

                api_data["scenarios"][scenario_name] = scenario

                self._save_learned(learned)
                return LearnResult(
                    learned=True,
                    scenario_name=scenario_name,
                    is_new=True,
                    message=f"Created new scenario '{scenario_name}' with params: {param_names}"
                )

    def _generate_scenario_name(self, api_data: Dict) -> str:
        """Generate a unique scenario name."""
        existing = set(api_data.get("scenarios", {}).keys())
        index = len(existing) + 1

        while f"scenario_{index}" in existing:
            index += 1

        return f"scenario_{index}"

    def _extract_param_definitions(
        self,
        params_used: Dict[str, Any],
        json_sent: Dict
    ) -> List[Dict]:
        """
        Extract parameter definitions by analyzing params and JSON.

        Args:
            params_used: The flat parameters that were used
            json_sent: The nested JSON that was sent

        Returns:
            List of parameter definitions
        """
        # Extract path mappings from JSON
        extracted = self.builder.extract_params_from_json(json_sent)

        # Map our params to the extracted paths
        param_defs = []

        for param_name, value in params_used.items():
            # Find the path for this value
            path = self._find_path_for_value(extracted, value, param_name)

            param_def = {
                "name": param_name,
                "path": path or f"UNKNOWN.{param_name}",
                "required": True,
                "type": self.builder.infer_param_type(value),
                "description": f"Auto-detected from successful call"
            }

            param_defs.append(param_def)

        return param_defs

    def _find_path_for_value(
        self,
        extracted: List[Tuple[str, str, Any]],
        value: Any,
        param_name: str
    ) -> Optional[str]:
        """
        Find the JSON path that corresponds to a value.

        Args:
            extracted: List of (name, path, value) from extraction
            value: The value to find
            param_name: Hint for matching

        Returns:
            The path string, or None
        """
        # First try exact value match
        for _, path, extracted_value in extracted:
            if extracted_value == value:
                return path

        # Try partial match for lists
        if isinstance(value, list):
            for _, path, extracted_value in extracted:
                if isinstance(extracted_value, list) and set(value) == set(extracted_value):
                    return path

        # Fall back to name-based heuristic
        param_lower = param_name.lower().replace('_', '')
        for _, path, _ in extracted:
            path_lower = path.lower().replace('_', '').replace('.', '')
            if param_lower in path_lower:
                return path

        return None

    def save_manual_example(
        self,
        api_name: str,
        scenario_name: str,
        description: str,
        endpoint: str,
        method: str,
        params: List[Dict],
        example_input: Dict,
        example_output: Dict
    ) -> LearnResult:
        """
        Manually save an example (for teaching the system).

        Args:
            api_name: API name
            scenario_name: Name for this scenario
            description: Description of the scenario
            endpoint: API endpoint
            method: HTTP method
            params: List of parameter definitions
            example_input: Sample input values
            example_output: Expected JSON output

        Returns:
            LearnResult
        """
        with self._lock:
            learned = self._load_learned()

            # Ensure API entry exists
            if api_name not in learned:
                learned[api_name] = {
                    "description": f"API {api_name}",
                    "endpoint": endpoint,
                    "method": method,
                    "scenarios": {}
                }

            api_data = learned[api_name]

            # Check if scenario already exists
            if scenario_name in api_data.get("scenarios", {}):
                return LearnResult(
                    learned=False,
                    scenario_name=scenario_name,
                    is_new=False,
                    message=f"Scenario '{scenario_name}' already exists for {api_name}"
                )

            # Create scenario
            scenario = {
                "description": description,
                "created": datetime.now().isoformat(),
                "source": "manual",
                "success_count": 0,
                "params": params,
                "example": {
                    "input": example_input,
                    "output": example_output
                }
            }

            api_data["scenarios"][scenario_name] = scenario

            self._save_learned(learned)
            return LearnResult(
                learned=True,
                scenario_name=scenario_name,
                is_new=True,
                message=f"Saved scenario '{scenario_name}' for {api_name}"
            )

    def learn_from_raw_json(
        self,
        api_name: str,
        endpoint: str,
        method: str,
        json_sent: Dict,
        description: Optional[str] = None
    ) -> LearnResult:
        """
        Learn from a raw JSON call (when no template was used).

        Extracts parameter structure from the JSON itself.

        Args:
            api_name: API name
            endpoint: API endpoint
            method: HTTP method
            json_sent: The JSON that was sent
            description: Optional description

        Returns:
            LearnResult
        """
        # Extract params from JSON
        extracted = self.builder.extract_params_from_json(json_sent)

        # Convert to param format
        params_used = {}
        for name, path, value in extracted:
            # Use the extracted name, which is auto-generated
            params_used[name] = value

        return self.learn_from_call(
            api_name=api_name,
            endpoint=endpoint,
            method=method,
            params_used=params_used,
            json_sent=json_sent,
            description=description or "Learned from raw JSON"
        )

    def get_learned_stats(self) -> Dict:
        """Get statistics about learned examples."""
        learned = self._load_learned()

        total_apis = len(learned)
        total_scenarios = sum(
            len(api.get("scenarios", {}))
            for api in learned.values()
        )
        total_calls = sum(
            scenario.get("success_count", 0)
            for api in learned.values()
            for scenario in api.get("scenarios", {}).values()
        )

        return {
            "total_apis": total_apis,
            "total_scenarios": total_scenarios,
            "total_successful_calls": total_calls,
            "file_path": self.learned_path
        }

    def delete_scenario(self, api_name: str, scenario_name: str) -> bool:
        """
        Delete a learned scenario.

        Args:
            api_name: API name
            scenario_name: Scenario to delete

        Returns:
            True if deleted, False if not found
        """
        with self._lock:
            learned = self._load_learned()

            if api_name not in learned:
                return False

            scenarios = learned[api_name].get("scenarios", {})
            if scenario_name not in scenarios:
                return False

            del scenarios[scenario_name]

            # Remove API if no scenarios left
            if not scenarios:
                del learned[api_name]

            self._save_learned(learned)
            return True
