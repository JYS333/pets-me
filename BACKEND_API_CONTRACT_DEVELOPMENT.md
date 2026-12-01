# Pets Me 小程序接口契约落地方案（v3.7）

> 文档类型：shared-plan
>
> 契约状态：in_review
>
> 实现状态：partial
>
> 生效状态：pending
>
> 文档日期：2026-11-30
>
> 负责人：前端、后端
>
> 替代关系：替代 2026-11-16 的差异收敛方案
>
> 目标基线：[BACKEND_API_CONTRACT_DRAFT.md](BACKEND_API_CONTRACT_DRAFT.md) v0.27
>
> 数据基线：[数据库结构设计 v3.0](backend/docs/2026/pets-me-community/2026-11-17-pets-me-schema-v3-design.md)

## 1. 结论

项目按全新库建设，不再保留 v1/v2 数据迁移兼容。

schema v3.0 已直接按目标契约设计：

- 删除大事年表。
- 时间线改为事件主表和照片子表。
- 宠物分类字段改为 `category_l1_id/category_id/category_name_snapshot`。
- 宠物唯一主管理员落 `admin_user_id`。
- 新增用户公开号、用户搜索索引、共同养护关系和操作日志。
- 宠物列表增加用户排序位。
- 宠物档案使用 `PATCH`，照片墙使用独立 `PUT`。
- 投票选项支持一张可选配图。
- 榜单快照保存分类名称。
- 消息正式包含 `service` 类型。
- 契约补关注、举报和健康记录修改。

2026-11-19 已确认响应信封和前端认证规则：

- 统一响应信封为 `{ code: number, msg, data, requestId? }`，成功码为 `0` 或 `200`。
- Token 获取使用 `POST /auth/token`，返回 `{ token, tokenType, expiresIn, expiresAt }`。
- 当前用户全量基本信息使用 `GET /users/me`。
- 用户注册使用 `POST /auth/register`，一期请求体只有 `{ phone }`。
- 微信手机号快速认证接口为 `POST /auth/wechat/phone`，小程序当前暂停使用。
- 旧版 `/auth/wechat/login`、`/auth/session` 和 `/auth/wechat/phone/manual` 需要迁移，不进入新联调流程。
- 任意 `auth: true` 请求前必须校验 Token 时效；缺失或过期时先获取 Token，再获取用户信息。

除 2026-11-30 新增的关注互动消息与 24 小时限频外，后端此前列出的接口均已完成实现；前端仍需按模块关闭 Mock 并完成真实接口联调。

## 2. 唯一事实源

发生冲突时按以下顺序处理：

1. 用户当前确认的需求。
2. 根目录 `PRD.md`。
3. 根目录 `BACKEND_API_CONTRACT_DRAFT.md` v0.27。
4. 根目录本方案。
5. 数据库结构设计 v3.0。
6. 现有 Java、前端和旧后端文档。

旧版 `2026-11-12` 社区设计、字段映射、OpenAPI 和实现快照仅用于定位现有代码，不再作为目标模型依据。

## 3. 已统一的设计决策

### 3.1 共同养护

- `pets.admin_user_id` 是唯一主管理员。
- `pet_care_members` 只保存当前有效普通成员，主管理员不占名额。
- `pet_care_member_logs` 保存 `bound/removed/left` 操作。
- 一期 `member_limit=1`，结构支持后续改为 `2`。
- 健康记录和 MBTI 仍仅主管理员可操作；帖子、投票和个人资料权限不转移。
- 健康记录类型按根目录契约 v0.16 使用 8 个稳定枚举，健康记录与来源时间线共用；洗护值为 `grooming`。

### 3.2 时间线

