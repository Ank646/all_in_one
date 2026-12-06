"""
Opcenter Query API Tools

Provides tools for executing queries via Opcenter REST API.

Query APIs enable:
- Advanced Queries: Run named designer queries
- User Queries: Run custom user-defined queries
- Ad-hoc Queries: Execute raw SQL

URL Patterns:
- POST /query/api/AdvancedQuery/{queryname}    - Named query
- POST /query/api/Adhoc                        - Ad-hoc SQL
"""

import logging
import re
from typing import Any, Dict, List, Optional
from dataclasses import dataclass

from .client import OpcenterClient, APIResponse

logger = logging.getLogger(__name__)


@dataclass
class QueryResult:
    """Result from a Query API operation."""
    success: bool
    operation: str
    query_type: str
    query_name: Optional[str]
    data: Optional[Any]
    row_count: Optional[int]
    error: Optional[str]
    status_code: int
    raw_response: Optional[APIResponse]


class QueryAPITools:
    """
    Tools for Opcenter Query API operations.

    Provides methods to execute inquiries, advanced queries, and ad-hoc SQL.
    """

    def __init__(self, client: Optional[OpcenterClient] = None):
        """
        Initialize Query API tools.

        Args:
            client: OpcenterClient instance (creates new one if not provided)
        """
        self.client = client or OpcenterClient()

    def _execute(
        self,
        operation: str,
        query_type: str,
        query_name: Optional[str],
        method: str,
        endpoint: str,
        json_data: Optional[Dict] = None,
        query_params: Optional[Dict] = None,
        dry_run: bool = False
    ) -> QueryResult:
        """Execute a query operation and return standardized result."""

        if dry_run:
            return QueryResult(
                success=True,
                operation=operation,
                query_type=query_type,
                query_name=query_name,
                data={
                    "dry_run": True,
                    "method": method,
                    "endpoint": endpoint,
                    "query_params": query_params,
                    "json_body": json_data,
                    "full_url": self.client.build_url_with_params(endpoint, query_params)
                },
                row_count=None,
                error=None,
                status_code=0,
                raw_response=None
            )

        response = self.client.execute_with_params(
            endpoint=endpoint,
            method=method,
            json_data=json_data,
            query_params=query_params,
            server="query"
        )

        # Extract row count if present
        row_count = None
        if response.success and response.response_data:
            if isinstance(response.response_data, dict):
                # Check for OData count
                row_count = response.response_data.get("@odata.count")
                # Check for value array
                if row_count is None and "value" in response.response_data:
                    value = response.response_data["value"]
                    if isinstance(value, list):
                        row_count = len(value)
            elif isinstance(response.response_data, list):
                row_count = len(response.response_data)

        return QueryResult(
            success=response.success,
            operation=operation,
            query_type=query_type,
            query_name=query_name,
            data=response.response_data,
            row_count=row_count,
            error=response.error,
            status_code=response.status_code,
            raw_response=response
        )

    def execute_advanced_query(
        self,
        query_name: str,
        query_type: str = "system",
        parameters: Optional[List[Dict[str, str]]] = None,
        dry_run: bool = False
    ) -> QueryResult:
        """
        Execute a named Advanced Query from Designer.

        Args:
            query_name: Name of the advanced query
            query_type: 'system' for Designer queries, 'user' for user queries
            parameters: List of parameter dicts with 'name' and 'value' keys
            dry_run: If True, return request details without executing

        Returns:
            QueryResult with query results
        """
        endpoint = f"/api/AdvancedQuery/{query_name}"

        json_data = {
            "queryType": query_type.lower(),
            "parameters": parameters or []
        }

        return self._execute(
            operation="execute_advanced_query",
            query_type=f"advanced_{query_type}",
            query_name=query_name,
            method="POST",
            endpoint=endpoint,
            json_data=json_data,
            dry_run=dry_run
        )

    def execute_user_query(
        self,
        query_name: str,
        parameters: Optional[List[Dict[str, str]]] = None,
        dry_run: bool = False
    ) -> QueryResult:
        """
        Execute a User Query (custom query created via Modeling API).

        Args:
            query_name: Name of the user query
            parameters: List of parameter dicts with 'name' and 'value' keys
            dry_run: If True, return request details without executing

        Returns:
            QueryResult with query results
        """
        return self.execute_advanced_query(
            query_name=query_name,
            query_type="user",
            parameters=parameters,
            dry_run=dry_run
        )

    def execute_adhoc(
        self,
        query_text: str,
        parameters: Optional[List[Dict[str, str]]] = None,
        max_rows: Optional[int] = None,
        dry_run: bool = False
    ) -> QueryResult:
        """
        Execute an ad-hoc SQL query.

        WARNING: This executes raw SQL against the Opcenter database.
        Use with caution and ensure proper authorization.

        Args:
            query_text: SQL query text
            parameters: Optional query parameters
            max_rows: Maximum rows to return (adds FETCH FIRST N ROWS ONLY for Oracle)
            dry_run: If True, return request details without executing

        Returns:
            QueryResult with query results
        """
        endpoint = "/api/Adhoc"

        ro_error = _readonly_violation(query_text)
        if ro_error:
            return QueryResult(success=False, operation="execute_adhoc", query_type="adhoc", query_name=None,
                               data=None, row_count=None, error=f"Rejected (read-only guard): {ro_error}",
                               status_code=0, raw_response=None)

        # Apply row limit if specified (Oracle syntax)
        final_query = query_text.strip().rstrip(';')
        if max_rows is not None and max_rows > 0:
            # Only add if not already limited
            if 'FETCH FIRST' not in final_query.upper() and 'ROWNUM' not in final_query.upper():
                final_query = f"{final_query} FETCH FIRST {max_rows} ROWS ONLY"

        json_data = {
            "queryText": final_query
        }

        if parameters:
            json_data["parameters"] = parameters

        return self._execute(
            operation="execute_adhoc",
            query_type="adhoc",
            query_name=None,
            method="POST",
            endpoint=endpoint,
            json_data=json_data,
            dry_run=dry_run
        )


_FORBIDDEN = re.compile(
    r"\b(INSERT|UPDATE|DELETE|MERGE|DROP|ALTER|TRUNCATE|CREATE|GRANT|REVOKE|EXECUTE|"
    r"BEGIN|DECLARE|DBMS_\w+|UTL_\w+)\b|\bFOR\s+UPDATE\b|@\w+", re.I)


def _readonly_violation(sql: str) -> Optional[str]:
    """Ad-hoc SQL must be a single SELECT/WITH statement. Returns a reason if not."""
    # drop string literals and comments before keyword scanning
    body = re.sub(r"'(?:[^']|'')*'", "''", sql or "")
    body = re.sub(r"--[^\n]*|/\*.*?\*/", " ", body, flags=re.S).strip().rstrip(";").strip()
    if not re.match(r"(?is)^\(?\s*(SELECT|WITH)\b", body):
        return "only SELECT / WITH queries are allowed"
    if ";" in body:
        return "multiple statements are not allowed"
    m = _FORBIDDEN.search(body)
    if m:
        return f"forbidden keyword '{m.group(0)}'"
    return None


def result_to_dict(result: QueryResult) -> Dict:
    """Convert QueryResult to serializable dictionary."""
    return {
        "success": result.success,
        "operation": result.operation,
        "query_type": result.query_type,
        "query_name": result.query_name,
        "data": result.data,
        "row_count": result.row_count,
        "error": result.error,
        "status_code": result.status_code
    }
