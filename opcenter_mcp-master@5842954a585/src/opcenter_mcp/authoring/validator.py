"""
CLF Syntax Validator for Opcenter MCP Server.

Validates CLF (Configurable Logic Flow) code syntax including:
- Function call syntax (ParameterName: "value" format)
- Required and optional parameters for known functions
- String quoting rules
- Brace matching
- Semicolon placement
"""

import re
import time
from typing import List, Dict, Tuple, Optional
from dataclasses import dataclass
from enum import Enum
from .functions_list import function_list


# Simple logger fallback
class _DummyLogger:
    def info(self, msg, *args, **kwargs): pass
    def debug(self, msg, *args, **kwargs): pass
    def warning(self, msg, *args, **kwargs): pass
    def error(self, msg, *args, **kwargs): pass
    def exception(self, msg, *args, **kwargs): pass

syntax_validator_logger = _DummyLogger()

def dual_log(logger, level, msg): pass
def log_function_entry(logger, func, **kwargs): pass
def log_function_exit(logger, func, result=None, execution_time=None): pass
def log_error(logger, func, error, **context): pass


class SyntaxValidator:
    """
    Main class for DSL syntax validation containing all validation logic and types.
    """

    class TokenType(Enum):
        """Token types for the DSL lexer."""
        FUNCTION = "function"
        PARAMETER = "parameter"
        VALUE = "value"
        OPERATOR = "operator"
        KEYWORD = "keyword"
        IDENTIFIER = "identifier"
        DOT = "dot"
        SEMICOLON = "semicolon"
        BRACE_OPEN = "brace_open"
        BRACE_CLOSE = "brace_close"
        PAREN_OPEN = "paren_open"
        PAREN_CLOSE = "paren_close"
        COMMA = "comma"
        COLON = "colon"
        STRING = "string"
        UNTERMINATED_STRING = "unterminated_string"
        BOOLEAN = "boolean"
        NULL = "null"
        COMMENT = "comment"
        NEWLINE = "newline"
        EOF = "eof"
        INVALID = "invalid"

    @dataclass
    class Token:
        """Token representation for parsed DSL elements."""
        type: 'SyntaxValidator.TokenType'
        value: str
        line: int
        column: int
        end_column: int = None

    @dataclass
    class ValidationError:
        """Validation error representation."""
        message: str
        line: int
        column: int
        severity: str = "error"

    def __init__(self):
        """Initialize the SyntaxValidator with a DSL checker."""
        self._checker = None

    def get_checker(self):
        """Get or create the DSL syntax checker instance."""
        if self._checker is None:
            self._checker = self.DSLSyntaxChecker(self)
        return self._checker

    def validate_code(self, code: str) -> str:
        """
        Main entry point for DSL code validation.

        Args:
            code: The DSL code to validate

        Returns:
            Formatted validation results string
        """
        start_time = time.time()
        log_function_entry(syntax_validator_logger, "validate_code", code_length=len(code), lines=len(code.split('\n')))

        try:
            syntax_validator_logger.info(f"Starting DSL syntax validation for {len(code)} characters, {len(code.split())} lines")
            syntax_validator_logger.debug(f"Code : {code}")

            checker = self.get_checker()
            errors, warnings = checker.validate_syntax(code)
            result = checker.format_results(errors, warnings)

            syntax_validator_logger.debug(f"Errors and Warnings : {errors} , {warnings}")

            execution_time = time.time() - start_time
            syntax_validator_logger.info(f"Validation completed: {len(errors)} errors, {len(warnings)} warnings")
            dual_log(syntax_validator_logger, "INFO", f"DSL validation completed: {len(errors)} errors, {len(warnings)} warnings")

            log_function_exit(syntax_validator_logger, "validate_code",
                            result=f"Errors: {len(errors)}, Warnings: {len(warnings)}",
                            execution_time=execution_time)

            return result

        except Exception as e:
            execution_time = time.time() - start_time
            log_error(syntax_validator_logger, "validate_code", e, code_length=len(code))
            dual_log(syntax_validator_logger, "ERROR", f"DSL validation failed: {str(e)}")
            raise

    class DSLSyntaxChecker:
        """Internal syntax checker class for DSL validation."""

        def __init__(self, parent_validator):
            self.parent = parent_validator
            # Define which functions expect quoted vs unquoted parameters
            self.builtin_functions = function_list

            self.keywords = {}
            self.operators = {'==', '!=', '>', '<', '>=', '<=', '&&', '||', '!'}
            self.boolean_literals = {'true', 'false'}
            self.null_literals = {'null'}
            self.errors = []
            self.warnings = []

        def tokenize(self, code: str) -> List['SyntaxValidator.Token']:
            """Tokenizer that properly handles dots and provides better error context"""
            tokens = []
            lines = code.split('\n')

            for line_num, line in enumerate(lines, 1):
                if not line.strip():
                    continue

                i = 0

                while i < len(line):
                    start_col = i + 1

                    # Skip whitespace
                    if line[i].isspace():
                        i += 1
                        continue

                    # Comments
                    if i < len(line) - 1 and line[i:i+2] == '//':
                        break

                    # String literals
                    if line[i] == '"':
                        start = i
                        i += 1
                        string_closed = False

                        while i < len(line):
                            if line[i] == '"':
                                i += 1
                                string_closed = True
                                break
                            elif line[i] == '\\' and i + 1 < len(line):
                                i += 2
                            else:
                                i += 1

                        if string_closed:
                            tokens.append(self.parent.Token(self.parent.TokenType.STRING, line[start:i], line_num, start_col, i))
                        else:
                            tokens.append(self.parent.Token(self.parent.TokenType.UNTERMINATED_STRING, line[start:i], line_num, start_col, i))
                            self.add_error(f"Unterminated string literal", line_num, start_col)
                        continue

                    # Multi-character operators
                    if i < len(line) - 1:
                        two_char = line[i:i+2]
                        if two_char in ['==', '!=', '>=', '<=', '&&', '||']:
                            tokens.append(self.parent.Token(self.parent.TokenType.OPERATOR, two_char, line_num, start_col, start_col + 2))
                            i += 2
                            continue

                    # Single character tokens
                    single_chars = {
                        '(': self.parent.TokenType.PAREN_OPEN,
                        ')': self.parent.TokenType.PAREN_CLOSE,
                        '{': self.parent.TokenType.BRACE_OPEN,
                        '}': self.parent.TokenType.BRACE_CLOSE,
                        ';': self.parent.TokenType.SEMICOLON,
                        ',': self.parent.TokenType.COMMA,
                        ':': self.parent.TokenType.COLON,
                        '.': self.parent.TokenType.DOT,
                        '!': self.parent.TokenType.OPERATOR,
                        '>': self.parent.TokenType.OPERATOR,
                        '<': self.parent.TokenType.OPERATOR
                    }

                    if line[i] in single_chars:
                        tokens.append(self.parent.Token(single_chars[line[i]], line[i], line_num, start_col, start_col + 1))
                        i += 1
                        continue

                    # Identifiers, keywords, and literals
                    if line[i].isalpha() or line[i] == '_':
                        start = i
                        while i < len(line) and (line[i].isalnum() or line[i] == '_'):
                            i += 1
                        identifier = line[start:i]

                        # Determine token type
                        if identifier in self.keywords:
                            token_type = self.parent.TokenType.KEYWORD
                        elif identifier in self.boolean_literals:
                            token_type = self.parent.TokenType.BOOLEAN
                        elif identifier in self.null_literals:
                            token_type = self.parent.TokenType.NULL
                        else:
                            token_type = self.parent.TokenType.IDENTIFIER

                        tokens.append(self.parent.Token(token_type, identifier, line_num, start_col, start_col + len(identifier)))
                        continue

                    # Numbers
                    if line[i].isdigit():
                        start = i
                        while i < len(line) and (line[i].isdigit() or line[i] == '.'):
                            i += 1
                        tokens.append(self.parent.Token(self.parent.TokenType.IDENTIFIER, line[start:i], line_num, start_col, start_col + (i - start)))
                        continue

                    # Skip unknown characters for now - we'll provide better error messages in parser
                    i += 1

            return tokens

        def add_error(self, message: str, line: int, column: int):
            error = self.parent.ValidationError(message, line, column, "error")
            self.errors.append(error)
            syntax_validator_logger.warning(f"SYNTAX ERROR at line {line}, col {column}: {message}")

        def add_warning(self, message: str, line: int, column: int):
            warning = self.parent.ValidationError(message, line, column, "warning")
            self.warnings.append(warning)
            syntax_validator_logger.debug(f"SYNTAX WARNING at line {line}, col {column}: {message}")

        def should_be_quoted(self, func_name: str, param_name: str) -> bool:
            """Check if a parameter should be quoted based on function definition"""
            if func_name in self.builtin_functions:
                return param_name in self.builtin_functions[func_name].get('quoted_params', [])
            return True  # Default to requiring quotes for unknown functions

        def parse_value_expression(self, tokens: List['SyntaxValidator.Token'], index: int) -> Tuple[int, str, str]:
            """Parse value expression and return (new_index, value, type)"""
            if index >= len(tokens):
                return index, "", "empty"

            value_parts = []
            value_type = "unknown"

            # Handle the first token
            token = tokens[index]
            if token.type == self.parent.TokenType.STRING:
                return index + 1, token.value, "string"
            elif token.type == self.parent.TokenType.UNTERMINATED_STRING:
                return index + 1, token.value, "unterminated_string"
            elif token.type == self.parent.TokenType.BOOLEAN:
                value_parts.append(token.value)
                value_type = "boolean"
                index += 1
            elif token.type == self.parent.TokenType.NULL:
                value_parts.append(token.value)
                value_type = "null"
                index += 1
            elif token.type == self.parent.TokenType.IDENTIFIER:
                value_parts.append(token.value)
                value_type = "identifier"
                index += 1
            else:
                return index, "", "invalid"

            # Handle property chains for identifiers
            if value_type == "identifier":
                while index < len(tokens) and tokens[index].type == self.parent.TokenType.DOT:
                    value_parts.append(".")
                    index += 1

                    if index < len(tokens) and tokens[index].type == self.parent.TokenType.IDENTIFIER:
                        value_parts.append(tokens[index].value)
                        index += 1
                    else:
                        value_type = "invalid_property_chain"
                        break

            return index, "".join(value_parts), value_type

        def parse_function_call(self, tokens: List['SyntaxValidator.Token'], index: int, func_name: str) -> Tuple[int, Dict[str, str], bool]:
            """Parse function parameters with intelligent error messages"""
            parameters = {}
            parsing_successful = True

            # Skip opening parenthesis
            if index < len(tokens) and tokens[index].type == self.parent.TokenType.PAREN_OPEN:
                index += 1
            else:
                return index, parameters, False

            while index < len(tokens) and tokens[index].type != self.parent.TokenType.PAREN_CLOSE:
                # Check for positional parameters (value without parameter name)
                if tokens[index].type in [self.parent.TokenType.BOOLEAN, self.parent.TokenType.NULL,
                                        self.parent.TokenType.STRING, self.parent.TokenType.UNTERMINATED_STRING]:
                    self.add_error(f"Positional parameters not supported. Expected 'ParameterName: value' format",
                                tokens[index].line, tokens[index].column)
                    parsing_successful = False
                    # Skip this token and continue
                    index += 1
                    if index < len(tokens) and tokens[index].type == self.parent.TokenType.COMMA:
                        index += 1
                    continue

                # Check for identifier that might be positional (no colon after it)
                if tokens[index].type == self.parent.TokenType.IDENTIFIER:
                    # Look ahead to see if there's a colon
                    lookahead_index = index + 1
                    # Skip dots for property chains
                    while lookahead_index < len(tokens) and tokens[lookahead_index].type == self.parent.TokenType.DOT:
                        lookahead_index += 1
                        if lookahead_index < len(tokens) and tokens[lookahead_index].type == self.parent.TokenType.IDENTIFIER:
                            lookahead_index += 1

                    # If no colon found, it's likely a positional parameter
                    if lookahead_index >= len(tokens) or tokens[lookahead_index].type != self.parent.TokenType.COLON:
                        # Build the full identifier (including property chain)
                        full_identifier = tokens[index].value
                        temp_index = index + 1
                        while temp_index < len(tokens) and tokens[temp_index].type == self.parent.TokenType.DOT:
                            full_identifier += "."
                            temp_index += 1
                            if temp_index < len(tokens) and tokens[temp_index].type == self.parent.TokenType.IDENTIFIER:
                                full_identifier += tokens[temp_index].value
                                temp_index += 1
                            else:
                                break

                        self.add_error(f"Positional parameters not supported. Expected 'ParameterName: {full_identifier}' format",
                                    tokens[index].line, tokens[index].column)
                        parsing_successful = False

                        # Skip to the next comma or closing paren
                        index = temp_index
                        if index < len(tokens) and tokens[index].type == self.parent.TokenType.COMMA:
                            index += 1
                        continue

                # Parameter name (normal named parameter processing)
                if tokens[index].type != self.parent.TokenType.IDENTIFIER:
                    self.add_error(f"Expected parameter name, got '{tokens[index].value}'",
                                tokens[index].line, tokens[index].column)
                    parsing_successful = False
                    break

                param_name = tokens[index].value
                param_line = tokens[index].line
                param_col = tokens[index].column
                index += 1

                # Colon
                if index >= len(tokens) or tokens[index].type != self.parent.TokenType.COLON:
                    self.add_error("Expected ':' after parameter name", param_line, param_col + len(param_name))
                    parsing_successful = False
                    break
                index += 1

                # Parameter value
                if index >= len(tokens):
                    self.add_error("Expected parameter value after ':'", param_line, param_col)
                    parsing_successful = False
                    break

                # Parse the value expression
                new_index, param_value, value_type = self.parse_value_expression(tokens, index)

                if value_type == "empty":
                    self.add_error(f"Missing value for parameter '{param_name}'", param_line, param_col)
                    parsing_successful = False
                    break
                elif value_type == "invalid":
                    self.add_error(f"Invalid value for parameter '{param_name}'", tokens[index].line, tokens[index].column)
                    parsing_successful = False
                    break
                elif value_type == "unterminated_string":
                    # Error already reported in tokenizer
                    parameters[param_name] = param_value
                    parsing_successful = False
                    index = new_index
                elif value_type == "invalid_property_chain":
                    self.add_error(f"Invalid property chain in parameter '{param_name}'", tokens[index-1].line, tokens[index-1].column)
                    parsing_successful = False
                    break
                else:
                    # Check if this parameter should be quoted
                    should_be_quoted = self.should_be_quoted(func_name, param_name)

                    if should_be_quoted and value_type != "string":
                        if value_type in ["identifier", "boolean", "null"]:
                            self.add_error(f"Parameter '{param_name}' should be quoted. Did you mean: \"{param_value}\"?",
                                        tokens[index].line, tokens[index].column)
                        else:
                            self.add_error(f"Parameter '{param_name}' expects a quoted string value",
                                        tokens[index].line, tokens[index].column)
                        parsing_successful = False
                    elif not should_be_quoted and value_type == "string":
                        self.add_warning(f"Parameter '{param_name}' typically doesn't need quotes",
                                        tokens[index].line, tokens[index].column)

                    parameters[param_name] = param_value
                    index = new_index

                # Check for comma or closing paren
                if index < len(tokens):
                    if tokens[index].type == self.parent.TokenType.COMMA:
                        index += 1
                    elif tokens[index].type == self.parent.TokenType.PAREN_CLOSE:
                        break
                    else:
                        if tokens[index].type == self.parent.TokenType.IDENTIFIER:
                            self.add_error("Missing comma ',' between parameters",
                                        tokens[index].line, tokens[index].column)
                        else:
                            self.add_error(f"Expected ',' or ')' after parameter value, got '{tokens[index].value}'",
                                        tokens[index].line, tokens[index].column)
                        parsing_successful = False
                        break

            # Check for closing parenthesis
            if index < len(tokens) and tokens[index].type == self.parent.TokenType.PAREN_CLOSE:
                index += 1
            else:
                self.add_error("Missing closing parenthesis ')' for function call",
                            tokens[index-1].line if index > 0 else 1,
                            tokens[index-1].column if index > 0 else 1)
                parsing_successful = False

            return index, parameters, parsing_successful

        def detect_positional_parameters(self, tokens: List['SyntaxValidator.Token'], start_index: int) -> bool:
            """Detect if function call uses positional parameters"""
            index = start_index
            paren_count = 0

            while index < len(tokens):
                if tokens[index].type == self.parent.TokenType.PAREN_OPEN:
                    paren_count += 1
                elif tokens[index].type == self.parent.TokenType.PAREN_CLOSE:
                    paren_count -= 1
                    if paren_count == 0:
                        break
                elif tokens[index].type == self.parent.TokenType.COLON and paren_count == 1:
                    return False  # Found colon, so it's named parameters
                index += 1

            return True  # No colons found, likely positional

        def validate_function_parameters(self, func_name: str, parameters: Dict[str, str], token: 'SyntaxValidator.Token'):
            """Validate function parameters"""
            syntax_validator_logger.debug(f"Validating function '{func_name}' with parameters: {list(parameters.keys())}")

            if func_name not in self.builtin_functions:
                self.add_warning(f"Unknown function: '{func_name}'", token.line, token.column)
                return

            expected = self.builtin_functions[func_name]

            # Check required parameters
            for required_param in expected['required']:
                if required_param not in parameters:
                    self.add_error(f"Missing required parameter '{required_param}' for function '{func_name}'",
                                  token.line, token.column)

            # Check for unknown parameters
            all_expected = set(expected['required'] + expected['optional'])
            for param in parameters:
                if param not in all_expected:
                    self.add_warning(f"Unknown parameter '{param}' for function '{func_name}'",
                                    token.line, token.column)

            syntax_validator_logger.debug(f"Function '{func_name}' validation complete: {len(parameters)} params checked")

        def validate_syntax(self, code: str) -> Tuple[List['SyntaxValidator.ValidationError'], List['SyntaxValidator.ValidationError']]:
            """Main validation function"""
            syntax_validator_logger.debug("Starting detailed syntax validation")
            self.errors = []
            self.warnings = []

            tokens = self.tokenize(code)
            syntax_validator_logger.debug(f"Tokenized code into {len(tokens)} tokens")
            index = 0
            brace_stack = []

            while index < len(tokens):
                token = tokens[index]

                if token.type == self.parent.TokenType.IDENTIFIER:
                    # Check if it's a function call
                    if index + 1 < len(tokens) and tokens[index + 1].type == self.parent.TokenType.PAREN_OPEN:
                        func_name = token.value
                        index += 1  # Move to opening paren

                        # Parse function call
                        index, parameters, parse_success = self.parse_function_call(tokens, index, func_name)

                        # Only validate parameters if parsing was reasonably successful
                        if parse_success or parameters:  # Even with some errors, check what we got
                            self.validate_function_parameters(func_name, parameters, token)

                        # Expect semicolon for non-control structures
                        if func_name not in self.keywords:
                            if index < len(tokens) and tokens[index].type == self.parent.TokenType.SEMICOLON:
                                index += 1
                            else:
                                if index < len(tokens):
                                    self.add_error(f"Expected ';' after function call '{func_name}', got '{tokens[index].value}'",
                                                  tokens[index].line, tokens[index].column)
                                else:
                                    self.add_error(f"Expected ';' after function call '{func_name}'",
                                                  token.line, token.column)
                    else:
                        # Check if this identifier is a known function name without proper syntax
                        func_name = token.value
                        if func_name in self.builtin_functions:
                            # This is a known function but doesn't have proper syntax
                            self.add_error(f"Function '{func_name}' missing opening parenthesis. Expected: '{func_name}(parameter: \"value\")'",
                                          token.line, token.column)

                            # Skip ahead to try to find where this malformed function "ends"
                            # Look for the next known function or end of input
                            while index + 1 < len(tokens):
                                next_token = tokens[index + 1]
                                # Stop if we find another known function or end of reasonable tokens
                                if (next_token.type == self.parent.TokenType.IDENTIFIER and
                                    next_token.value in self.builtin_functions):
                                    break
                                index += 1

                        # Regular identifier
                        index += 1

                elif token.type == self.parent.TokenType.BRACE_OPEN:
                    brace_stack.append(token)
                    index += 1

                elif token.type == self.parent.TokenType.BRACE_CLOSE:
                    if not brace_stack:
                        self.add_error("Unmatched closing brace '}'", token.line, token.column)
                    else:
                        brace_stack.pop()
                    index += 1

                else:
                    index += 1

            # Check for unmatched opening braces
            for brace in brace_stack:
                self.add_error("Unmatched opening brace '{'", brace.line, brace.column)

            syntax_validator_logger.debug(f"Syntax validation complete: found {len(self.errors)} errors and {len(self.warnings)} warnings")
            return self.errors, self.warnings

        def format_results(self, errors: List['SyntaxValidator.ValidationError'], warnings: List['SyntaxValidator.ValidationError']) -> str:
            """Format validation results"""
            result = []

            if errors:
                result.append("ERRORS:")
                for error in sorted(errors, key=lambda x: (x.line, x.column)):
                    result.append(f"  Line {error.line}, Column {error.column}: {error.message}")
                result.append("")

            if warnings:
                result.append("WARNINGS:")
                for warning in sorted(warnings, key=lambda x: (x.line, x.column)):
                    result.append(f"  Line {warning.line}, Column {warning.column}: {warning.message}")
                result.append("")

            if not errors and not warnings:
                result.append("Syntax validation passed!")

            return "\n".join(result)


# Create a global instance for convenience
_default_validator = SyntaxValidator()


def validate_dsl_code(code: str) -> str:
    """
    Convenience function to validate DSL code using the default validator.

    Args:
        code: The DSL code to validate

    Returns:
        Formatted validation results string
    """
    return _default_validator.validate_code(code)
