"""
Database connection and query utilities for Opcenter MES codebase.
"""

import sqlite3
import threading
import logging
import time
from typing import Any, Dict, List, Optional, Tuple, Callable
from pathlib import Path

logger = logging.getLogger(__name__)


class DatabaseSwapInProgress(Exception):
    """Raised when a query is attempted during database file swap."""
    pass


class Database:
    """
    Database connection manager for Opcenter SQLite database.

    Supports thread-safe connection management and refresh capability
    for integration with the MDB watcher.

    Features:
    - Singleton pattern for consistent connection management
    - Thread-safe query execution with active query tracking
    - WAL mode with proper checkpoint before swap
    - Coordinated file swap with MDB watcher
    """

    # Singleton instance for global access
    _instance: Optional['Database'] = None
    _instance_lock = threading.Lock()

    def __init__(self, db_path: str, allow_missing: bool = False):
        """
        Initialize database connection.

        Args:
            db_path: Path to the SQLite database file
            allow_missing: If True, don't raise error if file doesn't exist
        """
        self.db_path = Path(db_path)
        self._db_path_str = str(db_path)  # Store for later use
        if not allow_missing and not self.db_path.exists():
            raise FileNotFoundError(f"Database not found: {db_path}")
        self._connection: Optional[sqlite3.Connection] = None

        # Thread safety
        self._conn_lock = threading.Lock()  # Protects connection open/close
        self._query_lock = threading.RLock()  # Protects query execution (reentrant)
        self._active_queries = 0
        self._active_queries_lock = threading.Lock()

        # Swap coordination
        self._is_swapping = False
        self._swap_condition = threading.Condition()

    def _wait_if_swapping(self, timeout: float = 5.0) -> bool:
        """
        Wait if a swap is in progress.

        Args:
            timeout: Maximum time to wait in seconds

        Returns:
            True if swap completed or not in progress, False if timeout
        """
        with self._swap_condition:
            if not self._is_swapping:
                return True
            logger.debug("Waiting for database swap to complete...")
            return self._swap_condition.wait(timeout=timeout)

    def _increment_active_queries(self):
        """Increment active query counter."""
        with self._active_queries_lock:
            self._active_queries += 1

    def _decrement_active_queries(self):
        """Decrement active query counter."""
        with self._active_queries_lock:
            self._active_queries -= 1

    @property
    def active_query_count(self) -> int:
        """Get count of currently active queries."""
        with self._active_queries_lock:
            return self._active_queries

    @property
    def connection(self) -> sqlite3.Connection:
        """Get or create database connection (thread-safe)."""
        # Wait if swap is in progress
        if not self._wait_if_swapping():
            raise DatabaseSwapInProgress("Database swap timed out")

        with self._conn_lock:
            if self._connection is None:
                if not self.db_path.exists():
                    raise FileNotFoundError(f"Database not found: {self.db_path}")
                self._connection = sqlite3.connect(
                    str(self.db_path),
                    check_same_thread=False,  # Allow cross-thread access
                    timeout=10.0  # Wait up to 10s for locks
                )
                self._connection.row_factory = sqlite3.Row
                # Enable WAL mode for better concurrency
                self._connection.execute("PRAGMA journal_mode=WAL")
                logger.debug(f"Opened database connection: {self.db_path}")
            return self._connection

    def _checkpoint_wal(self):
        """
        Checkpoint WAL to ensure all changes are in main database file.

        This should be called before closing connection for file swap.
        """
        if self._connection:
            try:
                self._connection.execute("PRAGMA wal_checkpoint(TRUNCATE)")
                logger.debug("WAL checkpoint completed")
            except Exception as e:
                logger.warning(f"WAL checkpoint failed: {e}")

    def close(self):
        """Close database connection (thread-safe)."""
        with self._conn_lock:
            if self._connection:
                try:
                    # Checkpoint WAL before closing
                    self._checkpoint_wal()
                    self._connection.close()
                    logger.debug(f"Closed database connection: {self.db_path}")
                except Exception as e:
                    logger.warning(f"Error closing connection: {e}")
                finally:
                    self._connection = None

    def prepare_for_swap(self, timeout: float = 10.0) -> bool:
        """
        Prepare for file swap by waiting for active queries and closing connection.

        Called by MDB watcher BEFORE swapping files.

        Args:
            timeout: Maximum time to wait for active queries to complete

        Returns:
            True if ready for swap, False if timed out waiting for queries
        """
        logger.info("Preparing for database file swap...")

        # Signal that swap is starting - new queries will wait
        with self._swap_condition:
            self._is_swapping = True

        # Wait for active queries to complete
        start_time = time.time()
        while self.active_query_count > 0:
            if time.time() - start_time > timeout:
                logger.warning(f"Timeout waiting for {self.active_query_count} active queries")
                # Allow swap anyway - queries may fail but that's better than hanging
                break
            logger.debug(f"Waiting for {self.active_query_count} active queries to complete...")
            time.sleep(0.1)

        # Close the connection
        self.close()
        logger.info("Database connection closed, ready for file swap")
        return True

    def complete_swap(self):
        """
        Complete file swap by allowing reconnection.

        Called by MDB watcher AFTER swapping files.
        """
        # Signal that swap is complete - waiting queries can proceed
        with self._swap_condition:
            self._is_swapping = False
            self._swap_condition.notify_all()
        logger.info("Database file swap complete - ready for reconnection")

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.close()

    @classmethod
    def get_instance(cls, db_path: str, allow_missing: bool = False) -> 'Database':
        """
        Get or create the singleton Database instance.

        Args:
            db_path: Path to the SQLite database file
            allow_missing: If True, don't raise error if file doesn't exist yet

        Returns:
            The singleton Database instance
        """
        with cls._instance_lock:
            if cls._instance is None:
                cls._instance = cls(db_path, allow_missing=allow_missing)
                logger.info(f"Created singleton Database instance: {db_path}")
            return cls._instance

    @classmethod
    def reset_instance(cls):
        """Reset the singleton instance (for testing)."""
        with cls._instance_lock:
            if cls._instance:
                cls._instance.close()
            cls._instance = None

    def execute(self, query: str, params: Tuple = ()) -> sqlite3.Cursor:
        """Execute a query and return cursor (thread-safe with query tracking)."""
        self._increment_active_queries()
        try:
            with self._query_lock:
                return self.connection.execute(query, params)
        finally:
            self._decrement_active_queries()

    def fetch_one(self, query: str, params: Tuple = ()) -> Optional[Dict[str, Any]]:
        """Execute query and fetch one result as dictionary."""
        self._increment_active_queries()
        try:
            with self._query_lock:
                cursor = self.connection.execute(query, params)
                row = cursor.fetchone()
                return dict(row) if row else None
        finally:
            self._decrement_active_queries()

    def fetch_all(self, query: str, params: Tuple = ()) -> List[Dict[str, Any]]:
        """Execute query and fetch all results as list of dictionaries."""
        self._increment_active_queries()
        try:
            with self._query_lock:
                cursor = self.connection.execute(query, params)
                return [dict(row) for row in cursor.fetchall()]
        finally:
            self._decrement_active_queries()

    def fetch_scalar(self, query: str, params: Tuple = ()) -> Any:
        """Execute query and fetch single scalar value."""
        self._increment_active_queries()
        try:
            with self._query_lock:
                cursor = self.connection.execute(query, params)
                row = cursor.fetchone()
                return row[0] if row else None
        finally:
            self._decrement_active_queries()


