# Implementation Plan: ESentOS Tool 体系（第 20 节）

**Branch**: `codex/tool` | **Date**: 2026-08-15 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/004-tool-system/spec.md`

## Summary

为 Agent 补齐"能动手干事"的工具模块：先立统一工具抽象（`OryxTool`/`ToolResult`），再建
`ToolRegistry` 统一收纳三类来源（内置 / Java 插件 / MCP）的工具，并按 Profile 的 `tools`
字段精确过滤出每个 Agent 的可用子集；交付六个内置工具（文件 3 个、命令 1 个、HTTP 2 个），
接入外部 MCP server（方式二）并保证单个 server 失联只告警不拖垮启动；上一节的通知能力
（`NotifyTools`）完成工具化收尾（统一结果类型 + 工具注册）。文件/命令/HTTP 三类工具执行前
一律以接口调用形式过白名单校验，具体实现（`WhitelistSandbox`）由第 24 节 Sandbox 课程交付。

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: 固定技术栈句（适配 ESentOS 基线）：JDK 21 + Spring Boot 3.x
（`spring-boot-dependencies` BOM 锁定）；本项目沿用既有工程基线，**不引入 Spring AI Alibaba**
（003-notify 已记录的既有差异，本节不改变该边界），工具注册走 `OryxTool` + `ToolRegistry`
自有抽象；方式二 MCP 接入使用 **`io.modelcontextprotocol.sdk:mcp:0.10.0`**（已在本地仓库
`D:\softs\maven\repository` 缓存、离线可用，H3 已核实 `McpClient.sync`/`McpSyncClient`/
`StdioClientTransport`/`ServerParameters.builder`/`McpSchema.Tool`/`CallToolResult`/
`TextContent` 等 API；传递依赖 reactor-core 3.7.0、jackson-databind 2.17.x 本地均有，BOM 会
把 jackson 收敛到 2.17.3；根 pom dependencyManagement 固定 reactor-core 3.7.0——Boot BOM 的
3.6.13 本地缺失，SDK 声明版本即 3.7.0）。测试用 Mockito（BOM 管理版本 5.11.0，本地已有）；
`snakeyaml`
（BOM 2.3）显式声明用于解析 `.oryxos/mcp_servers.yaml`。SQLite + Spring Data JPA 与本节无
交集（无新表、无新持久化），沿用既有手工建表约定。凭证走环境变量占位，不落明文。

**Storage**: 本节无新表、无新持久化；不依赖 `hibernate.ddl-auto=update`。新增配置文件
`.oryxos/mcp_servers.yaml`（name/transport/command/env），仅示例占位，凭证用 `${ENV}` 占位。

**Testing**: JUnit 5 + Mockito；测试策略按课件"验收 harness"执行：`OryxToolContractTest`、
`ToolRegistryTest`、`FileToolsTest`/`ShellToolsTest`/`HttpToolsTest`、
`McpClientServiceTest`、`McpToolAdapterTest`（覆盖契约三件套非空、注册过滤精确子集、越界
拦截、MCP 失联隔离、调用转发与失败可重试），单测默认跑、集成冒烟打 `@Tag("integration")`
CI 跳过；实现完成的定义是 `mvn clean verify` 全绿（含 P3C/SpotBugs/FindSecBugs/PMD）。

**Target Platform**: 企业内网受控环境与单机演示环境；测试全部离线可跑（MCP 用 Mockito
mock `McpSyncClient`，不连真实 server）。

**Project Type**: Maven 模块化单体，`esentos-core` 放核心抽象、`esentos-tool` 放注册表/
内置工具/MCP/Sandbox 接口。

**Performance Goals**: 工具执行为同步阻塞调用；文件/命令/HTTP 均设超时；无新增线程模型。

**Constraints**: 无公网依赖（MCP SDK 已本地缓存，不触发下载）；凭证仅环境变量占位；同步阻塞
模型；不使用 Reactor、`CompletableFuture` 或自建线程池（MCP SDK 的 reactor 为传递依赖，仅经
其同步 API 调用，本项目代码零响应式路径）；无 Spring AI 自动工具执行路径；避开 P3C/ASM 解析
不了的 Java 18+ 语法形态（如增强 switch 的 `default ->` 写法），静态检查是构建门禁。

**Scale/Scope**: 1 个统一抽象接口 + 1 个结果记录 + 1 个注册表 + 6 个内置工具 + MCP 服务与
适配器 + Sandbox 接口三件套（接口调用形式）+ `NotifyTools` 工具化收尾 + 配置样例 + 6 个
harness 测试类。

## Constitution Check

| 原则 | 设计落实 | 状态 |
|------|----------|------|
| 内网与离线优先 | MCP SDK 0.10.0 本地缓存、离线可用；测试全部 mock/本地临时文件，不触网 | PASS |
| 身份继承与最小权限 | 按 Profile `tools` 字段过滤工具子集（精确匹配）；注册表不越权 | PASS |
| 所有副作用均受治理 | File/Shell/Http 三个工具执行首行调用 `Sandbox.enforce(...)`（接口调用形式）；实现 24 节交付 | PASS |
| 全链路审计 | 工具执行成败走既有 `tool_invocations` 审计（17 节 ToolExecutor），本节不新增审计机制 | PASS |
| 数据主权与最小暴露 | `.oryxos/mcp_servers.yaml` 仅示例；凭证/地址只经环境变量占位；MCP server 名入 WARN 日志，参数不落明文 | PASS |
| 适配器边界 | `OryxTool` 统一屏蔽来源；MCP 走协议客户端；Sandbox 接口无白名单/容器等实现词 | PASS |
| 质量与可运维性 | harness 先行（含契约、过滤、拦截、失联隔离）；`mvn clean verify` 为完成门禁 | PASS |

### Clarified Decisions（按推荐方案定稿）

1. **MCP 接入**：官方 MCP SDK 0.10.0（Option A）。本地缓存离线可用、API 与课件示例一致；
   reactor-core 3.7.0 为传递依赖，仅经 `McpSyncClient` 同步 API 调用，本项目无响应式代码。
2. **Sandbox 接口时点**：按课件 20 节"白名单校验先以接口调用形式接入"，本节创建
   `Sandbox`/`SandboxAction`/`ActionType` 三件套并接线三个内置工具；`WhitelistSandbox`/
   `SandboxViolationException`/三块配置/接线回归（mock 底层执行器 verify never）仍归 24 节。
3. **执行链路桥接**：保留 17 节 `ToolHandler`/`ToolExecutor` 边界不动，注册表 ↔ 执行器桥接
   （含 Spring 装配）留 27/28 串联课；本节完成"工具化注册"（`NotifyTools` 变 `OryxTool` 并
   注册进 `ToolRegistry`）。
4. **`getInputSchema` 形态**：返回本项目既有 schema 表示（`Map<String, Object>`），不做
   Spring AI `JsonSchema` 类型；MCP 的 `McpSchema.JsonSchema`（properties 为 Map）映射到该
   表示。
5. **MCP 传输范围**：核心阶段实现 stdio（command/env）；配置 `transport` 非 stdio 时 WARN
   跳过（与失联隔离同语义），SSE 留扩展阶段。

## Project Structure

### Documentation

```text
specs/004-tool-system/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── tool-contract.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code

