# Pets Me 小程序接口契约差异与开发方案

> 文档类型：shared-plan
>
> 契约状态：in_review
>
> 实现状态：partial
>
> 生效状态：pending
>
> 文档日期：2026-11-16
>
> 负责人：前端、后端
>
> 替代关系：无
>
> 目标基线：[BACKEND_API_CONTRACT_DRAFT.md](BACKEND_API_CONTRACT_DRAFT.md) v0.3
>
> 分析范围：草案中的 43 个小程序接口、`ruoyi-front` / `ruoyi-pets` 当前实现、`frontend` 当前 service、Mock 和页面消费逻辑
>
> 结论摘要：当前代码与该草案存在跨层不兼容，不能直接联调。必须先收敛响应信封、认证会话、分页、领域字段和缺失接口，再逐模块切换 Mock。

## 1. 决策与边界

### 1.1 契约决策

本次以根目录 `BACKEND_API_CONTRACT_DRAFT.md` 为唯一目标契约。它与以下旧文档或旧实现冲突时，以草案为准：

- 旧版响应信封：`{ code: number, msg, data }`、成功码 `0`。
- 旧版登录路径：`POST /auth/wechat/login`。
- 旧版游标分页：`cursor + limit`、`nextCursor`。
- 旧版宠物列表路径：`GET /pets/mine`。
- 旧版审核状态：`online`。
- 旧版排序枚举：`recommend/new/hot`。
- 旧版宠物分类字段：`species/breed`。
- 旧版投票选项配图：每个选项携带 `imageFileId/imageUrl`。

草案冻结后，应同步更新以下事实源和状态入口，避免继续存在两套正式契约：

- `AGENTS.md`
- `PRD.md`
- `BACKEND_API_CONTRACT_DRAFT.md`
- `BACKEND_API_CONTRACT_DEVELOPMENT.md`
- `frontend/AGENTS.md`
- `frontend/MASTER.md`
- `frontend/PROJECT_STATUS.md`
- `backend/AGENTS.md`
- `backend/docs/2026/pets-me-community/2026-11-12-pets-me-community-api-contract.md`
- `backend/docs/2026/pets-me-community/2026-11-12-pets-me-community-openapi.json`
- `backend/docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-openapi.json`

### 1.2 实施边界

- `ruoyi-front` 继续是小程序 API 独立进程，管理端 `ruoyi-admin` 不改认证、响应和接口前缀。
- 业务规则继续放在 `ruoyi-pets` Service，Controller 只负责参数、鉴权和响应。
- 前端页面不直接解析 `{ code, message, data }`，响应解包和字段归一化统一放在 `frontend/src/service/`。
- 本方案不删除草案未列出、但仍被其他功能使用的形象合成接口；这些接口保留，但不纳入本次 43 个接口的验收范围。

### 1.3 风险前置说明

草案中有两项安全语义需要产品或安全负责人书面确认，确认前不应直接实现为公开接口：

1. `GET /pets/{petId}/timeline` 标为可选登录访问，但当前后端要求登录，且成长记录可能包含健康、行踪等敏感信息。若保持访客访问，必须建立明确字段脱敏和宠物可见性规则。
2. `GET /community/votes/{voteId}/reasons` 标为匿名可访问，但当前后端仅在“已参与或投票已截止”后开放。草案若要求投票进行中匿名读取全部理由，可能影响投票公平性和用户预期，需确认查看门槛。

## 2. 当前实现快照

### 2.1 后端已有能力

`ruoyi-front` 已实现：

- 微信登录、手机号授权和会话校验。
- 当前用户资料读取。
- 图片上传。
- Feed、帖子详情、我的帖子、发帖、删帖、点赞。
- 发投票、投票详情、我的投票、提交投票、理由、不感兴趣。
- 当前用户宠物列表、宠物详情、创建/更新/删除宠物。
- 健康记录、时间线。
- 消息列表和已读。
- 草案未列出的形象合成接口。

后端尚未实现：

- 宠物分类树。
- 更新当前用户资料。
- 用户公开主页。
- 取消投票、删除投票。
- 宠物人气榜、获赞统计、宠物点赞。
- MBTI 题库、结果保存和历史结果。

### 2.2 前端现状

- 前端全部 Mock 开关仍为开启状态，页面尚未真实联调。
- 前端 service 已写出多数草案路径，但部分接口直接抛出“待接入”。
- `frontend/src/service/response.js` 只识别数字 `code=0` 和 `msg`，与草案的字符串 `code=OK`、`message` 不一致。
- 除 `response.js` 外，当前领域 service 没有统一调用解包函数；切到真实接口后会直接把信封交给页面。
- 前端 Feed、理由、消息等页面仍按页码分页消费。
- 我的帖子、我的投票和消息页面当前按数组消费；时间线已改为可见性与事件对象。
- 宠物编辑页提交 `categoryId/intro/avatarUrl/photos`，照片墙页还提交 `wall`；后端当前命令不接受这些字段。

