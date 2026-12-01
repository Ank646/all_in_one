"""
Opcenter Component Design Document Parser module.

Parses Component Design (CD) documents to extract:
- CDOs with fields (from Data Modeling and Business Logic sections)
- CLFs with logic tables (from Business Logic section)
- Queries with SQL (from Queries section)
- Mappings (from Business Logic MAP sections)

Main classes:
- ExtendedCDParser: Parse ALL content types from CD documents
- CDParserTools: MCP tool interface for CD parsing

Example usage:
    from opcenter_mcp.cd_parser import ExtendedCDParser

    parser = ExtendedCDParser(r"C:\\path\\to\\document.docx")
    result = parser.parse(content_types=["cdos", "clfs", "queries"])

    print(f"CDOs: {result.total_cdos}")
    print(f"CLFs: {result.total_clfs}")
    print(f"Queries: {result.total_queries}")
"""

from .parser import ExtendedCDParser, parse_cd_document_extended

from .models import (
    ContentType,
    ExtendedCDParseResult,
    FieldDefinition,
    CDODefinition,
    QueryDefinition,
    MappingDefinition,
    CLFDefinition,
    CLFLogicTable,
)

from .tools import CDParserTools

__all__ = [
    # Parser
    'ExtendedCDParser',
    'parse_cd_document_extended',
    # Models
    'ContentType',
    'ExtendedCDParseResult',
    'FieldDefinition',
    'CDODefinition',
    'QueryDefinition',
    'MappingDefinition',
    'CLFDefinition',
    'CLFLogicTable',
    # Tools
    'CDParserTools',
]
