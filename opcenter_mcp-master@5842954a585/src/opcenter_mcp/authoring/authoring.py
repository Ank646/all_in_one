"""
Opcenter Authoring Tools

Tools for authoring CLFs with action-oriented interface:
- validate_clf: Validate CLF syntax
- add_clf_to_designer: Create Designer-importable XML file (sync)
- add_clf_to_designer_async: Create Designer-importable XML file (async for large CLFs)
- add_clfs_to_designer: Batch create Designer-importable XML file

These tools hide implementation details (XML generation) from the agent.
Auto-detects whether CLF exists and generates CREATE or MODIFY XML accordingly.
"""

import logging
import os
import shutil
import sqlite3
import tempfile
import time
from typing import Dict, List, Optional, Any, Callable
from datetime import datetime

from .validator import SyntaxValidator
from .xml_generator import CLFParserAndXMLGenerator
from ..jobs.async_jobs import job_manager
from ..config import settings
from ..designer_import import import_xml_to_designer

logger = logging.getLogger(__name__)


class CLFDatabaseHelper:
    """Helper class to query CLF data from the database for modify operations."""

    def __init__(self, db_path: str):
        self.db_path = db_path

    def clf_exists(self, clf_name: str) -> bool:
        """Check if a CLF exists in the database."""
        try:
            conn = sqlite3.connect(self.db_path)
            cursor = conn.cursor()
            cursor.execute("SELECT COUNT(*) FROM CLFDefinition WHERE CLFName = ?", (clf_name,))
            count = cursor.fetchone()[0]
            conn.close()
            return count > 0
        except Exception as e:
            logger.warning(f"Error checking if CLF exists: {e}")
            return False

    def resolve_map_id(self, map_id: str) -> str:
        """
        Resolve a numeric MapID to its map name from CDOMapDefinition.

        Args:
            map_id: The numeric MapID (e.g., "671088702")

        Returns:
            The map name if found, otherwise returns the original map_id
        """
        # Only try to resolve if it looks like a numeric ID
        if not map_id or not map_id.isdigit():
            return map_id

        try:
            conn = sqlite3.connect(self.db_path)
            cursor = conn.cursor()
            cursor.execute(
                "SELECT Name FROM CDOMapDefinition WHERE CDOMapID = ?",
                (int(map_id),)
            )
            row = cursor.fetchone()
            conn.close()

            if row and row[0]:
                return row[0]
            return map_id
        except Exception as e:
            logger.warning(f"Error resolving MapID {map_id}: {e}")
            return map_id

    def get_clf_functions(self, clf_name: str) -> Optional[List[Dict[str, Any]]]:
        """
        Get the function sequence for an existing CLF.

        Returns list of function data in format expected by xml_generator:
        [{'name': 'functionName', 'parameters': [{'name': 'ParamName', 'value': 'value'}, ...]}, ...]
        """
        try:
            conn = sqlite3.connect(self.db_path)
            conn.row_factory = sqlite3.Row
            cursor = conn.cursor()

            # Get CLF ID
            cursor.execute("SELECT CLFID FROM CLFDefinition WHERE CLFName = ?", (clf_name,))
            row = cursor.fetchone()
            if not row:
                conn.close()
                return None

            clf_id = row['CLFID']

            # Get function calls with parameters
            query = """
                SELECT DISTINCT
                    cf.Sequence as sequence,
                    cf.CLFFunctionID as clf_function_id,
                    f.Name as function_name,
                    fp.Name as param_name,
                    cp.ValueExpression as param_value,
                    fp.ParmNumber as param_order
                FROM CLFFunctions cf
                JOIN FunctionDefinition f ON cf.FunctionID = f.FunctionID
                LEFT JOIN CLFFunParm cp ON cf.CLFFunctionID = cp.CLFFunctionID
                LEFT JOIN FunParmDef fp ON cp.FunctionParmID = fp.FunctionParmID
                WHERE cf.CLFID = ?
                ORDER BY cf.Sequence, fp.ParmNumber
            """

            cursor.execute(query, (clf_id,))
            rows = cursor.fetchall()
            conn.close()

            if not rows:
                return []

            # Group by sequence to build function data
            functions_by_seq = {}
            for row in rows:
                seq = row['sequence']
                if seq not in functions_by_seq:
                    functions_by_seq[seq] = {
                        'name': row['function_name'],
                        'parameters': []
                    }
                if row['param_name']:
                    # Avoid duplicate parameters
                    param_names = [p['name'] for p in functions_by_seq[seq]['parameters']]
                    if row['param_name'] not in param_names:
                        raw_value = row['param_value'] or ''

                        # Resolve MapID to map name for mapex function
                        func_name = row['function_name']
                        param_name = row['param_name']
                        if func_name in ('mapex', 'map') and param_name == 'MapID':
                            raw_value = self.resolve_map_id(raw_value)

                        # Wrap value with outer quotes to match _generate_clf_code format
                        # This ensures consistent handling in create_clf_function_element
                        wrapped_value = f'"{raw_value}"'
                        functions_by_seq[seq]['parameters'].append({
                            'name': row['param_name'],
                            'value': wrapped_value
                        })

            # Convert to ordered list
            result = [functions_by_seq[seq] for seq in sorted(functions_by_seq.keys())]
            return result

        except Exception as e:
            logger.warning(f"Error getting CLF functions: {e}")
            return None