### 2.3 状态定义

| 状态 | 含义 |
|---|---|
| 匹配 | 路径、方法、请求和响应主体基本符合草案 |
| 部分匹配 | 路径或能力存在，但字段、分页、鉴权或业务语义不一致 |
| 冲突 | 前后端双方均可调用，但契约定义不同，联调必然出错 |
| 缺失 | 后端没有对应接口，或前端正式实现仍直接报错 |

## 3. 跨模块阻断差异

### 3.1 响应信封

草案目标：

```json
{
  "code": "OK",
  "message": "success",
  "data": {},
  "requestId": "optional-trace-id"
}
```

失败示例：

```json
{
  "code": "VALIDATION_ERROR",
  "message": "请求参数错误",
  "details": {
    "nickname": "不能为空"
  },
  "requestId": "optional-trace-id"
}
```

当前后端 `MiniApiResponse` 使用 `int code + msg`，成功为 `0`。当前前端 service 解包器也只识别数字 `code`，且领域 service 尚未接入解包。这是全量接口的前置阻断项。

改造要求：

1. 后端将成功信封改为 `{ code: "OK", message, data, requestId? }`。
2. 所有业务异常改为稳定字符串错误码，HTTP 状态按草案返回，不使用 HTTP 200 隐藏失败。
3. 安全入口点、拒权处理器、全局异常处理共用同一信封。
4. 前端 `request` 仍只负责 HTTP 传输和 401 处理；领域 service 统一通过解包器校验 `code`，只向页面返回 `data`。
5. 错误对象至少保留 `businessCode/statusCode/details/requestId/response`，供页面做可恢复提示。

### 3.2 错误码

草案要求的错误码映射如下：

| 草案错误码 | HTTP | 当前后端近似值 | 处理 |
|---|---:|---:|---|
| `AUTH_EXPIRED` | 401 | `1002`、`1101` | 统一为 `AUTH_EXPIRED` |
| `FORBIDDEN` | 403 | `1201`、`4003` | 对外统一 `FORBIDDEN`，可通过 `details.reason` 细化 |
| `VALIDATION_ERROR` | 400 | `1001`、`2004`、`3004`、`3005` | 统一为 `VALIDATION_ERROR` |
| `PROFILE_NOT_FOUND` | 404 | 无 | 新增 |
| `POST_NOT_FOUND` | 404 | `2002` | 统一 |
| `VOTE_NOT_FOUND` | 404 | `3001` | 统一 |
| `VOTE_ALREADY_SUBMITTED` | 409 | `3003` | 统一 |
| `VOTE_NOT_SELECTED` | 409 | 无 | 新增 |
| `INVALID_OPTION` | 400 | `3004` | 统一 |
| `PET_NOT_FOUND` | 404 | `4001` | 统一 |
| `PET_LIMIT` | 409 | `4002` | 统一 |
| `INVALID_PERIOD` | 400 | 无 | 新增 |

内部数值码可保留用于日志或管理端，但不得再直接暴露为小程序业务错误码。

### 3.3 认证会话

草案目标：

- 登录和数据会话响应的 `data` 都必须是 `{ token, user }`。
- 所有接口的 Token 通过 `Authorization: Bearer <token>` 传递。
- 公开接口可匿名访问，但携带有效 Token 时返回个性化状态。

当前后端：

- 登录路径是 `POST /api/v1/auth/wechat/login`，草案是 `POST /api/v1/auth/login`。
- 登录响应只有 `token/tokenType/expiresIn/phoneBound`，没有 `user`。
- 会话响应只有 `valid/phoneBound/expiresAt`，没有 `token/user`。

改造建议：

- Controller 对外路径和响应按草案修改。
- 登录成功后复用 `ProfileService.getUser(userId)` 组装 `UserProfile`。
- `/auth/session` 返回当前 token 和当前用户资料；不要签发第二个 token。
- 保留 `EXPIRES-IN` 响应头不会破坏草案，但不能替代响应体。

### 3.4 分页

草案统一页码分页：

```json
{
  "list": [],
  "page": 1,
  "pageSize": 10,
  "total": 0,
  "hasMore": false
}
```

当前后端统一游标分页：

```json
{
  "list": [],
  "nextCursor": "",
  "hasMore": false
}
```

草案和当前代码在默认值上也不同：草案默认 `pageSize=10`，后端 `limit` 默认 `20`。

改造要求：

- 需要页码分页的接口：Feed、投票理由。
- 草案定义为数组的接口：我的帖子、我的投票、消息。前端当前按数组消费。
- 页码分页必须提供稳定排序和唯一次序键，例如 Feed 的推荐分加 `postId`、理由的 `createdAt` 加 `id`。
- `total` 需要新增计数查询；Feed 推荐流的计数和排序必须使用同一过滤条件。
- 若数据量增大后拟恢复游标分页，必须先修改草案并由前后端共同评审，不能在实现中私下游标化。

### 3.5 时间、ID 和枚举