- `pets.timeline_public` 是整条时间线对外总开关，默认 `false`。
- 节点使用 `visibility=public|private`，默认 `private`。
- 主管理员和当前有效成员可读取全部节点，包括其他成员的私密节点。
- 外部访客只有在 `timeline_public=true` 时读取公开节点。
- 节点 `created_by` 是原作者，`updated_by` 是最后修改人。
- `origin=manual` 可以新增、修改、删除。
- `origin=care` 由健康记录同步生成，自动记录使用实际完成操作的人。
- 时间线排序为 `occurred_at DESC, id DESC`，`created_at` 不参与排序。
- 错位时空使用同一 `spacetime_group_id` 将同一宠物下的手写记录扁平分组；每条记录最多属于一个组。
- `origin=care` 不得作为错位时空来源或成员。
- 新增节点传 `spacetime_source_id` 时，在同一事务内创建节点并建组或入组；不允许节点已创建而关联失败的半成功状态。
- 错位时空组读取按发生时间倒序，最新记录置顶，供任意组内节点打开同一弹窗。
- 组内实际有效记录降至不足 2 条时自动解散；单条可见性变化不解散组。
- 时间线图片最多 3 张，数组顺序即用户排序，首图作为主图。

### 3.3 宠物

- 新宠物必须使用有效、启用的二级分类。
- `pets.sort_order` 保存用户顺序，取值 `0-2`，数据库唯一约束避免重复槽位。
- `PATCH /pets/{petId}` 处理档案部分更新。
- `PUT /pets/{petId}/wall` 处理照片墙完整替换。
- `PetWall.photoIds` 引用 `pet_photos.id`。
- 媒体可信关联键统一为 `media_file_id`。

### 3.4 社区与投票

- 帖子正文统一使用 `posts.content`，删除无落点的 `Post.body`。
- 审核状态只使用 `draft/pending/published/rejected`。
- 投票理由可选，NULL 与空串等价。
- 投票选项请求为 `VoteOptionInput[]`，每项包含 `text` 和可选 `image`。
- 举报统一走 `POST /community/reports`。

### 3.5 用户与关注

- `followerCount` 表示粉丝数。
- `UserStats` 分别返回图片帖子数、帖子累计获赞、发起投票数、参与投票数、小宠累计喜爱数、粉丝数和关注数。
- `PublicProfile` 增加 `isFollowing`。
- `pm_user_profile.public_user_no` 支持唯一公开标识。
- 昵称使用 ngram 搜索，公开用户号支持精确和前缀搜索。
- 关注/取关幂等，不能关注自己。
- 新关注写入被关注者的互动消息；取关不通知，同一对用户 24 小时内最多通知一次，具体字段见目标契约 §5.5.1。
- 粉丝列表和关注列表使用页码分页。

### 3.6 消息

- `interaction/service/system` 均是一期正式类型。
- 消息列表支持 `type=all|interaction|service|system`。
- 已读接口也支持 `service`。
- `targetType/targetId` 由服务端直接下发，前端不按消息类型硬编码跳转。

### 3.7 榜单

- 榜单发布后使用快照展示。
- 快照包含宠物名、一级/二级分类 ID 和名称、头像、获赞数。
- 后续分类或宠物改名不能改变历史榜单展示。

### 3.8 认证与响应

- 成功响应保持 `{ code: 0|200, msg, data }`，需要追踪时附带 `requestId`。
- 前端请求层负责 HTTP 传输、Token 前置校验、并发 Token 请求合并和 401 单次重放；领域 service 统一解包响应。
- Token 响应为 `{ token, tokenType, expiresIn, expiresAt }`。
- `GET /users/me` 返回完整 `UserProfile`，包含 `registrationStatus`、`accountStatus` 和手机号绑定信息。
- `registrationStatus=unregistered` 时展示手机号注册浮层，不能以本地用户 ID 判断注册状态。
- 当前阶段仅提供 `POST /auth/register` 白名单手机号注册，白名单仅保存在服务端。
- 微信手机号快速认证代码保留，但当前不得渲染或触发。

### 3.9 协议规范

- 小程序使用匿名 `GET /policies` 获取已启用协议列表，使用 `GET /policies/{keyword}` 直接读取详情。
- `keyword` 为稳定的小写短横线标识，创建后不可修改；首期固定 `privacy`、`community-guidelines`、`disclaimer`。
- 设置页只加载列表；协议详情页及登录浮层等深链入口只传关键字并直接查询详情，不先查列表。
- 管理后台新增“协议配置”菜单和 `pm_policy` 配置表，支持新增、编辑、启停和删除普通协议。
- `privacy` 必须保持启用且不可删除；未知或停用协议统一返回 `POLICY_NOT_FOUND`。

### 3.10 用户设置与主题配色

