# Tasks: ESentOS Tool 体系（第 20 节）

**Input**: Design documents from `specs/004-tool-system/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/tool-contract.md

**Tests**: 按第 20 课验收 harness 测试先行；关键断言不得删减或放宽。六个测试类
（`OryxToolContractTest`/`ToolRegistryTest`/`FileToolsTest`/`ShellToolsTest`/`HttpToolsTest`/
`McpClientServiceTest`/`McpToolAdapterTest`）全部本节落地；方法名英文驼峰、课件中文语义进
`@DisplayName`。003-notify 延后的 `NotifyToolsTest`（T012）仍需 24 节 Sandbox 接线，继续延后。

## Phase 1: Setup

- [x] T001 核实锁定依赖与目标 API：`mvn -B -pl esentos-tool dependency:tree` 确认
      `io.modelcontextprotocol.sdk:mcp:0.10.0`（含 reactor-core 3.7.0、jackson-databind
      收敛 2.17.2）、`org.mockito:mockito-core`（BOM 5.14.2）、`org.yaml:snakeyaml`（BOM
      2.3）均来自本地仓库可解析（H3 已 javap 核实 SDK API）；结论写入
      `specs/004-tool-system/research.md`
- [x] T002 更新 `esentos-tool/pom.xml`：新增 `mcp:0.10.0`（compile）、`snakeyaml`（compile，
      BOM 锁版本）、`mockito-core`（test，BOM 锁版本）；`esentos-core/pom.xml` 新增
      `jackson-databind`（compile，`OryxTool.execute(JsonNode)` 所需，BOM 锁版本）；
      不新增 plan 外依赖
- [x] T003 [P] 建立包与目录：`esentos-tool/src/main/java/com/esentos/tool/sandbox/`、
      `esentos-tool/src/main/java/com/esentos/tool/mcp/`、
      `esentos-tool/src/test/java/com/esentos/tool/builtin/`、
      `esentos-tool/src/test/java/com/esentos/tool/mcp/`、
      `esentos-core/src/main/java/com/esentos/core/tool/`
- [x] T004 [P] 创建 `.oryxos/mcp_servers.yaml`：`servers:` 列表示例（name/transport/command/
      env），真实地址以 `${ENV}` 占位且默认注释；transport 非 `stdio` 说明 WARN 跳过语义

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: 统一抽象、结果类型、Sandbox 接口调用形式与注册表，是所有用户故事的地基

- [x] T005 [P] 在 `esentos-core/src/main/java/com/esentos/core/tool/OryxTool.java`
      定义统一工具抽象：`getName`/`getDescription`/`getInputSchema()`（返回
      `Map<String, Object>`）/`execute(JsonNode)` 返回 `ToolResult`；javadoc 注明来源无感知
- [x] T006 [P] 在 `esentos-core/src/main/java/com/esentos/core/tool/ToolResult.java`
      创建 record（success/content/errorMessage/retryable）+ `success(content)`/
      `failure(errorMessage, retryable)` 静态工厂
- [x] T007 [P] 在 `esentos-tool/src/main/java/com/esentos/tool/sandbox/` 创建
      `Sandbox`（`void enforce(SandboxAction)`，无实现词）、`SandboxAction(type, target)`
      record、`ActionType` 枚举（FILE_ACCESS/SHELL_EXEC/HTTP_REQUEST）；javadoc 注明
      WhitelistSandbox 与专用异常由 24 节交付
- [x] T008 在 `esentos-tool/src/main/java/com/esentos/tool/ToolRegistry.java`
      实现注册表：构造 `ToolRegistry(Iterable<OryxTool>)`、`register`（重名抛
      `IllegalArgumentException` fail-fast）、`contains`、`all`、`forProfile(Profile)`
      （按 `profile.tools()` 精确过滤）

**Checkpoint**: 地基就绪，四个用户故事可分别开工

## Phase 3: User Story 1 - 三类工具统一注册、按 Profile 过滤 (Priority: P1) 🎯 MVP

**Goal**: 任意来源工具以 `OryxTool` 注册进 `ToolRegistry`；契约三件套全非空；按 Profile
`tools` 过滤后子集精确匹配。

**Independent Test**: 注册内置/插件/MCP 三类工具后契约检查通过；过滤结果与声明清单
不多不少；重名注册明确失败。

### Tests for User Story 1（先写、先红）

- [x] T009 [US1] 在 `esentos-tool/src/test/java/com/esentos/tool/ToolRegistryTest.java`
      先写：三类来源（内置实现、Java 插件桩、MCP 适配器桩）均以 `OryxTool` 注册成功；按
      Profile `tools` 过滤子集精确匹配（不多不少）；`contains` 命中/未命中；重名注册抛
      `IllegalArgumentException`；方法名英文、语义进 `@DisplayName`
- [x] T010 [US1] 在 `esentos-tool/src/test/java/com/esentos/tool/OryxToolContractTest.java`
      先写：`@ParameterizedTest` + `@MethodSource("allRegisteredTools")` 遍历注册表（内置
      六工具 + notify），断言 name/description/inputSchema 全部非空（对应课件"每个工具的
      契约三件套都不能缺"）

### Implementation for User Story 1

- [x] T011 [US1] 实现/确认 `OryxTool`/`ToolResult`（T005/T006）与 `ToolRegistry`（T008）
      使 T009/T010 变绿；`OryxToolContractTest` 用含全部内置工具的 `ToolRegistry` 提供
      `allRegisteredTools`

**Checkpoint**: 统一注册与过滤可独立验证（MVP）

## Phase 4: User Story 2 - 内置工具能干活、越界会被拦 (Priority: P1)

**Goal**: 文件（读/写/列目录）、命令、HTTP（GET/POST）六工具可用；执行首行过 Sandbox
接口调用，越界被拦且真实 IO 不发生。

**Independent Test**: 本地临时目录/回环命令/假 webhook（JDK HttpServer）验证正常跑通；
`TestSandbox` 桩验证越界抛 `RuntimeException`。

### Tests for User Story 2（先写、先红）

- [x] T012 [P] [US2] 在 `esentos-tool/src/test/java/com/esentos/tool/TestSandbox.java`
      创建测试桩：持有测试白名单（路径/命令首 token/域名），命中放行、越界抛
      `RuntimeException`（24 节换成 `SandboxViolationException` 后语义不变）
- [x] T013 [US2] 在 `esentos-tool/src/test/java/com/esentos/tool/builtin/FileToolsTest.java`
      先写：临时目录下 `read_file`/`write_file`/`list_dir` 正常跑通并断言内容/清单；
      白名单外路径抛 `RuntimeException`（对应课件"越界会被拦"模板）
- [x] T014 [US2] 在 `esentos-tool/src/test/java/com/esentos/tool/builtin/ShellToolsTest.java`
      先写：`shell` 正常执行（回环命令）返回输出；白名单外命令首 token 抛
      `RuntimeException`
- [x] T015 [US2] 在 `esentos-tool/src/test/java/com/esentos/tool/builtin/HttpToolsTest.java`
      先写：`http_get` 命中假 webhook 取回响应体；白名单外域名抛 `RuntimeException`
      （对应课件 `http_get` 两用例模板）；`http_post` 正常携带 body

### Implementation for User Story 2

- [x] T016 [US2] 在 `esentos-tool/src/main/java/com/esentos/tool/builtin/FileTools.java`
      实现 `OryxTool`：read_file/write_file/list_dir（JDK `Files`），execute 首行
      `sandbox.enforce(new SandboxAction(FILE_ACCESS, path))`
- [x] T017 [US2] 在 `esentos-tool/src/main/java/com/esentos/tool/builtin/ShellTools.java`
      实现 `OryxTool`：shell（Windows `cmd /c`、Unix `/bin/sh -c`，`waitFor(Duration)`
      超时），execute 首行 `enforce(SHELL_EXEC, command)`，stderr 并入错误信息
- [x] T018 [US2] 在 `esentos-tool/src/main/java/com/esentos/tool/builtin/HttpTools.java`
      实现 `OryxTool`：http_get/http_post（`java.net.http.HttpClient` 同步、超时），
      execute 首行 `enforce(HTTP_REQUEST, url)`，5xx/IO 异常上抛
- [x] T019 [US2] 运行 `mvn -B -pl esentos-tool,esentos-core -am test`，确认 T013~T015
      变绿且前序回归不破

**Checkpoint**: 内置工具可独立演示与验证

## Phase 5: User Story 3 - 外部 MCP 工具接入、失联隔离 (Priority: P2)

**Goal**: 从 `.oryxos/mcp_servers.yaml` 读配置、连接 stdio server、把工具包装注册；
单个 server 失联只 WARN、其余照常注册、启动不炸。

**Independent Test**: mock `McpSyncClient`——好 server 工具被注册、坏 server
`listTools` 抛 `ConnectException` 不阻断；适配器转发参数原样、结果包装、失败可重试。

### Tests for User Story 3（先写、先红）

- [x] T020 [P] [US3] 在 `esentos-tool/src/test/java/com/esentos/tool/mcp/McpToolAdapterTest.java`
      先写：mock `McpSyncClient`；name/description/inputSchema 直映
      `McpSchema.Tool`；`execute` 调用 `callTool` 且参数原样、成功结果包
      `ToolResult.success`；`isError=true`/异常 → `ToolResult.failure("MCP 调用失败", true)`
- [x] T021 [P] [US3] 在 `esentos-tool/src/test/java/com/esentos/tool/mcp/McpClientServiceTest.java`
      先写：mock 客户端工厂——好 server `listTools` 返回工具被注册；坏 server 抛
      `ConnectException` 时 `connectAll()` 不抛异常、好 server 工具照常注册、坏 server
      工具不出现（对应课件"某个MCP_server失联_不能拖垮启动和其他工具"）

### Implementation for User Story 3

- [x] T022 [US3] 在 `esentos-tool/src/main/java/com/esentos/tool/mcp/McpServerConfig.java`
      创建 record（name/transport/command/env）+ snakeyaml 解析 `.oryxos/mcp_servers.yaml`
- [x] T023 [US3] 在 `esentos-tool/src/main/java/com/esentos/tool/mcp/McpToolAdapter.java`
      实现 `OryxTool`：`getInputSchema` 把 `McpSchema.JsonSchema`（type/properties/required/
      additionalProperties/defs/definitions）映射 `Map<String,Object>`（null 剔除）；
      execute 经 `McpSyncClient.callTool` 原样转发，`TextContent` 拼接为内容
- [x] T024 [US3] 在 `esentos-tool/src/main/java/com/esentos/tool/mcp/McpClientService.java`
      实现：构造 `(ToolRegistry, Path configPath, Function<McpServerConfig, McpSyncClient>
      clientFactory)`；默认工厂 `McpClient.sync(new StdioClientTransport(
      ServerParameters.builder(command).env(env).build())).requestTimeout(...).build()`；
      `connectAll()` 遍历配置逐个连接注册，异常只 `log.warn` 继续；transport 非 stdio
      WARN 跳过
- [x] T025 [US3] 运行 `mvn -B -pl esentos-tool,esentos-core -am test`，确认 T020/T021
      变绿且前序回归不破

**Checkpoint**: MCP 方式二可独立验证（真实 server 连通留人工项）

## Phase 6: User Story 4 - NotifyTools 工具化收尾 (Priority: P2)

**Goal**: `notify` 返回统一 `ToolResult` 并实现 `OryxTool`（name=`notify`，schema 含
content/channel），完成 19 节延后的工具化注册。

**Independent Test**: `OryxToolContractTest` 注册表纳入 notify 后三件套通过；notify
解析/发送行为不回归（19 节 Webhook/Email 适配器测试仍绿）。

### Implementation for User Story 4

- [x] T026 [US4] 改造 `esentos-tool/src/main/java/com/esentos/tool/builtin/NotifyTools.java`：
      `notify` 返回 `ToolResult.success("已推送")`（替换 19 节 `String` 占位与注释）；
      `NotifyTools implements OryxTool`（name=`notify`，description 与 schema 声明
      content/channel，execute 委托 notify）；webhook 白名单调用位注释保持（24 节接线）
- [x] T027 [US4] 把 notify 纳入 `OryxToolContractTest` 的 `allRegisteredTools` 注册集合，
      并运行 `mvn -B -pl esentos-tool,esentos-core -am test` 确认契约测试含 notify 全绿、
      19 节适配器测试无回归

**Checkpoint**: 通知能力工具化形态交付；`NotifyToolsTest`（003-notify T012）继续延后至
24 节（需 Sandbox 接线做 InOrder 断言）

## Phase 7: Polish & Cross-Cutting Concerns

- [x] T028 [P] 扫描 `esentos-tool`/`esentos-core` 本节改动：无明文 key/webhook 地址/凭证，
      无未脱敏日志；`.oryxos/mcp_servers.yaml` 仅 `${ENV}` 占位
- [x] T029 [P] H4 全局不变量自查：① 涉外 IO 首行过 `Sandbox.enforce`（三个内置工具已接线；
      `NotifyTools` 留 24 节调用位注释）② 工具执行成败语义可落入既有 `tool_invocations`
      （本节不新增审计）③ grep 无明文 key ④ `session_id` 未在本节拼接 ⑤ 无 Reactor/
      `CompletableFuture`/自建线程池（MCP SDK reactor 仅传递依赖、代码零响应式）⑥ 无
      Spring AI 自动工具执行路径
- [x] T030 运行 `mvn -B clean verify`，确保 Spotless、Checkstyle、P3C、SpotBugs、
      Find Security Bugs 与全部测试通过；修复本节及前序回归
- [x] T031 按 `specs/004-tool-system/quickstart.md` 核对人工项清单：真实 MCP server 连通、
      Java 插件工具注册、24 节白名单接线、审计目检；延后记录 27/28 串联的全量验证

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1**: 可立即开始；T001 定稿依赖后 T002 才能加；T003/T004 独立可并行。
- **Phase 2**: 依赖 Phase 1；阻塞全部用户故事。
- **Phase 3 (US1)**: 依赖 T005~T008（地基）；T009/T010 harness 先行。
- **Phase 4 (US2)**: 依赖 T007（Sandbox 接口）；T012 桩先行，T013~T015 harness 先于
  T016~T018 实现。
- **Phase 5 (US3)**: 依赖 T003 包目录与 T002 依赖；T020/T021 harness 先于 T023/T024。
- **Phase 6 (US4)**: 依赖 T005/T006（OryxTool/ToolResult）与 T003 目录；可与 US2/US3
  并行。
- **Phase 7**: 依赖全部用户故事完成。

### 课件交付物对齐

| 课件交付物 | 任务 | 状态 |
|------------|------|------|
| 代码：`OryxTool`（含 getInputSchema） | T005 | 齐（入 esentos-core） |
| 代码：`ToolResult` | T006 | 齐 |
| 代码：`ToolRegistry` | T008 | 齐 |
| 代码：`FileTools`（3 个） | T016 | 齐 |
| 代码：`ShellTools` | T017 | 齐 |
| 代码：`HttpTools`（2 个） | T018 | 齐 |
| 代码：`McpClientService` | T024 | 齐 |
| 代码：`McpToolAdapter` | T023 | 齐 |
| 代码：`NotifyTools` 完成注册（19 节） | T026/T027 | 齐（返回 ToolResult + 实现 OryxTool） |
| 测试：`OryxToolContractTest` | T010 | 齐（harness 先行） |
| 测试：`ToolRegistryTest` | T009 | 齐（harness 先行） |
| 测试：`FileToolsTest`/`ShellToolsTest`/`HttpToolsTest` | T013/T014/T015 | 齐（harness 先行） |
| 测试：`McpClientServiceTest`/`McpToolAdapterTest` | T021/T020 | 齐（harness 先行） |
| 配置：`.oryxos/mcp_servers.yaml`（name/transport/command/env） | T004 | 齐 |
| 配置：Profile `tools` 字段过滤 | T008/T009 | 齐（字段 16 节已建，本节实现过滤） |
| 说明：白名单校验接口调用形式接入 | T007/T016~T018 | 齐（Sandbox 接口 20 节，实现 24 节） |

**多出来（均经 plan 记录与确认，非新增交付物清单外概念）**：
- Sandbox 接口三件套（`Sandbox`/`SandboxAction`/`ActionType`）：课件 20 节"接口调用形式"
  的必需形态；24 节仍交付 `WhitelistSandbox`/`SandboxViolationException`/三块配置/接线回归。
- `TestSandbox` 测试桩（test scope）：让"越界会被拦"用例在本节可跑，24 节换真实实现。
- `McpServerConfig` 与 pom 新增 `mcp:0.10.0`/`snakeyaml`/`mockito-core`（本地缓存，离线
  可用）。
- 触碰前序文件：`NotifyTools.java`（19 节，课件明确本节完成注册接线）。

**缺什么（延后，均不在本节绿线）**：
- `NotifyToolsTest`（003-notify T012）：需 24 节 Sandbox 接线（enforce 先于 send 的
  InOrder 断言），继续延后。
- `MemoryTools`（save_memory/recall_memory）：课件 §6.2 归 Memory 模块，22 节交付。
- `oryxos tool list` 运行时接线：18 节交付命令骨架，运行时装接随 27/28 串联闭合。
- 注册表 ↔ `ToolExecutor` 桥接：27/28 串联课统一（plan 决策 3）。

### Parallel Opportunities

- T003、T004 与 T001 独立可并行（T002 依赖 T001 结论）。
- T005/T006/T007 相互独立可并行。
- Phase 2 完成后，US1（T009/T010/T011）、US2（T012~T018）、US3（T020~T024）、US4
  （T026/T027）可按依赖并行。
- T013/T014/T015（US2 harness）可并行；T020/T021（US3 harness）可并行。
- T028/T029 可并行。

## Implementation Strategy（MVP 优先）

Phase 1 + Phase 2 + US1 即最小可用切片：统一抽象、注册表、契约与过滤测试全绿。随后 US2
（内置工具）与 US3（MCP）/US4（notify 收尾）增量闭合；Phase 7 全量门禁与 H4 自查收尾。

## Format Validation

全部任务使用 checkbox、顺序 Task ID、适用的 `[P]`/`[USn]` 标签和明确文件路径；harness
（测试）任务先于对应实现任务；延后项显式标注不属于本节绿线。

