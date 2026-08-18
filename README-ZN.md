# ESentOS

ESentOS 是面向企业内部网络的 Agent OS 底座，用于在私有基础设施内运行和治理多个 AI Agent。它统一连接内部通讯软件、企业邮箱、身份系统、知识库、内网模型网关、审批流程和业务系统，并把这些能力纳入同一套可审计的运行时边界。

ESentOS 面向对数据主权、安全治理和离线部署有明确要求的企业场景。默认拒绝公网访问，所有受保护操作都必须绑定企业身份、策略判定、审批记录和可追溯审计事件。

> 当前状态：规格优先 + 工程地基阶段。产品需求、架构设计、交付计划和 spec-kit 工作流已就绪；JDK 21 + Spring Boot 3.x 的 Maven 多模块工程骨架（日志、监控、OpenAPI、开发规范与安全检查门禁）已落地，CLI 渠道与会话运行时也已就绪（`specs/002-cli-session`）：picocli 命令树、交互式 stdin/stdout 渠道、确定性会话 ID 和 JDBC 会话持久化。出站通知模块已落地（`specs/003-notify`）：统一出站通知契约，webhook 与邮箱两档适配器，通知目标收敛到 Profile 的 `notify_channels` 配置。Tool 体系已落地（`specs/004-tool-system`，第 20 节）：统一 `OryxTool` 抽象、`ToolRegistry` 注册与按 Profile 过滤、六个内置工具（文件/命令/HTTP）、外部 MCP server 接入（失联隔离）、`notify` 工具化收尾。Sandbox 模块已落地并完成验证（`specs/006-sandbox-module`，第 24 节）：`Sandbox` 中立接口、应用层白名单实现、文件/命令/HTTP/通知出站执行前拦截，`mvn clean verify` 已全绿。剩余核心节次仍按规格推进中。

## 核心特性

- 从内部 IM、邮箱、门户和 API 继承企业身份
- 基于源系统 ACL 的内部知识检索，并返回可追溯引用
- 仅接入企业内网模型网关，默认拒绝公网外联
- Tool 和 Connector 具备预览、审批、幂等和审计能力
- 通过版本化 Agent、Skill 和 Profile 管理多个业务 Agent
- 支持无公网安装、升级、回滚和恢复的设计要求
- 用 trace ID 串联入口消息、模型、检索、工具、审批和回复

## 架构概览

![ESentOS 系统架构](images/esentos-architecture.svg)

运行时底座已基于 JDK 21、Spring Boot 3.x 和 Maven 多模块架构落地；生产存储规划使用 PostgreSQL；内部系统通过稳定的适配器契约接入。

## 仓库结构

```text
.
├── docs/                         # ESentOS 参考文档和交付路线
├── specs/001-enterprise-agent-os/ # 需求规格、计划、契约、数据模型和验收指南
├── specs/002-cli-session/        # CLI 渠道与会话规格、计划、契约和数据模型
├── specs/003-notify/             # 出站通知规格、计划、契约和数据模型
├── specs/004-tool-system/        # Tool 体系（第 20 节）规格、计划与实现
├── website/                      # ESentOS VitePress 官网
├── images/                       # 源视觉资源
├── esentos-core/ … esentos-boot/    # Maven 多模块工程骨架（9 个模块）
├── config/                       # SpotBugs / Dependency-Check 过滤配置
├── .github/workflows/            # CI（verify + 定时依赖漏洞扫描）
├── .pre-commit-config.yaml       # 提交前门禁（Spotless + SpotBugs）
├── .specify/                     # spec-kit 模板、脚本和项目宪章
├── .agents/skills/               # 本地 spec-kit agent skills
└── AGENTS.md                     # 贡献者与 Agent 协作指南
```

## 工程地基

工程地基遵循 [OryxOS 初始化约定](.agents/skills/oryxos-init/SKILL.md)：

- 9 个 Maven 模块（core / provider / memory / tool / storage / web / cli / channel-cli / boot），`esentos-boot` 为启动模块并产出可执行 fat JAR
- CLI 渠道与会话运行时：`esentos` picocli 命令树（`init`、`profile`、`provider`、`tool`、`session`、`chat` 等）；`CliChannel` 提供交互式 stdin/stdout 对话循环；`SessionManager` 生成稳定会话 ID；`JdbcSessionRepository` 将会话持久化到 `sessions` 表
- 出站通知：统一出站通知契约，webhook 与邮箱两档适配器；通知目标收敛到 Profile 的 `notify_channels` 配置，凭证仅走环境变量占位
- Tool 体系：`OryxTool`/`ToolResult` 统一抽象（esentos-core）；`ToolRegistry` 注册与按 Profile `tools` 精确过滤；内置文件/命令/HTTP 六工具（执行首行过 `Sandbox` 接口调用）；MCP server 接入（stdio，失联只告警）；`notify` 以统一工具注册
- Sandbox：核心阶段提供 `WhitelistSandbox` 应用层白名单校验，覆盖 `file.allowed-paths`、`shell.allowed-commands`、`http.allowed-domains` 三类配置；空白名单表示全部拒绝，不表示关闭校验。该实现是第一层防误操作 guardrail，不是容器或 microVM 级强隔离；当需要运行不可信代码或多租户强隔离时，再按技术方案升级到容器或 microVM 实现
- Spring Boot 3.x + JDK 21 虚拟线程，端口默认 8080，`/api/v1` 统一前缀
- 结构化日志：开发环境彩色 console，生产（`prod` profile）JSON + traceId；`TraceIdFilter` 负责透传/生成 `X-Trace-Id` 并写入 MDC 与响应头
- Actuator + Micrometer + Prometheus：`/actuator/health`、`/actuator/prometheus`
- springdoc OpenAPI：`/swagger-ui.html`、`/v3/api-docs`，统一 `ApiResponse` 与 `GlobalExceptionHandler`（覆盖 400/404/500/503，含 Bean Validation）
- 规范与安全门禁：Spotless（Google 格式）+ 阿里 P3C/PMD（10 组 ruleset）+ Checkstyle + SpotBugs/Find Security Bugs
- OWASP Dependency-Check 独立 profile（`security-scan`），CI 每周定时扫描第三方依赖 CVE

