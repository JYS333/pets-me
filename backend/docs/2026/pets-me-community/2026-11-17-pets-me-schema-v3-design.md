# Pets Me 数据库结构设计（schema v3.0）

> 文档类型：backend-design
>
> 设计状态：v3.0 目标模型
>
> 实现状态：DDL、内容种子与全部 Java 代码已按 v3.0 落地并在本机空库端到端验证
>
> 生效状态：active（新项目仅使用本版本，不保留历史库迁移）
>
> 更新日期：2026-11-17（v3.0 + 分类种子 + MBTI 类型表）
>
> 负责人：后端
>
> 替代关系：替代 `2026-11-16-pets-me-community-schema-design.md`

## 1. 目标与边界

本项目按全新库建设，只维护一套目标结构。

本版删除以下历史兼容设计：

- 不再考虑 v1/v2 数据迁移。
- 不再保留 `pet_milestones` 大事年表。
- 不再保留 `species`、`breed` 等语义含混字段。
- 不再用 `PUT /pets` 同时承担档案和照片墙更新。
- 不再把时间线照片压缩成单个 `image_url`。

权威关系：

1. 根目录 `PRD.md` 定义产品范围与业务规则。
2. 根目录 `BACKEND_API_CONTRACT_DRAFT.md` v0.5 定义接口结构。
3. 本文件定义数据库落地模型。
4. 现有 Java 代码只作为改造输入，不代表目标结构。

## 2. DDL 与执行顺序

建表 DDL：

1. `backend/sql/pets-me-front-auth.sql`
2. `backend/sql/pets-me-community.sql`（schema v3.0）
3. `backend/sql/pets-me-community-mbti.sql`（题库、16 型、结果）

业务内容种子（建表后执行，可重复执行）：

4. `backend/sql/pets-me-community-mbti-data.sql`（题库 72 题 + 16 型文案）
5. `backend/sql/pets-me-community-pet-categories.sql`（分类树 10 一级 / 110 二级）

后台配套：

6. `backend/sql/pets-me-community-dicts.sql`
7. `backend/sql/pets-me-community-menus.sql`
8. `backend/sql/pets-me-community-jobs.sql`

全新库按上述顺序执行，不提供迁移脚本。

## 3. 表清单

### 3.1 认证与用户

| 表 | 职责 |
| --- | --- |
| `pm_user` | 微信用户身份 |
| `pm_user_phone` | 加密手机号 |
| `pm_user_profile` | 公开用户号、昵称、头像、性别、生日、统计计数 |
| `pm_user_follow` | 关注关系，联合主键保证幂等和防自关注 |

### 3.2 分类与宠物

| 表 | 职责 |
| --- | --- |
| `pm_pet_category` | 一二级分类树 |
| `pets` | 宠物档案、主管理员、主页可见性、时间线总开关、成员上限、排序位、MBTI 投影 |
| `pet_care_members` | 当前有效共同养护成员，主管理员不入表 |
| `pet_care_member_logs` | 绑定、移除、退出操作日志 |
| `pet_photos` | 宠物照片，最多 9 张 |
| `pet_photo_walls` | 一宠一墙的布局配置 |

`pets` 使用以下明确字段：

- `admin_user_id`
- `category_l1_id`
- `category_id`
- `category_name_snapshot`
- `sort_order`
- `visibility`
- `timeline_public`
- `member_limit`

`sort_order` 有 `0~2` 校验和 `UNIQUE(admin_user_id, sort_order)`，直接满足“用户设定宠物顺序”。

共同养护关系约束：

- `UNIQUE(pet_id, user_id)` 保证当前有效关系不重复。
- `UNIQUE(pet_id, slot_no)` 保证并发绑定最多占满配置槽位。
- `member_limit` 一期为 `1`，结构支持后续改为 `2`，客户端不能修改。
- 主管理员身份只存于 `pets.admin_user_id`，不占用普通成员名额。

`pet_photo_walls.photo_ids` 保存 `pet_photos.id`，不是媒体文件 ID；接口 `PetWall.photoIds` 与数据库同义。

### 3.3 健康与时间线

| 表 | 职责 |
| --- | --- |
| `pet_care_records` | 健康记录与到期日期；类型支持疫苗、驱虫、绝育、体检、就诊、洗护、用药和其他治疗 |
| `pet_timeline_events` | 时间线事件 |
| `pet_timeline_photos` | 时间线事件照片，最多 3 张 |