- 使用独立 `GET/PATCH /users/me/settings` 资源保存可扩展用户设置，当前字段只包含 `themeKey`。
- 主题颜色与完整令牌包由前端版本管理，后端只保存和校验稳定主题键，不接收任意颜色值。
- 原陶红/鼠尾草绿 `theme-01` 保持默认；首轮精修并开放 `theme-02`、`theme-03`、`theme-09`，其余 6 组保留为预留键。
- 登录用户修改后通过 `PATCH` 同步；游客先本地保存，登录后由服务端非空值覆盖，服务端为空时上报本地非默认选择。
- 后端实现前保留 `settings.detail`、`settings.save` 显式 Mock，不宣称正式联调完成。

## 4. 数据库交付状态

已落盘：

- `backend/sql/pets-me-community.sql`：schema v3.0。
- `backend/sql/pets-me-community-mbti.sql`：MBTI 一期表（`mbti_questions`、`mbti_types`、`pet_mbti_results`）。
- `backend/sql/pets-me-community-mbti-data.sql`：MBTI 内容种子（题库 72 题 + 16 型）。
- `backend/sql/pets-me-community-pet-categories.sql`：宠物分类树种子（10 一级 / 110 二级，默认启用 102）。
- `backend/docs/2026/pets-me-community/2026-11-17-pets-me-schema-v3-design.md`。
- `backend/docs/2026/pets-me-community/2026-11-17-pets-me-category-mbti-content-review.md`：分类与 MBTI 内容差异评审。
- 分类与性格测试的后端 Java：`ruoyi-pets` 的 `PetCategoryService`、`MbtiService` 与 4 个 Mapper，`ruoyi-front` 的
  `PetCategoryController`、`MbtiController`（`/api/v1/pet-categories`、`/api/v1/mbti/questions`、
  `/api/v1/pets/{petId}/mbti-results`），单测与端到端测试已通过。

全量实现（2026-11-17）：宠物主流程、时间线、共同养护、关注与用户搜索、榜单与宠物点赞、帖子/Feed、
投票、消息、审核与举报、媒体、形象、性格测试均已按 v3.0 与本文契约路径实现；`CommunityFlowIntegrationTest`
已重写为 v3 端到端用例并通过。

已删除：

- v1→v2.1 迁移脚本。
- v2.1 数据库设计文档。
- 社区定时任务中的生日大事记任务。

验证状态：

- schema v3.0 已在 MySQL 8.0.18 临时空库完成全量建库和关键约束验证。
- Java 实体、Mapper、Service、Controller 的实现状态以当前代码和后端测试结果为准。

## 5. 后端改造顺序

### 阶段 1：数据库与基础实体

1. 启动全新 MySQL 空库。
2. 按顺序执行认证、社区、MBTI、MBTI 内容、分类种子、字典、菜单和任务脚本。
3. 校验所有表、索引和 CHECK 约束创建成功，并核对分类 120 行、题库 72 行、16 型 16 行。
4. 按 v3.0 重建实体和 Mapper。

### 阶段 2：认证、用户、关注和媒体

1. 响应信封保持 `{ code: 0|200, msg, data, requestId? }`。
2. 将 `/auth/wechat/login` 迁移为 `/auth/token`，只返回 Token 和时效信息。
3. 升级 `/users/me` 为全量用户信息接口，增加注册状态、账号状态和手机号状态。
4. 将 `/auth/wechat/phone/manual` 迁移为 `/auth/register`，一期只接收 `{ phone }`，返回完整 `UserProfile`。
5. 保留白名单、账号状态、手机号唯一性、限流和审计能力。
6. 用户资料返回 `followingCount`。
7. 公开主页返回 `isFollowing`。
8. 实现用户搜索和公开用户号。
9. 实现关注、取关、粉丝和关注列表。
10. 新关注写入被关注者的互动消息，取关不通知，并按同一对用户 24 小时限频。
11. 媒体状态统一为 `temporary/published/rejected`。

### 阶段 3：宠物、健康和时间线

