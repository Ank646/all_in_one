"""
Query Catalog - Approved SQL queries for statistics and counts.
Matches user questions to catalog entries using fuzzy matching.
"""
import json
import logging
import os
import re
import sqlite3
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Optional

import yaml
from rapidfuzz import fuzz, process

from opcenter_mvp.config import load_config
from opcenter_mvp.llm import call_llm, LLMResult
from opcenter_mvp.mcp_client import MCPClient, ToolResult

logger = logging.getLogger(__name__)


@dataclass
class QueryCatalogEntry:
    """Entry in the query catalog."""
    id: str
    description: str
    examples: list[str]
    params: dict[str, Any]
    sql: str
    target: str = "metadata_db"  # "metadata_db" (local SQLite) or "runtime_db" (Opcenter server)


@dataclass
class QueryResult:
    """Result of running a stats query."""
    query_id: str
    params: dict[str, Any]
    columns: list[str]
    rows: list[dict[str, Any]]
    row_count: int
    error: str = ""


class QueryCatalog:
    """Manages the approved query catalog."""

    def __init__(self, config: Optional[dict] = None):
        self.config = config or load_config()
        queries_cfg = self.config.get("queries", {})
        self.catalog_file = queries_cfg.get("file", "queries.yaml")
        self.unmatched_log = queries_cfg.get("unmatched_log", "unmatched_queries.jsonl")
        self.fuzzy_threshold = queries_cfg.get("fuzzy_threshold", 60)
        self.top_k = queries_cfg.get("top_k", 3)

        self._entries: list[QueryCatalogEntry] = []
        self._load_catalog()

    def _load_catalog(self):
        """Load queries from YAML file."""
        catalog_path = Path(self.catalog_file)
        if not catalog_path.is_absolute():
            # Relative to project root
            catalog_path = Path(__file__).parent.parent.parent / self.catalog_file

        if not catalog_path.exists():
            logger.warning("Query catalog not found: %s", catalog_path)
            return

        with open(catalog_path, "r", encoding="utf-8") as f:
            data = yaml.safe_load(f) or []

        for item in data:
            entry = QueryCatalogEntry(
                id=item["id"],
                description=item.get("description", ""),
                examples=item.get("examples", []),
                params=item.get("params", {}),
                sql=item["sql"],
                target=item.get("target", "metadata_db"),
            )
            self._entries.append(entry)

        logger.info("Loaded %d query catalog entries", len(self._entries))

    def find_matches(self, question: str, top_k: int = None) -> list[tuple[QueryCatalogEntry, int]]:
        """
        Find best matching catalog entries using fuzzy matching.

        Returns list of (entry, score) tuples sorted by score descending.
        """
        if not self._entries:
            return []

        top_k = top_k or self.top_k

        # Build search text for each entry (description + examples)
        search_texts = []
        for entry in self._entries:
            text = entry.description
            if entry.examples:
                text += " " + " ".join(entry.examples)
            search_texts.append(text)

        # Use rapidfuzz for matching
        matches = process.extract(
            question,
            search_texts,
            scorer=fuzz.WRatio,
            limit=top_k,
        )

        results = []
        for match_text, score, idx in matches:
            if score >= self.fuzzy_threshold:
                results.append((self._entries[idx], score))

        return results

    def get_entry(self, query_id: str) -> Optional[QueryCatalogEntry]:
        """Get catalog entry by ID."""
        for entry in self._entries:
            if entry.id == query_id:
                return entry
        return None

    def validate_params(self, entry: QueryCatalogEntry, params: dict[str, Any]) -> tuple[bool, str, dict[str, Any]]:
        """
        Validate and normalize parameters for a query entry.

        Returns (is_valid, error_message, validated_params).
        """
        validated = {}

        for param_name, param_spec in entry.params.items():
            param_type = param_spec.get("type", "string")
            required = param_spec.get("required", False)
            default = param_spec.get("default")
            min_val = param_spec.get("min")
            max_val = param_spec.get("max")

            value = params.get(param_name)

            if value is None:
                if required:
                    return False, f"Required parameter '{param_name}' is missing", {}
                if default is not None:
                    value = default
                else:
                    continue

            # Type conversion and validation
            try:
                if param_type == "int":
                    value = int(value)
                    if min_val is not None and value < min_val:
                        return False, f"Parameter '{param_name}' must be >= {min_val}", {}
                    if max_val is not None and value > max_val:
                        return False, f"Parameter '{param_name}' must be <= {max_val}", {}
                elif param_type == "float":
                    value = float(value)
                elif param_type == "bool":
                    if isinstance(value, str):
                        value = value.lower() in ("true", "1", "yes", "on")
                    else:
                        value = bool(value)
                else:  # string
                    value = str(value)
            except (ValueError, TypeError) as e:
                return False, f"Parameter '{param_name}' must be {param_type}: {e}", {}

            validated[param_name] = value

        return True, "", validated

    def list_entries(self) -> list[dict[str, Any]]:
        """List all catalog entries for debugging."""
        return [
            {
                "id": e.id,
                "description": e.description,
                "examples": e.examples,
                "params": e.params,
            }
            for e in self._entries
        ]


