"""
Component Design Document Parser.

Parses ALL content types from Component Design documents:
- CDO definitions (from Data Modeling and Business Logic sections)
- CLF sections with logic tables (from Business Logic section)
- Query definitions (from Queries section)
- Field Mappings (from Business Logic MAP sections)
"""

import os
import time
from typing import List, Dict, Any, Optional, Set

try:
    import docx
    DOCX_AVAILABLE = True
except ImportError:
    DOCX_AVAILABLE = False

from .models import (
    ContentType, ExtendedCDParseResult,
    CDODefinition, QueryDefinition, MappingDefinition, CLFDefinition,
)
from .section_parsers import (
    DocumentScanner, TableClassifier,
    DataModelingParser, BusinessLogicParser, QueryParser,
)


class ExtendedCDParser:
    """
    Extended parser for Component Design documents.

    Parses all content types:
    - cdos: CDO and field definitions
    - clfs: CLF sections (business logic)
    - queries: Query definitions
    - mappings: Field mappings

    Example:
        parser = ExtendedCDParser("path/to/document.docx")
        result = parser.parse(content_types=["cdos", "clfs", "queries"])

        print(f"CDOs: {result.total_cdos}")
        print(f"CLFs: {result.total_clfs}")
        print(f"Queries: {result.total_queries}")
    """

    # Valid content type strings
    VALID_CONTENT_TYPES = {"cdos", "clfs", "queries", "mappings", "all"}

    def __init__(self, docx_path: str):
        """
        Initialize the extended parser.

        Args:
            docx_path: Path to the .docx file

        Raises:
            ImportError: If python-docx is not installed
            FileNotFoundError: If document doesn't exist
        """
        if not DOCX_AVAILABLE:
            raise ImportError(
                "python-docx is required. Install with: pip install python-docx"
            )

        if not os.path.exists(docx_path):
            raise FileNotFoundError(f"Document not found: {docx_path}")

        self.docx_path = docx_path
        self.document_name = os.path.basename(docx_path)
        self.doc = docx.Document(docx_path)

        # Initialize components
        self.scanner = DocumentScanner(self.doc)
        self.classifier = TableClassifier()

        # Section parsers (lazy initialization)
        self._data_modeling_parser: Optional[DataModelingParser] = None
        self._business_logic_parser: Optional[BusinessLogicParser] = None
        self._query_parser: Optional[QueryParser] = None

        # Cached results
        self._scanned = False
        self._all_cdos: List[CDODefinition] = []
        self._all_queries: List[QueryDefinition] = []
        self._all_mappings: List[MappingDefinition] = []

    def parse(
        self,
        content_types: Optional[List[str]] = None,
        offset: int = 0,
        limit: int = 50,
        brief: bool = False
    ) -> ExtendedCDParseResult:
        """
        Parse the document and extract specified content types.

        Args:
            content_types: List of types to parse: ["cdos", "clfs", "queries", "mappings"]
                          Use ["all"] or None to parse everything
            offset: Skip first N items (for pagination, applies to each type)
            limit: Maximum items to return per type (default 50)
            brief: Return brief summaries only (less tokens)

        Returns:
            ExtendedCDParseResult with all extracted content
        """
        start_time = time.time()
        limit = min(limit, 100)  # Cap at 100 to prevent overflow

        # Normalize content types
        types_to_parse = self._normalize_content_types(content_types)

        result = ExtendedCDParseResult(
            success=True,
            document_path=self.docx_path,
            document_name=self.document_name,
            parse_time_seconds=0,
            total_cdos=0,
            total_clfs=0,
            total_queries=0,
            total_mappings=0,
            content_types_requested=list(types_to_parse),
            offset=offset,
            limit=limit,
        )

        try:
            # Scan document structure first
            if not self._scanned:
                self.scanner.scan()
                self._scanned = True

            # Parse CDOs first (CLFs are now integrated into CDOs)
            # Both "cdos" and "clfs" require CDO parsing
            if "cdos" in types_to_parse or "clfs" in types_to_parse:
                self._parse_cdos()
                result.total_cdos = len(self._all_cdos)

                # Count total CLFs from all CDOs
                all_clfs = self._get_all_clfs()
                result.total_clfs = len(all_clfs)

                # Always populate cdo_definitions if CDOs or CLFs requested
                # (CLFs are accessed via cdo_definitions.clfs)
                if "cdos" in types_to_parse:
                    result.cdo_definitions = self._paginate(self._all_cdos, offset, limit)
                elif "clfs" in types_to_parse:
                    # Need all CDOs to get all CLFs (pagination applied in tools.py)
                    result.cdo_definitions = self._all_cdos

            if "queries" in types_to_parse:
                self._parse_queries()
                result.total_queries = len(self._all_queries)
                result.query_definitions = self._paginate(self._all_queries, offset, limit)

            if "mappings" in types_to_parse:
                self._parse_mappings()
                result.total_mappings = len(self._all_mappings)
                result.mapping_definitions = self._paginate(self._all_mappings, offset, limit)

            # Check if there's more content
            result.has_more = any([
                offset + limit < result.total_cdos if "cdos" in types_to_parse else False,
                offset + limit < result.total_queries if "queries" in types_to_parse else False,
                offset + limit < result.total_mappings if "mappings" in types_to_parse else False,
            ])

            # Add warnings for empty results
            self._add_warnings(result, types_to_parse)

        except Exception as e:
            result.success = False
            result.errors.append(f"Parse error: {str(e)}")

        result.parse_time_seconds = time.time() - start_time
        return result

    def _normalize_content_types(self, content_types: Optional[List[str]]) -> Set[str]:
        """Normalize and validate content types."""
        if content_types is None or "all" in content_types:
            return {"cdos", "clfs", "queries", "mappings"}

        normalized = set()
        for ct in content_types:
            ct_lower = ct.lower().strip()
            if ct_lower in self.VALID_CONTENT_TYPES:
                if ct_lower == "all":
                    return {"cdos", "clfs", "queries", "mappings"}
                normalized.add(ct_lower)

        return normalized if normalized else {"clfs"}  # Default to CLFs

    def _paginate(self, items: List, offset: int, limit: int) -> List:
        """Apply pagination to a list."""
        return items[offset:offset + limit]

    def _parse_cdos(self):
        """Parse CDO definitions from Data Modeling and Business Logic."""
        if self._all_cdos:
            return  # Already parsed

        cdos = []

        # Parse from Data Modeling sections
        if not self._data_modeling_parser:
            self._data_modeling_parser = DataModelingParser(
                self.doc, self.scanner, self.classifier
            )
        dm_cdos = self._data_modeling_parser.parse_data_modeling_sections()
        cdos.extend(dm_cdos)

        # Parse from Business Logic sections
        if not self._business_logic_parser:
            self._business_logic_parser = BusinessLogicParser(
                self.doc, self.scanner, self.classifier
            )
        bl_cdos, _ = self._business_logic_parser.parse_business_logic_sections()
        cdos.extend(bl_cdos)

        # De-duplicate by CDO name, merging CLFs from duplicates
        cdo_map: Dict[str, CDODefinition] = {}
        for cdo in cdos:
            name = cdo.extracted.cdo_name
            if name not in cdo_map:
                cdo_map[name] = cdo
            else:
                # Merge CLFs from duplicate CDO (e.g., same CDO in Data Modeling and Business Logic)
                existing = cdo_map[name]
                if cdo.extracted.clfs:
                    existing.extracted.clfs.extend(cdo.extracted.clfs)
                # Also merge fields if the existing one has fewer
                if len(cdo.extracted.fields) > len(existing.extracted.fields):
                    existing.extracted.fields = cdo.extracted.fields

        self._all_cdos = list(cdo_map.values())

    def _get_all_clfs(self) -> List[CLFDefinition]:
        """Get all CLFs from all CDO definitions."""
        clfs = []
        for cdo in self._all_cdos:
            clfs.extend(cdo.extracted.clfs)
        return clfs

    def _parse_queries(self):
        """Parse Query definitions."""
        if self._all_queries:
            return  # Already parsed

        if not self._query_parser:
            self._query_parser = QueryParser(
                self.doc, self.scanner, self.classifier
            )

        self._all_queries = self._query_parser.parse_query_sections()

    def _parse_mappings(self):
        """Parse Mapping definitions from Business Logic."""
        if self._all_mappings:
            return  # Already parsed

        if not self._business_logic_parser:
            self._business_logic_parser = BusinessLogicParser(
                self.doc, self.scanner, self.classifier
            )

        _, self._all_mappings = self._business_logic_parser.parse_business_logic_sections()

    def _add_warnings(self, result: ExtendedCDParseResult, types_to_parse: Set[str]):
        """Add warnings for empty results."""
        if "cdos" in types_to_parse and result.total_cdos == 0:
            result.warnings.append(
                "No CDO definitions found. Document may not have 'Data Modeling' or 'Business Logic' sections."
            )

        if "clfs" in types_to_parse and result.total_clfs == 0:
            result.warnings.append(
                "No CLF sections found. Document may not have sections starting with 'CLF'."
            )

        if "queries" in types_to_parse and result.total_queries == 0:
            result.warnings.append(
                "No Query definitions found. Document may not have a 'Queries' section."
            )

    def get_document_summary(self) -> Dict[str, Any]:
        """
        Get a summary of the document structure without parsing all content.

        Returns:
            Dictionary with section counts and structure overview
        """
        if not self._scanned:
            self.scanner.scan()
            self._scanned = True

        return {
            "document_name": self.document_name,
            "section_summary": self.scanner.get_section_summary(),
            "data_modeling_sections": len(self.scanner.find_sections_by_type('data_modeling')),
            "business_logic_sections": len(self.scanner.find_sections_by_type('business_logic')),
            "query_sections": len(self.scanner.find_sections_by_type('queries')),
            "clf_sections": len(self.scanner.find_sections_by_type('clf')),
        }

    def parse_content_type(
        self,
        content_type: str,
        offset: int = 0,
        limit: int = 50
    ) -> Dict[str, Any]:
        """
        Parse a single content type.

        Convenience method for parsing just one type of content.

        Args:
            content_type: One of "cdos", "clfs", "queries", "mappings"
            offset: Skip first N items
            limit: Maximum items to return

        Returns:
            Dictionary with parse results for the specified type
        """
        result = self.parse(
            content_types=[content_type],
            offset=offset,
            limit=limit
        )
        return result.to_dict()


def parse_cd_document_extended(
    docx_path: str,
    content_types: Optional[List[str]] = None,
    offset: int = 0,
    limit: int = 50
) -> Dict[str, Any]:
    """
    Convenience function to parse a CD document with extended parsing.

    Args:
        docx_path: Path to .docx file
        content_types: Types to parse (default: all)
        offset: Pagination offset
        limit: Maximum items per type

    Returns:
        Dictionary with all parse results
    """
    parser = ExtendedCDParser(docx_path)
    result = parser.parse(
        content_types=content_types,
        offset=offset,
        limit=limit
    )
    return result.to_dict()
