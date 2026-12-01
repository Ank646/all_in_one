"""
Query Parser for Extended CD Document Parser.

Parses query definitions from the "Queries" section.
Structure:
  [Heading 1] Queries
    [Heading 2] TI_QueryName  <- Query Name
      - Description paragraph
      [Heading 3] Input Parameters
        - Parameter definitions in paragraphs
      [Heading 3] Returned Columns
        - Column definitions in paragraphs
      [Heading 3] Query Text
        - SQL in paragraphs
"""

import re
from typing import List, Dict, Any, Optional, Tuple
from .table_classifier import TableClassifier, TableType, ClassifiedTable
from .document_scanner import SectionInfo, DocumentScanner
from ..models import (
    QueryDefinition, QueryDefinitionExtracted,
    QueryParameterExtracted, QueryColumnExtracted,
)


class QueryParser:
    """
    Parses Query definitions from CD documents using heading hierarchy.
    """

    def __init__(self, doc, scanner: DocumentScanner, classifier: TableClassifier):
        self.doc = doc
        self.scanner = scanner
        self.classifier = classifier

    def parse_query_sections(self) -> List[QueryDefinition]:
        """
        Parse all queries from the Queries section.

        Returns:
            List of QueryDefinition objects
        """
        queries = []

        # Get all document elements
        elements = self.scanner.get_elements()

        # Find the main "Queries" heading (Heading 1)
        queries_start = None
        queries_end = len(elements)

        for i, (elem_type, elem) in enumerate(elements):
            if elem_type == 'paragraph':
                text = elem.text.strip()
                style = elem.style.name if elem.style else ""

                if text.lower() == 'queries' and style == 'Heading 1':
                    queries_start = i
                    continue

                # Find end (next Heading 1)
                if queries_start is not None and style == 'Heading 1':
                    queries_end = i
                    break

        if queries_start is None:
            return queries

        # Parse queries between start and end
        queries = self._parse_queries_section(elements, queries_start + 1, queries_end)
        return queries

    def _parse_queries_section(
        self,
        elements: List[Tuple[str, Any]],
        start_idx: int,
        end_idx: int
    ) -> List[QueryDefinition]:
        """Parse individual queries from the Queries section."""
        queries = []

        # Track current query
        current_query = None
        current_subsection = None  # 'input_params', 'output_cols', 'query_text'
        current_param = {}
        current_col = {}
        query_index = 0

        for i in range(start_idx, end_idx):
            elem_type, elem = elements[i]

            if elem_type != 'paragraph':
                continue

            text = elem.text.strip()
            if not text:
                continue

            style = elem.style.name if elem.style else ""

            # Check for Heading 2 (Query Name)
            if style == 'Heading 2':
                # Save previous query
                if current_query:
                    self._save_pending(current_query, current_param, current_col)
                    queries.append(self._finalize_query(current_query, query_index))
                    query_index += 1

                # Start new query
                current_query = {
                    'name': text,
                    'header': text,
                    'description': '',
                    'params': [],
                    'columns': [],
                    'sql': ''
                }
                current_subsection = None
                current_param = {}
                current_col = {}
                continue

            # Check for Heading 3 (Subsections)
            if style == 'Heading 3':
                text_lower = text.lower()
                if 'input param' in text_lower:
                    self._save_pending_param(current_query, current_param)
                    current_param = {}
                    current_subsection = 'input_params'
                elif 'returned col' in text_lower or 'output col' in text_lower:
                    self._save_pending_col(current_query, current_col)
                    current_col = {}
                    current_subsection = 'output_cols'
                elif 'query text' in text_lower:
                    current_subsection = 'query_text'
                continue

            # Process content based on current context
            if current_query is None:
                continue

            text_lower = text.lower()

            # Skip metadata lines
            if self._is_skip_line(text_lower):
                continue

            # Process based on subsection
            if current_subsection == 'input_params':
                self._process_param_line(text, current_param, current_query)
            elif current_subsection == 'output_cols':
                self._process_col_line(text, current_col, current_query)
            elif current_subsection == 'query_text':
                # Collect SQL text
                if not text_lower.startswith('database:') and not text_lower.startswith('the query text'):
                    current_query['sql'] += text + ' '
            elif current_subsection is None:
                # Before any subsection - this is the description
                if not current_query['description'] and not text_lower.startswith('type of query'):
                    current_query['description'] = text

        # Save last query
        if current_query:
            self._save_pending(current_query, current_param, current_col)
            queries.append(self._finalize_query(current_query, query_index))

        return queries

    def _process_param_line(self, text: str, current_param: dict, current_query: dict):
        """Process a line in the input parameters section."""
        text_lower = text.lower()

        # Check for new parameter name (contains – separator)
        if '–' in text or (' - ' in text and not text_lower.startswith('type:')):
            # Save previous param
            self._save_pending_param(current_query, current_param)
            current_param.clear()

            # Parse: "ParamName– Description"
            separator = '–' if '–' in text else ' - '
            parts = text.split(separator, 1)
            current_param['name'] = parts[0].strip()
            current_param['description'] = parts[1].strip() if len(parts) > 1 else ''
            return

        # Parse attribute lines
        if text_lower.startswith('type:'):
            current_param['data_type'] = text.split(':', 1)[1].strip()

    def _process_col_line(self, text: str, current_col: dict, current_query: dict):
        """Process a line in the returned columns section."""
        text_lower = text.lower()

        # Check for new column name
        if '–' in text or (' - ' in text and not text_lower.startswith('type:')):
            # Save previous col
            self._save_pending_col(current_query, current_col)
            current_col.clear()

            # Parse: "ColumnName– Description"
            separator = '–' if '–' in text else ' - '
            parts = text.split(separator, 1)
            current_col['name'] = parts[0].strip()
            current_col['description'] = parts[1].strip() if len(parts) > 1 else ''
            return

        # Parse attribute lines
        if text_lower.startswith('type:'):
            current_col['data_type'] = text.split(':', 1)[1].strip()

    def _save_pending(self, query: dict, param: dict, col: dict):
        """Save any pending param and col."""
        self._save_pending_param(query, param)
        self._save_pending_col(query, col)

    def _save_pending_param(self, query: dict, param: dict):
        """Save a pending parameter to the query."""
        if query and param and param.get('name'):
            query['params'].append(QueryParameterExtracted(
                name=param.get('name', ''),
                description=param.get('description', ''),
                data_type=param.get('data_type', ''),
            ))

    def _save_pending_col(self, query: dict, col: dict):
        """Save a pending column to the query."""
        if query and col and col.get('name'):
            query['columns'].append(QueryColumnExtracted(
                name=col.get('name', ''),
                description=col.get('description', ''),
                data_type=col.get('data_type', ''),
            ))

    def _finalize_query(self, query_data: dict, index: int) -> QueryDefinition:
        """Create final QueryDefinition from parsed data."""
        extracted = QueryDefinitionExtracted(
            query_name=query_data['name'],
            section_header=query_data['header'],
            description=query_data['description'],
            input_parameters=query_data['params'],
            output_columns=query_data['columns'],
            sql_text=query_data['sql'].strip(),
        )
        return QueryDefinition(
            extracted=extracted,
            section_index=index,
        )

    def _is_skip_line(self, text_lower: str) -> bool:
        """Check if this line should be skipped."""
        skip_patterns = [
            'the input parameters include',
            'the returned columns include',
            'the output columns include',
            'default param value',
            'required:',
            'islist:',
            'column name:',
        ]
        return any(p in text_lower for p in skip_patterns)
