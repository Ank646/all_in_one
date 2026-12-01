"""
Table Classifier for Extended CD Document Parser.

Classifies tables by their column structure to determine content type:
- 6 columns: Field definitions (Field, Description, Type, Required, Selection Values, Field Logic)
- 3 columns (Operations): Page operations (Operation, Description, Notes)
- 3 columns (Variables): Page variables (Variable, Description, Type)
- 3 columns (Labels): Page labels (Label, Text, Notes)
- 3 columns (Params): Query parameters (Parameter, Description, Type)
- 3 columns (Columns): Query output columns (Column, Description, Type)
- 2 columns: Mappings (Source, Target)
- 1 column: CLF logic (single column with logic steps)
"""

import re
from typing import List, Dict, Any, Optional, Tuple
from enum import Enum
from dataclasses import dataclass


class TableType(Enum):
    """Types of tables found in CD documents."""
    FIELD_DEFINITION = "field_definition"  # 6-column field tables
    PAGE_OPERATIONS = "page_operations"  # 3-column operation tables
    PAGE_VARIABLES = "page_variables"  # 3-column variable tables
    PAGE_LABELS = "page_labels"  # 3-column label tables
    QUERY_PARAMETERS = "query_parameters"  # 3-column parameter tables
    QUERY_COLUMNS = "query_columns"  # 3-column output column tables
    MAPPING = "mapping"  # 2-column mapping tables
    CLF_LOGIC = "clf_logic"  # 1-column logic tables
    SQL_TEXT = "sql_text"  # SQL query text (often 1 column)
    UNKNOWN = "unknown"


@dataclass
class ClassifiedTable:
    """Result of table classification."""
    table_type: TableType
    headers: List[str]
    rows: List[Dict[str, str]]
    column_count: int
    row_count: int
    confidence: float  # 0.0 to 1.0
    raw_table: Any  # Original table object


