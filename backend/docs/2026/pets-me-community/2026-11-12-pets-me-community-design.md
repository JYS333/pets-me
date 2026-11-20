# Pets Me 社区后端系统设计

> 文档日期：2026-11-12  
> 设计状态：已按本方案实现核心业务；接口与数据模型已冻结  
> 代码状态：`ruoyi-pets`、`ruoyi-front`、`ruoyi-admin` 已提供社区领域、小程序 API、管理入口和 Quartz 入口；生成器回填与微信外部审核仍待完成  
> 关联文档：[需求基线](2026-11-12-pets-me-community-requirements.md)、[接口契约](2026-11-12-pets-me-community-api-contract.md)、[字段映射规范](2026-11-12-pets-me-community-field-mapping.md)、[执行计划](2026-11-12-pets-me-community-plan.md)

## 1. 设计目标

1. 在不破坏 RuoYi 管理端现有认证、权限、响应和调度能力的前提下，为小程序增加独立社区业务域。
2. 让前端 26 个 Mock 方法有明确、可替换的后端实现；业务字段按 Mock，同时保留 PRD 的权限、审核和一致性要求。
3. 对点赞、投票、宠物数量、提醒和截止任务使用数据库约束与事务保证正确性，不依赖前端或单实例内存。
4. 公开浏览与用户私有数据严格分离，默认拒绝越权读取。
5. 先支持单库、Redis 和独立 `ruoyi-front` 进程，保留后续对象存储、异步 worker 和横向扩容边界。

## 2. 架构决策

### 2.1 服务划分

```text
微信小程序
    │ HTTPS + Bearer token
    ▼
ruoyi-front :8081
  ├─ 用户/社区/宠物/消息/媒体 Controller
  ├─ 小程序认证与可选登录态
  └─ ruoyi-pets 领域服务
          ├─ MySQL
          ├─ Redis
          ├─ 本地媒体适配（一期）→ OSS/CDN（正式）
          └─ ruoyi-api → 微信内容安全/订阅消息

RuoYi 管理后台
    │ RuoYi token + 权限
    ▼
ruoyi-admin :8080
  ├─ 审核/内容/用户/统计 Controller
  ├─ RuoYi 权限、操作日志、数据权限
  └─ ruoyi-pets 领域服务
          └─ 同一业务库与 Redis

ruoyi-quartz
  └─ 投票截止、健康提醒、生日事件、审核巡检、统计聚合
```

### 2.2 是否新增 `ruoyi-pets`

建议新增普通 Maven 库模块 `ruoyi-pets`，承载两个 Web 入口共享的业务能力：

- 实体、枚举、Mapper、领域 Service、仓储查询和领域校验。
- 不包含微信登录、管理端权限注解、小程序 token 或 Controller。
- 接收调用方明确传入的 `viewerUserId` / `operatorId`，不直接读取 `SecurityContext`。
- 依赖 `ruoyi-common`，不得依赖 `ruoyi-front`、`ruoyi-admin` 或 `ruoyi-framework`。

依赖方向：

```text
ruoyi-front ──> ruoyi-pets ──> ruoyi-common
     └────────> ruoyi-api

ruoyi-admin ──> ruoyi-pets
     └────────> ruoyi-framework / ruoyi-quartz / ruoyi-system
```

不把社区业务直接长期堆在 `ruoyi-front`，因为管理后台也需要审核、下架、封禁和统计。若两个入口各写一套 Service，会产生状态机和计数逻辑漂移。

### 2.3 认证域

| 入口 | 认证对象 | 请求用户 | 响应 |
|---|---|---|---|
| `ruoyi-front` | `FrontLoginUser` | `FrontSecurityUtils` 适配后传入领域层 | `{code,msg,data}` |
| `ruoyi-admin` | RuoYi `LoginUser` | `SecurityUtils` 适配后传入领域层 | RuoYi `AjaxResult` |

`ruoyi-pets` 不感知两套 token。Web 入口只负责认证、参数校验和响应转换。

公开 GET 的“可选登录态”由 `ruoyi-front` 安全链处理：

