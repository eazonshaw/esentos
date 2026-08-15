# Tasks: ESentOS 出站通知模块

**Input**: Design documents from `specs/003-notify/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/notify-contract.md

**Tests**: 按第 19 课验收 harness 测试先行；关键断言不得删减或放宽。第一批
`WebhookNotifyAdapterTest` 本节落地；第二批 `NotifyToolsTest` 依赖 20/24 节接线，显式延后
并对号（T012），不属于本节绿线。邮箱渠道（用户点名新增）的 `EmailNotifyAdapterTest` 本节
落地，使用本地假 SMTP。

## Phase 1: Setup

- [x] T001 核实锁定依赖与目标 API：`mvn -B -pl esentos-tool dependency:tree` 确认
      `spring-web` 的 RestClient 来自 `spring-boot-dependencies` BOM；确认测试假 webhook 方案
      （mockwebserver:4.12.0 经已配置镜像可解析，或按用户确认改用零依赖替代），把结论更新到
      `specs/003-notify/research.md`
- [x] T002 更新 `esentos-tool/pom.xml`：新增 `spring-web` 依赖（BOM 锁定版本，不写版本号）；
      若用户确认方案 A，追加 `mockwebserver`（test scope）；不新增 plan 外依赖
- [x] T003 [P] 建立包与测试目录：`esentos-tool/src/main/java/com/esentos/tool/notify/`、
      `esentos-tool/src/main/java/com/esentos/tool/builtin/`、
      `esentos-tool/src/test/java/com/esentos/tool/notify/`
- [x] T018 核实邮箱渠道依赖：`mvn -B -pl esentos-tool dependency:tree` 确认
      `spring-boot-starter-mail`（jakarta.mail/angus-mail）来自 BOM 且可经已配置镜像解析；
      定稿假 SMTP 方案（测试内自建最小 SMTP 服务为默认，GreenMail 为可选项），更新
      `specs/003-notify/research.md`
- [x] T019 更新 `esentos-tool/pom.xml`：追加 `spring-boot-starter-mail`（BOM 锁定版本）；
      若用户确认 GreenMail，追加 `greenmail`（test scope）；不新增 plan 外依赖

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: 出站契约与 Profile `notify_channels` 配置校验，是所有用户故事的地基

- [x] T004 在 `esentos-core/src/test/java/com/esentos/core/profile/ProfileLoaderTest.java`
      先增补 `notify_channels` 用例：webhook 项解析出 type+url、`${ENV}` 占位解析、缺 type 或
      webhook 缺 url 报错、坏 Profile 不阻断其他 Profile（触碰前序测试文件，评审中标注）
- [x] T005 在 `esentos-core/src/main/java/com/esentos/core/profile/ProfileLoader.java`
      补 `notify_channels` 校验与 `${ENV}` 占位解析（type 必填、webhook 必填 url），公共签名
      保持不变
- [x] T020 在 `esentos-core/src/test/java/com/esentos/core/profile/ProfileLoaderTest.java`
      先增补 `type: email` 渠道用例：host/from/to/可选 subject 解析、`${ENV}` 凭证占位解析、
      缺 host/from/to 报错、password 明文拒绝（触碰前序测试文件，评审中标注）
- [x] T021 在 `esentos-core/src/main/java/com/esentos/core/profile/ProfileLoader.java`
      补 `type: email` 渠道校验：host/from/to 必填、password 仅允许 `${ENV}` 占位，公共签名
      保持不变
- [x] T006 [P] 在 `esentos-tool/src/main/java/com/esentos/tool/notify/NotifyChannelAdapter.java`
      定义出站契约 `void send(NotifyTarget target, String content)`，无渠道专有词
- [x] T007 [P] 在 `esentos-tool/src/main/java/com/esentos/tool/notify/NotifyTarget.java`
      创建 record（`channelType` + `config: Map<String, String>`）

**Checkpoint**: 地基就绪，两个用户故事可分别开工

## Phase 3: User Story 1 - 主动推送消息到通用 webhook 渠道 (Priority: P1) 🎯 MVP

**Goal**: 用本地假 webhook 验证 webhook 推送基础能力：内容进入请求体、URL 来自配置、5xx 上抛。

**Independent Test**: 本地假 webhook 收到 POST 且 body 含 `content`；URL 与配置一致；5xx 时
异常上抛。

### Tests for User Story 1（先写、先红）

- [x] T008 [US1] 在 `esentos-tool/src/test/java/com/esentos/tool/notify/WebhookNotifyAdapterTest.java`
      先写第一批 harness：发送后假 webhook 收到 POST 且 body 带 `content`、URL 来自
      `NotifyTarget.config` 不硬编码、返回 5xx 时异常上抛；方法名用英文、课件中文测试语义进
      `@DisplayName`

### Implementation for User Story 1

- [x] T009 [US1] 在 `esentos-tool/src/main/java/com/esentos/tool/notify/WebhookNotifyAdapter.java`
      实现 RestClient POST JSON（`{"content": content}`）到配置 URL、5xx 上抛；构造注入
      RestClient 便于测试；运行时 Bean 装配随 20/24 节工具注册接线
- [x] T010 [US1] 运行 `mvn -B -pl esentos-tool,esentos-core -am test`，确认第一批 harness
      变绿且前序回归不破

**Checkpoint**: US1 可独立演示与验证

## Phase 4: User Story 2 - 对话中按 Agent 配置触发推送 (Priority: P2)

**Goal**: 实现 `notify(content, channel)` 内置能力：目标解析（缺省取第一个、未配置明确报错）、
发送前 Sandbox 调用位、委托 Adapter 发送。

**Independent Test**: 本批验收依赖 20/24 节接线（Sandbox 类型、工具注册），harness 第二批
延后，由 T012 在接线后对号。

### Implementation for User Story 2

- [x] T011 [US2] 在 `esentos-tool/src/main/java/com/esentos/tool/builtin/NotifyTools.java`
      实现 `notify(content, channel)`：从 `ProfileContext.current()` 解析 `notifyChannels`
      （缺省取第一个、未配置/未知渠道用带清晰消息的 `IllegalArgumentException` 明确报错）、
      调用 `adapter.send` 前留 Sandbox 调用位注释（`// H4-① 24 节接线 Sandbox.enforce(HTTP_REQUEST, url)`）、
      不引入 Sandbox 类型、不预占用 `@Tool`/`ToolHandler` 注册路径