- ID：草案要求所有响应 ID 为字符串；当前响应已基本使用字符串。后端内部可继续 `Long`。
- 时间点：后端 `OffsetDateTime` 使用 `Asia/Shanghai`，与草案 ISO 8601 时区格式一致。
- 纯日期：后端 `LocalDate` 与草案 `YYYY-MM-DD` 一致。
- 审核状态：草案使用 `draft/pending/published/rejected`，当前数据库和代码使用 `pending/online/offline/rejected`。建议只在 API 边界把内部 `online` 映射为 `published`，待业务确认后再决定是否迁移数据库枚举。
- Feed 排序：草案为 `recommended/latest/hot`，当前 service 接受 `recommend/new/hot` 并做别名转换。对外应以草案为准。
- 投票理由：草案允许空字符串，当前后端 `@NotBlank` 和 Service 均拒绝空理由。必须改为允许空字符串，并统一数据库约束。

## 4. 接口差异矩阵

相对路径均省略 `VITE_API_BASE_URL` 中的 `/api/v1`。

| # | 方法 | 草案路径 | 当前状态 | 主要差异 |
|---:|---|---|---|---|
| 1 | POST | `/auth/login` | 冲突 | 后端路径为 `/auth/wechat/login`；响应缺 `user` |
| 2 | GET | `/auth/session` | 冲突 | 响应缺 `token/user` |
| 3 | GET | `/users/me` | 部分匹配 | 缺昵称长度约束外的性别、可见性、生日和完整统计 |
| 4 | PATCH | `/users/me` | 缺失 | 后端未实现 |
| 5 | GET | `/users/{userId}/profile` | 缺失 | 后端未实现 |
| 6 | POST | `/media/images` | 部分匹配 | 路径匹配；需统一信封；后端自行读取尺寸，忽略客户端尺寸但不影响主体 |
| 7 | GET | `/pet-categories` | 缺失 | 后端未实现，前端正式模式直接报未接入 |
| 8 | GET | `/community/feed` | 冲突 | 页码/游标、`contentType`、`query/search`、排序枚举和响应对象不一致 |
| 9 | GET | `/community/posts/{postId}` | 部分匹配 | `categoryL1Id/linkedPet/images` 字段不一致 |
| 10 | GET | `/community/posts/mine` | 冲突 | 草案数组，后端返回游标分页 |
| 11 | POST | `/community/posts` | 冲突 | 草案 `petCategoryL1Id + images[]`，后端 `petSpecies + images[].fileId` |
| 12 | DELETE | `/community/posts/{postId}` | 部分匹配 | 路径已存在；响应应返回 `{ id }` |
| 13 | POST | `/community/posts/{postId}/like` | 部分匹配 | 主体匹配，需统一信封和错误码 |
| 14 | DELETE | `/community/posts/{postId}/like` | 部分匹配 | 主体匹配，需统一信封和错误码 |
| 15 | POST | `/community/votes` | 冲突 | 草案选项为 `string[]` 且有顶层 `images[]`，后端为对象数组且图片挂在选项 |
| 16 | GET | `/community/votes/{voteId}` | 部分匹配 | 缺 `vote.images/categoryL1Id`，理由摘要和对象层级需统一 |
| 17 | GET | `/community/votes/mine` | 冲突 | 草案数组，后端返回游标分页 |
| 18 | POST | `/community/votes/{voteId}/participate` | 冲突 | 草案允许空理由，后端强制非空 |
| 19 | DELETE | `/community/votes/{voteId}/participate` | 缺失 | 后端未实现 |
| 20 | GET | `/community/votes/{voteId}/reasons` | 冲突 | 页码/游标不一致，访问门槛待确认 |
| 21 | POST | `/community/votes/{voteId}/dismiss` | 部分匹配 | 主体匹配，需统一信封 |
| 22 | DELETE | `/community/votes/{voteId}` | 缺失 | 后端未实现 |
| 23 | GET | `/pets` | 冲突 | 后端为 `/pets/mine`；前端真实请求被标记为匿名 |
| 24 | GET | `/pets/{petId}` | 部分匹配 | 缺 owner/category/intro/photos/wall/mbti 等主体字段 |
| 25 | POST | `/pets` | 冲突 | 后端要求 `species/breed`，前端提交 `categoryId/intro/avatarUrl/photos` |
| 26 | PUT | `/pets/{petId}` | 冲突 | 同上；照片墙部分更新会被静默忽略 |
| 27 | DELETE | `/pets/{petId}` | 部分匹配 | 路径存在；响应应为 `{ id }` |
| 28 | GET | `/pets/{petId}/care-records` | 部分匹配 | 主字段匹配；`productName` 空值语义不同 |
| 29 | POST | `/pets/{petId}/care-records` | 冲突 | 草案允许 `happenedAt=''`，后端要求合法日期 |
| 30 | DELETE | `/pets/{petId}/care-records/{recordId}` | 缺失 | 删除来源事项时同步移除时间线投影 |
| 31 | GET | `/pets/{petId}/timeline` | 冲突 | 草案返回可见性和事件对象，后端登录/游标分页/数组；安全模型待确认 |
| 32 | POST | `/pets/{petId}/timeline` | 缺失 | 后端未实现 |
| 33 | PUT | `/pets/{petId}/timeline/{timelineId}` | 缺失 | 后端未实现，自动来源记录需同步来源字段 |
| 34 | DELETE | `/pets/{petId}/timeline/{timelineId}` | 缺失 | 后端未实现，仅手动记录允许删除 |
| 35 | PUT | `/pets/{petId}/timeline/visibility` | 缺失 | 后端未实现 |
| 36 | GET | `/rankings/pets` | 缺失 | 后端未实现 |
| 37 | GET | `/pets/{petId}/popularity` | 缺失 | 后端未实现 |
| 38 | PUT | `/pets/{petId}/like` | 缺失 | 后端未实现 |
| 39 | GET | `/mbti/questions` | 缺失 | 后端未实现 |
| 40 | POST | `/pets/{petId}/mbti-results` | 缺失 | 后端未实现 |
| 41 | GET | `/pets/{petId}/mbti-results` | 缺失 | 后端未实现 |
| 42 | GET | `/messages` | 冲突 | 草案数组，后端游标分页；缺 `targetType/targetId` |
| 43 | POST | `/messages/read` | 部分匹配 | 主体匹配，需统一信封 |

