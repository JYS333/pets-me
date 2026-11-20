# Pets Me 社区接口与数据库字段映射规范

> 文档日期：2026-11-12  
> 规范状态：已确认  
> 适用范围：Pets Me 宠物社区小程序 API、共享领域模型、管理端 CRUD 和数据库表
>
> 关联文档：[需求基线](2026-11-12-pets-me-community-requirements.md)、[系统设计](2026-11-12-pets-me-community-design.md)、[接口契约](2026-11-12-pets-me-community-api-contract.md)、[执行计划](2026-11-12-pets-me-community-plan.md)

## 1. 强制规则

1. 小程序接口业务字段默认参考 `frontend/src/mock/modules/`。
2. PRD 明确要求而 Mock 缺失的字段属于项目扩展，必须显式登记，包括 `images[]`、投票选项配图、举报、宠物可见性、主人编辑权限和形象异步状态。
3. 响应包装、分页、路径、状态值、枚举、错误码、鉴权、审核和隐私按项目规范执行。
4. 接口 JSON 使用 `camelCase`。
5. 数据库表和字段使用 `snake_case`。
6. 可以直接对应的字段，数据库字段名由接口字段按下划线转换，例如 `likeCount -> like_count`。
7. Mock 或项目扩展中存在、数据库缺少且属于持久化事实的字段，必须新增数据库字段。
8. 用户态、聚合值或展示值不得为了字段同名而错误落库，例如 `isLiked`、`hasVoted`、`selectedOptionId`、`reminder` 必须按当前用户或业务记录实时组装。
9. 接口 DTO 不直接暴露数据库实体；使用显式转换器组装业务字段。
10. 统一响应包装 `{code,msg,data}` 继续保留；业务字段指包装内 `data` 的字段。
11. 接口路径、HTTP 方法和认证方式按项目规范执行；Mock 中的路径仅用于识别字段来源，不作为正式契约。

## 2. 规范结果

| 项目 | 最终规则 |
|---|---|
| 审核状态终态 | `online` |
| 审核状态全集 | `pending`, `online`, `offline`, `rejected` |
| 分页 | `cursor`, `limit`; 返回 `list`, `nextCursor`, `hasMore` |
| 登录响应 | 按项目认证契约，不返回 `user` |
| 会话校验响应 | 按项目认证契约，不返回 `user` |
| 我的宠物路径 | `GET /pets/mine`，必须登录；公开详情为 `GET /pets/{petId}` |
| 媒体状态 | 按项目状态机；上传后可为 `temporary`，被业务引用后为 `published` |
| 投票 ID | 接口 `vote.id` 映射 `votes.id`；`votes.post_id` 关联 `posts.id`，不直接暴露 |
| 投票计数 | `total_votes` 对应 `totalVotes`；`reasonCount` 从 `vote_ballots` 聚合 |
| 形象配置 | 数据库列使用 snake_case，接口 config 使用 camelCase |

## 3. 表与字段映射

### 3.1 用户资料

