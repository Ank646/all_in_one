"""
Data models for Extended CD Document Parser.

All models use "extracted" data pattern:
- extracted: Actual content from the document (source of truth)
"""

from dataclasses import dataclass, field
from typing import List, Dict, Any, Optional
from enum import Enum


class ContentType(Enum):
    """Types of content that can be parsed from CD documents."""
    CDOS = "cdos"
    CLFS = "clfs"
    QUERIES = "queries"
    MAPPINGS = "mappings"


# =============================================================================
# CLF Definitions (Integrated with CDOs)
# =============================================================================

@dataclass
class CLFLogicTable:
    """Logic table extracted from CLF section."""
    headers: List[str]
    rows: List[Dict[str, str]]
    full_text: str  # Full text for logic extraction
    row_count: int


@dataclass
class CLFDefinitionExtracted:
    """Extracted CLF data from document."""
    clf_header: str  # The CLF header line as written (e.g., "CLF -> TI_ResourceTxn_...")
    clf_name: str  # Extracted name (e.g., "TI_ResourceTxn_IsSurveillanceRequired")
    content_paragraphs: List[str]  # Paragraphs following the header
    logic_table: Optional[CLFLogicTable]  # First table (usually contains logic)
    additional_tables: List[CLFLogicTable]  # Any other tables


@dataclass
class CLFDefinition:
    """Complete CLF definition from CD document."""
    extracted: CLFDefinitionExtracted
    parent_cdo: str  # CDO this CLF belongs to
    section_index: int  # Position within the CDO

    def to_dict(self) -> Dict[str, Any]:
        return {
            "section_index": self.section_index,
            "parent_cdo": self.parent_cdo,
            "clf_name": self.extracted.clf_name,
            "clf_header": self.extracted.clf_header,
            "content_paragraphs": self.extracted.content_paragraphs,
            "logic_table": {
                "headers": self.extracted.logic_table.headers,
                "rows": self.extracted.logic_table.rows,
                "full_text": self.extracted.logic_table.full_text,
                "row_count": self.extracted.logic_table.row_count,
            } if self.extracted.logic_table else None,
            "additional_tables": [
                {"headers": t.headers, "rows": t.rows, "full_text": t.full_text, "row_count": t.row_count}
                for t in self.extracted.additional_tables
            ],
        }

    def to_brief_dict(self) -> Dict[str, Any]:
        """Brief summary for list view."""
        return {
            "index": self.section_index,
            "parent_cdo": self.parent_cdo,
            "clf_name": self.extracted.clf_name,
            "has_logic_table": self.extracted.logic_table is not None,
        }


# =============================================================================
# Field and CDO Definitions
# =============================================================================

@dataclass
class FieldDefinitionExtracted:
    """Extracted field data from document tables."""
    field_name: str
    description: str
    field_type: str  # String, Integer, Object, etc.
    required: str  # NotRequired, UserRequired, SystemRequired
    selection_values: str  # Static values or query reference
    field_logic: str  # CLF or logic description


@dataclass
class FieldDefinition:
    """Complete field definition from CD document."""
    extracted: FieldDefinitionExtracted
    source_table_row: int  # Row index in source table

    def to_dict(self) -> Dict[str, Any]:
        return {
            "field_name": self.extracted.field_name,
            "description": self.extracted.description,
            "field_type": self.extracted.field_type,
            "required": self.extracted.required,
            "selection_values": self.extracted.selection_values,
            "field_logic": self.extracted.field_logic,
            "source_table_row": self.source_table_row
        }


@dataclass
class CDODefinitionExtracted:
    """Extracted CDO data from document."""
    cdo_name: str
    section_header: str  # The document section header
    description: str  # Description text if present
    fields: List[FieldDefinition]
    clfs: List['CLFDefinition']  # CLFs under this CDO
    source_section: str  # "Data Modeling" or "Business Logic"


