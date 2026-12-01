"""
MDB File Watcher Service

Monitors the MDB file for changes and automatically converts to SQLite.
This enables near real-time synchronization between Designer and MCP.

Features:
- Polls MDB file for changes (modification time and size)
- Debounces changes to wait for Designer to finish writing
- Checks if MDB is locked before attempting conversion
- Uses atomic swap to avoid gaps in SQLite availability
- Retries on lock with configurable max retries
"""

import os
import time
import logging
import threading
from pathlib import Path
from datetime import datetime
from typing import Optional, Callable

logger = logging.getLogger(__name__)


class MdbWatcher:
    """
    Watches an MDB file for changes and triggers SQLite conversion.

    Uses polling-based watching (more reliable than event-based for network drives
    and locked files like MDB).
    """

    def __init__(
        self,
        mdb_path: str,
        sqlite_path: str,
        poll_interval: float = 2.0,
        debounce_seconds: float = 3.0,
        on_conversion_start: Optional[Callable] = None,
        on_conversion_complete: Optional[Callable] = None,
        on_conversion_error: Optional[Callable[[Exception], None]] = None,
        on_before_swap: Optional[Callable] = None,
        on_after_swap: Optional[Callable] = None,
    ):
        """
        Initialize the MDB watcher.

        Args:
            mdb_path: Path to the MDB file to watch
            sqlite_path: Path where SQLite file will be created
            poll_interval: How often to check for changes (seconds)
            debounce_seconds: Wait time after change before converting (allows
                             Designer to finish writing)
            on_conversion_start: Callback when conversion starts
            on_conversion_complete: Callback when conversion completes
            on_conversion_error: Callback when conversion fails
            on_before_swap: Callback BEFORE atomic file swap (close DB connections)
            on_after_swap: Callback AFTER atomic file swap (reconnect allowed)
        """
        self.mdb_path = Path(mdb_path)
        self.sqlite_path = Path(sqlite_path)
        self.poll_interval = poll_interval
        self.debounce_seconds = debounce_seconds

        # Callbacks
        self.on_conversion_start = on_conversion_start
        self.on_conversion_complete = on_conversion_complete
        self.on_conversion_error = on_conversion_error
        self.on_before_swap = on_before_swap
        self.on_after_swap = on_after_swap

        # State
        self._running = False
        self._thread: Optional[threading.Thread] = None
        self._last_modified: Optional[float] = None
        self._last_size: Optional[int] = None
        self._last_conversion: Optional[float] = None
        self._pending_conversion: bool = False
        self._change_detected_at: Optional[float] = None
        self._lock_retry_count: int = 0
        self._max_lock_retries: int = 30  # Max 30 retries * 2s poll = 60s max wait

        # Lock for thread-safe operations
        self._lock = threading.Lock()

    def _get_file_stats(self) -> tuple:
        """Get the modification time and size of the MDB file."""
        try:
            if self.mdb_path.exists():
                stat = self.mdb_path.stat()
                return stat.st_mtime, stat.st_size
        except (OSError, PermissionError) as e:
            logger.debug(f"Could not stat MDB file: {e}")
        return None, None

    def _is_mdb_available(self) -> bool:
        """
        Check if the MDB file is available (not locked by Designer).

        Tries to open the file with shared read access.
        Returns True if file can be read, False if locked.
        """
        try:
            # Try to open with shared read access
            # If Designer has exclusive lock, this will fail
            with open(self.mdb_path, 'rb') as f:
                # Try to read a small chunk
                f.read(100)
            return True
        except (PermissionError, IOError, OSError) as e:
            logger.debug(f"MDB file is locked: {e}")
            return False

    def _has_file_changed(self) -> bool:
        """Check if the MDB file has been modified."""
        mtime, size = self._get_file_stats()

        if mtime is None:
            return False

        # First run - initialize baseline
        if self._last_modified is None:
            self._last_modified = mtime
            self._last_size = size
            return False

        # Check if modified time or size changed
        changed = (mtime != self._last_modified) or (size != self._last_size)

        if changed:
            self._last_modified = mtime
            self._last_size = size

        return changed

    def _convert(self) -> bool:
        """
        Run the MDB to SQLite conversion using atomic swap.

        Uses temp file + rename to avoid gaps where SQLite is unavailable.
        Old SQLite remains available until new one is ready.

        Returns:
            True if conversion succeeded, False otherwise
        """
        try:
            logger.info("Starting MDB to SQLite conversion...")

            if self.on_conversion_start:
                self.on_conversion_start()

            # Import converter from same package
            from .converter import MdbToSqliteConverter

            # Create temp file path for atomic swap
            temp_path = self.sqlite_path.with_suffix('.sqlite.tmp')

            # Clean up any leftover temp file
            if temp_path.exists():
                try:
                    os.remove(temp_path)
                except PermissionError:
                    logger.warning(f"Could not remove old temp file: {temp_path}")

            # Run conversion to temp file (force=True to skip validation check)
            converter = MdbToSqliteConverter(
                str(self.mdb_path),
                str(temp_path)
            )
            converter.convert(force=True)

            # Atomic swap: rename temp to final
            # This is near-instantaneous, no gap where file is missing
            if self.sqlite_path.exists():
                # On Windows, need to remove target first
                backup_path = self.sqlite_path.with_suffix('.sqlite.old')
                # WAL mode creates additional files that must be cleaned up
                wal_path = Path(str(self.sqlite_path) + '-wal')
                shm_path = Path(str(self.sqlite_path) + '-shm')
                try:
                    # Signal MCP server to close database connection BEFORE swap
                    # This also checkpoints the WAL file
                    if self.on_before_swap:
                        logger.info("Calling on_before_swap callback...")
                        self.on_before_swap()
                        # Small delay to ensure connection is fully closed
                        time.sleep(0.1)

                    # Clean up WAL files from old database (after checkpoint)
                    # These must be removed before swap to avoid corruption
                    for wal_file in [wal_path, shm_path]:
                        if wal_file.exists():
                            try:
                                os.remove(wal_file)
                                logger.debug(f"Removed WAL file: {wal_file}")
                            except PermissionError:
                                logger.warning(f"Could not remove WAL file: {wal_file}")

                    # Move old to backup (instant)
                    if backup_path.exists():
                        os.remove(backup_path)
                    os.rename(self.sqlite_path, backup_path)
                    # Move new to final (instant)
                    os.rename(temp_path, self.sqlite_path)
                    # Remove backup
                    os.remove(backup_path)

                    # Signal MCP server that swap is complete, can reconnect
                    if self.on_after_swap:
                        logger.info("Calling on_after_swap callback...")
                        self.on_after_swap()

                except PermissionError as e:
                    logger.warning(f"SQLite file in use ({e}), will retry on next change")
                    # Signal reconnect even on failure so MCP server isn't stuck
                    if self.on_after_swap:
                        self.on_after_swap()
                    # Keep temp file, old file still works
                    return False
            else:
                # No existing file, just rename temp to final
                os.rename(temp_path, self.sqlite_path)

            self._last_conversion = time.time()
            logger.info(f"Conversion complete at {datetime.now().strftime('%H:%M:%S')}")

            if self.on_conversion_complete:
                self.on_conversion_complete()

            return True

        except Exception as e:
            logger.error(f"Conversion failed: {e}")
            if self.on_conversion_error:
                self.on_conversion_error(e)
            return False

    def _watch_loop(self):
        """Main watching loop (runs in background thread)."""
        logger.info(f"Started watching: {self.mdb_path}")
        logger.info(f"Poll interval: {self.poll_interval}s, Debounce: {self.debounce_seconds}s")

        # Initial conversion if SQLite doesn't exist
        if not self.sqlite_path.exists():
            logger.info("SQLite file not found, performing initial conversion...")
            # Wait for MDB to be available (max 60 seconds)
            for attempt in range(30):
                if self._is_mdb_available():
                    self._convert()
                    break
                else:
                    logger.info(f"MDB locked, waiting... (attempt {attempt + 1}/30)")
                    time.sleep(2)
            else:
                logger.warning("Could not access MDB file after 60 seconds, will retry later")

        while self._running:
            try:
                current_time = time.time()

                # Check for file changes
                if self._has_file_changed():
                    logger.info(f"Change detected in MDB file at {datetime.now().strftime('%H:%M:%S')}")
                    self._change_detected_at = current_time
                    self._pending_conversion = True

                # Handle debounced conversion
                if self._pending_conversion and self._change_detected_at:
                    time_since_change = current_time - self._change_detected_at

                    if time_since_change >= self.debounce_seconds:
                        # Check if MDB is available (not locked by Designer)
                        if self._is_mdb_available():
                            logger.info("Debounce period passed, MDB available, starting conversion...")
                            self._pending_conversion = False
                            self._change_detected_at = None
                            self._lock_retry_count = 0
                            self._convert()
                        elif self._lock_retry_count < self._max_lock_retries:
                            # MDB is locked, extend debounce and retry
                            self._lock_retry_count += 1
                            logger.info(f"MDB file is locked, waiting... (retry {self._lock_retry_count}/{self._max_lock_retries})")
                            self._change_detected_at = current_time  # Reset debounce timer
                        else:
                            # Max retries reached, give up this conversion
                            logger.warning(f"MDB file locked for too long ({self._max_lock_retries} retries), skipping conversion")
                            self._pending_conversion = False
                            self._change_detected_at = None
                            self._lock_retry_count = 0

            except Exception as e:
                logger.error(f"Error in watch loop: {e}")

            time.sleep(self.poll_interval)

        logger.info("Watcher stopped")

    def start(self, blocking: bool = False):
        """
        Start watching the MDB file.

        Args:
            blocking: If True, blocks the current thread. If False, runs in background.
        """
        if self._running:
            logger.warning("Watcher is already running")
            return

        if not self.mdb_path.exists():
            logger.warning(f"MDB file not found: {self.mdb_path}. Watcher will not start.")
            return

        self._running = True

        if blocking:
            self._watch_loop()
        else:
            self._thread = threading.Thread(target=self._watch_loop, daemon=True)
            self._thread.start()
            logger.info("Watcher started in background thread")

    def stop(self):
        """Stop watching the MDB file."""
        if not self._running:
            return

        logger.info("Stopping watcher...")
        self._running = False

        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=5.0)

    def force_conversion(self):
        """Manually trigger a conversion (useful for initial sync)."""
        logger.info("Manual conversion triggered")
        return self._convert()

    @property
    def is_running(self) -> bool:
        """Check if the watcher is currently running."""
        return self._running

    @property
    def last_conversion_time(self) -> Optional[datetime]:
        """Get the timestamp of the last successful conversion."""
        if self._last_conversion:
            return datetime.fromtimestamp(self._last_conversion)
        return None