1. 宠物分类改为 `categoryId` 二级分类。
2. 宠物保存使用 `PATCH`，主管理员字段使用 `admin_user_id`。
3. 实现共同养护管理、直接绑定、移除和主动退出。
4. 照片墙使用独立接口，引用 `pet_photos.id`。
5. 健康记录补 `nextDueAt` 和修改接口。
6. 时间线切换为总开关、节点可见性、作者与修改人模型。
7. 新增错位时空分组关系、原子建组/入组、整组读取和不足 2 条自动解散；仅允许手写时间线记录参与。
8. 删除所有大事年表接口、实体、管理页面和任务。

### 阶段 4：社区、投票、举报

1. Feed 使用 `recommended/latest/hot` 和页码分页。
2. 审核状态改为 `published/rejected`。
3. 投票理由允许空值。
4. 投票选项支持配图。
5. 举报接入正式契约。

### 阶段 5：榜单、MBTI 和消息

1. 榜单使用快照分类名称。
2. MBTI 增加结构、版本和归属校验。
3. 消息接入 `service` 类型和直接跳转字段。

## 6. 前端改造顺序

1. 响应解包统一识别 `{ code: 0|200, msg, data }`，仅在切换期兼容其他成功码。
2. 请求层实现 Token 前置校验、并发合并和 401 单次重取/重放。
3. Token 获取、用户信息读取和注册接入真实接口。
4. `registrationStatus=unregistered` 时展示白名单手机号注册浮层；快速认证入口保持关闭。
5. 宠物保存改为 `PATCH`，照片墙单独保存。
6. 投票选项提交对象，不再只提交字符串。
7. 时间线改为 `PetTimeline/TimelineEvent`，补齐错位时空入口、整组弹窗、图片排序及按查看者可见数量显示图标。
8. 用户搜索支持昵称和公开用户号。
9. 我的宠物支持主管理/共同养护筛选、成员管理和退出。
10. 时间线按角色显示作者、修改人和节点权限。
11. 消息页面支持服务消息。
12. 用户卡展示粉丝数和关注数，他人主页支持关注按钮。
13. 补齐健康记录修改和举报。
14. 所有模块真实接口联调完成后，执行“前端独有逻辑反向审计”：
   - 从 `frontend/src/service/` 的导出方法、页面写操作和 Mock 数据反查实际依赖。
   - 找出前端已实现、但根目录契约没有登记路径、请求、响应或业务语义的能力。
   - 分类为纯前端交互、需要新增后端接口、需要调整已有接口三类。
   - 需要后端支持的能力统一追加到根目录接口契约，明确请求字段、响应模型、鉴权和错误码。
   - 在缺失接口补齐或前端逻辑移除前，不得删除对应 Mock 或宣称全量联调完成。

## 7. 验收标准

### 7.1 契约

- 所有接口使用统一响应信封。
- 所有 ID 对外为字符串。
- 时间点使用 ISO 8601，日期使用 `YYYY-MM-DD`。
- 列表分页使用 `page/pageSize/total`。
- `service` 消息不再被前端过滤。
- Token 获取、用户信息、注册和请求前校验链路符合已确认认证流程。
- 白名单手机号认证不向小程序下发明文白名单。

### 7.2 数据库

- 不存在 `pet_milestones`、`pet_timeline_items`、`species`、`breed`。
- 时间线事件照片数不超过 3。
- 时间线事件照片保持请求数组顺序，首图为主图。
- 同一照顾记录最多生成一条来源时间线。
- 错位时空组仅包含同一宠物的手写记录，每条记录最多属于一个组，照顾记录不得入组。
- 错位时空组删除成员后不足 2 条时完成自动解散，不保留单条分组。
- 用户公开号唯一且可用于搜索。
- 同一宠物当前有效成员不重复，并发绑定不能突破成员名额。
- 所有业务写入均记录 `created_by`，修改均记录 `updated_by`。
- 同一用户宠物排序位唯一且不超过 3 只。
- 关注、点赞、投票均有数据库唯一约束兜底。

### 7.3 隐私

- 私密宠物主页不返回内容；时间线另由 `timeline_public` 和节点 `visibility` 共同过滤。
- 错位时空列表和整组读取必须按当前查看者重新过滤；不足 2 条可见记录时不暴露组 ID 或组入口，整组读取返回不存在。
- 健康记录仅宠物主管理员可读写。
- 公开榜单和公开帖子不泄露健康记录、手机号或其他隐私字段。

## 8. 仍需产品确认