统计结果：

- 完全匹配：0。
- 部分匹配：12。
- 冲突：16。
- 缺失：11。

“完全匹配为 0”的主要原因是全局响应信封尚未统一；即使路径和字段大致一致的接口，也不能直接按草案联调。

## 5. 领域详细改造

### 5.1 用户与认证

#### 数据模型

`pm_user_profile` 当前只有昵称、头像、简介和三项统计，草案还要求：

- `gender`
- `isGenderVisible`
- `birthday`
- `stats.followerCount`

建议新增数据库字段：

```text
gender TINYINT NOT NULL DEFAULT 0
is_gender_visible TINYINT(1) NOT NULL DEFAULT 0
birthday DATE NULL
pet_count INT UNSIGNED NOT NULL DEFAULT 0
```

`followerCount` 当前没有关注关系表。前端“伙伴”计数语义仍待确认。按草案字段名输出时，可先返回 `0`，但不能用宠物数量冒充关注者；若要稳定展示，应确认是关注数还是新增 `petCount`。

#### 接口改造

- 新增 `PATCH /users/me`，严格校验昵称 1 至 20 字符、性别 `0/1/2`、`gender=0` 时 `isGenderVisible=false`、简介最多 60 字符、生日为空或合法日期。
- 新增 `GET /users/{userId}/profile`，返回公开资料、最多 3 只公开宠物、最多 8 条公开帖子和最多 8 条公开投票。
- 公开主页请求携带 Token 时，帖子 `isLiked` 和投票 `hasVoted` 必须按访问者计算；匿名时固定为 `false`。
- 更新资料必须刷新认证用户相关缓存或确保 `/auth/session` 下次读取到最新资料。

### 5.2 媒体

草案主体路径和后端实现一致。后端应以服务端读取的图片宽高、MIME 和大小为准，客户端 `width/height` 只能作为辅助提示。

需要统一：

- 上传成功信封改为草案格式。
- `status` 的正式枚举写回草案。当前后端返回 `temporary`，发布后变 `published`；草案当前写“Mock 为 published、正式枚举待确认”，应删除歧义。
- 前端发帖、投票、宠物保存统一发送 `fileId` 关联，完整 `MediaFile` 可以继续用于页面预览，但后端不得信任客户端 `url/size/status`。

### 5.3 宠物分类

这是当前最大的数据模型缺口。草案要求一、二级动态分类树，宠物使用 `categoryId`，并输出 `{ id, name, firstLevel }`；当前后端和数据库只有 `species + breed`。

建议新增：

```text
pm_pet_category
  id VARCHAR(64) PK
  parent_id VARCHAR(64) NULL
  level TINYINT
  code VARCHAR(32)
  name VARCHAR(64)
  aliases JSON
  enabled TINYINT(1)
  sort_order INT
  created_at/updated_at
```

`pets`、`posts` 增加可空 `category_id`，`votes` 可通过关联 `posts.category_id` 获取一级分类。现有 `species/breed` 可保留为管理或搜索冗余，但不能再作为 MVP 客户端分类契约。

接口要求：

- `GET /pet-categories` 返回完整树，包括停用分类，由前端过滤。
- 创建/更新宠物时校验 `categoryId` 存在、启用的二级分类，且父分类也启用。
- 帖子/投票返回 `categoryL1Id`，关联宠物时从宠物分类推导，未关联时由请求显式传入。
- MBTI 仅允许一级分类 `cat/dog`。

### 5.4 Feed、帖子与投票

#### Post 字段映射