- 无 Authorization：按游客处理，允许明确公开的 GET。
- 有效 token：填充 `viewerUserId`，返回点赞/投票用户态。
- 存在 token 但签名错误、过期或会话不存在：返回 401，不降级为游客，避免脏本地登录态被继续使用。
- 写接口继续要求完整认证。

## 3. 模块与包结构

```text
ruoyi-pets/
  src/main/java/com/ruoyi/pets/
    domain/entity/
    domain/enums/
    domain/query/
    domain/result/
    mapper/
    service/profile/
    service/post/
    service/vote/
    service/pet/
    service/message/
    service/audit/
    service/avatar/
    support/feed/
    support/pagination/
    support/notification/

ruoyi-front/
  controller/user/
  controller/community/
  controller/pet/
  controller/message/
  controller/media/
  controller/avatar/
  config/
  security/
  web/

ruoyi-admin/
  controller/petadmin/

ruoyi-api/
  wechat/contentsecurity/
  wechat/subscribe/
```

Controller 规则：

- `ruoyi-front` Controller 只使用 `/api/v1/**`，捕获领域异常并交给小程序异常处理器。
- `ruoyi-admin` Controller 使用独立路径，保留 `@PreAuthorize`、`@Log` 和 `AjaxResult`。
- Controller 不直接拼 SQL、不直接访问其他模块 Mapper、不直接调用微信 HTTP。

代码生成规则：

- 新增普通业务表后，先导入 `ruoyi-generator`。
- 生成 Domain、VO、Query/Insert/Edit DTO、Mapper、Mapper XML、Service/Impl、管理端 Controller、菜单 SQL 和管理页面。
- 生成代码归入 `ruoyi-pets` 和管理端，小程序 `/api/v1` Controller 单独手写。
- 生成器默认 Controller 使用 RuoYi 权限和 `AjaxResult`，不得直接作为小程序接口。
- 详细步骤和自动生成/手写边界见 [执行计划](2026-11-12-pets-me-community-plan.md)。

## 4. 数据模型

> 本章是 v1 数据模型记录。字段级最新设计、索引方案、DDL 与迁移以
> [数据库结构设计方案（v2）](2026-11-16-pets-me-community-schema-design.md) 为准。
> v2 新增 `pm_pet_category`、`pet_photos`、`pet_photo_walls`、`pet_likes`、`pet_weekly_stats`、
> `pet_ranking_periods`、`pet_ranking_snapshots`、`vote_images` 共 8 张一期表，
> 并给 `pm_user_profile`、`pets`、`posts`、`messages`、`audit_tasks`、`votes` 等表补列；
> 本章未列出的字段不代表仍未设计。

所有业务表使用 `utf8mb4`、毫秒时间字段、逻辑状态和必要的唯一约束。物理删除只用于运营明确要求的删除；普通下架使用状态字段。

### 4.1 用户资料

`pm_user_profile`

| 字段 | 说明 |
|---|---|
| `user_id` | 主键，关联 `pm_user.id` |
| `nickname` | 默认 `pets-me新用户`，1 至 30 字 |
| `avatar_url` | 社区头像地址，默认头像由配置提供 |
| `bio` | 0 至 120 字 |
| `post_count` | 已公开帖子数，异步/事务维护 |
| `like_count` | 收到的有效点赞数 |
| `created_vote_count` | 发起的投票数 |
| `created_at` / `updated_at` | 审计时间 |

登录成功时使用幂等 upsert 保证资料行存在。认证表仍不保存昵称和头像。

### 4.2 宠物

`pets`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT 主键 |
| `user_id` | 主人 |
| `name` | 1 至 20 字 |
| `species` | `cat|dog|other` |
| `breed` | 1 至 30 字 |
| `gender` | `male|female|unknown` |
| `birthday` | DATE，可空 |
| `home_date` | DATE，可空 |
| `neutered` | TINYINT |
| `personality` | JSON 字符串数组，白名单校验 |
| `avatar_url` | 形象预览或合成结果地址 |
| `visibility` | `public|private`，默认 `public` |
| `status` | `normal|disabled` |
| `created_at` / `updated_at` | 审计时间 |

索引：`(user_id, status)`。数量上限不能只靠 count 查询，见 §6.5。

`pet_care_records`

