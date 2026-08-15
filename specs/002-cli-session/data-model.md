# Data Model: ESentOS CLI 与持久化会话

## Session

运行时会话，归属 `esentos-core`。

| Field | Type | Rules |
|-------|------|-------|
| id | String | 主键；仅由 SessionManager 生成 |
| profileName | String | 必填；引用已登记 Profile |
| channel | String | 必填；规范化后参与 ID |
| userId | String | 必填；不得使用共享匿名身份 |
| turns | ordered list | 保留 role、content 和原始顺序 |
| status | enum/string | `active` 或 `archived` |
| createdAt | timestamp | 创建时写入，不可回退 |
| lastActiveAt | timestamp | 每次成功处理或保存后更新 |
| archivedAt | timestamp/null | 仅 archived 状态可有值 |

## SessionIdentity

| Field | Type | Rules |
|-------|------|-------|
| channel | String | trim 后非空，大小写规则固定 |
| userId | String | trim 后非空，保留企业身份稳定标识 |
| profileName | String | trim 后非空，使用 Profile 规范名称 |

三元组完全相同必须映射到相同 Session ID；任一字段不同必须映射到不同 Session。

## Persisted Session

对应 `sessions` 表。

| Column | Rules |
|--------|-------|
| session_id | PRIMARY KEY |
| profile_name | NOT NULL |
| channel | NOT NULL |
| user_id | NOT NULL |
| messages_json | NOT NULL；JSON 数组，保留角色和顺序 |
| status | NOT NULL；默认 `active` |
| created_at | NOT NULL |
| last_active_at | NOT NULL |
| archived_at | nullable |

建议增加 `(channel, user_id, profile_name)` 唯一约束，作为 SessionManager 确定性 ID 之外的第二道
一致性保护。

## Lifecycle

```text
missing -> active -> archived
             |
             +-> active (append message / save / restore)
```

- get-or-create 查询命中时返回 active Session，不创建重复记录。
- 新会话创建后立即持久化基础元数据。
- 保存失败不得覆盖内存中的原始历史，也不得写入空历史。
- archived 会话的恢复或重新激活不在本节范围。
