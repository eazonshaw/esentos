# Tool 契约：统一工具抽象与注册边界

本文档定义 Tool 体系的稳定边界：任何来源的工具（内置、Java 插件、MCP）都以同一形态注册与
调用，ReAct 循环不感知来源差异。

## OryxTool

```text
OryxTool
  getName()          -> String                  # 工具名，LLM 点名；注册表内唯一
  getDescription()   -> String                  # 用途说明，给 LLM 看
  getInputSchema()   -> Map<String, Object>     # 参数说明（JSON Schema 形态）
  execute(JsonNode)  -> ToolResult              # 真正执行；输入 JSON，返回统一结果
```

契约三件套（name/description/inputSchema）非空为硬性要求，缺一即契约违规。

## ToolResult

```text
ToolResult(success: boolean, content: String, errorMessage: String, retryable: boolean)
  ToolResult.success(content)
  ToolResult.failure(errorMessage, retryable)
```

`retryable` 语义：ReAct 循环拿到失败结果时判断该错误值不值得再调一次；MCP 转发失败默认
可重试（`failure("MCP 调用失败", true)`）。

## ToolRegistry

```text
ToolRegistry(Iterable<OryxTool> initialTools)
  register(OryxTool)             # 重名 -> IllegalArgumentException（fail-fast）
  contains(String name) -> boolean
  all() -> List<OryxTool>
  forProfile(Profile) -> List<OryxTool>   # 按 profile.tools() 精确过滤（不多不少）
```

过滤语义：结果子集必须恰好等于 Profile 声明的工具名列表；未声明名不出现（不多）、声明名必须
命中（不少）。

## Sandbox（接口调用形式，实现 24 节交付）

```text
Sandbox.enforce(SandboxAction action)
SandboxAction(type: ActionType, target: String)
ActionType = FILE_ACCESS | SHELL_EXEC | HTTP_REQUEST
```

接口不携带"白名单""容器""microVM"等实现词；校验失败抛运行时异常，沿既有工具失败审计路径
记入 `tool_invocations`（success=false、error_message=异常信息）。

## MCP 接入

```text
McpServerConfig(name, transport, command, env)
McpClientService.connectAll()   # 逐个连接并注册；失败仅 WARN，不阻断其他 server 与启动
McpToolAdapter -> OryxTool      # name/description/inputSchema 直映 tools/list 返回
                                # execute 经 callTool 原样转发，结果包装 ToolResult
```

失联隔离契约：单个 server 连接失败/超时只记告警并跳过其工具；其余 server 照常注册；启动不
抛异常。
