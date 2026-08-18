# Implementation Plan: Memory 模块

**Branch**: `[005-memory-module]` | **Date**: 2026-08-16 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/005-memory-module/spec.md`

## Summary

Build the unified memory capability for the Agent runtime: a single memory facade that combines current conversation context with long-lived memory, supports explicit long-term writes and keyword recall, and preserves core memory while archiving older content.

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: Spring Boot 3.x, existing `esentos-core` module

**Storage**: File-backed long-term memory under `.oryxos/memory/MEMORY.md`; session context remains in existing runtime/session flow

**Testing**: Maven test suite with JUnit 5

**Target Platform**: Enterprise Linux server / local development workstation

**Project Type**: Multi-module Java library/runtime module

**Performance Goals**: Memory reads should remain lightweight and predictable for each prompt build

**Constraints**: Offline-capable, no automatic memory extraction in the core stage, no caching that breaks immediate visibility, preserve core memory when trimming archives

**Scale/Scope**: Single-agent runtime feature with file-based memory growth bounded by archive retention

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- Offline-first operation preserved.
- Identity and memory scope remain explicit and user-controlled.
- All side effects remain governed by deterministic Agent intent.
- Full traceability and data ownership constraints remain intact.
- Adapter boundaries remain stable; no direct dependency on external services added here.
- Test-first validation remains feasible for all core behaviors.

## Project Structure

### Documentation (this feature)

```text
specs/005-memory-module/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── tasks.md
```

### Source Code (repository root)

```text
esentos-core/
├── src/main/java/com/esentos/core/memory/
│   ├── MemoryService.java
│   ├── MemoryScope.java
│   └── NoOpMemoryServiceImpl.java
└── src/test/java/com/esentos/core/runtime/
    └── PromptBuilderTest.java

esentos-memory/
├── src/main/java/com/esentos/memory/
│   ├── KnowledgeModule.java
│   ├── FileMemoryServiceImpl.java
│   ├── LongTermMemory.java
│   └── MemoryTools.java
└── src/test/java/com/esentos/memory/
    ├── FileMemoryServiceTest.java
    ├── LongTermMemoryTest.java
    └── MemoryToolsTest.java
```

**Structure Decision**: Keep the runtime-facing memory port in `esentos-core` so `PromptBuilder` can consume it without a Maven dependency cycle. Put file-backed implementation and built-in memory tools in the existing `esentos-memory` module, which already depends on `esentos-core`.

## Complexity Tracking

No constitution violations require justification at this stage.
