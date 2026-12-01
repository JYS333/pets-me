# Pets Me 后端接口契约草案

> 文档类型：shared-contract
>
> 版本：v0.27
>
> 契约状态：in_review
>
> 实现状态：partial
>
> 生效状态：pending
>
> 更新日期：2026-11-30
>
> 负责人：前端、后端
>
> 替代关系：无；当前为最新跨端接口目标，待评审冻结
>
> 适用范围：Pets Me 微信小程序当前已实现及已确认待实现页面的全部接口需求
>
> 唯一正文：`pets-me/BACKEND_API_CONTRACT_DRAFT.md`；子目录同名文件仅允许作为跳转占位

## 一、文档目的

本文用于发起服务端接口设计讨论，不作为最终冻结契约。

- 字段以当前前端页面真实消费的数据为准，尽量保留现有字段名。
- 标为“暂定”的接口表示前端已有交互或服务占位，但尚未确定正式后端实现。
- 文档末尾集中记录预期冲突和待确认项，避免在字段表中混入隐含假设。
- 契约修改后，前端同步调整 `src/service/`、Mock 数据和本文件。

## 二、通用约定

### 2.1 地址与协议

- 所有路径相对于 `VITE_API_BASE_URL`，本文不重复写域名。
- 请求和响应使用 `application/json; charset=utf-8`。
- 文件上传使用 `multipart/form-data`。
- 所有接口默认需要 `Authorization: Bearer <token>`，表中另标“匿名可访问”的接口除外。
- 部分公开接口允许匿名访问，但携带有效 Token 时需返回 `isLiked`、`hasVoted`、`myPets` 等个性化字段。

### 2.1.1 Token 生命周期与请求前置校验

- Token 接口只负责获取带有效期的访问凭证，不承担注册和用户资料组装职责。
- 前端必须持久化 `token` 和 `expiresAt`；判断 Token 是否可用时预留 `30` 秒安全窗口，避免请求途中过期。
- 所有 `auth: true` 请求发送前必须执行 Token 前置校验：
  1. 本地没有 Token、缺少 `expiresAt` 或已进入过期安全窗口时，先调用 `POST /auth/token`。
  2. 新 Token 获取后，如果本地没有用户资料，调用 `GET /users/me` 获取全量基本信息。
  3. Token 和用户资料均可用后再发送原业务请求。
- 同一时刻只允许一个 Token 获取请求；并发请求进入等待队列，Token 成功后统一放行。
- 已登录业务请求收到 HTTP `401` 时，清除 Token 和用户资料，最多自动重新获取 Token、刷新用户信息并重放原请求一次；再次失败则进入登录引导。
- `auth: false` 的接口不等待 Token；`auth: optional` 的公开接口在没有本地 Token 时匿名请求，有 Token 时先完成时效校验。
- 用户资料中的 `registrationStatus=unregistered` 时，只允许调用 `POST /auth/register` 和必要的用户信息查询；注册成功后才放行其他登录业务接口。

### 2.2 通用响应信封

已确认统一返回：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `code` | integer | 是 | `0`、`200` 均表示成功；其他值表示业务失败 |
| `msg` | string | 是 | 可直接展示给用户的中文提示 |
| `data` | any | 否 | 业务数据；无返回内容时省略或使用 `null` |
| `requestId` | string | 否 | 服务端请求追踪 ID，便于排查问题 |

前端请求层返回完整 `response.data`，由 `src/service/` 统一解包信封。为兼容历史配置，前端同时接受字符串 `OK` 作为成功码，但后端新增接口只使用 `0`、`200`。

### 2.3 时间与数值

- 时间点：ISO 8601 字符串，例如 `2026-11-16T10:30:00+08:00`。
- 日期：`YYYY-MM-DD`，例如 `2026-11-16`。
- 所有 ID 使用字符串，避免精度丢失。
- 计数使用非负整数；点赞、票数等失败时不得返回 `null`。
- 百分比使用 `0` 至 `100` 的整数。

### 2.4 分页

分页请求字段：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | integer | 否 | `1` | 从 `1` 开始 |
| `pageSize` | integer | 否 | `10` | 建议最大 `50` |

分页响应字段：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `list` | array | 是 | 当前页数据 |
| `page` | integer | 是 | 当前页码 |
| `pageSize` | integer | 是 | 当前页大小 |
| `total` | integer | 是 | 符合条件的数据总数 |
| `hasMore` | boolean | 是 | 是否还有下一页 |

### 2.5 HTTP 状态与业务错误

- `200/201/204`：请求成功。
- `400`：参数校验失败。
- `401`：未登录或 Token 失效。
- `403`：无权限执行当前动作。
- `404`：资源不存在。
- `409`：资源状态冲突，例如重复投票。
- `500`：服务端异常。

业务错误响应建议：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `code` | integer | 是 | 非成功业务码；成功码见通用响应信封 |
| `msg` | string | 是 | 用户可读中文提示 |
| `details` | object | 否 | 字段错误或其他调试信息 |
| `requestId` | string | 否 | 请求追踪 ID |

当前前端依赖或建议支持的错误码：

| `code` | HTTP | 场景 |
| --- | --- | --- |
| `AUTH_EXPIRED` | 401 | 登录状态失效 |
| `FORBIDDEN` | 403 | 无权操作该用户或宠物 |
| `REGISTRATION_PHONE_NOT_ALLOWED` | 403 | 注册手机号不在白名单或注册入口已关闭，业务码使用 `1203` |
| `PHONE_ALREADY_BOUND` | 409 | 手机号已绑定其他账号，业务码使用 `1205` |
| `DEV_LOGIN_DISABLED` | 403 | 联调专用登录入口未开启、未配置密钥或密钥不正确，业务码使用 `1206`（仅联调环境开放） |
| `ACCOUNT_DISABLED` | 403 | 账号已被禁用，业务码使用 `1003` |
| `VALIDATION_ERROR` | 400 | 通用字段校验失败 |
| `INVALID_THEME_PRESET` | 400 | 主题键不存在或已停用 |
| `PROFILE_NOT_FOUND` | 404 | 用户主页不存在 |
| `USER_NOT_FOUND` | 404 | 搜索或绑定目标用户不存在，业务码使用 `1204` |
| `POST_NOT_FOUND` | 404 | 帖子不存在 |
| `VOTE_NOT_FOUND` | 404 | 投票不存在 |
| `POLICY_NOT_FOUND` | 404 | 协议关键字不存在或协议未启用 |
| `VOTE_ALREADY_SUBMITTED` | 409 | 已经参与过该投票 |
| `VOTE_NOT_SELECTED` | 409 | 当前没有可取消的投票 |
| `CONTENT_REVIEW_STATE_INVALID` | 409 | 只有已驳回的本人内容可以修改并重新提交 |
| `INVALID_OPTION` | 400 | 投票选项无效 |
| `PET_NOT_FOUND` | 404 | 宠物不存在 |
| `PET_LIMIT` | 409 | 当前用户宠物数量已达上限 |
| `PET_ADMIN_REQUIRED` | 403 | 操作要求宠物主管理员身份 |
| `PET_CARE_ACCESS_DENIED` | 403 | 当前用户不是有效共同养护成员 |
| `MEMBER_LIMIT_REACHED` | 409 | 共同养护成员名额已满 |
| `CANNOT_BIND_SELF` | 409 | 不能绑定主管理员本人 |
| `ADMIN_CANNOT_LEAVE` | 409 | 主管理员不能退出共同养护成员身份 |
| `ADMIN_CANNOT_BE_REMOVED` | 409 | 不能移除主管理员 |
| `TIMELINE_NOT_PUBLIC` | 403 | 时间线总开关未开放 |
| `TIMELINE_NODE_NOT_FOUND` | 404 | 节点不存在、归属错误或无权读取 |
| `TIMELINE_NODE_MANAGE_DENIED` | 403 | 无权管理该时间线节点 |
| `TIMELINE_SPACETIME_SOURCE_INVALID` | 409 | 错位时空关联源不是当前宠物下的手写记录，或当前用户无权编辑该记录 |
| `TIMELINE_SPACETIME_GROUP_NOT_FOUND` | 404 | 错位时空组不存在、不属于路径宠物，或当前查看者可见记录不足 2 条 |
| `INVALID_PERIOD` | 400 | 榜单周期无效 |

## 三、接口总览

| 模块 | 方法 | 路径 | 鉴权 | 用途 | 前端联调状态 |
| --- | --- | --- | --- | --- | --- |
| 认证 | `POST` | `/auth/token` | 否 | 微信 `code` 获取带有效期的 Token | 已有前后端实现 |
| 认证 | `POST` | `/auth/dev/login` | 否 | **仅联调使用**：跳过微信 `code`，按 `openid/unionid` 签发 Token（默认关闭） | 已有后端实现 |
| 认证 | `POST` | `/auth/register` | 是 | 未注册用户提交资料完成注册 | 已有前后端实现 |
| 用户 | `GET` | `/users/me` | 是 | 获取当前用户全量基本信息 | 已有前后端实现 |
| 用户 | `PATCH` | `/users/me` | 是 | 更新当前用户资料 | 已有前后端实现 |
| 用户设置 | `GET` | `/users/me/settings` | 是 | 获取当前用户可扩展设置 | 已有后端实现，前端可关 Mock |
| 用户设置 | `PATCH` | `/users/me/settings` | 是 | 部分更新当前用户设置 | 已有后端实现，前端可关 Mock |
| 用户 | `GET` | `/users/search` | 可选 | 按昵称/公开用户号搜索用户 | 已有前后端实现 |
| 用户 | `GET` | `/users/{userId}/profile` | 否 | 获取公开主页 | 已有前后端实现 |
| 关注 | `POST` | `/users/{userId}/follow` | 是 | 关注用户，幂等；新关系写互动消息 | 已有关注实现，消息通知待后端补齐 |
| 关注 | `DELETE` | `/users/{userId}/follow` | 是 | 取消关注，幂等 | 已有前后端实现 |
| 关注 | `GET` | `/users/{userId}/followers` | 否 | 分页获取粉丝列表 | 已有前后端实现 |
| 关注 | `GET` | `/users/{userId}/following` | 否 | 分页获取关注列表 | 已有前后端实现 |
| 省市区 | `GET` | `/regions/tree` | 否 | 获取省/市/区县三级结构树（含编码与名称） | 已有后端实现 |
| 省市区 | `GET` | `/regions/locate` | 否 | 按请求 IP（或显式 `ip`）返回所在省份 | 已有后端实现 |
| 媒体 | `POST` | `/media/images` | 是 | 上传图片 | 已有前后端实现 |
| 媒体 | `POST` | `/media/videos` | 是 | 上传视频 | PRD §2.2 明确不进一期，后端不实现 |
| 宠物分类 | `GET` | `/pet-categories` | 否 | 获取一、二级分类树 | 已有前后端实现 |
| 分享配置 | `GET` | `/share-configs?key=` | 否 | 按页面 key 获取固定分享标题、图片和链接 | 已有前后端实现 |
| 社区 | `GET` | `/community/feed` | 否 | 获取帖子/投票信息流与搜索 | 已有前后端实现 |
| 社区 | `GET` | `/community/posts/{postId}` | 否 | 获取帖子详情；作者本人可读取待审核或已驳回内容及审核结果 | 已有前后端实现 |
| 社区 | `GET` | `/community/posts/mine` | 是 | 获取我的全部帖子，包含待审核和已驳回内容 | 已有前后端实现 |
| 社区 | `POST` | `/community/posts` | 是 | 发布帖子 | 已有前后端实现 |
| 社区 | `PUT` | `/community/posts/{postId}/resubmit` | 是 | 修改已驳回帖子并沿用原 ID 重新提交 | 已有前后端实现 |
| 社区 | `DELETE` | `/community/posts/{postId}` | 是 | 删除帖子 | 已有前后端实现 |
| 社区 | `POST` | `/community/reports` | 是 | 举报帖子或投票 | 前后端已实现，页面待接入 |
| 社区 | `POST` | `/community/posts/{postId}/like` | 是 | 点赞帖子 | 已有前后端实现 |
| 社区 | `DELETE` | `/community/posts/{postId}/like` | 是 | 取消点赞帖子 | 已有前后端实现 |
| 投票 | `POST` | `/community/votes` | 是 | 发起投票 | 已有前后端实现 |
| 投票 | `GET` | `/community/votes/{voteId}` | 否 | 获取投票详情；发起人可读取待审核或已驳回投票及审核结果 | 已有前后端实现 |
| 投票 | `GET` | `/community/votes/mine` | 是 | 获取我发布的全部投票，包含待审核和已驳回内容 | 已有前后端实现 |
| 投票 | `PUT` | `/community/votes/{voteId}/resubmit` | 是 | 修改已驳回投票并沿用原 ID 重新提交 | 已有前后端实现 |
| 投票 | `GET` | `/community/votes/participated` | 是 | 获取我参与的投票 | 已有前后端实现 |
| 投票 | `POST` | `/community/votes/{voteId}/participate` | 是 | 提交投票与理由 | 已有前后端实现 |
| 投票 | `DELETE` | `/community/votes/{voteId}/participate` | 是 | 取消已提交投票 | 已有前后端实现 |
| 投票 | `GET` | `/community/votes/{voteId}/reasons` | 否 | 分页获取投票理由 | 已有前后端实现 |
| 投票 | `POST` | `/community/votes/{voteId}/dismiss` | 是 | 标记对该投票不感兴趣 | 已有前后端实现 |
| 投票 | `DELETE` | `/community/votes/{voteId}` | 是 | 删除本人投票 | 已有前后端实现 |
| 宠物 | `GET` | `/pets?scope=care` | 是 | 获取本人主管理和共同养护的宠物 | 已有前后端实现 |
| 宠物 | `GET` | `/pets/{petId}` | 否 | 获取宠物详情与照片墙 | 已有前后端实现 |
| 宠物 | `POST` | `/pets` | 是 | 创建宠物档案 | 已有前后端实现 |
| 宠物 | `PATCH` | `/pets/{petId}` | 是 | 部分更新宠物档案 | 已有前后端实现 |
| 宠物 | `PUT` | `/pets/{petId}/wall` | 是 | 完整替换照片墙配置 | 已有前后端实现 |
| 宠物 | `DELETE` | `/pets/{petId}` | 是 | 删除宠物及其关联数据 | 已有前后端实现 |
| 共同养护 | `GET` | `/pets/{petId}/co-care` | 是 | 获取主管理员和当前成员 | 已有前后端实现 |
| 共同养护 | `POST` | `/pets/{petId}/members` | 是 | 主管理员直接绑定成员 | 已有前后端实现 |
| 共同养护 | `DELETE` | `/pets/{petId}/members/{userId}` | 是 | 主管理员移除成员 | 已有前后端实现 |
| 共同养护 | `POST` | `/pets/{petId}/co-care/leave` | 是 | 当前普通成员主动退出 | 已有前后端实现 |
| 宠物健康 | `GET` | `/pets/{petId}/care-records` | 是 | 获取健康记录 | 已有前后端实现 |
| 宠物健康 | `POST` | `/pets/{petId}/care-records` | 是 | 新增健康记录 | 已有前后端实现 |
| 宠物健康 | `PUT` | `/pets/{petId}/care-records/{recordId}` | 是 | 修改健康记录 | 已有前后端实现 |
| 宠物健康 | `DELETE` | `/pets/{petId}/care-records/{recordId}` | 是 | 删除照顾记录并移除时间线投影 | 已有前后端实现 |
| 宠物成长 | `GET` | `/pets/{petId}/timeline` | 可选 | 获取按权限过滤的时间线 | 已有前后端实现 |
| 宠物成长 | `GET` | `/pets/{petId}/timeline/nodes/{nodeId}` | 可选 | 获取单个节点 | 已有前后端实现 |
| 宠物成长 | `GET` | `/pets/{petId}/timeline/spacetime-groups/{groupId}` | 可选 | 获取当前查看者可见的错位时空整组记录 | 后端已实现，前端待接入 |
| 宠物成长 | `POST` | `/pets/{petId}/timeline/nodes` | 是 | 新增手写节点，可原子加入错位时空组 | 后端已实现（含错位时空关联），前端待接入 |
| 宠物成长 | `PATCH` | `/pets/{petId}/timeline/nodes/{nodeId}` | 是 | 部分修改节点 | 前端待解决已有照片 fileId 映射 |
| 宠物成长 | `PATCH` | `/pets/{petId}/timeline/nodes/{nodeId}/visibility` | 是 | 修改单条可见性 | 已有前后端实现 |
| 宠物成长 | `DELETE` | `/pets/{petId}/timeline/nodes/{nodeId}` | 是 | 删除节点 | 已有前后端实现 |
| 宠物成长 | `PATCH` | `/pets/{petId}/timeline/settings` | 是 | 修改整条时间线对外开关 | 已有前后端实现 |
| 宠物榜单 | `GET` | `/rankings/pets` | 否 | 获取已结算周榜/月榜 | 已有前后端实现 |
| 宠物榜单 | `GET` | `/pets/{petId}/popularity` | 否 | 获取宠物获赞与周榜信息 | 已有前后端实现 |
| 宠物榜单 | `PUT` | `/pets/{petId}/like` | 是 | 点赞或取消点赞宠物 | 已有前后端实现 |
| 性格测试 | `GET` | `/mbti/questions` | 是 | 获取猫/狗 MBTI 题库 | 已有前后端实现 |
| 性格测试 | `POST` | `/pets/{petId}/mbti-results` | 是 | 保存测试结果 | 已有前后端实现 |
| 性格测试 | `GET` | `/pets/{petId}/mbti-results` | 是 | 获取历史测试结果 | 已有前后端实现 |
| 消息 | `GET` | `/messages` | 是 | 获取互动和系统消息 | 已有前后端实现 |
| 消息 | `POST` | `/messages/read` | 是 | 按分类标记已读 | 已有前后端实现 |
| 页面配置 | `GET` | `/page-assets` | 否 | 按 key 读取运营图片位（Banner 等）与点击跳转 | 已有后端实现 |
| 协议规范 | `GET` | `/policies` | 否 | 获取当前已启用的协议规范列表 | 已有后端实现，前端可关 Mock |
| 协议规范 | `GET` | `/policies/{keyword}` | 否 | 按稳定关键字获取协议详情 | 已有后端实现，前端可关 Mock |

