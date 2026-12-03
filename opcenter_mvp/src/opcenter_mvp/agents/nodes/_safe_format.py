"""
Safe string formatting for templates that contain JSON braces.

Python's str.format() interprets { and } as format placeholders, which
conflicts with JSON templates that use literal braces. This module provides
a helper that escapes JSON braces while preserving format placeholders.
"""
import re
from typing import Dict, Any


def safe_format(template: str, **kwargs: Any) -> str:
    """
    Format a template string safely, treating JSON braces as literal.

    Approach:
    1. Replace known format placeholders (e.g. {operation}) with unique sentinels
    2. Escape all remaining { and } by doubling them (JSON braces become literal)
    3. Restore the placeholders
    4. Call str.format() with the provided kwargs

    This prevents KeyError when JSON templates contain single braces.
    """
    # Collect the placeholder names from kwargs
    placeholder_names = list(kwargs.keys())

    # Build a regex that matches any of our placeholders: {name}
    placeholder_pattern = re.compile(
        r'\{(' + '|'.join(re.escape(name) for name in placeholder_names) + r')\}'
    )

    # Step 1: Replace placeholders with sentinels
    sentinels: Dict[str, str] = {}
    def _replace_placeholder(match: re.Match[str]) -> str:
        name = match.group(1)
        sentinel = f"__SAFE_FMT_{len(sentinels)}__"
        sentinels[sentinel] = "{" + name + "}"
        return sentinel

    escaped = placeholder_pattern.sub(_replace_placeholder, template)

    # Step 2: Escape all remaining braces (JSON literals)
    escaped = escaped.replace("{", "{{").replace("}", "}}")

    # Step 3: Restore placeholders
    for sentinel, original in sentinels.items():
        escaped = escaped.replace(sentinel, original)

    # Step 4: Format
    return escaped.format(**kwargs)