Mock：[auth.js](../../../../frontend/src/mock/modules/auth.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `id` | `pm_user.id` | 大整数输出为字符串 |
| `nickname` | `pm_user_profile.nickname` | 直接 |
| `avatarUrl` | `pm_user_profile.avatar_url` | 直接 |
| `bio` | `pm_user_profile.bio` | 直接 |
| `stats.postCount` | `pm_user_profile.post_count` | 直接 |
| `stats.likeCount` | `pm_user_profile.like_count` | 直接 |
| `stats.createdVoteCount` | `pm_user_profile.created_vote_count` | 直接 |

### 3.2 媒体

Mock：[media.js](../../../../frontend/src/mock/modules/media.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `fileId` | `media_files.id` | 名称映射并输出字符串 |
| `url` | `media_files.url` | 直接 |
| `width` | `media_files.width` | 直接 |
| `height` | `media_files.height` | 直接 |
| `mime` | `media_files.mime` | 直接 |
| `size` | `media_files.size` | 直接 |
| `status` | `media_files.status` | 按项目状态机 |

### 3.3 帖子和 Feed

Mock：[community.js](../../../../frontend/src/mock/modules/community.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `id` | `posts.id`；投票卡使用 `votes.id` | 字符串化，按卡片类型选择 |
| `cardType` | `posts.card_type` | `image|vote` |
| `content` | `posts.content` | 直接 |
| `coverUrl` | `posts.cover_url` | Feed 直接读取，发布时取首图 |
| `imageWidth` | `posts.image_width` | 直接 |
| `imageHeight` | `posts.image_height` | 直接 |
| `species` | `posts.species` | 直接；关联宠物时由服务端校准 |
| `author.id` | `pm_user.id` | 联表 |
| `author.nickname` | `pm_user_profile.nickname` | 联表 |
| `author.avatarUrl` | `pm_user_profile.avatar_url` | 联表 |
| `likeCount` | `posts.like_count` | 直接 |
| `isLiked` | `post_likes` | 按当前用户 `EXISTS` 计算 |
| `createdAt` | `posts.created_at` | RFC 3339 |
| `reviewStatus` | `posts.review_status` | 终态为 `online` |
| `petId` | `posts.pet_id` | 可空 |
| `span` | 无 | UI 派生：投票 2，晒图 1 |

Mock 中的 `published` 只作为前端演示值；正式接口使用项目状态 `online`。

`post_images` 保存全部原图：

| 接口/内部字段 | 数据库字段 |
|---|---|
| `fileId` | `post_images.media_file_id`，关联 `media_files.id` |
| `url` | `post_images.image_url` |
| `width` | `post_images.width` |
| `height` | `post_images.height` |
| `sort` | `post_images.sort_order` |

当前 Mock 详情只使用 `coverUrl`。按 PRD 决策，详情接口增加项目扩展字段 `images[]`，Feed 仍使用 `coverUrl`：

| 接口字段 | 数据库字段 |
|---|---|
| `images[].fileId` | `post_images.media_file_id` |
| `images[].url` | `post_images.image_url` |
| `images[].width` | `post_images.width` |
| `images[].height` | `post_images.height` |
| `images[].sort` | `post_images.sort_order` |

### 3.4 投票

Mock：[community.js](../../../../frontend/src/mock/modules/community.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `vote.id` | `votes.id` | 字符串化 |
| `vote.question` | `votes.question` | 直接 |
| `vote.options[].id` | `vote_options.id` | 字符串化 |
| `vote.options[].text` | `vote_options.text` | 直接 |
| `vote.options[].voteCount` | `vote_options.vote_count` | 直接 |
| `vote.options[].imageUrl` | `vote_options.image_url` | 项目扩展 |
| `vote.reasonCount` | `COUNT(vote_ballots)` | 聚合派生 |
| `vote.endsAt` | `votes.deadline_at` | RFC 3339 |
| `vote.totalVotes` | `votes.total_votes` | 直接 |
| 内部状态，不返回 | `votes.status` | `open|closed|cancelled` |
| `vote.hasVoted` | `vote_ballots` | 按当前用户查询 |
| `vote.selectedOptionId` | `vote_ballots.option_id` | 按当前用户查询 |
| `vote.author` | 用户表 | 与帖子作者相同 |
| `vote.species` | `posts.species` | 与帖子物种相同 |
| `vote.createdAt` | `posts.created_at` | 与帖子创建时间相同 |

理由：

| 接口字段 | 数据库字段 |
|---|---|
| `id` | `vote_ballots.id` |
| `voteId` | `vote_ballots.vote_id` |
| `optionId` | `vote_ballots.option_id` |
| `optionText` | `vote_options.text` |
| `reason` | `vote_ballots.reason` |
| `user.*` | `pm_user` + `pm_user_profile` |
| `createdAt` | `vote_ballots.created_at` |

不新增 `reason_count` 列。`reasonCount` 是理由记录数；按项目规则理由必填时，其值应与已落库投票记录数一致。

### 3.5 宠物

Mock：[pet.js](../../../../frontend/src/mock/modules/pet.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `id` | `pets.id` | 字符串化 |
| `name` | `pets.name` | 直接 |
| `species` | `pets.species` | 直接 |
| `breed` | `pets.breed` | 直接 |
| `gender` | `pets.gender` | `male|female|unknown` |
| `birthday` | `pets.birthday` | 纯日期 |
| `homeDate` | `pets.home_date` | 纯日期 |
| `neutered` | `pets.neutered` | 布尔 |
| `personality` | `pets.personality` | JSON 数组 |
| `avatarUrl` | `pets.avatar_url` | 直接 |
| `reminder.nextCareDate` | `pet_care_records.next_due_at` | 取最近未完成到期日 |
| `reminder.status` | 无 | 按日期计算 `normal|soon|overdue` |
| `reminder.label` | 无 | 按状态和日期生成展示文案 |
| `visibility` | `pets.visibility` | 项目扩展：`public|private` |
| `canEdit` | 无 | 当前用户是否为宠物主人，项目扩展 |

`visibility` 和 `canEdit` 是 PRD 与权限展示需要的项目扩展，不要求 Mock 已存在。

### 3.6 健康记录、时间轴和大事年表

`care.type` 与时间线 `careType` 使用同一枚举：
`vaccine/deworm/neuter/checkup/visit/grooming/medication/other-treatment`。

| Mock 字段 | 数据库字段 | 表 |
|---|---|---|
| `care.id` | `pet_care_records.id` | `pet_care_records` |
| `care.petId` | `pet_care_records.pet_id` | `pet_care_records` |
| `care.type` | `pet_care_records.type` | `pet_care_records` |
| `care.title` | `pet_care_records.title` | `pet_care_records` |
| `care.productName` | `pet_care_records.product_name` | `pet_care_records` |
| `care.happenedAt` | `pet_care_records.happened_at` | `pet_care_records` |
| `care.nextDueAt` | `pet_care_records.next_due_at` | `pet_care_records` |
| `timeline.happenedAt` | `pet_timeline_items.happened_at` | `pet_timeline_items` |
| `timeline.content` | `pet_timeline_items.content` | `pet_timeline_items` |
| `timeline.imageUrl` | `pet_timeline_items.image_url` | `pet_timeline_items` |
| `milestone.type` | `pet_milestones.type` | `pet_milestones` |
| `milestone.happenedAt` | `pet_milestones.happened_at` | `pet_milestones` |
| `milestone.title` | `pet_milestones.title` | `pet_milestones` |
| `milestone.description` | `pet_milestones.description` | `pet_milestones` |
| `milestone.imageUrl` | `pet_milestones.image_url` | `pet_milestones` |

### 3.7 消息

Mock：[message.js](../../../../frontend/src/mock/modules/message.js)

| 接口字段 | 数据库字段 | 映射方式 |
|---|---|---|
| `id` | `messages.id` | 字符串化 |
| `type` | `messages.message_type` | 名称映射 |
| `title` | `messages.title` | 直接 |
| `body` | `messages.body` | 直接 |
| `createdAt` | `messages.created_at` | RFC 3339 |
| `isRead` | `messages.is_read` | 直接 |

`read_at`、`payload` 和 `dedupe_key` 为内部字段，不作为当前 Mock 响应返回。

### 3.8 举报

举报是 PRD 项目扩展，使用以下字段：

| 接口字段 | 数据库字段 |
|---|---|
| `id` | `reports.id` |
| `targetType` | `reports.target_type` |
| `targetId` | `reports.target_id` |
| `reason` | `reports.reason` |
| `detail` | `reports.detail` |
| `status` | `reports.status` |
| `createdAt` | `reports.created_at` |

### 3.9 形象配置

Mock manifest：[editor.js](../../../../frontend/src/mock/modules/editor.js)  
Mock 配置保存：[editor.js](../../../../frontend/src/mock/modules/editor.js)

manifest 是版本化静态配置，一期保存在服务端只读配置文件，后续可迁移 OSS，不拆业务数据库表。

`pet_avatar_configs`：

| 接口 config 字段 | 数据库字段 |
|---|---|
| `baseId` | `pet_avatar_configs.base_id` |
| `coatColor` | `pet_avatar_configs.coat_color` |
| `patternId` | `pet_avatar_configs.pattern_id` |
| `patternColor` | `pet_avatar_configs.pattern_color` |
| `eyeColor` | `pet_avatar_configs.eye_color` |
| `pawColor` | `pet_avatar_configs.paw_color` |
| `tail` | `pet_avatar_configs.tail` |
| `taskId` | `pet_avatar_configs.render_task_id` |
| `renderStatus` | `pet_avatar_configs.render_status` |
| `staticImageUrl` | `pet_avatar_configs.static_image_url` |
| `frameUrls` | `pet_avatar_configs.frame_urls` |
| 无 | `pet_avatar_configs.config_json` |
| 无 | `pet_avatar_configs.render_version` |
| 无 | `pet_avatar_configs.manifest_version` |

## 4. 不可直接落库字段

以下字段保留在接口响应中，但不能在单表上建立同名全局列：

| 字段 | 来源 |
|---|---|
| `isLiked` | 当前用户与 `post_likes` 的关系 |
| `hasVoted` | 当前用户与 `vote_ballots` 的关系 |
| `selectedOptionId` | 当前用户的投票记录 |
| `canEdit` | 当前用户与 `pets.user_id` 的权限比较 |
| `author` | 用户表与资料表联查 |
| `reminder` | 健康记录聚合和时间计算 |
| `span` | `cardType` 的 UI 派生值 |
| `imageCount` | 当前 Mock 不返回，不纳入一期接口 |
| `nextCursor`、`hasMore` | 查询结果派生，按项目游标分页 |
| `config` | 形象配置字段的对象化组装 |

## 5. 代码生成器映射要求

- 数据库字段必须先按本文命名，再导入 `ruoyi-generator`。
- 生成器会自动把 `snake_case` 转换为 Java 字段的 `camelCase`。
- 生成实体、DTO、Mapper XML、Service 后，接口 DTO 只复用可稳定映射的字段。
- `cover_url`、`avatar_url`、`image_url` 等字段需在生成器中将显示类型改为图片上传。
- 枚举列需在生成器中配置字典类型，数据库注释使用 `0=值` 或 `(0=值)` 形式。
- `is_liked`、`has_voted`、`reminder` 等派生字段不能导入为数据库列。
- 用户归属、隐私校验和小程序 `/api/v1` Controller 不直接使用生成器默认 Controller。

## 6. 本地媒体、配置与物理删除

- 一期媒体存储使用 `media.storage.type=local`，目录由 `media.local.root` 配置，访问前缀由 `media.public-base-url` 配置。
- 保留 `media.oss.*` 配置结构，但一期不启用；后续只替换存储实现，不改变业务表 `fileId` 和 API 字段。
- 保留微信内容安全、订阅消息模板等配置项，具体值由环境变量或配置中心注入。
- 删除帖子、宠物和其他业务实体时执行物理删除，不做普通逻辑删除。
- 删除事务先物理删除业务记录及关联关系，并记录待清理媒体对象；事务提交后删除本地文件。
- 文件删除失败写入 `media_cleanup_tasks` 并定时重试，业务数据不恢复。
- 审计记录不保存正文和图片，只保留操作人、目标标识、原因、时间和结果。

## 7. 验收

- [ ] 每个 Mock 响应字段都能追溯到数据库列、联表查询或明确的计算规则。
- [ ] 数据库仅使用 `snake_case`，API 仅使用 `camelCase`。
- [ ] 不存在的 Mock 字段不擅自加入一期接口。
- [ ] 公开接口不因字段对齐而泄露手机号、微信身份、健康记录或审核内部信息。
- [ ] 自动生成代码与手写业务层之间的归属符合执行计划。
- [ ] 本地媒体配置、未来 OSS 占位配置和微信配置项均已登记。
- [ ] 物理删除后关联图片文件被清理，失败项可重试。