| 草案字段 | 当前后端 | 处理 |
|---|---|---|
| `categoryL1Id` | `species` | 新增分类模型后改为真实一级分类 ID |
| `linkedPet` | `pet` | 响应重命名，并补 `categoryId/category` |
| `images[].id` | `images[].fileId` | 对外统一 `id`，同时可保留 `fileId` 兼容过渡 |
| `reviewStatus=published` | `online` | API 边界映射 |
| `body/tags` | 无 | 数据库和 DTO 需新增，或经评审明确首期不返回；不能继续依赖 Mock 专用字段 |

Feed 查询：

- 增加 `contentType` 服务端过滤，不能依赖前端拿混合分页后再过滤。
- 参数改为 `page/pageSize/query`，排序使用 `recommended/latest/hot`。
- 返回 `PageResult<Post | VotePost>`。
- 推荐流继续过滤本人已投、已 dismiss、已截止投票以及不可见内容。
- 匿名请求不返回个性化状态；有效 Token 请求返回个性化状态。

发帖：

- 请求字段改为 `content/images/petId/petCategoryL1Id`。
- 图片以 `fileId` 校验归属和状态。
- `petId` 非空时必须属于当前用户且可见性有效。
- 响应完整 `Post`，创建后审核状态按实际流程返回，信息流只返回公开内容。

投票：

- 请求选项改为 `string[]`，顶层增加 `images: MediaFile[]`。
- 当前 `vote_options.image_file_id/image_url` 与草案不一致。建议新增 `vote_images` 关联表或在 `votes` 下保存媒体关联；选项只保留 `id/text/voteCount`。
- `images` 上限 3 张，逐项校验当前用户所有权。
- 理由改为允许空字符串，数据库列需允许空值或空串。
- 新增 `DELETE /community/votes/{voteId}/participate`，并明确截止后是否允许取消。
- 新增 `DELETE /community/votes/{voteId}`，仅发起人可删除，投票、选票、媒体关联、消息和统计在同一事务处理。

### 5.5 宠物档案与照片墙

草案 `PetSummary/PetDetail` 远大于当前 `PetProfile`。当前数据库缺：

- `category_id`
- `intro`
- 多张照片
- 照片墙配置
- 最新 MBTI 摘要
- 主用户 `owner`

建议新增：

```text
pet_photos
  id BIGINT PK
  pet_id BIGINT
  media_file_id BIGINT
  url/width/height
  sort_order
  created_at

pet_photo_walls
  pet_id BIGINT PK
  layout_id VARCHAR(32)
  mode VARCHAR(16)
  photo_ids JSON
  single_photo_id VARCHAR(64)
  gap INT
  updated_at
```

`pets` 增加 `category_id`、`intro`。`avatarUrl` 必须对应照片集合中的可用图片。

接口改造：

- `GET /pets` 改为草案路径，并强制登录。
- `POST /pets`、`PUT /pets/{petId}` 使用草案命令字段，事务内处理照片增删和墙配置。
- 照片墙页面允许部分更新，但 `PUT` 完整替换语义与草案冲突。若坚持 `PUT`，前端必须发送创建接口全部字段；更合理的方案是草案改为 `PATCH`，或新增独立 `/pets/{petId}/wall`。
- 删除宠物时，明确保留已发布帖子和投票并清空 `petId`，还是连同内容删除。当前后端只清空帖子 `petId`，不处理投票展示字段。

### 5.6 健康与时间线

- 新增健康记录的 `happenedAt` 必须为合法日期。草案允许空字符串，与后端 `LocalDate` 和数据库 `NOT NULL` 冲突，应修改草案为必填日期。
- `productName` 建议统一为空字符串，不使用 `null`，避免前端模板出现 `undefined`。
- 后端可按草案额外返回 `nextDueAt`，但必须在草案 schema 中登记。
- 时间线按草案返回 `{ petId, visibility, events }`，并支持主人新增、编辑、删除手动记录和切换可见性；当前后端仍是登录后游标分页数组，需要统一响应模型。
- 自动照顾记录必须在时间线保留 `origin/careType/sourceId`，删除必须回到来源照顾记录页处理；服务端不得允许通过时间线接口直接删除来源事项。
- 私密时间线必须在服务端过滤 `events`，不能仅依赖前端隐藏；访客响应可保留 `visibility` 和空事件数组，以展示无权限状态。
- 时间线事件编辑发生时间后需按 `occurredAt + createdAt + id` 稳定排序；时区统一 `Asia/Shanghai`。

### 5.7 榜单、人气与宠物点赞

当前没有对应表和接口，前端仅有 Mock。需要新增：

- `pet_likes`：用户对宠物点赞关系，唯一键 `(pet_id, user_id)`。
- `pet_weekly_stats`：按周、宠物聚合获赞数和快照。
- `pet_ranking_snapshots`：按周期、一级分类、宠物保存已发布榜单名次和获赞数。

接口规则：