后端实现状态（2026-11-23，`partial`）：

- v0.20 及之前列出的接口已由后端实现，并在生产环境完成端到端验证。
- v0.21/v0.22 新增的协议配置和用户设置接口仍待后端实现；前端当前使用显式 `policy.list/detail`、`settings.detail/save` Mock。
- 唯一例外是媒体 `POST /media/videos`：PRD §2.2 已把视频列入「明确不做（一期）」，后端不实现，契约保留占位。
- 2026-11-20 新增：页面图片配置 `GET /page-assets`（匿名）与管理端 `/pet-admin/page-assets/*`（含图片上传）、
  站内信 `/pet-admin/messages/*`、用户管理封禁/解封 `/pet-admin/users/{id}/status`、审核重提
  `PUT /community/posts|votes/{id}/resubmit`、健康记录 8 类枚举。
- 仍属前端、不属于后端缺口：我的帖子/投票翻页 UI、消息页 `service` 类型过滤、举报页面入口。
- 管理端沿用 RuoYi `AjaxResult`：业务校验失败返回 HTTP 200 + `code=500` + 可展示 `msg`，与 `/api/v1` 的错误码分段不同。

## 四、共享数据模型

### 4.1 `UserSummary`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 用户 ID |
| `publicUserNo` | string | 否 | 公开用户号，用于用户搜索和区分同名用户 |
| `nickname` | string | 是 | 用户名，最多 20 字符 |
| `avatarUrl` | string | 是 | 头像地址，无头像时为空字符串 |

### 4.2 `UserStats`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `postCount` | integer | 是 | 已发布图片帖子数，不含投票 |
| `likeCount` | integer | 是 | 帖子历史累计获赞数；取消点赞递减，删除帖子不回退 |
| `createdVoteCount` | integer | 是 | 已发布投票数 |
| `participatedVoteCount` | integer | 是 | 当前用户已参与的投票数 |
| `petLikeCount` | integer | 是 | 当前用户作为主养护人的全部正常小宠累计获得喜爱数 |
| `followerCount` | integer | 是 | 粉丝数 |
| `followingCount` | integer | 是 | 当前用户关注的人数 |

### 4.3 `UserProfile`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 用户 ID |
| `publicUserNo` | string | 是 | 公开用户号 |
| `nickname` | string | 是 | 用户名，最多 20 字符 |
| `avatarUrl` | string | 是 | 头像地址 |
| `bio` | string | 是 | 简介，最多 60 字符，可为空 |
| `gender` | integer | 是 | `0` 不公开、`1` 男生、`2` 女生 |
| `isGenderVisible` | boolean | 是 | `gender` 为 `0` 时必须为 `false` |
| `birthday` | string | 是 | 生日日期，可为空字符串 |
| `city` | string | 是 | 城市，未填为空字符串 |
| `phoneBound` | boolean | 是 | 是否已有已验证手机号 |
| `phoneMasked` | string | 否 | 脱敏手机号；未绑定时为空字符串 |
| `registrationStatus` | string | 是 | `unregistered` 或 `registered` |
| `accountStatus` | string | 是 | `active` 或 `disabled` |
| `stats` | UserStats | 是 | 用户统计 |
| `createdAt` | string | 是 | 用户创建时间 |
| `updatedAt` | string | 是 | 资料最近更新时间 |

### 4.4 `PublicProfile`

在 `UserProfile` 字段基础上增加：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `pets` | PetSummary[] | 是 | 公开宠物，建议最多 3 只 |
| `posts` | Post[] | 是 | 公开帖子，建议最多 8 条 |
| `votes` | VotePost[] | 是 | 公开投票，建议最多 8 条 |
| `isFollowing` | boolean | 是 | 当前用户是否已关注该主页用户；匿名或本人主页为 `false` |

公开主页的 `pets` 只包含该用户作为主管理员的宠物；共同养护宠物不在多个成员主页重复出现。

### 4.4.0 `UserSettings`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `themeKey` | string/null | 是 | 当前主题稳定键；从未保存过时为 `null` |
| `updatedAt` | string/null | 是 | 设置最近更新时间；从未保存过时为 `null` |

### 4.4.1 `UserSearchItem`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `userId` | string | 是 | 稳定用户 ID |
| `publicUserNo` | string | 是 | 公开用户号 |
| `nickname` | string | 是 | 公开昵称 |
| `avatarUrl` | string | 是 | 公开头像 |
| `bio` | string | 是 | 公开简介 |
| `isSelf` | boolean | 是 | 是否为当前登录用户 |
| `bindingStatus` | string | 否 | 带 `petId` 时返回：`available/already_member/self/full` |

### 4.5 `MediaFile`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `fileId` | string | 是 | 媒体文件 ID，后续业务提交的主要关联键 |
| `url` | string | 是 | 可访问图片地址 |
| `width` | integer | 是 | 图片原始宽度 |
| `height` | integer | 是 | 图片原始高度 |
| `mime` | string | 是 | MIME 类型，例如 `image/jpeg` |
| `size` | integer | 是 | 文件字节数 |
| `status` | string | 是 | `temporary/published/rejected` |

### 4.6 `PetPhoto`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 照片 ID |
| `fileId` | string | 是 | 媒体文件 ID |
| `url` | string | 是 | 图片地址 |
| `width` | integer | 是 | 图片宽度 |
| `height` | integer | 是 | 图片高度 |

### 4.7 `PetWall`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `layoutId` | string | 是 | 模板 ID，例如 `4-a` |
| `mode` | string | 是 | `multi` 多图模板、`single` 单图切割 |
| `photoIds` | string[] | 是 | 按模板窗口顺序排列的照片 ID |
| `singlePhotoId` | string | 否 | 单图模式使用的照片 ID；`mode=single` 时必填 |
| `gap` | integer | 是 | 当前固定为 `3` |

当前多图模板数量支持 `1/3/4/6/8/9` 张；其中 `1-a` 为单张 1:1 照片墙。单图切割模式支持 `4/9` 张模板。

### 4.8 `PetCategorySecondLevel`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 二级分类 ID |
| `parentId` | string | 是 | 一级分类 ID |
| `level` | integer | 是 | 固定为 `2` |
| `name` | string | 是 | 展示名称 |
| `aliases` | string[] | 是 | 搜索别名，可为空数组 |
| `enabled` | boolean | 是 | 是否可选 |

### 4.9 `PetCategoryFirstLevel`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 一级分类 ID，例如 `cat`、`dog` |
| `code` | string | 是 | 稳定业务标识；建议与 `id` 一致 |
| `parentId` | string | 是 | 一级分类固定为空字符串 |
| `level` | integer | 是 | 固定为 `1` |
| `name` | string | 是 | 展示名称 |
| `aliases` | string[] | 是 | 一级分类别名，可为空数组 |
| `enabled` | boolean | 是 | 是否启用 |
| `children` | PetCategorySecondLevel[] | 是 | 二级分类 |

### 4.9.1 `CoCarePermissions`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `canBindMember` | boolean | 是 | 当前用户是否可绑定成员 |
| `canRemoveMember` | boolean | 是 | 当前用户是否可移除成员 |
| `canLeave` | boolean | 是 | 当前用户是否可主动退出 |
| `canEditPet` | boolean | 是 | 是否可编辑宠物档案 |
| `canDeletePet` | boolean | 是 | 是否可删除宠物 |
| `canEditPhotoWall` | boolean | 是 | 是否可操作照片墙 |
| `canCreateTimelineEvent` | boolean | 是 | 是否可新建时间线节点 |
| `canSetTimelinePublic` | boolean | 是 | 是否可修改整条时间线开关 |

### 4.10 `PetSummary`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 宠物 ID |
| `adminUserId` | string | 是 | 唯一主管理员用户 ID |
| `owner` | UserSummary | 是 | 主管理员摘要 |
| `viewerRole` | string | 是 | `admin/member/visitor` |
| `memberCount` | integer | 是 | 当前普通成员数，不含主管理员 |
| `memberLimit` | integer | 是 | 普通成员上限，一期为 `1` |
| `name` | string | 是 | 宠物名，最多 30 字符 |
| `categoryId` | string | 是 | 二级分类 ID |
| `category` | object | 是 | `{ id, name, firstLevel: { id, code?, name } }` |
| `gender` | string | 是 | `male`、`female`、`unknown` |
| `birthday` | string | 是 | 生日日期，可为空 |
| `homeDate` | string | 是 | 到家日期，可为空 |
| `neutered` | boolean/null | 是 | 是否绝育；养护人始终返回实际值，访客仅在 `isNeuteredVisible=true` 时返回，否则为 `null` |
| `isNeuteredVisible` | boolean | 是 | 是否公开绝育状态 |
| `personality` | string[] | 是 | 性格标签，建议 `1` 至 `5` 个 |
| `intro` | string | 是 | 简介，最多 120 字符 |
| `mbti` | object/null | 是 | 最新性格摘要，见 4.18 |
| `avatarUrl` | string | 是 | 封面照片地址 |
| `photos` | PetPhoto[] | 是 | 当前访问者可见照片；访客在 `wallPublic=false` 时为空数组 |
| `wallPublic` | boolean | 是 | 照片墙是否公开 |
| `sortOrder` | integer | 是 | 当前用户宠物列表顺序，取值 `0-2` |
| `timelinePublic` | boolean | 是 | 时间线是否对外开放 |
| `permissions` | CoCarePermissions | 是 | 当前访问者在本次宠物上下文中的权限 |

### 4.11 `PetDetail`

在 `PetSummary` 字段基础上增加：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `wall` | PetWall/null | 是 | 当前照片墙配置；访客且照片墙未公开时为 `null` |

### 4.12 `Post`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 帖子 ID |
| `cardType` | string | 是 | 固定为 `image` |
| `span` | integer | 否 | 信息流跨度，当前帖子为 `1` |
| `content` | string | 是 | 标题式正文摘要，1-1000 字符 |
| `coverUrl` | string | 是 | 首图地址 |
| `imageWidth` | integer | 是 | 首图宽度 |
| `imageHeight` | integer | 是 | 首图高度 |
| `images` | PetPhoto[] | 是 | `1` 至 `9` 张图片，第一张为封面 |
| `categoryL1Id` | string | 是 | 关联一级分类，可为空字符串 |
| `petId` | string | 是 | 关联宠物 ID，可为空字符串 |
| `petIds` | string[] | 否 | 关联宠物 ID 数组，最多 3 个，顺序即展示顺序；单宠时与 `petId` 一致 |
| `author` | UserSummary | 是 | 作者 |
| `likeCount` | integer | 是 | 点赞数 |
| `isLiked` | boolean | 是 | 当前用户是否点赞；匿名时为 `false` |
| `tags` | string[] | 否 | 话题标签 |
| `linkedPet` | LinkedPet/null | 否 | 关联宠物摘要 |
| `linkedPets` | LinkedPet[] | 否 | 关联宠物摘要数组，与 `petIds` 同序同数量；无关联宠物为 `[]` |
| `createdAt` | string | 是 | 发布时间 |
| `reviewStatus` | string | 是 | `draft/pending/published/rejected`，信息流只返回 `published` |
| `reviewRejectionReason` | string | 否 | 最近一次驳回原因；仅作者本人且当前状态为 `rejected` 时返回 |
| `reviewedAt` | string | 否 | 最近一次审核完成时间；尚未完成审核时省略 |
| `provinceId` | integer | 否 | 发布地省份 ID（`pm_region.id`，按请求 IP 解析），解析不到为 `null` |
| `provinceName` | string | 否 | 发布地省份名称快照，端上直接展示「IP 属地：xx省」 |

`LinkedPet` 字段：`id`、`name`、`categoryId`、`category`、`avatarUrl`。

### 4.13 `VoteOption`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 选项 ID |
| `text` | string | 是 | 选项文字，最多 30 字符 |
| `image` | MediaFile/null | 否 | 选项配图，每项最多 1 张 |
| `voteCount` | integer | 是 | 当前票数 |