| 字段 | 说明 |
|---|---|
| `id`, `pet_id` | 主键和归属 |
| `type` | `vaccine|deworm|neuter|checkup|visit|grooming|medication|other-treatment` |
| `title` | 记录名称 |
| `product_name` | 可空 |
| `happened_at` | DATE |
| `next_due_at` | DATE，可空 |
| `created_by` | 操作用户 |
| `created_at` / `updated_at` | 审计时间 |

索引：`(pet_id, happened_at)`、`(next_due_at, type)`。

`pet_timeline_items`

| 字段 | 说明 |
|---|---|
| `id`, `pet_id` | 主键和归属 |
| `happened_at` | DATETIME |
| `content` | 1 至 200 字 |
| `image_url` | 可空 |
| `ref_post_id` | 可空，同步到社区时关联 |
| `source_type` / `source_id` | `manual|care|milestone` + 来源 ID |
| `created_at` | 创建时间 |

索引：`(pet_id, happened_at DESC, id DESC)`。`(source_type, source_id)` 建唯一键防止自动同步重复。

`pet_milestones`

| 字段 | 说明 |
|---|---|
| `id`, `pet_id` | 主键和归属 |
| `type` | `home|birthday|care|growth|manual` |
| `happened_at` | DATE |
| `title` / `description` | 展示内容 |
| `image_url` | 可空 |
| `source_type` / `source_id` | 系统来源或手动 |
| `created_at` | 创建时间 |

索引：`(pet_id, happened_at DESC)`，系统来源唯一键防重。

### 4.3 内容与媒体

`media_files`

| 字段 | 说明 |
|---|---|
| `id` | 对外 `fileId` |
| `owner_user_id` | 上传者 |
| `storage_type` | `local|oss` |
| `object_key` | 服务端生成，不接受客户端路径 |
| `url` | 当前可公开访问 URL |
| `mime`, `size`, `width`, `height` | 媒体元数据 |
| `sha256` | 可选去重/完整性校验 |
| `status` | `temporary|published|rejected` |
| `created_at` / `expires_at` | 临时文件清理 |

索引：`(owner_user_id, status, created_at)`。引用了 `fileId` 的媒体不能直接物理删除。

一期使用 `media.storage.type=local`，文件落在 `media.local.root` 指定目录，访问前缀由 `media.public-base-url` 配置。保留 `media.oss.*` 配置结构，后续切换 OSS 时业务表仍保存 `file_id` 和 `object_key`。

`posts`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT 主键 |
| `user_id` | 作者 |
| `card_type` | `image|vote` |
| `content` | 0 至 1000 字 |
| `cover_url` | Feed 封面，发布时取首图 |
| `image_width` / `image_height` | 封面尺寸 |
| `species` | 由服务端从关联宠物派生，未关联时 `other` |
| `pet_id` | 可空，只能引用作者宠物 |
| `review_status` | `pending|online|offline|rejected` |
| `like_count` | 非负计数 |
| `published_at` | 首次审核通过时间 |
| `created_at` / `updated_at` | 审计时间 |

索引：`(review_status, published_at DESC, id DESC)`、`(user_id, created_at DESC)`、`(pet_id)`。

`post_images`

| 字段 | 说明 |
|---|---|
| `id`, `post_id` | 主键和归属 |
| `media_file_id` | 关联 `media_files.id` |
| `image_url` | 图片地址 |
| `width` / `height` | 图片尺寸 |
| `sort_order` | 0 至 8 |
| `created_at` | 创建时间 |

唯一键：`(post_id, sort_order)`。帖子图片只接受作者本人临时媒体，发布后转为引用状态。

`post_likes`

| 字段 | 说明 |
|---|---|
| `post_id`, `user_id` | 联合主键 |
| `created_at` | 点赞时间 |

联合主键本身保证幂等。点赞只对 `online` 且非本人可点赞的帖子生效。

### 4.4 投票

`votes`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT 主键 |
| `post_id` | 唯一，1:1 关联 `posts.id` |
| `question` | 1 至 100 字 |
| `status` | `open|closed|cancelled` |
| `deadline_at` | 服务端计算 |
| `total_votes` | 非负计数 |
| `created_at` / `updated_at` | 审计时间 |

索引：`(status, deadline_at)`；`post_id` 唯一。

`vote_options`

