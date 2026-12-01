"""
Cache module for Opcenter Assistant V2.
Provides request-scoped and persistent caching.
"""
from opcenter_v2.mcp.client import RequestCache, CacheEntry

__all__ = ["RequestCache", "CacheEntry"]