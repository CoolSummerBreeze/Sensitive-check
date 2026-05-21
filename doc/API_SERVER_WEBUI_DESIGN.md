# sensitive-word 接口服务器与 WebUI 设计文档

## 1. 背景

当前项目是 `houbb/sensitive-word` Java/Maven 敏感词检测库，核心能力集中在 `SensitiveWordBs`：

- `contains(text)`：判断是否命中违禁词。
- `findFirst(text)` / `findAll(text)`：返回命中词。
- `findAll(text, WordResultHandlers.raw())`：返回命中词、开始下标、结束下标、类型等原始结果。
- `replace(text)`：返回脱敏或修改后的文本。
- `addWord` / `removeWord`：运行时增删黑名单，无需全量初始化。
- `addWordAllow` / `removeWordAllow`：运行时增删白名单，无需全量初始化。
- `tags(word)`：查询敏感词标签。

本次目标是在保留核心库能力的基础上，新增可部署的服务端应用、管理 WebUI、用户访问 Web 页面，并对外提供文本违禁词检测接口。

## 2. 目标

### 2.1 产品目标

1. 部署成一个独立接口服务器，供其他系统通过 HTTP 调用。
2. 提供管理 WebUI，用于维护违禁词、白名单、分类、替换建议和发布状态。
3. 提供用户 Web 页面，让普通用户提交文本，查看是否包含违禁词，并获得修改后的结果。
4. 支持词库修改后快速生效，避免每次都重启服务。
5. 给后续扩展预留空间，例如标签分类、批量导入、审核流、接口鉴权、租户隔离。

### 2.2 非目标

第一阶段不重写敏感词算法，不把 Java 核心迁移到前端，也不把前端检测作为安全边界。最终判定必须以服务端接口结果为准。

## 3. 需求确认点

以下内容已按当前讨论结果确认，后续实现以本表为基准：

| 问题 | 推荐默认方案 |
| --- | --- |
| 部署形态 | 新增 Spring Boot 服务应用，保留原核心库 |
| 管理端权限 | 管理员独立注册、登录，账号写入数据库，密码加密保存 |
| 用户端权限 | 普通用户独立注册、登录，账号写入数据库，密码加密保存 |
| 数据库 | MySQL 8.x |
| 前端技术 | Vue 3 + Vite + Element Plus |
| 检测返回 | 同时返回 `contains`、命中列表、替换后文本、建议文本 |
| 修改结果 | 第一阶段按词库配置的 `replacement` 替换；未配置时使用 `*` |
| 词库生效 | 管理端变更数据库后同步更新内存 Trie |
| 对外接口鉴权 | 先使用注册登录后的用户 Token；后续可扩展 API Key |
| 用户 Web 是否登录 | 需要普通用户登录 |
| 是否多租户 | 第一阶段单租户，表结构预留 `tenant_id` |
| 部署目标 | 先完成可本地测试的功能，部署方案后续再细化 |

## 4. 总体架构

推荐采用“核心库 + 服务应用 + 前端静态资源”的方式：

```text
sensitive-word/
  sensitive-word-core          当前核心库能力，包名保持不变
  sensitive-word-server        新增 Spring Boot 服务端
  sensitive-word-web           新增管理端和用户端前端
```

如果希望改动最小，也可以先不拆 Maven 多模块，而是在当前项目中新增 `server` 目录作为独立 Spring Boot 工程，依赖当前核心库源码或打包后的 jar。长期建议拆成 Maven 多模块。

运行时链路：

```text
管理 WebUI -> 管理 API -> 数据库 -> WordManagerService -> SensitiveWordBs 内存词库

用户 Web/第三方系统 -> 检测 API -> SensitiveWordService -> SensitiveWordBs -> 检测结果
```

核心设计原则：

- `SensitiveWordBs` 只负责高性能检测，不直接感知数据库和 Web。
- 词库持久化在数据库，服务启动时全量加载。
- 单词增删改后，数据库事务成功再更新内存 Trie。
- 对外检测接口只读，不直接访问管理表写逻辑。

## 5. 模块设计

### 5.1 sensitive-word-server

后端建议包结构：

```text
com.github.houbb.sensitive.word.server
  config/          Spring 配置、鉴权、跨域、限流
  controller/      REST API
  service/         业务服务
  repository/      数据访问
  domain/          实体模型
  dto/             请求与响应对象
  engine/          SensitiveWordBs 封装和热更新
  audit/           操作日志
  auth/            注册、登录、密码加密、Token 校验
```