| 字段 | 说明 |
|---|---|
| `id`, `vote_id` | 主键和归属 |
| `text` | 1 至 30 字 |
| `image_file_id` | 可空，关联媒体 |
| `image_url` | 可空，投票选项展示地址 |
| `vote_count` | 非负计数 |
| `sort_order` | 0 至 3 |

唯一键：`(vote_id, sort_order)`。

`vote_ballots`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT |
| `vote_id`, `user_id`, `option_id` | 参与关系 |
| `reason` | 1 至 200 字 |
| `created_at` | 提交时间 |

唯一键：`(vote_id, user_id)`。理由列表查询索引：`(vote_id, created_at DESC, id DESC)`。

`feed_dismissals`

| 字段 | 说明 |
|---|---|
| `user_id`, `post_id` | 联合主键 |
| `created_at` | 叉掉时间 |

只用于推荐流排除，不对公开详情做未授权隐藏。

### 4.5 消息与审核

`messages`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT |
| `user_id` | 接收人 |
| `message_type` | `interaction|service|system`，接口映射为 `type` |
| `title`, `body` | 展示内容 |
| `payload` | 类型化 JSON，只存跳转和业务引用 |
| `dedupe_key` | 可空，任务通知幂等键 |
| `is_read` | 0/1，对应接口 `isRead` |
| `read_at` | 可空 |
| `created_at` | 创建时间 |

索引：`(user_id, created_at DESC, id DESC)`、`(user_id, message_type, is_read)`；`dedupe_key` 可空唯一。

`audit_tasks`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT |
| `target_type` | `post|vote|image|profile` |
| `target_id` | 业务主键 |
| `machine_status` | `pending|passed|rejected|error` |
| `human_status` | `pending|approved|rejected` |
| `reject_reason` | 人工驳回必填 |
| `provider_trace_id` | 微信审核任务标识，脱敏使用 |
| `operator_id` | 管理端用户 ID |
| `created_at` / `finished_at` | 审计时间 |

索引：`(machine_status, created_at)`、`(human_status, created_at)`、`(target_type, target_id)`。

`reports`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT |
| `reporter_id` | 举报人 |
| `target_type` | `post|vote` |
| `target_id` | 目标业务 ID |
| `reason` | 举报原因 |
| `detail` | 可空补充说明 |
| `status` | `pending|accepted|rejected` |
| `handled_by` / `handled_at` | 处理人和时间 |
| `created_at` / `updated_at` | 审计时间 |

唯一键：`(reporter_id, target_type, target_id)`，重复举报幂等返回已有记录。

### 4.6 形象配置

`pet_avatar_configs`

| 字段 | 说明 |
|---|---|
| `pet_id` | 主键，关联 `pets.id` |
| `base_id` | Mock `config.baseId` |
| `coat_color` | Mock `config.coatColor` |
| `pattern_id` | Mock `config.patternId` |
| `pattern_color` | Mock `config.patternColor` |
| `eye_color` | Mock `config.eyeColor` |
| `paw_color` | Mock `config.pawColor` |
| `tail` | Mock `config.tail` |
| `config_json` | 完整配置快照 |
| `static_image_url` | 合成静态图 |
| `frame_urls` | 序列帧 JSON 数组 |
| `render_status` | `draft|processing|ready|failed`，通过接口返回 |
| `render_task_id` | 异步渲染任务标识 |
| `render_version` | 渲染版本 |
| `manifest_version` | 使用的 manifest 版本 |
| `last_error_code` | 稳定错误码 |
| `created_at` / `updated_at` | 审计时间 |

`media_cleanup_tasks`

| 字段 | 说明 |
|---|---|
| `id` | BIGINT |
| `storage_type` | `local|oss` |
| `object_key` | 待删除对象路径 |
| `status` | `pending|done|failed` |
| `retry_count` | 重试次数 |
| `last_error` | 脱敏错误 |
| `created_at` / `updated_at` | 任务时间 |

物理删除业务数据后，以该表保证文件清理可补偿。

## 5. 领域状态机

### 5.1 内容审核

```text
创建 ──> pending ──机审通过/人工通过──> online
              ├──机审拒绝/人工拒绝──> rejected
              └──运营下架──────────> offline
online ──运营下架/用户删除──> offline/deleted
rejected ──用户删除──> deleted
```

