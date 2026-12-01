"""
Opcenter HTTP Client

Handles HTTP communication with Opcenter servers including:
- Bearer token authentication
- Request/response handling
- Error parsing and helpful error messages
- OData query parameter support for Modeling/Query APIs
"""

import os
import json
import logging
from typing import Any, Dict, List, Optional, Union
from dataclasses import dataclass
from pathlib import Path
from urllib.parse import urlencode, quote

import requests
import urllib3

# Disable SSL warnings for self-signed certs (common in internal servers)
urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)

logger = logging.getLogger(__name__)


@dataclass
class APIResponse:
    """Response from an Opcenter API call."""
    success: bool
    status_code: int
    response_data: Optional[Dict]
    error: Optional[str]
    error_details: Optional[Dict]
    completion_message: Optional[str]
    raw_response: Optional[requests.Response]


class OpcenterClient:
    """
    HTTP client for Opcenter API calls.
    """

    def __init__(self, config_path: Optional[str] = None):
        """
        Initialize the client.

        Args:
            config_path: Path to opcenter_config.yaml. If not provided,
                        looks in standard locations.
        """
        self.config = self._load_config(config_path)
        self._cached_token: Optional[str] = None
        self._session = requests.Session()

    def _load_config(self, config_path: Optional[str] = None) -> Dict:
        """Load configuration from settings.json file."""
        if config_path is None:
            # Look in standard locations
            possible_paths = [
                Path(__file__).parent.parent.parent.parent / "config" / "settings.json",
                Path("config/settings.json"),
                Path.home() / ".opcenter" / "settings.json",
            ]
            for path in possible_paths:
                if path.exists():
                    config_path = str(path)
                    break

        if config_path is None:
            logger.warning("No config file found, using defaults")
            return self._default_config()

        try:
            with open(config_path, 'r') as f:
                full_config = json.load(f)
                # Extract API section
                api_config = full_config.get("api", {})
                return {
                    "base_url": api_config.get("base_url", "http://localhost"),
                    "service_paths": api_config.get("service_paths", {
                        "shopfloor": "/Shopfloor",
                        "modeling": "/modeling",
                        "query": "/query"
                    }),
                    "authentication": {
                        "token": api_config.get("token"),
                        "token_env": api_config.get("token_env", "OPCENTER_TOKEN")
                    },
                    "settings": {
                        "timeout_seconds": api_config.get("timeout_seconds", 30),
                        "verify_ssl": api_config.get("verify_ssl", False),
                        "save_successful_calls": api_config.get("save_successful_calls", True),
                        "log_requests": api_config.get("log_requests", True),
                        "min_match_score": api_config.get("min_match_score", 70)
                    }
                }
        except Exception as e:
            logger.warning(f"Failed to load config: {e}, using defaults")
            return self._default_config()

    def _default_config(self) -> Dict:
        """Return default configuration."""
        return {
            "base_url": "http://localhost",
            "service_paths": {
                "shopfloor": "/Shopfloor",
                "modeling": "/modeling",
                "query": "/query"
            },
            "authentication": {
                "use_env": True,
                "token_env": "OPCENTER_TOKEN",
                "prompt_if_missing": True
            },
            "settings": {
                "timeout_seconds": 30,
                "verify_ssl": False,
                "save_successful_calls": True,
                "log_requests": True,
                "min_match_score": 70
            }
        }

    def get_base_url(self, server: Optional[str] = None) -> str:
        """
        Get the base URL for a service.

        Args:
            server: Service name ('shopfloor', 'modeling', 'query').
                   Defaults to 'shopfloor' if not specified.

        Returns:
            Full base URL for the service (e.g., 'http://localhost/Shopfloor')
        """
        base_url = self.config.get("base_url", "http://localhost")
        service_paths = self.config.get("service_paths", {})

        # Default to shopfloor if not specified
        service_name = server or "shopfloor"

        if service_name not in service_paths:
            available = list(service_paths.keys())
            raise ValueError(f"Unknown service: {service_name}. Available: {available}")

        service_path = service_paths[service_name]
        return f"{base_url}{service_path}"

    def get_token(self) -> str:
        """
        Get bearer token for authentication.

        Tries in order:
        1. Cached token from memory
        2. Direct token from config
        3. Environment variable
        4. Raises error to indicate token needed

        Returns:
            Bearer token string

        Raises:
            ValueError: If token not available
        """
        # Return cached if available
        if self._cached_token:
            return self._cached_token

        auth_config = self.config.get("authentication", {})

        # Try direct token from config first
        if "token" in auth_config and auth_config["token"]:
            self._cached_token = auth_config["token"]
            return self._cached_token

        # Try environment variable
        token_env = auth_config.get("token_env", "OPCENTER_TOKEN")
        token = os.environ.get(token_env)

        if token:
            self._cached_token = token
            return self._cached_token

        # Check if we should raise error
        raise ValueError(
            "Bearer token not found. "
            f"Set 'token' in config or {token_env} environment variable."
        )

    def set_token(self, token: str) -> None:
        """
        Set bearer token for the session.

        Args:
            token: Bearer token string
        """
        self._cached_token = token

    def _build_auth_header(self, token: str) -> str:
        """
        Build the Bearer authentication header.

        Args:
            token: Bearer token

        Returns:
            Complete Authorization header value
        """
        return f"Bearer {token}"

    def execute(
        self,
        endpoint: str,
        json_data: Dict,
        method: str = "POST",
        server: Optional[str] = None,
        token: Optional[str] = None
    ) -> APIResponse:
        """
        Execute an API call.

        Args:
            endpoint: API endpoint (e.g., "/api/TI_RackIn")
            json_data: Request body as dictionary
            method: HTTP method (default: POST)
            server: Server name from config (default: default_server)
            token: Override bearer token (optional)

        Returns:
            APIResponse with result details
        """
        settings = self.config.get("settings", {})

        # Get token
        if token:
            auth_token = token
        else:
            auth_token = self.get_token()

        # Build URL
        base_url = self.get_base_url(server)
        url = f"{base_url}{endpoint}"

        # Build headers
        headers = {
            "Content-Type": "application/json",
            "Authorization": self._build_auth_header(auth_token)
        }

        # Log request if enabled
        if settings.get("log_requests", True):
            logger.info(f"API Request: {method} {url}")
            logger.debug(f"Request body: {json.dumps(json_data, indent=2)}")

        # Execute request
        try:
            response = self._session.request(
                method=method,
                url=url,
                json=json_data,
                headers=headers,
                timeout=settings.get("timeout_seconds", 30),
                verify=settings.get("verify_ssl", False)
            )

            # Parse response
            return self._parse_response(response)

        except requests.exceptions.Timeout:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error="Request timed out",
                error_details={"timeout_seconds": settings.get("timeout_seconds", 30)},
                completion_message=None,
                raw_response=None
            )
        except requests.exceptions.ConnectionError as e:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error=f"Connection failed: {str(e)}",
                error_details={"url": url},
                completion_message=None,
                raw_response=None
            )
        except Exception as e:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error=f"Request failed: {str(e)}",
                error_details={"exception_type": type(e).__name__},
                completion_message=None,
                raw_response=None
            )

    def _parse_response(self, response: requests.Response) -> APIResponse:
        """
        Parse the HTTP response into an APIResponse.

        Handles Opcenter-specific response format.
        """
        try:
            data = response.json()
        except ValueError:
            data = None

        # Check for success
        # Opcenter typically returns success in response body
        success = response.status_code == 200

        error = None
        error_details = None
        completion_message = None

        if data:
            # Extract completion message if present
            if isinstance(data, dict):
                completion_message = data.get("CompletionMessage") or data.get("completionMessage")

                # Check for error indicators in response
                if "Error" in data or "error" in data:
                    success = False
                    error = data.get("Error") or data.get("error")

                if "ErrorMessage" in data or "errorMessage" in data:
                    success = False
                    error = data.get("ErrorMessage") or data.get("errorMessage")

                # Some APIs return success: false
                if data.get("success") is False or data.get("Success") is False:
                    success = False
                    error = data.get("message") or data.get("Message") or "API returned success: false"

        if response.status_code >= 400:
            success = False
            if not error:
                error = f"HTTP {response.status_code}: {response.reason}"
                if data:
                    error_details = data

        return APIResponse(
            success=success,
            status_code=response.status_code,
            response_data=data,
            error=error,
            error_details=error_details,
            completion_message=completion_message,
            raw_response=response
        )

    def get_server_list(self) -> Dict[str, str]:
        """Get list of configured services with their paths."""
        service_paths = self.config.get("service_paths", {})
        base_url = self.config.get("base_url", "")
        return {
            name: f"{base_url}{path}"
            for name, path in service_paths.items()
        }

    def get_settings(self) -> Dict:
        """Get current settings."""
        return self.config.get("settings", {})

    def token_available(self) -> bool:
        """Check if bearer token is available without raising."""
        try:
            self.get_token()
            return True
        except ValueError:
            return False

    def build_url_with_params(
        self,
        endpoint: str,
        query_params: Optional[Dict[str, Any]] = None
    ) -> str:
        """
        Build URL with OData query parameters.

        Args:
            endpoint: API endpoint path
            query_params: Dictionary of query parameters. Supports:
                - OData params: $top, $select, $expand, $filter, $orderby, $skip, $count
                - Custom params: revision, useROR, Sync, eventname

        Returns:
            URL with encoded query string
        """
        if not query_params:
            return endpoint

        # Filter out None values
        params = {k: v for k, v in query_params.items() if v is not None}

        if not params:
            return endpoint

        # Handle boolean values
        encoded_params = []
        for key, value in params.items():
            if isinstance(value, bool):
                encoded_params.append(f"{key}={str(value).lower()}")
            elif isinstance(value, list):
                # Join list values with comma for $select, $expand
                encoded_params.append(f"{key}={','.join(str(v) for v in value)}")
            else:
                encoded_params.append(f"{key}={quote(str(value), safe='')}")

        query_string = "&".join(encoded_params)
        separator = "&" if "?" in endpoint else "?"
        return f"{endpoint}{separator}{query_string}"

    def execute_with_params(
        self,
        endpoint: str,
        method: str = "GET",
        json_data: Optional[Dict] = None,
        query_params: Optional[Dict[str, Any]] = None,
        server: Optional[str] = None,
        token: Optional[str] = None
    ) -> APIResponse:
        """
        Execute an API call with OData query parameters.

        Args:
            endpoint: API endpoint (e.g., "/api/Factories")
            method: HTTP method (GET, POST, PUT, PATCH, DELETE)
            json_data: Request body as dictionary (optional for GET/DELETE)
            query_params: OData query parameters
            server: Server name from config (default: default_server)
            token: Override bearer token (optional)

        Returns:
            APIResponse with result details
        """
        # Build URL with query params
        full_endpoint = self.build_url_with_params(endpoint, query_params)

        settings = self.config.get("settings", {})

        # Get token
        if token:
            auth_token = token
        else:
            auth_token = self.get_token()

        # Build URL
        base_url = self.get_base_url(server)
        url = f"{base_url}{full_endpoint}"

        # Build headers
        headers = {
            "Content-Type": "application/json",
            "Authorization": self._build_auth_header(auth_token)
        }

        # Log request if enabled
        if settings.get("log_requests", True):
            logger.info(f"API Request: {method} {url}")
            if json_data:
                logger.debug(f"Request body: {json.dumps(json_data, indent=2)}")

        # Execute request
        try:
            request_kwargs = {
                "method": method,
                "url": url,
                "headers": headers,
                "timeout": settings.get("timeout_seconds", 30),
                "verify": settings.get("verify_ssl", False)
            }

            # Only include json body for methods that support it
            if json_data is not None and method.upper() in ("POST", "PUT", "PATCH"):
                request_kwargs["json"] = json_data

            response = self._session.request(**request_kwargs)

            # Parse response
            return self._parse_response(response)

        except requests.exceptions.Timeout:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error="Request timed out",
                error_details={"timeout_seconds": settings.get("timeout_seconds", 30)},
                completion_message=None,
                raw_response=None
            )
        except requests.exceptions.ConnectionError as e:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error=f"Connection failed: {str(e)}",
                error_details={"url": url},
                completion_message=None,
                raw_response=None
            )
        except Exception as e:
            return APIResponse(
                success=False,
                status_code=0,
                response_data=None,
                error=f"Request failed: {str(e)}",
                error_details={"exception_type": type(e).__name__},
                completion_message=None,
                raw_response=None
            )
