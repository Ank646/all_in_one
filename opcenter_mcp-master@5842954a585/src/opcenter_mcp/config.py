"""
Configuration management for Opcenter MCP Server.

Loads settings from config/settings.json and provides access to configuration values.
"""

import os
import json
from pathlib import Path
from typing import Optional, Dict, Any

# Project root directory
PROJECT_ROOT = Path(__file__).parent.parent.parent

# Config file path
CONFIG_FILE = PROJECT_ROOT / "config" / "settings.json"


class Settings:
    """
    Singleton settings class that loads configuration from settings.json.
    """

    _instance: Optional['Settings'] = None
    _config: Dict[str, Any] = {}

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super().__new__(cls)
            cls._instance._load_config()
        return cls._instance

    def _load_config(self):
        """Load configuration from settings.json."""
        if CONFIG_FILE.exists():
            with open(CONFIG_FILE, 'r') as f:
                self._config = json.load(f)
        else:
            self._config = {}

    def reload(self):
        """Reload configuration from file."""
        self._load_config()

    def _resolve_path(self, path: str) -> str:
        """Resolve a path relative to project root."""
        if path and not os.path.isabs(path):
            return str(PROJECT_ROOT / path)
        return path

    # Database settings
    @property
    def sqlite_path(self) -> str:
        """Get SQLite database path."""
        path = self._config.get('database', {}).get('sqlite_path', 'data/database/InSiteSemi.sqlite')
        return self._resolve_path(path)

    @property
    def mdb_path(self) -> Optional[str]:
        """Get MDB database path (for Designer sync)."""
        path = self._config.get('database', {}).get('mdb_path')
        if path:
            return self._resolve_path(path)
        return None

    @property
    def enable_watcher(self) -> bool:
        """Check if MDB watcher is enabled."""
        return self._config.get('database', {}).get('enable_watcher', True)

    # Output settings
    @property
    def output_path(self) -> str:
        """Get output directory path."""
        path = self._config.get('output', {}).get('path', 'output')
        return self._resolve_path(path)

    # Jobs settings
    @property
    def jobs_path(self) -> str:
        """Get async jobs file path."""
        path = self._config.get('jobs', {}).get('path', 'data/jobs/async_jobs.json')
        return self._resolve_path(path)

    # Designer import settings
    @property
    def designer_import_exe(self) -> Optional[str]:
        """Get path to ImportMetaData.exe."""
        path = self._config.get('designer', {}).get('import_metadata_exe')
        if path:
            return self._resolve_path(path)
        return None

    @property
    def designer_username(self) -> Optional[str]:
        """Get Designer username."""
        return self._config.get('designer', {}).get('username')

    @property
    def designer_password(self) -> Optional[str]:
        """Get Designer password."""
        return self._config.get('designer', {}).get('password')

    @property
    def designer_backup_mdb(self) -> Optional[str]:
        """Get path to Backup.mdb."""
        path = self._config.get('designer', {}).get('backup_mdb')
        if path:
            return self._resolve_path(path)
        return None

    @property
    def designer_site_info_mdb(self) -> Optional[str]:
        """Get path to SiteInfo.mdb."""
        path = self._config.get('designer', {}).get('site_info_mdb')
        if path:
            return self._resolve_path(path)
        return None

    # Tool group settings
    @property
    def tool_groups(self) -> Dict[str, bool]:
        """Get tool group enable/disable settings."""
        return self._config.get("tool_groups", {})

    def is_group_enabled(self, group_name: str) -> bool:
        """
        Check if a tool group is enabled.

        Groups default to True if not specified in config.
        This ensures backwards compatibility - all tools enabled by default.

        Args:
            group_name: Name of the tool group (e.g., 'designer', 'api')

        Returns:
            True if group is enabled, False otherwise
        """
        return self.tool_groups.get(group_name, True)

    @property
    def designer_config(self) -> Optional[Dict[str, Any]]:
        """
        Get full designer configuration dict.

        Returns None if not all required values are configured.
        This allows tools to check if designer import is available.
        """
        exe = self.designer_import_exe
        username = self.designer_username
        password = self.designer_password
        backup = self.designer_backup_mdb
        site_info = self.designer_site_info_mdb

        # Return None if any required field is missing
        if not all([exe, username, password, backup, site_info]):
            return None

        return {
            'import_metadata_exe': exe,
            'username': username,
            'password': password,
            'backup_mdb': backup,
            'site_info_mdb': site_info,
        }


# Global settings instance
settings = Settings()
