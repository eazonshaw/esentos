# Research: Memory 模块

## Decision 1: Use a single memory facade

- **Decision**: Expose one `MemoryService` entry point for reading combined context and recording memory, with the runtime-facing port owned by `esentos-core`.
- **Rationale**: The spec requires one consistent surface for the runtime, and the course material explicitly warns against splitting memory ownership across multiple callers.
- **Alternatives considered**: Separate session-memory and long-term-memory APIs; rejected because they leak internal layout into the runtime contract. Placing the port in `esentos-memory`; rejected because `esentos-memory` already depends on `esentos-core` and this would create a Maven cycle when `PromptBuilder` consumes memory.

## Decision 2: Keep long-term memory file-backed

- **Decision**: Store long-lived memory in a single Markdown file at `.oryxos/memory/MEMORY.md`.
- **Rationale**: This keeps the feature offline-capable, easy to inspect, and aligned with the course design for the core stage.
- **Alternatives considered**: Database-backed storage and vector search; rejected for the core plan because they introduce extra moving parts and change the stage boundary.

## Decision 3: Use explicit memory scope

- **Decision**: Require the Agent to choose whether a memory item is temporary or long-lived.
- **Rationale**: This avoids automatic extraction mistakes and keeps the behavior explainable.
- **Alternatives considered**: Automatic promotion from conversation history; rejected because it conflicts with the core-stage guardrail.

## Decision 4: Trimming applies only to archived memory

- **Decision**: Apply retention limits only to archived memory, never to core memory.
- **Rationale**: Core memory must remain complete and always available, while archived memory can be compacted.
- **Alternatives considered**: Trimming the entire file uniformly; rejected because it can remove critical core facts.

## Decision 5: Keyword recall only for long-lived memory

- **Decision**: Support keyword-based recall over long-lived memory only.
- **Rationale**: The core stage needs a simple, predictable recall path that is easy to test and explain.
- **Alternatives considered**: Semantic search and hybrid retrieval; rejected for this phase because they are expansion-stage optimizations.

## Decision 6: No contract file required

- **Decision**: Do not create `/contracts/` artifacts for this feature.
- **Rationale**: The memory module is an internal runtime capability, not an externally consumed API or CLI boundary.
- **Alternatives considered**: Publish an interface contract anyway; rejected because it would duplicate internal design without adding value.