### 4.14 `Vote`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 投票 ID |
| `question` | string | 是 | 问题，最多 100 字符 |
| `options` | VoteOption[] | 是 | `2` 至 `4` 个且不能重复 |
| `reasonCount` | integer | 是 | 公开理由数量 |
| `images` | PetPhoto[] | 是 | `0` 至 `3` 张补充图片 |
| `author` | UserSummary | 是 | 发起人 |
| `categoryL1Id` | string | 是 | 关联一级分类，可为空字符串 |
| `petId` | string | 是 | 关联宠物 ID，可为空字符串 |
| `createdAt` | string | 是 | 发起时间 |
| `endsAt` | string | 是 | 截止时间 |
| `hasVoted` | boolean | 是 | 当前用户是否已投票；匿名时为 `false` |
| `selectedOptionId` | string | 是 | 当前用户所选选项；未投票为空字符串 |
| `totalVotes` | integer | 是 | 总票数 |

### 4.15 `VotePost`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 与内层 `vote.id` 一致 |
| `cardType` | string | 是 | 固定为 `vote` |
| `span` | integer | 否 | 信息流跨度，当前投票为 `2` |
| `categoryL1Id` | string | 是 | 关联一级分类 |
| `author` | UserSummary | 是 | 发起人 |
| `createdAt` | string | 是 | 发起时间 |
| `reviewStatus` | string | 是 | 信息流只返回 `published` |
| `reviewRejectionReason` | string | 否 | 最近一次驳回原因；仅发起人且当前状态为 `rejected` 时返回 |
| `reviewedAt` | string | 否 | 最近一次审核完成时间；尚未完成审核时省略 |
| `vote` | Vote | 是 | 投票主体 |

### 4.16 `VoteReason`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 理由 ID |
| `voteId` | string | 是 | 投票 ID |
| `optionId` | string | 是 | 所选选项 ID |
| `optionText` | string | 是 | 所选选项文字快照 |
| `reason` | string | 是 | 理由，最多 200 字符 |
| `user` | UserSummary | 是 | 发布理由的用户 |
| `createdAt` | string | 是 | 发布时间 |

### 4.17 `CareRecord` / 成长记录

`CareRecord`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 记录 ID |
| `petId` | string | 是 | 宠物 ID |
| `type` | string | 是 | `vaccine/deworm/neuter/checkup/visit/grooming/medication/other-treatment`，依次为疫苗、驱虫、绝育、体检、就诊、洗护、用药、其他治疗 |
| `title` | string | 是 | 记录名称 |
| `productName` | string | 是 | 产品名称，可为空字符串 |
| `happenedAt` | string | 是 | 发生日期，合法 `YYYY-MM-DD` |
| `nextDueAt` | string | 是 | 下次到期日期，可为空字符串 |

`PetTimeline`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `petId` | string | 是 | 宠物 ID |
| `viewerRole` | string | 是 | `admin/member/visitor` |
| `timelinePublic` | boolean | 是 | 整条时间线对外开关 |
| `events` | TimelineEvent[] | 是 | 当前用户有权查看的时间线记录 |

`TimelineEvent`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 时间线记录 ID |
| `petId` | string | 是 | 宠物 ID |
| `title` | string | 是 | 记录标题 |
| `body` | string | 是 | 记录正文，可为空字符串 |
| `photos` | string[] | 是 | 图片地址，最多 3 张；数组顺序即用户排序，首图作为时间线主图 |
| `occurredAt` | string | 是 | 发生时间，ISO 8601 |
| `visibility` | string | 是 | `public/private` |
| `effectivePublic` | boolean | 是 | `timelinePublic && visibility=public` 的计算结果 |
| `createdAt` | string | 是 | 创建时间 |
| `updatedAt` | string | 是 | 更新时间 |
| `createdBy` | UserSummary/null | 是 | 原作者；历史作者不可用时为 `null` |
| `updatedBy` | UserSummary/null | 是 | 最后修改人 |
| `origin` | string | 是 | `manual` 养护人手写、`care` 照顾事项自动同步 |
| `careType` | string | 否 | 与 `CareRecord.type` 使用同一枚举；手动记录为空字符串 |
| `sourceId` | string | 否 | 来源照顾记录 ID，手动记录为空字符串 |
| `spacetimeGroupId` | string/null | 是 | 当前查看者可见同组记录达到 2 条时的组 ID；否则为 `null` |
| `spacetimeVisibleCount` | integer | 是 | 当前查看者可见的同组有效记录数；未分组或不足 2 条时固定为 `0` |
| `permissions` | object | 是 | `{ canEdit, canDelete, canUpdateVisibility }` |

### 4.17.1 `TimelineSpacetimeGroup`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 错位时空组 ID |
| `petId` | string | 是 | 所属宠物 ID |
| `events` | TimelineEvent[] | 是 | 当前查看者可见的有效手写记录，按发生时间倒序 |

### 4.18 `PetMbtiSummary`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `bitKey` | string | 是 | 4 位 `0/1`，如 `1110` |
| `typeCode` | string | 是 | 类型词，如 `GOGO` |
| `typeName` | string | 是 | 类型名称，如 `永动小马达` |
| `testedAt` | string | 是 | 测试时间 |

### 4.19 `MbtiQuestion`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 题目 ID |
| `species` | string | 是 | `cat` 或 `dog` |
| `dimension` | string | 是 | `E` 精力、`A` 依恋、`B` 胆量、`N` 情绪 |
| `question` | string | 是 | 题干 |
| `options` | object[] | 是 | 固定两个选项 |
| `isTiebreaker` | boolean | 是 | 是否为平局决胜题 |
| `enabled` | boolean | 是 | 是否启用 |

`options` 每项字段：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `key` | string | 是 | `a` 或 `b` |
| `pole` | string | 是 | `high` 或 `low` |
| `text` | string | 是 | 选项文案 |

### 4.20 `MbtiResultRecord`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 结果记录 ID |
| `userId` | string | 是 | 用户 ID |
| `petId` | string | 是 | 宠物 ID |
| `categoryId` | string | 是 | 测试时宠物二级分类 ID |
| `result` | MbtiResult | 是 | 完整计算结果 |
| `createdAt` | string | 是 | 测试时间 |

`MbtiResult`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `bitKey` | string | 是 | 四位类型位 |
| `typeCode` | string | 是 | 类型词 |
| `typeName` | string | 是 | 类型名 |
| `scores` | object | 是 | `E/A/B/N -> { high, low }` 基础得分 |
| `percentages` | object | 是 | `E/A/B/N -> { high, low }`，按基础题计算 |
| `dimensions` | object | 是 | 四维标签、选中极向和展示标签 |
| `tieBreaks` | object[] | 是 | 平局决胜记录 |
| `questionSnapshot` | MbtiQuestion[] | 是 | 本次实际使用题目快照 |
| `answers` | object[] | 是 | 本次答案 |

`tieBreaks[]` 字段：`dimension`、`questionId`、`question`、`selectedPole`、`selectedText`。

`answers[]` 字段：`questionId`、`dimension`、`question`、`pole`、`selectedText`、`isTiebreaker`。

`dimensions.{E|A|B|N}` 字段：`label`、`highLabel`、`lowLabel`、`selectedPole`、`selectedLabel`。

### 4.21 `PetRankingItem`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `rank` | integer | 是 | 名次，同分并列 |
| `petId` | string | 是 | 宠物 ID |
| `ownerId` | string | 是 | 主人 ID |
| `name` | string | 是 | 宠物名 |
| `categoryId` | string | 是 | 二级分类 ID |
| `categoryName` | string | 是 | 二级分类名称 |
| `categoryL1Id` | string | 是 | 一级分类 ID |
| `photoUrl` | string | 是 | 榜单头像 |
| `likeCount` | integer | 是 | 本周期获赞数 |

### 4.22 `Message`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 消息 ID |
| `type` | string | 是 | `interaction/service/system` |
| `title` | string | 是 | 消息标题 |
| `body` | string | 是 | 消息正文 |
| `createdAt` | string | 是 | 消息时间 |
| `isRead` | boolean | 是 | 是否已读 |
| `targetType` | string | 是 | `post/vote/post_review/vote_review/pet/user/none` |
| `targetId` | string | 否 | 跳转目标 ID；`targetType=none` 时为空字符串 |

### 4.23 `RegionTreeItem` / `IpLocation`

`GET /regions/tree` 返回 `RegionTreeItem[]`，三级固定：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `provinceId` | integer | 是 | 省级区域 ID（稳定，来自 `pm_region.id`） |
| `provinceCode` | string | 是 | 省级行政区划代码（GB/T 2260，如 `310000`） |
| `provinceDesc` | string | 是 | 省级名称（如 `上海市`） |
| `citys` | `CityItem[]` | 是 | 地级数组，直辖市只有一个元素且名称为省级名 |

`CityItem`：`cityId`、`cityCode`（如 `310100`）、`cityDesc`、`countys: CountyItem[]`。
`CountyItem`：`countyId`、`countyCode`（如 `310114`）、`countyDesc`。

- 只返回启用项；`code` 为 GB/T 2260 六位代码，港澳台为扩展码，直筒子市（东莞/中山/儋州/嘉峪关）第三级为街道（9 位码）。
- 区域层级最多三级，区县下不再有子级。

`GET /regions/locate` 返回 `IpLocation`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `located` | boolean | 是 | 是否匹配到国内省级行政区 |
| `provinceId` | integer | 否 | `located=true` 时有值 |
| `provinceCode` | string | 否 | 同上 |
| `provinceDesc` | string | 否 | 同上 |
| `city` | string | 否 | 城市名（不落库、不保证存在） |
| `isp` | string | 否 | 运营商（不落库） |

- 境外 IP、内网 IP、未收录 IP、IPv6 一律 `located=false`，省份字段为 `null`。
- 响应不回显原始 IP。

### 4.24 `ShareConfig`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `configKey` | string | 是 | 页面唯一配置键，例如 `share-home`、`share-mine` |
| `enabled` | boolean | 是 | 是否允许当前页分享；`false` 时客户端隐藏分享菜单 |
| `title` | string | 是 | 分享标题 |
| `imageUrl` | string | 否 | 分享图片，可为端内静态资源路径或稳定业务图片地址 |
| `link` | string | 是 | 小程序站内页面路径，可携带固定 query |

## 五、接口明细

### 5.1 获取 Token：`POST /auth/token`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `code` | string | 是 | 非空 | `uni.login` 返回的微信临时登录码 |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `token` | string | 是 | 后续请求使用的 Bearer Token |
| `tokenType` | string | 是 | 固定为 `Bearer` |
| `expiresIn` | integer | 是 | Token 有效期，单位秒 |
| `expiresAt` | string | 是 | Token 绝对到期时间，ISO 8601 字符串 |

规则：

- 该接口允许匿名访问，只处理微信身份识别和 Token 签发。
- 不返回手机号绑定状态、注册状态和用户资料；这些状态统一从 `GET /users/me` 读取。
- 同一微信身份重复调用时复用已有账号，不重复创建用户。
- Token 过期后不能续用；前端重新调用该接口获取新 Token。

### 5.1.1 联调专用登录：`POST /auth/dev/login`

> 该接口只用于接口联调和自动化验证，不是小程序正式登录入口，**生产环境必须保持关闭**。
> 它跳过微信 `jscode2session` 身份校验，因此默认 `front.dev-login.enabled=false`，
> 并且必须同时配置 `front.dev-login.secret` 才受理请求。

请求头：

| Header | 必填 | 说明 |
| --- | --- | --- |
| `X-Dev-Login-Secret` | 是 | 必须与服务端 `front.dev-login.secret` 完全一致 |

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `openid` | string | 是 | 4–64 位，仅字母、数字、`_`、`-` | 小程序 `openid`，实测值形如 `oxpjnxcqGMapJg-qbgxU-0r0dSDI` |
| `unionid` | string | 否 | 空串或 4–64 位同上规则 | 微信开放平台 `unionid`；写入 `pm_user.unionid` |
| `appId` | string | 否 | ≤64 位 | 留空使用服务端配置的小程序 AppID |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `token` | string | 是 | Bearer Token，与 `/auth/token` 同源同有效期 |
| `tokenType` | string | 是 | 固定为 `Bearer` |
| `expiresIn` | integer | 是 | 有效期，单位秒 |
| `expiresAt` | string | 是 | 绝对到期时间，ISO 8601 |
| `userId` | string | 是 | 小程序用户 ID |
| `appId` | string | 是 | 账号归属 AppID |
| `openid` | string | 是 | 本次使用的 `openid` |
| `unionid` | string | 是 | 账号当前 `unionid`，未提供时为空串 |
| `created` | boolean | 是 | 本次调用是否新建账号 |

规则：

- 账号主键仍是 `(appId, openid)`：同一 `openid` 重复调用复用账号，`created=false`。
- `openid` 与 `unionid` 保存位置与微信登录完全一致（`pm_user.app_id/openid/unionid`）；本地已有 `unionid` 时不被覆盖，仅记录告警。
- `front.dev-login.allow-create=false` 时只允许登录已存在账号，未知 `openid` 返回 `404` + `1001`。
- 入口关闭、未配置密钥或密钥不匹配统一返回 HTTP `403` + 业务码 `1206`，不泄露账号是否存在。
- 与被禁用账号相关的登录仍返回 HTTP `403` + `1003`，与正式登录一致。

联调示例：

```bash
curl -X POST 'http://60.205.106.113:8081/api/v1/auth/dev/login' \
  -H 'Content-Type: application/json' \
  -H 'X-Dev-Login-Secret: <联调密钥>' \
  -d '{"openid":"devlogin-openid-0001","unionid":"devlogin-unionid-0001"}'
```

### 5.2 获取当前用户信息：`GET /users/me`

鉴权：必须携带有效 Token。

响应 `data`：`UserProfile`，用于查询当前用户的全量基础信息。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 用户 ID |
| `userNo` | string | 否 | 稳定公开用户号；未注册时可为空字符串 |
| `nickname` | string | 是 | 当前昵称 |
| `avatarUrl` | string | 是 | 当前头像地址 |
| `bio` | string | 是 | 个人简介，可为空字符串 |
| `gender` | integer | 是 | `0` 不公开、`1` 男生、`2` 女生 |
| `isGenderVisible` | boolean | 是 | 性别是否公开 |
| `birthday` | string | 是 | `YYYY-MM-DD` 或空字符串 |
| `phoneBound` | boolean | 是 | 是否已有已验证手机号 |
| `phoneMasked` | string | 否 | 脱敏手机号；未绑定时为空字符串 |
| `registrationStatus` | string | 是 | `unregistered` 或 `registered` |
| `accountStatus` | string | 是 | `active` 或 `disabled` |
| `stats` | UserStats | 是 | 用户内容统计 |
| `createdAt` | string | 是 | 用户创建时间 |
| `updatedAt` | string | 是 | 资料最近更新时间 |

规则：

