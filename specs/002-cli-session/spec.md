# Feature Specification: ESentOS CLI 与持久化会话

**Feature Branch**: `002-lesson18-cli-session`

**Created**: 2026-08-15

**Status**: Draft

**Input**: 第 18 节需求：CLI 模块，为本地管理、调试和交互提供统一入口，并让不同入口复用同一套持久化会话。

## User Scenarios & Testing

### User Story 1 - 通过终端与 Agent 对话 (Priority: P1)

企业开发者或运维人员可以选择 Profile 启动终端对话，连续输入多轮消息，并使用 `/quit`
明确结束交互。CLI 只负责输入、转发和输出，不复制 Agent 推理逻辑。

**Why this priority**: 这是验证 Provider、ReAct 和 Profile 能否组成可用 Agent 的最短人工入口。

**Independent Test**: 使用默认或指定 Profile 启动交互，完成两轮对话并正常退出；同一渠道、用户和
Profile 重入时继续使用同一会话。

**Acceptance Scenarios**:

1. **Given** 默认 Profile 可用，**When** 用户启动 `chat` 并输入消息，**Then** 消息交给统一 Agent
   处理入口，响应打印到终端。
2. **Given** 用户指定一个已登记 Profile，**When** 启动 `chat`，**Then** 对话使用该 Profile。
3. **Given** 用户处于交互循环，**When** 输入 `/quit`，**Then** CLI 不调用 Agent 并正常结束。
4. **Given** 相同渠道、用户和 Profile 已有会话，**When** 再次进入对话，**Then** 复用原会话及历史。

---

### User Story 2 - 管理和检查本地运行环境 (Priority: P2)

开发者或运维人员可以通过统一命令树初始化工作目录、查看状态，以及管理 Profile、Provider、
Tool 和 Session。只读文件即可完成的命令应快速执行，不要求启动完整运行时。

**Why this priority**: 本地诊断和配置管理决定 CLI 是否能用于日常开发，而不仅是演示入口。

**Independent Test**: 在未配置模型凭证且不启动 Spring 容器的情况下执行 `init` 和
`profile list`；其余命令均能通过 `--help` 被发现。

**Acceptance Scenarios**:

1. **Given** 空工作目录，**When** 执行 `init`，**Then** 生成最小 ESentOS 本地目录结构且不写入凭证。
2. **Given** Profile 文件已存在，**When** 执行 `profile list/show`，**Then** 用户能查看可用 Profile。
3. **Given** 用户查看顶层或分组帮助，**When** 使用 `--help`，**Then** 固定的 12 个命令均可发现。
4. **Given** 命令只需本地文件数据，**When** 执行命令，**Then** 不启动完整 Spring 上下文。

---

### User Story 3 - 启动长期运行入口 (Priority: P3)

运维人员可以从同一 CLI 启动 Web Service 或 gateway 守护进程。重命令启动完整应用上下文，
并显式发现跨模块的持久化组件。

**Why this priority**: 统一入口减少部署脚本分叉，并保证人工入口和服务入口使用同一运行时。

**Independent Test**: 启动重命令后能发现至少一个 Session Repository，并能读取轻命令创建或查看的
同一份本地会话数据。

**Acceptance Scenarios**:

1. **Given** 本地配置有效，**When** 执行 `serve`，**Then** 启动 Web Service 运行模式。
2. **Given** 本地配置有效，**When** 执行 `gateway`，**Then** 启动多渠道守护运行模式。
3. **Given** Session Repository 位于独立模块，**When** 重命令启动，**Then** Repository 和实体扫描
   范围被显式配置且发现数量大于零。

### Edge Cases

