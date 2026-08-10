# ESentOS 文档索引

ESentOS 是面向企业内部网络的 Agent OS 底座。它让企业在自己的基础设施内运行和治理多个业务
Agent，并原生对接内部邮箱、通讯软件、身份系统、知识库和业务系统。默认不访问互联网，不依赖
公共 SaaS、公共模型服务、公共插件市场或运行时在线下载。

## 文档入口

| 文档 | 用途 |
|------|------|
| [项目宪章](../../.specify/memory/constitution.md) | 不可妥协的安全、内网和工程原则 |
| [需求规格](../../specs/001-enterprise-agent-os/spec.md) | 用户场景、范围、功能需求和成功标准 |
| [技术计划](../../specs/001-enterprise-agent-os/plan.md) | 技术栈、架构边界、模块和交付方案 |
| [决策研究](../../specs/001-enterprise-agent-os/research.md) | 关键取舍及备选方案 |
| [数据模型](../../specs/001-enterprise-agent-os/data-model.md) | 核心实体、关系、约束和状态变化 |
| [集成契约](../../specs/001-enterprise-agent-os/contracts/integration-contracts.md) | Channel、身份、模型、Tool 和审计契约 |
| [验收指南](../../specs/001-enterprise-agent-os/quickstart.md) | 无公网条件下的端到端验证场景 |
| [交付路线](DeliveryRoadmap.md) | 分阶段范围、依赖、里程碑和退出标准 |

## 相对参考文档的核心调整

| 参考设计 | ESentOS 调整 |
|----------|-------------|
| 企业治理放在扩展阶段 | SSO、RBAC、Tool Policy、审批和审计进入首版基线 |
| 主流公网 LLM Provider | 只接企业内网模型网关和本地推理服务 |
| CLI 为首个 Channel | 内部 IM、内部邮箱和业务 API 为首批入口，CLI 仅用于运维调试 |
| 开放 HTTP Tool 和社区 MCP | 默认禁止公网；只允许已登记、签名和审批的内网 Connector/MCP |
| GitHub、天气、新闻示例 | 改为知识问答、邮件助理、ITSM/CMDB 运维协同 |
| SQLite 和 Markdown 记忆 | 开发环境可用；生产采用企业托管数据库并按用户/组织/Agent 隔离 |
| “内网即可信”、核心阶段无认证 | 所有入口必须认证，内网请求同样执行零信任授权与审计 |
| 项目主页和公共社区生态 | 内部开发者门户、内部制品库、内部 Skill/Connector 目录 |

## 当前假设

- 企业已有统一身份源，可通过 OIDC、SAML、LDAP 或受信任网关提供身份断言。
- 内部邮箱和通讯软件的具体品牌尚未确定，因此文档以适配器契约描述，不绑定厂商。
- 企业至少提供一个 OpenAI-compatible 的内网模型端点，或允许部署本地推理服务。
- 首版采用模块化单体，先建立正确的治理边界；达到明确容量信号后再拆分服务。
- 所有面向互联网的能力默认不在范围内，确有需要时必须作为受控出口单独立项。

## 来源材料

`docs/` 根目录下四份 OryxOS 文档作为设计输入保留。ESentOS 文档吸收其 Provider、ReAct、
Memory、Tool、Web Service、Skill + Profile 等有效分层，但以企业内网、安全治理和内部系统集成
重新确定了优先级与验收标准。
