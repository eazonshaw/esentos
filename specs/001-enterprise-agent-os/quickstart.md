# ESentOS 首版验收指南

本指南用于在不访问互联网的测试网络中验证需求规格。它描述验证条件和预期结果，不替代部署手册。

## Prerequisites

- 企业内部制品库、容器镜像仓库、DNS、证书和时间服务可用。
- 一个测试身份源，至少有 `alice` 和 `bob` 两个权限不同的账号。
- 一个内部 IM 测试群、一个内部测试邮箱、一个内网模型网关。
- 一个带文档 ACL 的知识库，至少包含一份 `alice` 可见而 `bob` 不可见的文档。
- 一个测试 ITSM/CMDB Connector，包含一个只读查询和一个需要审批的写操作。
- 测试网络默认阻断所有公网地址，并能导出网络连接日志。

## Validation 1: Offline install and startup

1. 从内部仓库拉取已签名制品和 SBOM。
2. 在无公网 DNS 和路由的环境执行安装、初始化和健康检查。
3. 检查启动日志没有在线下载、遥测或公网重试。
4. 预期：服务启动成功，依赖全部来自内部来源，EgressPolicy 自检为 deny-by-default。

## Validation 2: Internal IM and mail ingress

1. `alice` 从 IM 发送一条普通问题，确认同线程收到回复。
2. `alice` 向测试邮箱发送带允许类型附件的邮件，确认收到线程回复。
3. 重放相同消息 ID。
4. 使用未映射身份和被停用身份重试。
5. 预期：有效消息各处理一次；附件策略、身份映射、拒绝原因和 trace ID 可审计。

## Validation 3: Permission-aware knowledge answer

1. `alice` 和 `bob` 分别询问同一主题。
2. 检查两次回答的引用和上下文快照。
3. 让 `bob` 直接指定 `alice` 有权文档的 ID。
4. 预期：`bob` 无法获得文档标题、摘要或正文；没有证据时回答明确说明不足。

## Validation 4: Governed internal action

1. 让 `alice` 查询 ITSM 工单，确认只读操作直接执行。
2. 让 Agent 创建变更申请，确认先生成预览和审批单。
3. 审批前重复发送消息，确认不会重复创建。
4. 审批通过后检查源系统请求 ID和 ToolInvocation 状态。
5. 预期：审批前无副作用，审批后最多执行一次，所有状态变化可追溯。

## Validation 5: Audit and emergency stop

1. 用 trace ID 查询一次包含检索、模型和 Tool 的完整执行链。
2. 停用相关 Tool，再发起同类请求。
3. 以无审计权限账号查询同一 trace。
4. 预期：停用在 30 秒内生效；审计字段脱敏；无权限账号看不到事件详情。

## Validation 6: Upgrade, rollback and recovery

1. 备份配置、数据库和对象引用。
2. 使用内部制品执行升级并运行回归场景。
3. 注入升级失败，执行回滚和数据恢复。
4. 预期：核心配置和状态回到升级前可用版本，恢复点不超过 15 分钟，公网连接数为 0。

## Evidence to retain

- 测试账号、组织和权限矩阵（不含真实生产身份）。
- 内网模型、IM、邮箱、知识库和 Connector 的版本及能力清单。
- 每个场景的 `trace_id`、脱敏审计导出、策略决策和源系统确认号。
- 网络连接日志、SBOM、签名验证结果、备份恢复结果和失败注入记录。