class TableClassifier:
    """
    Classifies tables based on column structure and header patterns.
    """

    # Header patterns for each table type
    HEADER_PATTERNS = {
        TableType.FIELD_DEFINITION: {
            'required_headers': ['field', 'type'],
            'optional_headers': ['description', 'required', 'selection', 'logic'],
            'column_count': (4, 8),  # 4-8 columns
        },
        TableType.PAGE_OPERATIONS: {
            'required_headers': ['operation'],
            'optional_headers': ['description', 'notes', 'comment'],
            'column_count': (2, 4),
        },
        TableType.PAGE_VARIABLES: {
            'required_headers': ['variable'],
            'optional_headers': ['description', 'type', 'data type'],
            'column_count': (2, 4),
        },
        TableType.PAGE_LABELS: {
            'required_headers': ['label'],
            'optional_headers': ['text', 'value', 'notes'],
            'column_count': (2, 4),
        },
        TableType.QUERY_PARAMETERS: {
            'required_headers': ['parameter', 'input'],
            'optional_headers': ['description', 'type', 'data type'],
            'column_count': (2, 4),
        },
        TableType.QUERY_COLUMNS: {
            'required_headers': ['column', 'output'],
            'optional_headers': ['description', 'type', 'data type'],
            'column_count': (2, 4),
        },
        TableType.MAPPING: {
            'required_headers': [],
            'optional_headers': ['source', 'target', 'from', 'to', 'field', 'map'],
            'column_count': (2, 2),
        },
        TableType.CLF_LOGIC: {
            'required_headers': [],
            'optional_headers': ['logic', 'step', 'action', 'condition'],
            'column_count': (1, 1),
        },
        TableType.SQL_TEXT: {
            'required_headers': [],
            'optional_headers': ['sql', 'query', 'text'],
            'column_count': (1, 2),
        },
    }

    def classify(self, table, context_hint: str = "") -> ClassifiedTable:
        """
        Classify a table based on its structure.

        Args:
            table: python-docx Table object
            context_hint: Hint about context (e.g., "business_logic", "queries")

        Returns:
            ClassifiedTable with type, headers, and rows
        """
        if not table.rows:
            return ClassifiedTable(
                table_type=TableType.UNKNOWN,
                headers=[],
                rows=[],
                column_count=0,
                row_count=0,
                confidence=0.0,
                raw_table=table,
            )

        # Extract headers and data
        headers = self._extract_headers(table)
        rows = self._extract_rows(table, headers)
        column_count = len(headers)
        row_count = len(rows)

        # Classify based on structure
        table_type, confidence = self._determine_type(headers, column_count, context_hint, rows)

        return ClassifiedTable(
            table_type=table_type,
            headers=headers,
            rows=rows,
            column_count=column_count,
            row_count=row_count,
            confidence=confidence,
            raw_table=table,
        )

    def _extract_headers(self, table) -> List[str]:
        """Extract and normalize header row."""
        if not table.rows:
            return []

        headers = []
        for cell in table.rows[0].cells:
            text = cell.text.strip()
            # Normalize header text
            text = re.sub(r'\s+', ' ', text)
            headers.append(text)

        return headers

    def _extract_rows(self, table, headers: List[str]) -> List[Dict[str, str]]:
        """Extract data rows as dictionaries."""
        rows = []

        for row in table.rows[1:]:
            row_data = {}
            for i, cell in enumerate(row.cells):
                if i < len(headers):
                    row_data[headers[i]] = cell.text.strip()
            # Only include non-empty rows
            if any(v.strip() for v in row_data.values()):
                rows.append(row_data)

        return rows

    def _determine_type(
        self,
        headers: List[str],
        column_count: int,
        context_hint: str,
        rows: List[Dict[str, str]]
    ) -> Tuple[TableType, float]:
        """
        Determine table type based on headers and context.

        Returns:
            Tuple of (TableType, confidence score)
        """
        headers_lower = [h.lower() for h in headers]
        best_type = TableType.UNKNOWN
        best_confidence = 0.0

        # Special case: 1-column tables
        if column_count == 1:
            # Check if it looks like SQL
            if rows and self._looks_like_sql(rows):
                return TableType.SQL_TEXT, 0.9
            # Check if it looks like CLF logic
            if rows and self._looks_like_clf_logic(rows):
                return TableType.CLF_LOGIC, 0.85
            return TableType.CLF_LOGIC, 0.5  # Default for 1-column

        # Special case: 2-column tables
        if column_count == 2:
            if self._looks_like_mapping(headers_lower, rows):
                return TableType.MAPPING, 0.8
            # Could also be SQL or parameters
            if rows and self._looks_like_sql(rows):
                return TableType.SQL_TEXT, 0.7

        # Check against each pattern
        for table_type, pattern in self.HEADER_PATTERNS.items():
            min_cols, max_cols = pattern['column_count']

            # Check column count
            if not (min_cols <= column_count <= max_cols):
                continue

            confidence = 0.0

            # Check required headers
            required_found = 0
            for req in pattern['required_headers']:
                if any(req in h for h in headers_lower):
                    required_found += 1

            if pattern['required_headers']:
                if required_found < len(pattern['required_headers']):
                    continue  # Missing required headers
                confidence += 0.4 * (required_found / len(pattern['required_headers']))

            # Check optional headers
            optional_found = 0
            for opt in pattern['optional_headers']:
                if any(opt in h for h in headers_lower):
                    optional_found += 1

            if pattern['optional_headers']:
                confidence += 0.3 * (optional_found / len(pattern['optional_headers']))

            # Context hint bonus
            if context_hint:
                if table_type == TableType.FIELD_DEFINITION and context_hint in ['data_modeling', 'business_logic']:
                    confidence += 0.2
                elif table_type in [TableType.QUERY_PARAMETERS, TableType.QUERY_COLUMNS, TableType.SQL_TEXT] and context_hint == 'queries':
                    confidence += 0.2
                elif table_type in [TableType.PAGE_OPERATIONS, TableType.PAGE_VARIABLES, TableType.PAGE_LABELS] and context_hint == 'web_pages':
                    confidence += 0.2
                elif table_type == TableType.CLF_LOGIC and context_hint == 'business_logic':
                    confidence += 0.2

            # Column count match bonus
            if min_cols == max_cols and column_count == min_cols:
                confidence += 0.1

            if confidence > best_confidence:
                best_confidence = confidence
                best_type = table_type

        # Final fallback based on column count
        if best_type == TableType.UNKNOWN:
            if column_count >= 4:
                best_type = TableType.FIELD_DEFINITION
                best_confidence = 0.3
            elif column_count == 3:
                best_type = TableType.PAGE_OPERATIONS  # Generic 3-column
                best_confidence = 0.3

        return best_type, min(best_confidence, 1.0)

    def _looks_like_sql(self, rows: List[Dict[str, str]]) -> bool:
        """Check if rows look like SQL content."""
        sql_keywords = ['select', 'from', 'where', 'join', 'insert', 'update', 'delete', 'and', 'or']
        text = ' '.join(
            ' '.join(v for v in row.values() if v)
            for row in rows
        ).lower()

        keyword_count = sum(1 for kw in sql_keywords if kw in text)
        return keyword_count >= 2

    def _looks_like_clf_logic(self, rows: List[Dict[str, str]]) -> bool:
        """Check if rows look like CLF logic steps."""
        clf_patterns = ['if ', 'else', 'foreach', 'setfield', 'call(', 'clf::', 'execute']
        text = ' '.join(
            ' '.join(v for v in row.values() if v)
            for row in rows
        ).lower()

        pattern_count = sum(1 for p in clf_patterns if p in text)
        return pattern_count >= 1

    def _looks_like_mapping(self, headers_lower: List[str], rows: List[Dict[str, str]]) -> bool:
        """Check if table looks like a field mapping."""
        # Check headers
        mapping_keywords = ['source', 'target', 'from', 'to', 'field', 'input', 'output']
        header_match = any(any(kw in h for kw in mapping_keywords) for h in headers_lower)

        # Check if rows have CDO-like field references
        if rows:
            text = ' '.join(
                ' '.join(v for v in row.values() if v)
                for row in rows
            )
            has_field_refs = '.' in text or 'CLF::' in text

            return header_match or has_field_refs

        return header_match

    def get_table_text(self, table) -> str:
        """Get all text from a table as a single string."""
        lines = []
        for row in table.rows:
            line = ' | '.join(cell.text.strip() for cell in row.cells)
            if line.replace('|', '').strip():
                lines.append(line)
        return '\n'.join(lines)