- 获取 Token 成功后，只要本地用户资料缺失即调用该接口。
- `registrationStatus=unregistered` 时，前端展示“手机号注册”入口；注册成功后必须刷新该接口。
- `accountStatus=disabled` 时必须阻止业务操作并给出 Toast。
- 该接口也是 Token 自动重取后的用户资料刷新入口。
- “我的”页“发布内容”由 `postCount + createdVoteCount` 组成；帖子页分别使用 `postCount`、`likeCount`，投票页分别使用 `createdVoteCount`、`participatedVoteCount`。
- `petLikeCount` 由服务端聚合 `pets.like_count`，前端不得逐只请求人气接口后求和。

### 5.2.1 后续可选：手机号快速授权：`POST /auth/wechat/phone`

当前小程序暂停使用该接口和入口，代码保留用于后续恢复。该接口不参与本期注册流程。

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `code` | string | 是 | 非空 | `getPhoneNumber` 事件返回的一次性 code |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `phoneBound` | boolean | 是 | 是否授权成功 |
| `phoneMasked` | string | 是 | 脱敏手机号，不返回明文 |
| `authorizedAt` | string | 是 | 最近授权时间，ISO 8601 字符串 |

### 5.2.2 用户注册：`POST /auth/register`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `phone` | string | 是 | 必须匹配 `^1[3-9]\d{9}$` | 中国大陆 11 位手机号 |
| `nickname` | string | 是 | 去首尾空格后 `1` 至 `20` 字符 | 昵称；注册时决定用户对外展示名 |
| `gender` | integer | 否 | `0/1/2`，默认 `0` | 性别：`0` 不公开、`1` 男生、`2` 女生；不传按不公开处理 |
| `city` | string | 否 | 最多 `32` 字符 | 城市；不传按空字符串处理，仅本人与管理端可见 |

响应 `data`：注册后的完整 `UserProfile`，结构与 `GET /users/me` 一致。

校验顺序（服务端，依次执行，命中即返回）：

1. Token 有效（缺失或过期返回 HTTP `401` + `1002`）。
2. 参数校验：手机号 `^1[3-9]\d{9}$`、昵称去空格后 `1-20` 字符、`gender` 为 `0/1/2`、`city` 不超过 `32` 字符
   （不通过返回 HTTP `400` + `1001`）。
3. 当前用户尚未注册；已注册用户再次提交时返回当前 `UserProfile`，保持幂等（不重复写库、不重复写审计）。
4. 注册入口开关与白名单（不通过返回 HTTP `403` + `1203`）。
5. 账号状态正常（禁用返回 HTTP `403` + `1003`）。
6. 手机号未被其他账号绑定（已被占用返回 HTTP `409` + `1205`）。
7. 创建或激活用户账号、写入手机号、生成用户号、刷新 Token 状态并记录审计。

规则：

- 仅允许白名单中的手机号完成注册；白名单只保存在服务端（数据库表 `pm_phone_whitelist`，
  由管理端「手机号白名单」页面维护），不能下发明文到小程序。
- 注册采集：`phone`（必填）、`nickname`（必填）、`gender` 与 `city`（选填）；微信身份、账号状态和创建人信息均从当前 Token 上下文获取。
- 注册成功后 `pm_user_profile` 写入昵称、性别、城市和 `registered_at`，与手机号绑定在同一事务内完成。
- 注册不能跳过手机号格式校验、账号状态校验和手机号唯一性校验。
- 手机号不在白名单时返回 HTTP `403`，同时返回业务错误码 `1203` 和可直接展示的 `msg`。
- 注册成功后返回 `registrationStatus=registered` 的完整 `UserProfile`，前端更新本地资料后放行原业务请求。
- 同一用户重复提交同一手机号必须幂等，不重复创建账号或用户号。
- 当前阶段 `POST /auth/register` 是小程序唯一注册入口。
- 小程序将认证失败 `msg` 统一通过 Toast 展示，不在注册浮层内渲染错误文案。
- 同一手机号只能绑定一个账号：服务层先查再写，数据库 `pm_user_phone.phone_hash` 唯一索引兜底并发。

失败响应示例：

| 场景 | HTTP | `code` | `msg` |
| --- | --- | --- | --- |
| 未携带或失效 Token | 401 | `1002` | 登录状态已过期 |
| 手机号格式错误 | 400 | `1001` | 请输入正确的11位大陆手机号 |
| 不在白名单或注册入口已关闭 | 403 | `1203` | 手机号不在白名单内，请联系管理员开通 |
| 账号已禁用 | 403 | `1003` | 账号已被禁用 |
| 手机号已被其他账号绑定 | 409 | `1205` | 该手机号已被其他账号绑定 |
| 触发限流 | 429 | `1004` | 操作过于频繁，请稍后再试 |

小程序用户管理（管理端，查询需 `pets:user:list`，封禁/解封需 `pets:user:edit`）：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/pet-admin/users/list` | 分页查询注册用户；支持 `keyword`（昵称/用户号/完整手机号）、`city`、`registered`（`registered`/`unregistered`）、`accountStatus`（`active`/`disabled`） |
| `GET` | `/pet-admin/users/{userId}` | 单个用户详情，字段与列表行一致 |
| `POST` | `/pet-admin/users/{userId}/status` | 封禁/解封：`{ status, reason }`，`status` 为 `active` 或 `disabled`，`reason` 去首尾空格后 1-200 字必填；返回更新后的用户详情 |
| `GET` | `/pet-admin/users/{userId}/status-logs` | 分页查询该用户的封禁/解封历史（`pageNum`/`pageSize`，最新在前） |
| `GET` | `/pet-admin/users/{userId}/content` | 分页查询该用户内容：`type=posts`（帖子与投票，含未通过审核）或 `type=pets`（该用户作为主管护人的宠物） |

列表行返回：`userId`、`publicUserNo`、`nickname`、`avatarUrl`、`bio`、`gender`、`isGenderVisible`、`birthday`、`city`、
`phoneMasked`、`phoneBound`、`registrationStatus`、`accountStatus`、`registeredAt`、`userCreatedAt`、`lastLoginAt`，
以及 `postCount/likeCount/createdVoteCount/petCount/followerCount/followingCount` 统计。

状态日志行返回：`id`、`userId`、`beforeStatus`、`afterStatus`、`reason`、`operatorId`、`operatorName`、`createdAt`。

封禁/解封规则：

- 状态变更与审计记录（`pm_user_status_logs`，含原因、操作人、前后状态）同一事务提交，管理员操作同时写入 RuoYi 操作日志。
- 原因必填且不超过 200 字；目标状态与当前状态相同时不落库、不写假日志。
- 管理端沿用 RuoYi `AjaxResult` 信封：校验失败与「用户不存在」均返回 HTTP `200` + `code=500` + 可直接展示的 `msg`
  （`账号状态未变化`、`封禁或解封原因不能为空`、`封禁或解封原因不能超过200字`、`账号状态必须为 active 或 disabled`、`用户不存在`）。
  这是管理端与 `/api/v1` 的已知差异，已登记在 `backend/docs/code-registry/changelog.md` 待整理清单。
- 封禁后账号状态立即生效：已有 Token 在小程序侧的下一次请求即返回 HTTP `401`、业务码 `1002`，Redis 登录态同时被清理；重新登录返回 HTTP `403`、业务码 `1003`「账号已被禁用」。
- 解封不恢复旧 Token，用户需重新登录；解封同样必须留原因。

白名单维护（管理端，需要 `pets:phoneWhitelist:*` 权限）：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/pet-admin/phone-whitelist/list` | 分页列表，只返回脱敏手机号、备注、启用状态、有效期、创建时间 |
| `GET` | `/pet-admin/phone-whitelist/{id}` | 单条详情（脱敏） |
| `POST` | `/pet-admin/phone-whitelist` | 新增：`{ phone, remark, expiresAt }`，`phone` 必须匹配 `^1[3-9]\d{9}$` |
| `PUT` | `/pet-admin/phone-whitelist` | 修改：`{ id, remark, enabled, expiresAt }`，不支持改号（换号先删后加） |
| `DELETE` | `/pet-admin/phone-whitelist/{ids}` | 删除（物理删除），删除后该号码立即无法完成注册 |

白名单判定 = 数据库中「启用且未过期」的号码 ∪ 环境变量应急白名单；数据库维护即时生效，不需要重启服务。
手机号以 AES-GCM 密文 + HMAC 索引落库，管理端与小程序接口都只返回脱敏值。

服务端配置：

| 配置项 | 环境变量 | 说明 |
| --- | --- | --- |
| `front.user.register.enabled` | `RUOYI_FRONT_USER_REGISTER_ENABLED` | 注册入口开关，默认 `true`；迁移期可兼容旧变量 |
| `front.phone.manual-auth.whitelist` | `RUOYI_FRONT_MANUAL_PHONE_WHITELIST` | 应急兜底白名单（逗号/分号/空白分隔），默认空；常态维护走管理端 |
| `front.rate-limit.limits.register` | `RUOYI_FRONT_RATE_LIMIT_REGISTER` | 单用户窗口内最大注册尝试次数，默认 `5` 次 / 60 秒 |
| `pets.phone.crypto.aes-key` | `RUOYI_FRONT_PHONE_AES_KEY`（小程序）/ `RUOYI_PHONE_AES_KEY`（管理端） | 两端必须是同一份值 |
| `pets.phone.crypto.hmac-key` | `RUOYI_FRONT_PHONE_HMAC_KEY` / `RUOYI_PHONE_HMAC_KEY` | 两端必须是同一份值，否则白名单 HMAC 索引对不上 |

审计：成功与失败尝试都写入 `pm_phone_auth_logs`，字段包含 `user_id`、`channel`（`register`/`wechat`）、
`phone_masked`、`phone_hash`、`result`、`reason`、`client_ip`，只保存脱敏手机号与 HMAC 索引，不保存明文。

当前实现状态（2026-11-20）：后端已按本节完成「Token + 用户信息 + 注册」三段式迁移，旧接口保留兼容。

- `POST /auth/token` 已实现：只签发 `{ token, tokenType, expiresIn, expiresAt }`，不返回资料和注册状态。
- `POST /auth/register` 已实现：`phone` + `nickname`（必填）+ `gender`/`city`（选填），返回完整 `UserProfile`。
- `GET /users/me` 已升级为全量资料：`city`、`phoneBound`、`phoneMasked`、`registrationStatus`、`accountStatus`、`createdAt`、`updatedAt`。
- 小程序前端已改为统一认证会话管理：请求前检查 Token、30 秒安全窗口、并发获取合并、用户资料刷新和 401 单次重放。
- 小程序注册浮层已提交 `{ phone, nickname, gender, city }`；H5 Mock 流程与测试环境真实接口联调均已通过。
- 迁移期兼容：`POST /auth/wechat/login`、`GET /auth/session`、`POST /auth/wechat/phone/manual` 保留可用（旧手工认证走同一套注册逻辑，昵称/性别/城市不写入）。
- 管理端「宠物社区 → 用户管理」页面复用 `/pet-admin/users` 查询认证域 + 社区资料 + 脱敏手机号，并支持封禁/解封（必须填原因）、
  封禁/解封历史与用户内容查看；封禁即时生效——`ruoyi-front` 在校验 Token 时回数据库复核账号状态，封禁或解封都会让签发早于该操作的旧 Token 失效。
- 白名单支持管理端维护：`pm_phone_whitelist` 表 + `/pet-admin/phone-whitelist` 接口 + 管理端「宠物社区 → 手机号白名单」页面。
- 端到端用例 `ManualPhoneAuthIntegrationTest` 覆盖：无 Token、格式错误、非白名单、成功绑定、重复提交、手机号被占用、账号禁用。
- `pm_user_phone.phone_hash` 已改为唯一索引；`USER_NOT_FOUND` 的业务码由 `1203` 调整为 `1204`，把 `1203` 让给本契约的 `REGISTRATION_PHONE_NOT_ALLOWED`。

### 5.2.3 注册完成后的前端状态规则

- 注册接口成功后，以响应中的 `UserProfile` 覆盖本地用户资料，不再单独依赖旧的 `phoneBound` 字段判断完整登录态。
- 完整登录态条件为：Token 有效、`registrationStatus=registered`、`accountStatus=active`。
- Token 缺失、过期或失效时先重新获取 Token，再刷新用户信息；用户未注册时恢复“手机号注册”浮层和原业务动作。
- 管理端封禁后，旧 Token 在下一次请求即被服务端判定失效（HTTP `401`、业务码 `1002`），小程序必须清理本地登录态后重新注册/登录；
  重新登录返回 HTTP `403`、业务码 `1003`「账号已被禁用」，前端以 Toast 展示，不进入业务页面。

### 5.4 更新当前用户：`PATCH /users/me`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `nickname` | string | 是 | 去首尾空格后 `1` 至 `20` 字符 | 用户名 |
| `gender` | integer | 是 | `0/1/2` | 性别 |
| `isGenderVisible` | boolean | 是 | `gender=0` 时必须为 `false` | 是否公开性别 |
| `birthday` | string | 是 | `YYYY-MM-DD` 或空字符串 | 生日 |
| `bio` | string | 是 | 最多 `60` 字符 | 简介 |
| `avatarFileId` | string | 否 | 由 `POST /media/images` 返回的媒体 ID；缺省或空字符串表示不修改头像 | 头像媒体 |

响应 `data`：更新后的 `UserProfile`。

### 5.4.1 获取与更新用户设置：`GET/PATCH /users/me/settings`

鉴权：必须携带有效 Token。设置采用独立资源，后续主题以外的偏好继续扩展同一接口，不混入 `UserProfile`。

`GET /users/me/settings` 响应 `data`：`UserSettings`。

`PATCH /users/me/settings` 请求体为部分更新：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `themeKey` | string | 否 | 必须为下表已登记键 | 主题稳定键 |

响应 `data`：更新后的完整 `UserSettings`。

主题键与前端完整令牌包一一对应。后端只校验并保存稳定键，不保存颜色值、不动态推导色阶。当前仅开放前四套为可选值，其余键保留给后续精修：

| `themeKey` | 原始色组 | 状态 | 说明 |
| --- | --- | --- | --- |
| `theme-01` | `#bd4d37/#52664e` | 启用 | 原陶红/鼠尾草绿，默认主题 |
| `theme-02` | `#1a1a1d/#e6397c` | 启用 | 暗色画布/玫红强调 |
| `theme-03` | `#122e8a/#f5efea` | 启用 | 米白画布/白色表面/深蓝选中与高亮 |
| `theme-04` | `#002ea6/#ffe76f` | 预留 | 克莱因蓝/松花黄 |
| `theme-05` | `#01847f/#f9d2e4` | 预留 | 马尔斯绿/玫瑰粉 |
| `theme-06` | `#ff770f/#000026` | 预留 | 爱马仕橙/深蓝 |
| `theme-07` | `#80d1c8/#f8f5d6` | 预留 | 蒂芙尼蓝/奶酪色 |
| `theme-08` | `#ff0000/#faead3` | 预留 | 中国红/淡黄色 |
| `theme-09` | `#492d22/#d8c7b5` | 启用 | 暖白画布/凡戴克棕高亮/浅卡其支持面 |
| `theme-10` | `#003153/#e5ddd7` | 预留 | 普鲁士蓝/雾灰 |

