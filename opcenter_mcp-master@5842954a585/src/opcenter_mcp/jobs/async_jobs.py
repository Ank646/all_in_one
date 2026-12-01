"""
Async Job Manager for Long-Running MCP Operations

Implements the CREATE -> POLL -> RETRIEVE pattern for operations that
may take 1-5+ minutes to complete.

Usage:
    from ..jobs.async_jobs import job_manager

    # In your tool function:
    def my_long_running_tool(param1, param2):
        def task_func(update_progress, is_cancelled):
            # Do work...
            update_progress(50, "Halfway done")
            # More work...
            return {"result": "data"}

        job_id = job_manager.create_job(
            task_func,
            job_type="my_operation",
            metadata={"param1": param1}
        )
        return {"job_id": job_id, "status": "queued"}
"""

import threading
import uuid
import json
import os
from typing import Dict, Any, Callable, Optional, List
from datetime import datetime, timedelta
from dataclasses import dataclass, field
from enum import Enum
import traceback


class JobStatus(str, Enum):
    """Job status states."""
    QUEUED = "queued"
    RUNNING = "running"
    COMPLETED = "completed"
    FAILED = "failed"
    CANCELLED = "cancelled"


@dataclass
class Job:
    """Represents an async job."""
    job_id: str
    job_type: str
    status: JobStatus
    created_at: str
    started_at: Optional[str] = None
    completed_at: Optional[str] = None
    progress: int = 0  # 0-100
    progress_message: str = ""
    result: Optional[Any] = None
    error: Optional[str] = None
    metadata: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        """Convert to dictionary for JSON serialization."""
        return {
            "job_id": self.job_id,
            "job_type": self.job_type,
            "status": self.status.value,
            "created_at": self.created_at,
            "started_at": self.started_at,
            "completed_at": self.completed_at,
            "progress": self.progress,
            "progress_message": self.progress_message,
            "result": self.result,
            "error": self.error,
            "metadata": self.metadata
        }


