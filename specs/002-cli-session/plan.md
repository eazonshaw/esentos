# Implementation Plan: ESentOS CLI 与持久化会话

**Branch**: `002-lesson18-cli-session` | **Date**: 2026-08-15 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/002-cli-session/spec.md`

## Summary

在既有 ESentOS Provider 与 ReAct 运行时上补齐 Picocli 入口、12 个固定命令、终端
`CliChannel` 和可重启恢复的 Session 存储。轻命令直接访问本地文件，重命令启动 Spring；
Session ID 只由 SessionManager 根据 channel、user、profile 生成。采用 ESentOS 模块命名，
本节持久化使用 SQLite + JPA 语义和手工建表脚本。

## Technical Context

**Language/Version**: JDK 21

**Primary Dependencies**: Spring Boot 3.3.x、Picocli 4.7.x、Spring Data JPA、Jackson、SQLite JDBC；
动手前使用 `mvn dependency:tree` 核实锁定依赖和目标 API，不新增 plan 外依赖

**Storage**: SQLite；`sessions` 由 `esentos-storage/src/main/resources/schema.sql` 手工建表，
禁止 `hibernate.ddl-auto=update`

**Testing**: JUnit 5；`SessionManagerTest`、`SessionRepositoryTest`、CLI 命令帮助与轻重分流测试；
单测默认执行，集成冒烟使用 `@Tag("integration")`

**Target Platform**: 企业内网中的受控 Linux/Windows 开发环境与单机演示环境

**Project Type**: Maven 模块化单体 + CLI + Channel 适配器

**Performance Goals**: 轻命令不启动 Spring；相同会话三元组重复调用稳定命中同一 Session；
多轮历史重启后完整恢复

**Constraints**: 无公网依赖；凭证使用环境变量占位；同步阻塞模型；不使用 Reactor、
`CompletableFuture` 或自建线程池；避免 P3C/ASM 无法解析的 Java 18+ 语法形态

**Scale/Scope**: 12 个固定命令、1 个 CLI Channel、1 套 SessionManager 契约、
1 张 sessions 表及两类核心 harness

## Constitution Check

| 原则 | 设计落实 | 状态 |
|------|----------|------|
| 内网与离线优先 | CLI 不在线下载，配置和数据位于本地 `.esentos/` | PASS |
| 身份继承与最小权限 | chat 获取明确当前用户，缺失身份不降级为共享账号 | PASS |
| 所有副作用均受治理 | CLI 不直接执行 Agent 逻辑，统一委托 AgentService | PASS |
| 全链路审计 | 沿用 AgentService 的 trace/audit 链；CLI 日志只保留脱敏诊断 | PASS |
| 数据主权与最小暴露 | Session 位于本地 SQLite，普通日志不记录完整消息 | PASS |
| 适配器边界 | CliChannel 仅做输入、转发和输出 | PASS |
| 质量与可运维性 | harness 先行，项目级 `mvn clean verify` 为完成门禁 | PASS |

### Approved Lesson Exception

本节按用户确认采用 SQLite + JPA 作为 CLI Session 实现，适用于开发和单机验证；这不改变
ESentOS 总体方案中生产数据库由企业托管的方向。后续生产适配必须保持 SessionManager 契约不变。

## Project Structure

### Documentation

```text
specs/002-cli-session/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── cli-contract.md
└── tasks.md
```

### Source Code

```text
esentos-core/
├── src/main/java/com/esentos/core/runtime/
│   ├── Session.java
│   └── SessionManager.java
└── src/test/java/com/esentos/core/runtime/SessionManagerTest.java

esentos-storage/
├── src/main/java/com/esentos/storage/session/
│   ├── SessionEntity.java
│   ├── SessionJpaRepository.java
│   └── JpaSessionRepository.java
├── src/main/resources/schema.sql
└── src/test/java/com/esentos/storage/session/SessionRepositoryTest.java

esentos-channel-cli/
├── src/main/java/com/esentos/channel/cli/CliChannel.java
└── src/test/java/com/esentos/channel/cli/CliChannelTest.java

esentos-cli/
├── src/main/java/com/esentos/cli/EsentosCommand.java
├── src/main/java/com/esentos/cli/command/
└── src/test/java/com/esentos/cli/
```

**Structure Decision**: `SessionManager` 契约和 ID 规则属于 core；JPA/SQLite 细节属于 storage；
终端循环属于 channel-cli；Picocli 命令树和启动分流属于 cli。模块依赖保持向内。

## Design

### Command Tree

固定命令为：`chat`、`serve`、`gateway`、`status`、`profile list/create/show/delete`、
`provider list`、`tool list`、`session list`、`init`。

轻命令至少包括 `init`、`profile list`，直接使用标准文件 API。重命令至少包括
`chat`、`serve`、`gateway`，通过专用启动器创建 Spring 上下文。顶层命令不得为执行普通
`--help` 启动 Spring。

### Session Boundary

`SessionManager.getOrCreate(channel, user, profileName)` 是唯一 Session ID 生成入口。
SessionManager 负责规范化三元组、稳定生成 ID、查询、创建和保存。CLI、Web 与 Scheduler
不得拼接 ID。持久化适配器负责领域 Session 与 JPA Entity 转换及消息 JSON 序列化。

### Spring Scanning

重命令的应用配置必须显式声明应用 Bean、JPA Repository 和 Entity 的跨模块扫描范围。
启动冒烟测试需证明 Session Repository 数量大于零，避免仅配置 `scanBasePackages` 导致
Repository 或 Entity 未被发现。

## Test Strategy

测试策略按课件验收 harness 执行：`SessionManagerTest`、`SessionRepositoryTest`
（覆盖同一三元组幂等、任一维度变化隔离、手工建表、消息 JSON 往返及重启恢复）。
补充 `CliChannelTest` 和命令树测试，覆盖 `/quit`、EOF、Profile 选择、12 命令帮助及轻重分流。
实现完成定义为 `mvn clean verify` 全绿。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 本节使用 SQLite + JPA，而总体生产基线是企业托管数据库 | 用户选择课件混合方案，以最短路径完成 CLI Session harness | 直接按生产数据库实现会偏离第 18 课手工 SQLite 建表与单机演示目标 |
