# Quickstart: 验证出站通知模块

## Prerequisites

- JDK 21
- Maven 3.9+（本地仓库 `D:\softs\maven\repository` 或企业内网仓库）
- 不需要公网和真实模型凭证即可执行本模块单测

## Validate Dependencies

```powershell
mvn -B -pl esentos-tool dependency:tree
```

预期：`spring-web`（RestClient）来自锁定 BOM；测试假 webhook 方案按用户确认结果落地
（mockwebserver 需先经镜像解析，或使用零依赖替代），不出现 plan 外依赖。

## Run Harness（第一批 + 邮箱批次）

```powershell
mvn -B -pl esentos-tool -am test
```

预期：`WebhookNotifyAdapterTest` 全绿——本地假 webhook 收到 POST 且 body 带 `content`、
URL 来自 `NotifyTarget.config`、返回 5xx 时异常上抛；`EmailNotifyAdapterTest` 全绿——本地
假 SMTP 收到邮件且正文带 `content`、收件人来自配置、SMTP 永久失败时异常上抛（mail 依赖需
已批准下载）。

## Full Gate

```powershell
mvn -B clean verify
```

预期：前序 Provider/ReAct/CLI 测试无回归，本节测试通过，Spotless、Checkstyle、P3C、SpotBugs
与 Find Security Bugs 无新增问题。

## Manual Checks

- 配置真实 webhook 后，调用 `notify` 能把消息送到群（假 webhook 验协议，真 webhook 验配置）。
- 配置真实 SMTP 后，调用 `notify` 能把邮件送到配置收件人（假 SMTP 验协议，真 SMTP 验配置）；
  确认收件人只能来自配置。
- 接口中立性自查：换成企业微信官方 SDK 实现，`send(NotifyTarget, String)` 签名无需修改。
- 渠道未配置报错、白名单先行、回归不破：由 harness 两批覆盖（第二批在 20/24 节接线后补跑，
  27/28 节串联全量验证）。