时间线事件字段：

- `title`
- `body`
- `occurred_at`
- `visibility=public|private`
- `origin=manual|care`
- `care_type`
- `source_care_record_id`
- `spacetime_group_id`（错位时空组 ID，同一宠物下的手写记录共享同一值，未分组为 `NULL`）
- `created_by`
- `updated_by`
- `created_at`
- `updated_at`

约束：

- 手动事件不得携带 `care_type` 和来源记录。
- 照顾事件必须有 `care_type` 和 `source_care_record_id`。
- `care_type` 与 `pet_care_records.type` 使用同一 8 值枚举。
- `source_care_record_id` 唯一，防止同一照顾记录重复投影。
- `pets.timeline_public` 控制整条时间线对外开关，默认 `false`。
- 单条节点 `visibility` 默认 `private`；关闭总开关不批量修改节点设置。
- 主管理员和当前有效成员可读取全部节点；外部访客仅在总开关开启时读取公开节点。
- `created_by` 是原作者，普通编辑不得修改；`updated_by` 是最后成功修改人。
- 错位时空分组（契约 v0.26）：同一宠物下的 `origin=manual` 记录用同一 `spacetime_group_id` 扁平分组，
  每条记录最多属于一个组，`origin=care` 不得入组（`ck_pet_timeline_spacetime_manual` 兜底）。
- 组内实际有效记录不足 2 条时由服务端自动解散（剩余记录 `spacetime_group_id` 置回 `NULL`），
  单条 `visibility` 调整不解散组；组内与主时间线统一按 `occurred_at DESC, id DESC` 排序，
  `created_at` 不参与排序（`idx_pet_timeline_order` 同步调整）。
- 删除组内记录、建组/入组必须与节点写在同一事务，禁止「节点已建、关联未成」的半成功状态。

### 3.4 社区与投票

| 表 | 职责 |
| --- | --- |
| `posts` | 晒图帖和投票帖 |
| `post_images` | 帖子图片，最多 9 张 |
| `post_likes` | 帖子点赞关系 |
| `feed_dismissals` | 推荐流排除 |
| `votes` | 投票主体 |
| `vote_options` | 2~4 个选项及可选配图 |
| `vote_images` | 投票补充图片，最多 3 张 |
| `vote_ballots` | 选票与可选理由 |

关键约束：

- `posts.review_status=draft|pending|published|rejected`。
- `vote_ballots.reason` 可空，NULL 与空串等价。
- 每个选项最多一张图，图片元数据整体为空或整体存在。
- 选项配图直接落在 `vote_options`，不再只存在于 Mock。

### 3.5 人气、榜单与 MBTI

| 表 | 职责 |
| --- | --- |
| `pet_likes` | 宠物点赞关系 |
| `pet_weekly_stats` | 周获赞统计 |
| `pet_ranking_periods` | 周/月榜单批次 |
| `pet_ranking_snapshots` | 已发布榜单条目 |
| `mbti_questions` | 猫狗 MBTI 题库（4 维 × 2 物种 × (8 基础 + 1 决胜) = 72 题） |
| `mbti_types` | 16 型文案：`bit_key` 主键、`type_code` 唯一、画像/标签/建议 |
| `pet_mbti_results` | 完整结果快照和历史，`bit_key` + `type_code/type_name` 提出为列 |

`mbti_types` 与 `pet_mbti_results` 的关系：结果是快照（记录当时文案），
类型表是展示事实源；`pets.mbti_type_code` + `pets.mbti_bit_key` 是列表/详情读取投影，
两者必须同时为空或同时有值（`ck_pets_mbti_projection`）。

榜单快照同时保存：

- 宠物名
- 二级分类 ID 和名称
- 一级分类 ID 和名称
- 头像
- 本周期获赞数

发布后排行榜展示不依赖分类表和宠物表的实时值。

### 3.6 消息、审核与媒体

| 表 | 职责 |
| --- | --- |
| `messages` | `interaction/service/system` 三类消息 |
| `audit_tasks` | 机审、人审、举报和抽查任务 |
| `reports` | 帖子/投票举报 |
| `media_files` | 上传媒体的可信关联键 |
| `pet_avatar_configs` | 形象配置与渲染状态 |
| `media_cleanup_tasks` | 媒体物理清理重试 |