class AsyncJobManager:
    """
    Manages long-running async jobs with CREATE -> POLL -> RETRIEVE pattern.

    Features:
    - Thread-safe job management
    - Progress reporting
    - Job persistence (optional)
    - Auto-cleanup of old jobs
    - Cancellation support
    """

    def __init__(
        self,
        persistence_file: Optional[str] = None,
        max_completed_jobs: int = 100,
        job_ttl_hours: int = 24
    ):
        """
        Initialize the job manager.

        Args:
            persistence_file: Path to JSON file for job persistence (optional)
            max_completed_jobs: Maximum completed jobs to keep in memory
            job_ttl_hours: Hours to keep completed jobs before cleanup
        """
        self._jobs: Dict[str, Job] = {}
        self._lock = threading.RLock()
        self._persistence_file = persistence_file
        self._max_completed_jobs = max_completed_jobs
        self._job_ttl_hours = job_ttl_hours
        self._cancel_flags: Dict[str, bool] = {}

        # Load persisted jobs if file exists
        if persistence_file:
            self._load_jobs()

    def create_job(
        self,
        task_func: Callable[[Callable[[int, str], None], Callable[[], bool]], Any],
        job_type: str,
        metadata: Optional[Dict[str, Any]] = None
    ) -> str:
        """
        CREATE phase: Start a new async job.

        Args:
            task_func: Function to run. Receives (update_progress, is_cancelled) callbacks.
            job_type: Type identifier for the job (e.g., "clf_generation", "export")
            metadata: Optional metadata to store with job

        Returns:
            job_id: Unique identifier for polling/retrieval
        """
        job_id = self._generate_job_id()

        job = Job(
            job_id=job_id,
            job_type=job_type,
            status=JobStatus.QUEUED,
            created_at=datetime.now().isoformat(),
            metadata=metadata or {}
        )

        with self._lock:
            self._jobs[job_id] = job
            self._cancel_flags[job_id] = False
            self._persist_jobs()

        # Start background thread
        thread = threading.Thread(
            target=self._run_job,
            args=(job_id, task_func),
            daemon=True
        )
        thread.start()

        return job_id

    def get_status(self, job_id: str) -> Optional[Dict[str, Any]]:
        """
        POLL phase: Get current job status.

        Args:
            job_id: The job identifier

        Returns:
            Job status dict or None if not found
        """
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None:
                return None

            # Return status without result (use get_result for that)
            status = job.to_dict()
            if job.status not in (JobStatus.COMPLETED, JobStatus.FAILED):
                status.pop("result", None)
                status.pop("error", None)
            return status

    def get_result(self, job_id: str, delete_after: bool = False) -> Optional[Dict[str, Any]]:
        """
        RETRIEVE phase: Get job result.

        Args:
            job_id: The job identifier
            delete_after: Remove job from memory after retrieval

        Returns:
            Full job dict including result, or None if not found
        """
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None:
                return None

            result = job.to_dict()

            if delete_after and job.status in (JobStatus.COMPLETED, JobStatus.FAILED, JobStatus.CANCELLED):
                del self._jobs[job_id]
                self._cancel_flags.pop(job_id, None)
                self._persist_jobs()

            return result

    def cancel_job(self, job_id: str) -> bool:
        """
        Cancel a running or queued job.

        Args:
            job_id: The job identifier

        Returns:
            True if cancellation was requested, False if job not found
        """
        with self._lock:
            if job_id not in self._jobs:
                return False

            job = self._jobs[job_id]
            if job.status in (JobStatus.QUEUED, JobStatus.RUNNING):
                self._cancel_flags[job_id] = True
                return True
            return False

    def list_jobs(
        self,
        job_type: Optional[str] = None,
        status: Optional[JobStatus] = None,
        limit: int = 50
    ) -> List[Dict[str, Any]]:
        """
        List all jobs, optionally filtered.

        Args:
            job_type: Filter by job type
            status: Filter by status
            limit: Maximum jobs to return

        Returns:
            List of job status dicts (without results)
        """
        with self._lock:
            jobs = list(self._jobs.values())

        # Apply filters
        if job_type:
            jobs = [j for j in jobs if j.job_type == job_type]
        if status:
            jobs = [j for j in jobs if j.status == status]

        # Sort by created_at descending
        jobs.sort(key=lambda j: j.created_at, reverse=True)

        # Return without results
        result = []
        for job in jobs[:limit]:
            status_dict = job.to_dict()
            status_dict.pop("result", None)
            result.append(status_dict)

        return result

    def cleanup_old_jobs(self) -> int:
        """
        Remove completed jobs older than TTL.

        Returns:
            Number of jobs cleaned up
        """
        cutoff = datetime.now() - timedelta(hours=self._job_ttl_hours)
        cutoff_str = cutoff.isoformat()
        cleaned = 0

        with self._lock:
            to_remove = []
            for job_id, job in self._jobs.items():
                if job.status in (JobStatus.COMPLETED, JobStatus.FAILED, JobStatus.CANCELLED):
                    if job.completed_at and job.completed_at < cutoff_str:
                        to_remove.append(job_id)

            for job_id in to_remove:
                del self._jobs[job_id]
                self._cancel_flags.pop(job_id, None)
                cleaned += 1

            if cleaned > 0:
                self._persist_jobs()

        return cleaned

    def _generate_job_id(self) -> str:
        """Generate a unique job ID."""
        return f"job_{uuid.uuid4().hex[:8]}"

    def _run_job(
        self,
        job_id: str,
        task_func: Callable[[Callable[[int, str], None], Callable[[], bool]], Any]
    ):
        """Background worker that runs the job."""

        def update_progress(percent: int, message: str = ""):
            """Callback for task to report progress."""
            with self._lock:
                if job_id in self._jobs:
                    self._jobs[job_id].progress = min(100, max(0, percent))
                    self._jobs[job_id].progress_message = message

        def is_cancelled() -> bool:
            """Check if job was cancelled."""
            return self._cancel_flags.get(job_id, False)

        # Update status to running
        with self._lock:
            if job_id not in self._jobs:
                return
            self._jobs[job_id].status = JobStatus.RUNNING
            self._jobs[job_id].started_at = datetime.now().isoformat()
            self._persist_jobs()

        try:
            # Check for cancellation before starting
            if is_cancelled():
                raise Exception("Job cancelled before starting")

            # Run the task - pass both update_progress and is_cancelled
            result = task_func(update_progress, is_cancelled)

            # Check for cancellation after completion
            if is_cancelled():
                raise Exception("Job cancelled")

            # Success
            with self._lock:
                if job_id in self._jobs:
                    self._jobs[job_id].status = JobStatus.COMPLETED
                    self._jobs[job_id].progress = 100
                    self._jobs[job_id].progress_message = "Completed"
                    self._jobs[job_id].result = result
                    self._jobs[job_id].completed_at = datetime.now().isoformat()
                    self._persist_jobs()

        except Exception as e:
            # Failure
            with self._lock:
                if job_id in self._jobs:
                    if is_cancelled():
                        self._jobs[job_id].status = JobStatus.CANCELLED
                        self._jobs[job_id].error = "Job was cancelled"
                    else:
                        self._jobs[job_id].status = JobStatus.FAILED
                        self._jobs[job_id].error = f"{str(e)}\n{traceback.format_exc()}"
                    self._jobs[job_id].completed_at = datetime.now().isoformat()
                    self._persist_jobs()

    def _persist_jobs(self):
        """Save jobs to persistence file."""
        if not self._persistence_file:
            return

        try:
            data = {
                job_id: job.to_dict()
                for job_id, job in self._jobs.items()
            }

            # Ensure directory exists
            os.makedirs(os.path.dirname(self._persistence_file) or '.', exist_ok=True)

            with open(self._persistence_file, 'w', encoding='utf-8') as f:
                json.dump(data, f, indent=2)
        except Exception:
            pass  # Silent fail for persistence

    def _load_jobs(self):
        """Load jobs from persistence file."""
        if not self._persistence_file or not os.path.exists(self._persistence_file):
            return

        try:
            with open(self._persistence_file, 'r', encoding='utf-8') as f:
                data = json.load(f)

            for job_id, job_data in data.items():
                # Convert status string back to enum
                job_data['status'] = JobStatus(job_data['status'])
                self._jobs[job_id] = Job(**{
                    k: v for k, v in job_data.items()
                    if k in Job.__dataclass_fields__
                })
        except Exception:
            pass  # Silent fail for loading


# Global job manager instance
# Use path relative to project root (data/jobs/async_jobs.json)
_project_root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
_persistence_path = os.path.join(_project_root, 'data', 'jobs', 'async_jobs.json')
job_manager = AsyncJobManager(persistence_file=_persistence_path)