同步规则：

- 启动先读取本地主题，避免默认色闪动；登录完成后以服务端非空 `themeKey` 覆盖本地。
- 服务端 `themeKey=null` 时保留本地选择；本地不是默认主题时，登录后通过 `PATCH` 上报。
- 已登录用户确认选择后先本地预览并提交 `PATCH`；失败时回滚到上一主题并保留错误提示。
- 游客允许本地保存，登录后按上述规则同步。
- 当前阶段后端 `PATCH` 只接受“启用”状态的 4 个主题键；预留键在前端精修并通过验收后再提升为启用。
- `themeKey` 非法时返回 HTTP `400`、`code=INVALID_THEME_PRESET`。

表结构（已实现，`backend/sql/pets-me-community.sql` 与存量库脚本 `pets-me-user-setting-2026-11-23.sql`）：

```sql
CREATE TABLE `pm_user_setting` (
  `user_id` BIGINT NOT NULL,
  `theme_key` VARCHAR(32) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`user_id`),
  CONSTRAINT `ck_pm_user_setting_theme`
    CHECK (`theme_key` IS NULL OR `theme_key` REGEXP '^theme-(0[1-9]|10)$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

后端实现说明（2026-11-23 落地）：

- `UserSettingController` `/api/v1/users/me/settings`，需要 Token；未落库用户 `GET` 返回 `themeKey=null`，不抛错。
- `PATCH` 语义：`themeKey` 缺省（JSON 无该字段或 null）表示不改主题；传空字符串表示清空服务端选择，
  回到客户端本地主题。
- 当前可写入 `theme-01`、`theme-02`、`theme-03`、`theme-09`；`theme-04`～`theme-08`、`theme-10` 已登记但未开放。
- 非法或未开放主题返回 HTTP `400`；本服务响应信封使用数值业务码，`INVALID_THEME_PRESET` 对应 `1005`。

### 5.5 公开主页：`GET /users/{userId}/profile`

路径参数：`userId`。

响应 `data`：`PublicProfile`。

说明：

- 匿名可访问。
- 携带 Token 时，`posts[].isLiked`、`votes[].vote.hasVoted` 应返回当前用户状态。
- 私密字段是否展示由服务端结合 `isGenderVisible` 控制。
- `posts`、`votes` 只返回 `published` 内容；待审核和已驳回内容只能通过作者本人的“我的帖子 / 我的投票”和审核结果接口读取。
- 前端在公开内容区展示口径说明，不改变公开计数和列表范围。

### 5.5.0 用户搜索：`GET /users/search`

社区搜索和共同养护绑定入口共用。

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `keyword` | string | 是 | | 去首尾空格后不能为空 |
| `page` | integer | 否 | `1` | 页码 |
| `pageSize` | integer | 否 | `20` | 每页数量，上限 `50` |
| `petId` | string | 否 | | 绑定入口传入；传入时调用者必须是该宠物主管理员 |

响应 `data`：`PageResult<UserSearchItem>`。

匹配规则：

- 昵称使用 ngram 模糊匹配。
- `publicUserNo` 支持精确和前缀匹配。
- 不返回手机号、OpenID、UnionID 或内部鉴权字段。
- 传入 `petId` 时判断顺序为：`self`、`already_member`、`full`、`available`。
- 空 `keyword` 返回 `INVALID_ARGUMENT`，不得返回全量用户。

### 5.5.1 关注用户：`POST /users/{userId}/follow`

权限：登录用户；不能关注自己。

接口幂等：重复关注返回成功，不重复写入关系，不重复增加计数。

关注消息通知：

- 每次实际新建关注关系时，服务端向被关注者写入一条 `type=interaction` 的未读站内消息。
- 已关注状态下重复调用关注接口，不得重复写消息。
- 取消关注不写消息。
- 取消后再次关注属于新的关注事件；同一关注者对被关注者，以服务端时间为准，距上一条同关系关注通知未满 `24` 小时时不重复写消息，满 `24` 小时后可再写一条。
- 消息标题为“有人关注了你”，正文包含关注者昵称，`targetType=user`，`targetId` 为关注者用户 ID；点击后进入关注者公开主页。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `isFollowing` | boolean | 是 | 固定为 `true` |
| `followerCount` | integer | 是 | 被关注用户更新后的粉丝数 |

响应字段固定使用 `isFollowing`，不得返回 `following`。关注消息为服务端副作用，成功或限频跳过均不改变本接口响应结构。

### 5.5.2 取消关注：`DELETE /users/{userId}/follow`

权限：登录用户。

接口幂等：未关注时取消也返回成功，不重复递减计数。

响应 `data`：同关注接口，`isFollowing=false`。

### 5.5.3 粉丝列表：`GET /users/{userId}/followers`

Query：`page`、`pageSize`，规则同 §2.4。

响应 `data`：`PageResult<FollowUserItem>`。

`FollowUserItem`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `user` | UserSummary | 是 | 粉丝用户摘要 |
| `isFollowing` | boolean | 是 | 当前访问者是否关注该粉丝；匿名时 `false` |
| `followedAt` | string | 是 | 成为粉丝的时间 |

### 5.5.4 关注列表：`GET /users/{userId}/following`

Query 和响应结构同粉丝列表，`followedAt` 表示该用户关注目标的时间。

### 5.6 上传图片：`POST /media/images`

请求：`multipart/form-data`。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `file` | file | 是 | 图片二进制 |
| `width` | integer | 否 | 客户端读取到的图片宽度 |
| `height` | integer | 否 | 客户端读取到的图片高度 |

响应 `data`：`MediaFile`。

当前前端将上传结果对象放入发帖、投票和宠物保存的 `images/photos` 中；建议后端以 `fileId` 作为可信关联键，不以客户端传入的 `url` 为准。

### 5.6.1 上传视频：`POST /media/videos`（PRD 不做，仅保留占位）

视频上传尚未进入当前版本实现。后续补充契约时必须先确定：

- 文件大小、时长、编码格式、分辨率和码率限制。
- 是否经过应用服务器，还是使用 OSS 预签名地址由客户端直传。
- 是否需要异步转码、封面图、播放地址和转码状态。
- `MediaFile` 是否扩展 `mediaType`、`duration`、`posterUrl`、`transcodeStatus` 等字段。
- 视频临时文件、发布、引用计数和失败清理的生命周期。

在该契约冻结前，前端不得调用 `/media/videos`，后端不得按图片上传字段返回伪视频结果。

### 5.7 宠物分类树：`GET /pet-categories`

请求：无业务参数。

响应 `data`：`PetCategoryFirstLevel[]`。

说明：

- 停用分类也在响应中返回，由前端过滤，便于后台统一维护。
- 猫、狗的稳定识别依赖一级分类 `code/id`，当前 MBTI 只支持这两个分类。

### 5.7.1 省市区结构树：`GET /regions/tree`

请求：无业务参数。鉴权：匿名。

响应 `data`：`RegionTreeItem[]`（见 §4.23），只含启用项。

```json
[
  {
    "provinceId": 9,
    "provinceCode": "310000",
    "provinceDesc": "上海市",
    "citys": [
      {
        "cityId": 1073,
        "cityCode": "310100",
        "cityDesc": "上海市",
        "countys": [
          { "countyId": 10759, "countyCode": "310114", "countyDesc": "嘉定区" },
          { "countyId": 10764, "countyCode": "310120", "countyDesc": "奉贤区" }
        ]
      }
    ]
  }
]
```

说明：

- 结构稳定（省 34 / 市 366 / 县 3439），端上可在启动时一次拉取并本地缓存。
- 区域由管理端「宠物社区 → 省市区维护」维护，停用项不下发，但历史内容里的名称快照仍可展示。

### 5.7.2 IP 归属地：`GET /regions/locate`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `ip` | string | 否 | 当前请求真实客户端 IP | 显式传入时按该 IP 解析（IPv4） |

鉴权：匿名。

响应 `data`：`IpLocation`（见 §4.23）。

说明：

- 真实客户端 IP 由服务端从 `X-Real-IP`（nginx 覆盖写入）→ `X-Forwarded-For` 最左段 → `remoteAddr` 依次获取。
- 结果是「IP 归属地」而不是用户真实位置，端上文案建议写「IP 属地：江苏省」。
- 发帖/投票时服务端用同一链路把省份写进 `posts.province_id` / `province_name`，响应里的 `provinceName` 即该快照。

### 5.7.3 固定页面分享配置：`GET /share-configs?key=`

Query：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `key` | string | 是 | 页面配置键，当前为 `share-home`、`share-mine` |

鉴权：匿名。

响应 `data`：`ShareConfig`；配置不存在时该字段缺省（统一信封 `@JsonInclude(NON_NULL)`，等价于 `data=null`）。

说明：

- 该接口只服务首页、我的页等没有动态业务字段的固定页面。
- 帖子详情、投票详情、个宠主页和个人主页由前端按当前内容生成标题、首图和带 ID 的链接，不走该固定配置接口。
- 分享字段优先级统一为：页面动态字段 > 接口配置 > 本地默认值；空值继续向下回退。
- `enabled=false` 时接口仍返回完整配置，客户端据此关闭当前页分享菜单；配置不存在时客户端继续使用本地默认值。
- 缺少 `key` 参数或 `key` 不符合「小写字母、数字、连字符」规则时返回 HTTP `400` + 业务码 `1001`。
- 配置由管理端 `GET/POST/PUT/DELETE /pet-admin/share-configs` 维护，配置键创建后不可修改。

### 5.8 社区信息流与搜索：`GET /community/feed`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | integer | 否 | `1` | 页码 |
| `pageSize` | integer | 否 | `10` | 每页数量 |
| `contentType` | string | 否 | `all` | `all/post/vote` |
| `category` | string | 否 | `all` | 一级分类 ID 或 `all` |
| `sort` | string | 否 | `recommended` | `recommended/latest/hot` |
| `query` | string | 否 | 空字符串 | 搜索关键词 |

响应 `data`：`PageResult<Post | VotePost>`。

说明：

- 服务端需要过滤当前用户标记为“不感兴趣”的内容。
- 搜索覆盖帖子内容、投票问题；建议可同时匹配用户昵称、宠物名和话题。
- `recommended` 排序规则由后端定义，需要在契约中补充。
- 匿名和登录用户都可访问；登录用户的点赞、投票状态必须个性化。

### 5.9 帖子详情：`GET /community/posts/{postId}`

路径参数：`postId`。

响应 `data`：`Post`。

说明：

- 匿名和非作者只能读取 `published` 内容；作者本人可以读取自己的 `pending`、`rejected` 内容。
- 作者读取 `rejected` 内容时，`reviewRejectionReason` 必须返回最近一次人工驳回或下架原因，`reviewedAt` 返回对应完成时间。
- 该接口也是前端“审核结果”页读取原帖内容的唯一来源，不另建重复的帖子审核详情接口。

### 5.10 我的帖子：`GET /community/posts/mine`

Query：`page`、`pageSize`，规则同 §2.4。

响应 `data`：`PageResult<Post>`。

说明：

- 返回当前用户帖子（不含投票），按创建时间倒序，包含 `pending`、`published`、`rejected`。
- 列表项必须返回 `reviewStatus`；`rejected` 项同时返回 `reviewRejectionReason`，供“我的帖子”状态标识和审核结果入口使用。
- 公开 Feed 和公开主页仍只返回 `published` 内容。

### 5.11 发布帖子：`POST /community/posts`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `content` | string | 是 | 去首尾空格后 `1-1000` 字符 | 帖子正文 |
| `images` | MediaFile[] | 是 | `1` 至 `9` 项 | 第一项为封面 |
| `petId` | string | 是 | 可为空字符串 | 关联宠物 |
| `petCategoryL1Id` | string | 是 | 可为空字符串；关联宠物时建议必填 | 一级分类冗余字段 |
| `petIds` | string[] | 否 | 多宠物关联 ID 数组，最多 3 个；与 `petId` 同时传时以本字段为准 |
| `petCategoryL1Ids` | string[] | 否 | 关联一级分类数组，必须与 `petIds` 等长同序；实际分类以宠物档案为准 |

响应 `data`：创建后的 `Post`，需包含创建时间和初始点赞状态。

### 5.11.1 修改并重新提交帖子：`PUT /community/posts/{postId}/resubmit`

权限：仅帖子作者本人，且当前 `reviewStatus=rejected`。

请求体：与 §5.11 发布帖子一致，按完整内容替换原帖正文、图片和关联宠物。

响应 `data`：更新后的 `Post`，必须满足：

- `id` 与原帖子一致，不创建新帖子。
- `reviewStatus` 变为 `pending`。
- `reviewRejectionReason`、`reviewedAt` 在待审核响应中省略或为空。
- 不进入 Feed、搜索和公开主页，直到本次审核通过。

状态约束：

- `pending` 状态不允许重提，避免重复审核任务。
- `published` 状态不允许通过该接口修改。
- 重提成功后必须创建新的审核任务；旧审核记录保留用于追溯。

### 5.12 删除帖子：`DELETE /community/posts/{postId}`

路径参数：`postId`。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 被删除的帖子 ID |

权限：仅作者本人。

### 5.12.1 举报帖子或投票：`POST /community/reports`

权限：登录用户；同一用户对同一目标只允许一条有效举报，重复提交幂等。

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `targetType` | string | 是 | `post/vote` | 举报目标类型 |
| `targetId` | string | 是 | 目标必须可见 | 被举报内容 ID |
| `reason` | string | 是 | `1-64` 字符 | 举报原因 |
| `detail` | string | 否 | 最多 `500` 字符 | 补充说明 |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 举报 ID |
| `status` | string | 是 | `pending/accepted/rejected` |
| `createdAt` | string | 是 | 举报时间 |

### 5.13 帖子点赞：`POST /community/posts/{postId}/like`

请求体：无。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `isLiked` | boolean | 是 | 当前状态，应为 `true` |
| `likeCount` | integer | 是 | 更新后的总点赞数 |

接口应幂等：重复点赞不得重复计数。

### 5.14 取消帖子点赞：`DELETE /community/posts/{postId}/like`

响应 `data` 同点赞接口，`isLiked` 应为 `false`。

### 5.15 发起投票：`POST /community/votes`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `question` | string | 是 | 去首尾空格后 `1` 至 `100` 字符 | 投票问题 |
| `options` | VoteOptionInput[] | 是 | `2` 至 `4` 项；文字不得重复 | 投票选项与可选配图 |
| `images` | MediaFile[] | 是 | `0` 至 `3` 项，可为空数组 | 补充图片 |
| `durationHours` | integer | 是 | `24/48/72` | 开放时长 |
| `petId` | string | 是 | 可为空字符串 | 关联宠物 |
| `petCategoryL1Id` | string | 是 | 可为空字符串；关联宠物时建议必填 | 一级分类冗余字段 |

响应 `data`：创建后的 `VotePost`。

`VoteOptionInput`：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `text` | string | 是 | `1-30` 字符 | 选项文字 |
| `image` | MediaFile/null | 否 | 每个选项最多 1 张 | 选项配图 |

### 5.16 投票详情：`GET /community/votes/{voteId}`

路径参数：`voteId`。

响应 `data`：`VotePost`，可选附带 `reasons: VoteReason[]`（当前 Mock 返回前 3 条）。

说明：

- 匿名和非发起人只能读取 `published` 内容；发起人本人可以读取自己的 `pending`、`rejected` 内容。
- 发起人读取 `rejected` 内容时，`reviewRejectionReason` 和 `reviewedAt` 按 §4.15 返回。
- 该接口也是前端“审核结果”页读取原投票内容的唯一来源，不另建重复的投票审核详情接口。

### 5.17 我的投票：`GET /community/votes/mine`

Query：`page`、`pageSize`，规则同 §2.4。

响应 `data`：`PageResult<VotePost>`，按创建时间倒序。

说明：

- 返回当前用户发起的全部投票，包含 `pending`、`published`、`rejected`。
- `rejected` 项必须返回 `reviewRejectionReason`，供“我的投票”状态标识和审核结果入口使用。

### 5.17.1 我参与的投票：`GET /community/votes/participated`

权限：登录用户。

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | integer | 否 | `1` | 页码 |
| `pageSize` | integer | 否 | `10` | 每页数量 |

响应 `data`：`PageResult<VotePost>`，按当前用户最近参与时间倒序。

说明：

- 返回当前用户已提交过选票的投票，不包含仅发起但未参与的投票。
- 投票已截止仍保留在历史中。
- 排序用本人选票时间（`vote_ballots.created_at`）倒序表达参与时间；响应不额外返回 `participatedAt`。

### 5.17.2 修改并重新提交投票：`PUT /community/votes/{voteId}/resubmit`

权限：仅投票发起人本人，且当前 `reviewStatus=rejected`。

请求体：与 §5.15 发起投票一致，按完整内容替换问题、选项、图片、关联宠物和开放时长。

响应 `data`：更新后的 `VotePost`，必须满足：

- `id` 与原投票一致，不创建新的投票或帖子记录。
- `reviewStatus` 变为 `pending`，旧票数和理由不得带入新的审核展示；审核通过前不公开。
- `reviewRejectionReason`、`reviewedAt` 在待审核响应中省略或为空。
- 新的开放时长从重提成功时重新计算 `endsAt`。

状态约束：

- `pending` 状态不允许重复提交。
- `published`、已截止投票不允许通过该接口修改。
- 重提成功后必须创建新的审核任务，旧审核记录保留用于追溯。

### 5.18 提交投票：`POST /community/votes/{voteId}/participate`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `optionId` | string | 是 | 必须属于该投票 | 所选选项 |
| `reason` | string | 是 | 最多 `200` 字符，可为空字符串 | 投票理由 |

响应 `data`：更新后的 `VotePost`，至少包含新的票数、`hasVoted=true` 和 `selectedOptionId`。

约束：

- 同一用户对同一投票只能提交一次。
- 已截止投票不得提交。
- 重复提交返回 `VOTE_ALREADY_SUBMITTED`。

### 5.19 取消投票：`DELETE /community/votes/{voteId}/participate`

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `optionId` | string | 是 | 当前已选选项 |

响应 `data`：更新后的 `VotePost`，`hasVoted=false`、`selectedOptionId` 为空字符串，票数递减。

需确认投票截止后是否允许取消；前端当前仅按“当前已选”控制入口。

### 5.20 投票理由：`GET /community/votes/{voteId}/reasons`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | integer | 否 | `1` | 页码 |
| `pageSize` | integer | 否 | `10` | 每页数量 |

响应 `data`：`PageResult<VoteReason>`。

### 5.21 投票不感兴趣：`POST /community/votes/{voteId}/dismiss`

请求体：无。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `success` | boolean | 是 | 是否成功 |

建议作为用户级过滤记录，后续 Feed 不再返回该投票。

### 5.22 删除投票：`DELETE /community/votes/{voteId}`

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 被删除的投票 ID |

权限：仅发起人本人。需确认已有投票、理由和相关通知的级联处理策略。

### 5.23 我的宠物：`GET /pets`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `scope` | string | 否 | `owned` | `owned` 仅主管理、`care` 主管理加当前共同养护 |

响应 `data`：`PetSummary[]`。

说明：

- 主管理员新增宠物仍受最多 `3` 只限制；共同养护宠物不计入本人创建上限。
- `scope=care` 时按 `petId` 去重，每只宠物返回 `viewerRole`。
- 主管理宠物按 `sortOrder` 排序；共同养护宠物排在其后，按 `joinedAt` 倒序。
- 照片墙未公开时，列表摘要不向访客泄露 `photos`；`avatarUrl` 仍可作为宠物封面展示。

### 5.24 宠物详情：`GET /pets/{petId}`

路径参数：`petId`。

响应 `data`：`PetDetail`。

匿名可访问。主管理员和当前访问者角色由 `adminUserId/viewerRole/permissions` 返回。

- 主管理员和共同养护成员始终可以看到真实绝育状态和全部照片墙。
- 访客仅在 `isNeuteredVisible=true` 时获得 `neutered` 实际值，否则返回 `null`。
- 访客仅在 `wallPublic=true` 时获得 `photos` 和 `wall`；关闭公开时返回空照片数组和 `null` 墙配置，封面 `avatarUrl` 不受影响。
- 当前用户只有一张照片时，默认返回 `layoutId=1-a`、`mode=multi` 的 1:1 单张照片墙。

### 5.25 创建宠物：`POST /pets`

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `name` | string | 是 | 去首尾空格后 `1` 至 `30` 字符 | 宠物名 |
| `categoryId` | string | 是 | 有效且启用的二级分类 ID | 分类 |
| `gender` | string | 是 | `male/female/unknown` | 性别 |
| `birthday` | string | 是 | 日期或空字符串 | 生日 |
| `homeDate` | string | 是 | 日期或空字符串 | 到家日期 |
| `neutered` | boolean | 是 | | 是否绝育 |
| `isNeuteredVisible` | boolean | 否 | 默认 `false` | 是否公开绝育状态 |
| `wallPublic` | boolean | 否 | 默认 `true` | 是否公开照片墙 |
| `personality` | string[] | 是 | `1` 至 `5` 个 | 性格标签 |
| `intro` | string | 是 | 最多 `120` 字符 | 简介 |
| `avatarFileId` | string | 是 | 当前用户已上传的媒体 ID | 封面媒体 |
| `photos` | MediaFile[] | 是 | `1` 至 `9` 项，第一项为封面 | 照片墙候选照片 |
| `sortOrder` | integer | 是 | `0-2` | 用户宠物列表顺序 |
| `wall` | PetWall | 否 | | 创建时可直接保存照片墙；只有一张照片时默认使用 `1-a` |

响应 `data`：创建后的 `PetDetail`。

当前性格标签选项：`亲人、黏人、活泼、安静、好奇、独立、慢热、胆小`。

`avatarFileId` 必须与 `photos[0].fileId` 一致。创建请求中的 `wall.photoIds` 使用 `photos[].fileId`，
响应中的 `wall.photoIds` 使用持久化后的 `PetPhoto.id`。

### 5.26 更新宠物：`PATCH /pets/{petId}`

请求体字段同创建接口，但所有业务字段均可选；字段缺失表示不修改，显式传空字符串表示清空。

`isNeuteredVisible` 和 `wallPublic` 同样通过该接口更新。照片墙公开开关只在创建或编辑宠物档案时修改，不新增独立公开切换接口。

响应 `data`：更新后的 `PetDetail`。

### 5.26.1 更新照片墙：`PUT /pets/{petId}/wall`

权限：仅宠物主管理员。

请求体：`PetWall`。`photoIds` 和 `singlePhotoId` 只能引用该宠物已有的 `pet_photos.id`（也接受对应的 `media_file_id`）。

响应 `data`：更新后的 `PetWall`。

两步写入约定：客户端保存照片墙的顺序固定为「先 `PATCH /pets/{petId}` 整体替换照片，再 `PUT /pets/{petId}/wall` 保存墙体」，
第二步携带的是第一步之前读到的 `pet_photos.id`。因此 `PATCH /pets/{petId}` 的 `photos` 整体替换**必须复用同一
`media_file_id` 的照片 ID**，只有新增照片才分配新 ID；否则第二步的 `photoIds` 会全部失效并被判成 400
（历史缺陷：整体删除再插入导致 `pet_photos.id` 抖动）。

照片整体替换后，仅当墙体引用的照片确实被删除时才重置该宠物的照片墙；重复保存同一批照片不得清空照片墙。

### 5.27 删除宠物：`DELETE /pets/{petId}`

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 被删除的宠物 ID |

权限：仅宠物主管理员。删除后主管理员身份、共同养护关系和权限同步失效；历史帖子和投票按原账号规则处理。

### 5.27.1 共同养护管理：`GET /pets/{petId}/co-care`

权限：主管理员或当前有效共同养护成员。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `petId` | string | 是 | 宠物 ID |
| `viewerRole` | string | 是 | `admin/member` |
| `admin` | UserSummary | 是 | 唯一主管理员 |
| `members` | CoCareMember[] | 是 | 当前有效成员 |
| `memberCount` | integer | 是 | 当前成员数，不含主管理员 |
| `memberLimit` | integer | 是 | 一期为 `1` |
| `availableSlots` | integer | 是 | `memberLimit - memberCount` |
| `timelinePublic` | boolean | 是 | 时间线对外开关 |
| `permissions` | CoCarePermissions | 是 | 当前用户权限 |

`CoCareMember`：`membershipId`、`userId`、`nickname`、`avatarUrl`、`joinedAt`、`boundById`。

### 5.27.2 绑定共同养护成员：`POST /pets/{petId}/members`

权限：仅宠物主管理员。

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `userId` | string | 是 | 目标用户 ID |

服务端必须在同一事务内锁定宠物事实并校验：主管理员身份、目标用户有效、非主管理员本人、
相同关系优先幂等、成员名额、唯一 `(petId,userId)` 和唯一槽位。

响应 `data`：`membershipId`、`petId`、`userId`、`role=member`、`joinedAt`、
`created`、`memberCount`、`memberLimit`、`availableSlots`。

首次创建 `201`，重复有效关系 `200 + created=false`。

### 5.27.3 移除共同养护成员：`DELETE /pets/{petId}/members/{userId}`

权限：仅宠物主管理员；目标必须是当前有效普通成员，不允许移除主管理员。

成功返回 `204`；已无有效关系时仍按幂等成功处理。删除关系后写 `pet_care_member_logs`，
保留时间线节点、原作者和账号数据。

### 5.27.4 主动退出共同养护：`POST /pets/{petId}/co-care/leave`

权限：仅当前有效普通成员，不能代他人退出，主管理员调用返回 `ADMIN_CANNOT_LEAVE`。

成功返回 `204`；重复退出按幂等成功处理。退出后立即失效权限，历史节点署名不变。

### 5.28 健康记录列表：`GET /pets/{petId}/care-records`

权限：仅宠物主管理员；共同养护成员不获得健康记录权限。

响应 `data`：`CareRecord[]`，建议按发生时间倒序。

### 5.29 新增健康记录：`POST /pets/{petId}/care-records`

权限：仅宠物主管理员。

请求体：

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `type` | string | 是 | `vaccine/deworm/neuter/checkup/visit/grooming/medication/other-treatment` | 记录类型 |
| `title` | string | 是 | 去首尾空格后非空 | 名称 |
| `productName` | string | 是 | 可为空字符串 | 产品名称 |
| `happenedAt` | string | 是 | 合法 `YYYY-MM-DD` | 发生日期 |
| `nextDueAt` | string | 是 | `YYYY-MM-DD` 或空字符串 | 下次到期日期 |

响应 `data`：创建后的 `CareRecord`。

### 5.29.1 修改健康记录：`PUT /pets/{petId}/care-records/{recordId}`

权限：仅宠物主管理员。请求体同新增健康记录，完整替换可编辑字段。

修改后必须同步更新来源时间线事件中可共享的标题、发生时间和 `careType`。

响应 `data`：更新后的 `CareRecord`。

### 5.30 宠物时间线：`GET /pets/{petId}/timeline`

鉴权：可选 Token。

Query：`order=desc|asc`、`year`、`month`、`page`、`pageSize`。

- 主管理员和当前有效成员可读取全部未删除节点，包括其他成员创建的 `private` 节点。
- 外部访客仅在 `timelinePublic=true` 时读取，且只返回 `visibility=public` 的节点。
- 总开关关闭时，外部列表和节点详情均不可读取。
- 分页总数和游标必须基于当前访问者可见结果计算。

响应 `data`：`PetTimeline`。`events` 默认按 `occurredAt DESC, id DESC` 稳定排序；同一发生时间不得使用 `createdAt` 参与排序。请求 `order=asc` 时仅将发生时间方向反转为升序。

### 5.30.0 时间线节点详情：`GET /pets/{petId}/timeline/nodes/{nodeId}`

按当前访问者重新执行节点读取权限；节点不属于路径宠物、已删除或访客无权查看时返回 `TIMELINE_NODE_NOT_FOUND`。

### 5.30.1 新增时间线节点：`POST /pets/{petId}/timeline/nodes`

权限：主管理员或当前有效成员。

请求字段：`title`、`body`、`photos`、`occurredAt`、`visibility`、`spacetimeSourceId`。

- `occurredAt` 缺省为服务端当前时间。
- `visibility` 缺省为 `private`。
- `photos` 最多 3 张；数组顺序由用户排序决定，服务端必须原序保存，首图作为时间线主图。
- `spacetimeSourceId` 可选。不传时创建普通手写记录；传入时必须指向路径宠物下、当前用户有权编辑的 `origin=manual` 记录。
- 来源记录尚未分组时，服务端在同一事务内创建错位时空组并关联来源记录与新记录；来源记录已分组时，新记录直接加入原组。
- 新记录、来源记录和新组必须处于同一宠物；一个时间线记录最多属于一个错位时空组。
- 创建节点、建立分组和写入关联必须同一事务提交。任一步失败时，新节点和分组关联均不得落库。
- `createdBy`、`updatedBy` 均由服务端取当前登录用户。
- 响应 `data`：创建后的 `TimelineEvent`，HTTP `201`。

### 5.30.2 修改时间线节点：`PATCH /pets/{petId}/timeline/nodes/{nodeId}`

只能按白名单部分更新 `title/body/photos/occurredAt/visibility`。字段缺失不修改，不能修改 `id/petId/createdBy/createdAt`。

权限：

- 主管理员可管理全部节点。
- 当前有效成员只能管理 `createdBy=本人` 的节点。
- 退出或移除后的历史作者不再获得节点管理权。
- 每次修改刷新 `updatedBy/updatedAt`，原作者不变。

响应 `data`：更新后的 `TimelineEvent`。

待补充：

- 已实现：事件响应在 `photos`（展示用 URL）之外增加 `photoFiles`（稳定引用），两者同序同数量。
- `photoFiles` 元素为 `{ fileId, url, width, height }`；前端编辑已有事件时用 `photoFiles[].fileId` 回填，
  展示仍用 `photos[].url`。
- 修改事件不传 `photos` 表示不动照片；传了就是整体替换，因此编辑时必须带上已有 `fileId`。
- `photos` 与 `photoFiles` 必须同序同数量；用户调整图片顺序时，服务端按新数组顺序整体保存。

### 5.30.3 修改单条可见性：`PATCH /pets/{petId}/timeline/nodes/{nodeId}/visibility`

请求字段：`visibility=public|private`。权限同节点编辑。

只更新节点可见性和 `updatedBy/updatedAt`，不得覆盖标题、正文、照片或发生时间。

### 5.30.4 删除时间线节点：`DELETE /pets/{petId}/timeline/nodes/{nodeId}`

权限同节点编辑，成功返回 `204`。自动来源节点删除时必须同步处理来源关联，不能留下可再次同步的孤儿事实。

删除错位时空组内手写记录时，必须在同一事务内移除其分组关联：

- 删除后组内仍有至少 2 条有效记录时，保留原组及原组 ID。
- 删除后仅剩 1 条有效记录时，将剩余记录的 `spacetimeGroupId` 清空并删除该组，不得保留单条记录的分组。
- 删除后无剩余记录时，删除该组。
- 单条 `visibility` 调整只影响当前查看者能否看到节点，不触发自动解散。

### 5.30.5 修改时间线总开关：`PATCH /pets/{petId}/timeline/settings`

请求字段：`timelinePublic`。权限：仅宠物主管理员。

只更新 `pets.timeline_public`，不得批量修改任何节点的 `visibility`、作者或更新时间。

### 5.30.6 错位时空整组读取：`GET /pets/{petId}/timeline/spacetime-groups/{groupId}`

鉴权：可选 Token。权限和隐私过滤与 `GET /pets/{petId}/timeline` 一致。

- 主管理员和当前有效成员可读取组内全部有效手写记录；外部访客还必须满足时间线总开关开启且单条记录公开。
- 仅允许读取当前路径宠物下、当前查看者可见的 `origin=manual` 记录。
- 当前查看者可见记录不足 2 条，或组不属于路径宠物时，返回 `TIMELINE_SPACETIME_GROUP_NOT_FOUND`。
- 响应 `events` 按 `occurredAt DESC, id DESC` 排列，最新记录位于首位；不得使用 `createdAt` 参与排序。
- 从组内任意可见节点打开均请求同一组，返回内容一致；关闭弹窗由前端恢复原时间线滚动位置。
- 外部访客不展示署名属于前端展示规则；响应不得包含当前查看者无权阅读的节点、照片或文字，其余作者字段沿用现有 `TimelineEvent` 权限口径。

响应 `data`：`TimelineSpacetimeGroup`。

### 5.31 宠物榜单：`GET /rankings/pets`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `period` | string | 否 | `week` | `week` 上周、`month` 上月 |
| `category` | string | 否 | `all` | 一级分类 ID 或 `all` |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `period` | string | 是 | 回显周期 |
| `category` | string | 是 | 回显分类 |
| `periodStart` | string | 是 | 统计开始日期 |
| `periodEnd` | string | 是 | 统计结束日期 |
| `publishedAt` | string | 是 | 榜单正式发布时间 |
| `items` | PetRankingItem[] | 是 | 已结算榜单 |
| `myPets` | PetRankingItem[] | 是 | 当前用户上榜宠物；匿名时为空数组 |

榜单发布后应固定名次和获赞数，不随实时点赞变化。

### 5.33 宠物获赞信息：`GET /pets/{petId}/popularity`

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `like` | object | 是 | 喜欢状态与获得喜爱数统计 |
| `weeklyRank` | object | 是 | 周榜信息 |

`like`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `isLiked` | boolean | 是 | 当前用户是否已点赞 |
| `weeklyCount` | integer | 是 | 本周获得喜爱数 |
| `totalCount` | integer | 是 | 累计获得喜爱数 |
| `weekStart` | string | 是 | 本周开始日期 |
| `weekEnd` | string | 是 | 本周结束日期 |
| `updatedAt` | string | 是 | 本周统计最近更新时间；必须非空，取 `pet_weekly_stats.updated_at`，无记录时由服务端确保零值统计行后返回 |

`weeklyRank`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `isRanked` | boolean | 是 | 是否进入已发布周榜 |
| `rank` | integer | 是 | 名次；未上榜为 `0` |
| `likeCount` | integer | 是 | 榜单统计获赞；未上榜为 `0` |
| `categoryL1Id` | string | 是 | 一级分类 ID |
| `categoryName` | string | 是 | 一级分类展示名 |
| `periodStart` | string | 是 | 榜单开始日期 |
| `periodEnd` | string | 是 | 榜单结束日期 |
| `publishedAt` | string | 是 | 榜单发布时间 |

### 5.34 宠物点赞：`PUT /pets/{petId}/like`

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `liked` | boolean | 是 | `true` 点赞，`false` 取消 |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `isLiked` | boolean | 是 | 更新后状态 |
| `changedAt` | string | 是 | 状态变更时间 |

接口应幂等。当前前端只使用 `isLiked`，但建议同时返回最新本周和累计获赞数。

### 5.35 MBTI 题库：`GET /mbti/questions`

Query：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `species` | string | 是 | `cat` 或 `dog` |

响应 `data`：`MbtiQuestion[]`。

当前前端从每维基础题中随机抽 `4` 题；每维需要至少 `4` 道基础题和 `1` 道决胜题。

### 5.36 保存 MBTI 结果：`POST /pets/{petId}/mbti-results`

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `result` | MbtiResult | 是 | 完整测试结果 |

响应 `data`：`MbtiResultRecord`。

权限：仅宠物主管理员；当前只允许猫、狗。

### 5.37 MBTI 历史：`GET /pets/{petId}/mbti-results`

响应 `data`：`MbtiResultRecord[]`，按 `createdAt` 倒序，当前页面只使用第一项。

### 5.38 消息列表：`GET /messages`

Query：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `type` | string | 否 | `all` | `all/interaction/service/system` |

响应 `data`：`Message[]`，按时间倒序。`service` 是正式消息类型，不得由前端永久过滤。

审核结果消息要求：

- 审核通过或驳回使用 `type=system`。
- 帖子审核消息使用 `targetType=post_review`，投票审核消息使用 `targetType=vote_review`，`targetId` 为对应内容 ID。
- `title` 明确区分“内容已通过审核”“内容未通过审核”，`body` 对被驳回内容给出可直接阅读的驳回原因摘要。
- 客户端点击后进入 `/packages/profile/pages/audit-result/index`，再通过帖子或投票详情接口读取完整审核状态和原因。
- 每次审核通过或驳回都必须生成独立消息；去重键应包含审核任务或轮次，不得只使用内容 ID 与结果，否则第二次驳回会被误判为重复消息。

管理端站内信（需要 `pets:message:list` 查看、`pets:message:send` 发送）：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/pet-admin/messages/list` | 分页查询站内信；支持 `userId`、`type`（`interaction`/`service`/`system`）、`isRead`、`keyword`（标题/正文），行内带收件人昵称与公开用户号 |
| `GET` | `/pet-admin/messages/stats` | 顶部统计：`total`、`unread`、`interaction`、`service`、`system` |
| `POST` | `/pet-admin/messages/send` | 人工补发系统通知：`{ userIds?, sendToAll?, title, body }`，只写 `type=system`、`targetType=none`，标题 1-64 字、正文 1-500 字，单次最多 500 人，并记入操作日志 |