- Profile 不存在或配置无效时，命令必须给出明确错误并返回非零退出码。
- stdin 到达 EOF 时，交互命令应正常退出，不进入空转循环。
- 同名用户来自不同 channel，或相同用户选择不同 Profile 时，必须创建不同 Session。
- 会话 JSON 损坏或存储不可用时，不得静默创建一个同 ID 的空会话覆盖历史。
- 轻命令不得因模型端点、数据库或 Spring Bean 缺失而失败。
- 重命令启动时若 Repository 扫描结果为零，应启动失败并给出可诊断信息。

## Requirements

### Functional Requirements

- **FR-001**: 系统 MUST 提供 `chat`、`serve`、`gateway`、`status`、`profile list`、
  `profile create`、`profile show`、`profile delete`、`provider list`、`tool list`、
  `session list`、`init` 共 12 个命令。
- **FR-002**: 所有命令 MUST 通过统一顶层命令和标准帮助、版本及退出码约定暴露。
- **FR-003**: `chat` MUST 支持默认 Profile、显式 Profile、多轮输入和 `/quit` 退出。
- **FR-004**: `chat` MUST 把每条非退出输入交给既有 Agent 处理入口，不实现模型调用、ReAct 或 Tool
  调度逻辑。
- **FR-005**: 系统 MUST 以 channel、user、profile 三元组唯一定位 Session。
- **FR-006**: Session ID MUST 仅由 SessionManager 生成；其他入口只能传递三元组。
- **FR-007**: SessionManager MUST 提供 get-or-create、按 ID 获取和保存能力。
- **FR-008**: Session MUST 持久化 Profile、channel、user、消息历史、状态以及创建、最后活跃和归档时间。
- **FR-009**: 会话历史 MUST 能在进程重启后完整恢复，顺序和角色不得改变。
- **FR-010**: `init` 和 `profile list` 等轻命令 MUST 不启动完整 Spring 应用上下文。
- **FR-011**: `chat`、`serve` 和 `gateway` 等重命令 MUST 启动完整运行时。
- **FR-012**: 重命令 MUST 显式配置跨模块 Repository 和实体扫描范围。
- **FR-013**: SQLite `sessions` 表 MUST 由手工脚本创建，禁止依赖自动结构更新。
- **FR-014**: 命令不得将凭证、完整敏感消息或未脱敏上下文写入普通日志。
- **FR-015**: CLI MUST 保留既有企业身份与审计入口，不得将缺失身份降级为共享系统身份。

### Key Entities

- **Session**: 一次 channel、user 与 Profile 组合的对话上下文，包含消息历史和生命周期时间。
- **SessionIdentity**: channel、user、profile 三元组，由 SessionManager 规范化并生成稳定 ID。
- **CliInvocation**: 一次命令执行，包含命令路径、参数、退出状态和可脱敏诊断信息。

## Success Criteria

### Measurable Outcomes

- **SC-001**: 相同三元组连续 100 次 get-or-create 均返回同一 Session ID。
- **SC-002**: 三元组任一维度变化时，测试中的 Session ID 冲突数为 0。
- **SC-003**: 写入多轮历史并模拟进程重启后，100% 恢复消息数量、角色和顺序。
- **SC-004**: 12 个命令均能通过帮助树发现，帮助调用成功率为 100%。
- **SC-005**: `init` 和 `profile list` 在模型不可用且未启动完整运行时的环境中成功执行。
- **SC-006**: 所有自动化测试及项目级质量门禁通过，前序 Provider 和 ReAct 测试无回归。

## Assumptions

- 采用 ESentOS 的模块和包命名；课件中的 `oryxos` 命令示例对应为 `esentos`。
- 第 18 节 Session 存储采用 SQLite + JPA 语义，生产 PostgreSQL 适配不在本节范围。
- 现有 Profile、Provider、ReAct、AgentService 和审计能力来自第 16、17 节。
- `serve` 的 Web 端点细节在第 26 节实现，本节只建立命令入口和启动边界。
- `gateway` 的具体渠道适配由后续课程补齐，本节只定义启动模式。
- 本节不实现 Session 查询 API、会话搜索、导出、归档策略和分页。