def _log_unmatched(question: str, log_file: str):
    """Log unmatched question to JSONL file."""
    entry = {"question": question, "timestamp": __import__("datetime").datetime.now().isoformat()}
    try:
        with open(log_file, "a", encoding="utf-8") as f:
            f.write(json.dumps(entry) + "\n")
    except Exception as e:
        logger.warning("Failed to log unmatched query: %s", e)


def _execute_on_metadata_db(sql: str, params: dict[str, Any], config: dict, query_id: str) -> dict[str, Any]:
    """Execute query on local metadata SQLite database (read-only)."""
    # Get SQLite path from config
    mcp_cfg = config.get("mcp_server", {})
    sqlite_path = mcp_cfg.get("sqlite_path", "")

    if not sqlite_path:
        # The database is in the opcenter_mcp repo (typically in Downloads)
        # Search common locations
        import glob
        project_root = Path(__file__).parent.parent.parent
        home = Path.home()

        possible_patterns = [
            str(home / "Downloads" / "opcenter_mcp*" / "data" / "database" / "InSiteSemi.sqlite"),
            str(home / "Documents" / "opcenter_mcp*" / "data" / "database" / "InSiteSemi.sqlite"),
            str(project_root / ".." / "opcenter_mcp*" / "data" / "database" / "InSiteSemi.sqlite"),
            str(project_root / "data" / "database" / "InSiteSemi.sqlite"),
        ]

        sqlite_path = None
        for pattern in possible_patterns:
            matches = glob.glob(pattern)
            if matches:
                sqlite_path = matches[0]
                break

        if not sqlite_path:
            # Fallback
            sqlite_path = str(project_root / "data" / "database" / "InSiteSemi.sqlite")

    # Verify file exists
    if not Path(sqlite_path).exists():
        logger.error("SQLite database not found at: %s", sqlite_path)
        return {
            "query_id": query_id,
            "params": params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": f"SQLite database not found at: {sqlite_path}",
        }

    logger.info("Executing metadata query on SQLite: %s", sqlite_path)

    # Use read-only URI connection mode
    # sqlite3.connect with uri=True and mode=ro for read-only
    try:
        # Use URI mode for read-only: file:path?mode=ro
        uri = f"file:{sqlite_path}?mode=ro"
        conn = sqlite3.connect(uri, uri=True)
        # Enforce query-only mode (SELECT only)
        conn.execute("PRAGMA query_only = ON;")
        # Set timeout for safety
        conn.execute("PRAGMA busy_timeout = 5000;")

        conn.row_factory = sqlite3.Row
        cursor = conn.cursor()

        # Use parameterized query with bound parameters (safe)
        # Convert named parameters to positional for SQLite
        # Build parameter list in order of appearance in SQL
        import re
        param_names = re.findall(r':(\w+)', sql)
        bound_params = []
        for pname in param_names:
            if pname in params:
                bound_params.append(params[pname])
            else:
                bound_params.append(None)

        # Replace named placeholders with ?
        sql_param = re.sub(r':\w+', '?', sql)

        cursor.execute(sql_param, bound_params)
        rows = cursor.fetchall()
        columns = [desc[0] for desc in cursor.description] if cursor.description else []
        conn.close()

        # Convert rows to list of dicts
        row_data = [dict(row) for row in rows]

        return {
            "query_id": query_id,
            "params": params,
            "columns": columns,
            "rows": row_data,
            "row_count": len(row_data),
            "error": "",
        }
    except Exception as e:
        logger.error("Metadata DB query failed: %s", e)
        return {
            "query_id": query_id,
            "params": params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": f"metadata DB query failed: {e}",
        }


