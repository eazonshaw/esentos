# CLI Contract

## Top-Level

```text
esentos [--help] [--version] <command>
```

所有命令遵循：成功返回 `0`；用户输入或配置错误返回非零值；错误写 stderr；正常输出写 stdout；
帮助不得启动完整 Spring 上下文。

## Command Surface

| Command | Mode | Contract |
|---------|------|----------|
| `init` | light | 创建最小 `.esentos/` 目录和示例配置，不写凭证 |
| `status` | light/runtime-aware | 输出可用组件摘要，不泄露敏感配置 |
| `profile list` | light | 列出本地 Profile |
| `profile create` | light | 创建 Profile 文件，拒绝覆盖 |
| `profile show` | light | 输出指定 Profile 的脱敏内容 |
| `profile delete` | light | 删除指定 Profile，需明确目标 |
| `provider list` | runtime-aware | 列出已登记 Provider，不显示 key |
| `tool list` | runtime-aware | 列出当前 Profile 可用 Tool |
| `session list` | runtime-aware | 列出 Session 摘要，不输出完整消息 |
| `chat [--profile NAME]` | heavy | 默认 Profile 为 `default`，逐行交互，`/quit` 退出 |
| `serve` | heavy | 启动 Web Service 模式 |
| `gateway` | heavy | 启动多渠道守护模式 |

## SessionManager Port

```java
Session getOrCreate(String channel, String userId, String profileName);
Optional<Session> get(String sessionId);
void save(Session session);
```

- 调用方不得接受或生成拼接后的 Session ID。
- 空 channel、userId 或 profileName 必须失败关闭。
- get-or-create 对相同三元组幂等。

## CliChannel Port

```text
input: profileName + authenticated current user + stdin
output: assistant replies on stdout
exit: /quit or EOF
delegation: AgentService processes every non-exit line
```
