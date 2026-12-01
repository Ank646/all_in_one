"""
Transaction Log Parser for Opcenter MES.

Parses Opcenter L5 transaction logs to enable testing, debugging,
and understanding of CLF execution flows.

Provides 3 consolidated tools:
1. analyze_transaction_log - Main debugging tool (summary, errors, XML)
2. search_transaction_log - Search/trace capabilities
3. compare_transaction_logs - Compare success vs failure
"""

import re
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple


@dataclass
class LogLine:
    """Represents a single parsed log line."""
    line_number: int
    timestamp: datetime
    process_id: int
    content: str
    raw: str


@dataclass
class FunctionParameter:
    """A parameter in a function execution."""
    name: str
    expression: str
    resolved_value: Optional[str] = None


@dataclass
class FunctionExecution:
    """A function execution in the CLF trace."""
    line_number: int
    timestamp: datetime
    function_name: str
    parameters: List[FunctionParameter] = field(default_factory=list)
    depth: int = 0
    clf_context: Optional[str] = None


@dataclass
class CLFContext:
    """CLF execution context entry/exit."""
    line_number: int
    timestamp: datetime
    depth: int
    cdo_name: str
    context_type: str  # "Field", "Event", "Perform", "Method"
    context_name: str
    is_entering: bool


@dataclass
class ErrorInfo:
    """Information about an error/throw in the log."""
    line_number: int
    timestamp: datetime
    error_type: str  # "throw", "exception", "validation_error"
    error_id: Optional[str] = None
    error_message: Optional[str] = None
    clf_context: Optional[str] = None
    depth: int = 0


@dataclass
class TransactionSummary:
    """Summary of a parsed transaction log."""
    service_name: str
    user_name: str
    start_time: datetime
    end_time: Optional[datetime]
    success: bool
    completion_message: Optional[str] = None
    error_message: Optional[str] = None
    total_lines: int = 0
    total_function_calls: int = 0
    max_depth: int = 0
    unique_cdos: List[str] = field(default_factory=list)
    unique_clfs: List[str] = field(default_factory=list)
    errors: List[ErrorInfo] = field(default_factory=list)


@dataclass
class TransactionLog:
    """Complete parsed transaction log."""
    file_path: str
    summary: TransactionSummary
    request_xml: str
    response_xml: str
    execution_trace: List[FunctionExecution]
    clf_contexts: List[CLFContext]
    errors: List[ErrorInfo]
    raw_lines: List[LogLine]
    # Enhanced parsed data
    input_data: Dict[str, Any] = field(default_factory=dict)
    exception_data: Optional[Dict[str, Any]] = None
    response_data: Dict[str, Any] = field(default_factory=dict)