def _execute_on_runtime_db(entry, validated_params: dict[str, Any], config: dict, mcp_client: Optional[MCPClient], query_id: str) -> dict[str, Any]:
    """Execute query via MCP query_adhoc on Opcenter runtime database."""
    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()

    # Check if query_adhoc tool is available
    tools = mcp_client.list_tools()
    tool_names = [t["name"] for t in tools]
    if "query_adhoc" not in tool_names:
        return {
            "query_id": query_id,
            "params": validated_params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": "MCP server does not have query_adhoc tool (may be blocked in this version)",
        }

    # Execute the SQL with bound parameters
    sql = entry.sql
    # Replace named parameters (query_adhoc expects inline SQL)
    for param_name, param_value in validated_params.items():
        placeholder = f":{param_name}"
        if isinstance(param_value, str):
            # Escape single quotes for SQL
            escaped = param_value.replace("'", "''")
            sql = sql.replace(placeholder, f"'{escaped}'")
        else:
            sql = sql.replace(placeholder, str(param_value))

    logger.info("Executing runtime stats query: %s (params: %s)", query_id, validated_params)

    result = mcp_client.call_tool("query_adhoc", {"sql": sql})

    if not result.ok:
        return {
            "query_id": query_id,
            "params": validated_params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": f"query_adhoc failed: {result.error}",
        }

    # Parse result
    data = result.data
    columns = []
    rows = []

    if isinstance(data, str):
        try:
            data = json.loads(data)
        except json.JSONDecodeError:
            return {
                "query_id": query_id,
                "params": validated_params,
                "columns": [],
                "rows": [],
                "row_count": 0,
                "error": f"query_adhoc returned non-JSON: {data[:200]}",
            }

    if isinstance(data, dict):
        # Expected format: {"columns": [...], "rows": [...]}
        columns = data.get("columns", [])
        rows = data.get("rows", [])
    elif isinstance(data, list):
        # Direct list of rows
        rows = data
        if rows and isinstance(rows[0], dict):
            columns = list(rows[0].keys())

    return {
        "query_id": query_id,
        "params": validated_params,
        "columns": columns,
        "rows": rows,
        "row_count": len(rows),
        "error": "",
    }


