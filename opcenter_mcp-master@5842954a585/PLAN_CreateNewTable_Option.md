# Plan: Add "Create New Table" Option to generate_cdo_xml Tool

## Overview

Currently, `generate_cdo_xml` always creates new tables when subclassing abstract CDOs (like RevisionedObject). We need to also support the case where:
- Parent CDO **has** a table
- User wants to either **create new table** OR **share parent's table**

---

## Current Behavior

```
generate_cdo_xml(name="TI_MyLot", parent_cdo="Lot")
```

Current logic:
1. If parent has no table → Create new table ✓
2. If parent has table → ??? (not fully implemented)

---

## Proposed Changes

### 1. Update Tool Parameter

**Current:**
```python
def generate_cdo_xml(
    name: str,
    parent_cdo: str,
    description: str = "",
    custom_fields_json: str = None,
    output_path: str = None,
    create_table: bool = None,  # Currently: override auto-detection
)
```

**Proposed:**
```python
def generate_cdo_xml(
    name: str,
    parent_cdo: str,
    description: str = "",
    custom_fields_json: str = None,
    output_path: str = None,
    create_new_table: bool = None,  # NEW: True=create new, False=share parent, None=auto
)
```

### 2. Add Logic to Determine Table Behavior

**File: `db_queries.py`**

Add new method:
```python
def can_create_new_table(self, cdo_name: str) -> dict:
    """
    Determine if a CDO subclass can create its own table.

    Returns:
        {
            'parent_has_table': bool,
            'can_choose': bool,          # True if user has option
            'must_share': bool,          # True if MUST share (Container/ShopFloor)
            'must_create': bool,         # True if parent is abstract
            'blocking_flags': list,      # ['Container', 'ShopFloorData'] if blocked
            'parent_table_name': str,
        }
    """
```

### 3. Update Generator Logic

**File: `generators.py`**

Update `generate_cdo_subclass_xml()`:

```python
# STEP 1: Query parent CDO structure
parent_info = query.get_cdo_structure(parent_cdo)

# STEP 2: Determine table behavior
table_behavior = query.can_create_new_table(parent_cdo)

# STEP 3: Apply logic
if table_behavior['must_create']:
    # Parent has no table (abstract) → MUST create new table
    create_table = True

elif table_behavior['must_share']:
    # Has Container/ShopFloorData flag → MUST share parent table
    create_table = False
    if create_new_table == True:
        # User requested new table but can't → warn in response
        warnings.append(f"Cannot create new table: CDO has {table_behavior['blocking_flags']} flag")

elif table_behavior['can_choose']:
    # User has option
    if create_new_table is None:
        create_table = False  # Default: share parent table (88% behavior)
    else:
        create_table = create_new_table  # User's choice

# STEP 4: Generate XML accordingly
if create_table:
    # Create new table with inherited columns
    _create_tables_for_cdo(...)
else:
    # Reference parent's table in CDO definition
    _use_parent_table(...)
```

### 4. Handle "Share Parent Table" Case

**New function in `generators.py`:**

```python
def _use_parent_table(cdo_definitions: dict, cdo_name: str, parent_table_name: str):
    """
    Update CDO definition to use parent's table instead of creating new one.

    In XML:
    <CDODefinition Name="TI_MyPN">
      <Attributes>
        <DefaultDBTable>
          <Name>Product</Name>  <!-- Parent's table -->
        </DefaultDBTable>
      </Attributes>
    </CDODefinition>
    """
```

### 5. Update Field Handling for Shared Tables

When sharing parent table:
- Custom fields added to child CDO still need DB columns
- But columns go into the **parent's existing table**, not a new table

```python
if not create_table and custom_fields:
    # Add columns to parent's table (not create new table)
    for field in custom_fields:
        _add_column_to_existing_table(parent_table_name, field)
```

---

## XML Output Comparison

### Option A: Create New Table
```xml
<CDODefinition Name="TI_MyPN" Action="Create">
  <Attributes>
    <ParentCDO><Name>PN</Name></ParentCDO>
    <DefaultDBTable><Name>TI_MyPN</Name></DefaultDBTable>  <!-- NEW table -->
  </Attributes>
</CDODefinition>

<DBTableDefinition Name="TI_MyPN" Action="Create">
  <!-- Full table with all inherited columns -->
</DBTableDefinition>
```

### Option B: Share Parent Table
```xml
<CDODefinition Name="TI_MyPN" Action="Create">
  <Attributes>
    <ParentCDO><Name>PN</Name></ParentCDO>
    <DefaultDBTable><Name>Product</Name></DefaultDBTable>  <!-- Parent's table -->
  </Attributes>
</CDODefinition>

<!-- No DBTableDefinition - uses existing table -->
<!-- If custom fields: Add columns to existing Product table -->
```

---