class TransactionLogParser:
    """Parser for Opcenter L5 transaction logs."""

    # Regex patterns
    LINE_PATTERN = re.compile(r'^(\d{14}\.\d{3})\t(\d+)\t(.*)$')
    DEPTH_CDO_FIELD_EVENT = re.compile(
        r'^Depth:\s*(\d+)\s+CDO:\s*(\S+)\s+Field:\s*(\S+)\s+Event:\s*(\S+)'
    )
    DEPTH_CDO_EVENT = re.compile(
        r'^Depth:\s*(\d+)\s+CDO\s+(\S+)\s+Event:\s*(\S+)'
    )
    DEPTH_CDO_PERFORM = re.compile(
        r'^Depth:\s*(\d+)\s+CDO:\s*(\S+)\s+Perform:\s*(\S+)'
    )
    DEPTH_METHOD = re.compile(r'^Depth:\s*(\d+)\s+Method:\s*(.+)$')
    LEAVING_PATTERN = re.compile(r'^Leaving Depth:\s*(\d+)')
    EXEC_PATTERN = re.compile(r'^\s+Exec:\s*(\S+)')
    PARAM_PATTERN = re.compile(r'^\s+(\S+)\s*=\s*(.+)$')
    RESOLVED_PATTERN = re.compile(r'^\s+(\S+),\s*resolved value\s*=\s*\(\s*(.+?)\s*\)$')
    STARTING_TXN_PATTERN = re.compile(r'^starting transaction\s+(\S+)\s+for\s+(\S+)')

    def __init__(self):
        self.encoding = 'utf-16-le'

    def parse_file(self, file_path: str) -> TransactionLog:
        """Parse a complete transaction log file."""
        path = Path(file_path)
        if not path.exists():
            raise FileNotFoundError(f"Log file not found: {file_path}")

        with open(path, 'r', encoding=self.encoding) as f:
            raw_content = f.read()

        lines = raw_content.split('\n')
        parsed_lines = self._parse_lines(lines)

        request_xml = self._extract_request_xml(parsed_lines)
        response_xml = self._extract_response_xml(parsed_lines)
        service_name, user_name = self._extract_transaction_info(parsed_lines)
        execution_trace, clf_contexts = self._parse_execution_trace(parsed_lines)
        errors = self._find_errors(parsed_lines, execution_trace)

        # Parse enhanced XML data
        input_data = self._parse_input_data(request_xml)
        exception_data = self._parse_exception_data(response_xml)
        response_data = self._parse_response_data(response_xml)

        summary = self._build_summary(
            service_name, user_name, parsed_lines,
            execution_trace, clf_contexts, errors, response_xml
        )

        return TransactionLog(
            file_path=str(path),
            summary=summary,
            request_xml=request_xml,
            response_xml=response_xml,
            execution_trace=execution_trace,
            clf_contexts=clf_contexts,
            errors=errors,
            raw_lines=parsed_lines,
            input_data=input_data,
            exception_data=exception_data,
            response_data=response_data
        )

    def _parse_lines(self, lines: List[str]) -> List[LogLine]:
        """Parse raw lines into LogLine objects."""
        parsed = []
        for i, line in enumerate(lines):
            match = self.LINE_PATTERN.match(line)
            if match:
                ts_str, pid, content = match.groups()
                timestamp = self._parse_timestamp(ts_str)
                parsed.append(LogLine(
                    line_number=i + 1,
                    timestamp=timestamp,
                    process_id=int(pid),
                    content=content,
                    raw=line
                ))
        return parsed

    def _parse_timestamp(self, ts_str: str) -> datetime:
        """Parse timestamp string YYYYMMDDHHMMSS.mmm to datetime."""
        try:
            return datetime.strptime(ts_str, '%Y%m%d%H%M%S.%f')
        except ValueError:
            return datetime.now()

    def _extract_request_xml(self, lines: List[LogLine]) -> str:
        """Extract request XML from the log."""
        for i, line in enumerate(lines):
            if line.content == 'Request Document' and i + 1 < len(lines):
                xml_line = lines[i + 1]
                if xml_line.content.startswith('<?xml'):
                    return xml_line.content
        return ""

    def _extract_response_xml(self, lines: List[LogLine]) -> str:
        """Extract response XML from the log."""
        for i, line in enumerate(lines):
            if line.content == 'Response Document' and i + 1 < len(lines):
                xml_line = lines[i + 1]
                if xml_line.content.startswith('<?xml'):
                    return xml_line.content
        return ""

    def _extract_transaction_info(self, lines: List[LogLine]) -> Tuple[str, str]:
        """Extract service name and user from transaction start line."""
        for line in lines:
            match = self.STARTING_TXN_PATTERN.match(line.content)
            if match:
                return match.group(1), match.group(2)
        return "Unknown", "Unknown"

    def _parse_execution_trace(
        self, lines: List[LogLine]
    ) -> Tuple[List[FunctionExecution], List[CLFContext]]:
        """Parse the CLF execution trace from log lines."""
        executions = []
        clf_contexts = []
        current_context = None
        current_depth = 0
        current_exec: Optional[FunctionExecution] = None

        for line in lines:
            content = line.content

            # Check for CLF context entries
            if content.startswith('Depth:') or content.startswith('Leaving Depth:'):
                is_leaving = content.startswith('Leaving Depth:')
                clean_content = content.replace('Leaving ', '')

                # Parse depth entry patterns
                match = self.DEPTH_CDO_FIELD_EVENT.match(clean_content)
                if match:
                    depth, cdo, field_name, event = match.groups()
                    current_depth = int(depth)
                    current_context = f"CDO: {cdo} Field: {field_name} Event: {event}"
                    clf_contexts.append(CLFContext(
                        line_number=line.line_number,
                        timestamp=line.timestamp,
                        depth=current_depth,
                        cdo_name=cdo,
                        context_type="Field",
                        context_name=f"{field_name}.{event}",
                        is_entering=not is_leaving
                    ))
                    continue

                match = self.DEPTH_CDO_EVENT.match(clean_content)
                if match:
                    depth, cdo, event = match.groups()
                    current_depth = int(depth)
                    current_context = f"CDO: {cdo} Event: {event}"
                    clf_contexts.append(CLFContext(
                        line_number=line.line_number,
                        timestamp=line.timestamp,
                        depth=current_depth,
                        cdo_name=cdo,
                        context_type="Event",
                        context_name=event,
                        is_entering=not is_leaving
                    ))
                    continue

                match = self.DEPTH_CDO_PERFORM.match(clean_content)
                if match:
                    depth, cdo, method = match.groups()
                    current_depth = int(depth)
                    current_context = f"CDO: {cdo} Perform: {method}"
                    clf_contexts.append(CLFContext(
                        line_number=line.line_number,
                        timestamp=line.timestamp,
                        depth=current_depth,
                        cdo_name=cdo,
                        context_type="Perform",
                        context_name=method,
                        is_entering=not is_leaving
                    ))
                    continue

                match = self.DEPTH_METHOD.match(clean_content)
                if match:
                    depth, method_desc = match.groups()
                    current_depth = int(depth)
                    current_context = f"Method: {method_desc}"
                    clf_contexts.append(CLFContext(
                        line_number=line.line_number,
                        timestamp=line.timestamp,
                        depth=current_depth,
                        cdo_name="",
                        context_type="Method",
                        context_name=method_desc,
                        is_entering=not is_leaving
                    ))
                    continue

            # Check for function execution
            match = self.EXEC_PATTERN.match(content)
            if match:
                if current_exec:
                    executions.append(current_exec)

                func_name = match.group(1)
                current_exec = FunctionExecution(
                    line_number=line.line_number,
                    timestamp=line.timestamp,
                    function_name=func_name,
                    depth=current_depth,
                    clf_context=current_context
                )
                continue

            # Check for resolved value first
            match = self.RESOLVED_PATTERN.match(content)
            if match and current_exec:
                param_name, resolved = match.groups()
                for param in current_exec.parameters:
                    if param.name == param_name:
                        param.resolved_value = resolved
                        break
                continue

            # Check for parameter
            match = self.PARAM_PATTERN.match(content)
            if match and current_exec:
                param_name, expr = match.groups()
                if ', resolved value' not in content:
                    current_exec.parameters.append(FunctionParameter(
                        name=param_name,
                        expression=expr
                    ))
                continue

        if current_exec:
            executions.append(current_exec)

        return executions, clf_contexts

    def _find_errors(
        self, lines: List[LogLine], executions: List[FunctionExecution]
    ) -> List[ErrorInfo]:
        """Find errors from EXCEPTION block and response XML."""
        errors = []

        # 1. Find EXCEPTION block before Response Document (detailed debugging info)
        for i, line in enumerate(lines):
            if line.content.startswith('EXCEPTION ('):
                # Extract exception type from "EXCEPTION (csiXMLException)"
                exc_type_match = re.match(r'EXCEPTION \((\w+)\)', line.content)
                exc_type = exc_type_match.group(1) if exc_type_match else "Unknown"

                # Parse the structured block that follows
                error_code = None
                error_desc = None
                error_context = None
                system_msg = None

                # Look at following lines for structured data
                for j in range(i + 1, min(i + 10, len(lines))):
                    next_line = lines[j].content.strip()
                    if next_line.startswith('Context:'):
                        error_context = next_line[8:].strip()
                    elif next_line.startswith('ErrorCode:'):
                        error_code = next_line[10:].strip()
                    elif next_line.startswith('Description:'):
                        error_desc = next_line[12:].strip()
                    elif next_line.startswith('SystemMessage:'):
                        system_msg = next_line[14:].strip()
                    elif next_line.startswith('Response Document') or next_line.startswith('deleting transaction'):
                        break

                # Find the last executed function before exception (for context)
                clf_context = None
                for k in range(i - 1, max(0, i - 20), -1):
                    prev_content = lines[k].content
                    if 'Exec:' in prev_content:
                        # Find the CLF context for this execution
                        for exec_item in executions:
                            if exec_item.line_number == lines[k].line_number:
                                clf_context = exec_item.clf_context
                                break
                        break

                errors.append(ErrorInfo(
                    line_number=line.line_number,
                    timestamp=line.timestamp,
                    error_type=exc_type,
                    error_id=error_code,
                    error_message=error_desc,
                    clf_context=clf_context,
                    depth=0
                ))
                break  # Only one EXCEPTION block per transaction

        # 2. Check response XML for <__exceptionData> (official error returned to client)
        for line in lines:
            if '<__exceptionData>' in line.content:
                error_msg = self._extract_xml_value(line.content, '__errorDescription')
                error_code = self._extract_xml_value(line.content, '__errorCode')

                if error_msg or error_code:
                    # Only add if different from EXCEPTION block (avoid duplicates)
                    is_duplicate = any(
                        e.error_id == error_code and e.error_type != "response_xml"
                        for e in errors
                    )
                    if not is_duplicate:
                        errors.append(ErrorInfo(
                            line_number=line.line_number,
                            timestamp=line.timestamp,
                            error_type="response_xml",
                            error_id=error_code,
                            error_message=error_msg
                        ))
                break

        return errors

    def _extract_xml_value(self, xml: str, tag: str) -> Optional[str]:
        """Extract value from XML tag."""
        pattern = rf'<{tag}[^>]*>(?:<!\[CDATA\[)?([^<\]]+)'
        match = re.search(pattern, xml)
        return match.group(1) if match else None

    def _parse_input_data(self, request_xml: str) -> Dict[str, Any]:
        """Parse input parameters from request XML __inputData section."""
        input_data = {}

        # Extract __inputData section
        input_match = re.search(r'<__inputData>(.*?)</__inputData>', request_xml, re.DOTALL)
        if not input_match:
            return input_data

        input_section = input_match.group(1)

        # Parse named object references (Factory, Rack, Container, etc.)
        # Pattern: <FieldName><__name>Value</__name></FieldName>
        # Exclude internal tags starting with __
        named_pattern = re.compile(r'<([A-Z]\w*)><__name>(?:<!\[CDATA\[)?([^<\]]+)(?:\]\]>)?</__name></\1>')
        for match in named_pattern.finditer(input_section):
            field_name, value = match.groups()
            input_data[field_name] = value

        # Parse simple fields with CDATA (field names start with capital letter, not __)
        # Pattern: <FieldName><![CDATA[Value]]></FieldName>
        simple_pattern = re.compile(r'<([A-Z]\w*)><!\[CDATA\[([^\]]*)\]\]></\1>')
        for match in simple_pattern.finditer(input_section):
            field_name, value = match.groups()
            if field_name not in input_data:  # Don't overwrite named refs
                input_data[field_name] = value

        # Parse list items (e.g., TI_Carriers)
        # Pattern: <ListField><__listItem><__name>Value</__name></__listItem>...</ListField>
        list_pattern = re.compile(r'<([A-Z]\w*)>((?:<__listItem>.*?</__listItem>)+)</\1>', re.DOTALL)
        for match in list_pattern.finditer(input_section):
            field_name, list_content = match.groups()
            items = []
            item_pattern = re.compile(r'<__listItem><__name>(?:<!\[CDATA\[)?([^<\]]+)(?:\]\]>)?</__name></__listItem>')
            for item_match in item_pattern.finditer(list_content):
                items.append(item_match.group(1))
            if items:
                input_data[field_name] = items

        return input_data

    def _parse_exception_data(self, response_xml: str) -> Optional[Dict[str, Any]]:
        """Parse full exception data from response XML."""
        if '<__exceptionData>' not in response_xml:
            return None

        exception_data = {}

        # Extract all exception fields
        fields = [
            '__failureContext',
            '__errorCode',
            '__errorDescription',
            '__errorSource',
            '__errorSystemMessage'
        ]

        for field in fields:
            value = self._extract_xml_value(response_xml, field)
            if value:
                # Clean up field name (remove __ prefix)
                clean_name = field.lstrip('_')
                exception_data[clean_name] = value.strip()

        return exception_data if exception_data else None

    def _parse_response_data(self, response_xml: str) -> Dict[str, Any]:
        """Parse response data fields from response XML."""
        response_data = {}

        # Extract CompletionMsg
        completion_msg = self._extract_xml_value(response_xml, 'CompletionMsg')
        if completion_msg:
            response_data['completion_message'] = completion_msg

        # Extract ACEStatus
        ace_status = self._extract_xml_value(response_xml, 'ACEStatus')
        if ace_status:
            response_data['ace_status'] = int(ace_status) if ace_status.isdigit() else ace_status

        # Extract ACEMessage
        ace_msg = self._extract_xml_value(response_xml, 'ACEMessage')
        if ace_msg:
            response_data['ace_message'] = ace_msg

        return response_data

    def _build_summary(
        self,
        service_name: str,
        user_name: str,
        lines: List[LogLine],
        executions: List[FunctionExecution],
        clf_contexts: List[CLFContext],
        errors: List[ErrorInfo],
        response_xml: str
    ) -> TransactionSummary:
        """Build transaction summary."""
        start_time = lines[0].timestamp if lines else datetime.now()
        end_time = lines[-1].timestamp if lines else None

        success = True
        completion_msg = None
        error_msg = None

        if '<__exceptionData>' in response_xml:
            success = False
            error_msg = self._extract_xml_value(response_xml, '__errorDescription')

        if '<CompletionMsg' in response_xml:
            completion_msg = self._extract_xml_value(response_xml, 'CompletionMsg')

        unique_cdos = list(set(
            ctx.cdo_name for ctx in clf_contexts
            if ctx.cdo_name and ctx.is_entering
        ))
        unique_clfs = list(set(
            ctx.context_name for ctx in clf_contexts
            if ctx.context_type == "Perform" and ctx.is_entering
        ))

        max_depth = max((ctx.depth for ctx in clf_contexts), default=0)

        return TransactionSummary(
            service_name=service_name,
            user_name=user_name,
            start_time=start_time,
            end_time=end_time,
            success=success,
            completion_message=completion_msg,
            error_message=error_msg,
            total_lines=len(lines),
            total_function_calls=len(executions),
            max_depth=max_depth,
            unique_cdos=sorted(unique_cdos),
            unique_clfs=sorted(unique_clfs),
            errors=errors
        )

    def get_clf_call_chain(
        self, log: TransactionLog, method_name: str
    ) -> List[CLFContext]:
        """Get the call chain leading to a specific method."""
        chain = []
        found = False

        for ctx in log.clf_contexts:
            if ctx.is_entering:
                chain.append(ctx)
                if ctx.context_name == method_name:
                    found = True
                    break
            else:
                while chain and chain[-1].depth >= ctx.depth:
                    chain.pop()

        return chain if found else []


