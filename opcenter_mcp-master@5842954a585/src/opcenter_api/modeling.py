"""
Opcenter Modeling API Tools

Provides tools for CRUD operations on Opcenter modeling objects via REST API.

Modeling APIs enable:
- GET: Retrieve modeling objects (Factory, Product, BOM, Spec, etc.)
- POST: Create new modeling objects
- PUT: Update existing modeling objects
- PATCH: Create new revisions
- DELETE: Remove modeling objects
- PerformEvent: Execute events on Maint CDOs

URL Patterns:
- GET /modeling/api/{CDOs}/              - Get all entities
- GET /modeling/api/{CDOs}/{name}        - Get by name
- POST /modeling/api/{CDOs}/             - Create entity
- PUT /modeling/api/{CDOs}/{name}        - Update entity
- PATCH /modeling/api/{CDOs}             - Create revision
- DELETE /modeling/api/{CDOs}/{name}     - Delete entity
- POST /modeling/api/{CDO}Maint/{name}/modeling.PerformEvent - Perform event
"""

import re
import logging
from typing import Any, Dict, List, Optional
from dataclasses import dataclass

from .client import OpcenterClient, APIResponse

logger = logging.getLogger(__name__)


# Common CDO pluralization rules
IRREGULAR_PLURALS = {
    "Factory": "Factories",
    "Category": "Categories",
    "History": "Histories",
    "Quality": "Qualities",
    "Quantity": "Quantities",
    "Activity": "Activities",
    "Entity": "Entities",
    "Property": "Properties",
    "Query": "Queries",
    "Policy": "Policies",
    "Strategy": "Strategies",
    "Company": "Companies",
    "Family": "Families",
    "Assembly": "Assemblies",
    "Warranty": "Warranties",
    "Summary": "Summaries",
    "Inventory": "Inventories",
    "Repository": "Repositories",
}


def pluralize_cdo_name(cdo_name: str) -> str:
    """
    Convert CDO name to plural form for Modeling API endpoints.

    Rules (from Opcenter documentation):
    - Remove 'Maint' suffix if present
    - Apply pluralization: 's', 'es', or 'y' -> 'ies'

    Examples:
        Factory -> Factories
        BOM -> BOMs
        OrderStatus -> OrderStatuses
        FactoryMaint -> Factories
    """
    # Remove Maint suffix
    name = cdo_name
    if name.endswith("Maint"):
        name = name[:-5]

    # Check irregular plurals first
    if name in IRREGULAR_PLURALS:
        return IRREGULAR_PLURALS[name]

    # Apply standard rules
    if name.endswith("y") and len(name) > 1 and name[-2] not in "aeiou":
        return name[:-1] + "ies"
    elif name.endswith(("s", "x", "z", "ch", "sh")):
        return name + "es"
    else:
        return name + "s"


def build_modeling_endpoint(
    cdo_name: str,
    instance_name: Optional[str] = None,
    action: Optional[str] = None,
    use_maint: bool = False
) -> str:
    """
    Build a Modeling API endpoint URL.

    Args:
        cdo_name: CDO name (e.g., 'Factory', 'BOM', 'FactoryMaint')
        instance_name: Instance name for single-entity operations
        action: Action path (e.g., 'DeleteAllRevisions', 'modeling.PerformEvent')
        use_maint: If True, use {CDO}Maint form instead of plural

    Returns:
        Endpoint path (e.g., '/api/Factories/Acme')
    """
    if use_maint:
        # Use Maint CDO form: /api/{CDO}Maint/{name}/action
        base_name = cdo_name if cdo_name.endswith("Maint") else f"{cdo_name}Maint"
        endpoint = f"/api/{base_name}"
    else:
        # Use plural form: /api/{CDOs}/{name}
        plural = pluralize_cdo_name(cdo_name)
        endpoint = f"/api/{plural}"

    if instance_name:
        endpoint = f"{endpoint}/{instance_name}"

    if action:
        endpoint = f"{endpoint}/{action}"

    return endpoint


