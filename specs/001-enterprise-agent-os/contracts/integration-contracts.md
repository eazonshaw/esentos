# ESentOS 集成契约基线

本文档定义核心运行时与内部系统适配器之间的稳定边界。厂商实现可以变化，但不能改变这些语义。

## Common Rules

- 每次调用携带 `trace_id`、`principal`、`organization_scope`、`data_classification` 和 `deadline`。
- 适配器必须返回稳定的错误类别：`AUTH_REQUIRED`、`FORBIDDEN`、`NOT_FOUND`、`CONFLICT`、
  `RATE_LIMITED`、`TIMEOUT`、`UNAVAILABLE`、`VALIDATION_FAILED`。
- 适配器不得自行访问未登记的外部地址；所有网络目标先经过 EgressPolicy。
- 输入和输出必须声明数据分类，默认按较高等级处理；日志只记录脱敏摘要。
- 支持 `health()`、`capabilities()`、版本和所有者信息，便于启动自检和运维管理。

## ChannelAdapter

```text
receive(): MessageEnvelope
send(target, OutboundMessage, DeliveryContext): DeliveryReceipt
ack(message_id): void
capabilities(): ChannelCapabilities
```

IM 适配器必须支持用户、群组、线程、@提及、重试去重和消息撤回状态。Mail 适配器必须支持 IMAP/内网
邮件 API 的收件、SMTP/内网邮件 API 的发送、线程关联、Message-ID 去重、附件引用和自动回复循环
抑制。适配器只负责消息协议，不负责 Agent 推理。

## IdentityResolver

```text
resolve(RawIdentity, ChannelContext): PrincipalContext
checkFreshness(PrincipalContext): AuthorizationFreshness
```

`PrincipalContext` 至少包含主体 ID、组织、角色、组、数据范围、来源、解析时间和有效期。无法解析、
已过期或状态非 active 时必须失败关闭。

## ModelGateway

```text
complete(ModelRequest, PrincipalContext): ModelResponse
stream(ModelRequest, PrincipalContext): ModelStream       # optional in first release
health(endpoint_id): HealthStatus
```

模型端点由内网目录登记，调用方不能在请求中指定任意 URL。请求中明确数据级别、允许的脱敏策略和
最大 token；响应包含模型版本、用量、停止原因和安全标记。

## KnowledgeGateway

```text
search(KnowledgeQuery, PrincipalContext): List<KnowledgeHit>
fetch(KnowledgeRef, PrincipalContext): KnowledgeDocument
```

适配器必须在源系统权限范围内过滤结果，并返回文档 ID、版本、标题、章节、访问链接和内容哈希。核心
运行时不得接受只有共享服务账号权限、没有用户权限证明的结果。

## Tool/Connector

```text
describe(): ToolDefinition
preview(ToolInput, PrincipalContext): ActionPreview
execute(ToolInput, ExecutionContext): ToolResult
check(idempotency_key): ExecutionState
compensate(reference): CompensationResult       # required for reversible writes
```

Tool 的 `risk_level` 决定是否需要确认或审批。`preview` 必须展示目标、影响范围、关键参数和数据
分类；`execute` 只能在 Policy Gateway 返回 allow 且审批状态有效时运行。

## ApprovalProvider

```text
create(ApprovalRequest): ApprovalRequest
get(approval_id): ApprovalDecision
cancel(approval_id, reason): void
```

企业 OA 或 ITSM 审批系统可以通过该契约接入。审批结果必须绑定原始 ToolInvocation、参数摘要哈希、
主体和有效期，参数变化后原审批自动失效。

## EgressPolicy

```text
evaluate(NetworkTarget, PrincipalContext, Purpose): PolicyDecision
```

默认结果为 deny。allow 规则至少包含网络区、域名/IP、端口、协议、数据级别、用途、有效期和审批
引用。DNS 解析和重定向目标也必须重新评估，防止通过重定向或地址替换绕过策略。

## REST API Baseline

核心只暴露经过认证的内网 API；完整 OpenAPI 以实现为准，首版资源包括：

```text
POST   /api/v1/sessions
POST   /api/v1/sessions/{id}/messages
GET    /api/v1/sessions/{id}
POST   /api/v1/agents/{name}/invoke
GET    /api/v1/agents
GET    /api/v1/tools
GET    /api/v1/approvals/{id}
POST   /api/v1/approvals/{id}/decision
GET    /api/v1/audit/events?trace_id=...
GET    /api/v1/health
GET    /api/v1/info
```

所有写入 API 要求幂等键；响应返回 `trace_id`。错误响应统一包含 `code`、`message`、`retryable`、
`trace_id`，不得返回密钥、内部堆栈或未授权资源是否存在的额外信息。
