# Tasks: Sandbox Module

**Input**: Design documents from `/specs/006-sandbox-module/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Required by lesson 24 harness; write or extend tests before implementation.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to
- Include exact file paths in descriptions

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm existing lesson 20/22 tool and audit surface before sandbox completion.

- [x] T001 Verify current sandbox stubs and tool wiring in `esentos-tool/src/main/java/com/esentos/tool/sandbox/Sandbox.java`, `esentos-tool/src/main/java/com/esentos/tool/sandbox/SandboxAction.java`, and `esentos-tool/src/main/java/com/esentos/tool/sandbox/ActionType.java`
- [x] T002 Verify existing built-in tool enforcement call sites in `esentos-tool/src/main/java/com/esentos/tool/builtin/FileTools.java`, `esentos-tool/src/main/java/com/esentos/tool/builtin/ShellTools.java`, and `esentos-tool/src/main/java/com/esentos/tool/builtin/HttpTools.java`
- [x] T003 Verify `ToolExecutor` failure/audit behavior for thrown runtime exceptions in `esentos-core/src/main/java/com/esentos/core/runtime/DefaultToolExecutor.java` and `esentos-core/src/test/java/com/esentos/core/runtime/ToolExecutorTest.java`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Lock the public sandbox contract and configuration model before story work.

**CRITICAL**: No user story work can begin until this phase is complete.

- [x] T004 [P] Add or update contract neutrality assertions in `esentos-tool/src/test/java/com/esentos/tool/sandbox/SandboxContractTest.java`
- [x] T005 [P] Add `SandboxViolationException` failure contract test in `esentos-tool/src/test/java/com/esentos/tool/sandbox/WhitelistSandboxTest.java`
- [x] T006 Add `SandboxViolationException` in `esentos-tool/src/main/java/com/esentos/tool/sandbox/SandboxViolationException.java`
- [x] T007 [P] Add `FileSandboxProperties` in `esentos-tool/src/main/java/com/esentos/tool/sandbox/FileSandboxProperties.java`
- [x] T008 [P] Add `ShellSandboxProperties` in `esentos-tool/src/main/java/com/esentos/tool/sandbox/ShellSandboxProperties.java`
- [x] T009 [P] Add `HttpSandboxProperties` in `esentos-tool/src/main/java/com/esentos/tool/sandbox/HttpSandboxProperties.java`
- [x] T010 Configure default-deny sample allowlists in `esentos-boot/src/main/resources/application.yaml`

**Checkpoint**: Public contract and configuration shape are stable.

---

## Phase 3: User Story 1 - Block Unsafe Tool Actions (Priority: P1) MVP

**Goal**: Enforce file, shell, and HTTP allowlists before side effects.

**Independent Test**: `WhitelistSandboxTest` covers allow, deny, and bypass cases without invoking real tool IO.

### Tests for User Story 1

- [x] T011 [P] [US1] Add file allow/deny and relative traversal tests in `esentos-tool/src/test/java/com/esentos/tool/sandbox/WhitelistSandboxTest.java`
- [x] T012 [P] [US1] Add shell allow/deny, leading-space, and case-variant tests in `esentos-tool/src/test/java/com/esentos/tool/sandbox/WhitelistSandboxTest.java`
- [x] T013 [P] [US1] Add HTTP exact-domain, wildcard subdomain, lookalike-domain, and malformed-host tests in `esentos-tool/src/test/java/com/esentos/tool/sandbox/WhitelistSandboxTest.java`

### Implementation for User Story 1

- [x] T014 [US1] Implement `WhitelistSandbox` file-root enforcement in `esentos-tool/src/main/java/com/esentos/tool/sandbox/WhitelistSandbox.java`
- [x] T015 [US1] Implement `WhitelistSandbox` shell first-token enforcement in `esentos-tool/src/main/java/com/esentos/tool/sandbox/WhitelistSandbox.java`
- [x] T016 [US1] Implement `WhitelistSandbox` HTTP exact and wildcard domain enforcement in `esentos-tool/src/main/java/com/esentos/tool/sandbox/WhitelistSandbox.java`
- [x] T017 [US1] Run `mvn -B -pl esentos-tool -Dtest=WhitelistSandboxTest test` and fix only implementation defects

**Checkpoint**: The whitelist implementation rejects unsafe file, shell, and HTTP actions.

---

## Phase 4: User Story 2 - Preserve Future Isolation Choices (Priority: P2)

**Goal**: Keep the sandbox API neutral so future container or microVM implementations can plug in without caller changes.

**Independent Test**: Contract tests and source review confirm no public sandbox type or method leaks whitelist/container/microVM implementation vocabulary.

### Tests for User Story 2

- [x] T018 [P] [US2] Add public contract vocabulary test in `esentos-tool/src/test/java/com/esentos/tool/sandbox/SandboxContractTest.java`

### Implementation for User Story 2

- [x] T019 [US2] Review and adjust public sandbox javadocs without changing signatures in `esentos-tool/src/main/java/com/esentos/tool/sandbox/Sandbox.java`, `esentos-tool/src/main/java/com/esentos/tool/sandbox/SandboxAction.java`, and `esentos-tool/src/main/java/com/esentos/tool/sandbox/ActionType.java`
- [x] T020 [US2] Keep whitelist-specific helpers private in `esentos-tool/src/main/java/com/esentos/tool/sandbox/WhitelistSandbox.java`
- [x] T021 [US2] Run `mvn -B -pl esentos-tool -Dtest=SandboxContractTest test` and fix only contract drift

**Checkpoint**: The public API remains neutral and compatible with stronger future implementations.

---

## Phase 5: User Story 3 - Reuse Tool Failure Auditing (Priority: P3)

**Goal**: Wire enforcement into all covered tools and let denials flow through existing tool failure/audit behavior.

**Independent Test**: Tool wiring tests prove denied actions never reach real IO or outbound adapter calls, and executor tests prove the denial message is audited.

### Tests for User Story 3

- [x] T022 [P] [US3] Extend file tool denied-input tests in `esentos-tool/src/test/java/com/esentos/tool/builtin/FileToolsTest.java`
- [x] T023 [P] [US3] Extend shell tool denied-input tests in `esentos-tool/src/test/java/com/esentos/tool/builtin/ShellToolsTest.java`
- [x] T024 [P] [US3] Extend HTTP tool denied-input tests in `esentos-tool/src/test/java/com/esentos/tool/builtin/HttpToolsTest.java`
- [x] T025 [P] [US3] Add notify outbound enforcement test in `esentos-tool/src/test/java/com/esentos/tool/builtin/NotifyToolsTest.java`
- [x] T026 [P] [US3] Add sandbox denial audit regression in `esentos-core/src/test/java/com/esentos/core/runtime/ToolExecutorTest.java`

### Implementation for User Story 3

- [x] T027 [US3] Ensure `FileTools` enforces before read/write/list IO in `esentos-tool/src/main/java/com/esentos/tool/builtin/FileTools.java`
- [x] T028 [US3] Ensure `ShellTools` enforces before process spawn in `esentos-tool/src/main/java/com/esentos/tool/builtin/ShellTools.java`
- [x] T029 [US3] Ensure `HttpTools` enforces before request construction/send in `esentos-tool/src/main/java/com/esentos/tool/builtin/HttpTools.java`
- [x] T030 [US3] Add `Sandbox` injection and outbound target enforcement to `NotifyTools` in `esentos-tool/src/main/java/com/esentos/tool/builtin/NotifyTools.java`
- [x] T031 [US3] Run `mvn -B -pl esentos-tool -Dtest=FileToolsTest,ShellToolsTest,HttpToolsTest,NotifyToolsTest test` and fix only wiring defects
- [x] T032 [US3] Run `mvn -B -pl esentos-core -Dtest=ToolExecutorTest test` and confirm denial audit behavior

**Checkpoint**: All covered tools enforce before side effects and denials reuse the existing audit path.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Lesson-level verification and documentation alignment.

- [x] T033 [P] Document empty allowlist means deny-all in `README-ZN.md`
- [x] T034 [P] Document sandbox core-stage limitation and upgrade signals in `README-ZN.md`
- [x] T035 Run `mvn -B -pl esentos-tool test` and fix sandbox/tool regressions
- [x] T036 Run `mvn -B clean verify` and fix all hard-gate failures without deleting assertions or disabling tests
- [x] T037 Produce lesson 24 acceptance report with harness mapping, deliverable existence checks, H4 invariant self-check, reviewer guide, and remaining manual items

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup; blocks all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational and is the MVP.
- **User Story 2 (Phase 4)**: Depends on Foundational; can run after or beside US1 once the interface files are stable.
- **User Story 3 (Phase 5)**: Depends on US1 because it needs real enforcement behavior.
- **Polish (Phase 6)**: Depends on selected user stories being complete.

### Parallel Opportunities

- T004, T005, T007, T008, and T009 can be prepared in parallel.
- T011, T012, and T013 can be written in parallel before `WhitelistSandbox` implementation.
- T022 through T026 can be written in parallel after the enforcement behavior is defined.
- T033 and T034 can be drafted in parallel with final verification.

## Implementation Strategy

### MVP First

1. Complete Phase 1 and Phase 2.
2. Complete User Story 1 to get standalone whitelist enforcement.
3. Run the focused `WhitelistSandboxTest`.
4. Stop and validate before wiring changes.

### Incremental Delivery

1. Add neutral contract and properties.
2. Implement `WhitelistSandbox`.
3. Wire File/Shell/HTTP/Notify tools.
4. Prove denial audit reuse.
5. Run full Maven verification.

## Lesson 24 Deliverable Mapping

| Lesson Deliverable | Covered By | Status |
|--------------------|------------|--------|
| `Sandbox` interface | T001, T004, T019 | Present, verify neutrality |
| `SandboxAction` | T001, T004, T019 | Present, verify neutrality |
| `ActionType` | T001, T004, T019 | Present, verify values |
| `SandboxViolationException` | T005, T006 | Planned |
| `WhitelistSandbox` | T011-T017, T020 | Planned |
| `FileSandboxProperties` | T007 | Planned |
| `ShellSandboxProperties` | T008 | Planned |
| `HttpSandboxProperties` | T009 | Planned |
| `WhitelistSandboxTest` | T005, T011-T013, T017 | Planned |
| File/Shell/HTTP tool interception | T002, T022-T024, T027-T029, T031 | Partly present, verify and strengthen |
| Notify tool interception | T025, T030, T031 | Planned |
| `application.yaml` allowlists | T010 | Planned |

## Fixed Stop Point

Planning stops here for user confirmation before implementation.
