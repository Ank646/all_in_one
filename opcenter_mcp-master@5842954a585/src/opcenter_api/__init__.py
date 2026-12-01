"""
Opcenter API Module

Provides tools for executing Opcenter API calls via REST:

1. Shop Floor APIs (/shopfloor/api/) - Transaction execution
   - OpcenterAPITools: Template-based JSON building with auto-learning

2. Modeling APIs (/modeling/api/) - CRUD operations on modeling objects
   - ModelingAPITools: Factory, Product, BOM, Spec, etc.

3. Query APIs (/query/api/) - Execute queries and inquiries
   - QueryAPITools: Inquiry CDOs, Advanced queries, Ad-hoc SQL

Usage:
    from opcenter_api import OpcenterAPITools, ModelingAPITools, QueryAPITools

    # Shop Floor (transactions)
    sf = OpcenterAPITools()
    result = sf.execute_api("TI_RackIn", params={"rack_name": "R1"})

    # Modeling (CRUD)
    modeling = ModelingAPITools()
    result = modeling.get_all("Factory")

    # Query (inquiries)
    query = QueryAPITools()
    result = query.execute_adhoc("SELECT Name FROM Container")
"""

from .client import OpcenterClient, APIResponse
from .builder import JSONBuilder
from .matcher import ScenarioMatcher
from .learner import ExampleLearner
from .tools import OpcenterAPITools
from .modeling import ModelingAPITools, ModelingResult, pluralize_cdo_name
from .query import QueryAPITools, QueryResult

__all__ = [
    # Client
    'OpcenterClient',
    'APIResponse',
    # Builders
    'JSONBuilder',
    'ScenarioMatcher',
    'ExampleLearner',
    # Shop Floor
    'OpcenterAPITools',
    # Modeling
    'ModelingAPITools',
    'ModelingResult',
    'pluralize_cdo_name',
    # Query
    'QueryAPITools',
    'QueryResult',
]
