"""
Designer Import Module

Provides functionality to import generated XML files into Opcenter Designer
using the ImportMetaData.exe command-line utility.
"""

import ctypes
import logging
import os
import subprocess
import sys
from typing import Dict, Optional, Any

logger = logging.getLogger(__name__)


def get_short_path(long_path: str) -> str:
    """
    Convert a Windows path to DOS 8.3 short format.

    This is necessary because ImportMetaData.exe has issues with paths
    containing spaces when passed as command-line arguments.

    Args:
        long_path: The full Windows path (may contain spaces)

    Returns:
        The DOS 8.3 short path format, or original path if conversion fails
        or on non-Windows systems.
    """
    if sys.platform != 'win32':
        return long_path

    if not os.path.exists(long_path):
        logger.warning(f"Path does not exist, cannot convert to short path: {long_path}")
        return long_path

    try:
        # GetShortPathNameW returns the required buffer size
        buffer_size = ctypes.windll.kernel32.GetShortPathNameW(long_path, None, 0)
        if buffer_size == 0:
            logger.warning(f"GetShortPathNameW failed for: {long_path}")
            return long_path

        # Create buffer and get the short path
        buffer = ctypes.create_unicode_buffer(buffer_size)
        result = ctypes.windll.kernel32.GetShortPathNameW(long_path, buffer, buffer_size)

        if result == 0:
            logger.warning(f"GetShortPathNameW failed to convert: {long_path}")
            return long_path

        short_path = buffer.value
        if short_path != long_path:
            logger.debug(f"Converted path: {long_path} -> {short_path}")

        return short_path

    except Exception as e:
        logger.warning(f"Failed to convert to short path: {long_path}, error: {e}")
        return long_path


def import_xml_to_designer(
    xml_path: str,
    config: Dict[str, Any],
    timeout: int = 300
) -> Dict[str, Any]:
    """
    Execute ImportMetaData.exe to import an XML file into Opcenter Designer.

    The command format is:
    ImportMetaData.exe -username:<user> -password:<pass> -f:<xml_file> -backup:<backup.mdb> -si:<siteinfo.mdb>

    Important: Only data file paths (xml_path, backup_mdb, site_info_mdb) are
    converted to 8.3 format. The exe path is NOT converted as it causes issues.

    Args:
        xml_path: Path to the XML file to import
        config: Designer configuration dict with:
            - import_metadata_exe: Path to ImportMetaData.exe
            - username: Designer username
            - password: Designer password
            - backup_mdb: Path to Backup.mdb
            - site_info_mdb: Path to SiteInfo.mdb
        timeout: Timeout in seconds (default 300 = 5 minutes)

    Returns:
        Dictionary with:
        - success: Whether import succeeded
        - return_code: Process return code
        - stdout: Standard output
        - stderr: Standard error
        - message: Human-readable status message
    """
    result = {
        "success": False,
        "return_code": None,
        "stdout": "",
        "stderr": "",
        "message": "",
        "command": ""  # Will contain the sanitized command for debugging
    }

    # Validate configuration
    required_keys = ['import_metadata_exe', 'username', 'password', 'backup_mdb', 'site_info_mdb']
    missing = [k for k in required_keys if not config.get(k)]
    if missing:
        result["message"] = f"Missing required config keys: {', '.join(missing)}"
        return result

    exe_path = config['import_metadata_exe']
    username = config['username']
    password = config['password']
    backup_mdb = config['backup_mdb']
    site_info_mdb = config['site_info_mdb']

    # Validate paths exist
    if not os.path.exists(exe_path):
        result["message"] = f"ImportMetaData.exe not found: {exe_path}"
        return result

    if not os.path.exists(xml_path):
        result["message"] = f"XML file not found: {xml_path}"
        return result

    if not os.path.exists(backup_mdb):
        result["message"] = f"Backup.mdb not found: {backup_mdb}"
        return result

    if not os.path.exists(site_info_mdb):
        result["message"] = f"SiteInfo.mdb not found: {site_info_mdb}"
        return result

    # Convert data file paths to 8.3 format (NOT the exe path)
    xml_path_short = get_short_path(xml_path)
    backup_mdb_short = get_short_path(backup_mdb)
    site_info_mdb_short = get_short_path(site_info_mdb)

    # Build command as list - ImportMetaData.exe expects POSITIONAL arguments (no flags)
    # Order: exe, xml_file, username, password, backup_mdb, site_info_mdb
    cmd = [
        exe_path,
        xml_path_short,
        username,
        password,
        backup_mdb_short,
        site_info_mdb_short,
    ]

    # Build sanitized command for debugging (hide password)
    sanitized_cmd = f'"{exe_path}" "{xml_path_short}" {username} *** "{backup_mdb_short}" "{site_info_mdb_short}"'
    result["command"] = sanitized_cmd

    logger.info(f"Executing Designer import: {exe_path}")
    logger.info(f"XML file path: {xml_path} -> Short: {xml_path_short}")
    logger.info(f"XML file exists: {os.path.exists(xml_path)}")
    logger.info(f"Import command (sanitized): {sanitized_cmd}")

    try:
        process = subprocess.run(
            cmd,
            capture_output=True,
            text=True,
            timeout=timeout,
            cwd=os.path.dirname(exe_path)  # Run from exe directory
        )

        result["return_code"] = process.returncode
        result["stdout"] = process.stdout
        result["stderr"] = process.stderr

        if process.returncode == 0:
            result["success"] = True
            result["message"] = "Designer import completed successfully"
            logger.info("Designer import completed successfully")
        else:
            result["message"] = f"Designer import failed with return code {process.returncode}"
            logger.error(f"Designer import failed: return_code={process.returncode}, stderr={process.stderr}")

    except subprocess.TimeoutExpired:
        result["message"] = f"Designer import timed out after {timeout} seconds"
        logger.error(f"Designer import timed out after {timeout} seconds")

    except Exception as e:
        result["message"] = f"Designer import error: {str(e)}"
        logger.error(f"Designer import error: {e}")

    return result


def load_designer_config() -> Optional[Dict[str, Any]]:
    """
    Load designer configuration from settings.

    Returns:
        Configuration dict if all required values are present, None otherwise.
    """
    from .config import settings
    return settings.designer_config
