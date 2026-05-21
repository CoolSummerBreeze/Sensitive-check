# Agent 开发任务拆分

## 主线程提示词

你是本项目的主线程/集成负责人。目标是基于现有 `sensitive-word` Java 核心库，新增一个本地可运行的 Spring Boot + MySQL 接口服务器，以及 Vue 3 WebUI。详细需求以 `doc/API_SERVER_WEBUI_DESIGN.md` 为准。

你的职责：

1. 维护整体架构、目录结构、接口契约和数据库模型。
2. 只在必要时修改共享文件，例如根 `pom.xml`、模块 `pom.xml`、全局配置、路由入口。
3. 给子 agent 分配互不重叠的文件所有权。
4. 集成各 agent 的代码，解决编译、接口不一致和跨模块冲突。
5. 最后运行能运行的测试或构建命令，并报告无法验证的原因。

工程原则：

- 不改核心敏感词算法，服务端通过 `SensitiveWordBs` 封装调用。
- 管理端和普通用户端登录入口必须分开。
- 密码必须加密保存。
- 违禁词命中后优先使用词条 `replacement`，没有配置时用星号。
- 默认本地开发可测试，部署方案后续再完善。

## Agent 1：后端认证模块

你负责后端认证模块。你不是独自在代码库中工作，可能有其他 agent 同时修改其他目录；不要回退或覆盖别人的改动。

只修改这些路径：

```text
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/auth/
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/config/
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/domain/UserAccount.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/repository/UserAccountRepository.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/controller/AuthController.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/controller/AdminAuthController.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/dto/auth/
```

任务：

1. 实现普通用户注册、登录、获取当前用户。
2. 实现管理员注册、登录、获取当前管理员。
3. 使用 BCrypt 加密密码。
4. 使用 JWT 或等价 Token 机制。
5. 区分 `USER` / `ADMIN` 角色。
6. 提供可复用的权限校验工具，供其他 controller 检查当前角色。

接口：

```text
POST /api/auth/register
POST /api/auth/login
GET  /api/auth/me

POST /api/admin/auth/register
POST /api/admin/auth/login
GET  /api/admin/auth/me
```

完成后说明：

- 改了哪些文件。
- 注册登录如何调用。
- 是否需要主线程补充依赖或配置。

## Agent 2：后端词库管理模块

你负责后端词库管理模块。你不是独自在代码库中工作，可能有其他 agent 同时修改其他目录；不要回退或覆盖别人的改动。

只修改这些路径：

```text
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/domain/WordEntry.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/repository/WordEntryRepository.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/service/WordEntryService.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/controller/AdminWordController.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/dto/word/
```

任务：

1. 实现违禁词 CRUD。
2. 实现白名单 CRUD。
3. 字段包含 `word`、`listType`、`category`、`tags`、`replacement`、`reason`、`enabled`。
4. 支持启用、禁用。
5. 仅允许管理员访问。
6. 服务层为检测引擎提供查询启用黑名单和白名单的方法。

接口：

```text
GET    /api/admin/words
POST   /api/admin/words
PUT    /api/admin/words/{id}
DELETE /api/admin/words/{id}
POST   /api/admin/words/{id}/enable
POST   /api/admin/words/{id}/disable

GET    /api/admin/allow-words
POST   /api/admin/allow-words
PUT    /api/admin/allow-words/{id}
DELETE /api/admin/allow-words/{id}
```

完成后说明：

- 改了哪些文件。
- CRUD 请求/响应结构。
- 是否需要主线程补充数据库迁移。

## Agent 3：后端检测引擎/API 模块

你负责后端检测引擎和用户检测 API。你不是独自在代码库中工作，可能有其他 agent 同时修改其他目录；不要回退或覆盖别人的改动。

只修改这些路径：

```text
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/engine/
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/service/DetectionService.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/controller/DetectionController.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/dto/detect/
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/domain/DetectRecord.java
sensitive-word-server/src/main/java/com/github/houbb/sensitive/word/server/repository/DetectRecordRepository.java
```

任务：

1. 封装 `SensitiveWordBs`。
2. 服务启动后从 `WordEntryService` 或 repository 加载启用词库。
3. 提供 `reload`、新增词、删除词、白名单更新等热更新入口。
4. 实现登录用户检测接口。
5. 返回 `contains`、`originalText`、`modifiedText`、`hitCount`、`hits`、`requestId`。
6. 替换逻辑：命中词有 `replacement` 则使用它，否则按命中词长度生成星号。

接口：

```text
POST /api/v1/detect
POST /api/v1/detect/batch
POST /api/admin/engine/reload
GET  /api/admin/engine/status
```

完成后说明：

- 改了哪些文件。
- 如何初始化和热更新词库。
- 替换逻辑覆盖了哪些情况。

## Agent 4：前端管理后台

你负责前端管理后台。你不是独自在代码库中工作，可能有其他 agent 同时修改其他目录；不要回退或覆盖别人的改动。

只修改这些路径：

```text
sensitive-word-web/src/views/admin/
sensitive-word-web/src/api/admin.ts
sensitive-word-web/src/router/admin.ts
sensitive-word-web/src/stores/adminAuth.ts
```

任务：

1. 实现 `/admin/register`。
2. 实现 `/admin/login`。
3. 实现 `/admin/words` 词库管理页。
4. 支持新增、编辑、删除、启用、禁用违禁词。
5. 支持配置 `replacement`。
6. 实现白名单管理的基础页面。

完成后说明：

- 改了哪些文件。
- 页面路由。
- 依赖的后端接口。

## Agent 5：前端普通用户端

你负责前端普通用户端。你不是独自在代码库中工作，可能有其他 agent 同时修改其他目录；不要回退或覆盖别人的改动。

只修改这些路径：

```text
sensitive-word-web/src/views/user/
sensitive-word-web/src/api/user.ts
sensitive-word-web/src/router/user.ts
sensitive-word-web/src/stores/userAuth.ts
```

任务：

1. 实现 `/register`。
2. 实现 `/login`。
3. 实现 `/check` 文本检测页。
4. 登录后调用 `/api/v1/detect`。
5. 展示是否命中、命中数量、命中详情、修改后文本。

完成后说明：

- 改了哪些文件。
- 页面路由。
- 依赖的后端接口。

