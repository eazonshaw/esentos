# Tasks: Memory 妯″潡

**Input**: Design documents from `/specs/005-memory-module/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md

**Tests**: Included because the spec defines independent test criteria for every user story and the project constitution requires test-first validation for core runtime behavior.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3, US4)
- Include exact file paths in descriptions

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Prepare the memory module and test source tree.

- [X] T001 Create memory test source directory in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory`
- [X] T002 [P] Create core memory package directory in `D:\code\projects\ESentOS\esentos-core\src\main\java\com\esentos\core\memory`
- [X] T003 [P] Create core memory test package directory in `D:\code\projects\ESentOS\esentos-core\src\test\java\com\esentos\core\memory`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Add the runtime-facing memory port without creating a Maven module cycle.

**CRITICAL**: No user story work can begin until this phase is complete.

- [X] T004 Add `MemoryScope` enum in `D:\code\projects\ESentOS\esentos-core\src\main\java\com\esentos\core\memory\MemoryScope.java`
- [X] T005 Add `MemoryService` interface in `D:\code\projects\ESentOS\esentos-core\src\main\java\com\esentos\core\memory\MemoryService.java`
- [X] T006 Add no-op memory service fallback in `D:\code\projects\ESentOS\esentos-core\src\main\java\com\esentos\core\memory\NoOpMemoryServiceImpl.java`
- [X] T007 [P] Add `MemoryScopeTest` coverage in `D:\code\projects\ESentOS\esentos-core\src\test\java\com\esentos\core\memory\MemoryScopeTest.java`

**Checkpoint**: Core memory contract exists and can be consumed by runtime classes.

---

## Phase 3: User Story 1 - 缁熶竴璁板繂闂ㄩ潰 (Priority: P1) MVP

**Goal**: Prompt assembly can use one memory entry point and immediately see newly stored memory.

**Independent Test**: Build a prompt after writing memory and verify the generated context includes the new memory content.

### Tests for User Story 1

- [X] T008 [P] [US1] Add prompt memory injection test in `D:\code\projects\ESentOS\esentos-core\src\test\java\com\esentos\core\runtime\PromptBuilderTest.java`
- [X] T009 [P] [US1] Add immediate visibility test in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\FileMemoryServiceTest.java`

### Implementation for User Story 1

- [X] T010 [US1] Implement `FileMemoryServiceImpl` facade in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\FileMemoryServiceImpl.java`
- [X] T011 [US1] Update `PromptBuilder` to consume `MemoryService` while preserving existing constructor behavior in `D:\code\projects\ESentOS\esentos-core\src\main\java\com\esentos\core\runtime\PromptBuilder.java`
- [X] T012 [US1] Update existing prompt builder tests for the no-op memory fallback in `D:\code\projects\ESentOS\esentos-core\src\test\java\com\esentos\core\runtime\PromptBuilderTest.java`

**Checkpoint**: User Story 1 is independently functional and testable as the MVP.

---

## Phase 4: User Story 2 - 闀跨煭鏈熻蹇嗗垎灞?(Priority: P1)

**Goal**: Core memory remains intact, archived memory can be trimmed, and short-lived conversation context stays distinct from long-lived memory.

**Independent Test**: Store core and archived memory, force archive growth, and verify only archived memory is reduced.

### Tests for User Story 2

- [X] T013 [P] [US2] Add section routing and core-preservation tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\LongTermMemoryTest.java`
- [X] T014 [P] [US2] Add context composition tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\FileMemoryServiceTest.java`

### Implementation for User Story 2

- [X] T015 [US2] Implement `LongTermMemory` section parsing, append, load, and archive trimming in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\LongTermMemory.java`
- [X] T016 [US2] Add memory document initialization for missing sections in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\LongTermMemory.java`
- [X] T017 [US2] Update `FileMemoryServiceImpl` to combine session turns with long-term memory in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\FileMemoryServiceImpl.java`

**Checkpoint**: User Stories 1 and 2 both work independently.

---

## Phase 5: User Story 3 - 鍙帶璁板繂鍐欏叆涓庢绱?(Priority: P2)

**Goal**: Agent-triggered tools can write scoped memory and recall matching archived memory without guessing.

**Independent Test**: Execute `save_memory`, then run `recall_memory` for hit and miss cases.

### Tests for User Story 3

- [X] T018 [P] [US3] Add save and recall tool tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\MemoryToolsTest.java`
- [X] T019 [P] [US3] Add archival-only keyword recall tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\LongTermMemoryTest.java`

### Implementation for User Story 3

- [X] T020 [US3] Implement `MemoryTools` with `save_memory` and `recall_memory` OryxTool entries in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\MemoryTools.java`
- [X] T021 [US3] Add keyword recall behavior to `LongTermMemory` in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\LongTermMemory.java`
- [X] T022 [US3] Update `FileMemoryServiceImpl` to route remember and recall calls through `LongTermMemory` in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\FileMemoryServiceImpl.java`

