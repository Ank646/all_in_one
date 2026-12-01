"""
MCP Tool interface for Component Design Document Parser.

Provides 1 tool:
- parse_cd_document: Parse CD documents for CDOs, CLFs, Queries, Mappings
"""

import os
from typing import Dict, Any, List, Optional
from .parser import ExtendedCDParser


class CDParserTools:
    """
    Tool class for Component Design document parsing.

    Parses all content types: CDOs, CLFs, Queries, Mappings.
    """

    def parse_cd_document(
        self,
        document_path: str,
        content_types: Optional[List[str]] = None,
        offset: int = 0,
        limit: int = 10,
        brief: bool = False
    ) -> Dict[str, Any]:
        """
        Parse a Component Design document and extract specified content types.

        PRIMARY tool for CD documents. Extracts:
        - CDOs with fields (from Data Modeling and Business Logic sections)
        - CLFs with logic tables (from Business Logic section)
        - Queries with SQL (from Queries section)
        - Mappings (from Business Logic MAP sections)

        For large documents, use pagination (offset/limit).

        Args:
            document_path: Absolute path to the .docx file
            content_types: Types to extract. Options:
                          - ["cdos"] - CDO definitions with fields, brief CLF info
                          - ["clfs"] - Full CLF details in flat list
                          - ["queries"] - Query definitions with SQL
                          - ["mappings"] - Field mappings
                          - ["all"] - Everything (default)
            offset: Skip first N items per type (pagination). Default: 0
            limit: Max items per type (default 10, max 50)
            brief: Return brief summaries only (less tokens). Default: false

        Returns:
            {
                "success": true/false,
                "document_name": "filename.docx",
                "totals": {
                    "cdos": 23,
                    "clfs": 44,
                    "queries": 5,
                    "mappings": 1
                },
                "pagination": {"offset": 0, "limit": 10, "has_more": true},

                // When content_types includes "cdos":
                "cdo_definitions": [
                    {
                        "cdo_name": "ResourceTxn",
                        "source_section": "Business Logic",
                        "fields": [{field_name, type, required, ...}],
                        "clf_count": 4,
                        "clf_names": ["TI_ResourceTxn_...", ...]
                    }
                ],

                // When content_types includes "clfs":
                "clf_sections": [
                    {
                        "clf_name": "TI_ResourceTxn_IsSurveillanceRequired",
                        "parent_cdo": "ResourceTxn",
                        "clf_header": "CLF -> TI_...",
                        "content_paragraphs": [...],
                        "logic_table": {headers, rows, full_text}
                    }
                ],

                // When content_types includes "queries":
                "query_definitions": [
                    {
                        "query_name": "TI_...",
                        "input_parameters": [{name, type}],
                        "output_columns": [{name, type}],
                        "sql_text": "SELECT ..."
                    }
                ],

                // When content_types includes "mappings":
                "mapping_definitions": [
                    {
                        "mapping_name": "TI_...",
                        "entries": [{source, target}, ...]
                    }
                ]
            }
        """
        # Validate inputs
        if not os.path.exists(document_path):
            return {
                "success": False,
                "error": f"Document not found: {document_path}"
            }

        if not document_path.lower().endswith('.docx'):
            return {
                "success": False,
                "error": "Only .docx files are supported"
            }

        # Normalize content_types
        if content_types is None:
            content_types = ["all"]

        valid_types = {"cdos", "clfs", "queries", "mappings", "all"}
        content_types_lower = [ct.lower() for ct in content_types]

        if not all(ct in valid_types for ct in content_types_lower):
            return {
                "success": False,
                "error": f"Invalid content_types. Valid options: {valid_types}"
            }

        # Determine what to parse
        if "all" in content_types_lower:
            parse_types = ["cdos", "clfs", "queries", "mappings"]
        else:
            parse_types = content_types_lower

        try:
            parser = ExtendedCDParser(document_path)

            # Always parse CDOs if CLFs requested (CLFs come from CDOs)
            internal_parse_types = list(parse_types)
            if "clfs" in parse_types and "cdos" not in parse_types:
                internal_parse_types.append("cdos")

            # When getting CLFs, don't paginate CDOs - we need all CDOs to get all CLFs
            # Pagination will be applied to the flat CLF list later
            cdo_limit = 1000 if "clfs" in parse_types else min(limit, 50)

            result = parser.parse(
                content_types=internal_parse_types,
                offset=0 if "clfs" in parse_types else offset,
                limit=cdo_limit
            )

            if not result.success:
                return {
                    "success": False,
                    "error": result.errors[0] if result.errors else "Parse failed",
                    "warnings": result.warnings
                }

            # Build response
            response = {
                "success": True,
                "document_name": result.document_name,
                "totals": {
                    "cdos": result.total_cdos,
                    "clfs": result.total_clfs,
                    "queries": result.total_queries,
                    "mappings": result.total_mappings,
                },
                "pagination": {
                    "offset": offset,
                    "limit": limit,
                    "has_more": result.has_more,
                },
                "errors": result.errors,
                "warnings": result.warnings,
            }

            # Add CDO definitions (with brief CLF info)
            if "cdos" in parse_types:
                # Apply pagination to CDOs
                paginated_cdos = result.cdo_definitions[offset:offset + limit]
                response["cdo_definitions"] = self._format_cdos(paginated_cdos, brief)

            # Add CLF sections (flat list with full details)
            if "clfs" in parse_types:
                all_clfs = result.get_all_clfs()
                # Apply pagination to CLFs
                paginated_clfs = all_clfs[offset:offset + limit]
                response["clf_sections"] = self._format_clfs(paginated_clfs, brief)

            # Add Query definitions
            if "queries" in parse_types:
                response["query_definitions"] = self._format_queries(
                    result.query_definitions, brief
                )

            # Add Mapping definitions
            if "mappings" in parse_types:
                response["mapping_definitions"] = self._format_mappings(
                    result.mapping_definitions, brief
                )

            return response

        except ImportError as e:
            return {
                "success": False,
                "error": f"Missing dependency: {str(e)}. Install: pip install python-docx"
            }
        except Exception as e:
            return {
                "success": False,
                "error": f"Parse error: {str(e)}"
            }

    def _format_cdos(self, cdos: List, brief: bool) -> List[Dict[str, Any]]:
        """Format CDO definitions with brief CLF info."""
        formatted = []
        for cdo in cdos:
            if brief:
                formatted.append({
                    "cdo_name": cdo.extracted.cdo_name,
                    "source_section": cdo.extracted.source_section,
                    "field_count": len(cdo.extracted.fields),
                    "clf_count": len(cdo.extracted.clfs),
                    "clf_names": [c.extracted.clf_name for c in cdo.extracted.clfs],
                })
            else:
                formatted.append({
                    "cdo_name": cdo.extracted.cdo_name,
                    "section_header": cdo.extracted.section_header,
                    "description": cdo.extracted.description,
                    "source_section": cdo.extracted.source_section,
                    "fields": [
                        {
                            "field_name": f.extracted.field_name,
                            "description": f.extracted.description,
                            "field_type": f.extracted.field_type,
                            "required": f.extracted.required,
                            "selection_values": f.extracted.selection_values,
                            "field_logic": f.extracted.field_logic,
                        }
                        for f in cdo.extracted.fields
                    ],
                    "field_count": len(cdo.extracted.fields),
                    "clf_count": len(cdo.extracted.clfs),
                    "clf_names": [c.extracted.clf_name for c in cdo.extracted.clfs],
                })
        return formatted

    def _format_clfs(self, clfs: List, brief: bool) -> List[Dict[str, Any]]:
        """Format CLF sections as flat list with full details."""
        formatted = []
        for clf in clfs:
            if brief:
                formatted.append({
                    "clf_name": clf.extracted.clf_name,
                    "parent_cdo": clf.parent_cdo,
                    "has_logic_table": clf.extracted.logic_table is not None,
                })
            else:
                formatted.append({
                    "clf_name": clf.extracted.clf_name,
                    "parent_cdo": clf.parent_cdo,
                    "clf_header": clf.extracted.clf_header,
                    "content_paragraphs": clf.extracted.content_paragraphs,
                    "logic_table": {
                        "headers": clf.extracted.logic_table.headers,
                        "rows": clf.extracted.logic_table.rows,
                        "full_text": clf.extracted.logic_table.full_text,
                        "row_count": clf.extracted.logic_table.row_count,
                    } if clf.extracted.logic_table else None,
                    "additional_tables": [
                        {
                            "headers": t.headers,
                            "rows": t.rows,
                            "full_text": t.full_text,
                            "row_count": t.row_count,
                        }
                        for t in clf.extracted.additional_tables
                    ],
                })
        return formatted

    def _format_queries(self, queries: List, brief: bool) -> List[Dict[str, Any]]:
        """Format query definitions."""
        formatted = []
        for q in queries:
            if brief:
                formatted.append({
                    "query_name": q.extracted.query_name,
                    "param_count": len(q.extracted.input_parameters),
                    "column_count": len(q.extracted.output_columns),
                })
            else:
                formatted.append({
                    "query_name": q.extracted.query_name,
                    "section_header": q.extracted.section_header,
                    "description": q.extracted.description,
                    "input_parameters": [
                        {
                            "name": p.name,
                            "description": p.description,
                            "data_type": p.data_type,
                        }
                        for p in q.extracted.input_parameters
                    ],
                    "output_columns": [
                        {
                            "name": c.name,
                            "description": c.description,
                            "data_type": c.data_type,
                        }
                        for c in q.extracted.output_columns
                    ],
                    "sql_text": q.extracted.sql_text,
                })
        return formatted

    def _format_mappings(self, mappings: List, brief: bool) -> List[Dict[str, Any]]:
        """Format mapping definitions."""
        formatted = []
        for m in mappings:
            if brief:
                formatted.append({
                    "mapping_name": m.extracted.mapping_name,
                    "entry_count": len(m.extracted.entries),
                })
            else:
                formatted.append({
                    "mapping_name": m.extracted.mapping_name,
                    "section_header": m.extracted.section_header,
                    "description": m.extracted.description,
                    "entries": [
                        {
                            "source": e.source_field,
                            "target": e.target_field,
                        }
                        for e in m.extracted.entries
                    ],
                })
        return formatted