@dataclass
class CDODefinition:
    """Complete CDO definition from CD document."""
    extracted: CDODefinitionExtracted
    section_index: int

    def to_dict(self) -> Dict[str, Any]:
        return {
            "section_index": self.section_index,
            "cdo_name": self.extracted.cdo_name,
            "section_header": self.extracted.section_header,
            "description": self.extracted.description,
            "source_section": self.extracted.source_section,
            "fields": [f.to_dict() for f in self.extracted.fields],
            "field_count": len(self.extracted.fields),
            "clfs": [c.to_dict() for c in self.extracted.clfs],
            "clf_count": len(self.extracted.clfs),
        }

    def to_brief_dict(self) -> Dict[str, Any]:
        """Brief summary for list view."""
        return {
            "index": self.section_index,
            "cdo_name": self.extracted.cdo_name,
            "field_count": len(self.extracted.fields),
            "clf_count": len(self.extracted.clfs),
            "source_section": self.extracted.source_section,
        }


# =============================================================================
# Query Definitions
# =============================================================================

@dataclass
class QueryParameterExtracted:
    """Extracted query parameter from document."""
    name: str
    description: str
    data_type: str


@dataclass
class QueryColumnExtracted:
    """Extracted query output column from document."""
    name: str
    description: str
    data_type: str


@dataclass
class QueryDefinitionExtracted:
    """Extracted query data from document."""
    query_name: str
    section_header: str
    description: str
    input_parameters: List[QueryParameterExtracted]
    output_columns: List[QueryColumnExtracted]
    sql_text: str  # The SQL query text


@dataclass
class QueryDefinition:
    """Complete query definition from CD document."""
    extracted: QueryDefinitionExtracted
    section_index: int

    def to_dict(self) -> Dict[str, Any]:
        return {
            "section_index": self.section_index,
            "query_name": self.extracted.query_name,
            "section_header": self.extracted.section_header,
            "description": self.extracted.description,
            "input_parameters": [
                {"name": p.name, "description": p.description, "data_type": p.data_type}
                for p in self.extracted.input_parameters
            ],
            "output_columns": [
                {"name": c.name, "description": c.description, "data_type": c.data_type}
                for c in self.extracted.output_columns
            ],
            "sql_text": self.extracted.sql_text,
        }

    def to_brief_dict(self) -> Dict[str, Any]:
        """Brief summary for list view."""
        return {
            "index": self.section_index,
            "query_name": self.extracted.query_name,
            "param_count": len(self.extracted.input_parameters),
            "column_count": len(self.extracted.output_columns),
        }


# =============================================================================
# Mapping Definitions (MAP sections in Business Logic)
# =============================================================================

@dataclass
class MappingEntryExtracted:
    """Single mapping entry from a MAP table."""
    source_field: str
    target_field: str


@dataclass
class MappingDefinitionExtracted:
    """Extracted mapping data from document."""
    mapping_name: str
    section_header: str
    description: str
    entries: List[MappingEntryExtracted]


@dataclass
class MappingDefinition:
    """Complete mapping definition from CD document."""
    extracted: MappingDefinitionExtracted
    section_index: int

    def to_dict(self) -> Dict[str, Any]:
        return {
            "section_index": self.section_index,
            "mapping_name": self.extracted.mapping_name,
            "section_header": self.extracted.section_header,
            "description": self.extracted.description,
            "entries": [
                {"source": e.source_field, "target": e.target_field}
                for e in self.extracted.entries
            ],
            "entry_count": len(self.extracted.entries),
        }

    def to_brief_dict(self) -> Dict[str, Any]:
        """Brief summary for list view."""
        return {
            "index": self.section_index,
            "mapping_name": self.extracted.mapping_name,
            "entry_count": len(self.extracted.entries),
        }


# =============================================================================
# Document Section Model
# =============================================================================

@dataclass
class DocumentSection:
    """Represents a section in the document hierarchy."""
    heading_text: str
    heading_level: int  # 1 = Heading 1, 2 = Heading 2, etc.
    start_index: int  # Element index in document
    end_index: int  # Element index where section ends
    parent_section: Optional['DocumentSection'] = None
    child_sections: List['DocumentSection'] = field(default_factory=list)

    def get_full_path(self) -> str:
        """Get full section path (e.g., 'Business Logic > Container > Fields')."""
        parts = []
        current = self
        while current:
            parts.insert(0, current.heading_text)
            current = current.parent_section
        return " > ".join(parts)


