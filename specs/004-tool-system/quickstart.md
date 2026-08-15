# Quickstart: ESentOS Tool 体系（第 20 节）

## 前置条件

- JDK 21、Maven（本地仓库 `D:\softs\maven\repository`，MCP SDK 0.10.0 已缓存，离线可用）。
- 位于 `codex/tool` 分支。

## 自动验证（harness）

```powershell
# 只跑本节模块测试（含前序依赖模块）
mvn -B -pl esentos-tool,esentos-core -am test

# 全量门禁（Spotless/Checkstyle/P3C/SpotBugs/FindSecBugs + 全部测试）
mvn -B clean verify
```

预期：`OryxToolContractTest`（注册表内每个工具三件套非空）、`ToolRegistryTest`（三类来源
注册 + Profile 过滤精确子集 + 重名 fail-fast）、`FileToolsTest`/`ShellToolsTest`/
`HttpToolsTest`（正常跑通 + 越界被拦）、`McpClientServiceTest`（失联只 WARN、其余照常注册）、
`McpToolAdapterTest`（转发/包装/失败可重试）全部通过。

## 人工验证（依赖真实外部资源，harness 覆盖不了）

1. **方式三（Java 插件）**：写一个实现 `OryxTool` 的 Spring Bean 并注册进 `ToolRegistry`，
   确认契约测试自动纳入、可在注册表中查询到。
2. **方式二（真实 MCP server）**：在 `.oryxos/mcp_servers.yaml` 声明一个真实 stdio server
   （凭证用 `${ENV}` 占位），启动后确认其工具被注册、调用结果正确；再故意停掉该 server，
   确认启动只记 WARN、其余工具照常注册。
3. **白名单拦截（24 节前用测试桩验证）**：`TestSandbox` 之外，24 节接入 `WhitelistSandbox`
   后，用真实配置（`file.allowed_paths`/`shell.allowed_commands`/`http.allowed_domains`）跑
   一次白名单外调用，确认链路抛异常且 `tool_invocations` 有 success=false 记录。
4. **审计目检**：工具调用成功与失败都会经 17 节 `ToolExecutor` 写入 `tool_invocations`
   （本节工具执行成败语义即供该链路使用）。

## 契约与数据模型

- [工具契约](contracts/tool-contract.md)
- [数据模型](data-model.md)
