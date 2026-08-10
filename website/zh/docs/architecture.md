# 架构设计

![ESentOS 企业架构](/images/architecture.svg)

内部 IM、邮箱、门户和 API 通过 Channel Adapter 接入。Identity Resolver 生成必需的 `PrincipalContext`，Policy Gateway 在构建上下文或调用 Tool 前执行最小权限、默认拒绝的策略判定。

Agent Runtime 负责会话、上下文构建、ReAct 执行和模型路由。模型、知识和 Tool 网关只连接已登记的内部服务。高风险副作用等待企业审批。审计事件串联入口请求、身份、检索、模型调用、策略判定、审批、Tool 执行和最终响应。
