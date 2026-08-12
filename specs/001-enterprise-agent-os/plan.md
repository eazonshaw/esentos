# Implementation Plan: ESentOS 企业内部 Agent OS 底座

**Branch**: `master` | **Date**: 2026-08-09 | **Spec**: [spec.md](spec.md)

**Input**: [feature specification](spec.md)

## Summary

ESentOS 将以企业内网优先的模块化单体提供 Agent OS 底座：统一接入内部 IM、邮箱和业务 API，
把企业身份和数据权限传入 Agent 运行时，通过受策略控制的 Tool/Connector 执行内部操作，使用
企业内网模型网关生成结果，并把完整链路写入可检索审计存储。核心运行时保留参考 OryxOS 的
Provider、ReAct、Memory、Skill + Profile、Tool 和 Web Service 分层，但把 SSO、RBAC、Tool Policy、
人工审批、数据分级、默认拒绝外联和零公网部署前置到首版。

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: Spring Boot 3.x、Spring Security、Spring AI/Spring AI Alibaba 的模型协议适配、
MCP Java SDK（仅用于登记的内网服务）、Picocli、Micrometer、Flyway

**Storage**: 生产使用企业托管 PostgreSQL；开发和单机演示可使用 SQLite；对象附件使用企业内部
对象存储或受控文件存储；短期缓存使用进程内实现，分布式缓存按容量信号引入

**Testing**: JUnit 5、Spring Boot Test、Testcontainers（仅在有内部镜像时）、适配器契约测试、
安全策略测试、离线网络测试、端到端场景测试

**Target Platform**: 企业 Kubernetes 或受控 Linux 服务器；支持完全阻断公网的网络区

**Project Type**: 模块化单体服务 + CLI + Channel/Connector 适配器

**Performance Goals**: 系统处理开销 P95 <= 300ms（不含模型耗时）；消息成功率 >= 99.9%；单实例首版
支持 100 个并发会话和 10 个运行中 Agent；高风险停用 30 秒内生效

**Constraints**: 默认拒绝所有外联；无公网完成安装和升级；所有受保护入口认证；权限必须继承源系统；
高风险 Tool 必须确认或审批；不在日志中写入明文密钥、完整敏感正文或未脱敏附件

**Scale/Scope**: 单企业部署，组织隔离；首版覆盖 1 种内部 IM、1 种内部邮箱、1 个身份源、1 个内网
模型网关、1 个知识源和 2 个业务 Connector，支持多个 Agent/Profile

## Constitution Check

| 原则 | 设计落实 | 门禁 |
|------|----------|------|
| 内网与离线优先 | EgressPolicy 默认拒绝；制品、模型和依赖来自内部仓库 | 断公网安装、运行和升级测试 |
| 身份继承与最小权限 | PrincipalContext 贯穿检索、Tool 和审批；拒绝匿名降级 | 两个不同权限账号越权测试 |
| 所有副作用均受治理 | Tool 风险分级、预览、幂等和 ApprovalRequest | 写操作无审批不得落源系统 |
| 全链路审计 | AuditEvent 连接入口、模型、检索、Tool 和回复 | trace ID 完整性抽检 |
| 数据主权与最小暴露 | 内网模型、字段脱敏、数据分类和保留期 | 出站流量、日志和上下文扫描 |
| 适配器边界 | Channel/Identity/Model/Knowledge/Connector 接口 | 替换测试适配器不改核心运行时 |
| 质量与可运维性 | 单元、契约、集成、E2E、日志、指标、健康检查 | 发布质量门禁全部通过 |

**Gate status**: PASS。若实现新增公网依赖、共享高权限账号、无审批副作用或不可审计路径，必须
停止实现并在 Complexity Tracking 中记录经批准的例外。

## Architecture

### Runtime Flow

```text
Internal IM / Email / Business API / CLI
        |
        v
Channel Adapter -> MessageNormalizer -> IdentityResolver
        |                                  |
        |                                  v
        |                           PrincipalContext
        v                                  |
Session Service --------------------------+
        |
        v
Policy Gateway -> Context Builder -> ReAct Engine
        |               |                |
        |               |                +--> Model Gateway (internal only)
        |               +-----------------+--> Knowledge Gateway (ACL filtered)
        +----------------------------------+--> Tool Gateway -> Connector/MCP
                                                   |
                                             Approval Service
        |
        +--> Outbound Channel Adapter (same channel or approved target)
        +--> Audit/Event Store + Metrics + Alerts
```

### Module Structure

