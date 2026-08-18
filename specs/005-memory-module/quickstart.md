# Quickstart: Memory 模块

## Prerequisites

- JDK 21 available locally
- Maven available locally
- Working directory at the repository root
- On Windows development machines, set `JAVA_HOME` to the local JDK 21 installation before running Maven.

## Validate the feature

1. Run the module tests:

```powershell
$env:JAVA_HOME='D:\softs\java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -pl esentos-memory test
```

2. Run the full verification suite:

```powershell
$env:JAVA_HOME='D:\softs\java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -B clean verify
```

## Expected outcomes

- Memory can be recorded and immediately reflected in the next context build.
- Long-lived memory survives a restart and remains readable.
- Keyword recall returns only matching long-lived memory.
- Archive trimming never removes core memory.

## Manual verification scenarios

- Record a core memory item, then confirm it is still available after multiple reads.
- Record enough archival memory to exceed the retention threshold, then confirm older archival content is reduced while core content remains intact.
- Query with a term that does not exist, then confirm the result is empty and non-failing.

## Related design notes

- See [data-model.md](./data-model.md) for the memory entities and retention rules.
- See [spec.md](./spec.md) for the user-facing requirements and success criteria.
