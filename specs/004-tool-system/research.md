# Research: ESentOS Tool 体系（第 20 节）

## 决策 1：MCP 接入使用官方 Java SDK 0.10.0

- **Decision**: `io.modelcontextprotocol.sdk:mcp:0.10.0`（compile 依赖），经同步 API
  （`McpClient.sync(transport).build()` → `McpSyncClient`）调用。
- **Rationale**: 课件方式二示例即官方 SDK 形态；本地仓库已缓存（`D:\softs\maven\repository`），
  离线可用；0.10.0 的 jackson-databind 2.17.0 与 Spring Boot 3.3.7 BOM（2.17.2）兼容；
  H3 已用 `javap` 核实 `McpClient$SyncSpec`/`McpSyncClient.listTools()/callTool()`/
  `StdioClientTransport`/`ServerParameters.builder`/`McpSchema.Tool`/`CallToolResult`/
  `TextContent`/`JsonSchema.properties` 全部存在。
- **Alternatives considered**: ① 自研最小 stdio JSON-RPC 客户端（零依赖，但需新增
  `McpClient`/`McpToolSpec`/`StdioMcpClient` 公共类型并自行维护协议细节）；② MCP SDK 2.0.0
  （本地有，但依赖 jackson 2.20/servlet 6.1，与 Boot 3.3.7 冲突风险高）。均拒绝。
- **Notes**: reactor-core 3.7.0 为传递依赖（本地已有）；本项目代码零响应式路径，仅调用
  `McpSyncClient` 阻塞方法，H4 不变式⑤由"同步 API + 无自建线程"守住。根 pom
  dependencyManagement 显式固定 reactor-core 3.7.0：Boot BOM 会收敛到 3.6.13，但本地离线
  仓库无 3.6.13，而 SDK 声明版本 3.7.0 本地可用。

## 决策 2：Sandbox 接口三件套在本节以"接口调用形式"创建

- **Decision**: 本节创建 `Sandbox`/`SandboxAction`/`ActionType`（`com.esentos.tool.sandbox`），
  三个内置工具构造注入并在 execute 首行调用 `enforce(...)`；测试用 `TestSandbox` 桩验证
  "越界会被拦"（断言 `RuntimeException`）。
- **Rationale**: 课件 20 节"说明：白名单校验先以接口调用形式接入"，且验收 harness 要求三个
  内置工具测试各有"越界会被拦"用例；没有接口类型则调用位与测试都无法落地。接口无实现词，
  `WhitelistSandbox`/`SandboxViolationException`/三块配置/接线回归（verify never）按课件仍归
  24 节，24 节接入后 20 节越界断言（RuntimeException 及其子类）依然成立。
- **Alternatives considered**: 全部留 24 节（20 节 harness 越界用例只能延后，与课件验收表
  冲突）；在工具内建私有校验（污染工具抽象、违反接口先行）。均拒绝。

## 决策 3：注册表 ↔ 执行器桥接延后

- **Decision**: 不动 17 节 `ToolHandler`/`DefaultToolExecutor`；本节交付 `ToolRegistry` 与
  工具化注册（`NotifyTools` 变 `OryxTool`），ReAct 实际调用桥接（注册表 → 执行器，含 Spring
  装配）留 27/28 串联课。
- **Rationale**: 课件 20 节交付物清单不含执行器改造；`ToolHandler` javadoc 自述"Minimal
  executable tool contract used until the full Tool system lands"，落地时点在串联课统一更稳；
  改 17 节公共接口属软门禁，需本课件明确列为改造点（未列）。
- **Alternatives considered**: 新增 `OryxToolHandler` 适配器（超出交付物清单的公共类型）；
  直接改造 `DefaultToolExecutor`（触碰前序公共接口）。均拒绝。

## 决策 4：getInputSchema 返回 Map<String, Object>

- **Decision**: `OryxTool.getInputSchema()` 返回 `Map<String, Object>`（ESentOS 既有
  `ToolSchema`/`ModelToolSchema` 的 schema 表示），不做 Spring AI `JsonSchema` 类型。
- **Rationale**: 基线无 Spring AI（003-notify 已记录）；Provider 侧 `ToolSchemaAdapter`
  消费的就是 `Map<String,Object>` 形态；MCP 的 `McpSchema.JsonSchema.properties` 本身是
  `Map<String,Object>`，映射零成本。

## 决策 5：MCP 核心阶段只实现 stdio 传输

- **Decision**: `transport: stdio`（默认）走 `StdioClientTransport`；配置中非 stdio 值 WARN
  跳过。SSE 留扩展阶段。
- **Rationale**: 课件 20 节配置字段只列 name/transport/command/env（无 url 字段），stdio
  即可覆盖命令启动型 server；与"失联只告警"同语义，不新增未列明配置键。

## 决策 6：内置工具实现形态

- **Decision**: 文件用 JDK `Files`、命令用 `ProcessBuilder`（Windows `cmd /c`、Unix
  `/bin/sh -c` + `waitFor(Duration)` 超时）、HTTP 用 `java.net.http.HttpClient`（同步、超时）。
- **Rationale**: 全部 JDK 内置、离线可用、无新增依赖；同步阻塞与 H4 不变式⑤一致。

## 依赖核实（H3）

- `io.modelcontextprotocol:sdk:mcp:0.10.0` ✓ 本地缓存；`reactor-core:3.7.0` ✓；
  `jackson-databind:2.17.x` ✓；`org.mockito:mockito-core:5.14.2` ✓（BOM 管理）；
  `org.yaml:snakeyaml:2.3` ✓（BOM 管理）。全部不需要公网下载。