class CLFAuthoringTools:
    """
    Tools for CLF authoring with simple, action-oriented interface.

    The agent doesn't need to know about XML generation - it just
    validates CLFs and adds them to Designer.
    """

    def __init__(self, output_dir: Optional[str] = None):
        """
        Initialize the authoring tools.

        Args:
            output_dir: Default directory for output files.
                       If not specified, uses current working directory.
        """
        self._validator = SyntaxValidator()
        self._xml_generator = CLFParserAndXMLGenerator()
        self._output_dir = output_dir or os.getcwd()

    def validate_clf(self, clf_code: str) -> Dict[str, Any]:
        """
        Validate CLF code syntax.

        Use this to check CLF code before presenting to user or adding to Designer.

        Validates:
        - Function call syntax (ParameterName: "value" format)
        - Required and optional parameters for known functions
        - String quoting rules
        - Brace matching
        - Semicolon placement

        Args:
            clf_code: The CLF code to validate

        Returns:
            Dictionary with:
            - valid: Boolean - True if code passed validation
            - error_count: Number of errors found
            - warning_count: Number of warnings found
            - errors: List of error details (message, line, column)
            - warnings: List of warning details
            - summary: Human-readable validation summary
        """
        try:
            checker = self._validator.get_checker()
            errors, warnings = checker.validate_syntax(clf_code)
            summary = checker.format_results(errors, warnings)

            return {
                "valid": len(errors) == 0,
                "error_count": len(errors),
                "warning_count": len(warnings),
                "errors": [
                    {"message": e.message, "line": e.line, "column": e.column}
                    for e in errors
                ],
                "warnings": [
                    {"message": w.message, "line": w.line, "column": w.column}
                    for w in warnings
                ],
                "summary": summary
            }
        except Exception as e:
            return {
                "valid": False,
                "error_count": 1,
                "warning_count": 0,
                "errors": [{"message": str(e), "line": 0, "column": 0}],
                "warnings": [],
                "summary": f"Validation failed: {str(e)}"
            }

    def add_clf_to_designer(
        self,
        clf_code: str,
        clf_name: str,
        output_path: Optional[str] = None,
        clf_type: str = "UserFunctions",
        skip_validation: bool = False,
        skip_import: bool = False
    ) -> Dict[str, Any]:
        """
        Add a CLF to Designer by creating an importable XML file.

        This is the main tool for adding CLFs to the codebase. It:
        1. Validates the CLF syntax (unless skipped)
        2. Generates Designer-compatible XML
        3. Saves to a file ready for import
        4. Imports into Designer via ImportMetaData.exe (if configured and not skipped)

        When no output_path is specified and import succeeds, temp files are cleaned up.

        Args:
            clf_code: The CLF code to add
            clf_name: Name for the CLF (e.g., 'TI_MyCustomLogic')
            output_path: Where to save the XML file.
                        If not specified, saves to output_dir/[clf_name].xml
            clf_type: CLF type (default: UserFunctions)
                     Options: UserFunctions, ServiceProcessing, DataMethod
            skip_validation: Skip syntax validation (default: False, not recommended)
            skip_import: Skip Designer import even if configured (default: False)

        Returns:
            Dictionary with:
            - success: Whether the CLF was added successfully
            - file_path: Path to the generated XML file (if successful)
            - clf_name: The CLF name
            - validation: Validation result (if validation was run)
            - import_result: Designer import result (if import was attempted)
            - message: Status message
        """
        result = {
            "success": False,
            "file_path": None,
            "clf_name": clf_name,
            "validation": None,
            "import_result": None,
            "message": ""
        }

        # Check if we should use temp directory for import
        designer_config = settings.designer_config
        use_temp_dir = (output_path is None and designer_config is not None and not skip_import)
        temp_dir = None

        # Step 1: Validate (unless skipped)
        if not skip_validation:
            validation = self.validate_clf(clf_code)
            result["validation"] = validation

            if not validation["valid"]:
                result["message"] = f"CLF validation failed with {validation['error_count']} error(s). Fix errors before adding to Designer."
                return result

        # Step 2: Generate XML
        try:
            self._xml_generator.sequence_counter = 1
            clf_definitions = self._xml_generator.parse_clf_to_xml(clf_code, clf_name)
            full_xml = self._xml_generator.wrap_with_insite_metadata(clf_definitions)
            xml_string = self._xml_generator.format_xml(full_xml)
        except Exception as e:
            result["message"] = f"XML generation failed: {str(e)}"
            return result

        # Step 3: Save to file
        try:
            if use_temp_dir:
                # Use temp directory when import is configured and no output_path specified
                temp_dir = tempfile.mkdtemp(prefix="clf_import_")
                actual_output_path = os.path.join(temp_dir, f"{clf_name}.xml")
            elif output_path is None:
                actual_output_path = os.path.join(self._output_dir, f"{clf_name}.xml")
            else:
                actual_output_path = output_path

            # Ensure directory exists
            os.makedirs(os.path.dirname(actual_output_path) if os.path.dirname(actual_output_path) else '.', exist_ok=True)

            with open(actual_output_path, 'w', encoding='utf-8') as f:
                f.write(xml_string)

            result["success"] = True
            result["file_path"] = os.path.abspath(actual_output_path)

        except Exception as e:
            result["message"] = f"Failed to save XML file: {str(e)}"
            return result

        # Step 4: Import to Designer (if configured and not skipped)
        if designer_config is not None and not skip_import:
            logger.info(f"Attempting Designer import for CLF: {clf_name}")
            import_result = import_xml_to_designer(
                xml_path=result["file_path"],
                config=designer_config
            )
            result["import_result"] = import_result

            if import_result["success"]:
                result["message"] = f"CLF '{clf_name}' imported into Designer successfully"
                # Clean up temp directory on success
                if temp_dir is not None:
                    try:
                        shutil.rmtree(temp_dir)
                        result["file_path"] = None  # File was deleted
                        logger.info(f"Cleaned up temp directory: {temp_dir}")
                    except Exception as e:
                        logger.warning(f"Failed to clean up temp directory: {e}")
            else:
                result["message"] = f"CLF '{clf_name}' XML generated but Designer import failed: {import_result['message']}"
                # Keep temp files for debugging on failure
                if temp_dir is not None:
                    logger.warning(f"Keeping temp files for debugging: {temp_dir}")
        else:
            result["message"] = f"CLF '{clf_name}' ready for Designer import at: {result['file_path']}"

        return result

    def add_clfs_to_designer(
        self,
        clfs: List[Dict[str, str]],
        output_path: Optional[str] = None,
        skip_validation: bool = False,
        skip_import: bool = False
    ) -> Dict[str, Any]:
        """
        Add multiple CLFs to Designer in a single import file.

        Creates one XML file containing all CLFs for batch import, then
        imports into Opcenter Designer via ImportMetaData.exe (if configured).

        Auto-detects whether each CLF exists:
        - If CLF exists: generates MODIFY XML (with BaseCLFFunctions)
        - If CLF is new: generates CREATE XML

        When no output_path is specified and import succeeds, temp files are cleaned up.

        Args:
            clfs: List of CLF definitions, each with:
                  - name: CLF name (e.g., 'TI_CLF1')
                  - code: CLF code
            output_path: Where to save the XML file.
                        If not specified, saves to output_dir/batch_[timestamp].xml
            skip_validation: Skip syntax validation (default: False)
            skip_import: Skip Designer import even if configured (default: False)

        Returns:
            Dictionary with:
            - success: Whether all CLFs were added successfully
            - file_path: Path to the generated XML file
            - clf_count: Number of CLFs included
            - clf_names: List of CLF names
            - clf_modes: Dict mapping CLF name to mode (CREATE or MODIFY)
            - validation_results: Per-CLF validation results (if validation was run)
            - import_result: Designer import result (if import was attempted)
            - message: Status message
        """
        result = {
            "success": False,
            "file_path": None,
            "clf_count": 0,
            "clf_names": [],
            "clf_modes": {},
            "validation_results": {},
            "import_result": None,
            "message": ""
        }

        if not clfs:
            result["message"] = "No CLFs provided"
            return result

        # Check if we should use temp directory for import
        designer_config = settings.designer_config
        use_temp_dir = (output_path is None and designer_config is not None and not skip_import)
        temp_dir = None

        # Step 1: Validate all CLFs (unless skipped)
        if not skip_validation:
            all_valid = True
            for clf in clfs:
                clf_name = clf.get("name", "unnamed")
                clf_code = clf.get("code", "")
                validation = self.validate_clf(clf_code)
                result["validation_results"][clf_name] = validation
                if not validation["valid"]:
                    all_valid = False

            if not all_valid:
                failed = [name for name, v in result["validation_results"].items() if not v["valid"]]
                result["message"] = f"Validation failed for: {', '.join(failed)}. Fix errors before adding to Designer."
                return result

        # Step 2: Auto-detect existing CLFs and fetch their functions
        db_helper = CLFDatabaseHelper(settings.sqlite_path)
        clfs_with_mode = []
        create_count = 0
        modify_count = 0

        for clf in clfs:
            clf_name = clf.get("name", "unnamed")
            clf_code = clf.get("code", "")

            # Check if CLF exists in database
            existing_functions = None
            if db_helper.clf_exists(clf_name):
                existing_functions = db_helper.get_clf_functions(clf_name)
                result["clf_modes"][clf_name] = "MODIFY"
                modify_count += 1
                logger.info(f"CLF '{clf_name}' exists - will MODIFY")
            else:
                result["clf_modes"][clf_name] = "CREATE"
                create_count += 1
                logger.info(f"CLF '{clf_name}' is new - will CREATE")

            clfs_with_mode.append({
                "name": clf_name,
                "code": clf_code,
                "existing_functions": existing_functions
            })

        logger.info(f"CLF batch: {create_count} CREATE, {modify_count} MODIFY")

        # Step 3: Generate combined XML
        try:
            self._xml_generator.sequence_counter = 1
            self._xml_generator.temp_counter = 1
            clf_definitions = self._xml_generator.parse_multiple_clf_to_xml(clfs_with_mode)
            full_xml = self._xml_generator.wrap_with_insite_metadata(clf_definitions)
            xml_string = self._xml_generator.format_xml(full_xml)
        except Exception as e:
            result["message"] = f"XML generation failed: {str(e)}"
            return result

        # Step 3: Save to file
        try:
            timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")

            if use_temp_dir:
                # Use temp directory when import is configured and no output_path specified
                temp_dir = tempfile.mkdtemp(prefix="clf_batch_import_")
                actual_output_path = os.path.join(temp_dir, f"batch_{timestamp}.xml")
            elif output_path is None:
                actual_output_path = os.path.join(self._output_dir, f"batch_{timestamp}.xml")
            else:
                actual_output_path = output_path

            os.makedirs(os.path.dirname(actual_output_path) if os.path.dirname(actual_output_path) else '.', exist_ok=True)

            with open(actual_output_path, 'w', encoding='utf-8') as f:
                f.write(xml_string)

            result["success"] = True
            result["file_path"] = os.path.abspath(actual_output_path)
            result["clf_count"] = len(clfs)
            result["clf_names"] = [clf.get("name", f"CLF_{i+1}") for i, clf in enumerate(clfs)]

        except Exception as e:
            result["message"] = f"Failed to save XML file: {str(e)}"
            return result

        # Step 4: Import to Designer (if configured and not skipped)
        if designer_config is not None and not skip_import:
            logger.info(f"Attempting Designer import for {len(clfs)} CLF(s)")
            import_result = import_xml_to_designer(
                xml_path=result["file_path"],
                config=designer_config
            )
            result["import_result"] = import_result

            if import_result["success"]:
                mode_info = f"({create_count} CREATE, {modify_count} MODIFY)" if modify_count > 0 else ""
                result["message"] = f"{len(clfs)} CLF(s) imported into Designer successfully {mode_info}".strip()
                # Clean up temp directory on success
                if temp_dir is not None:
                    try:
                        shutil.rmtree(temp_dir)
                        result["file_path"] = None  # File was deleted
                        logger.info(f"Cleaned up temp directory: {temp_dir}")
                    except Exception as e:
                        logger.warning(f"Failed to clean up temp directory: {e}")
            else:
                result["message"] = f"{len(clfs)} CLF(s) XML generated but Designer import failed: {import_result['message']}"
                # Keep temp files for debugging on failure
                if temp_dir is not None:
                    logger.warning(f"Keeping temp files for debugging: {temp_dir}")
        else:
            mode_info = f"({create_count} CREATE, {modify_count} MODIFY)" if modify_count > 0 else ""
            result["message"] = f"{len(clfs)} CLF(s) ready for Designer import {mode_info} at: {result['file_path']}".strip()

        return result

    def add_clfs_to_designer_async(
        self,
        clfs: List[Dict[str, str]],
        output_path: Optional[str] = None,
        skip_validation: bool = False,
        skip_import: bool = False
    ) -> Dict[str, Any]:
        """
        Async version: Add multiple CLFs to Designer (returns job_id immediately).

        Use get_job_status() to poll, then get_job_result() when complete.

        Creates one XML file containing all CLFs for batch import, then
        imports into Opcenter Designer via ImportMetaData.exe (if configured).

        Auto-detects whether each CLF exists:
        - If CLF exists: generates MODIFY XML (with BaseCLFFunctions)
        - If CLF is new: generates CREATE XML

        Args:
            clfs: List of CLF definitions, each with:
                  - name: CLF name (e.g., 'TI_CLF1')
                  - code: CLF code
            output_path: Where to save the XML file.
                        If not specified, saves to temp directory for import
            skip_validation: Skip syntax validation (default: False)
            skip_import: Skip Designer import even if configured (default: False)

        Returns:
            Dictionary with:
            - job_id: Use this to poll status and retrieve result
            - status: "queued"
            - message: Instructions for next steps
        """
        # Capture parameters for the background task
        designer_config = settings.designer_config

        params = {
            "clfs": clfs,
            "output_path": output_path,
            "skip_validation": skip_validation,
            "skip_import": skip_import,
            "output_dir": self._output_dir,
            "designer_config": designer_config,
            "sqlite_path": settings.sqlite_path,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates batch CLF XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "clf_count": 0,
                "clf_names": [],
                "clf_modes": {},
                "validation_results": {},
                "import_result": None,
                "message": ""
            }

            clfs = params["clfs"]
            if not clfs:
                result["message"] = "No CLFs provided"
                return result

            # Check if we should use temp directory for import
            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None and not params["skip_import"])
            temp_dir = None

            # Step 1: Validate all CLFs (10-30%)
            update_progress(10, "Validating CLF syntax...")
            if is_cancelled():
                raise Exception("Cancelled")

            if not params["skip_validation"]:
                validator = SyntaxValidator()
                checker = validator.get_checker()
                all_valid = True
                for i, clf in enumerate(clfs):
                    clf_name = clf.get("name", "unnamed")
                    clf_code = clf.get("code", "")
                    errors, warnings = checker.validate_syntax(clf_code)
                    validation = {
                        "valid": len(errors) == 0,
                        "error_count": len(errors),
                        "warning_count": len(warnings),
                        "errors": [{"message": e.message, "line": e.line, "column": e.column} for e in errors],
                        "warnings": [{"message": w.message, "line": w.line, "column": w.column} for w in warnings],
                    }
                    result["validation_results"][clf_name] = validation
                    if not validation["valid"]:
                        all_valid = False

                    progress = 10 + int((i + 1) / len(clfs) * 20)
                    update_progress(progress, f"Validated {i + 1}/{len(clfs)} CLFs...")

                if not all_valid:
                    failed = [name for name, v in result["validation_results"].items() if not v["valid"]]
                    result["message"] = f"Validation failed for: {', '.join(failed)}. Fix errors before adding to Designer."
                    return result

            # Step 2: Auto-detect existing CLFs (30-50%)
            update_progress(35, "Checking existing CLFs...")
            if is_cancelled():
                raise Exception("Cancelled")

            db_helper = CLFDatabaseHelper(params["sqlite_path"])
            clfs_with_mode = []
            create_count = 0
            modify_count = 0

            for i, clf in enumerate(clfs):
                clf_name = clf.get("name", "unnamed")
                clf_code = clf.get("code", "")

                existing_functions = None
                if db_helper.clf_exists(clf_name):
                    existing_functions = db_helper.get_clf_functions(clf_name)
                    result["clf_modes"][clf_name] = "MODIFY"
                    modify_count += 1
                else:
                    result["clf_modes"][clf_name] = "CREATE"
                    create_count += 1

                clfs_with_mode.append({
                    "name": clf_name,
                    "code": clf_code,
                    "existing_functions": existing_functions
                })

                progress = 35 + int((i + 1) / len(clfs) * 15)
                update_progress(progress, f"Checked {i + 1}/{len(clfs)} CLFs...")

            # Step 3: Generate combined XML (50-70%)
            update_progress(55, "Generating combined XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            xml_generator = CLFParserAndXMLGenerator()
            xml_generator.sequence_counter = 1
            xml_generator.temp_counter = 1
            clf_definitions = xml_generator.parse_multiple_clf_to_xml(clfs_with_mode)
            full_xml = xml_generator.wrap_with_insite_metadata(clf_definitions)
            xml_string = xml_generator.format_xml(full_xml)

            # Step 4: Save to file (70%)
            update_progress(70, "Saving XML file...")
            if is_cancelled():
                raise Exception("Cancelled")

            timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")

            if use_temp_dir:
                temp_dir = tempfile.mkdtemp(prefix="clf_batch_import_")
                actual_output_path = os.path.join(temp_dir, f"batch_{timestamp}.xml")
            elif params["output_path"] is None:
                actual_output_path = os.path.join(params["output_dir"], f"batch_{timestamp}.xml")
            else:
                actual_output_path = params["output_path"]

            os.makedirs(os.path.dirname(actual_output_path) if os.path.dirname(actual_output_path) else '.', exist_ok=True)

            with open(actual_output_path, 'w', encoding='utf-8') as f:
                f.write(xml_string)

            result["success"] = True
            result["file_path"] = os.path.abspath(actual_output_path)
            result["clf_count"] = len(clfs)
            result["clf_names"] = [clf.get("name", f"CLF_{i+1}") for i, clf in enumerate(clfs)]

            # Step 5: Import to Designer (80-100%)
            if designer_config is not None and not params["skip_import"]:
                update_progress(80, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    mode_info = f"({create_count} CREATE, {modify_count} MODIFY)" if modify_count > 0 else ""
                    result["message"] = f"{len(clfs)} CLF(s) imported into Designer successfully {mode_info}".strip()
                    # Clean up temp directory on success
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["message"] = f"{len(clfs)} CLF(s) XML generated but Designer import failed: {import_result['message']}"
            else:
                mode_info = f"({create_count} CREATE, {modify_count} MODIFY)" if modify_count > 0 else ""
                result["message"] = f"{len(clfs)} CLF(s) ready for Designer import {mode_info}".strip()

            update_progress(100, "Complete")
            return result

        # Create the job and return immediately
        clf_names = [clf.get("name", "unnamed") for clf in clfs]
        job_id = job_manager.create_job(
            task_func,
            job_type="clf_batch_generation",
            metadata={"clf_count": len(clfs), "clf_names": clf_names}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"Batch CLF generation started for {len(clfs)} CLF(s). Use get_job_status('{job_id}') to check progress."
        }

    def add_clf_to_designer_async(
        self,
        clf_code: str,
        clf_name: str,
        output_path: Optional[str] = None,
        clf_type: str = "UserFunctions",
        skip_validation: bool = False,
        skip_import: bool = False
    ) -> Dict[str, Any]:
        """
        Async version: Add a CLF to Designer (returns job_id immediately).

        Use get_job_status() to poll, then get_job_result() when complete.

        This is for large CLFs or when you want non-blocking behavior.

        Args:
            clf_code: The CLF code to add
            clf_name: Name for the CLF
            output_path: Where to save the XML file
            clf_type: CLF type (default: UserFunctions)
            skip_validation: Skip syntax validation
            skip_import: Skip Designer import even if configured (default: False)

        Returns:
            Dictionary with:
            - job_id: Use this to poll status and retrieve result
            - status: "queued"
            - message: Instructions for next steps
        """
        # Capture parameters for the background task
        # Get designer config at job creation time (not execution time)
        designer_config = settings.designer_config

        params = {
            "clf_code": clf_code,
            "clf_name": clf_name,
            "output_path": output_path,
            "clf_type": clf_type,
            "skip_validation": skip_validation,
            "skip_import": skip_import,
            "output_dir": self._output_dir,
            "designer_config": designer_config,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates the CLF XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "clf_name": params["clf_name"],
                "validation": None,
                "import_result": None,
                "message": ""
            }

            # Check if we should use temp directory for import
            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None and not params["skip_import"])
            temp_dir = None

            # Step 1: Validate (10%)
            update_progress(10, "Validating CLF syntax...")
            if is_cancelled():
                raise Exception("Cancelled")

            if not params["skip_validation"]:
                validator = SyntaxValidator()
                checker = validator.get_checker()
                errors, warnings = checker.validate_syntax(params["clf_code"])
                validation = {
                    "valid": len(errors) == 0,
                    "error_count": len(errors),
                    "warning_count": len(warnings),
                    "errors": [{"message": e.message, "line": e.line, "column": e.column} for e in errors],
                    "warnings": [{"message": w.message, "line": w.line, "column": w.column} for w in warnings],
                }
                result["validation"] = validation

                if not validation["valid"]:
                    result["message"] = f"CLF validation failed with {validation['error_count']} error(s)"
                    return result

            # Step 2: Generate XML (40%)
            update_progress(40, "Generating Designer XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            xml_generator = CLFParserAndXMLGenerator()
            xml_generator.sequence_counter = 1
            clf_definitions = xml_generator.parse_clf_to_xml(params["clf_code"], params["clf_name"])
            full_xml = xml_generator.wrap_with_insite_metadata(clf_definitions)
            xml_string = xml_generator.format_xml(full_xml)

            # Step 3: Save to file (60%)
            update_progress(60, "Saving XML file...")
            if is_cancelled():
                raise Exception("Cancelled")

            if use_temp_dir:
                temp_dir = tempfile.mkdtemp(prefix="clf_import_")
                output = os.path.join(temp_dir, f"{params['clf_name']}.xml")
            elif params["output_path"] is None:
                output = os.path.join(params["output_dir"], f"{params['clf_name']}.xml")
            else:
                output = params["output_path"]

            os.makedirs(os.path.dirname(output) if os.path.dirname(output) else '.', exist_ok=True)

            with open(output, 'w', encoding='utf-8') as f:
                f.write(xml_string)

            result["success"] = True
            result["file_path"] = os.path.abspath(output)

            # Step 4: Import to Designer (90%)
            if designer_config is not None and not params["skip_import"]:
                update_progress(80, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["message"] = f"CLF '{params['clf_name']}' imported into Designer successfully"
                    # Clean up temp directory on success
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None  # File was deleted
                        except Exception:
                            pass
                else:
                    result["message"] = f"CLF '{params['clf_name']}' XML generated but Designer import failed: {import_result['message']}"
            else:
                result["message"] = f"CLF '{params['clf_name']}' ready for Designer import"

            update_progress(100, "Complete")
            return result

        # Create the job and return immediately
        job_id = job_manager.create_job(
            task_func,
            job_type="clf_generation",
            metadata={"clf_name": clf_name}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"CLF generation started. Use get_job_status('{job_id}') to check progress."
        }

    # =========================================================================
    # CDO/Field/Method Async Designer Tools
    # =========================================================================

    def add_cdo_to_designer_async(
        self,
        db_path: str,
        name: str,
        parent_cdo: str,
        description: Optional[str] = None,
        storage_category: Optional[str] = None,
        output_path: Optional[str] = None,
        create_new_table: Optional[bool] = None,
        is_abstract: bool = False,
    ) -> Dict[str, Any]:
        """
        Async: Add a new CDO to Designer by generating XML and importing.

        Uses async CREATE → POLL → RETRIEVE pattern.
        To add fields, use add_fields_to_designer after creating the CDO.

        Args:
            db_path: Path to InSiteSemi.sqlite database
            name: New CDO name (e.g., 'TI_MyCustomObject')
            parent_cdo: Parent CDO to subclass
            description: Description for the new CDO
            storage_category: Storage category for the CDO
            output_path: Where to save the XML file
            create_new_table: Whether to create a new table
            is_abstract: Whether the new CDO should be abstract

        Returns:
            Dictionary with job_id, status, and message
        """
        from ..xml_generator import generate_cdo_subclass_xml

        designer_config = settings.designer_config

        params = {
            "db_path": db_path,
            "name": name,
            "parent_cdo": parent_cdo,
            "description": description,
            "storage_category": storage_category,
            "output_path": output_path,
            "create_new_table": create_new_table,
            "is_abstract": is_abstract,
            "designer_config": designer_config,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates CDO XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "cdo_name": params["name"],
                "import_result": None,
                "message": ""
            }

            # Check if we should use temp directory for import
            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None)
            temp_dir = None

            # Step 1: Generate XML (50%)
            update_progress(30, "Generating CDO XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            try:
                actual_output_path = params["output_path"]
                if use_temp_dir:
                    temp_dir = tempfile.mkdtemp(prefix="cdo_import_")
                    actual_output_path = os.path.join(temp_dir, f"{params['name']}_import.xml")

                xml_result = generate_cdo_subclass_xml(
                    db_path=params["db_path"],
                    name=params["name"],
                    parent_cdo=params["parent_cdo"],
                    description=params["description"],
                    storage_category=params["storage_category"],
                    output_path=actual_output_path,
                    create_new_table=params["create_new_table"],
                    is_abstract=params["is_abstract"],
                )
                result["file_path"] = xml_result.get("file_path")
                result["summary"] = xml_result.get("summary")
            except Exception as e:
                result["message"] = f"XML generation failed: {str(e)}"
                return result

            update_progress(60, "XML generated successfully")

            # Step 2: Import to Designer (90%)
            if designer_config is not None:
                update_progress(70, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["success"] = True
                    result["message"] = f"CDO '{params['name']}' imported into Designer successfully"
                    # Clean up temp directory on success
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["success"] = True  # XML generation succeeded
                    result["message"] = f"CDO '{params['name']}' XML generated but Designer import failed: {import_result['message']}"
            else:
                result["success"] = True
                result["message"] = f"CDO '{params['name']}' XML generated. Designer import not configured."

            update_progress(100, "Complete")
            return result

        # Create the job and return immediately
        job_id = job_manager.create_job(
            task_func,
            job_type="cdo_generation",
            metadata={"cdo_name": name}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"CDO generation started. Use get_job_status('{job_id}') to check progress."
        }

    def add_fields_to_designer_async(
        self,
        db_path: str,
        target_cdo: str,
        fields: List[Dict[str, Any]],
        output_path: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Async: Add fields to a CDO by generating XML and importing to Designer.

        Uses async CREATE → POLL → RETRIEVE pattern.

        Args:
            db_path: Path to InSiteSemi.sqlite database
            target_cdo: Name of the CDO to add fields to
            fields: List of field configurations
            output_path: Where to save the XML file

        Returns:
            Dictionary with job_id, status, and message
        """
        from ..xml_generator import generate_field_xml

        designer_config = settings.designer_config

        params = {
            "db_path": db_path,
            "target_cdo": target_cdo,
            "fields": fields,
            "output_path": output_path,
            "designer_config": designer_config,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates field XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "target_cdo": params["target_cdo"],
                "import_result": None,
                "message": ""
            }

            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None)
            temp_dir = None

            # Step 1: Generate XML
            update_progress(30, "Generating field XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            try:
                actual_output_path = params["output_path"]
                if use_temp_dir:
                    temp_dir = tempfile.mkdtemp(prefix="field_import_")
                    actual_output_path = os.path.join(temp_dir, f"{params['target_cdo']}_add_fields.xml")

                xml_result = generate_field_xml(
                    db_path=params["db_path"],
                    target_cdo=params["target_cdo"],
                    fields=params["fields"],
                    output_path=actual_output_path,
                )
                result["file_path"] = xml_result.get("file_path")
                result["summary"] = xml_result.get("summary")
            except Exception as e:
                result["message"] = f"XML generation failed: {str(e)}"
                return result

            update_progress(60, "XML generated successfully")

            # Step 2: Import to Designer
            if designer_config is not None:
                update_progress(70, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["success"] = True
                    result["message"] = f"Fields added to '{params['target_cdo']}' and imported into Designer successfully"
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["success"] = True
                    result["message"] = f"Fields XML generated but Designer import failed: {import_result['message']}"
            else:
                result["success"] = True
                result["message"] = f"Fields XML for '{params['target_cdo']}' generated. Designer import not configured."

            update_progress(100, "Complete")
            return result

        job_id = job_manager.create_job(
            task_func,
            job_type="field_generation",
            metadata={"target_cdo": target_cdo, "field_count": len(fields)}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"Field generation started. Use get_job_status('{job_id}') to check progress."
        }

    def add_method_to_cdo_async(
        self,
        db_path: str,
        target_cdo: str,
        method_name: str,
        clf_code: str,
        event_type: str = 'UserDefinedCDOMethod',
        description: Optional[str] = None,
        output_path: Optional[str] = None,
        clf_name: Optional[str] = None,
        target_field: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Async: Add a method with CLF to a CDO or field by generating XML and importing to Designer.

        Uses async CREATE → POLL → RETRIEVE pattern.

        Args:
            db_path: Path to InSiteSemi.sqlite database
            target_cdo: Name of the CDO to add method to
            method_name: Name for the method
            clf_code: CLF code in text format
            event_type: Event type. For CDO-level: UserDefinedCDOMethod, AfterInitialize, etc.
                       For field-level: OnGetValue, SelectValuesEx, AfterUpdate, Validate, etc.
            description: Optional method description
            output_path: Where to save the XML file
            clf_name: CLF definition name (if different from method_name)
            target_field: If specified, adds method to this field instead of the CDO.

        Returns:
            Dictionary with job_id, status, and message
        """
        from ..xml_generator import generate_method_xml

        designer_config = settings.designer_config

        params = {
            "db_path": db_path,
            "target_cdo": target_cdo,
            "method_name": method_name,
            "clf_code": clf_code,
            "event_type": event_type,
            "description": description,
            "output_path": output_path,
            "designer_config": designer_config,
            "clf_name": clf_name,
            "target_field": target_field,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates method XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "method_name": params["method_name"],
                "target_cdo": params["target_cdo"],
                "import_result": None,
                "message": ""
            }

            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None)
            temp_dir = None

            # Step 1: Generate XML
            update_progress(30, "Generating method XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            try:
                actual_output_path = params["output_path"]
                if use_temp_dir:
                    temp_dir = tempfile.mkdtemp(prefix="method_import_")
                    if params["target_field"]:
                        actual_output_path = os.path.join(temp_dir, f"{params['target_cdo']}_{params['target_field']}_{params['event_type']}.xml")
                    else:
                        actual_output_path = os.path.join(temp_dir, f"{params['target_cdo']}_{params['method_name']}.xml")

                xml_result = generate_method_xml(
                    db_path=params["db_path"],
                    target_cdo=params["target_cdo"],
                    method_name=params["method_name"],
                    clf_code=params["clf_code"],
                    event_type=params["event_type"],
                    description=params["description"],
                    output_path=actual_output_path,
                    clf_name=params["clf_name"],
                    target_field=params["target_field"],
                )
                result["file_path"] = xml_result.get("file_path")
                result["summary"] = xml_result.get("summary")
                if params["target_field"]:
                    result["target_field"] = params["target_field"]
            except Exception as e:
                result["message"] = f"XML generation failed: {str(e)}"
                return result

            update_progress(60, "XML generated successfully")

            # Step 2: Import to Designer
            if designer_config is not None:
                update_progress(70, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["success"] = True
                    if params["target_field"]:
                        result["message"] = f"Method '{params['method_name']}' added to field '{params['target_field']}' on '{params['target_cdo']}' and imported into Designer successfully"
                    else:
                        result["message"] = f"Method '{params['method_name']}' added to '{params['target_cdo']}' and imported into Designer successfully"
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["success"] = True
                    result["message"] = f"Method XML generated but Designer import failed: {import_result['message']}"
            else:
                result["success"] = True
                result["message"] = f"Method '{params['method_name']}' XML generated. Designer import not configured."

            update_progress(100, "Complete")
            return result

        job_id = job_manager.create_job(
            task_func,
            job_type="method_generation",
            metadata={"target_cdo": target_cdo, "method_name": method_name}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"Method generation started. Use get_job_status('{job_id}') to check progress."
        }

    def add_field_modification_to_designer_async(
        self,
        db_path: str,
        target_cdo: str,
        field_modifications: List[Dict[str, Any]],
        output_path: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Async: Modify field attributes by generating XML and importing to Designer.

        Uses async CREATE → POLL → RETRIEVE pattern.

        Args:
            db_path: Path to InSiteSemi.sqlite database
            target_cdo: Name of the CDO containing the fields
            field_modifications: List of field modification configs
            output_path: Where to save the XML file

        Returns:
            Dictionary with job_id, status, and message
        """
        from ..xml_generator import generate_field_modification_xml

        designer_config = settings.designer_config

        params = {
            "db_path": db_path,
            "target_cdo": target_cdo,
            "field_modifications": field_modifications,
            "output_path": output_path,
            "designer_config": designer_config,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates field modification XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "target_cdo": params["target_cdo"],
                "import_result": None,
                "message": ""
            }

            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None)
            temp_dir = None

            # Step 1: Generate XML
            update_progress(30, "Generating field modification XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            try:
                actual_output_path = params["output_path"]
                if use_temp_dir:
                    temp_dir = tempfile.mkdtemp(prefix="field_mod_import_")
                    actual_output_path = os.path.join(temp_dir, f"{params['target_cdo']}_modify_fields.xml")

                xml_result = generate_field_modification_xml(
                    db_path=params["db_path"],
                    target_cdo=params["target_cdo"],
                    field_modifications=params["field_modifications"],
                    output_path=actual_output_path,
                )
                result["file_path"] = xml_result.get("file_path")
                result["summary"] = xml_result.get("summary")
            except Exception as e:
                result["message"] = f"XML generation failed: {str(e)}"
                return result

            update_progress(60, "XML generated successfully")

            # Step 2: Import to Designer
            if designer_config is not None:
                update_progress(70, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["success"] = True
                    result["message"] = f"Field modifications for '{params['target_cdo']}' imported into Designer successfully"
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["success"] = True
                    result["message"] = f"Field modification XML generated but Designer import failed: {import_result['message']}"
            else:
                result["success"] = True
                result["message"] = f"Field modification XML for '{params['target_cdo']}' generated. Designer import not configured."

            update_progress(100, "Complete")
            return result

        job_id = job_manager.create_job(
            task_func,
            job_type="field_modification",
            metadata={"target_cdo": target_cdo, "field_count": len(field_modifications)}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"Field modification started. Use get_job_status('{job_id}') to check progress."
        }

    def add_query_to_designer_async(
        self,
        name: str,
        query_text: str,
        action: str = 'Create',
        description: Optional[str] = None,
        query_type: str = "AdvancedQuery",
        query_category_id: int = 1,
        db_type: str = "Oracle",
        parameters: Optional[List[Dict[str, Any]]] = None,
        output_path: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Async: Add a query to Designer by generating XML and importing.

        Uses async CREATE → POLL → RETRIEVE pattern.

        Args:
            name: Query name (e.g., "TI_GetLotByName")
            query_text: SQL query text with parameters like ?paramName
            action: XML action - "Create" for new queries, "Import" for updating existing
            description: Query description (defaults to name)
            query_type: Query type (AdvancedQuery, SimpleQuery)
            query_category_id: Query category ID (1 = default)
            db_type: Database type for QueryText (Oracle, SQLServer)
            parameters: List of query parameters, each dict with:
                - name: Parameter name (e.g., "lot")
                - datatype: CPP data type (String, Integer, Boolean, Decimal, Timestamp, Object)
                - is_input: True if input parameter (default True)
                - is_list: True if list parameter (default False)
            output_path: Where to save the XML file

        Returns:
            Dictionary with job_id, status, and message
        """
        from ..xml_generator import generate_query_xml

        designer_config = settings.designer_config

        params = {
            "name": name,
            "query_text": query_text,
            "action": action,
            "description": description,
            "query_type": query_type,
            "query_category_id": query_category_id,
            "db_type": db_type,
            "parameters": parameters,
            "output_path": output_path,
            "designer_config": designer_config,
        }

        def task_func(
            update_progress: Callable[[int, str], None],
            is_cancelled: Callable[[], bool]
        ) -> Dict[str, Any]:
            """Background task that generates query XML and imports to Designer."""
            result = {
                "success": False,
                "file_path": None,
                "query_name": params["name"],
                "import_result": None,
                "message": ""
            }

            designer_config = params["designer_config"]
            use_temp_dir = (params["output_path"] is None and designer_config is not None)
            temp_dir = None

            # Step 1: Generate XML
            update_progress(30, "Generating query XML...")
            if is_cancelled():
                raise Exception("Cancelled")

            try:
                actual_output_path = params["output_path"]
                if use_temp_dir:
                    temp_dir = tempfile.mkdtemp(prefix="query_import_")
                    actual_output_path = os.path.join(temp_dir, f"{params['name']}_query.xml")

                xml_result = generate_query_xml(
                    name=params["name"],
                    query_text=params["query_text"],
                    action=params["action"],
                    description=params["description"],
                    query_type=params["query_type"],
                    query_category_id=params["query_category_id"],
                    db_type=params["db_type"],
                    parameters=params["parameters"],
                    output_path=actual_output_path,
                )
                result["file_path"] = xml_result.get("file_path")
                result["summary"] = xml_result.get("summary")
            except Exception as e:
                result["message"] = f"XML generation failed: {str(e)}"
                return result

            update_progress(60, "XML generated successfully")

            # Step 2: Import to Designer
            if designer_config is not None:
                update_progress(70, "Importing to Designer...")
                if is_cancelled():
                    raise Exception("Cancelled")

                import_result = import_xml_to_designer(
                    xml_path=result["file_path"],
                    config=designer_config
                )
                result["import_result"] = import_result

                if import_result["success"]:
                    result["success"] = True
                    result["message"] = f"Query '{params['name']}' imported into Designer successfully"
                    if temp_dir is not None:
                        try:
                            shutil.rmtree(temp_dir)
                            result["file_path"] = None
                        except Exception:
                            pass
                else:
                    result["success"] = True
                    result["message"] = f"Query XML generated but Designer import failed: {import_result['message']}"
            else:
                result["success"] = True
                result["message"] = f"Query '{params['name']}' XML generated. Designer import not configured."

            update_progress(100, "Complete")
            return result

        job_id = job_manager.create_job(
            task_func,
            job_type="query_generation",
            metadata={"query_name": name, "action": action}
        )

        return {
            "job_id": job_id,
            "status": "queued",
            "message": f"Query generation started. Use get_job_status('{job_id}') to check progress."
        }