# =============================================================================
# Extended Parse Result
# =============================================================================

@dataclass
class ExtendedCDParseResult:
    """
    Result of parsing a Component Design document with all content types.

    Contains:
    - cdo_definitions: CDO definitions with their fields and CLFs (from Business Logic)
    - query_definitions: Query definitions from Queries section
    - mapping_definitions: Field mappings from Business Logic MAP sections

    Note: CLFs are now integrated into CDO definitions (cdo.extracted.clfs)
    """
    success: bool
    document_path: str
    document_name: str
    parse_time_seconds: float

    # Content counts
    total_cdos: int
    total_clfs: int
    total_queries: int
    total_mappings: int

    # Content (after pagination)
    cdo_definitions: List[CDODefinition] = field(default_factory=list)
    query_definitions: List[QueryDefinition] = field(default_factory=list)
    mapping_definitions: List[MappingDefinition] = field(default_factory=list)

    # Document structure
    section_tree: List[DocumentSection] = field(default_factory=list)

    # Pagination
    offset: int = 0
    limit: int = 0
    has_more: bool = False
    content_types_requested: List[str] = field(default_factory=list)

    errors: List[str] = field(default_factory=list)
    warnings: List[str] = field(default_factory=list)

    def get_all_clfs(self) -> List[CLFDefinition]:
        """Get all CLFs from all CDOs as a flat list."""
        clfs = []
        for cdo in self.cdo_definitions:
            clfs.extend(cdo.extracted.clfs)
        return clfs

    def to_dict(self, brief: bool = False) -> Dict[str, Any]:
        """Convert to dictionary."""
        all_clfs = self.get_all_clfs()

        result = {
            "success": self.success,
            "document_name": self.document_name,
            "document_path": self.document_path,
            "parse_time_seconds": round(self.parse_time_seconds, 3),
            "content_types_requested": self.content_types_requested,
            "totals": {
                "cdos": self.total_cdos,
                "clfs": self.total_clfs,
                "queries": self.total_queries,
                "mappings": self.total_mappings,
            },
            "returned_counts": {
                "cdos": len(self.cdo_definitions),
                "clfs": len(all_clfs),
                "queries": len(self.query_definitions),
                "mappings": len(self.mapping_definitions),
            },
            "pagination": {
                "offset": self.offset,
                "limit": self.limit,
                "has_more": self.has_more,
            },
            "errors": self.errors,
            "warnings": self.warnings,
        }

        # Add content based on brief flag
        if brief:
            result["cdo_definitions"] = [c.to_brief_dict() for c in self.cdo_definitions]
            result["clf_sections"] = [c.to_brief_dict() for c in all_clfs]
            result["query_definitions"] = [q.to_brief_dict() for q in self.query_definitions]
            result["mapping_definitions"] = [m.to_brief_dict() for m in self.mapping_definitions]
        else:
            result["cdo_definitions"] = [c.to_dict() for c in self.cdo_definitions]
            result["clf_sections"] = [c.to_dict() for c in all_clfs]
            result["query_definitions"] = [q.to_dict() for q in self.query_definitions]
            result["mapping_definitions"] = [m.to_dict() for m in self.mapping_definitions]

        return result

    def get_summary(self) -> Dict[str, Any]:
        """Get a summary of what was parsed."""
        all_clfs = self.get_all_clfs()
        return {
            "document": self.document_name,
            "success": self.success,
            "totals": {
                "cdos": self.total_cdos,
                "clfs": self.total_clfs,
                "queries": self.total_queries,
                "mappings": self.total_mappings,
            },
            "cdo_names": [c.extracted.cdo_name for c in self.cdo_definitions],
            "clf_names": [c.extracted.clf_name for c in all_clfs],
            "query_names": [q.extracted.query_name for q in self.query_definitions],
        }
