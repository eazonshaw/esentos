# Data Model: Sandbox Module

## SandboxAction

Represents one side-effecting action submitted for enforcement.

| Field | Type | Required | Validation |
|-------|------|----------|------------|
| `type` | ActionType | Yes | Must be one supported action type |
| `target` | String | Yes | Must be non-blank |

## ActionType

Enumerates the supported action categories.

| Value | Meaning |
|-------|---------|
| `FILE_ACCESS` | Read, write, or list filesystem paths |
| `SHELL_EXEC` | Execute a shell command |
| `HTTP_REQUEST` | Send HTTP-style outbound requests, including webhook notification targets |

## WhitelistPolicy

Runtime configuration consumed by the whitelist implementation.

| Field | Meaning | Empty Behavior |
|-------|---------|----------------|
| `file.allowed_paths` | Root paths that file tools may access | Deny all file actions |
| `shell.allowed_commands` | Command first tokens that shell may run | Deny all shell actions |
| `http.allowed_domains` | Exact domains or wildcard subdomains allowed for outbound HTTP | Deny all HTTP actions |

## SandboxViolation

Runtime rejection raised when enforcement fails.

| Field | Meaning |
|-------|---------|
| `message` | Human-readable denial reason, suitable for tool failure and audit error text |

## State Transitions

```text
Requested action
  -> Enforced and allowed
  -> Underlying IO executes

Requested action
  -> Enforced and denied
  -> SandboxViolationException
  -> Existing ToolExecutor failure/audit path
```