class TransactionLogTools:
    """
    Consolidated tools for analyzing transaction logs.

    3 tools instead of 7:
    1. analyze_transaction_log - Main debugging (summary + errors + XML)
    2. search_transaction_log - Search/trace capabilities
    3. compare_transaction_logs - Compare success vs failure
    """

    def __init__(self):
        self.parser = TransactionLogParser()

    def analyze_transaction_log(
        self,
        file_path: str,
        include_request: bool = True,
        include_response: bool = True,
        include_trace: bool = False,
        trace_limit: int = 500
    ) -> Dict[str, Any]:
        """
        Main debugging tool - analyze a transaction log.

        Combines: parse_transaction_log + find_errors + get_request/response_xml

        Args:
            file_path: Path to the log file
            include_request: Include request XML (default True)
            include_response: Include response XML (default True)
            include_trace: Include execution trace (default False, can be large)
            trace_limit: Max trace entries when include_trace=True (default 500)

        Returns:
            Complete analysis with summary, errors, and optionally XML/trace
        """
        log = self.parser.parse_file(file_path)

        result = {
            "file": log.file_path,
            "summary": {
                "service": log.summary.service_name,
                "user": log.summary.user_name,
                "success": log.summary.success,
                "start_time": log.summary.start_time.isoformat(),
                "end_time": log.summary.end_time.isoformat() if log.summary.end_time else None,
                "duration_ms": (
                    (log.summary.end_time - log.summary.start_time).total_seconds() * 1000
                    if log.summary.end_time else None
                ),
                "completion_message": log.summary.completion_message,
                "error_message": log.summary.error_message,
                "total_lines": log.summary.total_lines,
                "total_function_calls": log.summary.total_function_calls,
                "max_depth": log.summary.max_depth,
            },
            # Parsed input parameters from request XML
            "input_data": log.input_data,
            # Parsed response data (ACE status, completion msg)
            "response_data": log.response_data,
            "errors": [
                {
                    "line": e.line_number,
                    "type": e.error_type,
                    "error_id": e.error_id,
                    "message": e.error_message,
                    "context": e.clf_context,
                    "depth": e.depth
                }
                for e in log.errors
            ],
            # Full exception details (only if error)
            "exception_data": log.exception_data,
            "unique_cdos": log.summary.unique_cdos,
            "unique_clfs": log.summary.unique_clfs[:100],  # Limit for readability
        }

        if include_request:
            result["request_xml"] = log.request_xml

        if include_response:
            result["response_xml"] = log.response_xml

        if include_trace:
            result["execution_trace"] = [
                {
                    "line": e.line_number,
                    "function": e.function_name,
                    "depth": e.depth,
                    "context": e.clf_context,
                    "parameters": [
                        {
                            "name": p.name,
                            "expression": p.expression,
                            "resolved": p.resolved_value
                        }
                        for p in e.parameters
                    ]
                }
                for e in log.execution_trace[:trace_limit]
            ]
            if len(log.execution_trace) > trace_limit:
                result["trace_truncated"] = True
                result["total_trace_entries"] = len(log.execution_trace)

        return result

    def search_transaction_log(
        self,
        file_path: str,
        clf_name: Optional[str] = None,
        function_name: Optional[str] = None,
        parameter_pattern: Optional[str] = None,
        value_pattern: Optional[str] = None,
        include_nested: bool = False,
        limit: int = 100
    ) -> Dict[str, Any]:
        """
        Search/trace capabilities in a transaction log.

        Combines: trace_clf_in_log + search_transaction_trace

        Args:
            file_path: Path to the log file
            clf_name: Trace a specific CLF (returns call chain + function calls)
            function_name: Filter by function name (e.g., 'setfieldex', 'throw')
            parameter_pattern: Filter by parameter name pattern
            value_pattern: Filter by value pattern (searches expressions and resolved values)
            include_nested: Include nested CLF/CDO executions triggered by this CLF (default False).
                           When True, shows all function calls from CLF start until it returns,
                           including calls to other CLFs, ExecuteService, CreateCDO, etc.
                           When False, shows only direct function calls at the CLF's depth.
            limit: Max results (default 100)

        Returns:
            Search results with matches and optional call chain
        """
        log = self.parser.parse_file(file_path)

        result = {
            "file": file_path,
            "service": log.summary.service_name,
            "search_criteria": {
                "clf_name": clf_name,
                "function_name": function_name,
                "parameter_pattern": parameter_pattern,
                "value_pattern": value_pattern,
                "include_nested": include_nested
            }
        }

        # Track CLF line ranges for nested inclusion
        clf_line_ranges = []  # List of (start_line, end_line, depth) tuples

        # If clf_name specified, get call chain and filter to that CLF
        if clf_name:
            call_chain = self.parser.get_clf_call_chain(log, clf_name)
            result["call_chain"] = [
                {
                    "depth": c.depth,
                    "cdo": c.cdo_name,
                    "type": c.context_type,
                    "name": c.context_name
                }
                for c in call_chain
            ]

            # Count executions of this CLF and find line ranges
            clf_contexts = [
                ctx for ctx in log.clf_contexts
                if clf_name.lower() in ctx.context_name.lower() and ctx.is_entering
            ]
            result["clf_execution_count"] = len(clf_contexts)

            # If include_nested, find line ranges for CLF execution
            if include_nested and clf_contexts:
                for start_ctx in clf_contexts:
                    start_line = start_ctx.line_number
                    start_depth = start_ctx.depth
                    end_line = None

                    # Find end of this CLF execution (when depth returns to parent level)
                    for ctx in log.clf_contexts:
                        if ctx.line_number > start_line:
                            # Found leaving at same or lower depth = CLF ended
                            if not ctx.is_entering and ctx.depth <= start_depth:
                                end_line = ctx.line_number
                                break
                            # Found entering at lower depth = moved to sibling/parent
                            if ctx.is_entering and ctx.depth < start_depth:
                                end_line = ctx.line_number
                                break

                    if end_line is None:
                        # CLF runs until end of log
                        end_line = log.raw_lines[-1].line_number if log.raw_lines else start_line

                    clf_line_ranges.append((start_line, end_line, start_depth))

                result["nested_line_ranges"] = [
                    {"start": s, "end": e, "depth": d} for s, e, d in clf_line_ranges
                ]

        # Search execution trace
        matches = []
        for exec_item in log.execution_trace:
            # Filter by CLF context
            if clf_name:
                if include_nested and clf_line_ranges:
                    # Check if execution is within any CLF line range
                    in_range = any(
                        start <= exec_item.line_number <= end
                        for start, end, _ in clf_line_ranges
                    )
                    if not in_range:
                        continue
                else:
                    # Original behavior: match only direct CLF context
                    if not exec_item.clf_context or clf_name.lower() not in exec_item.clf_context.lower():
                        continue

            # Filter by function name
            if function_name and function_name.lower() not in exec_item.function_name.lower():
                continue

            # Filter by parameter pattern
            if parameter_pattern:
                param_match = any(
                    parameter_pattern.lower() in p.name.lower()
                    for p in exec_item.parameters
                )
                if not param_match:
                    continue

            # Filter by value pattern
            if value_pattern:
                value_match = any(
                    value_pattern.lower() in (p.expression or '').lower() or
                    (p.resolved_value and value_pattern.lower() in p.resolved_value.lower())
                    for p in exec_item.parameters
                )
                if not value_match:
                    continue

            matches.append({
                "line": exec_item.line_number,
                "function": exec_item.function_name,
                "depth": exec_item.depth,
                "context": exec_item.clf_context,
                "parameters": [
                    {
                        "name": p.name,
                        "expression": p.expression,
                        "resolved": p.resolved_value
                    }
                    for p in exec_item.parameters
                ]
            })

            if len(matches) >= limit:
                break

        result["match_count"] = len(matches)
        result["matches"] = matches

        return result

    def compare_transaction_logs(
        self,
        log_path_1: str,
        log_path_2: str
    ) -> Dict[str, Any]:
        """
        Compare two transaction logs to identify differences.

        Use to understand why one transaction succeeded and another failed.

        Args:
            log_path_1: Path to first transaction log
            log_path_2: Path to second transaction log

        Returns:
            Comparison showing differences in CDOs, CLFs, and divergence point
        """
        log1 = self.parser.parse_file(log_path_1)
        log2 = self.parser.parse_file(log_path_2)

        # Compare CDOs and CLFs
        cdos_1 = set(log1.summary.unique_cdos)
        cdos_2 = set(log2.summary.unique_cdos)
        clfs_1 = set(log1.summary.unique_clfs)
        clfs_2 = set(log2.summary.unique_clfs)

        # Find divergence point
        divergence_point = None
        min_len = min(len(log1.clf_contexts), len(log2.clf_contexts))
        for i in range(min_len):
            ctx1 = log1.clf_contexts[i]
            ctx2 = log2.clf_contexts[i]
            if ctx1.cdo_name != ctx2.cdo_name or ctx1.context_name != ctx2.context_name:
                divergence_point = {
                    "index": i,
                    "log1": {
                        "cdo": ctx1.cdo_name,
                        "context": ctx1.context_name,
                        "line": ctx1.line_number
                    },
                    "log2": {
                        "cdo": ctx2.cdo_name,
                        "context": ctx2.context_name,
                        "line": ctx2.line_number
                    }
                }
                break

        return {
            "log1": {
                "file": log_path_1,
                "service": log1.summary.service_name,
                "success": log1.summary.success,
                "completion_message": log1.summary.completion_message,
                "error_message": log1.summary.error_message,
                "total_lines": log1.summary.total_lines,
                "total_function_calls": log1.summary.total_function_calls,
                "max_depth": log1.summary.max_depth,
                "errors": [
                    {"line": e.line_number, "type": e.error_type, "error_id": e.error_id}
                    for e in log1.errors
                ]
            },
            "log2": {
                "file": log_path_2,
                "service": log2.summary.service_name,
                "success": log2.summary.success,
                "completion_message": log2.summary.completion_message,
                "error_message": log2.summary.error_message,
                "total_lines": log2.summary.total_lines,
                "total_function_calls": log2.summary.total_function_calls,
                "max_depth": log2.summary.max_depth,
                "errors": [
                    {"line": e.line_number, "type": e.error_type, "error_id": e.error_id}
                    for e in log2.errors
                ]
            },
            "comparison": {
                "cdos_only_in_log1": sorted(cdos_1 - cdos_2),
                "cdos_only_in_log2": sorted(cdos_2 - cdos_1),
                "clfs_only_in_log1": sorted(clfs_1 - clfs_2),
                "clfs_only_in_log2": sorted(clfs_2 - clfs_1),
                "divergence_point": divergence_point
            }
        }