说明：p3c-pmd 仅兼容 PMD 6，而 PMD 6 的 ASM 无法读取 JDK 21 字节码，因此在父 pom 中关闭了 PMD 类型解析（`typeResolution=false`）。P3C 的 AST/XPath 规则在 JDK 21 下正常生效，个别依赖类型推断的规则精度会略有下降。

需要 JDK 21 才能构建（项目使用 `release=21`）：

```powershell
mvn clean verify                                    # 常规构建：编译 + 测试 + 全部门禁
mvn -Psecurity-scan verify                          # 附加 OWASP 依赖漏洞扫描
mvn -pl esentos-boot spring-boot:run                # 本地启动
```

启动后访问 `http://localhost:8080/actuator/health` 与 `http://localhost:8080/swagger-ui.html`。

当前验证状态：`mvn clean verify` 全绿（9 个模块全部通过，`esentos-boot` 产出可执行 fat JAR）；实测启动后 `/actuator/health` 返回 UP、`/actuator/prometheus` 输出带 `application="esentos"` 标签的指标、`/api/v1/system/status` 返回统一响应体并回显 `X-Trace-Id`。`mvn -Psecurity-scan verify` 需要本地已有 NVD 漏洞库（首次需联网同步），CI 每周定时任务负责维护该扫描。

## 文档入口

- [文档索引](docs/ESentOS/README.md)
- [需求规格](specs/001-enterprise-agent-os/spec.md)
- [技术计划](specs/001-enterprise-agent-os/plan.md)
- [集成契约](specs/001-enterprise-agent-os/contracts/integration-contracts.md)
- [验收指南](specs/001-enterprise-agent-os/quickstart.md)
- [CLI 会话需求规格](specs/002-cli-session/spec.md)
- [CLI 会话技术计划](specs/002-cli-session/plan.md)
- [CLI 契约](specs/002-cli-session/contracts/cli-contract.md)
- [出站通知需求规格](specs/003-notify/spec.md)
- [出站通知技术计划](specs/003-notify/plan.md)
- [Tool 体系需求规格](specs/004-tool-system/spec.md)
- [Sandbox 需求规格](specs/006-sandbox-module/spec.md)
- [交付路线](docs/ESentOS/DeliveryRoadmap.md)
- [项目宪章](.specify/memory/constitution.md)

## 官网

项目官网使用 VitePress 构建：

```powershell
cd website
npm install
npm run docs:dev
npm run docs:build
```

本地预览地址以命令输出为准。官网内容位于 `website/docs/` 和 `website/zh/docs/`。

## 开发路线

1. 确认试点边界：身份源、内部 IM、邮箱、模型网关、知识库、ITSM/CMDB Connector。
2. 建设治理底座：身份、策略、审计、离线制品和运行时契约。
3. 接入内部 IM 与企业邮箱，支持消息去重和同渠道回复。
4. 接入按权限过滤的内部知识检索。
5. 接入受控业务操作，支持审批和幂等执行。
6. 建设运营管理、紧急停用、备份恢复和高可用能力。

## 贡献方式

本项目采用规格优先工作流。进入实现前，请先更新 `specs/` 下对应功能的规格（如 `specs/001-enterprise-agent-os/` 或 `specs/002-cli-session/`），并同步维护 `docs/`。

建议使用 Conventional Commits：

```text
feat: add identity adapter contract
docs: update delivery roadmap
test: cover fail-closed tool policy
```

更多仓库约定、测试要求和安全规则请查看 [AGENTS.md](AGENTS.md)。

## 安全原则

- 默认不依赖公网运行
- 默认部署不接入公共模型 API
- 不使用共享高权限账号绕过源系统 ACL
- 高风险副作用必须经过确认或审批
- 普通日志不得记录敏感提示词、附件、凭证或完整消息正文
- 每个受保护请求必须生成 trace ID 和脱敏审计链路

安全问题在正式披露流程发布前，请通过项目维护者私下处理。

## 许可证

项目尚未选择开源许可证。在许可证文件加入仓库之前，所有权利由项目所有者保留。