```text
esentos/
├── pom.xml
├── esentos-core/            # domain contracts, ReAct runtime, identity, policy, approval
│   ├── com.esentos.core            # AgentDefinition, Principal, Session, Tool and policy contracts
│   ├── com.esentos.core.runtime    # ReAct engine, prompt/context assembly, AgentService
│   ├── com.esentos.core.identity   # OIDC/SAML/LDAP/gateway adapters and PrincipalContext
│   ├── com.esentos.core.policy     # authorization, egress, data classification, risk decisions
│   └── com.esentos.core.approval   # confirmation and enterprise approval integration
├── esentos-provider/       # channel/connector providers (normalized inbound/outbound contracts)
│   ├── esentos-provider-channel-im/   # first internal IM adapter
│   └── esentos-provider-channel-mail/ # first internal mail adapter
├── esentos-memory/         # ACL-aware search, citation normalization, long-term memory
├── esentos-tool/           # Tool registry, built-ins, MCP adapter, connector contracts
├── esentos-storage/        # PostgreSQL/SQLite repositories, migrations, audit event store
├── esentos-web/            # REST API, webhook ingress, health and OpenAPI
├── esentos-cli/            # init/status/chat/diagnostics commands
├── esentos-channel-cli/    # channel/connector CLI commands
└── esentos-boot/           # Spring Boot assembly and deployment configuration
```

The core modules depend on esentos-core contracts, never on a vendor adapter. Adapters depend inward on contracts.
The first release is deployable as one process; the contracts leave a clean boundary for later worker or
connector isolation.

### Key Decisions

1. **ReAct is owned by ESentOS**. Spring AI is limited to model protocol conversion and tool schema generation;
   automatic tool execution is disabled so policy and audit run exactly once.
2. **Model access is through an internal gateway**. Provider names map explicitly to registered endpoints;
   public cloud providers are not included in the default catalog.
3. **Identity is a runtime input, not a post-processing label**. The resolved PrincipalContext is required by
   KnowledgeGateway, ToolGateway and ApprovalService.
4. **Policy is fail-closed**. A missing policy decision, stale identity, unavailable approval service or
   unknown egress target blocks the operation.
5. **Side effects are state machines**. A ToolInvocation may be previewed, awaiting approval, executing,
   succeeded, failed, cancelled or compensated; retries use an idempotency key.
6. **Production storage is server-grade**. PostgreSQL and Flyway are the baseline for concurrent deployments;
   SQLite is retained for developer quickstarts and disconnected single-node demos.
7. **Messages and documents are untrusted**. Sanitization, attachment scanning, prompt-injection checks and
   data-loss prevention happen before context assembly.
8. **No workflow engine in the core**. Skills provide intent and constraints; ReAct chooses calls at runtime.
   Explicit multi-step deterministic workflows can be added as a separate governed capability.

## Phase 0: Research Summary

The decisions in [research.md](research.md) resolve the main architecture questions: internal model gateway,
ACL-aware retrieval, enterprise identity propagation, PostgreSQL baseline, default-deny egress, and adapter
contracts for IM and mail. No public SaaS integration is required for the core release.

## Phase 1: Design Artifacts

- [data-model.md](data-model.md): persistent entities, relationships and state transitions.
- [contracts/integration-contracts.md](contracts/integration-contracts.md): adapter and API contract baseline.
- [quickstart.md](quickstart.md): disconnected-network validation and six end-to-end acceptance scenarios.

## Delivery Slices

1. **Foundation**: domain contracts, configuration, internal identity, policy decision model, audit schema and
   offline packaging.
2. **P1 messaging**: one internal IM adapter, one mail adapter, session normalization, deduplication and safe
   outbound reply.
3. **P1 knowledge**: permission-aware connector, citations, context filtering and memory scopes.
4. **P1 actions**: Tool registry, risk classification, approval, idempotency and first ITSM/CMDB connectors.
5. **P2 governance**: Agent lifecycle, versioning, emergency stop, audit query, metrics and operations CLI.
6. **P2 resilience**: model failover, backups, restore, HA runbook and capacity validation.

## Complexity Tracking

| Addition | Why needed | Simpler alternative rejected because |
|----------|------------|--------------------------------------|
| Policy Gateway as a separate module | Every context and side effect needs one consistent fail-closed decision | Scattered checks in each adapter would drift and be un-auditable |
| Approval state machine | Internal business changes require confirmation and replay-safe execution | A boolean `confirm` flag cannot model pending, expiry, rejection or compensation |
| PostgreSQL baseline | Production audit and concurrent sessions need durable shared storage | SQLite-only would make HA and multi-instance deployment unsafe |
| Mail and IM as first-class adapters | These are the user's primary internal channels | Generic HTTP webhook alone cannot preserve identity, threads, attachments and delivery state |
