# Implementation Plan: ESentOS 出站通知模块（Notify）

**Branch**: `codex/Notify` | **Date**: 2026-08-15 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/003-notify/spec.md`

## Summary

为 ESentOS 补齐入站 Channel 的对称出口：定义不携带渠道专有概念的统一出站通知契约
（目标 = 渠道类型 + 渠道配置），核心阶段实现通用 HTTP webhook 一档，并把通知目标地址
收敛到 Profile 的 `notify_channels` 配置。`notify` 内置能力从当前 Agent 配置解析目标
（未指定取第一个、未配置明确报错），发送前预留出站白名单校验调用位（第 24 节 Sandbox
接线），发送成败复用既有工具执行审计。用户点名新增邮箱渠道：同一出站契约下追加
`EmailNotifyAdapter`，纯文本正文经 SMTP 发送，收件人只来自配置。完整工具注册接线依赖
第 20/24 节，验收测试分两批，邮箱渠道测试以本地假 SMTP 完成。

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: Spring Boot 3.3.7（`spring-boot-dependencies` BOM 锁定）；
`spring-web` 的 `RestClient`（RestClient 自 Spring Framework 6.1 起可用，BOM 内已有）；
测试用假 webhook 方案待用户确认：`com.squareup.okhttp3:mockwebserver:4.12.0`
（本地仓库未缓存，需从已配置的阿里云镜像下载；okhttp/okio 4.12.0 已在本地仓库）
或零新增依赖替代（JDK `com.sun.net.httpserver` 本地假 webhook / `spring-test`
`MockRestServiceServer`）。邮箱渠道需新增 `spring-boot-starter-mail`（BOM 管理
`jakarta.mail`/`org.eclipse.angus:angus-mail`；本地仓库未缓存，需批准一次性下载，之后离线）；
假 SMTP 测试优先使用测试内自建最小 SMTP 服务（零新增依赖），GreenMail 为可选项。动手前先跑
`mvn dependency:tree` 确认锁定 BOM 里目标依赖存在，不新增 plan 外依赖。当前 ESentOS 代码库
未引入 Spring AI Alibaba（与 OryxOS 课件的既有工程差异，见 Complexity Tracking），本节不改变
该边界。

**Storage**: 本节无新表、无新持久化；沿用既有 SQLite 手工建表方案（`esentos-storage` 的
`schema.sql`），不依赖 `hibernate.ddl-auto=update`。通知渠道配置在 Profile YAML，凭证走
环境变量占位，不落明文。

**Testing**: JUnit 5 + Mockito；`WebhookNotifyAdapterTest`（第一批，本节立即可跑）、
`NotifyToolsTest`（第二批，依赖 20/24 节接线后补跑）；单测默认执行，集成冒烟使用
`@Tag("integration")` CI 跳过。

**Target Platform**: 企业内网受控环境与单机演示环境；测试全部离线可跑。

**Project Type**: Maven 模块化单体，`esentos-tool` 模块内实现

**Performance Goals**: 推送为同步阻塞调用；测试中本地假 webhook 毫秒级完成；无新增线程模型

**Constraints**: 无公网依赖（测试方案若需下载 mockwebserver 需用户批准）；凭证仅环境变量占位；
同步阻塞模型；不使用 Reactor、`CompletableFuture` 或自建线程池；无 Spring AI 自动工具执行路径；
避开 P3C/ASM 解析不了的 Java 18+ 语法形态（如增强 switch 的 `default ->` 写法），静态检查是
构建门禁。

**Scale/Scope**: 1 个出站契约接口、1 个目标值对象、1 档 webhook 实现、1 个内置推送能力类、
Profile `notify_channels` 配置校验与占位解析、两类验收测试（第二批延后）

## Constitution Check

| 原则 | 设计落实 | 状态 |
|------|----------|------|
| 内网与离线优先 | 测试用本地假 webhook；若采用 mockwebserver 需用户批准其一次性下载并记录例外，否则用零依赖替代 | PASS（见例外） |
| 身份继承与最小权限 | 目标渠道来自当前 Profile（`ProfileContext`），不暴露到对话内容；未配置即报错 | PASS |
| 所有副作用均受治理 | 发送前预留 `Sandbox.enforce(HTTP_REQUEST, url)` 调用位（24 节接线）；无绕过出口 | PASS |
| 全链路审计 | 推送成败复用既有 ToolExecutor 审计路径写 `tool_invocations`，不新增审计机制 | PASS |
| 数据主权与最小暴露 | webhook 地址属运行时配置，不入普通日志；无明文凭证 | PASS |
| 适配器边界 | `NotifyChannelAdapter.send(NotifyTarget, String)` 无渠道专有词；新增渠道只加实现 | PASS |
| 邮箱渠道（用户点名扩展） | 收件人仅来自配置、模型输入不可改；SMTP 凭证仅环境变量；SMTP 主机为配置的可信中继 | PASS（依赖需批准下载） |
| 质量与可运维性 | harness 两批先行；`mvn clean verify` 为完成门禁；接口中立性人工自查 | PASS |

### Approved Lesson Exception

1. **测试假 webhook 依赖**：课件指定 MockWebServer，但本地仓库未缓存
   `mockwebserver:4.12.0`。三个候选方案（新增依赖 / JDK 本地 HTTP 服务 / Spring 测试桩）
   在任务停等点交用户确认；任一方案下断言逻辑（content 在 body、URL 来自配置、5xx 上抛）
   逐条保真，不因方案选择放宽。
2. **OryxOS 课件 → ESentOS 工程适配**：模块、包名采用 `com.esentos.*`；当前代码库未引入
   Spring AI Alibaba，`NotifyTools` 工具注册走本项目既有 ToolHandler/ToolExecutor 边界，
   完整注册接线与 Sandbox 同属 20/24 节。
3. **邮箱渠道与 mail 依赖**：用户点名在 Notify 加入邮箱渠道，超出课件"核心阶段只做通用
   webhook"的边界；`spring-boot-starter-mail`（含 jakarta.mail/angus-mail）本地未缓存，
   需用户批准从已配置镜像一次性下载，之后离线可用。

## Project Structure

### Documentation

```text
specs/003-notify/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── notify-contract.md
└── tasks.md
```

### Source Code

```text
esentos-tool/
├── pom.xml                                  # 新增 spring-web 依赖（BOM 锁定）
└── src/
    ├── main/java/com/esentos/tool/notify/
    │   ├── NotifyChannelAdapter.java        # 出站通知契约（无渠道专有词）
    │   ├── NotifyTarget.java                # 渠道类型 + 配置
    │   ├── WebhookNotifyAdapter.java        # webhook 实现（RestClient）
    │   └── EmailNotifyAdapter.java          # 邮箱实现（Jakarta Mail / SMTP）
    ├── main/java/com/esentos/tool/builtin/
    │   └── NotifyTools.java                 # notify(content, channel) 内置能力
    └── test/java/com/esentos/tool/notify/
        ├── WebhookNotifyAdapterTest.java    # 第一批 harness（本节跑）
        └── EmailNotifyAdapterTest.java      # 邮箱 harness（本地假 SMTP）
        # NotifyToolsTest 第二批，20/24 节接线后落地

