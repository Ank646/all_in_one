"""
Data Modeling Parser for Extended CD Document Parser.

Parses CDO and field definitions from the "Data Modeling" section.
Typically contains 6-column tables with:
- Field Name
- Description
- Type
- Required
- Selection Values
- Field Logic
"""

import re
from typing import List, Dict, Any, Optional, Tuple
from .table_classifier import TableClassifier, TableType, ClassifiedTable
from .document_scanner import SectionInfo
from ..models import (
    FieldDefinition, FieldDefinitionExtracted,
    CDODefinition, CDODefinitionExtracted
)


class DataModelingParser:
    """
    Parses CDO and field definitions from Data Modeling sections.
    """


    def __init__(self, doc, scanner, classifier: TableClassifier):
        """
        Initialize parser.

        Args:
            doc: python-docx Document
            scanner: DocumentScanner instance
            classifier: TableClassifier instance
        """
        self.doc = doc
        self.scanner = scanner
        self.classifier = classifier

    def parse_data_modeling_sections(self) -> List[CDODefinition]:
        """
        Find and parse all Data Modeling sections.

        Returns:
            List of CDODefinition objects
        """
        cdo_definitions = []
        section_index = 0

        # Find data modeling sections
        data_sections = self.scanner.find_sections_by_type('data_modeling')

        for section in data_sections:
            # Parse this section and ALL its children recursively
            cdos = self._parse_section_recursive(section, section_index)
            cdo_definitions.extend(cdos)
            section_index += len(cdos)

        return cdo_definitions

    def _parse_section_recursive(self, section: SectionInfo, start_index: int) -> List[CDODefinition]:
        """Parse a section and all its child sections recursively."""
        cdos = []

        # Get all elements from this section to the end (including children)
        all_elements = self._get_section_elements_with_children(section)

        # Parse CDOs from these elements
        cdos = self._parse_elements_for_cdos(all_elements, section, start_index)

        return cdos

    def _get_section_elements_with_children(self, section: SectionInfo) -> List[Tuple[str, Any, Optional[str]]]:
        """
        Get all elements from a section including all child sections.
        Returns list of (elem_type, elem, current_heading) tuples.
        """
        elements = self.scanner.get_elements()
        result = []

        # Find the actual end - either next sibling at same/higher level or document end
        end_index = len(elements)
        all_sections = self.scanner.get_sections()

        for sec in all_sections:
            if sec.start_element_index > section.start_element_index:
                if sec.heading_level <= section.heading_level:
                    end_index = sec.start_element_index
                    break

        # Collect elements with their section context
        current_heading = section.heading_text

        for i in range(section.start_element_index, end_index):
            elem_type, elem = elements[i]

            # Track current heading for context
            if elem_type == 'paragraph':
                # Check if this is a heading (would be a child section)
                for sec in all_sections:
                    if sec.start_element_index == i:
                        current_heading = sec.heading_text
                        break

            result.append((elem_type, elem, current_heading))

        return result

    def _parse_elements_for_cdos(
        self,
        elements: List[Tuple[str, Any, Optional[str]]],
        parent_section: SectionInfo,
        start_index: int
    ) -> List[CDODefinition]:
        """Parse elements to extract CDO definitions."""
        cdos = []

        current_cdo_name = ""
        current_cdo_header = ""
        current_description = ""
        current_fields: List[FieldDefinition] = []
        last_heading = ""
        hit_table = False  # Track if we've hit a table (stop accumulating description)

        for elem_type, elem, heading in elements:
            # Track heading changes - each heading could be a CDO name
            if heading != last_heading:
                # Save previous CDO (even without fields, if it has description)
                if current_cdo_name and (current_fields or current_description):
                    cdo = self._create_cdo_definition(
                        current_cdo_name,
                        current_cdo_header,
                        current_description,
                        current_fields,
                        "Data Modeling",
                        start_index + len(cdos)
                    )
                    cdos.append(cdo)

                # Reset for new CDO
                current_fields = []
                current_description = ""
                hit_table = False

                # Check if heading looks like a CDO name
                cdo_name = self._extract_cdo_name_from_heading(heading)
                if cdo_name:
                    current_cdo_name = cdo_name
                    current_cdo_header = heading
                else:
                    # Not a CDO heading, clear current CDO context
                    current_cdo_name = ""
                    current_cdo_header = ""

                last_heading = heading

            if elem_type == 'paragraph':
                text = elem.text.strip()
                # Only accumulate description before hitting first table
                if text and current_cdo_name and not hit_table:
                    # Skip if it's a heading itself
                    if text != heading:
                        # Accumulate multiple paragraphs for description
                        if current_description:
                            current_description += '\n' + text
                        else:
                            current_description = text

            elif elem_type == 'table':
                hit_table = True  # Stop accumulating description after first table
                classified = self.classifier.classify(elem, context_hint='data_modeling')

                if classified.table_type == TableType.FIELD_DEFINITION:
                    fields = self._parse_field_table(classified)
                    current_fields.extend(fields)

        # Save last CDO (even without fields, if it has description)
        if current_cdo_name and (current_fields or current_description):
            cdo = self._create_cdo_definition(
                current_cdo_name,
                current_cdo_header,
                current_description,
                current_fields,
                "Data Modeling",
                start_index + len(cdos)
            )
            cdos.append(cdo)

        return cdos

    def _extract_cdo_name_from_heading(self, heading: str) -> Optional[str]:
        """Extract CDO name from a section heading."""
        # Skip generic headings
        skip_headings = ['data', 'modeling', 'data modeling', 'fields', 'assumptions',
                        'configured through', 'description', 'overview']
        if heading.lower().strip() in skip_headings:
            return None

        # Check for TI_ prefix
        match = re.search(r'(TI_[A-Za-z0-9_]+)', heading)
        if match:
            return match.group(1)

        # Check for known CDO name patterns (PascalCase, at least 3 chars)
        match = re.search(r'^([A-Z][a-zA-Z]+(?:Attributes|Txn|Maint)?)$', heading.strip())
        if match:
            name = match.group(1)
            if len(name) >= 3 and name.lower() not in skip_headings:
                return name

        return None

    def _parse_section(self, section: SectionInfo, start_index: int) -> List[CDODefinition]:
        """Parse a single Data Modeling section."""
        cdos = []
        elements = self.scanner.get_elements_in_section(section)

        current_cdo_name = ""
        current_cdo_header = section.heading_text
        current_description = ""
        current_fields: List[FieldDefinition] = []
        hit_table = False  # Track if we've hit a table (stop accumulating description)

        for elem_type, elem in elements:
            if elem_type == 'paragraph':
                text = elem.text.strip()
                if not text:
                    continue

                # Check if this is a CDO name header
                cdo_name = self._extract_cdo_name(text)
                if cdo_name:
                    # Save previous CDO if we have fields
                    if current_cdo_name and current_fields:
                        cdo = self._create_cdo_definition(
                            current_cdo_name,
                            current_cdo_header,
                            current_description,
                            current_fields,
                            "Data Modeling",
                            start_index + len(cdos)
                        )
                        cdos.append(cdo)

                    # Start new CDO
                    current_cdo_name = cdo_name
                    current_cdo_header = text
                    current_description = ""
                    current_fields = []
                    hit_table = False
                elif current_cdo_name and not hit_table:
                    # Accumulate description paragraphs (before first table)
                    if current_description:
                        current_description += '\n' + text
                    else:
                        current_description = text

            elif elem_type == 'table':
                hit_table = True  # Stop accumulating description after first table
                classified = self.classifier.classify(elem, context_hint='data_modeling')

                if classified.table_type == TableType.FIELD_DEFINITION:
                    fields = self._parse_field_table(classified)
                    current_fields.extend(fields)

        # Save last CDO
        if current_cdo_name and current_fields:
            cdo = self._create_cdo_definition(
                current_cdo_name,
                current_cdo_header,
                current_description,
                current_fields,
                "Data Modeling",
                start_index + len(cdos)
            )
            cdos.append(cdo)

        # If no CDOs found with names, try to create one from section
        if not cdos and elements:
            fields = []
            for elem_type, elem in elements:
                if elem_type == 'table':
                    classified = self.classifier.classify(elem, context_hint='data_modeling')
                    if classified.table_type == TableType.FIELD_DEFINITION:
                        fields.extend(self._parse_field_table(classified))

            if fields:
                cdo_name = self._infer_cdo_name_from_section(section)
                cdo = self._create_cdo_definition(
                    cdo_name,
                    section.heading_text,
                    "",
                    fields,
                    "Data Modeling",
                    start_index
                )
                cdos.append(cdo)

        return cdos

    def _extract_cdo_name(self, text: str) -> Optional[str]:
        """Extract CDO name from text if it looks like a CDO declaration."""
        # Pattern: "CDO: TI_MyObject" or "TI_MyObject CDO" or just "TI_MyObject"
        patterns = [
            r'CDO[:\s]+([A-Za-z_][A-Za-z0-9_]+)',
            r'(TI_[A-Za-z0-9_]+)\s*(?:CDO)?',
            r'^([A-Z][a-zA-Z]+(?:Maint|Txn|Service)?)\s*$',
        ]

        for pattern in patterns:
            match = re.search(pattern, text, re.IGNORECASE)
            if match:
                name = match.group(1)
                # Verify it looks like a CDO name
                if self._is_valid_cdo_name(name):
                    return name

        return None

    def _is_valid_cdo_name(self, name: str) -> bool:
        """Check if name looks like a valid CDO name."""
        if not name:
            return False
        # Must start with letter, can contain letters, numbers, underscores
        if not re.match(r'^[A-Za-z_][A-Za-z0-9_]*$', name):
            return False
        # Skip common non-CDO words
        skip_words = ['field', 'description', 'type', 'required', 'selection', 'logic',
                      'table', 'column', 'parameter', 'value', 'name', 'note']
        if name.lower() in skip_words:
            return False
        return True

    def _infer_cdo_name_from_section(self, section: SectionInfo) -> str:
        """Infer CDO name from section heading."""
        text = section.heading_text

        # Try to extract TI_ prefixed name
        match = re.search(r'(TI_[A-Za-z0-9_]+)', text)
        if match:
            return match.group(1)

        # Try to extract capitalized words
        words = re.findall(r'[A-Z][a-z]+', text)
        if words:
            return f"TI_{'_'.join(words[:2])}"

        return "TI_UnnamedCDO"

    def _parse_field_table(self, classified: ClassifiedTable) -> List[FieldDefinition]:
        """Parse a field definition table."""
        fields = []
        headers_lower = [h.lower() for h in classified.headers]

        # Map column names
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
        """Map field table columns to standardized names."""
        col_map = {}

        for header in headers_lower:
            if 'field' in header and 'name' in header or header == 'field':
                col_map['field'] = header
            elif 'desc' in header:
                col_map['description'] = header
            elif 'type' in header and 'data' not in header.lower():
                col_map['type'] = header
            elif 'data' in header and 'type' in header:
                col_map['type'] = header
            elif 'require' in header:
                col_map['required'] = header
            elif 'selection' in header or 'value' in header:
                col_map['selection'] = header
            elif 'logic' in header:
                col_map['logic'] = header

        # Fallback: use first column as field name
        if 'field' not in col_map and headers_lower:
            col_map['field'] = headers_lower[0]

        return col_map

    def _get_column_value(self, row: Dict[str, str], col_key: str) -> str:
        """Get value from row by column key (case-insensitive)."""
        if not col_key:
            return ""
        for key, value in row.items():
            if key.lower() == col_key.lower():
                return value
        return ""

    def _create_cdo_definition(
        self,
        cdo_name: str,
        section_header: str,
        description: str,
        fields: List[FieldDefinition],
        source_section: str,
        section_index: int
    ) -> CDODefinition:
        """Create a CDODefinition with extracted data."""
        extracted = CDODefinitionExtracted(
            cdo_name=cdo_name,
            section_header=section_header,
            description=description,
            fields=fields,
            clfs=[],  # Data Modeling CDOs don't have CLFs
            source_section=source_section,
        )

        return CDODefinition(
            extracted=extracted,
            section_index=section_index,
        )