- `pending`、`offline`、`rejected` 均不可公开读取。
- `rejected` 不可编辑；要修改必须新建内容。
- 下架保留数据与审计记录，不做隐式物理删除。
- `online` 是正式终态，Mock 的 `published` 只作为演示值。

### 5.2 投票

```text
OPEN ──deadline_at<=now 或任务关闭──> CLOSED
OPEN ──运营取消──────────────────> CANCELLED
```

- 读取时同时检查 `status=open` 和 `deadline_at>now`。
- 状态任务只处理 `OPEN`，通过条件更新保证重复执行不变。
- 投票可被审核或运营下架时，公开读取返回不可见，但已投用户的“我的投票”可回看快照。
- 未投且未截止时，接口保留 Mock 字段但返回零值结果；已投或已截止后才返回真实票数、比例和理由。

### 5.3 形象渲染

`pet_avatar_configs` 的完整字段见 §4.6。

```text
draft ──保存并校验──> processing ──成功──> ready
                               └──失败──> failed ──重试──> processing
```

## 6. 核心流程设计

### 6.1 Feed 查询

输入统一为：

```text
category=all|cat|dog|other
sort=recommend|new|hot
search=<搜索词>
cursor=<不透明游标>
limit=20 (max 50)
```

基础过滤：

```text
post.review_status = 'online'
AND post.card_type IN ('image','vote')
AND (category = 'all' OR post.species = category)
AND NOT (post.card_type='vote' AND vote.status != 'open' AND sort='recommend')
AND NOT EXISTS feed_dismissals(viewer, post)
AND NOT EXISTS vote_ballots(viewer, vote)
```

游客和登录用户的差异：

- 游客不加载个人宠物标签，使用纯时间衰减和热度排序。
- 登录用户加载宠物 species/breed 标签，推荐流增加匹配权重。
- 用户态字段在查询后批量补齐，不能把 `isLiked` 缓存在公共 Feed 对象中。

建议排序分数：

```text
score =
  0.55 * timeDecay(publishedAt, halfLife=24h)
  + 0.20 * petMatch
  + 0.15 * normalized(log1p(likeCount))
  + 0.10 * normalized(log1p(voteParticipation))
```

权重存储在配置表或配置中心。最终稳定排序必须追加 `published_at DESC, id DESC`，避免分数相同导致游标抖动。

使用不可伪造业务含义的游标编码 `score|publishedAt|id`，同一游标重复请求不得重复或漏项。

### 6.2 发帖和审核

1. 校验登录和限流。
2. 校验 1 至 9 个 `fileId`，全部属于当前用户、状态为 `temporary` 或 `published`、MIME 和尺寸合法。
3. 若传 `petId`，查询宠物并校验 `pet.user_id = viewerUserId`；服务端派生 `species`。
4. 事务写入 `posts`、`post_images`、`audit_tasks`，状态置 `pending`。
5. 事务提交后调用微信文本审核和图片审核；不把外部 HTTP 调用放在数据库事务内。
6. 审核结果通过条件更新任务和帖子状态；成功后写系统消息并设置 `published_at`。
7. 审核失败设置 `rejected`，记录稳定原因并通知作者。

媒体归属校验不能信任 `images[].url`、`width`、`height`。当前前端传入的完整媒体对象可作为过渡输入，但服务端只读取 `fileId` 并回查数据库。

### 6.3 点赞

点赞：

```text
INSERT IGNORE post_likes(post_id, user_id)
if inserted:
    UPDATE posts SET like_count=like_count+1
      WHERE id=? AND review_status='online'
```

取消：

```text
DELETE post_likes WHERE post_id=? AND user_id=?
if deleted:
    UPDATE posts SET like_count=GREATEST(like_count-1,0) WHERE id=?
```

事务失败时关系和计数一起回滚。响应总是返回数据库当前 `isLiked` 和 `likeCount`，前端乐观更新只作为交互优化。

### 6.4 投票提交

单事务顺序：