- [ ] T012 [US2] 延后标注（不属于本节绿线）：在 20/24 节接线后创建
      `esentos-tool/src/test/java/com/esentos/tool/builtin/NotifyToolsTest.java`，mock Sandbox
      与 Adapter，用 `InOrder` 钉死 enforce 先于 send，并覆盖未配置报错与缺省取第一个渠道

**Checkpoint**: NotifyTools 代码形态交付，注册与第二批 harness 在 20/24 节闭合

## Phase 5: User Story 3 - 通过邮箱渠道主动推送 (Priority: P2)

**Goal**: 用本地假 SMTP 验证邮箱渠道：正文含 content、收件人/发件人来自配置、SMTP 永久失败
上抛。

**Independent Test**: 本地假 SMTP 收到一封邮件且正文带 `content`；收件人来自配置；SMTP 5xx
或连接失败时异常上抛。

### Tests for User Story 3（先写、先红）

- [x] T022 [US3] 在 `esentos-tool/src/test/java/com/esentos/tool/notify/EmailNotifyAdapterTest.java`
      先写邮箱 harness：假 SMTP 收到邮件且正文带 `content`、收件人/发件人来自
      `NotifyTarget.config`、SMTP 永久失败（5xx）或连接失败时异常上抛、凭证不入日志；方法名
      用英文、语义进 `@DisplayName`

### Implementation for User Story 3

- [x] T023 [US3] 在 `esentos-tool/src/main/java/com/esentos/tool/notify/EmailNotifyAdapter.java`
      实现 `NotifyChannelAdapter`：用 JavaMailSender 经配置 SMTP 发送纯文本邮件，`from`/`to`
      只来自配置、`subject` 缺省固定默认主题、凭证只来自 `${ENV}` 解析后的配置、SMTP
      5xx/连接失败映射为明确异常上抛；构造注入 JavaMailSender 便于测试；SMTP 主机白名单调用
      位注释（24 节 Sandbox 设计）

**Checkpoint**: 邮箱渠道可独立演示与验证（需 mail 依赖经批准下载）

## Phase 6: Polish & Cross-Cutting Concerns

