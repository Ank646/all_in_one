"""
CLF XML Generator for Opcenter MCP Server.

Generates Designer-compatible XML from CLF code for import into Opcenter Designer.
"""

import re
import time
from lxml.etree import Element, SubElement, tostring
from lxml import etree


# Simple logger fallback
class _DummyLogger:
    def info(self, msg, *args, **kwargs): pass
    def debug(self, msg, *args, **kwargs): pass
    def warning(self, msg, *args, **kwargs): pass
    def error(self, msg, *args, **kwargs): pass
    def exception(self, msg, *args, **kwargs): pass

xml_generator_logger = _DummyLogger()

def dual_log(logger, level, msg): pass
def log_function_entry(logger, func, **kwargs): pass
def log_function_exit(logger, func, result=None, execution_time=None): pass
def log_error(logger, func, error, **context): pass


class CLFParserAndXMLGenerator:
    def __init__(self):
        log_function_entry(xml_generator_logger, "__init__")

        self.sequence_counter = 1
        self.temp_counter = 1  # Initialize TEMP counter

        xml_generator_logger.info("CLF Parser and XML Generator initialized")
        dual_log(xml_generator_logger, "INFO", "XML Generator initialized")

    def parse_function_call(self, line):
        """Parse any function call generically"""
        line = line.strip()

        # Handle simple keywords (like 'break')
        if re.match(r'^\w+$', line):
            return {
                'name': line,
                'parameters': []
            }

        # Handle braces
        if line in ['{', '}']:
            return {
                'name': line,
                'parameters': []
            }

        # Handle function calls with parameters
        match = re.match(r'(\w+)\((.*)\)', line)
        if not match:
            return None

        func_name = match.group(1)
        params_str = match.group(2).strip()

        # Parse parameters
        parameters = []
        if params_str:
            # Split by comma, handling nested parentheses
            param_parts = self.split_parameters(params_str)

            for param in param_parts:
                param = param.strip()
                if ':' in param:
                    # Named parameter (Name:Value)
                    name, value = param.split(':', 1)
                    parameters.append({
                        'name': name.strip(),
                        'value': value.strip()
                    })
                else:
                    # Positional parameter - create generic name
                    parameters.append({
                        'name': f'Param{len(parameters) + 1}',
                        'value': param
                    })

        return {
            'name': func_name,
            'parameters': parameters
        }

    def split_parameters(self, params_str):
        """Split parameters by comma, respecting parentheses and quote nesting"""
        parameters = []
        current_param = ""
        paren_count = 0
        in_quotes = False

        for i, char in enumerate(params_str):
            # Track quote state (toggle on unescaped quotes)
            if char == '"' and (i == 0 or params_str[i-1] != '\\'):
                in_quotes = not in_quotes

            # Only split on comma if not inside parentheses or quotes
            if char == ',' and paren_count == 0 and not in_quotes:
                if current_param.strip():
                    parameters.append(current_param.strip())
                current_param = ""
            else:
                if char == '(' and not in_quotes:
                    paren_count += 1
                elif char == ')' and not in_quotes:
                    paren_count -= 1
                current_param += char

        # Add the last parameter
        if current_param.strip():
            parameters.append(current_param.strip())

        return parameters

    def create_clf_function_element(self, func_data):
        """Create CLFFunction XML element"""
        clf_function = Element('CLFFunction')
        clf_function.set('Action', 'Create')
        clf_function.set('Name', func_data['name'])

        attributes = SubElement(clf_function, 'Attributes')

        # Sequence
        sequence = SubElement(attributes, 'Sequence')
        sequence.text = str(self.sequence_counter)
        self.sequence_counter += 1

        # IsActive
        is_active = SubElement(attributes, 'IsActive')
        is_active.text = 'True'

        # Function Parameters
        func_params = SubElement(attributes, 'FunctionParameters')

        for param in func_data['parameters']:
            if param['name'] != "None":
                func_param = SubElement(func_params, 'FunctionParameter')
                func_param.set('Action', 'Create')
                func_param.set('Name', param['name'])

                param_attrs = SubElement(func_param, 'Attributes')

                # Value with CDATA
                value_elem = SubElement(param_attrs, 'Value')
                value = param['value']
                # First unescape: \" → " (from pseudo-code JSON serialization)
                value = value.replace('\\"', '"')
                # Then strip only the OUTER syntax quotes (CLF display wrapper)
                if value.startswith('"') and value.endswith('"'):
                    value = value[1:-1]
                value_elem.text = etree.CDATA(value)

                # DynamicParm
                dynamic_parm = SubElement(param_attrs, 'DynamicParm')
                dynamic_parm.text = 'False'

        return clf_function

    def parse_clf_to_xml(self, code, clf_name=None, existing_functions=None):
        """
        Main parsing function.

        Args:
            code: New CLF code
            clf_name: CLF name
            existing_functions: List of existing function data (for MODIFY mode).
                               If provided, generates Import XML with BaseCLFFunctions.
                               If None, generates Create XML (new CLF).
        """
        start_time = time.time()
        log_function_entry(xml_generator_logger, "parse_clf_to_xml",
                          code_length=len(code), clf_name=clf_name)

        try:
            is_modify_mode = existing_functions is not None
            mode_str = "MODIFY" if is_modify_mode else "CREATE"
            xml_generator_logger.info(f"Starting CLF to XML conversion ({mode_str}) for: {clf_name or 'unnamed CLF'}")
            xml_generator_logger.debug(f"Input code length: {len(code)} characters")

            formatted_code_content, extracted_clf_name = self.format_and_extract_function(code)
            lines = [line.strip() for line in formatted_code_content.strip().split('\n') if line.strip()]

            xml_generator_logger.debug(f"Formatted code into {len(lines)} lines")

            if not clf_name:
                clf_name = f"TEMP{self.temp_counter}"
                xml_generator_logger.debug(f"Generated temporary CLF name: {clf_name}")
                self.temp_counter += 1

            xml_generator_logger.info(f"Processing CLF: {clf_name}")

            # Create root elements
            clf_definitions = Element('CLFDefinitions')

            clf_definition = SubElement(clf_definitions, 'CLFDefinition')

            if is_modify_mode:
                # MODIFY mode: Action="Import", empty Attributes
                clf_definition.set('Action', 'Import')
                clf_definition.set('Name', clf_name)

                # Empty Attributes section for modify
                attrs = SubElement(clf_definition, 'Attributes')
                # Leave empty - Designer doesn't need attributes for modify
            else:
                # CREATE mode: Action="Create", full Attributes
                clf_definition.set('Action', 'Create')
                clf_definition.set('Name', clf_name)

                # Attributes section
                attrs = SubElement(clf_definition, 'Attributes')

                clf_name_elem = SubElement(attrs, 'CLFName')
                clf_name_elem.text = clf_name

                clf_desc = SubElement(attrs, 'CLFDescription')
                clf_desc.text = clf_name

                clf_type = SubElement(attrs, 'CLFType')
                type_name = SubElement(clf_type, 'Name')
                type_name.text = 'UserFunctions'

                visibility = SubElement(attrs, 'Visibility')
                visibility.text = 'Basic'

                feature_membership = SubElement(attrs, 'FeatureMembership')
                feature_membership.text = 'Base'

            # CLFFunctions section
            clf_functions = SubElement(clf_definition, 'CLFFunctions')

            # For MODIFY mode, add BaseCLFFunctions first
            if is_modify_mode and existing_functions:
                base_clf_functions = SubElement(clf_functions, 'BaseCLFFunctions')
                self.sequence_counter = 1
                for func_data in existing_functions:
                    clf_func = self.create_clf_function_element(func_data)
                    base_clf_functions.append(clf_func)
                xml_generator_logger.debug(f"Added {len(existing_functions)} BaseCLFFunctions")

            # NewCLFFunctions (for both modes)
            new_clf_functions = SubElement(clf_functions, 'NewCLFFunctions')

            # Reset sequence counter for new functions
            self.sequence_counter = 1

            xml_generator_logger.debug(f"Processing {len(lines)} function calls")

            # Parse each line
            function_count = 0
            for line in lines:
                func_data = self.parse_function_call(line)
                if func_data:
                    clf_func = self.create_clf_function_element(func_data)
                    new_clf_functions.append(clf_func)
                    function_count += 1
                    xml_generator_logger.debug(f"Processed function: {func_data['name']}")

            execution_time = time.time() - start_time
            xml_generator_logger.info(f"CLF to XML conversion completed ({mode_str}): {function_count} functions processed")

            log_function_exit(xml_generator_logger, "parse_clf_to_xml",
                            result=f"CLF: {clf_name}, Functions: {function_count}, Mode: {mode_str}",
                            execution_time=execution_time)

            dual_log(xml_generator_logger, "INFO", f"Generated XML for CLF: {clf_name} ({mode_str})")
            return clf_definitions

        except Exception as e:
            execution_time = time.time() - start_time
            log_error(xml_generator_logger, "parse_clf_to_xml", e,
                     clf_name=clf_name, code_length=len(code), execution_time=execution_time)
            dual_log(xml_generator_logger, "ERROR", f"Failed to convert CLF to XML: {str(e)}")
            raise

    def format_xml(self, element):
        """Format XML with proper indentation"""
        return etree.tostring(element, pretty_print=True, encoding='unicode')


    def format_and_extract_function(self, code):
        """Format code correctly and extract function name and logic"""

        # Step 1: Extract function name
        clf_name = None
        function_match = re.search(r'public\s+void\s+(\w+)\s*\(\s*\)', code)
        function_content = ""
        if function_match:
            clf_name = function_match.group(1)

            # Step 2: Extract content between outermost braces
            function_content = self.extract_function_body(code)

        else:
            function_content = code

        # Step 3: Format the content properly
        formatted_lines = self.format_workflow_code(function_content)
        return formatted_lines, clf_name

    def extract_function_body(self, code):
        """Extract the content between the outermost function braces"""

        # Find the first opening brace
        brace_start = code.find('{')
        if brace_start == -1:
            return ""

        # Find the matching closing brace
        brace_count = 0
        for i in range(brace_start, len(code)):
            if code[i] == '{':
                brace_count += 1
            elif code[i] == '}':
                brace_count -= 1
                if brace_count == 0:
                    # Extract content between braces
                    return code[brace_start + 1:i].strip()

        # If no matching brace found, return content after first brace
        return code[brace_start + 1:].strip()

    def format_workflow_code(self, code_string):
        """
        Generic formatter for workflow code that:
        - Moves opening braces to new lines with proper indentation
        - Converts multi-line function calls to single lines
        - Maintains consistent spacing and formatting
        - Works with any function names
        """

        def format_single_line_function(match):
            """Helper function to format multi-line function calls into single lines"""
            func_name = match.group(1)
            params_content = match.group(2)

            # Remove extra whitespace and newlines from parameters
            params_clean = re.sub(r'\s*\n\s*', '', params_content.strip())
            params_clean = re.sub(r'\s*,\s*', ',', params_clean)
            params_clean = re.sub(r':\s*', ': ', params_clean)

            return f"{func_name}({params_clean});"

        def process_lines(text):
            """Process each line and apply formatting rules"""
            lines = text.split('\n')
            formatted_lines = []
            indent_level = 0

            for line in lines:
                stripped = line.strip()

                if not stripped:
                    formatted_lines.append('')
                    continue

                # Handle closing braces
                if stripped == '}':
                    indent_level = max(0, indent_level - 1)
                    formatted_lines.append('    ' * indent_level + '}')
                    continue

                # Check if line ends with opening brace (indicates block start)
                if stripped.endswith('{'):
                    # Split at the brace - keep the statement, move brace to next line
                    statement = stripped[:-1].rstrip()

                    # Add semicolon if it's a control structure (contains parentheses)
                    if '(' in statement and ')' in statement:
                        statement += ';'

                    formatted_lines.append('    ' * indent_level + statement)
                    formatted_lines.append('    ' * indent_level + '{')
                    indent_level += 1
                    continue

                # Regular line - apply current indentation
                formatted_lines.append('    ' * indent_level + stripped)

            return '\n'.join(formatted_lines)

        # Step 1: Convert multi-line function calls to single line
        # Pattern matches: function_name( ... parameters spanning multiple lines ... );
        multi_line_pattern = r'(\w+(?:\w*Ex)?)\(\s*\n((?:[^();]|;(?!\s*\)))*?)\s*\);'

        def replace_multiline_func(match):
            func_name = match.group(1)
            params = match.group(2)

            # Clean up parameters - remove newlines and extra spaces
            params_clean = re.sub(r'\s*\n\s*', '', params.strip())
            params_clean = re.sub(r'\s*,\s*', ',', params_clean)
            params_clean = re.sub(r':\s*', ': ', params_clean)

            return f"{func_name}({params_clean});"

        # Apply the multi-line to single-line conversion
        code_string = re.sub(multi_line_pattern, replace_multiline_func, code_string, flags=re.MULTILINE | re.DOTALL)

        # Step 2: Process line structure and indentation
        code_string = process_lines(code_string)

        # Step 3: Clean up excessive blank lines
        code_string = re.sub(r'\n\s*\n\s*\n+', '\n\n', code_string)

        return code_string.strip()

    def parse_multiple_clf_to_xml(self, clfs: list):
        """
        Parse multiple CLFs and append their XMLs into a single root.

        Each CLF in the list can have:
        - name: CLF name
        - code: New CLF code
        - existing_functions: (optional) List of existing function data for MODIFY mode
        """
        start_time = time.time()
        log_function_entry(xml_generator_logger, "parse_multiple_clf_to_xml", clf_count=len(clfs))

        try:
            xml_generator_logger.info(f"Starting batch XML generation for {len(clfs)} CLFs")

            root = Element('CLFDefinitions')

            processed_count = 0
            create_count = 0
            modify_count = 0

            for i, clf in enumerate(clfs, 1):
                clf_name = clf.get("name", f"CLF_{i}")
                existing_functions = clf.get("existing_functions")
                mode = "MODIFY" if existing_functions else "CREATE"
                xml_generator_logger.debug(f"Processing CLF {i}/{len(clfs)}: {clf_name} ({mode})")

                clf_xml = self.parse_clf_to_xml(clf["code"], clf["name"], existing_functions)
                for clf_definition in clf_xml:
                    root.append(clf_definition)
                processed_count += 1

                if existing_functions:
                    modify_count += 1
                else:
                    create_count += 1

            execution_time = time.time() - start_time
            xml_generator_logger.info(f"Batch XML generation completed: {processed_count} CLFs ({create_count} CREATE, {modify_count} MODIFY)")

            log_function_exit(xml_generator_logger, "parse_multiple_clf_to_xml",
                            result=f"Processed {processed_count} CLFs",
                            execution_time=execution_time)

            dual_log(xml_generator_logger, "INFO", f"Generated batch XML for {processed_count} CLFs")
            return root

        except Exception as e:
            execution_time = time.time() - start_time
            log_error(xml_generator_logger, "parse_multiple_clf_to_xml", e,
                     clf_count=len(clfs), execution_time=execution_time)
            dual_log(xml_generator_logger, "ERROR", f"Failed to generate batch XML: {str(e)}")
            raise

    def wrap_with_insite_metadata(self, clf_definitions):
        """Wrap the CLFDefinitions with InSiteMetaData structure"""
        insite_metadata = Element('InSiteMetaData')

        # Header
        header = SubElement(insite_metadata, 'Header')

        version = SubElement(header, 'Version')
        version.text = '1.0'

        defaults = SubElement(header, 'Defaults')

        expected_values = SubElement(defaults, 'ExpectedValues')

        action_if_different = SubElement(expected_values, 'ActionIfDifferent')
        action_if_different.text = 'Prompt'

        action_if_different_desc = SubElement(expected_values, 'ActionIfDifferentForDescriptions')
        action_if_different_desc.text = 'Accept'

        action_if_different_query = SubElement(expected_values, 'ActionIfDifferentForQueryText')
        action_if_different_query.text = 'Prompt'

        action_if_different_label = SubElement(expected_values, 'ActionIfDifferentForLabelText')
        action_if_different_label.text = 'Prompt'

        label_processing = SubElement(defaults, 'LabelProcessing')

        assign_ids = SubElement(label_processing, 'AssignIDs')
        assign_ids.text = 'False'

        workspace_code = SubElement(header, 'WorkspaceCode')
        workspace_code.text = '200'

        # Import
        import_section = SubElement(insite_metadata, 'Import')

        cdo_definitions = SubElement(import_section, 'CDODefinitions')
        cdo_definitions.text = ' '

        # Append CLFDefinitions
        import_section.append(clf_definitions)

        field_definitions = SubElement(import_section, 'FieldDefinitions')
        field_definitions.text = ' '

        db_table_definitions = SubElement(import_section, 'DBTableDefinitions')
        db_table_definitions.text = ' '

        label_categories = SubElement(import_section, 'LabelCategories')
        label_categories.text = ' '

        function_definitions = SubElement(import_section, 'FunctionDefinitions')
        function_definitions.text = ' '

        query_definitions = SubElement(import_section, 'QueryDefinitions')
        query_definitions.text = ' '

        insite_features = SubElement(import_section, 'InSiteFeatures')
        insite_features.text = ' '

        return insite_metadata
