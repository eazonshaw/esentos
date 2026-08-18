# Quickstart: Sandbox Module Validation

## Prerequisites

- JDK 21 available.
- Maven uses local/internal dependency cache.
- Work from repository root.

## Full Gate

```powershell
$env:JAVA_HOME='D:\softs\java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -B clean verify
```

Expected result: all unit tests and static analysis gates pass.

## Focused Sandbox Tests

```powershell
$env:JAVA_HOME='D:\softs\java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -B -pl esentos-tool -Dtest=WhitelistSandboxTest test
```

Expected result: file allow/deny, path traversal, shell allow/deny, and HTTP exact/wildcard domain cases pass.

## Focused Tool Wiring Tests

```powershell
$env:JAVA_HOME='D:\softs\java\jdk-21.0.11'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -B -pl esentos-tool -Dtest=FileToolsTest,ShellToolsTest,HttpToolsTest,WebhookNotifyAdapterTest test
```

Expected result: denied inputs are blocked before underlying IO or adapter send.

## Manual Checks Remaining

- Run one real chain with only `ls` allowed and confirm a denied command creates a readable `success=false` tool invocation audit record.
- Review `Sandbox.enforce(SandboxAction)` and confirm a future `KataMicroVmSandbox` could implement it without changing tool callers.
- Confirm configuration documentation states empty allowlists deny all.
