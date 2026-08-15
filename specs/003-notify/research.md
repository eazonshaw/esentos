# Research: ESentOS 出站通知模块

## 1. 出站通知契约的形态

- **Decision**: 定义不携带渠道专有词的统一契约
  `NotifyChannelAdapter.send(NotifyTarget, String)`，`NotifyTarget = {channelType, config}`。
- **Rationale**: 与入站 ChannelAdapter 对称但语义相反（入站解决"什么触发 Agent 跑"，出站解决
  "跑完把结果送到哪"），分开建模；接口中立的校验办法是用最重的实现（如企业微信官方 SDK）反向
  套签名，应能干净套入。
- **Alternatives considered**: 让每个 Skill 手写 `http_post` 打 webhook（重复且不统一，违反
  "接口先行"）；找专用 MCP server（富文本等复杂场景保留该路径，不作为默认）。

## 2. 核心阶段渠道实现

- **Decision**: 只实现通用 HTTP webhook 一档，用 `RestClient` POST JSON
  `{"content": content}` 到配置 URL；返回 5xx 时异常上抛。
- **Rationale**: 企业微信、飞书、钉钉群机器人都提供 webhook 地址，一档覆盖大部分场景；
  各家签名算法、AccessToken 刷新属认证细节，留扩展阶段。
- **Alternatives considered**: 逐家专用 API（签名/Token 体系），核心阶段不做。

## 3. 测试假 webhook 方案（待用户确认）

本地仓库核验结果（`D:\softs\maven\repository`）：

- `com.squareup.okhttp3:okhttp:4.12.0`、`okio:3.6.0` 已缓存；
- `com.squareup.okhttp3:mockwebserver` **未缓存**（需从已配置的阿里云镜像下载一次）；
- `org.springframework:spring-test:6.1.14` 已缓存（`MockRestServiceServer` 可用）；
- JDK 21 自带 `com.sun.net.httpserver.HttpServer` 可起真实本地 HTTP 服务，零新增依赖。

- **Decision**: 用户批准下载依赖，采用方案 A：新增 test 依赖 `mockwebserver:4.12.0`
  （与课件一致），已通过阿里云镜像解析成功（okhttp 4.12.0 / okio 3.6.0 随依赖树就绪）。
- **Rationale**: 与课件 harness 同构；断言逻辑逐条保真：POST body 带 `content`、URL 来自
  `NotifyTarget.config` 不硬编码、5xx 上抛。

## 4. 渠道配置位置与占位解析

- **Decision**: webhook 地址配置在 Profile 的 `notify_channels`（type + url），支持 `${ENV}`
  占位解析，不落明文。
- **Rationale**: 地址是运行时配置，不是模型需要知道的信息；第 16 节已确立 Profile `${ENV}`
  解析约定，本节把该约定补到嵌套渠道配置（`ProfileLoader` 行为扩展，公共签名不变）。
- **Alternatives considered**: 在调用时解析占位（与既有 Profile 加载语义不一致，弃用）。

## 5. Sandbox 与审计

- **Decision**: `notify` 发送前预留 `Sandbox.enforce(HTTP_REQUEST, url)` 调用位（注释标注
  "24 节接线"），本节不引入 Sandbox 类型；推送成败复用既有 `tool_invocations` 审计路径。
- **Rationale**: 白名单不能被"往外推"绕过；具体校验机制是 23/24 节 Sandbox 交付物；
  H4 全局不变量要求涉外 IO 首行过 enforce（Sandbox 未就位时节留调用位注明）。

## 6. 错误语义

- **Decision**: 未配置 `notify_channels`、指定不存在的渠道 → 明确报错，不静默假装成功；
  优先使用带清晰消息的 `IllegalArgumentException`（避免新增交付物清单外的公共异常类型，
  如需专用异常类型在任务停等点确认）。
- **Rationale**: Agent 不应以为消息已发出而实际没有。

## 7. 邮箱渠道依赖核验（用户点名新增）

本地仓库（`D:\softs\maven\repository`）核验结果：

- `org.springframework.boot:spring-boot-starter-mail` **未缓存**；
- `org.eclipse.angus:angus-mail`（Jakarta Mail 实现）与 `jakarta.mail:jakarta.mail-api`
  **未缓存**；仅 `angus-activation` 2.0.2/2.0.3 有传递缓存；
- `com.icegreen:greenmail`（假 SMTP 测试库）**未缓存**；
- `spring-boot-dependencies` BOM 管理 `spring-boot-starter-mail` 及其 mail 栈版本。

- **Decision**: 用户批准下载依赖，新增 `spring-boot-starter-mail`（BOM 锁定），已解析成功：
  starter-mail 3.3.7 → `org.eclipse.angus:jakarta.mail:2.0.3` + `spring-context-support`
  6.1.16（JavaMailSender 可用）。假 SMTP 采用测试内自建最小 SMTP 服务（零新增依赖、真实
  SMTP 协议），GreenMail 不引入。
- **Rationale**: 不手写 SMTP 客户端；Jakarta Mail 是标准实现；收件人仅来自配置把注入风险
  收敛在可信 SMTP 中继内。

## 8. 邮箱渠道设计

- **Decision**: `EmailNotifyAdapter` 实现既有 `NotifyChannelAdapter.send(NotifyTarget, String)`
  契约，`channelType = "email"`；SMTP 主机、端口、发件人、收件人、可选主题全部来自配置；
  正文为纯文本 `content`；主题缺省用固定默认值；凭证仅 `${ENV}` 占位。
- **Rationale**: 不改接口与调用方（接口先行）；收件人不得来自模型输入（防 prompt 注入改变
  外发目标）；凭证不落明文（数据主权）。
- **Alternatives considered**: 修改 `send` 签名携带主题/收件人（违反第 19 节已定契约，弃用）；
  收件人由模型参数指定（注入风险，弃用）；富文本/附件邮件（超出本节范围，走扩展）。
- **Decision**: SMTP 主机白名单语义留第 23/24 节 Sandbox 设计（`ActionType` 是否扩展由
  Sandbox 节定），本节仅把 SMTP 主机收敛为配置项并在外发前留调用位注释。
- **Rationale**: H4 不变量要求涉外 IO 受控；SMTP 不属于现有 `HTTP_REQUEST` 语义，扩展与否
  由 Sandbox 课程决策，不在本节自造。
