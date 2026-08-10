# ESentOS

ESentOS 是面向企业内部网络的 Agent OS 底座，用于在私有基础设施内运行和治理多个 AI Agent。它统一连接内部通讯软件、企业邮箱、身份系统、知识库、内网模型网关、审批流程和业务系统，并把这些能力纳入同一套可审计的运行时边界。

ESentOS 面向对数据主权、安全治理和离线部署有明确要求的企业场景。默认拒绝公网访问，所有受保护操作都必须绑定企业身份、策略判定、审批记录和可追溯审计事件。

> 当前状态：规格优先阶段。本仓库目前包含产品需求、架构设计、交付计划、官网资源和 spec-kit 工作流；生产运行时代码尚未实现。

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

计划中的运行时实现基于 JDK 21、Spring Boot 3.x 和 Maven 多模块架构；生产存储使用 PostgreSQL；内部系统通过稳定的适配器契约接入。

## 仓库结构

```text
.
├── docs/                         # ESentOS 参考文档和交付路线
├── specs/001-enterprise-agent-os/ # 需求规格、计划、契约、数据模型和验收指南
├── website/                      # ESentOS VitePress 官网
├── images/                       # 源视觉资源
├── .specify/                     # spec-kit 模板、脚本和项目宪章
├── .agents/skills/               # 本地 spec-kit agent skills
└── AGENTS.md                     # 贡献者与 Agent 协作指南
```

## 文档入口

- [文档索引](docs/ESentOS/README.md)
- [需求规格](specs/001-enterprise-agent-os/spec.md)
- [技术计划](specs/001-enterprise-agent-os/plan.md)
- [集成契约](specs/001-enterprise-agent-os/contracts/integration-contracts.md)
- [验收指南](specs/001-enterprise-agent-os/quickstart.md)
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

本项目采用规格优先工作流。进入实现前，请先更新 `specs/001-enterprise-agent-os/` 中的相关规格，并同步维护 `docs/`。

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