- `PUT /pets/{petId}/like` 必须幂等。
- 榜单发布后固定名次和票数，不随实时点赞变化。
- 同分名次规则、周/月结算时区、发布任务时间和匿名用户 `myPets=[]` 必须写入正式契约。
- 详情接口的 `weeklyRank` 从已发布快照读取，不是实时重算。

### 5.8 MBTI

当前只有前端题库、计分和 Mock。需新增：

- `mbti_questions`：物种、维度、题干、两个选项、决胜题标记、版本、启用状态。
- `pet_mbti_results`：宠物、用户、测试时分类、完整结果 JSON、创建时间。

接口要求：

- `GET /mbti/questions?species=cat|dog` 必须登录；只返回启用且版本一致的题目。
- 保存结果仅限宠物主人，且宠物一级分类必须为 `cat/dog`。
- 结果由前端计算还是后端复核需要确定。以当前草案为准可接收完整 `result`，但后端至少校验 `bitKey/typeCode` 与 `questionSnapshot/answers` 的结构和版本，防止任意伪造。
- 历史结果按时间倒序，默认当前页面只取第一项；是否限制保留数量需确定。

### 5.9 消息

- 草案列表返回 `Message[]`，当前后端返回游标分页，必须统一。
- 后端当前已存 `payload` JSON，但未映射成 `targetType/targetId`。应解析类型化 payload，输出可直接跳转的字段。
- 服务端按草案只下发 `interaction/system`，或保留 `service` 并通过 query 显式请求；不能依赖前端永久过滤。
- `POST /messages/read` 已存在，主体一致，只需统一响应信封。

## 6. 建议实施顺序

### 阶段 0：契约冻结与文档同步

1. 确认第 1.3 节两项安全规则。
2. 确认“伙伴数”的定义。
3. 确认宠物更新使用 `PUT` 全量、`PATCH` 部分，还是独立照片墙接口。
4. 确认投票取消在截止后是否允许。
5. 冻结草案后同步 OpenAPI、Mock 对照文档和前端接口登记。

### 阶段 1：全量基础契约

1. 改造统一响应信封和字符串错误码。
2. 改造登录和会话响应。
3. 前端 service 统一接入响应解包。
4. 补齐 401/403/400/404/409 的统一错误模型。

完成该阶段后，优先联调 `/users/me`、点赞、消息已读等低字段风险接口。

### 阶段 2：用户、分类与宠物主数据

1. 新增用户资料字段和公开主页。
2. 新增宠物分类表和分类接口。
3. 新增宠物照片墙表。
4. 改造宠物 CRUD 请求和响应。
5. 联调宠物编辑页、个宠页、照片墙页、公开主页宠物区。

### 阶段 3：社区内容

1. 统一 Post/Vote 响应模型和枚举映射。
2. 改造 Feed 页码分页、内容类型过滤和搜索。
3. 改造发帖、发投票请求。
4. 新增取消投票和删除投票。
5. 统一我的帖子、我的投票为数组。
6. 联调 Feed、详情、发布、删除、理由。

### 阶段 4：成长、榜单和 MBTI

1. 统一健康记录和时间线契约及隐私规则。
2. 实现榜单快照、人气统计和宠物点赞。
3. 实现 MBTI 题库与结果持久化。
4. 联调宠物详情、榜单、MBTI 和历史结果页。

### 阶段 5：消息与全量验收

1. 消息数组化并输出跳转目标。
2. 逐项关闭前端 Mock。
3. 执行后端集成测试、前端 foundation 检查和真机主流程验收。
4. 撤销或归档旧版接口契约，保留变更记录。

## 7. 前后端代码改造清单

### 7.1 后端

| 模块 | 主要文件 | 改造内容 |
|---|---|---|
| 统一响应 | `ruoyi-front/.../web/MiniApiResponse.java` | 字符串 code、message、requestId |
| 异常 | `FrontGlobalExceptionHandler`、两个 Security Handler | 统一信封和草案错误码 |
| 认证 | `WechatAuthController`、`WechatLoginResponse` | 路径、token+user、session 响应 |
| 用户 | `UserController`、`ProfileService` | PATCH、公开主页、资料字段 |
| 分类 | 新增 Controller/Service/Mapper | 一二级分类树 |
| 社区 | `CommunityController`、`CommunityService` | 页码分页、DTO、Post 映射、删除响应 |
| 投票 | `VoteController`、`VoteService` | 选项/图片契约、空理由、取消、删除 |
| 宠物 | `PetController`、`PetService` | 分类、简介、照片、墙、完整响应 |
| 榜单 | 新增模块 | 点赞、人气、周期快照 |
| MBTI | 新增模块 | 题库、结果、历史 |
| 消息 | `MessageController`、`MessageService` | 数组响应、target 字段 |
| 数据迁移 | `sql/` 新增增量脚本 | 用户资料、分类、照片、墙、投票图、榜单、MBTI |
| 测试 | `ruoyi-front/src/test`、`ruoyi-pets/src/test` | 契约测试、鉴权矩阵、分页、幂等、事务 |

### 7.2 前端