约束：

- 互动、服务、审核结果消息只能由业务事件写入，管理端不得编辑或伪造。
- 人工发送写入 `payload={"source":"admin"}`，便于后续区分自动消息与运营消息。
- 站内信发送失败或人数超限直接返回错误，不做部分静默成功。

### 5.39 标记消息已读：`POST /messages/read`

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `type` | string | 是 | `all/interaction/service/system` |

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `success` | boolean | 是 | 是否成功 |

## 六、后端需确认的关键冲突

以下问题是前后端评审的优先项：

1. 帖子删除和投票删除的具体级联策略是否需要在数据库中保留历史引用。
2. 投票截止后是否允许取消，取消后原理由是否保留。
3. 宠物分类的缓存时间、后台维护方式和停用分类的客户端展示规则。
4. MBTI 结果是否由后端重算校验，以及题库版本升级和历史结果保留策略。
5. 榜单同分、周/月时区、结算频率和发布后实时点赞数展示规则。
6. 同一普通成员退出后重新绑定，是否恢复其对旧节点的管理权。
7. 共同养护成员上限从 `1` 提升到 `2` 的产品时间和后台配置方式。

### 5.40 页面配置：`GET /page-assets`

运营按 key 配置页面图片位，小程序不需要发版即可换图和换跳转。典型用途：