`media_files.status=temporary|published|rejected` 是正式接口枚举。

### 3.7 空库验证

验证环境：MySQL 8.0.18 临时空库。

| 指标 | 结果 |
| --- | ---: |
| 总表数 | 34 |
| 总列数 | 412 |
| 索引数 | 128（含主键，按 `table_name + index_name` 去重；非主键索引 94） |
| CHECK 约束数 | 51 |
| 旧表 `pet_milestones/pet_timeline_items` | 0 |

已实测的失败场景：

- 时间线事件写入第 4 张照片。
- 手动时间线携带照顾来源字段。
- 同一用户重复宠物排序位。
- 宠物排序位大于 2。
- 用户关注自己。
- 投票选项只填写部分图片元数据。
- 帖子写入旧审核状态 `online`。
- 公开用户号重复。
- 同一宠物重复占用共同养护槽位。
- 共同养护槽位写出 `1-2` 范围。
- 时间线节点写入非法 `visibility`。

以上写入均被数据库约束拒绝。

## 4. 接口映射

| 契约能力 | 主表 |
| --- | --- |
| 登录、会话、资料、关注 | `pm_user`、`pm_user_profile`、`pm_user_follow` |
| 用户搜索 | `pm_user_profile.public_user_no/nickname` + `pm_user.status` |
| 分类树 | `pm_pet_category` |
| 宠物列表、详情、档案、照片墙 | `pets`、`pet_photos`、`pet_photo_walls` |
| 共同养护 | `pets.admin_user_id`、`pet_care_members`、`pet_care_member_logs` |
| 健康记录 | `pet_care_records` |
| 时间线 | `pet_timeline_events`、`pet_timeline_photos` |
| Feed、帖子、点赞 | `posts`、`post_images`、`post_likes`、`feed_dismissals` |
| 投票、理由、选项配图 | `votes`、`vote_options`、`vote_images`、`vote_ballots` |
| 举报 | `reports` |
| 人气榜 | `pet_likes`、`pet_weekly_stats`、`pet_ranking_periods`、`pet_ranking_snapshots` |
| MBTI | `mbti_questions`、`mbti_types`、`pet_mbti_results`、`pets.mbti_*` |
| 消息 | `messages` |
| 审核 | `audit_tasks` |
| 媒体 | `media_files`、`media_cleanup_tasks` |

## 5. 一致性策略

- 不建数据库外键，沿用 RuoYi 基线。
- 所有关系列由 Service 校验归属。
- 点赞、投票、关注使用联合唯一键保证幂等。
- 帖子点赞数、宠物点赞数、投票总数、选项票数、粉丝/关注数均由事务维护。
- `reasonCount` 从 `vote_ballots` 聚合，只统计非空理由。
- 媒体 URL、宽高是可重建展示快照；可信关联键始终是 `media_file_id`。
- 所有业务表的 `created_by/updated_by` 记录实际用户；系统自动操作允许为空。
- 共同养护绑定、移除和退出必须与成员权限缓存失效处于同一业务事务。

## 6. 索引基线

- Feed：`(review_status, published_at, id)`、`(review_status, like_count, published_at, id)`。
- 分类：`(category_l1_id, review_status)`。
- 我的内容：`(user_id, created_at, id)`。
- 投票理由：`(vote_id, created_at, id)`。
- 时间线：`(pet_id, occurred_at, created_at, id)`。
- 消息：`(user_id, created_at, id)`、`(user_id, message_type, is_read)`。
- 关注：粉丝列表、关注列表各一个按时间排序的覆盖索引。
- 用户搜索：公开用户号唯一索引、昵称普通索引和 ngram 全文索引。
- 共同养护：当前关系按 `(pet_id,user_id)` 与 `(pet_id,slot_no)` 唯一，成员列表按 `user_id,joined_at` 查询。
- 宠物列表：`UNIQUE(user_id, sort_order)`。

## 7. 数据初始化

分类树、MBTI 题库与 16 型文案、形象 manifest 属于运营/业务数据，不在建表 DDL 中硬编码，单独用种子脚本维护。

