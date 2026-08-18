# Data Model: Memory 模块

## Memory Item

- **Purpose**: A single remembered fact, preference, or note.
- **Fields**:
  - `content`: The remembered text.
  - `scope`: Temporary or long-lived.
  - `capturedAt`: When the memory was recorded.
  - `source`: Optional origin note describing why it was stored.
- **Rules**:
  - Content must not be empty.
  - Scope must be explicit.
  - Long-lived items remain available across sessions.

## Memory Context

- **Purpose**: The combined memory view returned to the runtime for prompt assembly.
- **Fields**:
  - `sessionContext`: Current conversation turns.
  - `longTermContext`: Persisted memory relevant to the current turn.
- **Rules**:
  - Core memory is always included when present.
  - Archived memory may be trimmed, but only in the archived section.

## Memory Scope

- **Purpose**: Retention intent for a memory item.
- **Values**:
  - `CORE`
  - `ARCHIVAL`
- **Rules**:
  - The Agent chooses the scope explicitly.
  - Core scope has stronger retention guarantees than archival scope.

## Recall Result

- **Purpose**: The returned set of memory lines matching a query.
- **Fields**:
  - `query`: The lookup term.
  - `matches`: Matching memory entries.
  - `status`: Found or empty.
- **Rules**:
  - Non-matching memory must not be returned.
  - Empty recall is a valid outcome.

## Memory Document

- **Purpose**: The persisted long-term memory file.
- **Sections**:
  - `## 核心记忆`
  - `## 归档记忆`
- **Rules**:
  - Core and archival content share one file.
  - Retention rules apply only to the archival section.
  - The structure must remain readable after repeated writes.