# Keys to remove when include_ids=False
ID_KEYS = {
    'id', 'class_id', 'parent_id', 'method_id', 'function_id', 'field_id',
    'table_id', 'column_id', 'query_id', 'event_id', 'mapping_id', 'param_id',
    'owner_class_id', 'default_table_id', 'type_id', 'category_id', 'clf_function_id',
    'data_type_id', 'sql_type_id', 'event_map_id', 'db_type_id', 'source_clf_id'
}


def clean_ids(data: Any, include_ids: bool = False) -> Any:
    """
    Remove ID fields from data if include_ids is False.

    Args:
        data: Dictionary, list, or other data
        include_ids: If True, keep IDs; if False, remove them

    Returns:
        Cleaned data
    """
    if include_ids:
        return data

    if isinstance(data, dict):
        return {k: clean_ids(v, include_ids) for k, v in data.items() if k not in ID_KEYS}
    elif isinstance(data, list):
        return [clean_ids(item, include_ids) for item in data]
    else:
        return data


class BaseTools:
    """Base class for all tool modules."""

    def __init__(self, db: Database, include_ids: bool = False):
        """
        Initialize tools with database connection.

        Args:
            db: Database instance
            include_ids: Whether to include IDs in output (default: False)
        """
        self.db = db
        self.include_ids = include_ids

    def _clean(self, data: Any) -> Any:
        """Remove IDs from output based on include_ids setting."""
        return clean_ids(data, self.include_ids)

    def _format_description(self, desc: Optional[str], max_length: int = 200) -> str:
        """Format description string, truncating if needed."""
        if not desc:
            return ""
        desc = desc.strip()
        if len(desc) > max_length:
            return desc[:max_length] + "..."
        return desc