**Checkpoint**: User Stories 1, 2, and 3 work independently.

---

## Phase 6: User Story 4 - 璁板繂绋冲畾鎬т笌鍙仮澶嶆€?(Priority: P2)

**Goal**: Long-lived memory survives process restarts and repeated writes without corrupting the document structure.

**Independent Test**: Write memory through one service instance, create a new instance pointing to the same storage, and verify memory is still readable.

### Tests for User Story 4

- [X] T023 [P] [US4] Add restart-style persistence tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\FileMemoryServiceTest.java`
- [X] T024 [P] [US4] Add repeated-write structure tests in `D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\LongTermMemoryTest.java`

### Implementation for User Story 4

- [X] T025 [US4] Harden file read/write behavior for repeated writes in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\LongTermMemory.java`
- [X] T026 [US4] Ensure empty or missing memory returns safe empty context in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\FileMemoryServiceImpl.java`

**Checkpoint**: All user stories are independently functional.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Verification, cleanup, and documentation alignment.

- [X] T027 [P] Update quickstart validation notes in `D:\code\projects\ESentOS\specs\005-memory-module\quickstart.md`
- [X] T028 [P] Remove or replace the obsolete marker-only behavior in `D:\code\projects\ESentOS\esentos-memory\src\main\java\com\esentos\memory\KnowledgeModule.java`
- [X] T029 Run module tests with `mvn -pl esentos-core,esentos-memory test`
- [ ] T030 Run full verification with `mvn -B clean verify`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup completion and blocks all user stories.
- **US1 (Phase 3)**: Depends on Foundational; MVP scope.
- **US2 (Phase 4)**: Depends on Foundational and can be developed after or alongside US1, but final validation should include US1.
- **US3 (Phase 5)**: Depends on US2 because tools need long-term memory routing and recall.
- **US4 (Phase 6)**: Depends on US2 because persistence behavior is owned by long-term memory.
- **Polish (Phase 7)**: Depends on desired user stories being complete.

### User Story Dependencies

- **US1**: No dependency on other user stories.
- **US2**: Can start after Foundational, but final composition validates with US1.
- **US3**: Depends on US2.
- **US4**: Depends on US2.

### Parallel Opportunities

- T002 and T003 can run in parallel.
- T008 and T009 can run in parallel.
- T013 and T014 can run in parallel.
- T018 and T019 can run in parallel.
- T023 and T024 can run in parallel.
- T027 and T028 can run in parallel after feature behavior is complete.

---

## Parallel Example: User Story 1

```text
Task: "Add prompt memory injection test in D:\code\projects\ESentOS\esentos-core\src\test\java\com\esentos\core\runtime\PromptBuilderTest.java"
Task: "Add immediate visibility test in D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\FileMemoryServiceTest.java"
```

---

## Parallel Example: User Story 2

```text
Task: "Add section routing and core-preservation tests in D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\LongTermMemoryTest.java"
Task: "Add context composition tests in D:\code\projects\ESentOS\esentos-memory\src\test\java\com\esentos\memory\FileMemoryServiceTest.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup.
2. Complete Phase 2: Foundational.
3. Complete Phase 3: User Story 1.
4. Validate `PromptBuilder` can consume memory through the unified port.

### Incremental Delivery

1. Setup + Foundational: establish dependency-safe memory contract.
2. US1: runtime uses one memory entry point.
3. US2: long-term memory sections and retention rules.
4. US3: Agent-controlled save and recall tools.
5. US4: restart and repeated-write resilience.
6. Polish: update docs and run full verification.

### Notes

- Tests should be written before each corresponding implementation task and should fail before implementation.
- Keep `esentos-core` dependent only on the memory port, not on `esentos-memory`.
- Do not add automatic memory extraction or semantic search in this feature.