class MdbWatcherService:
    """
    Service wrapper for running MdbWatcher with the MCP server.

    Integrates with the MCP server lifecycle and coordinates database
    connection refresh during file swaps.
    """

    _instance: Optional['MdbWatcherService'] = None

    def __init__(self, mdb_path: str, sqlite_path: str):
        """
        Initialize the watcher service.

        Args:
            mdb_path: Path to the MDB file to watch
            sqlite_path: Path where SQLite file will be created
        """
        self.mdb_path = mdb_path
        self.sqlite_path = sqlite_path
        self.watcher: Optional[MdbWatcher] = None
        self._conversion_count = 0
        self._on_before_swap: Optional[Callable] = None
        self._on_after_swap: Optional[Callable] = None

    def _on_conversion_complete(self):
        """Called when conversion completes."""
        self._conversion_count += 1
        logger.info(f"Total conversions this session: {self._conversion_count}")

    def _on_conversion_error(self, error: Exception):
        """Called when conversion fails."""
        logger.error(f"Conversion error: {error}")

    def set_swap_callbacks(
        self,
        on_before_swap: Optional[Callable] = None,
        on_after_swap: Optional[Callable] = None
    ):
        """
        Set callbacks for database file swap coordination.

        Args:
            on_before_swap: Called before file swap (close DB connections)
            on_after_swap: Called after file swap (reconnection allowed)
        """
        self._on_before_swap = on_before_swap
        self._on_after_swap = on_after_swap
        # Update watcher if already running
        if self.watcher:
            self.watcher.on_before_swap = on_before_swap
            self.watcher.on_after_swap = on_after_swap

    def start(self):
        """Start the watcher service."""
        if not os.path.exists(self.mdb_path):
            logger.warning(f"MDB file not found: {self.mdb_path}. Watcher disabled.")
            return

        self.watcher = MdbWatcher(
            mdb_path=self.mdb_path,
            sqlite_path=self.sqlite_path,
            poll_interval=2.0,
            debounce_seconds=3.0,
            on_conversion_complete=self._on_conversion_complete,
            on_conversion_error=self._on_conversion_error,
            on_before_swap=self._on_before_swap,
            on_after_swap=self._on_after_swap,
        )
        self.watcher.start(blocking=False)

    def stop(self):
        """Stop the watcher service."""
        if self.watcher:
            self.watcher.stop()

    @classmethod
    def get_instance(cls, mdb_path: str, sqlite_path: str) -> 'MdbWatcherService':
        """Get or create the singleton instance."""
        if cls._instance is None:
            cls._instance = cls(mdb_path, sqlite_path)
        return cls._instance

    @classmethod
    def reset_instance(cls):
        """Reset the singleton instance (for testing)."""
        if cls._instance and cls._instance.watcher:
            cls._instance.watcher.stop()
        cls._instance = None