@dataclass
class ModelingResult:
    """Result from a Modeling API operation."""
    success: bool
    operation: str
    cdo_name: str
    instance_name: Optional[str]
    data: Optional[Dict]
    error: Optional[str]
    status_code: int
    raw_response: Optional[APIResponse]


class ModelingAPITools:
    """
    Tools for Opcenter Modeling API operations.

    Provides CRUD operations on modeling objects like Factory, Product, BOM, etc.
    """

    def __init__(self, client: Optional[OpcenterClient] = None):
        """
        Initialize Modeling API tools.

        Args:
            client: OpcenterClient instance (creates new one if not provided)
        """
        self.client = client or OpcenterClient()

    def _execute(
        self,
        operation: str,
        cdo_name: str,
        instance_name: Optional[str],
        method: str,
        endpoint: str,
        json_data: Optional[Dict] = None,
        query_params: Optional[Dict] = None,
        dry_run: bool = False
    ) -> ModelingResult:
        """Execute a modeling operation and return standardized result."""

        if dry_run:
            return ModelingResult(
                success=True,
                operation=operation,
                cdo_name=cdo_name,
                instance_name=instance_name,
                data={
                    "dry_run": True,
                    "method": method,
                    "endpoint": endpoint,
                    "query_params": query_params,
                    "json_body": json_data,
                    "full_url": self.client.build_url_with_params(endpoint, query_params)
                },
                error=None,
                status_code=0,
                raw_response=None
            )

        response = self.client.execute_with_params(
            endpoint=endpoint,
            method=method,
            json_data=json_data,
            query_params=query_params,
            server="modeling"
        )

        return ModelingResult(
            success=response.success,
            operation=operation,
            cdo_name=cdo_name,
            instance_name=instance_name,
            data=response.response_data,
            error=response.error,
            status_code=response.status_code,
            raw_response=response
        )

    def get_all(
        self,
        cdo_name: str,
        filter: Optional[str] = None,
        select: Optional[List[str]] = None,
        expand: Optional[List[str]] = None,
        orderby: Optional[str] = None,
        top: Optional[int] = None,
        skip: Optional[int] = None,
        count: bool = False,
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Get all entities of a CDO type.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'Product', 'BOM')
            filter: OData $filter expression (e.g., "Name eq 'Acme'")
            select: Fields to return (e.g., ['Name', 'Description'])
            expand: Related entities to include (e.g., ['Locations'])
            orderby: Sort order (e.g., 'Name asc')
            top: Maximum number of results to return (limits response size)
            skip: Number of records to skip (pagination)
            count: Include total count in response
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with list of entities
        """
        endpoint = build_modeling_endpoint(cdo_name)

        query_params = {}
        if filter:
            query_params["$filter"] = filter
        if select:
            query_params["$select"] = ",".join(select)
        if expand:
            query_params["$expand"] = ",".join(expand)
        if orderby:
            query_params["$orderby"] = orderby
        if top is not None:
            query_params["$top"] = top
        if skip is not None:
            query_params["$skip"] = skip
        if count:
            query_params["$count"] = True

        return self._execute(
            operation="get_all",
            cdo_name=cdo_name,
            instance_name=None,
            method="GET",
            endpoint=endpoint,
            query_params=query_params or None,
            dry_run=dry_run
        )

    def get_by_name(
        self,
        cdo_name: str,
        name: str,
        revision: Optional[str] = None,
        use_ror: bool = False,
        select: Optional[List[str]] = None,
        expand: Optional[List[str]] = None,
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Get a single entity by name.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'BOM')
            name: Entity name (e.g., 'Acme', 'BOM001')
            revision: Specific revision number (for revisioned objects)
            use_ror: Use Revision of Record (for revisioned objects)
            select: Fields to return
            expand: Related entities to include
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with entity data
        """
        endpoint = build_modeling_endpoint(cdo_name, instance_name=name)

        query_params = {}
        if revision:
            query_params["revision"] = revision
        if use_ror:
            query_params["useROR"] = True
        if select:
            query_params["$select"] = ",".join(select)
        if expand:
            query_params["$expand"] = ",".join(expand)

        return self._execute(
            operation="get_by_name",
            cdo_name=cdo_name,
            instance_name=name,
            method="GET",
            endpoint=endpoint,
            query_params=query_params or None,
            dry_run=dry_run
        )

    def create(
        self,
        cdo_name: str,
        data: Dict[str, Any],
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Create a new modeling entity.

        Args:
            cdo_name: CDO name (e.g., 'Factory', 'Product')
            data: Entity data including Name and other fields
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with creation confirmation
        """
        endpoint = build_modeling_endpoint(cdo_name)

        return self._execute(
            operation="create",
            cdo_name=cdo_name,
            instance_name=data.get("Name"),
            method="POST",
            endpoint=endpoint,
            json_data=data,
            dry_run=dry_run
        )

    def update(
        self,
        cdo_name: str,
        name: str,
        data: Dict[str, Any],
        revision: Optional[str] = None,
        sync: bool = False,
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Update an existing modeling entity.

        Args:
            cdo_name: CDO name
            name: Entity name to update
            data: Fields to update
            revision: Specific revision (for revisioned objects)
            sync: Create if not exists (upsert behavior)
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with update confirmation
        """
        endpoint = build_modeling_endpoint(cdo_name, instance_name=name)

        query_params = {}
        if revision:
            query_params["revision"] = revision
        if sync:
            query_params["Sync"] = True

        return self._execute(
            operation="update",
            cdo_name=cdo_name,
            instance_name=name,
            method="PUT",
            endpoint=endpoint,
            json_data=data,
            query_params=query_params or None,
            dry_run=dry_run
        )

    def create_revision(
        self,
        cdo_name: str,
        data: Dict[str, Any],
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Create a new revision of a revisioned object.

        Args:
            cdo_name: CDO name (e.g., 'BOM', 'Spec')
            data: Must include Name and Revision fields
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with revision creation confirmation
        """
        endpoint = build_modeling_endpoint(cdo_name)

        return self._execute(
            operation="create_revision",
            cdo_name=cdo_name,
            instance_name=data.get("Name"),
            method="PATCH",
            endpoint=endpoint,
            json_data=data,
            dry_run=dry_run
        )

    def delete(
        self,
        cdo_name: str,
        name: str,
        delete_all_revisions: bool = False,
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Delete a modeling entity.

        Args:
            cdo_name: CDO name
            name: Entity name to delete
            delete_all_revisions: Delete all revisions (for revisioned objects)
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with deletion confirmation
        """
        if delete_all_revisions:
            endpoint = build_modeling_endpoint(
                cdo_name,
                action=f"DeleteAllRevisions('{name}')"
            )
            instance_name = name
        else:
            endpoint = build_modeling_endpoint(cdo_name, instance_name=name)
            instance_name = name

        return self._execute(
            operation="delete",
            cdo_name=cdo_name,
            instance_name=instance_name,
            method="DELETE",
            endpoint=endpoint,
            dry_run=dry_run
        )

    def perform_event(
        self,
        cdo_name: str,
        name: str,
        event_name: str,
        data: Optional[Dict[str, Any]] = None,
        dry_run: bool = False
    ) -> ModelingResult:
        """
        Perform an event on a modeling entity via its Maint CDO.

        Args:
            cdo_name: CDO name (will use {CDO}Maint form)
            name: Entity name
            event_name: Event to perform
            data: Event payload data
            dry_run: If True, return request details without executing

        Returns:
            ModelingResult with event result
        """
        endpoint = build_modeling_endpoint(
            cdo_name,
            instance_name=name,
            action="modeling.PerformEvent",
            use_maint=True
        )

        json_data = data or {}
        json_data["EventName"] = event_name

        return self._execute(
            operation="perform_event",
            cdo_name=cdo_name,
            instance_name=name,
            method="POST",
            endpoint=endpoint,
            json_data=json_data,
            dry_run=dry_run
        )


def result_to_dict(result: ModelingResult) -> Dict:
    """Convert ModelingResult to serializable dictionary."""
    return {
        "success": result.success,
        "operation": result.operation,
        "cdo_name": result.cdo_name,
        "instance_name": result.instance_name,
        "data": result.data,
        "error": result.error,
        "status_code": result.status_code
    }
