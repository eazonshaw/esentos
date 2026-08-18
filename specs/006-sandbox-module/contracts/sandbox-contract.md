# Sandbox Contract

## Public Enforcement Interface

```java
void enforce(SandboxAction action)
```

## Caller Responsibilities

- Construct a `SandboxAction` with the correct `ActionType` before any real IO or outbound delivery.
- Pass the raw target string that would otherwise be executed, read, written, listed, requested, or notified.
- Let enforcement failures propagate to the existing tool execution failure path.

## Implementation Responsibilities

- Allow only actions matching configured allowlists.
- Deny blank, malformed, or non-matching targets.
- Raise `SandboxViolationException` with a readable message when denied.
- Keep implementation-specific helper methods private.
- Preserve the public contract without container, VM, image, or isolation-level vocabulary.

## Covered Tool Wiring

| Tool | ActionType | Target |
|------|------------|--------|
| `read_file` | `FILE_ACCESS` | Requested path |
| `write_file` | `FILE_ACCESS` | Requested path |
| `list_dir` | `FILE_ACCESS` | Requested path |
| `shell` | `SHELL_EXEC` | Requested command |
| `http_get` | `HTTP_REQUEST` | Requested URL |
| `http_post` | `HTTP_REQUEST` | Requested URL |
| `notify` | `HTTP_REQUEST` | Outbound notification endpoint target |

## Non-Goals

- No container runtime contract.
- No microVM runtime contract.
- No resource quota model in this feature.
- No separate sandbox audit store.