| key 示例 | 用途 | 图片数量 |
| --- | --- | --- |
| `home-banner` | 首页 Banner 轮播 | 多张，按顺序 |
| `activity-spring` | 活动专题头图 | 1～多张 |

**与分享配置（§5.42）的分工**：本接口只管「图片位 + 点击跳转」，服务 Banner、活动头图等运营位；
分享卡片的标题、分享图和站内链接由 `GET /share-configs`（`pm_share_config`）维护。两者互不覆盖，
也不共用 key：页面配置的 key 由运营自拟，分享配置的 key 固定为 `share-home`、`share-mine`。

Query：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `key` | string | 否 | 单个页面配置 key |
| `keys` | string | 否 | 多个 key，逗号分隔（兼容中文逗号、分号与空白），最多 20 个 |

`key` 与 `keys` 至少传一个，否则返回 HTTP `400`、`code=1001`。

响应 `data`：`PageAssetGroup[]`，按请求顺序返回：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `key` | string | 是 | 本次请求的配置 key |
| `images` | PageAssetImage[] | 是 | 该 key 下已启用的图片；没有配置时为空数组 |

`PageAssetImage`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | string | 是 | 配置 ID |
| `fileId` | string | 是 | 媒体文件 ID（`media_files.id`） |
| `url` | string | 是 | 图片地址 |
| `width` | integer | 是 | 图片宽（服务端上传解析结果） |
| `height` | integer | 是 | 图片高 |
| `title` | string | 是 | 运营标题/文案，可为空字符串 |
| `sortOrder` | integer | 是 | 同 key 下的排序，小的在前 |
| `jumpType` | string | 是 | 点击跳转方式，取值见下表；无跳转时为 `none` |
| `jumpPath` | string | 是 | 与 `jumpType` 匹配的跳转目标；`none` 时固定为空字符串 |

`jumpType` 取值：

| 取值 | 点击行为 | 端上动作 | `jumpPath` 约束 |
| --- | --- | --- | --- |
| `none` | 不响应点击 | 无 | 必须为空字符串 |
| `page` | 打开小程序普通页面 | `wx.navigateTo` | 单个 `/` 开头，可带 query；不得含空白与 `://` |
| `tab` | 切换底部 tab 页 | `wx.switchTab` | 单个 `/` 开头，不接受 query |
| `webview` | 打开网页 | 网页容器（webview 页） | `http://` 或 `https://` 完整地址，正式环境建议 https |
| `copy` | 复制文本（微信号、口令等） | `wx.setClipboardData` | 非空文案，≤512 字符 |

规则：

- 匿名可读；`key` 只允许小写字母、数字与短横线（`^[a-z0-9][a-z0-9-]{0,63}$`），大小写不敏感（服务端转小写）。
- 只返回 `enabled=true` 的配置，按 `sortOrder`、`id` 升序。
- 未配置或已全部停用的 key 返回空数组，前端不用判空。
- 图片地址与宽高一律以服务端上传解析结果为准，不接受客户端传值。
- 跳转路径由服务端按 `jumpType` 校验形态；`none` 会强制清空 `jumpPath`，避免停用跳转后残留旧地址。
- 客户端必须按 `jumpType` 选择跳转 API：`tab` 用 `wx.switchTab`，其余页面用 `wx.navigateTo`；
  `webview` 需要小程序侧提供承载页并做域名白名单；`none` 时图片不可点击。

管理端维护（需要 `pets:pageAsset:list|add|edit|remove|upload`）：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/pet-admin/page-assets/list` | 分页列表，支持 `assetKey`、`enabled`、`keyword`（标题/备注/key） |
| `GET` | `/pet-admin/page-assets/keys` | 配置键概览：`key`、`total`、`enabledCount` |
| `GET` | `/pet-admin/page-assets/{id}` | 单条详情 |
| `POST` | `/pet-admin/page-assets` | 新增：`{ assetKey, fileId, title?, sortOrder?, enabled?, jumpType?, jumpPath?, remark? }`，`fileId` 必须来自上传接口 |
| `PUT` | `/pet-admin/page-assets` | 修改：`{ id, assetKey?, title?, sortOrder?, enabled?, jumpType?, jumpPath?, remark? }`；不传跳转字段保持原值，改成 `none` 会清空 `jumpPath`；不支持换图，换图请删除后重新上传 |
| `DELETE` | `/pet-admin/page-assets/{ids}` | 删除多条；图片在没有其他引用时回收 |
| `POST` | `/pet-admin/page-assets/upload` | 上传图片（`multipart file`），复用小程序媒体管线校验与重编码，返回 `{ fileId, url, width, height }` 并置为已发布 |

约束：

- 同一个 key 下同一张图片只能配置一次（唯一键 `(asset_key, media_file_id)`）。
- 图片类型、大小与像素上限沿用媒体规则（jpg/png/webp/gif）。
- 删除配置按引用计数回收媒体文件，不做物理删除以外的批量清理。
- 跳转字段落库为 `jump_type` / `jump_path`，数据库 CHECK 限定 `jump_type IN ('none','page','tab','webview','copy')`。
- 存量库升级：`backend/sql/pets-me-page-assets-jump-2026-11-23.sql`（一次性执行，默认 `none`，升级后行为不变）。

### 5.41 协议规范列表与详情

#### 小程序列表：`GET /policies`

鉴权：否。

响应 `data`：`PolicySummary[]`，只返回已启用协议，按 `sortOrder`、`keyword` 升序。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `keyword` | string | 是 | 稳定协议关键字，全局唯一 |
| `title` | string | 是 | 展示名称 |
| `sortOrder` | integer | 是 | 列表排序，小的在前 |
| `updatedAt` | string | 是 | 最近更新时间，ISO 8601 |

设置页“协议与规范”只调用该接口生成入口，不读取本地协议清单。

#### 小程序详情：`GET /policies/{keyword}`

鉴权：否。

`keyword` 使用 URL 编码；未找到或协议已停用时返回 HTTP `404`、`code=POLICY_NOT_FOUND`。

响应 `data`：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `keyword` | string | 是 | 稳定协议关键字 |
| `title` | string | 是 | 协议标题 |
| `content` | string | 是 | 可直接交给小程序 `rich-text` 的 HTML |
| `updatedAt` | string | 是 | 最近更新时间，ISO 8601 |

协议页通过路由参数 `keyword` 直接调用详情接口，不从列表接口反查。设置页入口、登录浮层和其他深链调用方都使用同一规范关键字。

关键字约束：

- `keyword` 使用小写字母、数字和短横线，格式为 `^[a-z0-9][a-z0-9-]{0,63}$`。
- 创建后不可修改；修改关键字会破坏设置页入口、登录确认和外部深链。
- 首期固定关键字：

  | keyword | 默认标题 | 特殊约束 |
  | --- | --- | --- |
  | `privacy` | PetsMe用户隐私协议 | `privacy` 必须保持启用且不可删除 |
  | `community-guidelines` | 社区内容规范 | 可修改标题、正文、排序和启用状态 |
  | `disclaimer` | 免责声明 | 可修改标题、正文、排序和启用状态 |

- 管理后台可新增其他关键字；前端未知关键字使用通用协议图标，不依赖固定枚举。
- `content` 仅允许安全的富文本标签；服务端入库和下发前必须过滤脚本、事件属性和危险 URL。

#### 管理后台协议配置

权限：`pets:policy:list`、`pets:policy:add`、`pets:policy:edit`、`pets:policy:remove`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/pet-admin/policies/list` | 分页列表，支持 `keyword`、`title`、`enabled`、`pageNum`、`pageSize` |
| `GET` | `/pet-admin/policies/{keyword}` | 单条详情，包含全文和停用项 |
| `POST` | `/pet-admin/policies` | 新增：`{ keyword, title, content, enabled?, sortOrder?, remark? }` |
| `PUT` | `/pet-admin/policies/{keyword}` | 修改：`{ title?, content?, enabled?, sortOrder?, remark? }`，请求体不得修改 `keyword` |
| `DELETE` | `/pet-admin/policies/{keyword}` | 删除普通协议；`privacy` 不允许删除 |

