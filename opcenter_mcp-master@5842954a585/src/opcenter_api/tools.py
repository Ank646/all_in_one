"""
Opcenter API Tools for MCP

Provides the MCP tool implementations for executing Opcenter API calls.

Tools:
1. list_opcenter_apis - List available APIs with their scenarios
2. get_api_info - Get detailed info about an API and its scenarios
3. build_api_request - Build JSON request from params (without executing)
4. execute_opcenter_api - Build JSON and execute API call
5. save_api_example - Manually save an example
"""

import logging
from typing import Any, Dict, List, Optional

from .client import OpcenterClient
from .builder import JSONBuilder
from .matcher import ScenarioMatcher
from .learner import ExampleLearner

logger = logging.getLogger(__name__)


class OpcenterAPITools:
    """
    Orchestrates API call building, execution, and learning.
    """

    def __init__(
        self,
        config_path: Optional[str] = None,
        learned_path: Optional[str] = None,
        examples_path: Optional[str] = None
    ):
        """
        Initialize the tools.

        Args:
            config_path: Path to opcenter_config.yaml
            learned_path: Path to learned_examples.yaml
            examples_path: Path to api_examples.yaml
        """
        self.client = OpcenterClient(config_path)
        self.builder = JSONBuilder()
        self.matcher = ScenarioMatcher(learned_path, examples_path,
                                        min_score=self.client.get_settings().get("min_match_score", 70))
        self.learner = ExampleLearner(learned_path)

    def list_apis(self, filter_pattern: Optional[str] = None) -> Dict:
        """
        List available APIs with their scenarios.

        Args:
            filter_pattern: Optional pattern to filter by

        Returns:
            Dict with list of APIs
        """
        apis = self.matcher.list_apis(filter_pattern)
        return {
            "apis": apis,
            "count": len(apis),
            "filter": filter_pattern
        }

    def get_api_info(self, api_name: str) -> Dict:
        """
        Get detailed info about an API and its scenarios.

        Args:
            api_name: Name of the API

        Returns:
            Dict with API details including scenarios and parameters
        """
        api_data = self.matcher.get_api_info(api_name)

        if api_data is None:
            return {
                "success": False,
                "error": f"API '{api_name}' not found",
                "suggestion": "Use list_opcenter_apis to see available APIs"
            }

        # Format scenarios for output
        scenarios = []
        for name, scenario in api_data.get("scenarios", {}).items():
            scenarios.append({
                "name": name,
                "description": scenario.get("description", ""),
                "source": scenario.get("_source", scenario.get("source", "unknown")),
                "success_count": scenario.get("success_count", 0),
                "params": [
                    {
                        "name": p["name"],
                        "path": p["path"],
                        "required": p.get("required", True),
                        "type": p.get("type", "string"),
                        "description": p.get("description", "")
                    }
                    for p in scenario.get("params", [])
                ],
                "example": scenario.get("example", {})
            })

        return {
            "success": True,
            "name": api_name,
            "description": api_data.get("description", ""),
            "endpoint": api_data.get("endpoint", f"/api/{api_name}"),
            "method": api_data.get("method", "POST"),
            "scenarios": scenarios
        }

    def build_request(
        self,
        api_name: str,
        params: Dict[str, Any],
        extra_fields: Optional[Dict] = None
    ) -> Dict:
        """
        Build JSON request from params without executing.

        Args:
            api_name: API name
            params: Flat parameter dictionary
            extra_fields: Optional extra fields to merge

        Returns:
            Dict with built JSON or error details
        """
        # Find best matching scenario
        match_result = self.matcher.find_best_match(api_name, params)

        if not match_result.matched:
            return {
                "success": False,
                "error": match_result.error,
                "score": match_result.score,
                "missing_params": match_result.missing_params,
                "suggestion": "Provide missing parameters or use raw_json instead"
            }

        scenario_data = match_result.scenario_data
        param_defs = scenario_data["params"]

        try:
            json_body = self.builder.build_json(params, param_defs, extra_fields)
        except Exception as e:
            return {
                "success": False,
                "error": f"Failed to build JSON: {str(e)}",
                "scenario_used": match_result.scenario_name
            }

        warnings = []
        if match_result.extra_params:
            warnings.append(f"Extra params ignored (not in template): {match_result.extra_params}")

        return {
            "success": True,
            "scenario_used": match_result.scenario_name,
            "scenario_source": match_result.scenario_source,
            "score": match_result.score,
            "json": json_body,
            "endpoint": scenario_data["endpoint"],
            "method": scenario_data["method"],
            "warnings": warnings,
            "matched_params": match_result.matched_params,
            "missing_params": match_result.missing_params
        }

    def execute_api(
        self,
        api_name: str,
        params: Optional[Dict[str, Any]] = None,
        extra_fields: Optional[Dict] = None,
        raw_json: Optional[Dict] = None,
        dry_run: bool = False,
        server: Optional[str] = None,
        token: Optional[str] = None
    ) -> Dict:
        """
        Build JSON and execute API call.

        Args:
            api_name: API name
            params: Flat parameter dictionary (use with template)
            extra_fields: Extra fields to merge into JSON
            raw_json: Raw JSON to use directly (skips template)
            dry_run: If True, build JSON but don't execute
            server: Server name from config
            token: Override bearer token

        Returns:
            Dict with request and response details
        """
        # Check token first if not dry_run
        if not dry_run and not raw_json:
            if not self.client.token_available() and not token:
                return {
                    "success": False,
                    "error": "Bearer token not available",
                    "suggestion": "Set OPCENTER_TOKEN environment variable, "
                                  "or provide token parameter"
                }

        # Determine JSON to send
        scenario_used = None
        scenario_source = None
        endpoint = f"/api/{api_name}"
        method = "POST"

        if raw_json is not None:
            # Use raw JSON directly
            json_body = raw_json
            scenario_used = None

            # Get endpoint/method from API info if available
            api_info = self.matcher.get_api_info(api_name)
            if api_info:
                endpoint = api_info.get("endpoint", endpoint)
                method = api_info.get("method", method)
        else:
            # Build from template
            if params is None:
                return {
                    "success": False,
                    "error": "Must provide either 'params' or 'raw_json'",
                    "suggestion": "Use params={...} with template or raw_json={...} for direct JSON"
                }

            build_result = self.build_request(api_name, params, extra_fields)

            if not build_result["success"]:
                return build_result

            json_body = build_result["json"]
            scenario_used = build_result["scenario_used"]
            scenario_source = build_result["scenario_source"]
            endpoint = build_result["endpoint"]
            method = build_result["method"]

        # Dry run - return built JSON without executing
        if dry_run:
            return {
                "success": True,
                "dry_run": True,
                "request_json": json_body,
                "scenario_used": scenario_used,
                "scenario_source": scenario_source,
                "endpoint": endpoint,
                "method": method,
                "message": "Dry run - JSON built but not sent"
            }

        # Execute the API call
        response = self.client.execute(
            endpoint=endpoint,
            json_data=json_body,
            method=method,
            server=server,
            token=token
        )

        result = {
            "request_json": json_body,
            "scenario_used": scenario_used,
            "scenario_source": scenario_source,
            "endpoint": endpoint,
            "method": method,
            "success": response.success,
            "status_code": response.status_code,
            "response": response.response_data,
            "completion_message": response.completion_message,
            "error": response.error,
            "error_details": response.error_details
        }

        # Learn from successful call
        if response.success:
            settings = self.client.get_settings()

            if settings.get("save_successful_calls", True):
                if raw_json is not None:
                    # Learn from raw JSON
                    learn_result = self.learner.learn_from_raw_json(
                        api_name=api_name,
                        endpoint=endpoint,
                        method=method,
                        json_sent=json_body
                    )
                elif params:
                    # Learn from template call
                    learn_result = self.learner.learn_from_call(
                        api_name=api_name,
                        endpoint=endpoint,
                        method=method,
                        params_used=params,
                        json_sent=json_body
                    )
                else:
                    learn_result = None

                if learn_result:
                    result["learned"] = learn_result.learned
                    result["learned_scenario_name"] = learn_result.scenario_name
                    result["learned_is_new"] = learn_result.is_new
                    result["learn_message"] = learn_result.message

                    # Invalidate matcher cache so new scenarios are visible
                    self.matcher.invalidate_cache()

        return result

    def save_example(
        self,
        api_name: str,
        scenario_name: str,
        description: str,
        params: List[Dict],
        example_input: Dict,
        example_output: Dict,
        endpoint: Optional[str] = None,
        method: str = "POST"
    ) -> Dict:
        """
        Manually save an example for teaching the system.

        Args:
            api_name: API name
            scenario_name: Name for this scenario
            description: Description of when to use this scenario
            params: List of parameter definitions
            example_input: Sample parameter values
            example_output: Expected JSON output
            endpoint: API endpoint (optional, derived from api_name)
            method: HTTP method (default POST)

        Returns:
            Dict with save result
        """
        if endpoint is None:
            endpoint = f"/api/{api_name}"

        # Validate params structure
        for i, param in enumerate(params):
            if "name" not in param:
                return {
                    "success": False,
                    "error": f"Parameter {i} missing 'name' field"
                }
            if "path" not in param:
                return {
                    "success": False,
                    "error": f"Parameter '{param['name']}' missing 'path' field"
                }

        result = self.learner.save_manual_example(
            api_name=api_name,
            scenario_name=scenario_name,
            description=description,
            endpoint=endpoint,
            method=method,
            params=params,
            example_input=example_input,
            example_output=example_output
        )

        # Invalidate cache
        self.matcher.invalidate_cache()

        return {
            "success": result.learned,
            "scenario_name": result.scenario_name,
            "is_new": result.is_new,
            "message": result.message,
            "saved_to": self.learner.learned_path
        }

    def get_learned_stats(self) -> Dict:
        """Get statistics about learned examples."""
        return self.learner.get_learned_stats()

    def delete_learned_scenario(self, api_name: str, scenario_name: str) -> Dict:
        """
        Delete a learned scenario.

        Args:
            api_name: API name
            scenario_name: Scenario to delete

        Returns:
            Dict with result
        """
        success = self.learner.delete_scenario(api_name, scenario_name)

        if success:
            self.matcher.invalidate_cache()

        return {
            "success": success,
            "message": f"Deleted scenario '{scenario_name}'" if success
                      else f"Scenario '{scenario_name}' not found in learned examples"
        }