| 内容 | 事实源文档 | 种子脚本 | 规模 |
| --- | --- | --- | --- |
| 宠物分类树 | `backend/docs/2026/宠物分类.md` | `sql/pets-me-community-pet-categories.sql` | 10 一级 / 110 二级（默认启用 102） |
| MBTI 题库 | `backend/docs/2026/宠物MBTI-题库与计分规则.md` | `sql/pets-me-community-mbti-data.sql` | 72 题（64 基础 + 8 决胜） |
| MBTI 16 型 | `backend/docs/2026/宠物MBTI-16型结果.md` | `sql/pets-me-community-mbti-data.sql` | 16 型，覆盖 `0000`–`1111` |

约定：

- 种子脚本以主键 UPSERT，可重复执行；不要删除分类行，下线品种改 `enabled=0`，否则 `pets.category_id` 会指向不存在的分类（数据库不建外键）。
- 分类二级 id 为「一级 id-序号」（如 `cat-1`），展示顺序只改 `sort_order`，不重排 id；`aliases` 只放搜索别名，`name` 放规范名。
- 合规项默认关闭：猛兽一级分类及其 7 个二级分类、球蟒（CITES 附录物种）`enabled=0`。
- 题库文案变更必须提升 `version`，否则历史 `pet_mbti_results.result_json` 快照会与新文案对不上。
- 前端 `frontend/src/constants/mbti.js` 的 16 型文案必须与 `mbti_types` 逐字一致；前端 Mock 分类树和题库必须与两份种子脚本一致。

## 8. 代码同步状态

DDL 已切换为 v3.0，分类树与 MBTI 题库/16 型内容种子已生成；以下工作仍需完成：

代码侧（已同步）：

- 前端 `src/constants/mbti.js` 16 型文案已按《宠物MBTI-16型结果.md》全量替换。
- 前端 Mock 题库文案已与《宠物MBTI-题库与计分规则.md》逐题对齐。
- `frontend/scripts/check-mocks.mjs` 已锁定分类总数/启停/别名与 MBTI 题量、16 型位键。
- 后端分类与性格测试已按 v3.0 落地：`pm_pet_category`、`mbti_questions`、`mbti_types`、
  `pet_mbti_results` 均有实体与 Mapper；接口为 `GET /api/v1/pet-categories`、
  `GET /api/v1/mbti/questions`、`POST|GET /api/v1/pets/{petId}/mbti-results`，
  保存结果时同事务回写 `pets.mbti_type_code/mbti_bit_key/mbti_tested_at`。
  详见 [分类与 MBTI 内容落库差异评审](2026-11-17-pets-me-category-mbti-content-review.md) §8。

代码侧（2026-11-17 全量同步完成）：

- 实体层覆盖全部业务表；`PetMilestone`、`PetTimelineItem` 及其 Mapper 已删除。
- 领域服务：`ProfileService`（含 public_user_no）、`FollowService`、`PetCategoryService`、`PetService`、
  `PetAccess`、`PetCoCareService`、`PetTimelineService`、`CommunityService`、`VoteService`、`RankingService`、
  `MessageService`、`AuditService`、`ModerationService`、`MediaStorageService`、`AvatarService`、
  `PetsTaskService`、`MbtiService`。
- 小程序接口全部按根目录契约路径实现（含分页 `page/pageSize`、`PATCH /pets/{petId}`、`PUT /pets/{petId}/wall`、
  共同养护、时间线节点与可见性、关注、用户搜索、榜单与宠物点赞）。
- 管理端 `/pet-admin/{resource}` 资源与 `/pet-admin/moderation` 审核动作已按 v3 列调整。

以下 Java 层仍需按新表名和字段重构：

- 删除 `PetMilestone`、`PetMilestoneMapper`、`/milestones` 和生日大事记任务。
- 将时间线实体改为 `pet_timeline_events`，补 `pet_timeline_photos`。
- 将 `species/breed` 引用改为 `category_l1_id/category_id/category_name_snapshot`。
- 将审核状态从 `online/offline` 改为契约枚举。
- 将宠物更新改为 `PATCH`，照片墙改为独立 `PUT /pets/{petId}/wall`。
- 增加关注、举报契约对应接口和消息 `service` 类型。
- 增加用户搜索、共同养护成员和节点详情/可见性接口。
- 所有新增、修改 SQL 必须显式写入 `created_by/updated_by`（系统种子数据允许为空）。

DDL 已完成全量空库和关键约束验证；Java 代码必须在后续阶段重构完成并重新做接口验收后才能连接生产库。