1. `SELECT ... FOR UPDATE` 锁定 `votes` 行。
2. 校验投票存在、`status=open`、`deadline_at>now`。
3. 校验 `optionId` 属于当前投票。
4. 校验理由非空且不超过 200 字。
5. 插入 `vote_ballots`；唯一键冲突映射为 `VOTE_ALREADY_SUBMITTED`。
6. `UPDATE vote_options SET vote_count=vote_count+1 WHERE id=?`。
7. `UPDATE votes SET total_votes=total_votes+1`。
8. 事务提交后写互动消息，并异步尝试订阅消息。

唯一键是最终防线，行锁用于把同一投票的并发提交串行化，降低死锁和计数回滚概率。不能先查“是否投过”再无条件插入。

### 6.5 宠物数量上限

并发新增必须做到“最多 3 只”：

```text
BEGIN
SELECT id FROM pm_user WHERE id=? FOR UPDATE
SELECT COUNT(*) FROM pets WHERE user_id=? AND status='normal'
if count >= 3: throw PET_LIMIT
INSERT pets ...
COMMIT
```

通过锁定用户主行把同一用户的新增串行化。该方案依赖 `pm_user` 是稳定存在的主记录；不依赖 JVM synchronized 或仅前端判断。

### 6.6 健康提醒

- 健康记录新增/修改后更新宠物主页提醒投影，或在读取时计算 `MIN(next_due_at)`。
- 每日任务查询 `next_due_at` 在未来 7 天内或已过期且未提醒的记录。
- 站内消息 `dedupe_key = care:{recordId}:{dueDate}:site`。
- 订阅消息 `dedupe_key = care:{recordId}:{dueDate}:subscribe`。
- 发送成功才写最终投递日志；微信失败只记录指标，不影响站内消息。

### 6.7 形象合成

一期可以采用以下可落地路径：

1. `POST /avatar/manifest` 只读获取版本化 manifest。
2. `POST /pets/{petId}/avatar` 校验归属和配置，写入 `processing`，返回 `taskId` 和 `renderStatus`。
3. worker 读取 manifest，按固定图层顺序合成 PNG，上传对象存储。
4. 成功后更新 `pet_avatar_configs` 和宠物头像；失败写错误码并允许重试。
5. 前端通过 `GET /pets/{petId}/avatar` 查询 `processing|ready|failed`；正式接入序列帧前 `frameUrls` 返回空数组。

当前 Mock 的 `staticImageUrl` 直接使用基底预览图，只能作为页面联调占位。正式接口通过 `taskId/renderStatus` 明确异步处理状态。

### 6.8 举报处理

1. 用户从帖子或投票详情提交举报，服务端校验登录、目标存在性和重复举报。
2. 举报写入 `reports`，并进入与内容审核统一的管理队列。
3. 运营可将举报处理为 `accepted` 或 `rejected`；受理后仍需按内容审核规则下架或驳回内容。
4. 同一用户对同一目标重复举报时返回已有记录，不重复创建。

### 6.9 物理删除与图片清理

1. 删除帖子时，在事务内删除帖子和 `post_images`、`post_likes`、`feed_dismissals`、目标 `reports` 及消息业务引用；投票帖同时删除 `vote_options`、`vote_ballots` 和 `votes`。
2. 删除宠物时，在事务内删除 `pets`、健康记录、时间轴、大事年表、形象配置和媒体引用关系；历史帖子保留，将 `posts.pet_id` 置空。
3. 删除前记录本地 `object_key`，事务内写入 `media_cleanup_tasks`。
4. 事务提交后立即尝试删除本地文件；失败时保留 `pending|failed` 清理任务并定时重试。
5. 管理审计只保留操作元数据，不保留可恢复正文和图片文件。

### 6.10 配置项

一期保留以下配置结构，具体值通过环境变量或配置中心注入：

```yaml
media:
  storage:
    type: local
  local:
    root: ${PET_MEDIA_LOCAL_ROOT}
  public-base-url: ${PET_MEDIA_PUBLIC_BASE_URL}
  oss:
    endpoint: ${PET_MEDIA_OSS_ENDPOINT:}
    bucket: ${PET_MEDIA_OSS_BUCKET:}
    access-key: ${PET_MEDIA_OSS_ACCESS_KEY:}
    secret-key: ${PET_MEDIA_OSS_SECRET_KEY:}
wechat:
  content-security:
    enabled: ${WECHAT_CONTENT_SECURITY_ENABLED:true}
  subscribe:
    templates:
      care-reminder: ${WECHAT_TEMPLATE_CARE_REMINDER:}
      vote-closed: ${WECHAT_TEMPLATE_VOTE_CLOSED:}
      audit-result: ${WECHAT_TEMPLATE_AUDIT_RESULT:}
```

