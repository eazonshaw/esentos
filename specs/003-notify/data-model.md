# Data Model: ESentOS 出站通知模块

## NotifyTarget（出站通知目标）

归属 `esentos-tool`，出站契约的参数值对象。

| Field | Type | Rules |
|-------|------|-------|
| channelType | String | 必填；渠道类型标识，如 `webhook` |
| config | Map<String, String> | 渠道特定配置；webhook 需含 `url`；由实现自行解释，契约不绑定字段 |

目标值对象不携带任何渠道专有概念；新增渠道实现时此形状不变。

## NotifyChannelConfig（Profile 通知渠道配置项）

Profile YAML `notify_channels` 列表项，由 `ProfileLoader` 解析进既有 `Profile.notifyChannels`
（`List<Map<String, Object>>`，第 16 节已建全字段）。

| Field | Type | Rules |
|-------|------|-------|
| type | String | 必填；对应 `NotifyTarget.channelType` |
| url | String | webhook 渠道必填；支持 `${ENV}` 占位解析；不落明文凭证 |

校验失败/占位缺失的 Profile 记错误日志，不阻断其他 Profile（沿用既有 loadSafely 语义）。

## EmailChannelConfig（邮箱渠道配置项，用户点名新增）

Profile YAML `notify_channels` 中 `type: email` 的配置项。

| Field | Type | Rules |
|-------|------|-------|
| type | String | 必填；固定 `email` |
| host | String | 必填；SMTP 主机，作为可信任中继 |
| port | String/Number | 必填；SMTP 端口 |
| username | String | 可选；SMTP 认证用户名，支持 `${ENV}` |
| password | String | 可选；SMTP 凭证，**只允许** `${ENV}` 占位，禁止明文 |
| from | String | 必填；发件人地址 |
| to | String/List | 必填；收件人地址，只来自配置，模型输入不可改 |
| subject | String | 可选；主题，缺省固定默认主题 |

凭证缺失/占位未解析时加载或调用必须报错；不落普通日志。

## 出站推送调用审计

不新增表。推送调用经既有 `ToolExecutor` 审计路径写入 `tool_invocations`：

| Column | Rules |
|--------|-------|
| success | 成功 `true`；发送异常/5xx `false` |
| error_message | 失败时记录明确原因 |
| tool name | `notify` 调用名 |

## Lifecycle

```text
配置校验（Profile 加载）→ 目标解析（ProfileContext + channel 参数）→ 白名单调用位（24 节）
→ adapter.send → 审计留痕（成败均记）
```

- 未配置渠道 / 渠道不存在：解析阶段明确报错，不进入发送。
- 校验失败：发送前终止，顺序由第二批 harness 的 `InOrder` 断言钉死。