| 模块 | 主要文件 | 改造内容 |
|---|---|---|
| 响应解包 | `frontend/src/service/response.js` | 识别 `code=OK`、`message/details/requestId` |
| 领域 service | `frontend/src/service/*.js` | 所有真实请求统一解包和字段归一化 |
| 认证 | `service/auth.js` | 登录路径、token+user、session |
| 用户 | `service/auth.js`、`service/profile.js` | PATCH 和公开主页 |
| 分类 | `service/petCategory.js` | 正式 `/pet-categories` |
| Feed | `communityFeedStream.js`、`service/community.js` | 预计页码仍是草案页码；核对 `query/contentType` |
| 详情 | Post/Vote 页面 | 只消费正式字段，去掉对 Mock 专用字段的兜底依赖 |
| 宠物 | `service/pet.js`、编辑/墙页面 | `/pets` 鉴权、完整档案和增量保存 |
| 榜单/MBTI | `service/pet.js`、`service/petMbti.js` | 移除 unavailable 分支，接正式接口 |
| 消息 | `service/message.js` | 数组响应和 target 跳转 |
| Mock | `frontend/src/mock/config.js` | 按模块验收后逐项关闭 |

## 8. 验收标准

### 8.1 契约级

- 43 个接口的路径、方法、鉴权和响应主体与草案一致。
- 所有 HTTP 2xx 成功响应使用 `{ code: "OK", message, data }`。
- 指定的 12 个错误码均返回约定 HTTP 状态和字符串 code。
- 所有 ID 字段为字符串；时间点带 `+08:00`，日期为 `YYYY-MM-DD`。
- 列表响应严格按各接口定义返回数组或页码分页，不再混用游标结构。

### 8.2 鉴权与隐私级

- 匿名、有效 Token、无效 Token、无权限四类请求分别覆盖。
- `/pets`、资料更新、发布、点赞、投票、消息均强制登录。
- 公开主页不泄露私密宠物、生日可见性冲突字段或其他用户健康资料。
- 公开 Feed/详情只返回允许公开的内容。
- 时间线和投票理由的公开范围按最终安全确认执行。

### 8.3 业务一致性

- 发帖图片、投票图片、宠物照片均按 `fileId` 校验当前用户所有权。
- 重复点赞幂等；重复投票返回 `VOTE_ALREADY_SUBMITTED`。
- 取消投票正确回滚选项票数和总票数，截止规则明确。
- 删除帖子/投票/宠物的事务、关联数据和媒体清理任务可验证。
- 榜单发布内容固定，宠物实时点赞不修改已发布名次。
- MBTI 仅主人可保存，仅猫狗分类可用，历史结果倒序。

### 8.4 前端集成

- `frontend/src/mock/config.js` 中 43 个对应真实请求的开关关闭后，页面主路径可用。
- 所有页面处理加载、空、失败、重试和登录失效状态。
- Service 层完成信封解包，页面不再接触 `code/message/data` 原始包装。
- Feed 翻页、理由加载更多、消息列表和我的内容列表不再因错误分页结构而空白。

## 9. 测试建议

### 9.1 后端

- `MiniApiResponseContractTest`：成功、业务失败、参数失败、401、403、500。
- 认证契约测试：登录返回 token+user；session 返回 token+user；错误 token 为 `AUTH_EXPIRED`。
- 权限矩阵测试：匿名、本人、非本人、禁用用户。
- 分页测试：首页、中间页、末页、越界页、`pageSize>50`。
- 枚举映射测试：`online -> published`、`recommend/new -> recommended/latest`。
- 并发幂等测试：重复点赞、重复投票、重复删除、重复宠物点赞。
- 数据迁移测试：旧 `species/breed` 宠物如何映射分类，未映射数据的兜底策略。

### 9.2 前端

- Service 单元测试：成功解包、业务失败、401、`details/requestId` 保留。
- 页面状态测试：分页合并、重试、删除后刷新、登录中断后恢复。
- Mock 架构测试：Mock 与真实响应都经过同一归一化函数，避免页面出现双契约。

## 10. 待确认项

以下问题不阻止先改造统一信封、用户资料、分类和宠物主数据，但会阻止对应接口最终验收：

1. 时间线和投票理由的匿名访问边界。
2. `followerCount` 是“关注者”还是产品页面中的“伙伴”；若两者不同，需增加 `petCount`。
3. 宠物照片墙保存是否继续用 `PUT /pets/{petId}`，还是改 `PATCH` 或独立墙接口。
4. 投票取消在截止后是否允许，理由是否保留。
5. 帖子 `body/tags` 和投票顶层 `images` 的持久化结构。
6. 审核状态是否迁移数据库枚举，还是仅做 API 映射。
7. 榜单同分规则、周/月时区、结算与发布时间。
8. MBTI 结果是否由后端重算校验，以及历史记录保留策略。
9. 删除宠物后，历史帖子和投票的展示与统计如何处理。
10. 页码分页的 `total` 在大数据量下的性能和缓存策略。