1. 「龙猫与豚鼠」兜底行名是否统一为「其他龙猫与豚鼠」；MBTI 结果页是否补「性格标签 + 相处建议」展示区（内容已入库）。
2. 帖子删除、投票删除的具体级联策略。
3. 投票截止后是否允许取消。
4. 我的帖子和我的投票是否改为分页。
5. MBTI 题目版本升级规则与结果保留数量（题库和 16 型文案已落库，`version` 现统一为 `v1`）。
6. 榜单同分、周/月时区和发布时间规则。
7. 成员退出后重新绑定是否恢复旧节点管理权。
8. 共同养护普通成员上限从 `1` 提升到 `2` 的时间与配置方式。

待实现项：错位时空前端对应交互（入口、整组弹窗、可见数量图标）；后端分组关系、原子建组/入组、整组读取、自动解散与
排序口径已于 2026-11-30 实现并部署（见 9.x 部署记录）。2026-11-23 已补齐此前挂起的三项后端能力：

1. 协议规范 `GET /policies`、`GET /policies/{keyword}`、管理端 `/pet-admin/policies/*`、「协议配置」菜单
   （21047-21050）与 `pm_policy` 表（`backend/sql/pets-me-policy-2026-11-23.sql`）。
2. 可扩展用户设置 `GET/PATCH /users/me/settings` 与 `pm_user_setting` 表
   （`backend/sql/pets-me-user-setting-2026-11-23.sql`），首轮开放 `theme-01/02/03/09`。
3. 页面配置新增点击跳转 `jumpType`/`jumpPath`（`none|page|tab|webview|copy`），
   存量库执行 `backend/sql/pets-me-page-assets-jump-2026-11-23.sql`；页面配置与分享配置的职责边界
   在契约 §5.40 中写清（图片位 + 跳转 vs 分享卡片）。

2026-11-20 已确认其余既有接口完成实现与生产验证；唯一例外 `POST /media/videos` 按 PRD §2.2 不做。

前端动作：请求层 Token 前置校验、认证 service 切换、注册表单和 H5 Mock 流程已完成；
`/auth/token`、`/users/me`、`/auth/register` 已通过测试环境真实接口联调。

### 8.1 前端反向审计结果

已找到并登记到目标契约的缺口：

1. `GET /community/votes/participated`：当前页面有“我参与的投票”，后端契约暂无独立接口。
2. 发帖多宠：前端支持最多 3 只关联宠物，当前接口只有单个 `petId`。
3. 时间线编辑：响应照片只有 URL，缺少已有照片的 `fileId/photoFiles` 引用。
4. `POST /media/videos`：视频上传契约待补充。

仍待前端修复但不缺接口：

- 我的帖子、我的投票未实现分页 UI。
- 举报接口尚未提供页面入口。
- 消息页仍过滤 `service` 类型。

## 9. 变更记录

