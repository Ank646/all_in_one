"""
Document Scanner for Extended CD Document Parser.

Scans the document to:
1. Find all headings and their levels
2. Build a hierarchical section tree
3. Identify sections by type (Data Modeling, Business Logic, Queries, Web Pages)
"""

import re
from typing import List, Tuple, Any, Optional, Dict
from dataclasses import dataclass, field

try:
    from docx.oxml.table import CT_Tbl
    from docx.oxml.text.paragraph import CT_P
    from docx.table import Table
    from docx.text.paragraph import Paragraph
    DOCX_AVAILABLE = True
except ImportError:
    DOCX_AVAILABLE = False


@dataclass
class SectionInfo:
    """Information about a document section."""
    heading_text: str
    heading_level: int
    element_index: int
    start_element_index: int
    end_element_index: int  # Exclusive
    parent: Optional['SectionInfo'] = None
    children: List['SectionInfo'] = field(default_factory=list)
    section_type: str = ""  # "data_modeling", "business_logic", "queries", "web_pages", etc.

    def get_path(self) -> str:
        """Get full path of this section."""
        parts = []
        current = self
        while current:
            parts.insert(0, current.heading_text)
            current = current.parent
        return " > ".join(parts)


class DocumentScanner:
    """
    Scans Word documents to extract structure and section hierarchy.
    """

    # Section type detection patterns
    SECTION_PATTERNS = {
        'data_modeling': [
            r'\bdata\s*model(?:ing|s)?\b',
            r'\bdata\s+definition',
        ],
        'business_logic': [
            r'\bbusiness\s*logic\b',
            r'\bclf\s*definition',
            r'\bservice\s*logic\b',
        ],
        'queries': [
            r'\bquer(?:y|ies)\b',
            r'\bsql\s*definition',
        ],
        'web_pages': [
            r'\bweb\s*page',
            r'\bui\s*definition',
            r'\bpage\s*definition',
            r'\buser\s*interface\b',
        ],
        'clf': [
            r'^clf\s+',
            r'^clf:',
        ],
    }

    def __init__(self, doc):
        """
        Initialize scanner with a python-docx Document.

        Args:
            doc: python-docx Document object
        """
        self.doc = doc
        self._elements: List[Tuple[str, Any]] = []
        self._sections: List[SectionInfo] = []
        self._section_tree: List[SectionInfo] = []

    def scan(self) -> List[SectionInfo]:
        """
        Scan the document and build section tree.

        Returns:
            List of root-level SectionInfo objects (tree structure)
        """
        self._elements = self._get_elements()
        self._build_section_tree()
        return self._section_tree

    def get_elements(self) -> List[Tuple[str, Any]]:
        """Get all document elements in order."""
        if not self._elements:
            self._elements = self._get_elements()
        return self._elements

    def get_sections(self) -> List[SectionInfo]:
        """Get flat list of all sections."""
        return self._sections

    def get_section_tree(self) -> List[SectionInfo]:
        """Get hierarchical section tree."""
        return self._section_tree

    def find_sections_by_type(self, section_type: str) -> List[SectionInfo]:
        """Find all sections of a given type."""
        return [s for s in self._sections if s.section_type == section_type]

    def find_sections_by_pattern(self, pattern: str) -> List[SectionInfo]:
        """Find sections whose heading matches a pattern."""
        regex = re.compile(pattern, re.IGNORECASE)
        return [s for s in self._sections if regex.search(s.heading_text)]

    def get_elements_in_section(self, section: SectionInfo) -> List[Tuple[str, Any]]:
        """Get all elements within a section's range."""
        return self._elements[section.start_element_index:section.end_element_index]

    def _get_elements(self) -> List[Tuple[str, Any]]:
        """Get all paragraphs and tables in document order."""
        elements = []
        for element in self.doc.element.body:
            if isinstance(element, CT_P):
                para = Paragraph(element, self.doc)
                elements.append(('paragraph', para))
            elif isinstance(element, CT_Tbl):
                table = Table(element, self.doc)
                elements.append(('table', table))
        return elements

    def _build_section_tree(self):
        """Build hierarchical section tree from headings."""
        self._sections = []
        self._section_tree = []

        heading_stack: List[SectionInfo] = []

        for i, (elem_type, elem) in enumerate(self._elements):
            if elem_type != 'paragraph':
                continue

            level = self._get_heading_level(elem)
            if level is None:
                continue

            text = elem.text.strip()
            if not text:
                continue

            # Create section info
            section = SectionInfo(
                heading_text=text,
                heading_level=level,
                element_index=i,
                start_element_index=i,
                end_element_index=len(self._elements),  # Will be updated
            )

            # Determine section type
            section.section_type = self._classify_section(text)

            # Find parent and update tree
            while heading_stack and heading_stack[-1].heading_level >= level:
                heading_stack.pop()

            if heading_stack:
                section.parent = heading_stack[-1]
                heading_stack[-1].children.append(section)
            else:
                self._section_tree.append(section)

            # Update end index of previous section at same or higher level
            for prev_section in reversed(self._sections):
                if prev_section.heading_level <= level and prev_section.end_element_index == len(self._elements):
                    prev_section.end_element_index = i
                    break

            heading_stack.append(section)
            self._sections.append(section)

    def _get_heading_level(self, paragraph) -> Optional[int]:
        """
        Get heading level from paragraph style.

        Returns:
            1-9 for Heading 1-9, None if not a heading
        """
        style_name = paragraph.style.name if paragraph.style else ""

        # Check for Heading 1-9 styles
        match = re.match(r'Heading\s*(\d)', style_name, re.IGNORECASE)
        if match:
            return int(match.group(1))

        # Check for TOC styles (not headings)
        if 'toc' in style_name.lower():
            return None

        # Check for styled text that looks like a heading
        # (bold text at start of document, etc.)
        # This is a heuristic fallback
        if paragraph.runs:
            first_run = paragraph.runs[0]
            if first_run.bold and len(paragraph.text.strip()) < 100:
                # Check if it matches known section patterns
                text = paragraph.text.strip().upper()
                if any(text.startswith(kw) for kw in [
                    'DATA MODEL', 'BUSINESS LOGIC', 'QUERIES', 'WEB PAGE',
                    'CLF ', 'APPENDIX', 'REQUIREMENTS', 'TESTING'
                ]):
                    # Infer level from context (default to level 2)
                    return 2

        return None

    def _classify_section(self, heading_text: str) -> str:
        """Classify section type based on heading text."""
        text_lower = heading_text.lower()

        for section_type, patterns in self.SECTION_PATTERNS.items():
            for pattern in patterns:
                if re.search(pattern, text_lower):
                    return section_type

        return ""

    def get_section_summary(self) -> Dict[str, Any]:
        """Get a summary of the document structure."""
        def count_by_type(sections: List[SectionInfo]) -> Dict[str, int]:
            counts = {}
            for s in sections:
                if s.section_type:
                    counts[s.section_type] = counts.get(s.section_type, 0) + 1
            return counts

        return {
            "total_sections": len(self._sections),
            "root_sections": len(self._section_tree),
            "max_depth": self._get_max_depth(),
            "section_type_counts": count_by_type(self._sections),
            "root_section_names": [s.heading_text for s in self._section_tree[:10]],
        }

    def _get_max_depth(self) -> int:
        """Get maximum nesting depth of sections."""
        max_level = 0
        for section in self._sections:
            max_level = max(max_level, section.heading_level)
        return max_level