### 10.1 数据库结构校验补充项（2026-11-16 已拍板）

后端完成一次结构校验并输出版本化 DDL（v2.1），细节见
[数据库结构设计方案（v2）](backend/docs/2026/pets-me-community/2026-11-16-pets-me-community-schema-design.md)。
以下 7 条已由产品与前后端在 2026-11-16 拍板，结论如下（DDL 已按结论落地）：

11. 一级分类范围 —— **按分类树**。PRD §5.2 只写“猫/狗/其他”，草案 §4.9/§5.7 与前端 Mock 是 10 个一级分类、117 个二级分类。
    结论：分类数量属于数据问题，不影响表结构；结构固定为 `pm_pet_category`，正式清单由产品给，PRD 已改为“按宠物一级分类，正式清单由后台分类树维护”。
12. 投票理由是否必填 —— **非必填**。原 PRD §5.3/§7.3 要求必填，草案 §5.18 写“可为空字符串”。
    结论：按草案，`vote_ballots.reason` 改为可空，NULL 与空串等价，`reasonCount` 只统计非空理由；PRD 已同步改为“可选填写，≤200 字”。
13. 投票选项配图 —— **维持现状**。PRD §5.3 要求每项可选 1 张图，草案 §4.13 `VoteOption` 没有图片字段。
    结论：数据库保留 `vote_options.image_file_id/image_url`，草案与前端暂不改动。
14. 用户统计口径 —— **做关注**。草案 §4.2 的 `followerCount` 在一期没有关注关系表。
    结论：新增关注能力（PRD §5.10、§2.1），落 `pm_user_follow` 关系表 + `pm_user_profile.follower_count/following_count` 计数；
    草案需补关注接口（见 10.2），`followerCount` 语义确定为“粉丝数”。
15. 审核状态 —— **按契约，改数据库枚举**。原实现与数据库为 `online/offline`，草案 §4.12 为 `draft/pending/published/rejected`。
    结论：数据库枚举改为契约值，存量 `online→published`、`offline→rejected`；管理端“下架”统一落 `rejected` 并记录原因。
    注意：这是**破坏性变更**，必须与代码改造同批上线（10.2 列出受影响代码位）。
16. MBTI 是否进一期 —— **进一期**。PRD §2.3 原列为二期，草案 §5.35-§5.37 已列接口。
    结论：`mbti_questions`、`pet_mbti_results` 与社区 DDL 同批执行，PRD §2.1/§2.3 已同步调整。
17. 照片墙与宠物保存 —— **按契约**。草案 §5.26 用 `PUT` 但允许只提交 `photos/wall`。
    结论：保持 `PUT /pets/{petId}`，后端按“字段缺失即不修改”实现部分更新语义；表结构用 JSON 整存，无需改动。

同时确认两条原待确认项：

- 时间轴/大事年表匿名访问：**按契约**，随宠物主页可见性生效；PRD §4 隐私规则已同步。
- 分页模型：**按契约页码分页** `page/pageSize`（默认 10、上限 50，返回 `total`），`backend/AGENTS.md` §5.1 已同步；游标分页不再是目标规范。

### 10.2 拍板后仍需补齐的接口与代码（阻塞验收）

1. 关注接口草案缺失，需补：`POST /users/{userId}/follow`、`DELETE /users/{userId}/follow`、`GET /users/{me|userId}/followers|following`（分页），以及 `UserProfile` 增加 `followingCount`、`isFollowing`（他人主页）。
2. 审核状态改库后，以下代码位必须同批改为新枚举：`CommunityQueryMapper.xml`（feed 过滤）、`CommunityQueryMapper.java`（我的帖子/投票）、`CommunityMutationMapper.java`（点赞可用性 + `published_at` 赋值）、`CommunityService.java`（6 处可见性判断与状态写入）、`AuditService.java`、`ModerationService.java`（下架动作）、`CommunityFlowIntegrationTest.java`，以及 `sql/pets-me-community-dicts.sql` 字典（已改）。
3. 理由可空后，投票提交校验需从“非空”改为“可选 + ≤200 字”，`reasonCount` 聚合加 `reason <> ''` 条件。
4. 分页改页码后，Feed、我的帖子/投票、理由、时间轴、年表、消息需补 `total` 计数查询，并与排序键共用同一过滤条件。

## 11. 结论

当前后端已具备较完整的认证和社区基础能力，但它实现的是旧版“游标分页 + `online` 状态 + `species/breed` 宠物模型”契约；新草案要求的是“页码分页 + `published` 状态 + 动态分类/照片墙/完整个人主页”契约。差异不只是路径和字段重命名，涉及数据库、DTO、Service、前端 service 和页面消费模型。

建议先完成统一信封和会话契约，再按“用户与宠物主数据 -> 社区内容 -> 榜单/MBTI -> 消息”的顺序实施。每完成一个模块就关闭对应 Mock 并做契约测试，避免一次性切换全部接口造成难以定位的联调问题。