def run_stats_query(question: str, config: Optional[dict] = None, mcp_client: Optional[MCPClient] = None) -> dict[str, Any]:
    """
    Run a statistics query matched from the catalog.

    Flow:
    1. Fuzzy match question against catalog (description + examples)
    2. Send top 3 matches to LLM to pick the best one + extract params
    3. Validate params in code
    4. Execute SQL via appropriate runner (metadata_db or runtime_db)
    5. Return structured result

    Returns dict with: query_id, params, columns, rows, row_count, error
    """
    config = config or load_config()

    # Initialize catalog
    catalog = QueryCatalog(config)

    # Find matches
    matches = catalog.find_matches(question)
    if not matches:
        _log_unmatched(question, catalog.unmatched_log)
        return {
            "query_id": "none",
            "params": {},
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": "no approved query for this question",
        }

    # Build prompt for LLM to select query and extract params
    match_descriptions = []
    for i, (entry, score) in enumerate(matches):
        param_desc = ", ".join(f"{k}: {v.get('type', 'string')}" for k, v in entry.params.items())
        match_descriptions.append(
            f"{i+1}. [{entry.id}] {entry.description} (score: {score})\n"
            f"   Params: {param_desc if param_desc else 'none'}\n"
            f"   SQL: {entry.sql}"
        )

    prompt = f"""The user asked: "{question}"

Here are the top {len(matches)} matching approved queries from the catalog:

{chr(10).join(match_descriptions)}

Select the BEST matching query and extract any required parameters from the user's question.
Respond with a single JSON object:
{{
    "query_id": "the_selected_query_id",
    "params": {{"param_name": "value"}}
}}

If no query matches well, return:
{{
    "query_id": "none",
    "params": {{}}
}}"""

    # Call LLM with low temperature for deterministic selection
    llm_result = call_llm(
        messages=[
            {"role": "system", "content": "You are a query selector. Respond with ONLY the JSON object."},
            {"role": "user", "content": prompt},
        ],
        max_tokens=500,
        temperature=0.0,
    )

    # Parse LLM response
    try:
        content = llm_result.content.strip()
        # Extract JSON from markdown if present
        if content.startswith("```"):
            content = content.split("```")[1]
            if content.startswith("json"):
                content = content[4:]
            content = content.strip()

        selection = json.loads(content)
    except (json.JSONDecodeError, IndexError) as e:
        logger.warning("Failed to parse LLM query selection: %s", e)
        # Retry with repair
        repair_prompt = f"The previous response was not valid JSON. Error: {e}\n\nPlease respond with ONLY a valid JSON object matching this schema:\n{{\"query_id\": \"string\", \"params\": {{}}}}\n\nQuestion: {question}"
        llm_result = call_llm(
            messages=[
                {"role": "system", "content": "You are a query selector. Respond with ONLY the JSON object."},
                {"role": "user", "content": repair_prompt},
            ],
            max_tokens=500,
            temperature=0.0,
        )
        try:
            content = llm_result.content.strip()
            if content.startswith("```"):
                content = content.split("```")[1]
                if content.startswith("json"):
                    content = content[4:]
                content = content.strip()
            selection = json.loads(content)
        except (json.JSONDecodeError, IndexError) as e2:
            logger.error("Failed to parse LLM query selection after repair: %s", e2)
            _log_unmatched(question, catalog.unmatched_log)
            return {
                "query_id": "none",
                "params": {},
                "columns": [],
                "rows": [],
                "row_count": 0,
                "error": "failed to parse query selection",
            }

    query_id = selection.get("query_id", "none")
    params = selection.get("params", {})

    if query_id == "none":
        _log_unmatched(question, catalog.unmatched_log)
        return {
            "query_id": "none",
            "params": {},
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": "no approved query for this question",
        }

    entry = catalog.get_entry(query_id)
    if not entry:
        logger.error("Selected query_id not found in catalog: %s", query_id)
        return {
            "query_id": query_id,
            "params": params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": f"query_id '{query_id}' not found in catalog",
        }

    # Validate parameters
    valid, error_msg, validated_params = catalog.validate_params(entry, params)
    if not valid:
        return {
            "query_id": query_id,
            "params": params,
            "columns": [],
            "rows": [],
            "row_count": 0,
            "error": f"parameter validation failed: {error_msg}",
        }

    # Execute query based on target
    target = getattr(entry, 'target', 'metadata_db')

    if target == "metadata_db":
        # Execute on local SQLite metadata database
        return _execute_on_metadata_db(entry.sql, validated_params, config, query_id)
    else:
        # Execute via MCP query_adhoc (runtime database)
        return _execute_on_runtime_db(entry, validated_params, config, mcp_client, query_id)


# Convenience function for agent integration
def run_stats_query_tool(question: str, config: Optional[dict] = None, mcp_client: Optional[MCPClient] = None) -> ToolResult:
    """Wrapper returning ToolResult for agent integration."""
    result = run_stats_query(question, config, mcp_client)
    if result.get("error"):
        return ToolResult(ok=False, error=result["error"])
    return ToolResult(ok=True, data=result)


if __name__ == "__main__":
    # Quick test
    import sys
    sys.path.insert(0, str(Path(__file__).parent.parent.parent))
    config = load_config()
    catalog = QueryCatalog(config)
    print(f"Loaded {len(catalog._entries)} queries")
    for e in catalog._entries:
        print(f"  {e.id}: {e.description}")