```text
esentos-core/
└── src/main/java/com/esentos/core/tool/
    ├── OryxTool.java          # 统一工具抽象（name/description/inputSchema/execute）
    └── ToolResult.java        # success/content/errorMessage/retryable

esentos-tool/
├── pom.xml                    # + mcp 0.10.0（compile）、+ mockito-core（test）、+ snakeyaml（compile）
└── src/
    ├── main/java/com/esentos/tool/
    │   ├── ToolRegistry.java          # 注册/重名 fail-fast/contains/all/按 Profile.tools 过滤
    │   ├── sandbox/
    │   │   ├── Sandbox.java           # void enforce(SandboxAction)（接口调用形式，实现 24 节）
    │   │   ├── SandboxAction.java     # record(type, target)
    │   │   └── ActionType.java        # FILE_ACCESS/SHELL_EXEC/HTTP_REQUEST
    │   ├── builtin/
    │   │   ├── FileTools.java         # read_file/write_file/list_dir
    │   │   ├── ShellTools.java        # shell
    │   │   ├── HttpTools.java         # http_get/http_post
    │   │   └── NotifyTools.java       # 改造：notify 返回 ToolResult 并实现 OryxTool
    │   └── mcp/
    │       ├── McpServerConfig.java   # name/transport/command/env
    │       ├── McpClientService.java  # 读 yaml、连接、注册；失联 WARN 跳过
    │       └── McpToolAdapter.java    # 包装 McpSchema.Tool → OryxTool
    └── test/java/com/esentos/tool/
        ├── OryxToolContractTest.java
        ├── ToolRegistryTest.java
        ├── builtin/FileToolsTest.java
        ├── builtin/ShellToolsTest.java
        ├── builtin/HttpToolsTest.java
        ├── mcp/McpClientServiceTest.java
        ├── mcp/McpToolAdapterTest.java
        └── TestSandbox.java           # 测试桩：小白名单，越界抛 RuntimeException

config（根）
└── .oryxos/
    └── mcp_servers.yaml        # 示例配置（注释掉真实 server，凭证仅 ${ENV}）
```