核心服务：

- `SensitiveWordEngine`：封装 `SensitiveWordBs`，提供检测、增删黑名单、增删白名单、重建词库。
- `WordEntryService`：管理违禁词和白名单的 CRUD、批量导入、启停用。
- `DetectionService`：组织检测结果，生成替换后文本和修改建议。
- `AuthService`：普通用户和管理员注册登录、密码校验、Token 签发。
- `ApiKeyService`：后续第三方系统接入时扩展 API Key 校验。
- `AuditLogService`：记录管理端变更。

### 5.2 管理 WebUI

主要页面：

1. 管理员注册页。
2. 管理员登录页。
3. 词库列表：搜索、筛选、分页、启用/禁用。
4. 新增/编辑词条：词、类型、分类、标签、替换建议、匹配模式、备注。
5. 白名单管理：维护不应被误杀的词。
6. 批量导入：粘贴文本、上传 CSV/Excel、导入预览、错误行提示。
7. 检测调试台：输入文本，实时调用检测 API，展示命中详情。
8. 操作日志：记录谁在何时新增、修改、删除了哪些词。
9. 用户管理：查看普通用户、启用/禁用账号。
10. API Key 管理：后续第三方系统接入时再实现。

### 5.3 用户 Web

用户 Web 面向普通用户，不展示管理能力。用户必须注册登录后才能访问检测页。

1. 用户注册页。
2. 用户登录页。
3. 文本检测页：
   - 文本输入框。
   - 检测按钮。
   - 检测结果区域：是否通过、命中词数量、命中位置。
   - 修改结果区域：展示替换或建议后的文本。
   - 命中详情：违禁词、分类、建议替换、原因说明。

第一阶段可以与管理端放在同一个前端项目内，通过路由区分，但入口和权限必须隔离：

- `/admin/login`：管理员登录。
- `/admin/register`：管理员注册。
- `/admin/*`：管理后台，需要管理员登录。
- `/login`：普通用户登录。
- `/register`：普通用户注册。
- `/check`：用户检测页，需要普通用户登录。

账号底层推荐使用同一张 `user_account` 表，通过 `role` 区分 `ADMIN` / `USER`。真正的权限判断以后端角色为准，前端路由守卫只做体验层拦截。

## 6. 数据模型

当前实际落地的数据库表结构和字段含义见 [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md)。本节保留设计视角说明。

### 6.1 user_account

普通用户和管理员账号统一存储，通过 `role` 区分。密码必须使用 BCrypt、Argon2 或 PBKDF2 等安全算法加密保存，禁止明文保存。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| username | varchar(64) | 用户名，唯一 |
| password_hash | varchar(255) | 加密后的密码 |
| role | varchar(16) | `USER` / `ADMIN` |
| enabled | tinyint | 是否启用 |
| last_login_at | datetime | 最后登录时间 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

唯一索引：

```text
uk_user_account_username(username)
```

说明：

- `/register` 默认注册 `USER`。
- `/admin/register` 默认注册 `ADMIN`。
- 开发阶段可以开放管理员注册，方便本地测试；生产前建议改成初始化管理员或邀请码注册。

### 6.2 word_entry

违禁词和白名单统一存储，使用 `list_type` 区分。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| tenant_id | varchar(64) | 租户 ID，第一阶段默认 `default` |
| word | varchar(255) | 词条原文 |
| normalized_word | varchar(255) | 归一化后词条，用于去重和查询 |
| list_type | varchar(16) | `DENY` / `ALLOW` |
| category | varchar(64) | 分类，例如政治、广告、辱骂 |
| tags | varchar(512) | 标签，逗号分隔或 JSON |
| replacement | varchar(255) | 建议替换词 |
| reason | varchar(512) | 命中说明 |
| enabled | tinyint | 是否启用 |
| created_by | bigint | 创建人 ID |
| updated_by | bigint | 更新人 ID |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

唯一索引：

```text
uk_word_entry_tenant_type_word(tenant_id, list_type, normalized_word)
```

### 6.3 audit_log

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| actor_id | bigint | 操作人 ID |
| actor_role | varchar(16) | 操作人角色 |
| action | varchar(64) | 操作类型 |
| target_type | varchar(64) | 操作对象类型 |
| target_id | bigint | 操作对象 ID |
| before_json | text | 变更前 |
| after_json | text | 变更后 |
| created_at | datetime | 操作时间 |