esentos-core/
└── src/main/java/com/esentos/core/profile/
    └── ProfileLoader.java                   # notify_channels 校验 + 环境变量占位解析（行为扩展）
```

**Structure Decision**: 出站通知契约与实现全部落在 `esentos-tool`（与课件"notify 包→oryxos-tool"
一致）；`Profile` 记录类已在第 16 节建全（含 `notifyChannels`），本节只补 `ProfileLoader`
对 `notify_channels` 的校验与占位解析，不改 Profile 公共签名；工具注册接线留给 20/24 节。

## Design

### 出站通知契约

```text
NotifyChannelAdapter.send(NotifyTarget target, String content)

NotifyTarget = { channelType: String, config: Map<String, String> }
```

接口与目标值对象不出现任何渠道专有词；webhook 地址等由实现自行解释 `config`。

### WebhookNotifyAdapter（webhook 实现）

使用 `RestClient` POST JSON（`{"content": content}`）到 `target.config().get("url")`；
URL 只来自配置，不硬编码；`retrieve().toBodilessEntity()` 返回 5xx 时抛异常、不静默吞掉；
发送前在 `NotifyTools` 侧先过白名单调用位（顺序由第二批 harness 用 `InOrder` 钉死）。

### EmailNotifyAdapter（邮箱渠道，用户点名新增）

实现同一 `NotifyChannelAdapter` 契约，`channelType = "email"`：用 `JavaMailSender`
（`spring-boot-starter-mail`）经配置的 SMTP 主机发送纯文本邮件；`from`/`to`/SMTP 主机只来自
`NotifyTarget.config`（Profile 配置），收件人不受模型输入影响；`subject` 缺省固定默认主题；
SMTP 5xx/连接失败映射为明确异常上抛；凭证只经 `${ENV}` 占位解析，不入日志。SMTP 主机白名单
语义留第 23/24 节 Sandbox 设计（`ActionType` 是否扩展由 Sandbox 节定），本节以配置收敛。
发送动作与 webhook 一样属副作用：收件人来自配置 + 既有工具审计留痕，扩展阶段可挂审批。

### notify 内置能力（NotifyTools）

`notify(content, channel)` 三步：

1. 从 `ProfileContext.current()` 的 `notifyChannels` 解析目标：`channel` 为空取第一个，
   未配置/指定不存在渠道 → 明确异常（不新增交付物清单外的公共异常类型，使用带清晰消息的
   `IllegalArgumentException`，如需专用异常类型在任务停等点确认）；
2. 白名单调用位：注释标注 `// H4-① 24 节接线 Sandbox.enforce(HTTP_REQUEST, url)`，
   本节不引入 Sandbox 类型（23/24 节交付物）；