**Structure Decision**: 模块落位照抄课件第 20 行——`OryxTool`/`ToolResult` 归 `oryxos-core`
（ESentOS 为 `esentos-core`），其余（Registry/内置 Tool/MCP/Sandbox 接口）归 `oryxos-tool`
（`esentos-tool`）。Sandbox 接口三件套与三个内置工具同模块，与 24 节课程一致；`NotifyTools`
原地改造不移动包。MCP 包内不新增文档外抽象：`McpClientService` 以构造注入的客户端工厂
（`Function<McpServerConfig, McpSyncClient>`）实现可测性，默认工厂用 SDK 的
`McpClient.sync(...)` + `StdioClientTransport`。

## Design

### 统一抽象（esentos-core）

```text
OryxTool {
  String getName();                    // LLM 点名
  String getDescription();             // 给 LLM 看
  Map<String, Object> getInputSchema();// 参数说明（ESentOS schema 表示）
  ToolResult execute(JsonNode input);  // 真正执行
}

ToolResult(success, content, errorMessage, retryable)   // record
  success(content) / failure(errorMessage, retryable)    // 静态工厂
```

### ToolRegistry（esentos-tool）

- 构造：`ToolRegistry(Iterable<OryxTool> initialTools)`（与 `DefaultToolExecutor` 同风格）。
- `register(OryxTool)`：重名抛 `IllegalArgumentException`（配置错误 fail-fast）。
- `contains(String name)` / `all()`：供契约测试与 MCP 失联测试使用。
- `forProfile(Profile)`：按 `profile.tools()` 过滤，子集精确匹配（未声明工具名不出现）。

### Sandbox 接口三件套（esentos-tool/sandbox，接口调用形式）

```text
Sandbox.enforce(SandboxAction action)
SandboxAction = record(ActionType type, String target)
ActionType = FILE_ACCESS | SHELL_EXEC | HTTP_REQUEST
```

接口不携带白名单/容器/microVM 等实现词；`WhitelistSandbox` 与 `SandboxViolationException`
（extends RuntimeException）由 24 节交付。本节测试用 `TestSandbox` 桩：路径/命令/域名命中
测试白名单放行，越界抛 `RuntimeException`（课件 20 节越界用例断言的就是 RuntimeException，
24 节换成专用异常后仍满足）。

### 内置工具（esentos-tool/builtin）

- `FileTools`：`read_file(path)`/`write_file(path, content)`/`list_dir(path)`，JDK `Files`；
  每个 execute 首行 `sandbox.enforce(new SandboxAction(FILE_ACCESS, path))`。
- `ShellTools`：`shell(command)`，`ProcessBuilder` 执行（Windows `cmd /c`、Unix `/bin/sh -c`），
  `waitFor(Duration)` 超时；首行 `enforce(SHELL_EXEC, command)`；失败把 stderr 并入错误信息。
- `HttpTools`：`http_get(url)`/`http_post(url, body)`，`java.net.http.HttpClient` 同步请求、
  设超时；首行 `enforce(HTTP_REQUEST, url)`；5xx/IO 异常上抛。
- `NotifyTools`（改造）：`notify(content, channel)` 返回 `ToolResult`（替换 19 节占位
  `String`）；`NotifyTools implements OryxTool`（name=`notify`，schema 声明 content/channel）；
  渠道解析与发送逻辑不动；webhook 白名单调用位注释保持（24 节接线）。

### MCP 接入（esentos-tool/mcp）

