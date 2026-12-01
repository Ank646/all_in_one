---
name: opcenter-query
description: Research existing Opcenter queries or help write new ones. Find patterns, understand schemas, draft SQL.
---

# Opcenter Query Skill

Research and write Opcenter queries.

## Usage
```
/opcenter-query <action> <details>
```

## Actions: find, analyze, write

---

## Find Queries (`/opcenter-query find`)

Search for existing queries by pattern.

### Usage
```
/opcenter-query find <pattern>
```

### Workflow

1. **Search Queries**
   ```
   search_queries(pattern, include_description=true)
   ```

2. **Present Results**
   ```
   ## Query Search: [pattern]

   ### Matches Found ([X] total)
   | Query Name | Type | Description |
   |------------|------|-------------|

   ### Quick Actions
   - `/opcenter-query analyze <name>` - Get full details
   - `/opcenter-query find <refined_pattern>` - Refine search
   ```

3. **If searching by table**
   ```
   get_queries_by_table(table_name)
   ```

---

## Analyze Query (`/opcenter-query analyze`)

Get complete details of an existing query.

### Usage
```
/opcenter-query analyze <query_name>
```

### Workflow

1. **Get Query Definition**
   ```
   get_query(name, include_sql=true, include_parameters=true)
   ```

2. **Present Analysis**
   ```
   ## Query: [Name]

   **Type**: [query type]
   **Description**: [description]

   ### Input Parameters
   | # | Name | Data Type | Description |
   |---|------|-----------|-------------|

   ### Output Columns
   | # | Name | Data Type | Description |
   |---|------|-----------|-------------|

   ### SQL Statement
   ```sql
   [SQL text]
   ```

   ### Tables Referenced
   - [List of tables from SQL]

   ### Analysis
   - JOIN structure: [explanation]
   - Filters: [WHERE conditions explained]
   - Grouping: [GROUP BY if present]
   ```

---

## Write Query (`/opcenter-query write`)

Help write a new Opcenter query.

### Usage
```
/opcenter-query write <description of what you need>
```

### Workflow

1. **Understand Requirement**
   - What data do you need?
   - What filters/conditions?
   - What parameters should be inputs?

2. **Research Similar Queries**
   ```
   search_queries(related_pattern)
   ```
   - Find queries that do similar things
   - Get their SQL for patterns

3. **Research Tables**

   a. **Find relevant tables**
      ```
      search_tables(pattern)
      ```

   b. **Get table schemas**
      ```
      get_table_schema(table_name)
      ```

   c. **Map CDO fields to columns**
      ```
      get_cdo_to_table_mapping(cdo_name)
      get_field_to_column_mapping(cdo_name, field_name)
      ```

4. **Get Example Query SQL**
   ```
   get_query(similar_query_name, include_sql=true)
   ```

5. **Draft Query Definition**
   ```
   ## New Query: TI_[QueryName]

   **Purpose**: [what this query does]

   ### Input Parameters
   | Name | Type | Description |
   |------|------|-------------|
   | ContainerName | String | Filter by container |

   ### Output Columns
   | Name | Type | Source |
   |------|------|--------|
   | ContainerName | String | Container.ContainerName |
   | Status | String | ContainerStatus.StatusName |

   ### SQL
   ```sql
   SELECT
       c.ContainerName,
       cs.StatusName as Status
   FROM Container c
   INNER JOIN ContainerStatus cs ON c.ContainerStatusID = cs.ContainerStatusID
   WHERE c.ContainerName LIKE :ContainerName
   ORDER BY c.ContainerName
   ```

   ### Notes
   - Based on pattern from: [similar query]
   - Tables used: Container, ContainerStatus
   ```

6. **Important Limitation**
   ```
   NOTE: The MCP server does not currently have a tool to add queries
   to Designer. You will need to:
   1. Open Opcenter Designer
   2. Navigate to Queries
   3. Create new query with the above definition
   ```

---

## Common Query Patterns

### Simple Select with Parameter
```sql
SELECT ColumnA, ColumnB
FROM TableName
WHERE FilterColumn = :ParameterName
```

### Join Pattern
```sql
SELECT
    t1.Column1,
    t2.Column2
FROM Table1 t1
INNER JOIN Table2 t2 ON t1.ForeignKey = t2.PrimaryKey
WHERE t1.FilterColumn = :Param
```

### Container Query Pattern
```sql
SELECT
    c.ContainerName,
    c.Qty,
    p.ProductName
FROM Container c
INNER JOIN Product p ON c.ProductID = p.ProductID
WHERE c.ContainerName LIKE :ContainerName
```

### History Query Pattern
```sql
SELECT
    h.HistoryMainLineID,
    h.TxnDate,
    h.Qty
FROM ContainerHistory h
WHERE h.ContainerID = :ContainerID
ORDER BY h.TxnDate DESC
```

---

## Table Reference Tips

1. **Main Data Tables**: Usually match CDO names (Container, Product, Workflow)
2. **History Tables**: Suffix with "History" (ContainerHistory)
3. **Status Tables**: Usually separate (ContainerStatus, ProductStatus)
4. **Use mappings**: `get_cdo_to_table_mapping` to find exact column names
5. **Foreign Keys**: Usually named [ReferencedTable]ID