管理端菜单：

| menu_id | 菜单 | 父级 | 路径 / 组件 | 权限 | 图标 |
| --- | --- | --- | --- | --- | --- |
| `21047` | 协议配置 | `21000` 宠物社区，排序 `13` | `policies` / `pets/policies/index` | `pets:policy:list` | `documentation` |
| `21048` | 协议新增 | `21047` | 按钮 | `pets:policy:add` | `#` |
| `21049` | 协议修改 | `21047` | 按钮 | `pets:policy:edit` | `#` |
| `21050` | 协议删除 | `21047` | 按钮 | `pets:policy:remove` | `#` |

表结构（已实现，`backend/sql/pets-me-community.sql` 与存量库脚本 `pets-me-policy-2026-11-23.sql`）：

```sql
CREATE TABLE `pm_policy` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `keyword` VARCHAR(64) NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `content` MEDIUMTEXT NOT NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `sort_order` INT NOT NULL DEFAULT 0,
  `remark` VARCHAR(255) NOT NULL DEFAULT '',
  `created_by` BIGINT DEFAULT NULL,
  `updated_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_policy_keyword` (`keyword`),
  KEY `idx_pm_policy_enabled_sort` (`enabled`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

初始化至少写入 `privacy`、`community-guidelines`、`disclaimer` 三条记录。正式运营正文由产品提供，不把前端占位文案作为后端初始内容。

后端实现说明（2026-11-23 落地）：

- `PolicyController` `/api/v1/policies`、`/api/v1/policies/{keyword}`，均匿名可读（已加入 `FrontSecurityConfig` 白名单）。
- `PolicyAdminController` `/pet-admin/policies/*`，权限 `pets:policy:list|add|edit|remove`，菜单 21047-21050
  （宠物社区 → 协议配置，页面 `ruoyi-ui/src/views/pets/policies/index.vue`）。
- 新增时 `keyword` 必填并校验格式；`PUT` 请求体里的 `keyword` 与路径不一致直接拒绝（关键字不可修改）。
- `privacy` 不允许删除、不允许停用；只能改标题、正文与排序。
- 正文入库前与下发前各过滤一次：保留排版标签与 http(s)/mailto 链接，去掉 `script`/`style`/`iframe`/`form`
  一类可执行节点、所有 `on*` 事件属性与 `javascript:` 链接（jsoup 白名单）。
- 未找到或已停用返回 HTTP `404`；本服务响应信封使用数值业务码，`POLICY_NOT_FOUND` 对应 `2008`。

## 七、前端反向审计与剩余缺口

2026-11-19 已从前端 service、页面动作和 Mock 开关完成反向审计。

2026-11-20 审核重提闭环已完成前后端联调，已有业务 Mock 均已关闭。2026-11-23 新增协议配置和用户设置接口，后端落地前保留 `policy.list`、`policy.detail`、`settings.detail`、`settings.save` 四个显式 Mock：

| 能力 | 状态 |
| --- | --- |
| `vote.participated-votes` | 已接 `GET /community/votes/participated`，Mock 关闭 |
| `pet.timeline-update` | 事件响应新增 `photoFiles`，编辑用 `fileId` 回填，Mock 关闭 |
| `community.review-detail` | 复用 `GET /community/posts/{postId}` 的 `reviewStatus`/`reviewRejectionReason`/`reviewedAt`，Mock 关闭 |
| `community.resubmit-post` | 已接 `PUT /community/posts/{postId}/resubmit`，Mock 关闭 |
| `vote.review-detail` | 复用 `GET /community/votes/{voteId}` 的审核结果字段，Mock 关闭 |
| `vote.resubmit-vote` | 已接 `PUT /community/votes/{voteId}/resubmit`，Mock 关闭 |
| `policy.list` | 已接 `GET /policies`，后端已实现，可关 Mock |
| `policy.detail` | 已接 `GET /policies/{keyword}`，后端已实现，可关 Mock |
| `settings.detail` | 已接 `GET /users/me/settings`，后端已实现，可关 Mock |
| `settings.save` | 已接 `PATCH /users/me/settings`，后端已实现，可关 Mock |

前端待处理但不需要新增接口：

- 我的帖子、我的投票已由后端返回 `PageResult`，页面尚未增加翻页 UI。
- 消息页仍过滤 `service` 类型，需要按 PRD 改为展示服务消息。
- 举报接口已存在，但页面尚未提供举报入口。
- `/media/images` 后端忽略客户端 `width/height`，以后端解析结果为准。
- 审核结果页、我的帖子/投票状态和公开主页口径说明已由前端实现，审核结果字段与重提接口已由后端落地，Mock 已关闭。

原本需要补充契约或后端能力的项，2026-11-19 已全部落地：

- 发帖多宠关联：`petIds` / `petCategoryL1Ids` 入参，`petIds` / `linkedPets` 出参，落 `post_pets` 表（最多 3 只）。
- 时间线编辑已有照片：事件响应新增 `photoFiles`（`fileId`/`url`/`width`/`height`）。
- “我参与的投票”历史：新增 `GET /community/votes/participated`，按本人选票时间倒序分页。
- 健康记录扩展为疫苗、驱虫、绝育、体检、就诊、洗护、用药和其他治疗；新增洗护值 `grooming`，健康记录与来源时间线共用同一枚举。

仍待产品确认（不进本期）：

- 视频上传 `POST /media/videos`：PRD §2.2「明确不做（一期）」已把视频列入不做范围，
  因此不新增该接口；若二期开放视频，需要同时补上传、转码、封面、机审和存储配额方案。

## 八、变更记录

| 日期 | 版本 | 内容 |
| --- | --- | --- |
| 2026-12-01 | v0.27 | 明确照片墙两步写入约定：`PATCH /pets/{petId}` 整体替换照片时必须复用同一 `media_file_id` 的 `pet_photos.id`，否则随后的 `PUT /pets/{petId}/wall` 必然 400；仅当被引用照片被删除时才重置照片墙。实现口径变更，不影响字段与路径 |
| 2026-11-30 | v0.26 | 新增「错位时空」时间线分组契约：仅手写记录可参与，同一宠物使用 `spacetimeGroupId` 扁平分组；新增节点支持传 `spacetimeSourceId` 原子建组或入组，新增整组读取接口；组内与主时间线均按发生时间倒序、ID 倒序，创建时间不参与排序；手写记录降至不足 2 条时自动解散；图片最多 3 张且数组顺序即用户排序 |
| 2026-11-30 | v0.25 | 发帖正文调整为必填，请求与响应模型统一约束为去首尾空格后 `1-1000` 字符 |
| 2026-11-30 | v0.24 | 明确关注成功生成互动消息、取关不通知、同一对用户 24 小时内最多通知一次；关注响应字段固定为 `isFollowing`；同步修正文档头部版本 |
| 2026-11-23 | v0.23 | 页面配置新增点击跳转：`PageAssetImage` 增加 `jumpType`（取值 `none`/`page`/`tab`/`webview`/`copy`）与 `jumpPath`，管理端 `POST/PUT /pet-admin/page-assets` 同步支持；明确页面配置（图片位 + 跳转）与分享配置（分享卡片）的分工；后端落地 `GET/PATCH /users/me/settings`、`GET /policies`、`GET /policies/{keyword}` 与 `/pet-admin/policies/*`，四个前端 Mock 可关闭 |
| 2026-11-23 | v0.22 | 新增可扩展用户设置资源 `GET/PATCH /users/me/settings`、`UserSettings`、10 个登记主题键、`INVALID_THEME_PRESET` 与 `pm_user_setting` 方案；首轮开放 `theme-01/02/03/09`，其余键预留 |
| 2026-11-23 | v0.21 | 新增协议规范匿名列表/详情接口 `GET /policies`、`GET /policies/{keyword}`；定义稳定关键字、`pm_policy` 表、管理端 `/pet-admin/policies/*`、协议配置菜单与权限；前端接入前暂保留 `policy.list/detail` Mock |
| 2026-11-23 | v0.20 | 新增联调专用登录 `POST /auth/dev/login`（跳过微信 code，按 `openid/unionid` 签发 Token，默认关闭 + 密钥校验，错误码 `1206`）；明确 `openid/unionid` 落库位置与管理端「用户管理」可见；`UserStats` 四项统计口径以 `pm_user_profile` 计数列为唯一来源（`GET /share-configs?key=` 维持 v0.19） |
| 2026-11-23 | v0.19 | 固定页面分享配置改为单一接口 `GET /share-configs?key=`；配置键统一为 `share-home`、`share-mine`，与页面图片配置 key 命名保持一致 |
| 2026-11-23 | v0.18 | `UserStats` 新增 `participatedVoteCount`、`petLikeCount`；明确 `postCount` 仅统计图片帖子，`likeCount` 为帖子历史累计获赞；修复点赞同步、内容计数口径和存量回填 |
| 2026-11-20 | v0.17.1 | 文档状态同步：实现状态由 `partial` 调整为 `implemented`；明确「下表接口全部已由后端实现并在生产验证」、视频上传按 PRD 不做、剩余三项属前端（分页 UI、`service` 过滤、举报入口）；删除帖子/取消投票/删除投票三处「暂定」标记转正 |
| 2026-11-20 | v0.17 | 新增固定页面分享配置 `GET /share-configs/{configKey}`（匿名）、`ShareConfig` 模型及管理端 `/pet-admin/share-configs`；当前接入首页 `community_home`、我的页 `mine_home`，动态内容页继续按页面字段生成 |
| 2026-11-20 | v0.17 | 新增页面图片配置 `GET /page-assets`（匿名，按 key 返回一张或多张已启用图片）+ 管理端 `/pet-admin/page-assets/*`（列表、key 概览、增删改与图片上传）；健康记录 8 类到期提醒文案改为按类型取展示名，不再退化为「疫苗」 |
| 2026-11-20 | v0.16 | 健康记录类型扩展为 8 类，新增洗护 `grooming`；同步请求校验、时间线 `careType`、数据库约束和 `pets_care_type` 字典 |
| 2026-11-20 | v0.14 | 宠物档案增加绝育状态公开和照片墙公开设置；访客按公开范围过滤；照片墙新增 `1-a` 单张 1:1 模板；明确喜爱统计 `updatedAt` 非空来源 |
| 2026-11-20 | v0.15 | 后端落地 v0.14 的档案隐私与 `1-a` 单张墙（`pets.neutered_visible`/`wall_public`、访客字段过滤、喜爱统计 `weekEnd`/`updatedAt`）与审核重提接口（`PUT /community/posts/{postId}/resubmit`、`PUT /community/votes/{voteId}/resubmit`，仅作者、仅 `rejected`、重复请求 409）；新增管理端站内信接口 `GET/POST /pet-admin/messages/*`；关注 4 个接口与审核重提状态更新为「已有前后端实现」，前端 29 个 Mock 全部关闭 |
| 2026-11-20 | v0.13 | 新增帖子/投票审核结果字段和同 ID 修改重提接口，消息增加 `post_review`/`vote_review` 跳转；管理端「注册用户」升级为「用户管理」，新增封禁/解封、封禁历史和用户内容接口，明确封禁后旧 Token 失效；`PATCH /users/me` 补登 `avatarFileId` |
| 2026-11-19 | v0.12 | 补齐前端反向审计缺口：新增 `GET /community/votes/participated`；发帖 `petIds`/`petCategoryL1Ids` 多宠关联（落 `post_pets`，出参 `petIds`/`linkedPets`）；时间线事件增加 `photoFiles`；视频上传按 PRD §2.2 明确不进一期 |
| 2026-11-19 | v0.11 | 新增省市区三级结构树 `GET /regions/tree` 与 IP 归属地 `GET /regions/locate`（匿名），共享模型新增 §4.23；`Post` 增加 `provinceId`/`provinceName` 发布地快照；完成前端反向审计，登记参与投票、多宠关联、时间线照片引用和视频上传缺口，同步我的内容分页响应 |
| 2026-11-19 | v0.10 | 认证契约重构为 Token、全量用户信息和注册三段式；新增请求前 Token 校验规则 |
| 2026-11-19 | v0.9 | 白名单手机号认证后端落地，白名单改由管理端维护 |
| 2026-11-19 | v0.8 | 合并 schema v3、用户搜索与共同养护契约，并保留登录、会话、响应信封和手机号验证结论 |
| 2026-11-19 | v0.7 | 小程序手机号验证改为全量白名单手工输入，暂停快速认证入口 |
| 2026-11-19 | v0.6 | 新增白名单手机号手工认证接口及非白名单快捷认证流程 |
| 2026-11-19 | v0.5-auth | 确认统一响应信封、微信登录、会话与手机号授权实际接口 |
| 2026-11-17 | v0.5 | 增加用户搜索与个宠共同养护；时间线改为总开关、单条可见性和原创作者/修改人；健康记录仍仅主管理员 |
| 2026-11-17 | v0.4 | 对齐 schema v3：补关注、举报、服务消息、健康记录修改；时间线沿用宠物可见性；`PATCH /pets` + 独立照片墙；投票选项支持配图；统一媒体状态 |
| 2026-11-16 | v0.3 | 删除与时间线重复的大事年表页面、路由和接口契约 |
| 2026-11-16 | v0.2 | 补充时间线可见性、读写删、照顾记录删除及扩展事件模型 |
| 2026-11-16 | v0.1 | 基于当前前端页面、service 和 Mock 创建首版后端契约草案 |