OSS 配置一期不启用，但字段不得删除；微信 AppID/AppSecret 和回调地址继续使用现有配置项。

## 7. API 与错误模型

小程序接口统一：

```json
{
  "code": 0,
  "msg": "success",
  "data": {}
}
```

- HTTP 401/403/429/5xx 不使用 HTTP 200 掩盖。
- 业务码分段：1xxx 通用/认证，2xxx 社区，3xxx 投票，4xxx 宠物，5xxx 形象/媒体，6xxx 消息/任务，5000 内部错误。
- 响应字段命名以 API 契约为准，不混用 snake_case 与 camelCase。
- 分页参数、枚举、上限和字段来源写入 OpenAPI `description`。

管理端：

- 路径使用 `/pet-admin/**`。
- 返回 RuoYi `AjaxResult` / `TableDataInfo`。
- 使用 `@PreAuthorize` 区分审核、内容、用户和统计权限。
- 使用 `@Log` 记录审核、下架、删除和封禁。

## 8. 安全与隐私

### 8.1 公开字段白名单

公开帖子：

```text
id, cardType, span, content, coverUrl, imageWidth, imageHeight,
species, author.id, author.nickname, author.avatarUrl,
likeCount, isLiked, createdAt, reviewStatus
```

帖子详情在上面的基础上增加有序 `images[]` 和关联宠物公开卡片 `pet`；Feed 不返回这两个大字段。

公开宠物主页：

```text
id, name, species, breed, gender, birthday(可派生年龄),
avatarUrl, personality, visibility, canEdit
```

禁止公开：

```text
user_id, openid, unionid, phone_ciphertext, phone_hash,
care records, next_due_at, reminder, timeline, milestones,
audit_tasks, reject_reason, internal operator fields
```

公开主页按 `visibility` 过滤；私有主页仅主人可访问。健康记录、时间轴和大事年表必须在 SQL 层按主人 ID 过滤，不能先查出全量再在 Java 中删字段。

### 8.2 权限校验

- 写宠物、健康、时间轴、年表前统一调用 `assertPetOwner(petId, viewerUserId)`。
- 读取私有子资源同样校验，不能只校验登录。
- 管理端权限与小程序用户权限完全分离。
- 图片上传、帖子引用和头像引用均校验 `media_files.owner_user_id` 或业务关系。

### 8.3 输入与外部调用

- 所有 ID 使用数值或受控字符串，不拼接表名/列名。
- 文本做长度、空白、危险标签和内容安全校验。
- 微信 code、Access Token 和审核回调参数不写入普通业务日志。
- 外部调用超时：连接 3 秒、读取 5 秒；一次性 code 不自动重试。
- 写接口使用 Redis 限流，并提供明确的 `Retry-After`。

## 9. 缓存与性能

### 9.1 建议缓存

| Key | 内容 | TTL | 失效 |
|---|---|---|---|
| `pm:manifest:current` | 当前 manifest 元信息 | 10 min | 手工发布新版本 |
| `pm:feed:public:{sort}:{category}:{cursorHash}` | 游客公共 Feed 页 | 30-60 s | TTL |
| `pm:pet:public:{petId}` | 宠物公开资料 | 5 min | 宠物更新 |
| `pm:stats:dashboard:{bucket}` | 后台统计 | 5-60 min | TTL/手工刷新 |

禁止缓存：

- 跨用户的 `isLiked`、`hasVoted`、`selectedOptionId`。
- 手机号、微信身份、健康记录和审核原因。
- 未审核内容的公开查询结果。

### 9.2 查询规则

- Feed 先查主表分页 ID，再批量查图片、作者、投票摘要，禁止 N+1。
- 理由列表、时间轴、年表、我的帖子和消息使用项目游标分页。
- 计数从列读取，不做实时全表 `count(*)`。
- 公开主页查询使用字段白名单，不返回实体全字段。

## 10. 异步、任务与一致性

