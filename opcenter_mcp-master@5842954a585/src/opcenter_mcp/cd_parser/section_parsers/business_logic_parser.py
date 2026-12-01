"""
Business Logic Parser for Extended CD Document Parser.

Parses the "Business Logic" section which contains:
- CDO definitions with their fields and CLFs
- Field mappings (MAP sections)

Document structure:
  [Heading 1] Business Logic
    [Heading 2] CDO Name (e.g., ResourceTxn)
      - Description paragraph
      [Heading 3] Fields
        - Field table
      [Heading 3] CLF -> TI_CDO_MethodName
        - CLF description
        - Logic table
      [Heading 3] MAP -> SourceToTarget
        - Mapping table
"""

import re
from typing import List, Dict, Any, Optional, Tuple
from .table_classifier import TableClassifier, TableType, ClassifiedTable
from .document_scanner import SectionInfo, DocumentScanner
from ..models import (
    FieldDefinition, FieldDefinitionExtracted,
    CDODefinition, CDODefinitionExtracted,
    MappingDefinition, MappingDefinitionExtracted,
    MappingEntryExtracted,
    CLFDefinition, CLFDefinitionExtracted,
    CLFLogicTable,
)


class BusinessLogicParser:
    """
    Parses Business Logic sections containing CDOs with Fields, CLFs, and Mappings.
    """

    def __init__(self, doc, scanner: DocumentScanner, classifier: TableClassifier):
        self.doc = doc
        self.scanner = scanner
        self.classifier = classifier

    def parse_business_logic_sections(self) -> Tuple[List[CDODefinition], List[MappingDefinition]]:
        """
        Parse all Business Logic content.

        Returns:
            Tuple of (CDODefinitions with CLFs, MappingDefinitions)
        """
        cdo_definitions = []
        mapping_definitions = []

        # Get all document elements
        elements = self.scanner.get_elements()

        # Find the Business Logic section (Heading 1)
        bl_start = None
        bl_end = len(elements)

        for i, (elem_type, elem) in enumerate(elements):
            if elem_type == 'paragraph':
                text = elem.text.strip()
                style = elem.style.name if elem.style else ""

                if text.lower() == 'business logic' and style == 'Heading 1':
                    bl_start = i
                    continue

                # Find end (next Heading 1)
                if bl_start is not None and style == 'Heading 1':
                    bl_end = i
                    break

        if bl_start is None:
            return cdo_definitions, mapping_definitions

        # Parse content within Business Logic section
        cdo_definitions, mapping_definitions = self._parse_business_logic_content(
            elements, bl_start + 1, bl_end
        )

        return cdo_definitions, mapping_definitions

    def _parse_business_logic_content(
        self,
        elements: List[Tuple[str, Any]],
        start_idx: int,
        end_idx: int
    ) -> Tuple[List[CDODefinition], List[MappingDefinition]]:
        """Parse CDOs, CLFs, and mappings from Business Logic section."""
        cdos = []
        mappings = []

        # Current parsing state
        current_cdo = None  # Dict with cdo data
        current_subsection = None  # 'fields', 'clf', 'map', None
        current_clf = None  # Dict with clf data
        current_map_name = ""

        cdo_index = 0
        clf_index = 0
        mapping_index = 0

        for i in range(start_idx, end_idx):
            elem_type, elem = elements[i]

            if elem_type != 'paragraph' and elem_type != 'table':
                continue

            if elem_type == 'paragraph':
                text = elem.text.strip()
                if not text:
                    continue

                style = elem.style.name if elem.style else ""

                # Check for Heading 2 (CDO Name)
                if style == 'Heading 2':
                    # Save previous CDO
                    if current_cdo:
                        self._save_pending_clf(current_cdo, current_clf)
                        cdos.append(self._finalize_cdo(current_cdo, cdo_index))
                        cdo_index += 1

                    # Check if this is a CDO name
                    cdo_name = self._extract_cdo_name_from_heading(text)
                    if cdo_name:
                        current_cdo = {
                            'name': cdo_name,
                            'header': text,
                            'description': '',
                            'fields': [],
                            'clfs': [],
                        }
                        current_subsection = None
                        current_clf = None
                        clf_index = 0
                    else:
                        current_cdo = None
                    continue

                # Check for Heading 3 or 4 (Subsections, CLFs, and MAPs)
                if style in ('Heading 3', 'Heading 4'):
                    text_lower = text.lower()

                    # CLF can be at Heading 3 OR Heading 4
                    is_clf = (text_lower.startswith('clf') or
                              ('-> ti_' in text_lower and not text_lower.startswith('map')))
                    if is_clf:
                        # Save any pending CLF before starting new one
                        if current_cdo and current_clf:
                            self._save_pending_clf(current_cdo, current_clf)

                        # Start new CLF
                        current_subsection = 'clf'
                        clf_name = self._extract_clf_name(text)
                        current_clf = {
                            'name': clf_name,
                            'header': text,
                            'paragraphs': [],
                            'tables': [],
                        }
                        clf_index += 1
                        continue

                    # MAP can be at Heading 3 OR Heading 4 (under Executions)
                    if text_lower.startswith('map'):
                        # Save any pending CLF before switching to MAP
                        if current_cdo and current_clf:
                            self._save_pending_clf(current_cdo, current_clf)
                            current_clf = None

                        current_subsection = 'map'
                        current_map_name = self._extract_map_name(text)
                        continue

                    # Other subsections are typically at Heading 3
                    if style == 'Heading 3':
                        # Save any pending CLF before changing subsection
                        if current_cdo and current_clf:
                            self._save_pending_clf(current_cdo, current_clf)
                            current_clf = None

                        if text_lower == 'fields':
                            current_subsection = 'fields'
                        elif text_lower in ['validations', 'executions', 'assumptions']:
                            current_subsection = text_lower
                        else:
                            current_subsection = None
                        continue

                # Process content based on subsection
                if current_cdo is None:
                    continue

                if current_subsection == 'clf' and current_clf:
                    # Add paragraph to current CLF
                    current_clf['paragraphs'].append(text)
                elif current_subsection is None:
                    # Description paragraph (before any subsection)
                    # Accumulate multiple paragraphs
                    if current_cdo['description']:
                        current_cdo['description'] += '\n' + text
                    else:
                        current_cdo['description'] = text

            elif elem_type == 'table':
                if current_cdo is None:
                    continue

                classified = self.classifier.classify(elem, context_hint='business_logic')

                if current_subsection == 'fields':
                    if classified.table_type == TableType.FIELD_DEFINITION:
                        fields = self._parse_field_table(classified)
                        current_cdo['fields'].extend(fields)

                elif current_subsection == 'clf' and current_clf:
                    # Add table to current CLF
                    table_data = self._extract_table_data(elem)
                    if table_data:
                        current_clf['tables'].append(table_data)

                elif current_subsection == 'map':
                    if classified.table_type == TableType.MAPPING or classified.column_count == 2:
                        mapping = self._parse_mapping_table(
                            classified,
                            current_map_name or f"{current_cdo['name']}_Mapping",
                            f"MAP -> {current_map_name}",
                            "",
                            mapping_index
                        )
                        if mapping:
                            mappings.append(mapping)
                            mapping_index += 1

        # Save last CDO
        if current_cdo:
            self._save_pending_clf(current_cdo, current_clf)
            cdos.append(self._finalize_cdo(current_cdo, cdo_index))

        return cdos, mappings

    def _save_pending_clf(self, cdo: dict, clf: dict):
        """Save a pending CLF to the CDO."""
        if clf and clf.get('name'):
            clf_def = self._create_clf_definition(clf, cdo['name'], len(cdo['clfs']))
            cdo['clfs'].append(clf_def)

    def _create_clf_definition(self, clf_data: dict, parent_cdo: str, index: int) -> CLFDefinition:
        """Create CLFDefinition from parsed data."""
        # Process tables
        logic_table = None
        additional_tables = []

        for i, table in enumerate(clf_data['tables']):
            clf_table = CLFLogicTable(
                headers=table['headers'],
                rows=table['rows'],
                full_text=table['full_text'],
                row_count=table['row_count'],
            )
            if i == 0:
                logic_table = clf_table
            else:
                additional_tables.append(clf_table)

        extracted = CLFDefinitionExtracted(
            clf_header=clf_data['header'],
            clf_name=clf_data['name'],
            content_paragraphs=clf_data['paragraphs'],
            logic_table=logic_table,
            additional_tables=additional_tables,
        )

        return CLFDefinition(
            extracted=extracted,
            parent_cdo=parent_cdo,
            section_index=index,
        )

    def _finalize_cdo(self, cdo_data: dict, index: int) -> CDODefinition:
        """Create CDODefinition from parsed data."""
        extracted = CDODefinitionExtracted(
            cdo_name=cdo_data['name'],
            section_header=cdo_data['header'],
            description=cdo_data['description'],
            fields=cdo_data['fields'],
            clfs=cdo_data['clfs'],
            source_section='Business Logic',
        )
        return CDODefinition(
            extracted=extracted,
            section_index=index,
        )

    def _extract_cdo_name_from_heading(self, heading: str) -> Optional[str]:
        """Extract CDO name from section heading."""
        skip_headings = ['business logic', 'fields', 'validations', 'executions',
                        'assumptions', 'description', 'overview', 'methods']
        heading_lower = heading.lower().strip()
        if heading_lower in skip_headings:
            return None

        if heading_lower.startswith('map') or heading_lower.startswith('clf'):
            return None

        # Check for TI_ prefix (anywhere in heading, not just exact match)
        match = re.search(r'(TI_[A-Za-z0-9_]+)', heading.strip())
        if match:
            return match.group(1)

        # Check for PascalCase (at least 3 chars)
        match = re.match(r'^([A-Z][a-zA-Z0-9]+)$', heading.strip())
        if match:
            name = match.group(1)
            if len(name) >= 3 and name.lower() not in skip_headings:
                return name

        return None

    def _extract_clf_name(self, text: str) -> str:
        """Extract CLF name from header text."""
        # Pattern: "CLF -> TI_CDO_Method" or "CLF: TI_CDO_Method"
        match = re.search(r'(TI_[A-Za-z0-9_]+)', text)
        if match:
            return match.group(1)

        # Fallback: clean up the header
        cleaned = re.sub(r'^CLF\s*[-:>]+\s*', '', text, flags=re.IGNORECASE)
        cleaned = cleaned.strip().replace(' ', '_')
        return f"TI_{cleaned}" if not cleaned.startswith('TI_') else cleaned

    def _extract_map_name(self, text: str) -> str:
        """Extract mapping name from header text."""
        # Pattern: "MAP -> SourceToTarget"
        match = re.search(r'MAP\s*[-:>]+\s*(.+)', text, re.IGNORECASE)
        if match:
            name = match.group(1).strip()
            return name.replace(' ', '_')
        return "UnnamedMapping"

    def _extract_table_data(self, table) -> Optional[Dict[str, Any]]:
        """Extract table data."""
        if not table.rows:
            return None

        headers = [cell.text.strip() for cell in table.rows[0].cells]
        rows = []

        for row in table.rows[1:]:
            row_data = {}
            for i, cell in enumerate(row.cells):
                if i < len(headers):
                    row_data[headers[i]] = cell.text.strip()
            if any(row_data.values()):
                rows.append(row_data)

        full_text_lines = []
        for row in table.rows:
            line = ' | '.join(cell.text.strip() for cell in row.cells)
            if line.replace('|', '').strip():
                full_text_lines.append(line)

        return {
            'headers': headers,
            'rows': rows,
            'full_text': '\n'.join(full_text_lines),
            'row_count': len(rows)
        }

    def _parse_field_table(self, classified: ClassifiedTable) -> List[FieldDefinition]:
        """Parse a field definition table."""
        fields = []
        headers_lower = [h.lower() for h in classified.headers]
        col_map = self._map_field_columns(headers_lower)

        for row_idx, row in enumerate(classified.rows):
            field_name = self._get_column_value(row, col_map.get('field', ''))
            if not field_name:
                continue

            extracted = FieldDefinitionExtracted(
                field_name=field_name,
                description=self._get_column_value(row, col_map.get('description', '')),
                field_type=self._get_column_value(row, col_map.get('type', '')),
                required=self._get_column_value(row, col_map.get('required', '')),
                selection_values=self._get_column_value(row, col_map.get('selection', '')),
                field_logic=self._get_column_value(row, col_map.get('logic', '')),
            )

            fields.append(FieldDefinition(
                extracted=extracted,
                source_table_row=row_idx,
            ))

        return fields

    def _map_field_columns(self, headers_lower: List[str]) -> Dict[str, str]:
        """Map field table columns."""
        col_map = {}

        for header in headers_lower:
            # Check 'logic' first - "Field Logic" header should map to logic, not field
            if 'logic' in header:
                col_map['logic'] = header
            elif ('field' in header and 'name' in header) or header == 'field' or header == 'name':
                if 'field' not in col_map:
                    col_map['field'] = header
            elif 'desc' in header:
                col_map['description'] = header
            elif 'type' in header:
                col_map['type'] = header
            elif 'require' in header:
                col_map['required'] = header
            elif 'selection' in header or 'value' in header:
                col_map['selection'] = header

        if 'field' not in col_map and headers_lower:
            col_map['field'] = headers_lower[0]

        return col_map

    def _get_column_value(self, row: Dict[str, str], col_key: str) -> str:
        """Get value from row by column key."""
        if not col_key:
            return ""
        for key, value in row.items():
            if key.lower() == col_key.lower():
                return value
        return ""

    def _parse_mapping_table(
        self,
        classified: ClassifiedTable,
        mapping_name: str,
        section_header: str,
        description: str,
        section_index: int
    ) -> Optional[MappingDefinition]:
        """Parse a mapping table."""
        if classified.column_count != 2 or not classified.rows:
            return None

        entries = []
        for row in classified.rows:
            values = list(row.values())
            if len(values) >= 2:
                entries.append(MappingEntryExtracted(
                    source_field=values[0],
                    target_field=values[1],
                ))

        if not entries:
            return None

        extracted = MappingDefinitionExtracted(
            mapping_name=mapping_name,
            section_header=section_header,
            description=description,
            entries=entries,
        )

        return MappingDefinition(
            extracted=extracted,
            section_index=section_index,
        )