- [x] T013 [P] 扫描 `esentos-tool` 与 `esentos-core` 本节改动，确认无明文 key、明文 webhook
      URL、明文 SMTP 凭证和未脱敏日志
- [x] T014 [P] 核对涉外外发路径：`notify`（webhook 与 email）发送前存在 Sandbox 调用位
      （H4-①，注释注明 24 节接线；SMTP 白名单语义由 Sandbox 节定）
- [x] T015 运行 `mvn -B -pl esentos-tool,esentos-core -am test` 并修复本节及前序回归
- [x] T016 运行 `mvn -B clean verify`，确保 Spotless、Checkstyle、P3C、SpotBugs、
      Find Security Bugs 与全部测试通过
- [x] T017 按 `specs/003-notify/quickstart.md` 人工验证：真实 webhook 与真实 SMTP 推送送达、
      接口中立性自查；第二批 harness 与 27/28 串联全量验证延后记录

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1**: 可立即开始；T001 定稿测试 webhook 方案（需用户确认）后 T002 才能加依赖。
- **Phase 2**: 依赖 Phase 1；阻塞全部用户故事。
- **Phase 3 (US1)**: 依赖 T006/T007（契约）与 T001（测试方案）；T008 先于 T009（harness
  先行）。
- **Phase 4 (US2)**: 依赖 T006/T007；T011 不依赖 US1 实现，可与 US1 并行；完整验收依赖
  20/24 节。
- **Phase 5 (US3, 邮箱)**: 依赖 T018/T019（mail 依赖）与 T006/T007（契约）；T022 先于 T023
  （harness 先行）；T023 不依赖 US1 实现，可与 US1/US2 并行。
- **Phase 6**: 依赖本节目标故事完成。

### 课件交付物对齐

| 课件交付物 | 任务 | 状态 |
|------------|------|------|
| 代码：NotifyChannelAdapter | T006 | 齐 |
| 代码：NotifyTarget | T007 | 齐 |
| 代码：WebhookNotifyAdapter | T009 | 齐 |
| 代码：NotifyTools（完整接线依赖 20/24 节） | T011 | 齐（注册接线显式延后） |
| 测试：WebhookNotifyAdapterTest（第一批） | T008 | 齐（本节绿线） |
| 测试：NotifyToolsTest（第二批依赖 20/24） | T012 | 齐（延后对号） |
| 配置：Profile notify_channels（type + url） | T004/T005 | 齐（字段 16 节已建全，本节补校验与占位解析） |
| 表：无 | — | N/A |
| 超出课件：邮箱渠道（用户点名新增）代码 | T023 | 新增（EmailNotifyAdapter） |
| 超出课件：邮箱渠道 harness | T022 | 新增（EmailNotifyAdapterTest） |
| 超出课件：email 渠道配置校验 | T020/T021 | 新增（host/from/to 必填、凭证仅占位） |

**多出来（均非新增对外概念，评审时标注）**：
- 触碰前序文件：`ProfileLoader.java` 与 `ProfileLoaderTest.java`（课件"各节字段各自补校验规则"
  背书，公共签名不变）。
- 测试假 webhook 方案依赖决策：mockwebserver 未在本地仓库，需用户确认新增 test 依赖或改用
  零依赖替代。
- 邮箱渠道依赖决策：`spring-boot-starter-mail` 本地未缓存，需用户批准一次性下载（BOM 管理）；
  假 SMTP 优先测试内自建最小服务（零新增依赖）。
- 报错类型：使用 `IllegalArgumentException`，不新增交付物清单外的公共异常类型。

### Parallel Opportunities

- T003、T006、T007 相互独立可并行。
- T004/T005（配置）与 T006/T007（契约）可并行。
- Phase 2 完成后，US1（T008/T009）、US2（T011）、US3（T022/T023）可并行（US3 依赖 mail
  依赖先就绪）。
- T020/T021（email 配置）与 T022/T023（email 适配器）可并行。
- T013/T014 可并行。

## Suggested MVP

Phase 1 + Phase 2 + US1 + US3：本地假 webhook 与本地假 SMTP 验证的 webhook/邮箱双渠道即为
本节可交付 MVP；US2 的 NotifyTools 代码形态随 20/24 节闭合验收。

## Format Validation

全部任务使用 checkbox、顺序 Task ID、适用的 `[P]`/`[USn]` 标签和明确文件路径；延后任务
T012 显式标注不属于本节绿线。
