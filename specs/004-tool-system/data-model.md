# Data Model: ESentOS Tool 体系（第 20 节）

本节无数据库表（无新持久化）。以下为内存/配置侧的领域模型。

## 工具（OryxTool）

- 字段：名称（唯一，LLM 点名用）、用途说明、参数说明（JSON Schema 形态
  `Map<String,Object>`）、执行入口（JSON 输入 → 工具结果）。
- 约束：名称/用途/参数说明任一为空即违反契约（`OryxToolContractTest` 拦截）；名称在注册表内
  唯一（重名注册 fail-fast）。

## 工具结果（ToolResult）

- 字段：成功标识、结果内容、错误信息、是否可重试。
- 约束：成功时错误信息可为空；失败时内容可为空；`retryable` 供 ReAct 循环决定是否值得重试。
- 关系：由 `OryxTool.execute` 产生，最终经 17 节 `ToolExecutor` 审计路径写入 `tool_invocations`
  （本节不新增审计）。

## 工具注册表（ToolRegistry）

- 字段：按名称索引的工具集合（不可变视图）。
- 行为：注册（重名拒绝）、查询（contains/all）、按 Profile `tools` 过滤（精确子集）。
- 关系：收录三类来源——内置（File/Shell/Http/Notify）、Java 插件（任意实现 `OryxTool` 的
  Bean）、MCP（`McpToolAdapter` 包装）。

## MCP 服务器配置（McpServerConfig）

- 字段：name（唯一，日志用）、transport（核心阶段仅 stdio）、command（启动命令，可含参数）、
  env（环境变量映射，凭证仅 `${ENV}` 占位）。
- 来源：`.oryxos/mcp_servers.yaml`（snakeyaml 解析）。
- 约束：name 必填；transport 非 stdio 时 WARN 跳过；配置解析失败只影响该 server。

## MCP 客户端与适配器（McpSyncClient / McpToolAdapter）

- `McpSyncClient`：SDK 同步客户端，`listTools()` 返回工具规格列表，`callTool(...)` 返回调用
  结果，`close()` 释放进程/连接。
- `McpToolAdapter`：把一个 MCP 工具规格包装成 `OryxTool`；执行时把参数原样转发给对应 server，
  结果统一包装为 `ToolResult`（失败标可重试）。
- 状态：连接成功 → 注册工具；连接失败/超时 → WARN 跳过（不阻断其他 server 与系统启动）。

## Sandbox 接口（接口调用形式）

- `SandboxAction(type, target)`：`type ∈ {FILE_ACCESS, SHELL_EXEC, HTTP_REQUEST}`，target 为
  纯字符串（路径/命令/URL）。
- `Sandbox.enforce(action)`：校验不通过抛运行时异常终止工具执行；具体实现
  （`WhitelistSandbox`）与专用异常（`SandboxViolationException`）由 24 节交付。
- 关系：File/Shell/Http 三个内置工具各持有 `Sandbox` 依赖，execute 首行调用。
