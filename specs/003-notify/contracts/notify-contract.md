# Contract: 出站通知（Notify）

## 1. 出站通道契约

```text
interface NotifyChannelAdapter {
  void send(NotifyTarget target, String content);
}

record NotifyTarget(String channelType, Map<String, String> config)
```

### 契约要点

- `content` 必须完整进入发送请求体；不得截断、丢弃或改写。
- 发送目标只来自 `target.config()`，实现不得硬编码地址。
- 目标返回 5xx 或网络失败时必须抛出明确异常，不得静默吞掉。
- 接口签名不得出现任何渠道专有词（企业微信/飞书/钉钉等）。
- 新增渠道只新增实现类，不改接口与调用方。

## 2. notify 内置能力契约

```text
notify(content: String, channel: String = 默认渠道) -> 成功/失败结果
```

- `content`：必填，推送的消息内容。
- `channel`：可选；缺省取当前 Agent 配置的第一个渠道。
- 当前 Agent 未配置 `notify_channels`：明确报错，不产生外发请求。
- 指定不存在的渠道：明确报错。
- 发送前必须先执行出站白名单校验（调用位，24 节接线）；校验不通过不得发送。
- 调用成败均写入既有工具执行审计（`tool_invocations`）。

## 3. Profile 配置契约

```yaml
notify_channels:
  - type: webhook
    url: ${TEAM_WEBHOOK_URL}
  - type: email
    host: smtp.example.com
    port: 587
    username: ${SMTP_USERNAME}
    password: ${SMTP_PASSWORD}
    from: ops@example.com
    to: team@example.com
    subject: "ESentOS 通知（可选）"
```

- `type` 必填；webhook 渠道 `url` 必填。
- `url` 支持 `${ENV}` 占位解析；配置与日志中不得出现明文凭证。
- `type: email` 渠道：`host`、`from`、`to` 必填；`password` 只允许 `${ENV}` 占位；
  `subject` 可选、缺省固定默认主题。

## 4. 邮箱渠道行为契约

- 正文为纯文本，内容必须完整等于调用传入的 `content`。
- 收件人/发件人只来自配置；模型输入中的任何地址均不生效。
- SMTP 永久失败（5xx）、连接失败或超时：抛出明确异常，不得静默吞掉。
- SMTP 主机为配置的可信中继；其白名单语义由第 23/24 节 Sandbox 设计接线。
