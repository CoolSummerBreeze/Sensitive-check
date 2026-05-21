# 数据库表结构说明

本文档记录 `sensitive-word-server` 当前实际落地的数据库表结构，方便后续二次开发和排查数据问题。当前服务使用 Spring Data JPA，开发环境通过 `spring.jpa.hibernate.ddl-auto=update` 自动建表。

## 1. 总览

当前核心业务表：

| 表名 | 用途 |
| --- | --- |
| `user_account` | 普通用户和管理员账号表 |
| `word_entry` | 违禁词和白名单词库表 |
| `detect_record` | 用户检测记录摘要表 |

当前暂未落地但设计中预留的表：

| 表名 | 状态 | 用途 |
| --- | --- | --- |
| `audit_log` | 未实现 | 管理员操作审计 |
| `api_key` | 未实现 | 第三方系统 API Key 接入 |

## 2. user_account

账号表。普通用户和管理员共用这一张表，通过 `role` 字段区分。

### 字段说明

| 字段 | Java 字段 | 类型建议 | 是否必填 | 含义 |
| --- | --- | --- | --- | --- |
| `id` | `id` | `bigint` | 是 | 主键，自增 ID |
| `username` | `username` | `varchar(64)` | 是 | 登录用户名，全局唯一 |
| `password_hash` | `passwordHash` | `varchar(255)` | 是 | BCrypt 加密后的密码，禁止保存明文 |
| `role` | `role` | `varchar(16)` | 是 | 用户角色，当前取值为 `USER` 或 `ADMIN` |
| `enabled` | `enabled` | `bit` / `tinyint` | 是 | 账号是否启用，禁用后不能登录或访问接口 |
| `last_login_at` | `lastLoginAt` | `datetime` | 否 | 最后登录时间 |
| `created_at` | `createdAt` | `datetime` | 是 | 创建时间，由实体 `@PrePersist` 写入 |
| `updated_at` | `updatedAt` | `datetime` | 是 | 更新时间，由实体 `@PrePersist` / `@PreUpdate` 写入 |

### 约束与索引

| 名称 | 字段 | 含义 |
| --- | --- | --- |
| `uk_user_account_username` | `username` | 用户名唯一 |

### 开发注意事项

- `/api/auth/register` 注册普通用户，写入 `role = USER`。
- `/api/admin/auth/register` 注册管理员，写入 `role = ADMIN`。
- 开发阶段管理员注册开放；生产阶段建议改成初始化管理员或邀请码机制。
- 密码必须通过 `PasswordEncoder` 加密，当前实现使用 BCrypt。
- JWT 中会写入用户 `id`、`username`、`role`，接口鉴权时还会回查数据库确认账号存在且启用。

## 3. word_entry

词库表。违禁词和白名单共用这一张表，通过 `list_type` 字段区分。

### 字段说明

| 字段 | Java 字段 | 类型建议 | 是否必填 | 含义 |
| --- | --- | --- | --- | --- |
| `id` | `id` | `bigint` | 是 | 主键，自增 ID |
| `tenant_id` | `tenantId` | `varchar(64)` | 是 | 租户 ID。当前默认值为 `default`，为后续多租户预留 |
| `word` | `word` | `varchar(255)` | 是 | 原始词条，检测时实际进入敏感词引擎的词 |
| `normalized_word` | `normalizedWord` | `varchar(255)` | 是 | 归一化词条，用于唯一约束和去重。当前规则是 `trim()` 后转小写 |
| `list_type` | `listType` | `varchar(16)` | 是 | 词条类型，`DENY` 表示违禁词，`ALLOW` 表示白名单 |
| `category` | `category` | `varchar(64)` | 否 | 分类，例如 `系统词库`、`广告`、`辱骂` |
| `tags` | `tags` | `varchar(512)` | 否 | 标签，当前以英文逗号拼接存储，例如 `广告,推广` |
| `replacement` | `replacement` | `varchar(255)` | 否 | 建议替换词。检测命中时优先使用该字段替换；为空则使用星号 |
| `reason` | `reason` | `varchar(512)` | 否 | 添加原因或命中说明 |
| `enabled` | `enabled` | `bit` / `tinyint` | 是 | 是否启用。只有启用的词会被加载到检测引擎 |
| `created_by` | `createdBy` | `bigint` | 否 | 创建人用户 ID，通常是管理员 `user_account.id` |
| `updated_by` | `updatedBy` | `bigint` | 否 | 最后修改人用户 ID |
| `created_at` | `createdAt` | `datetime` | 是 | 创建时间，由实体 `@PrePersist` 写入 |
| `updated_at` | `updatedAt` | `datetime` | 是 | 更新时间，由实体 `@PrePersist` / `@PreUpdate` 写入 |

### 约束与索引

