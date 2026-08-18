# Implementation Plan: Sandbox Module

**Branch**: `codex/sandbox` | **Date**: 2026-08-18 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/006-sandbox-module/spec.md`

## Summary

Implement the lesson 24 sandbox module as the core-stage application allowlist guardrail for side-effecting tools. The public contract remains neutral (`Sandbox.enforce(SandboxAction)`), while `WhitelistSandbox` enforces file roots, shell command tokens, and HTTP domain allowlists. Existing File, Shell, HTTP, and Notify tools must call enforcement before real IO, and denials must reuse existing tool failure/audit behavior.

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: Spring Boot 3.x, Spring AI Alibaba already managed by the project, Jackson, JUnit 5, Mockito where already available

**Storage**: No new storage; existing tool invocation audit path is reused

**Testing**: JUnit 5 unit tests, existing Maven static gates, `mvn clean verify`

**Target Platform**: Single Spring Boot application on controlled enterprise infrastructure

**Project Type**: Maven multi-module backend/runtime

**Performance Goals**: Enforcement must complete in-process with negligible overhead before side effects

**Constraints**: Deny-by-default egress, no public-network dependency, no new third-party dependency, no Java syntax forms known to break current static analysis

**Scale/Scope**: One `esentos-tool` module feature, covering built-in file/shell/http/notify tool enforcement

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **内网与离线优先**: PASS. Sandbox defaults to configured allowlists and introduces no external dependency.
- **身份继承与最小权限**: PASS. This feature does not alter identity propagation; it enforces least-privilege tool targets.
- **所有副作用均受治理**: PASS. All covered side effects must call sandbox enforcement before IO.
- **全链路审计与可追溯**: PASS. Denials reuse the existing tool invocation failure/audit path.
- **数据主权与最小暴露**: PASS. HTTP and notification egress are explicitly allowlisted.
- **适配器边界与可替换性**: PASS. Public contract avoids whitelist/container/microVM-specific concepts.
- **质量与可运维性**: PASS. Harness tests cover bypass and wiring regressions.

## Project Structure

### Documentation (this feature)

```text
specs/006-sandbox-module/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── sandbox-contract.md
└── tasks.md
```

### Source Code (repository root)

```text
esentos-tool/
├── src/main/java/com/esentos/tool/sandbox/
│   ├── ActionType.java
│   ├── Sandbox.java
│   ├── SandboxAction.java
│   ├── SandboxViolationException.java
│   ├── FileSandboxProperties.java
│   ├── ShellSandboxProperties.java
│   ├── HttpSandboxProperties.java
│   └── WhitelistSandbox.java
├── src/main/java/com/esentos/tool/builtin/
│   ├── FileTools.java
│   ├── ShellTools.java
│   ├── HttpTools.java
│   └── NotifyTools.java
└── src/test/java/com/esentos/tool/
    ├── sandbox/WhitelistSandboxTest.java
    └── builtin/*ToolsTest.java

esentos-boot/
└── src/main/resources/application.yaml
```

**Structure Decision**: The sandbox package belongs in `esentos-tool` beside the built-in tools it governs. Existing `com.esentos.*` package names are authoritative for this repository.

## Complexity Tracking

No constitution violations or new dependencies are planned.

## Phase 0: Research

See [research.md](research.md).

## Phase 1: Design & Contracts

See [data-model.md](data-model.md), [contracts/sandbox-contract.md](contracts/sandbox-contract.md), and [quickstart.md](quickstart.md).

## Post-Design Constitution Check

- PASS. Design keeps a neutral sandbox interface, deny-by-default allowlists, no new external dependency, and test-first coverage for security bypasses and audit reuse.
