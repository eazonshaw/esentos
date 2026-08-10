# ESentOS 数据模型

## 设计原则

- 配置、Skill 和 Connector 元数据可版本化，但运行时状态、审批和审计必须进入事务存储。
- 所有需要权限判断的实体带 `organization_scope` 或可解析的资源范围。
- 审计事件不可更新；敏感正文、附件和模型上下文只保存经过策略允许的摘要或引用。
- 时间统一保存 UTC，并保留源系统时区用于展示和调度。

## Entities

### EnterprisePrincipal

| 字段 | 说明 |
|------|------|
| `principal_id` | 企业统一用户或服务主体 ID |
| `source_type` / `source_subject` | 身份源类型及原始 subject |
| `display_name` / `email` | 展示信息 |
| `organization_ids` | 组织和部门范围 |
| `role_ids` / `group_ids` | 角色与用户组 |
| `status` | `active`、`suspended`、`terminated` |
| `resolved_at` / `expires_at` | 解析时间和授权有效期 |

### AgentDefinition

| 字段 | 说明 |
|------|------|
| `agent_id` | 稳定 ID |
| `name` / `description` | 管理名称和说明 |
| `owner_principal_id` | 业务所有者 |
| `organization_scope` | 可见和可调用组织范围 |
| `status` | `draft`、`published`、`disabled`、`retired` |
| `current_skill_version` / `current_profile_version` | 当前发布版本 |
| `created_at` / `updated_at` | 时间戳 |

### SkillVersion

保存 Agent 做什么的业务定义，包括目标、触发条件、禁止事项、输出格式、引用知识源和必需能力。
正文必须经过敏感信息和提示词注入扫描，发布后不可原地修改。

### ProfileVersion

保存 Agent 怎么运行：模型端点、Tool 集合、知识源、入口渠道、记忆范围、最大轮次、超时、
数据级别、审批策略和调度。一个发布版本引用一组不可变的 Skill、Tool 和 Connector 版本。

### MessageEnvelope

```text
message_id: 源渠道唯一 ID
channel_type: im | mail | api | cli | scheduler
thread_id: 渠道线程或会话 ID
source_principal_id: 解析后的主体
raw_sender: 原始发送者标识
content_ref: 正文或脱敏内容引用
attachment_refs: 已通过安全检查的附件引用
received_at: UTC 时间
trace_id: 链路 ID
dedup_key: 去重键
```

### Session

```text
session_id: 主键
agent_id / agent_version: 固定执行版本
principal_id: 用户或 scheduler 主体
channel_type / channel_thread_id: 渠道上下文
organization_scope: 数据隔离范围
status: active | awaiting_approval | archived | blocked
messages_ref: 会话消息存储引用
last_policy_epoch: 最近一次授权版本
created_at / last_active_at / archived_at
```

### KnowledgeSource 与 Citation

`KnowledgeSource` 描述内部知识库、文档管理、Wiki 或业务数据库的连接能力、权限传递方式、数据
分类和同步状态。`Citation` 记录 `source_id`、文档 ID、版本、章节、访问时间和内容摘要哈希；
回答只能引用当前主体有权读取的 Citation。

### ToolDefinition

| 字段 | 说明 |
|------|------|
| `tool_id` / `version` | 稳定能力 ID 与不可变版本 |
| `owner` | 业务和技术负责人 |
| `risk_level` | `read`、`notify`、`write`、`privileged` |
| `data_classification` | 输入输出最高数据级别 |
| `required_permissions` | 所需权限声明 |
| `idempotency_mode` / `timeout_ms` | 幂等和超时能力 |
| `approval_policy_id` | 关联审批策略 |
| `connector_ref` | 实现适配器或 MCP 服务 |
| `status` | `registered`、`approved`、`disabled`、`revoked` |

### ToolInvocation

状态流转：

```text
proposed -> policy_denied
proposed -> awaiting_confirmation -> expired
proposed -> awaiting_approval -> rejected
awaiting_confirmation -> executing
awaiting_approval -> executing
executing -> succeeded | failed | cancelled | compensation_required
```

每次状态转移写入审计事件；`idempotency_key`、源系统请求 ID 和结果检查点用于防止重复副作用。

### ApprovalRequest

包含发起主体、目标资源、脱敏后的参数预览、风险说明、审批人/审批组、有效期、决策、理由和关联
ToolInvocation。审批决策不可被原请求主体修改。

### ModelEndpoint

登记内网地址、协议能力、模型版本、数据级别、路由优先级、健康状态、证书引用和维护窗口。地址
必须通过 EgressPolicy 校验，禁止在 Skill、消息或 Tool 参数中动态指定任意模型地址。

### AuditEvent

不可变事件，最少包含 `event_id`、`trace_id`、`parent_event_id`、`principal_id`、`organization_scope`、
`action`、`resource_type`、`resource_id`、`policy_decision`、`result`、`redacted_payload_ref`、
`occurred_at`、`integrity_hash` 和 `retention_class`。

## Relationships

```text
EnterprisePrincipal 1 --- N Session
AgentDefinition 1 --- N SkillVersion
AgentDefinition 1 --- N ProfileVersion
ProfileVersion N --- N ToolDefinition
ProfileVersion N --- N KnowledgeSource
Session 1 --- N MessageEnvelope
Session 1 --- N ToolInvocation
ToolInvocation 0..1 --- 1 ApprovalRequest
Session 1 --- N AuditEvent
ToolInvocation 1 --- N AuditEvent
```

## Data lifecycle

1. 入口消息先完成身份解析、去重、附件检查和数据分级，再创建或恢复 Session。
2. Prompt 只包含当前用户有权访问且符合 Agent 数据级别的消息、记忆和 Citation。
3. Tool 执行前保存策略判定和预览；执行后保存结果摘要、状态和源系统确认号。
4. 审计按保留策略归档或删除，删除操作本身产生审计事件；原始敏感内容由企业存储策略管理。