| 名称 | 字段 | 含义 |
| --- | --- | --- |
| `uk_word_entry_tenant_type_word` | `tenant_id`, `list_type`, `normalized_word` | 同一租户、同一词表类型下，归一化词条唯一 |
| `idx_word_entry_type_enabled` | `list_type`, `enabled` | 加速按词表类型和启用状态查询 |
| `idx_word_entry_tenant_enabled` | `tenant_id`, `enabled` | 加速按租户和启用状态查询 |

### `list_type` 取值

| 值 | 含义 |
| --- | --- |
| `DENY` | 违禁词。命中后会出现在检测结果中 |
| `ALLOW` | 白名单。用于避免误杀 |

### 检测和替换关系

- 服务启动或词库 reload 时，会读取 `enabled = true` 的 `DENY` 和 `ALLOW`。
- `DENY` 会注入 `SensitiveWordBs.wordDeny(...)`。
- `ALLOW` 会注入 `SensitiveWordBs.wordAllow(...)`。
- 检测接口命中 `DENY` 后，会根据命中词在 `word_entry` 里查询元数据。
- 如果 `replacement` 有值，`replaceMode = SUGGESTION` 时使用该值替换。
- 如果 `replacement` 为空，使用与命中长度相同的 `*` 替换。

### 系统词库导入

管理端的“导入系统词库”按钮调用：

```text
POST /api/admin/words/import-system
```

导入来源是 `sensitive-word-data` 内置词库：

```text
sensitive_word_dict.txt
sensitive_word_dict_en.txt
sensitive_word_deny.txt
```

导入时字段默认值：

| 字段 | 默认值 |
| --- | --- |
| `tenant_id` | `default` |
| `list_type` | `DENY` |
| `category` | `系统词库` |
| `reason` | `来自 sensitive-word-data 内置词库` |
| `enabled` | `true` |

导入使用 MySQL `insert ignore`，重复词会跳过，不会导致整个导入失败。

### 开发注意事项

- 不建议直接手动修改 `normalized_word`，应让实体或服务层根据 `word` 自动生成。
- 修改 `word`、`list_type`、`enabled` 后，需要触发检测引擎 reload；当前 `WordEntryService` 已在事务提交后调用 reload。
- 当前标签用逗号字符串存储，后续如果需要复杂标签查询，可以拆成 `word_tag` 子表。
- 当前没有物理外键约束到 `user_account`，但 `created_by` / `updated_by` 语义上对应 `user_account.id`。

## 4. detect_record

检测记录摘要表。当前只保存摘要，不保存用户提交的原文，避免泄露隐私。

### 字段说明

| 字段 | Java 字段 | 类型建议 | 是否必填 | 含义 |
| --- | --- | --- | --- | --- |
| `id` | `id` | `bigint` | 是 | 主键，自增 ID |
| `user_id` | `userId` | `bigint` | 否 | 发起检测的普通用户 ID，对应 `user_account.id` |
| `request_id` | `requestId` | `varchar(64)` | 是 | 单次检测请求 ID，用于排查日志 |
| `text_length` | `textLength` | `int` | 是 | 提交文本长度 |
| `contains_sensitive` | `contains` | `bit` / `tinyint` | 是 | 是否命中违禁词 |
| `hit_count` | `hitCount` | `int` | 是 | 命中数量 |
| `created_at` | `createdAt` | `datetime` | 是 | 检测时间，由实体 `@PrePersist` 写入 |

### 开发注意事项

- 当前不保存原文，也不保存完整命中详情。
- 如果后续要做“历史检测记录”，需要先确认是否允许保存原文和命中详情。
- 如果要做统计报表，可以按 `created_at`、`user_id`、`contains_sensitive` 增加索引。
- 当前没有物理外键约束到 `user_account`，但 `user_id` 语义上对应 `user_account.id`。

## 5. 后续建议表

### 5.1 audit_log

用于记录管理员对词库、用户、系统配置的操作。

建议字段：

| 字段 | 含义 |
| --- | --- |
| `id` | 主键 |
| `actor_id` | 操作人 ID |
| `actor_role` | 操作人角色 |
| `action` | 操作类型，例如 `CREATE_WORD`、`DISABLE_WORD` |
| `target_type` | 操作对象类型 |
| `target_id` | 操作对象 ID |
| `before_json` | 变更前 JSON |
| `after_json` | 变更后 JSON |
| `created_at` | 操作时间 |

### 5.2 api_key

用于后续第三方系统调用检测接口。

建议字段：

| 字段 | 含义 |
| --- | --- |
| `id` | 主键 |
| `name` | API Key 名称 |
| `key_hash` | 密钥哈希，禁止保存明文 |
| `enabled` | 是否启用 |
| `rate_limit_per_minute` | 每分钟调用限制 |
| `created_at` | 创建时间 |
| `updated_at` | 更新时间 |

