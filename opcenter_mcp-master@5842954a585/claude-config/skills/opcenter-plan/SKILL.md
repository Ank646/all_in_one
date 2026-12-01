---
name: opcenter-plan
description: Create a complete implementation plan for a business requirement. Architect the solution before coding.
---

# Opcenter Plan Skill

Create comprehensive implementation plans for Opcenter requirements.

## Usage
```
/opcenter-plan <requirement description>
```

## Workflow

### Phase 1: Understand the Requirement

1. **Clarify the Business Need**
   - What problem does this solve?
   - Who will use this feature?
   - What is the expected behavior?

2. **Identify Key Entities**
   - What data needs to be stored? (CDOs)
   - What fields are needed? (CDO fields)
   - What business logic is needed? (CLFs)
   - What data needs to be retrieved? (Queries)

3. **Ask Clarifying Questions** (if needed)
   - Ambiguous requirements
   - Missing details
   - Edge cases

---

### Phase 2: Research Existing System

1. **Search for Related CDOs**
   ```
   search_cdos(pattern)
   global_search(keyword, entity_types="cdo")
   ```
   - Could we extend an existing CDO?
   - What CDOs will we interact with?

2. **Research Potential Parent CDOs**
   ```
   query_cdo_info(potential_parent)
   get_cdo_hierarchy(potential_parent)
   ```
   - Understand inheritance options
   - Check table creation requirements

3. **Search for Similar Implementations**
   ```
   search_clfs(pattern)
   global_search(keyword, entity_types="clf")
   ```
   - Find patterns to follow
   - Understand existing conventions

4. **Search for Existing Queries**
   ```
   search_queries(pattern)
   ```
   - Could we reuse existing queries?
   - What query patterns exist?

5. **Get Codebase Statistics** (optional)
   ```
   get_statistics()
   ```
   - Understand system scope

---

### Phase 3: Design the Solution

1. **Data Model Design**

   For each new CDO needed:
   - Name (TI_ prefix)
   - Parent CDO (with rationale)
   - Table strategy (new vs shared)
   - Fields (name, type, purpose)

2. **Business Logic Design**

   For each CLF needed:
   - Name (TI_[CDO]_[Action])
   - Event type (when it triggers)
   - Purpose (what it does)
   - Key logic points

3. **Query Design**

   For each query needed:
   - Name (TI_[Purpose])
   - Input parameters
   - Output columns
   - Use case

4. **Integration Points**
   - How does this connect to existing system?
   - What existing CDOs/CLFs will it call?
   - What will call this new functionality?

---

### Phase 4: Create Implementation Plan

Present a structured, actionable plan:

```
## Implementation Plan: [Feature Name]

### Overview
[1-2 sentence summary of the solution]

### Architecture Decisions
1. **Parent CDO Selection**: [CDO] because [reason]
2. **Table Strategy**: [New/Shared] because [reason]
3. **Event Types**: [Why these events were chosen]

---

### Phase 1: Data Model (Do First)

#### 1.1 Create CDO: TI_[Name]
- **Parent**: [ParentCDO]
- **Table**: [New table / Share parent]
- **Description**: [Purpose]
- **Command**: `/opcenter-create cdo TI_[Name] extends [Parent]`

#### 1.2 Add Fields to TI_[Name]
| Field | Type | Required | Purpose |
|-------|------|----------|---------|
| TI_Field1 | String | Yes | ... |
| TI_Field2 | Object(Product) | No | ... |

- **Command**: `/opcenter-create field TI_[Name] [fields...]`

---

### Phase 2: Business Logic (After Data Model)

#### 2.1 CLF: TI_[Name]_Validate
- **Event**: BeforeValidate
- **Purpose**: Validate input before processing
- **Logic**:
  - Check required fields
  - Validate business rules
- **Command**: `/opcenter-create method TI_[Name] TI_[Name]_Validate`

#### 2.2 CLF: TI_[Name]_Execute
- **Event**: Execute
- **Purpose**: Main business logic
- **Logic**:
  - Process the transaction
  - Update related entities
  - Call downstream services
- **Command**: `/opcenter-create method TI_[Name] TI_[Name]_Execute`

---

### Phase 3: Queries (Can Be Parallel)

#### 3.1 Query: TI_Get[Name]List
- **Purpose**: Retrieve list of [items]
- **Inputs**: FilterParam (String)
- **Outputs**: Name, Status, Date
- **Command**: `/opcenter-query write get list of [items]`

---

### Dependencies
```
Phase 1.1 (CDO)
    +-- Phase 1.2 (Fields)
           +-- Phase 2.1 (Validate CLF)
           +-- Phase 2.2 (Execute CLF)

Phase 3 (Queries) - Can run parallel to Phase 2
```

### Estimated Items
- CDOs: X new
- Fields: Y total
- CLFs: Z total
- Queries: N total

### Risks & Considerations
- [Any potential issues]
- [Dependencies on other teams/features]
- [Performance considerations]

---

### Ready to Proceed?
Reply with:
- **"Yes"** - Start implementation from Phase 1
- **"Phase X"** - Start from specific phase
- **"Questions"** - Discuss the plan further
- **"Modify"** - Change something in the plan
```

---

## Tips for Good Plans

1. **Start Simple**: Minimum viable implementation first
2. **Follow Conventions**: Use existing patterns in the codebase
3. **Consider Impact**: Use `/opcenter-analyze impact` for changes to existing entities
4. **Order Matters**: CDOs before fields, fields before CLFs
5. **Validate Early**: Research parent CDOs before committing to a design

---

## Common Parent CDO Selection Guide

| Need | Parent CDO | Why |
|------|------------|-----|
| Named entity with revisions | NamedDataObject | Has Name, Revision support |
| Container transaction | ContainerTxn | Container processing |
| Simple service | UserService | Lightweight service |
| Data collection | CollectData | DC infrastructure |
| Maintenance service | *Maint | For CRUD operations |