- 微信审核、订阅消息、形象合成均通过异步执行或在事务提交后触发。
- 外部调用失败不回滚已成功写入的站内业务数据。
- 任务通知使用 `dedupe_key` 或唯一约束保证幂等。
- 投票和点赞计数建议增加每日对账任务：比较关系表计数与冗余列，发现漂移记录告警，按预设策略修复。
- Quartz 任务只负责调度和批处理；核心状态条件更新仍在 Service 中实现。

## 11. 可观测性与运维

建议日志字段：

```text
requestId, viewerUserId, action, targetType, targetId,
result, businessCode, latencyMs, taskId, auditTaskId
```

指标：

- HTTP 成功率和 P50/P95/P99。
- 登录、发帖、投票、点赞的成功/失败分布。
- Feed 缓存命中率和数据库慢查询。
- 审核队列年龄、机审失败率、人工处理时长。
- 任务执行数、重复命中数、积压和失败重试。
- 订阅消息发送成功率。

告警：

- 审核任务超过 10 分钟未处理。
- 投票关闭或健康提醒任务连续 3 次失败。
- 点赞/投票计数对账存在漂移。
- `/actuator/health` 异常、数据库连接池耗尽或 Redis 不可用。

## 12. 测试设计

### 12.1 单元测试

- 状态机转换和非法状态拒绝。
- Feed 过滤、排序和游标编码。
- 投票 reason、option、deadline 校验。
- 公开字段白名单、宠物可见性和归属校验。
- 多图详情、选项配图、举报和形象异步状态。
- 物理删除级联和媒体清理任务。
- 错误码映射和敏感日志脱敏。

### 12.2 集成测试

- 游客、登录用户、宠物主人、运营四类角色权限矩阵。
- 发帖上传、审核通过、审核拒绝、下架和删除。
- 点赞/取消点赞重复调用。
- 同一投票 20 并发提交；同一宠物并发新增。
- 投票截止任务重入、健康提醒去重。
- 游标翻页在插入新内容时不重复、不遗漏已知项。
- 删除帖子/宠物后关联数据和本地文件被清理，文件删除失败可重试。

### 12.3 契约测试

- Mock 字段与正式响应字段的兼容矩阵。
- `{code,msg,data}` 解包和错误处理。
- `pending|online|offline|rejected` 枚举。
- 图片 `fileId`、尺寸和 URL。
- `images[]`、选项配图、举报、`visibility/canEdit` 和 `renderStatus` 项目扩展字段。
- 日期时区固定 `Asia/Shanghai`。

## 13. 发布顺序与回滚

1. 迁移表和索引，不删除旧列。
2. 发布 `ruoyi-pets` 和 `ruoyi-front` 只读接口，前端继续使用 Mock。
3. 配置 OpenAPI、开关和监控，完成契约测试。
4. 按模块切换前端 `MOCK_METHODS`：宠物 → 消息 → Feed/帖子 → 投票 → 形象。
5. 开启审核和任务；观察审核队列、计数对账和错误率。
6. 出问题时按模块关闭真实接口开关，保留已写入数据，不执行破坏性回滚。

数据库迁移必须向前兼容，先加表和可空列，再发布代码，最后清理历史数据。

## 14. 主要风险

| 风险 | 影响 | 缓解 |
|---|---|---|
| 字段映射或接口版本漂移 | Mock 切换后页面字段失效 | P0 先冻结字段映射和 OpenAPI，后续变更使用版本化契约 |
| 微信审核异步且有限流 | 发帖不能立即公开 | 明确 `pending` UI，队列监控，失败可重试 |
| 私有宠物越权访问 | 隐私泄露 | SQL 层按 `visibility` 和主人身份过滤，返回 403 |
| 计数冗余漂移 | Feed 热度和投票结果错误 | 关系唯一约束、事务和对账任务 |
| 形象资产未就绪 | 只能显示 Mock 基底 | 接口返回版本与处理状态，不伪造最终资源 |
| 管理端与小程序共享领域服务 | 权限边界混淆 | 领域层只接收显式用户 ID，权限留在 Web 入口 |
| 单表 Feed 性能 | 数据增长后 P95 恶化 | 稳定游标、组合索引、缓存、后续预生成 |
