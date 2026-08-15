# Research: ESentOS CLI 与持久化会话

## Decision 1: 保留课件的 12 个命令字面量

**Decision**: 使用 `chat`、`serve`、`gateway`、`status`、`profile list/create/show/delete`、
`provider list`、`tool list`、`session list`、`init`，顶层命令名使用 `esentos`。

**Rationale**: 子命令是课件验收面；顶层名称随项目 ESentOS 命名调整。

**Alternatives considered**: 增删命令或改名。会破坏课件 harness 和人工验收清单，因此拒绝。

## Decision 2: 轻重命令分流

**Decision**: 文件型命令不启动 Spring；运行时型命令通过独立启动边界创建 Spring 上下文。

**Rationale**: 避免简单查询承担 2 到 4 秒容器启动成本，同时让模型、ReAct 和持久化能力由 Spring
统一装配。

**Alternatives considered**: 所有命令都启动 Spring，或所有命令手工装配依赖。前者体验差，后者
复制容器职责并增加配置漂移。

## Decision 3: Session ID 只在 SessionManager 内生成

**Decision**: channel、user、profile 三元组经过确定性编码生成稳定 ID，调用方不得自行拼接。

**Rationale**: 防止 CLI、Web、Scheduler 使用不同分隔符或规范化规则，保证幂等和入口隔离。

**Alternatives considered**: 数据库自增 ID或各入口自行构造。前者不能自然表达三元组幂等，后者会
形成跨入口冲突。

## Decision 4: Session 领域对象与 JPA 实体分离

**Decision**: core 保留运行时 Session；storage 提供 SessionEntity 和转换适配器。

**Rationale**: core 不依赖 JPA，后续替换生产数据库时不改变 ReAct 和 Channel 契约。

**Alternatives considered**: 直接给 core Session 加 JPA 注解。会让核心领域反向依赖持久化框架。

## Decision 5: 手工 schema 和显式扫描

**Decision**: `schema.sql` 创建 sessions 表；重命令显式声明 Repository 与 Entity 扫描包。

**Rationale**: SQLite 结构演进不依赖 ddl-auto；多模块项目中普通 Bean 扫描不能替代 JPA 扫描。

**Alternatives considered**: `ddl-auto=update` 或只配置 `scanBasePackages`。均不满足课件门禁。