| 日期 | 版本 | 内容 |
| --- | --- | --- |
| 2026-12-01 | v3.7 | 修复照片墙保存 400：`PATCH /pets/{petId}` 整体替换照片改为复用同一 `media_file_id` 的 `pet_photos.id`，并只在被引用照片确实删除时重置照片墙；目标基线升至 v0.27 |
| 2026-11-30 | v3.7 | 错位时空后端落地：`pet_timeline_events.spacetime_group_id` 扁平分组、新增节点 `spacetimeSourceId` 原子建组/入组、`GET /pets/{petId}/timeline/spacetime-groups/{groupId}` 整组倒序读取、删除后不足 2 条自动解散、主时间线改为 `occurred_at DESC, id DESC`；前端入口与整组弹窗仍未接入 |
| 2026-11-30 | v3.6 | 错位时空契约提升目标基线至 v0.26：仅手写记录参与、同宠物扁平分组、原子建组/入组、整组倒序读取、不足 2 条自动解散、按查看者可见数量隐藏入口，并明确图片排序与创建时间不参与排序 |
| 2026-11-30 | v3.5 | 发帖正文调整为必填，目标契约升级至 v0.25；前端在独立发帖、全屏创作层和审核重提共用 `1-1000` 字校验 |
| 2026-11-30 | v3.4 | 前端公开主页完成关注/取关与二次确认；契约新增新关注互动消息、取关不通知及同一对用户 24 小时限频，后端关注通知待实现 |
| 2026-11-23 | v3.3 | 后端补齐协议规范、用户设置与页面配置点击跳转三项能力，待实现项清零；页面配置（图片位 + 跳转）与分享配置（分享卡片）职责边界写入契约 §5.40 |
| 2026-11-23 | v3.2 | 新增用户设置资源、10 个稳定主题键和 `pm_user_setting` 方案；前端完成主题选择、预览、持久化和显式 Mock，等待后端实现 `GET/PATCH /users/me/settings` |
| 2026-11-23 | v3.1 | 新增协议规范列表/详情接口、稳定关键字约束、`pm_policy` 表及管理端“协议配置”菜单方案；前端已接入 service 并保留两个显式 Mock，等待后端实现 |
| 2026-11-23 | v3.0 | 新增联调专用登录 `POST /auth/dev/login`（默认关闭 + `X-Dev-Login-Secret` 密钥闸门，错误码 `1206`），`openid/unionid` 与微信登录同表同列落库；用户内容统计改为以 `pm_user_profile` 计数列为唯一口径并删除与契约冲突的现算查询；管理端「用户管理」补充 `appId/openid/unionid` 展示 |
| 2026-11-23 | v2.9 | “我的”页统计收敛为发布内容、累计获赞、获得喜爱和我的粉丝；`UserStats` 新增 `participatedVoteCount`、`petLikeCount`，修正 `postCount` 仅统计图片帖子并补齐点赞累计与存量回填 |
| 2026-11-20 | v2.8 | 后端完成状态同步（契约 v0.17.1）：接口清单全部实现并通过生产验证；新增页面图片配置 `GET /page-assets` 与管理端 `/pet-admin/page-assets/*`（含上传）、站内信、用户管理封禁、审核重提、健康记录 8 类；明确视频上传按 PRD 不做，剩余三项属前端 |
| 2026-11-20 | v2.7 | 健康记录类型扩展为 8 类并新增洗护 `grooming`；同步根目录契约 v0.16、后端请求校验、Service 白名单、数据库约束、时间线约束和字典升级脚本 |
| 2026-11-19 | v2.6 | 完成前端反向审计，登记参与投票、多宠发帖、时间线照片引用和视频上传缺口 |
| 2026-11-20 | v2.5 | 三段式后端落地：`POST /auth/token`（只签发 Token）、`POST /auth/register`（手机号+昵称必填、性别/城市选填）、`GET /users/me` 返回全量资料；`pm_user_profile` 增 `city`/`registered_at`；管理端新增注册用户只读页（`/pet-admin/users`、菜单 21030）；新增 `UserAccountPort` 端口、审计渠道 `register`、限流动作 `register` |
| 2026-11-19 | v2.4 | 认证目标调整为 Token、全量用户信息和注册三段式，旧登录/会话/手工认证接口进入迁移状态 |
| 2026-11-19 | v2.3 | 白名单手机号手工认证后端落地（`POST /auth/wechat/phone/manual`）；白名单改由管理端维护（新表 `pm_phone_whitelist` + `/pet-admin/phone-whitelist` + 管理端「手机号白名单」页面），环境变量白名单降为应急兜底；新增审计表 `pm_phone_auth_logs`、限流 `phone-manual`、OpenAPI 快照；`pm_user_phone.phone_hash` 改唯一索引；手机号加密下沉到 `ruoyi-pets`（两端共用 `pets.phone.crypto`）；`USER_NOT_FOUND` 业务码改为 `1204`，`1203` 让给 `MANUAL_PHONE_NOT_ALLOWED`；目标契约升级至 v0.9 |
| 2026-11-19 | v2.2 | 合入登录、会话、响应信封和白名单手机号认证结论，目标契约升级至 v0.8 |
| 2026-11-17 | v2.1 | 增加用户搜索和共同养护；时间线改为总开关、节点可见性、原作者/修改人；所有业务表补创建人和修改人 |
| 2026-11-17 | v2.0 | 切换全新项目 schema v3.0 与接口契约 v0.4；删除数据迁移方案和旧大事年表设计 |
| 2026-11-16 | v1.0 | 基于旧实现和 v0.1-v0.3 契约完成差异收敛方案 |