- `McpServerConfig(name, transport, command, env)`：解析 `.oryxos/mcp_servers.yaml`（snakeyaml）。
- `McpClientService(ToolRegistry registry, Path configPath, Function<McpServerConfig, McpSyncClient> clientFactory)`：
  `connectAll()` 遍历配置 → 默认工厂 `McpClient.sync(new StdioClientTransport(ServerParameters.builder(command).env(env).build())).requestTimeout(...).build()` →
  `client.listTools().tools()` 逐个 `registry.register(new McpToolAdapter(client, tool))`；
  任一 server 异常只 `log.warn("MCP server {} 连接失败，跳过它的工具", name, e)` 继续。
- `McpToolAdapter(McpSyncClient client, McpSchema.Tool spec) implements OryxTool`：
  name/description 直映；`getInputSchema()` 把 `McpSchema.JsonSchema`（type/properties/required/
  additionalProperties/defs/definitions）转 `Map<String,Object>`（null 剔除）；
  `execute(JsonNode)` → `client.callTool(new CallToolRequest(name, arguments Map))` →
  `TextContent` 拼接为内容；`isError()==true` 或异常 → `ToolResult.failure("MCP 调用失败", true)`
  （可重试）。

### 配置

`.oryxos/mcp_servers.yaml`：`servers:` 列表，每项 `name/transport/command/env`；真实地址只以
`${ENV}` 占位形式示例，默认全部注释；transport 非 `stdio` 时服务层 WARN 跳过。

## Test Strategy

测试策略按课件"验收 harness"执行：

- `OryxToolContractTest`：`@ParameterizedTest` + `@MethodSource("allRegisteredTools")` 遍历
  `ToolRegistry`（内置六工具 + notify），断言 name/description/inputSchema 全非空（契约三件套，
  对应课件"每个工具的契约三件套都不能缺"）。
- `ToolRegistryTest`：三类来源（内置、Java 插件桩、MCP 适配器）以 `OryxTool` 注册；按
  Profile `tools` 过滤后子集精确匹配（不多不少）；`contains`；重名注册 fail-fast。
- `FileToolsTest`/`ShellToolsTest`/`HttpToolsTest`：各自"正常能跑通 + 越界会被拦"两条
  （`TestSandbox` 桩；越界断言 `RuntimeException`，对应课件 `http_get` 模板用例）。
- `McpClientServiceTest`：mock `McpSyncClient`；坏 server `listTools()` 抛
  `ConnectException` → `connectAll()` 不抛异常、好 server 工具照常注册、坏 server 工具不出现
  （对应课件"某个MCP_server失联_不能拖垮启动和其他工具"）。
- `McpToolAdapterTest`：mock `McpSyncClient`；schema 三件套映射；execute 转发参数原样、
  成功结果包成 `ToolResult.success`；失败/异常 → `ToolResult.failure(可重试=true)`。
- 方法名用英文驼峰，课件中文语义进 `@DisplayName`；单测默认跑、集成冒烟打
  `@Tag("integration")` CI 跳过；实现完成的定义是 `mvn clean verify` 全绿。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 新增第三方依赖 `mcp:0.10.0`（含 reactor-core 传递） | 课件方式二即官方 MCP SDK 客户端；本地仓库已缓存、离线可用，H3 已核实全部目标 API | 自研 stdio JSON-RPC 客户端需新增多个交付物清单外公共类型并自行维护协议细节；SDK 的 reactor 仅经同步 API 使用，本项目无响应式代码 |
| 20 节提前创建 `Sandbox` 接口三件套 | 课件 20 节"白名单校验先以接口调用形式接入"，且 harness 要求"越界会被拦"本节可跑 | 全部留 24 节则 20 节 harness 的越界用例无法落地；24 节仍交付 `WhitelistSandbox`/`SandboxViolationException`/配置/接线回归，接口本身不再改 |
| 无 Spring AI `@Tool`（沿用基线） | 既有 ESentOS 工程无 Spring AI（003-notify 已记录），工具注册走 `OryxTool`+`ToolRegistry` | 引入 Spring AI 会推翻既有 Provider/ReAct/执行链路，超出本节范围 |
| 注册表 ↔ 执行器桥接延后 27/28 | 课件 20 节交付物清单不含 `ToolExecutor` 改造；17 节 `ToolHandler` javadoc 自述"full Tool system 落地前过渡" | 本节改执行器公共接口属软门禁；串联课时统一桥接更稳 |
| 触碰前序文件 `NotifyTools.java`（19 节） | 课件 20 节交付物明确"NotifyTools 在此完成 @Tool 注册"（改返回类型 + 实现 OryxTool） | 不改则 19 节延后的注册接线无法闭合 |
