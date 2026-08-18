# Research: Sandbox Module

## Decision: Use application-layer allowlist enforcement for the core stage

**Rationale**: Lesson 23 and TechnicalSolution §6.7 choose the lowest-cost guardrail for the current trusted/demo stage: check file roots, shell command names, and HTTP domains before side effects. This keeps ESentOS single-binary and offline-friendly while establishing a first governance layer.

**Alternatives considered**: Container isolation and microVM isolation. Both remain extension-stage options triggered by untrusted code, multi-tenancy, or large-scale mutually untrusted execution.

## Decision: Keep the public contract neutral

**Rationale**: `Sandbox.enforce(SandboxAction)` expresses the intent to execute a controlled action. `SandboxAction` carries only action type and target so future container or microVM implementations can implement the same contract without changing built-in tool callers.

**Alternatives considered**: Separate public methods such as `checkPath`, `checkCommand`, and `checkDomain`. Rejected because they encode the first whitelist implementation into the interface.

## Decision: Empty allowlists deny all

**Rationale**: The constitution requires deny-by-default egress and governed side effects. Treating empty configuration as disabled enforcement would be an unsafe default.

**Alternatives considered**: Fail open or allow all during development. Rejected because it would make production misconfiguration dangerous and weaken the harness.

## Decision: Reuse existing tool failure and audit behavior

**Rationale**: Lesson 24 explicitly says sandbox denials are ordinary tool failures. Throwing `SandboxViolationException` before IO lets `ToolExecutor` record `success=false` and a readable error message without a parallel audit path.

**Alternatives considered**: Add a separate sandbox audit table or executor branch. Rejected because it duplicates the established audit chain and broadens scope.

## Decision: No new third-party dependencies

**Rationale**: File path, command token, and URI host validation can be done with JDK APIs. This avoids network downloads and keeps the feature inside existing build gates.

**Alternatives considered**: External policy engines or URL matching libraries. Rejected for the core lesson because they are not required by the harness.
