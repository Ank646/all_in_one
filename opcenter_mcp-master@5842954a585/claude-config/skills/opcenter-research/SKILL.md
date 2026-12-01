---
name: opcenter-research
description: Research any Opcenter entity (CDO, CLF, function, query, table). Use when exploring the codebase or understanding existing structures.
---

# Opcenter Research Skill

Universal research command for Opcenter entities.

## Usage
```
/opcenter-research <type> <name>
```

## Types: cdo, clf, function, query, table

---

## CDO Research (`/opcenter-research cdo <name>`)

When researching a CDO, gather ALL of this information:

1. `get_cdo(name)` - Basic definition
2. `get_cdo_fields(name, include_inherited=true)` - ALL fields
3. `get_cdo_methods(name, include_inherited=true)` - ALL methods
4. `get_cdo_hierarchy(name)` - Parent chain and children
5. `query_cdo_info(name)` - Structure info (Maint, Changes, table options)
6. `get_cdo_to_table_mapping(name)` - Database mapping

Present as structured report:
```
## CDO: [Name]

### Basic Info
- **Parent Chain**: BaseObject -> ... -> [Name]
- **Is Abstract**: Yes/No
- **Table**: [TableName] or None
- **Storage Category**: [Category]

### Related CDOs
- **Has Maint CDO**: Yes/No ([MaintName])
- **Has Changes CDO**: Yes/No ([ChangesName])
- **Child CDOs**: [count] ([list if < 10])

### Fields ([total] total, [inherited] inherited)
| Field | Type | Inherited | Required | Description |
|-------|------|-----------|----------|-------------|

### Methods ([total] total)
| Method | Event | CLF | Inherited | Description |
|--------|-------|-----|-----------|-------------|

### Table Creation Options (for subclassing)
- Must create new table: Yes/No
- Must share parent table: Yes/No
- Can choose: Yes/No
```

---

## CLF Research (`/opcenter-research clf <name>`)

When researching a CLF:

1. `get_clf(clf_name, include_code=true)` - Definition and code
2. `find_clf_triggers(clf_name)` - What invokes this CLF
3. `find_similar_clfs(clf_name)` - Related CLFs

Present:
```
## CLF: [Name]

### Basic Info
- **Type**: [CLF Type]
- **Description**: [description]

### Triggered By
| CDO | Event | Method |
|-----|-------|--------|

### Code
[pseudo-code]

### Similar CLFs
| CLF | Shared Functions |
|-----|------------------|
```

---

## Function Research (`/opcenter-research function <name>`)

When researching a function:

1. `get_functions(name, include_parameters=true)` - Definition with parameters
2. `get_clfs_by_function(name)` - CLFs that use this function

Present:
```
## Function: [Name]

### Info
- **Type**: [function type]
- **Description**: [description]

### Parameters
| # | Name | Type | Direction | Required | Description |
|---|------|------|-----------|----------|-------------|

### Used By CLFs
- [list of CLFs using this function]
```

---

## Query Research (`/opcenter-research query <name>`)

When researching a query:

1. `get_query(name, include_sql=true, include_parameters=true)` - Full definition
2. `get_queries_by_table(table_name)` - Related queries (if table is known)

Present:
```
## Query: [Name]

### Info
- **Type**: [query type]
- **Description**: [description]

### Input Parameters
| # | Name | Type | Description |
|---|------|------|-------------|

### Output Columns
| # | Name | Type | Description |
|---|------|------|-------------|

### SQL
```sql
[SQL statement]
```

### Tables Referenced
- [List of tables from SQL]
```

---

## Table Research (`/opcenter-research table <name>`)

When researching a table:

1. `get_table_schema(table_name)` - Full schema with columns and indexes
2. `get_cdos_by_table(table_name)` - CDOs using this table
3. `get_queries_by_table(table_name)` - Queries referencing this table

Present:
```
## Table: [Name]

### Info
- **Type**: [table type]
- **Category**: [category]

### Columns
| Column | SQL Type | Primary Key | Description |
|--------|----------|-------------|-------------|

### Indexes
| Name | Unique | Columns |
|------|--------|---------|

### Used By
- **CDOs**: [list]
- **Queries**: [list]
```

---

## Tips

- Use `search_cdos`, `search_clfs`, `search_queries`, `search_tables` if you don't know exact names
- Use `global_search(keyword)` to search across all entity types
- Always gather COMPLETE information - better to have too much than too little