### 6.4 detect_record

用户检测记录。MVP 建议只保存摘要，不保存原文，避免隐私风险；如果后续需要“历史检测记录”，再明确提示用户并保存原文。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| user_id | bigint | 普通用户 ID |
| request_id | varchar(64) | 请求 ID |
| text_length | int | 文本长度 |
| contains | tinyint | 是否命中 |
| hit_count | int | 命中数量 |
| created_at | datetime | 检测时间 |

### 6.5 api_key

API Key 作为后续第三方系统接入能力，MVP 可以先不做，保留设计。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| name | varchar(64) | 名称 |
| key_hash | varchar(255) | 密钥哈希 |
| enabled | tinyint | 是否启用 |
| rate_limit_per_minute | int | 每分钟限制 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

## 7. API 设计

### 7.1 认证接口

普通用户：

```text
POST /api/auth/register
POST /api/auth/login
POST /api/auth/logout
GET  /api/auth/me
```

管理员：

```text
POST /api/admin/auth/register
POST /api/admin/auth/login
POST /api/admin/auth/logout
GET  /api/admin/auth/me
```

注册请求：

```json
{
  "username": "demo",
  "password": "password"
}
```

登录响应：

```json
{
  "token": "jwt-token",
  "user": {
    "id": 1,
    "username": "demo",
    "role": "USER"
  }
}
```

说明：

- 普通用户登录得到 `USER` 权限，只能访问用户检测接口和用户页面。
- 管理员登录得到 `ADMIN` 权限，可以访问管理接口。
- 前后端都要区分入口，但真正的权限判断以后端角色为准。

### 7.2 用户检测接口

`POST /api/v1/detect`

需要普通用户登录，使用 `Authorization: Bearer <token>`。

请求：

```json
{
  "text": "需要检测的文本",
  "replaceMode": "SUGGESTION",
  "includeDetails": true
}
```

字段说明：

- `text`：必填，最大长度建议默认 10000 字。
- `replaceMode`：
  - `MASK`：统一用 `*` 替换。
  - `SUGGESTION`：优先使用词条配置的 `replacement`，没有配置则用 `*`。
  - `NONE`：只检测不替换。
- `includeDetails`：是否返回命中详情。

响应：

```json
{
  "contains": true,
  "originalText": "需要检测的文本",
  "modifiedText": "需要检测的文本",
  "hitCount": 1,
  "hits": [
    {
      "word": "违禁词",
      "startIndex": 2,
      "endIndex": 5,
      "type": "WORD",
      "category": "广告",
      "tags": ["推广"],
      "replacement": "替换词",
      "reason": "命中广告词库"
    }
  ],
  "requestId": "uuid"
}
```

### 7.3 批量检测接口

`POST /api/v1/detect/batch`

用于登录用户或后续第三方系统批量处理，限制单次条数和总字符数。

### 7.4 管理接口

管理接口统一使用 `/api/admin/*`，需要登录态或管理员 Token。

```text
GET    /api/admin/words
POST   /api/admin/words
PUT    /api/admin/words/{id}
DELETE /api/admin/words/{id}
POST   /api/admin/words/import
POST   /api/admin/words/{id}/enable
POST   /api/admin/words/{id}/disable

GET    /api/admin/allow-words
POST   /api/admin/allow-words
PUT    /api/admin/allow-words/{id}
DELETE /api/admin/allow-words/{id}

POST   /api/admin/engine/reload
GET    /api/admin/engine/status

GET    /api/admin/audit-logs
GET    /api/admin/users
POST   /api/admin/users/{id}/enable
POST   /api/admin/users/{id}/disable

GET    /api/admin/api-keys
POST   /api/admin/api-keys
POST   /api/admin/api-keys/{id}/disable
```

API Key 管理接口作为后续第三方系统接入能力，MVP 可以先保留路由设计，不实现页面。

## 8. 检测与修改逻辑

### 8.1 初始化

服务启动时：

1. 从数据库读取 `enabled = true` 的 `DENY` 词条。
2. 从数据库读取 `enabled = true` 的 `ALLOW` 词条。
3. 构造 `SensitiveWordBs`：

```java
SensitiveWordBs.newInstance()
    .wordDeny(() -> denyWords)
    .wordAllow(() -> allowWords)
    .init();
```

### 8.2 热更新

新增启用的黑名单词：