3. `adapter.send(target, content)`。

完整工具注册（`@Tool`/`ToolResult`/`ToolHandler` 接线）依赖第 20 节，不在本节闭合。

### Profile notify_channels 配置

`ProfileLoader` 对 `notify_channels` 每项校验 `type` 必填、webhook 需 `url`，并对配置值解析
`${ENV}` 占位（第 16 节已建立占位解析约定，本节补到嵌套渠道配置）；坏配置记错误日志不阻断
其他 Profile（沿用既有 loadSafely 语义）。此项触碰前序文件 `ProfileLoader.java`，公共签名不变，
在任务比对与评审中显式标出。

### 审计与治理

推送调用最终经既有 `ToolExecutor`/`DefaultToolExecutor` 审计路径写入 `tool_invocations`
（成功/失败均留痕）；不新增审计表与审计机制。

## Test Strategy

测试策略按课件"验收 harness"执行：

- **第一批（本节立即可跑）** `WebhookNotifyAdapterTest`：本地假 webhook 收到 POST 且 body 带
  `content`；URL 来自 `NotifyTarget.config` 而非硬编码；webhook 返回 5xx 时异常向上抛。
- **邮箱批次（本节立即可跑，用户点名新增）** `EmailNotifyAdapterTest`：本地假 SMTP 收到邮件
  且正文带 `content`；收件人/发件人来自配置；SMTP 永久失败（5xx）或连接失败时异常向上抛；
  凭证不入日志。假 SMTP 优先测试内自建最小 SMTP 服务（零新增依赖），GreenMail 为可选项。
- **第二批（20/24 节接线后补跑）** `NotifyToolsTest`：mock Sandbox 与 Adapter，覆盖
  `notify_channels` 未配置明确报错、`channel` 缺省取第一个渠道、`enforce` 先于 `send`
  （`InOrder` 顺序断言）三个守点。
- 单测默认跑、集成冒烟打 `@Tag("integration")` CI 跳过；实现完成的定义是 `mvn clean verify`
  全绿（含 P3C/SpotBugs/FindSecBugs/PMD）。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 测试新增 `mockwebserver` 依赖（候选方案 A，待确认） | 与课件 harness 一致，okhttp/okio 已在本地仓库，仅差 mockwebserver 一个 test 构件 | 完全零新增依赖（JDK HttpServer / MockRestServiceServer）可替代，若用户选择离线优先则采用，断言不弱化 |
| 邮箱渠道新增 `spring-boot-starter-mail` 依赖 | 用户点名要求邮箱渠道；BOM 已管理版本，仅需一次性下载 | 不引入则邮箱渠道无法实现（不手写 SMTP 客户端）；收件人仅来自配置，风险收敛在可信 SMTP 中继内 |
| 与课件 OryxOS 的工程差异（无 Spring AI Alibaba、`com.esentos.*` 命名） | 既有 ESentOS 工程基线已确立，前序 002 计划同例 | 引入 Spring AI 会推翻既有 Provider/ReAct 实现，超出本节范围 |
