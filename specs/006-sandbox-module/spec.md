# Feature Specification: Sandbox Module

**Feature Branch**: `codex/sandbox`

**Created**: 2026-08-18

**Status**: Draft

**Input**: User description: "开始规划开发sanbox模块，参考docs/class/23、24"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Block Unsafe Tool Actions (Priority: P1)

As an operator running ESentOS tools, I need file, shell, and HTTP actions checked before any side effect happens so that an agent cannot accidentally read outside approved paths, run unapproved commands, or call unapproved domains.

**Why this priority**: This is the security wall for all side-effecting tool execution; without it, later stories cannot be trusted.

**Independent Test**: Can be tested by submitting allowed and denied file paths, shell commands, and HTTP URLs to sandbox enforcement and confirming denied actions fail before external IO occurs.

**Acceptance Scenarios**:

1. **Given** a whitelist that allows a workspace path, **When** a file action targets that path, **Then** the action is allowed.
2. **Given** a whitelist that excludes a path, **When** a file action targets that path or traverses out with `..`, **Then** the action is rejected.
3. **Given** a command whitelist, **When** a shell action starts with an unlisted command, **Then** the action is rejected.
4. **Given** an HTTP domain whitelist, **When** a URL host is outside the whitelist, **Then** the action is rejected.

---

### User Story 2 - Preserve Future Isolation Choices (Priority: P2)

As a maintainer, I need the sandbox contract to express controlled action enforcement without encoding whitelist, container, or microVM concepts so that stronger implementations can be added later without changing tool callers.

**Why this priority**: Lesson 23 makes interface neutrality the long-term architecture decision; this keeps the first implementation from shaping the public contract too narrowly.

**Independent Test**: Can be tested by reviewing the public sandbox contract and verifying only action type and target are exposed to callers.

**Acceptance Scenarios**:

1. **Given** the public sandbox contract, **When** a caller requests enforcement, **Then** it passes a neutral action object rather than implementation-specific policy data.
2. **Given** a future stronger sandbox implementation, **When** it implements the existing contract, **Then** file, shell, and HTTP callers do not require signature changes.

---

### User Story 3 - Reuse Tool Failure Auditing (Priority: P3)

As an auditor, I need sandbox denials to surface as ordinary tool execution failures so that existing tool invocation audit records capture denied actions with readable reasons.

**Why this priority**: The project constitution requires full traceability, and lesson 24 explicitly avoids a separate sandbox audit path.

**Independent Test**: Can be tested by executing a denied tool action through the existing tool executor and confirming the failure result and audit record include the sandbox reason.

**Acceptance Scenarios**:

1. **Given** a denied sandbox action, **When** a tool executes through the existing executor, **Then** the invocation is recorded as unsuccessful with the denial message.
2. **Given** a denied action, **When** enforcement fails, **Then** the underlying file, process, HTTP, or notification side effect does not occur.

### Edge Cases

- Empty file, shell, or HTTP whitelist means deny all matching actions.
- Relative path traversal using `..` must not escape an allowed root.
- Wildcard domains such as `*.example.com` match true subdomains like `api.example.com` but not lookalikes such as `evil-example.com`.
- Shell command matching is based on the first trimmed token; leading spaces must not bypass checks.
- HTTP URLs with missing or unparsable hosts are rejected.
- Notification targets that perform outbound delivery must be checked before adapter send is invoked.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST expose a sandbox enforcement contract for controlled file, shell, and HTTP-style actions.
- **FR-002**: System MUST reject file actions whose normalized absolute targets are outside configured allowed roots.
- **FR-003**: System MUST reject shell actions whose first command token is not configured as allowed.
- **FR-004**: System MUST reject HTTP actions whose target host is not configured as an allowed exact domain or matching wildcard subdomain.
- **FR-005**: System MUST treat empty allowlists as deny-all, not as disabled enforcement.
- **FR-006**: System MUST provide a dedicated sandbox violation failure with a human-readable reason.
- **FR-007**: System MUST check file, shell, HTTP, and notification tools before real IO or outbound delivery occurs.
- **FR-008**: System MUST allow sandbox denials to flow through the existing tool execution failure and audit path.
- **FR-009**: System MUST avoid adding container, VM, image, runtime, or isolation-level concepts to the public enforcement contract in this feature.
- **FR-010**: System MUST document that the core-stage whitelist sandbox is an application-layer guardrail, not strong isolation for untrusted multi-tenant code.

### Key Entities *(include if feature involves data)*

- **Sandbox Action**: A request to enforce one side-effecting operation; defined by action type and target.
- **Action Type**: The kind of action being checked: file access, shell execution, or HTTP request.
- **Whitelist Policy**: Configured allowlists for file roots, shell command names, and HTTP domains.
- **Sandbox Violation**: A rejected action with a readable reason for users, model feedback, and audit.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All lesson 24 harness cases for file, shell, HTTP, and tool wiring pass in automated tests.
- **SC-002**: Denied tool actions perform zero underlying IO in wiring regression tests.
- **SC-003**: Sandbox denial reasons are visible in existing tool failure results and audit records in executor tests.
- **SC-004**: A maintainer can verify from the public contract that no implementation-specific isolation vocabulary appears.

## Assumptions

- Lesson 23 is review material; lesson 24 is the code-producing sandbox lesson.
- Existing lesson 20 tool abstractions and built-in tools remain the integration point.
- Existing `ToolExecutor` failure/audit behavior is reused rather than redesigned.
- The implementation package follows the current repository namespace `com.esentos.*`.
- No new third-party dependency is required for the core-stage whitelist implementation.
