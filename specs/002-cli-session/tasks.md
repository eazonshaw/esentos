# Tasks: ESentOS CLI 与持久化会话

**Input**: Design documents from `specs/002-cli-session/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/cli-contract.md

**Tests**: 按第 18 课 harness 测试先行；关键断言不得删减或放宽。

## Phase 1: Setup

- [ ] T001 核实 Picocli、Spring Data JPA、Jackson、SQLite JDBC 的锁定版本与目标 API，记录到 `specs/002-cli-session/research.md`
- [ ] T002 更新 `esentos-cli/pom.xml`、`esentos-channel-cli/pom.xml`、`esentos-storage/pom.xml` 的既有模块依赖，不新增规划外依赖
- [ ] T003 [P] 建立 CLI 命令包目录和测试目录：`esentos-cli/src/main/java/com/esentos/cli/command/` 与 `esentos-cli/src/test/java/com/esentos/cli/`
- [ ] T004 [P] 建立 Session 存储包和测试目录：`esentos-storage/src/main/java/com/esentos/storage/session/` 与 `esentos-storage/src/test/java/com/esentos/storage/session/`

## Phase 2: Foundational

- [ ] T005 在 `esentos-core/src/test/java/com/esentos/core/runtime/SessionManagerTest.java` 先写同一三元组幂等、任一维度变化隔离和非法身份失败测试
- [ ] T006 在 `esentos-core/src/main/java/com/esentos/core/runtime/SessionManager.java` 定义 get-or-create、按 ID 获取、保存契约，并集中实现 Session ID 生成规则
- [ ] T007 扩展 `esentos-core/src/main/java/com/esentos/core/runtime/Session.java`，加入 channel、user、status 和生命周期时间且保持既有 ReAct 调用兼容
- [ ] T008 在 `esentos-storage/src/test/java/com/esentos/storage/session/SessionRepositoryTest.java` 先写手工建表、保存读取、消息 JSON 往返及模拟重启恢复测试
- [ ] T009 在 `esentos-storage/src/main/resources/schema.sql` 手工新增 `sessions` 表、唯一约束与必要索引
- [ ] T010 [P] 在 `esentos-storage/src/main/java/com/esentos/storage/session/SessionEntity.java` 创建持久化实体
- [ ] T011 [P] 在 `esentos-storage/src/main/java/com/esentos/storage/session/SessionJpaRepository.java` 创建 JPA Repository
- [ ] T012 在 `esentos-storage/src/main/java/com/esentos/storage/session/JpaSessionRepository.java` 实现领域对象映射、JSON 序列化和 SessionManager 持久化能力
- [ ] T013 在 `esentos-storage/src/main/java/com/esentos/storage/StorageModule.java` 显式配置 Session 持久化 Bean，并保证 Repository/Entity 扫描可由重命令引用

## Phase 3: User Story 1 - 终端多轮对话 (P1)

**Goal**: 使用默认或指定 Profile 进行多轮对话，并稳定复用持久化 Session。

**Independent Test**: 输入两条消息后输入 `/quit`；验证 AgentService 被调用两次且会话 ID 不变。

- [ ] T014 [P] [US1] 在 `esentos-channel-cli/src/test/java/com/esentos/channel/cli/CliChannelTest.java` 先写多轮转发、Profile 选择、`/quit` 和 EOF 测试
- [ ] T015 [US1] 在 `esentos-channel-cli/src/main/java/com/esentos/channel/cli/CliChannel.java` 实现 stdin/stdout 交互循环并委托 AgentService 与 SessionManager
- [ ] T016 [US1] 在 `esentos-cli/src/test/java/com/esentos/cli/ChatCommandTest.java` 先写默认 Profile、显式 Profile 和退出码测试
- [ ] T017 [US1] 在 `esentos-cli/src/main/java/com/esentos/cli/command/ChatCommand.java` 实现 `chat` 重命令并接入 CliChannel
- [ ] T018 [US1] 在 `esentos-cli/src/main/java/com/esentos/cli/runtime/CliRuntimeApplication.java` 显式配置 Spring Bean、JPA Repository 与 Entity 扫描范围
- [ ] T019 [US1] 在 `esentos-cli/src/test/java/com/esentos/cli/CliRuntimeApplicationTest.java` 添加 Repository 发现数量大于零的启动冒烟测试并标记 `@Tag("integration")`

## Phase 4: User Story 2 - 本地管理命令 (P2)

**Goal**: 提供固定命令树，并让文件型轻命令不启动 Spring。

**Independent Test**: 在模型与数据库不可用时执行 `init`、`profile list` 和全命令 `--help`。

- [ ] T020 [P] [US2] 在 `esentos-cli/src/test/java/com/esentos/cli/CommandTreeTest.java` 先写 12 命令发现、标准帮助和版本测试
- [ ] T021 [P] [US2] 在 `esentos-cli/src/test/java/com/esentos/cli/LightCommandTest.java` 先写 `init`、`profile list` 不创建 Spring 上下文的测试
- [ ] T022 [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/EsentosCommand.java` 注册 12 个固定命令并提供可执行 main 入口
- [ ] T023 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/InitCommand.java` 实现最小 `.esentos/` 初始化且拒绝写入凭证
- [ ] T024 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/ProfileCommand.java` 实现 `list/create/show/delete` 文件型子命令
- [ ] T025 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/StatusCommand.java` 实现脱敏状态摘要
- [ ] T026 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/ProviderListCommand.java` 实现 Provider 列表命令且不显示凭证
- [ ] T027 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/ToolListCommand.java` 实现 Tool 列表命令
- [ ] T028 [P] [US2] 在 `esentos-cli/src/main/java/com/esentos/cli/command/SessionListCommand.java` 实现 Session 摘要列表且不输出完整消息

## Phase 5: User Story 3 - 长期运行入口 (P3)

**Goal**: 从统一 CLI 启动 Web Service 或 gateway 模式并复用同一运行时。

**Independent Test**: 两个命令都通过专用启动边界创建完整上下文，且可发现 Session Repository。

- [ ] T029 [P] [US3] 在 `esentos-cli/src/test/java/com/esentos/cli/HeavyCommandTest.java` 先写 `serve`、`gateway` 使用重启动器的测试
- [ ] T030 [P] [US3] 在 `esentos-cli/src/main/java/com/esentos/cli/command/ServeCommand.java` 建立第 26 节 Web Service 启动入口，不提前实现 REST 端点
- [ ] T031 [P] [US3] 在 `esentos-cli/src/main/java/com/esentos/cli/command/GatewayCommand.java` 建立渠道守护启动入口，不提前创建渠道适配器
- [ ] T032 [US3] 在 `esentos-boot/src/main/java/com/esentos/boot/` 接线 CLI 重命令所需的统一 Spring 启动配置

## Phase 6: Polish & Cross-Cutting

- [ ] T033 [P] 扫描 `esentos-*` Java 源码，确认 Session ID 只在 `SessionManager` 内生成
- [ ] T034 [P] 扫描 CLI 与 Session 日志，确认无明文 key、完整消息正文和敏感配置
- [ ] T035 运行 `mvn -B -pl esentos-core,esentos-storage,esentos-channel-cli,esentos-cli -am test` 并修复本节及前序回归
- [ ] T036 运行 `mvn -B clean verify`，确保 Spotless、Checkstyle、P3C、SpotBugs、Find Security Bugs 和全部测试通过
- [ ] T037 按 `specs/002-cli-session/quickstart.md` 执行人工验证，记录真实模型对话、轻重命令分流、Repository 发现和跨入口 Session 复用结果

## Dependencies & Execution Order

- Phase 1 完成后进入 Phase 2；Phase 2 是所有用户故事的阻塞基础。
- US1 依赖 SessionManager 和持久化；US2 在 Phase 2 后可与 US1 并行；US3 依赖 CLI 命令树和启动配置。
- 每个用户故事先写 harness 并观察失败，再实现对应功能。
- T035、T036、T037 在所有目标故事完成后执行。

## Parallel Opportunities

- T003/T004、T010/T011 可并行。
- Phase 2 完成后，US1 的 CliChannel 测试与 US2 的命令树测试可并行。
- US2 中不同命令类位于独立文件，可并行实现。
- US3 的 `serve` 与 `gateway` 命令可并行，最终在 T032 汇合。

## Suggested MVP

Phase 1 + Phase 2 + US1。该范围即可演示持久化多轮 CLI 对话，并验证第 18 课最关键的会话地基。

## Format Validation

全部任务均使用 checkbox、顺序 Task ID、适用的 `[P]`/`[USn]` 标签和明确文件路径。
