"""
XML Generator module for Opcenter Designer import files.

This module provides tools to generate Designer-compatible XML files for:
- Creating new CDOs by subclassing existing ones
- Adding fields to CDOs
- Adding methods with CLFs to CDOs
- Modifying existing field attributes
- Modifying database tables

The approach is metadata-driven - we query the SQLite database to understand
CDO relationships rather than hardcoding patterns like NDO/RDO/Transaction.
"""

from .constants import (
    CDOUsageMask,
    CDOInheritMask,
    CDOFieldInheritMask,
    StorageCategory,
    Visibility,
    Ownership,
    Serialization,
    Required,
    SelValMode,
    CPPDataType,
    SQLDataType,
    DBTableType,
    DBColumnUsage,
    CLFType,
    CLFEvent,
)

from .db_queries import CDOStructureQuery

from .generators import (
    generate_cdo_subclass_xml,
    generate_field_xml,
    generate_method_xml,
    generate_field_modification_xml,
    generate_query_xml,
    query_cdo_structure,
)

__all__ = [
    # Constants
    'CDOUsageMask',
    'CDOInheritMask',
    'CDOFieldInheritMask',
    'StorageCategory',
    'Visibility',
    'Ownership',
    'Serialization',
    'Required',
    'SelValMode',
    'CPPDataType',
    'SQLDataType',
    'DBTableType',
    'DBColumnUsage',
    'CLFType',
    'CLFEvent',
    # Queries
    'CDOStructureQuery',
    # Generators
    'generate_cdo_subclass_xml',
    'generate_field_xml',
    'generate_method_xml',
    'generate_field_modification_xml',
    'generate_query_xml',
    'query_cdo_structure',
]