## Files to Modify

| File | Changes |
|------|---------|
| `db_queries.py` | Add `can_create_new_table()` method |
| `generators.py` | Update logic, add `_use_parent_table()` |
| `server.py` | Update tool parameter name/description |

---

## Tool Usage After Changes

```python
# Case 1: Subclass abstract CDO (must create table)
generate_cdo_xml(
    name="TI_TestRDO",
    parent_cdo="RevisionedObject"
)
# Result: Creates TI_TestRDOBase and TI_TestRDO tables (no option)

# Case 2: Subclass concrete CDO, share parent table (default)
generate_cdo_xml(
    name="TI_MyPN",
    parent_cdo="PN"
)
# Result: Uses Product/ProductBase tables

# Case 3: Subclass concrete CDO, create new table (user choice)
generate_cdo_xml(
    name="TI_MyPN",
    parent_cdo="PN",
    create_new_table=True
)
# Result: Creates TI_MyPN and TI_MyPNBase tables

# Case 4: Subclass Container (must share - no choice)
generate_cdo_xml(
    name="TI_MyLot",
    parent_cdo="Lot",
    create_new_table=True  # Ignored!
)
# Result: Uses Container table (warning in response)
```

---

## Response Enhancement

Add to tool response:
```json
{
  "file_path": "...",
  "summary": {
    "cdos_created": [...],
    "tables_created": [...],  // Empty if sharing parent table
    "tables_used": ["Product", "ProductBase"],  // NEW: parent tables used
    "table_mode": "shared_parent" | "created_new",  // NEW
    "warnings": [...]  // If user requested new table but couldn't
  }
}
```

---

## Implementation Order

1. **db_queries.py**: Add `can_create_new_table()` method
2. **generators.py**: Add `_use_parent_table()` function
3. **generators.py**: Update main logic to handle all cases
4. **server.py**: Update tool parameter documentation
5. **Test**:
   - Subclass PN with `create_new_table=False` (share)
   - Subclass PN with `create_new_table=True` (create)
   - Subclass Lot with `create_new_table=True` (should warn and share)

---

## Decisions (Confirmed)

1. **Default behavior**: `False` - Share parent table if user doesn't specify
2. **Custom fields with shared table**: YES - Generate XML to add columns to parent's existing table
3. **Blocking flag handling**: **ERROR** - Inform user "not allowed" and fail the request

---

## Implementation Status: COMPLETE

### Changes Made:

1. **db_queries.py** - Added `get_table_creation_options()` method (line ~1143)
   - Analyzes parent CDO to determine table creation behavior
   - Returns: `must_create_table`, `must_share_table`, `can_choose`, `blocking_flags`

2. **generators.py** - Updated `generate_cdo_subclass_xml()` function
   - Renamed parameter from `create_table` to `create_new_table`
   - Added comprehensive table creation logic using `get_table_creation_options()`
   - Added handling for custom fields when sharing parent table (adds columns to parent's table)
   - Added `tables_used` and `table_mode` to summary response
   - Raises `ValueError` with clear message when user requests new table but CDO has blocking flags

3. **generators.py** - Updated `query_cdo_structure()` function
   - Now includes `table_creation_options` in the response

4. **server.py** - Updated `generate_cdo_xml` tool
   - Renamed parameter from `create_table` to `create_new_table`
   - Updated docstring with table creation behavior documentation
   - Updated return values documentation

5. **server.py** - Updated `query_cdo_info` tool
   - Updated docstring to document `table_creation_options` field

### Test Cases Verified:
- [x] Subclass PN with `create_new_table=False` (share) - ✅ Uses Product table, `table_mode=shared_parent`
- [x] Subclass PN with `create_new_table=True` (create) - ✅ Creates TI_PN + TI_PNBase tables with 179 field refs
- [x] Subclass Lot with `create_new_table=True` - ✅ ERROR with blocking flags message (Container, ShopFloorData)
- [x] Subclass RevisionedObject - ✅ Creates TI_TestRDO + TI_TestRDOBase tables with 31 CSIField labels

### Additional Implementation (Full Field Export for New Tables):

When `create_new_table=True`, the generator now:
1. Exports **ALL inherited fields** as CDOFieldDefinition elements (not just retype fields)
2. Creates **junction tables** for persistent list fields (ListTable type)
3. Each CDOFieldDefinition has ~30 attributes matching Opcenter Designer export format
4. Junction tables have standard 4-column structure: ParentId, FieldId, Sequence, ItemId

Files additionally modified:
- **element_builders.py**: Added `build_junction_table_element()` function
- **element_builders.py**: Updated `build_complete_cdo_field_element()` with junction table support
- **generators.py**: Added `_create_all_field_definitions_for_new_table()` helper function
- **generators.py**: Conditional logic to use full field export when creating tables