1. 插入数据库。
2. 事务提交成功。
3. 调用 `sensitiveWordBs.addWord(word)`。

删除或禁用黑名单词：

1. 更新数据库。
2. 事务提交成功。
3. 调用 `sensitiveWordBs.removeWord(word)`。

白名单同理使用 `addWordAllow` / `removeWordAllow`。

### 8.3 修改结果

第一阶段建议不用改核心库替换策略，而是在服务层根据 `findAll(raw)` 的命中区间自行生成 `modifiedText`：

1. 调用 `findAll(text, WordResultHandlers.raw())` 获取命中区间。
2. 根据命中词查询数据库里的 `replacement`。
3. 从后往前替换文本，避免下标偏移。
4. 未配置 `replacement` 时，按原词长度生成 `*`。

这样可以支持“不同违禁词替换成不同建议词”，也不会侵入核心算法。

## 9. 权限与安全

1. 管理端必须登录。
2. 用户端必须注册登录后才能检测。
3. 普通用户和管理员入口不同，后端按角色校验权限。
4. 检测文本可能包含用户隐私，默认不落库；如需审计，只记录请求 ID、长度、命中数量和调用方。
5. 用户密码必须加密保存，推荐 BCrypt。
6. 管理操作记录审计日志。
7. 对用户检测接口做登录态限流，避免被刷。
8. API Key 作为后续第三方系统接入能力，若实现则只保存哈希，不保存明文。

## 10. 部署设计

开发阶段优先保证本地可运行、可测试。部署方案等功能稳定后再细化。

推荐本地开发形态：

```text
Vue dev server
  /admin/login
  /admin/register
  /admin/*
  /login
  /register
  /check

Spring Boot server
  /api/*

MySQL local/dev
```

后续生产部署可考虑：

```text
Nginx
  /admin  -> 前端静态资源
  /login  -> 前端静态资源
  /register -> 前端静态资源
  /check  -> 前端静态资源
  /api    -> Spring Boot server

Spring Boot server
  MySQL
  Redis 可选，用于限流和缓存
```

环境变量：

```text
SERVER_PORT=8080
DB_URL=jdbc:mysql://...
DB_USERNAME=...
DB_PASSWORD=...
JWT_SECRET=...
```

后续 Docker Compose 可以包含：

- `sensitive-word-server`
- `mysql`
- `nginx`

## 11. 里程碑

### 阶段一：MVP

- Spring Boot 服务可启动。
- 数据库表初始化。
- 普通用户注册、登录、访问 `/check`。
- 管理员注册、登录、访问 `/admin/*`。
- 密码加密保存。
- 管理端支持词条 CRUD，并可配置建议替换词。
- 用户端支持文本检测，命中词优先使用建议替换词，否则使用星号。
- 登录后的 `/api/v1/detect` 可用。
- 词库变更后热更新。

### 阶段二：生产增强

- 批量导入导出。
- 用户检测记录摘要。
- 登录态限流。
- 操作日志。
- 检测调试台。
- API Key 管理和限流。
- Docker Compose 部署。

### 阶段三：高级能力

- 多租户。
- 词库版本发布与回滚。
- 审核流。
- 分类统计和命中报表。
- 灰度发布词库。

## 12. 风险与处理

| 风险 | 处理 |
| --- | --- |
| 词库热更新与数据库不一致 | 数据库事务提交后再更新内存；失败时触发全量 reload |
| 大文本检测耗时 | 限制文本长度，批量接口限制总字符数 |
| 命中区间替换错位 | 从后往前替换，并补充单测覆盖多命中、重叠命中 |
| 管理误删词条 | 软删除或禁用优先，审计日志记录变更 |
| 用户隐私泄露 | 默认不保存原文，只保存统计信息 |
| 前端词库暴露 | 用户端只调用后端，不下发完整词库 |
| 管理员注册被滥用 | 开发阶段开放，生产前改成邀请码或初始化管理员 |

## 13. 待确认问题

1. 管理员注册在开发阶段可以开放；生产阶段是否改成邀请码或仅初始化超级管理员？
2. 普通用户是否需要查看自己的历史检测记录？如果需要，是否允许保存原文？
3. 管理员是否可以查看普通用户列表和检测统计？
4. 是否需要区分“违禁词分类”和“标签”，还是只保留一个分类字段即可？
5. 批量导入词库第一版需要支持 Excel，还是 CSV/文本粘贴即可？
