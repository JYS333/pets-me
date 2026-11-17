# Pets Me 数据库结构设计方案（schema v2.1）

> 文档类型：backend-design
>
> 设计状态：v2.1 已按 2026-11-16 产品/前后端拍板结论定稿（§6 全部结论已落地，§6.2 为拍板记录）
>
> 实现状态：仅 DDL 已落盘并在本机 MySQL 实测通过；Java 实体、Mapper、接口实现**未同步**（本次范围只做设计与 DDL）
>
> 生效状态：active（结构定稿）—— DDL 可在开发库执行；契约文本本身仍为 `in_review`，接口字段以契约 + §6.2 结论为准
>
> 更新日期：2026-11-16
>
> 负责人：后端
>
> 替代关系：细化并扩展 [系统设计](2026-11-12-pets-me-community-design.md) §4「数据模型」；旧章节保留为 v1 记录，不再单独维护字段级正文
>
> 校验依据：根目录 `PRD.md`（已按拍板结论同步）、`BACKEND_API_CONTRACT_DRAFT.md`、`BACKEND_API_CONTRACT_DEVELOPMENT.md` §10.1/§10.2、`backend/AGENTS.md`

---

## 1. 交付物与边界

### 1.1 本次交付

| 文件 | 作用 | 执行顺序 | 本机实测 |
|---|---|---|---|
| `backend/sql/pets-me-community.sql` | 社区与个宠业务表 schema v2.1 全量 DDL（全新库执行，不含 MBTI） | 第 2 步 | ✅ 全新库执行通过：29 张表（含认证 2 张）/ 272 列 / 103 个索引 / 36 个 CHECK |
| `backend/sql/migration/2026-11-16-pm-schema-v2.sql` | v1 → v2.1 幂等增量升级（补列、改列宽、改枚举、补索引与约束、回填数据） | 第 3 步 | ✅ 旧库升级通过（`online→published`、`offline→rejected`、理由转可空、关注计数回填）；重复执行幂等；脏数据按 `[WARN]` 跳过约束 |
| `backend/sql/pets-me-community-mbti.sql` | 性格测试表结构（2026-11-16 确认进一期，必执行） | 第 3 步 | ✅ 语法与 CHECK 实测通过（`bit_key` 正则约束已验证生效），追加 2 张表 / 21 列 / 7 个索引 / 3 个 CHECK |
| 本文档 | 结构校验结论、新增/调整表设计、冲突清单、决策记录、索引方案、迁移与验收 | — | — |

### 1.2 明确不做（本次）

- 不改 Java 代码：实体、Mapper XML、Service、Controller、管理端页面全部保持现状。
  新表与新列一律**可空或带默认值**，保证现有代码不编译失败、不运行报错（§5「兼容影响」逐条确认）。
- 不生成分类种子数据与 MBTI 题库种子：分类数量属数据问题（§6.2 第 11 条），正式清单由产品给；前端 Mock 现有 10 个一级分类 / 117 个二级分类可直接作为初始种子来源。
- 不改前端、不改 Java 代码；契约正文只登记待补接口（关注），字段语义以本文 §6.2 拍板结论为准。

---

## 2. 校验依据与判定优先级

冲突时的判定顺序（遵循根目录 `AGENTS.md` 一）：

1. 用户当前任务的明确指示；
2. 根目录 `PRD.md`（产品范围、角色、权限、业务规则）；
3. 状态为 `frozen` 的共享契约 —— **当前没有任何 frozen 接口契约**，草案为 `in_review + pending`；
4. 根目录共享规则与本文件引用的共享开发方案；
5. `backend/AGENTS.md` 及子项目设计文档；
6. 现有代码与 v1 DDL。

因此本次校验的实际准绳是「PRD 约束优先 + 契约字段级目标 + 开发方案 §5 领域改造建议」，对三者互相矛盾处**不擅自选边**，全部登记到 §6 冲突清单。

校验方法：

1. 逐接口 → 响应字段 → 落库列的反向映射（39 条契约接口，见 §3.3 矩阵）；
2. 逐表逐列对照 PRD 的长度/枚举/必填/隐私约束与 `AGENTS.md` §12 索引与计数规范；
3. 全部 DDL 在本机 MySQL 9.6（兼容 8.0.16+ 语法）实测执行，含旧库升级、重复执行、脏数据三条路径（§10.4）。

---

## 3. 校验结论总览

### 3.1 规模变化

| 指标 | v1 | v2.1 | 说明 |
|---|---:|---:|---|
| 库表数量 | 20 | 29（+MBTI 2） | 新增 9 张表：分类树、宠物照片、照片墙、宠物点赞、周统计、榜单周期、榜单快照、投票图片、关注关系 |
| 列数量 | 188 | 272（+MBTI 21） | 新表贡献 84 列；存量表新增 21 列；6 列调整长度、4 列调整默认值 |
| 索引数量 | 62 | 103（+MBTI 7） | 新表贡献 28 个；存量表新增 13 个（热榜/分类/榜单/消息跳转/媒体去重等） |
| CHECK 约束 | 0 | 36（+MBTI 3） | MySQL 8.0.16+ 生效，兜底枚举与区间不变量 |

> 数字口径：v1 与 v2.1 均包含认证域 `pm_user`、`pm_user_phone`；括号内为 `pets-me-community-mbti.sql` 追加的部分。

### 3.2 结构缺口（v1 完全没有、契约或 PRD 已要求）

| # | 需求来源 | 缺少的结构 | v2 补齐 | 影响接口 |
|---:|---|---|---|---|
| G1 | 契约 §5.7 / 开发方案 §5.3 | 一二级动态分类树 | 新表 `pm_pet_category` | `GET /pet-categories`、宠物建档、Feed 分类筛选 |
| G2 | 契约 §4.10/§5.25、PRD §5.5 | 宠物多图照片 | 新表 `pet_photos` | `POST/PUT /pets`、`GET /pets/{id}` |
| G3 | 契约 §4.11/§5.26 | 照片墙配置（模板/模式/间隔） | 新表 `pet_photo_walls` | `PUT /pets/{petId}`、`GET /pets/{petId}` |
| G4 | 契约 §5.33/§5.34 | 宠物点赞关系与周获赞 | 新表 `pet_likes`、`pet_weekly_stats` | `PUT /pets/{petId}/like`、`GET /pets/{petId}/popularity` |
| G5 | 契约 §5.32 | 已结算榜单（周期 + 名次快照） | 新表 `pet_ranking_periods`、`pet_ranking_snapshots` | `GET /rankings/pets` |
| G6 | 契约 §4.14/§5.15（顶层 `images` 0~3 张） | 投票补充图片 | 新表 `vote_images` | `POST /community/votes`、`GET /community/votes/{id}` |
| G7 | 契约 §4.3/§5.4 | 性别、性别可见性、生日 | `pm_user_profile` 补 4 列 | `PATCH /users/me`、`GET /users/*/profile` |
| G8 | 契约 §4.22/§5.38、开发方案 §5.9 | 消息跳转目标 | `messages` 补 2 列 | `GET /messages` |
| G9 | 契约 §4.10 | 宠物简介 | `pets.intro` | `POST/PUT /pets` |
| G10 | 契约 §4.12、PRD §5.2「话题标签」 | 帖子话题标签 | `posts.tags`（JSON 数组） | `POST /community/posts`、Feed |
| G11 | 契约 §5.25「按用户设定顺序稳定排序」 | 我的宠物排序依据 | 不新增排序列，改用 `idx_pets_user_status (user_id, status, created_at)` 提供稳定顺序（扩容方案见 §12 第 2 条） | `GET /pets` |
| G12 | 开发方案 §5.7 | 榜单/人气的周期事实 | `votes.closed_at`、`pets.like_count` | 统计与后台看板 |
| G13 | 契约 §4.2 `followerCount`（2026-11-16 拍板做关注） | 关注关系与粉丝/关注计数 | 新表 `pm_user_follow` + `pm_user_profile.follower_count/following_count` | 用户主页、关注/取关 |
| G14 | 契约 §4.18-4.20/§5.35-5.37（2026-11-16 拍板进一期） | 性格测试题库与结果 | `mbti_questions`、`pet_mbti_results` | MBTI 三个接口 |

### 3.3 接口 → 表 → 关键列校验矩阵（摘要）

| 契约接口 | 承载表 | 关键列 / 备注 | v1 结论 |
|---|---|---|---|
| `POST /auth/login`、`GET /auth/session` | `pm_user`、`pm_user_profile` | `(app_id, openid)` 唯一；资料行 upsert | ✅ 已具备 |
| `GET/PATCH /users/me`、`GET /users/{id}/profile` | `pm_user_profile`、`pets`、`posts`、`votes` | `gender/is_gender_visible/birthday/bio/nickname/pet_count` | ⚠️ 缺 4 列（G7） |
| `POST /media/images` | `media_files`、`media_cleanup_tasks` | `fileId` 为唯一可信关联键 | ✅ 已具备 |
| `GET /pet-categories` | `pm_pet_category` | `level/parent_id/aliases/enabled` | ❌ 缺表（G1） |
| `GET /community/feed` | `posts`、`votes`、`feed_dismissals`、`vote_ballots`、`pm_user_profile` | `species`(一级分类)、`review_status`、`published_at`、`like_count` | ⚠️ 分类与热榜索引不足 |
| `GET /community/posts/{id}` | `posts`、`post_images` | `tags`、`category_id` | ⚠️ 缺 2 列（G10） |
| `POST /community/posts` | `posts`、`post_images`、`audit_tasks` | 图片 1~9、`sort_order` 0~8 唯一 | ✅ 已具备 |
| `POST/DELETE /community/posts/{id}/like` | `post_likes`、`posts.like_count` | 联合主键幂等 | ✅ 已具备 |
| `POST /community/votes` | `posts(card_type=vote)`、`votes`、`vote_options`、`vote_images` | 选项配图、顶层图片 0~3 | ⚠️ 缺表（G6） |
| `POST /community/votes/{id}/participate` | `votes`、`vote_options`、`vote_ballots` | 唯一键 `(vote_id,user_id)`；`reason` 非必填 | ✅ 已具备（理由可空见 §6.2-12） |
| `GET /community/votes/{id}/reasons` | `vote_ballots`、`vote_options`、`pm_user_profile` | `(vote_id, created_at DESC, id DESC)` | ✅ 已具备 |
| `POST /community/votes/{id}/dismiss` | `feed_dismissals` | 以 `post_id` 为粒度的排除 | ✅ 已具备（需 vote→post 映射） |
| `GET /pets`、`GET /pets/{id}` | `pets`、`pet_photos`、`pet_photo_walls`、`pm_pet_category` | `category_id/intro/avatar_url` | ⚠️ 缺表缺列（G2/G3/G9） |
| `POST/PUT /pets` | `pets`、`pet_photos`、`pet_photo_walls`、`pet_avatar_configs` | 事务内替换图片与墙配置 | ⚠️ 同上 |
| `GET/POST /pets/{id}/care-records` | `pet_care_records` | `(pet_id, next_due_at)` 提醒索引 | ⚠️ 补索引 |
| `GET /pets/{id}/timeline`、`/milestones` | `pet_timeline_items`、`pet_milestones` | 系统来源唯一键防重 | ✅ 已具备（补 `media_file_id`） |
| `GET /rankings/pets` | `pet_ranking_periods`、`pet_ranking_snapshots`、`pets` | 发布后冻结名次与获赞数 | ❌ 缺表（G5） |
| `GET /pets/{id}/popularity`、`PUT /pets/{id}/like` | `pet_likes`、`pet_weekly_stats`、`pets.like_count` | 周/累计口径分离 | ❌ 缺表（G4） |
| `GET /mbti/questions`、`POST/GET /pets/{id}/mbti-results` | `mbti_questions`、`pet_mbti_results` | 一期，独立脚本必执行 | ✅ v2.1 补齐（§6.2-16） |
| `GET /messages`、`POST /messages/read` | `messages` | `target_type/target_id`、`(user_id, message_type, is_read)` | ⚠️ 缺 2 列（G8） |

统计：39 条契约接口中，v1 表结构即可承载 20 条（1/2/6/8/10/12/13/14/17/18/19/20/21/22/27/28/29/30/31/39），
v2 补齐 16 条（3/4/5/7/9/11/15/16/23/24/25/26/32/33/34/38），其余 3 条为 MBTI（35/36/37，已确认进一期并由 `pets-me-community-mbti.sql` 承载）。

2026-11-16 拍板后表结构全部闭合。剩余差异都在接口/代码层，不在表结构：
响应信封、分页模型（改页码分页）、审核状态枚举（库已改，代码待改）、关注接口待补（§6.2）。

### 3.4 本机实测结果

| 场景 | 命令 | 结果 |
|---|---|---|
| 全新库 v2.1 | `pets-me-front-auth.sql` + `pets-me-community.sql` | ✅ 29 表 / 272 列 / 103 索引 / 36 CHECK |
| 性格测试 | `pets-me-community-mbti.sql` | ✅ 建表通过（+2 表 / 21 列 / 7 索引 / 3 CHECK）；`bit_key='1110x'` 被 CHECK 拒绝 |
| 旧库升级（带存量数据） | 先 `pets-me-community.sql`（补新表）再 `migration/…-v2.sql` | ✅ 补列/改列宽/改枚举/补索引/回填全部成功 |
| 审核枚举迁移 | 预置 `online`、`offline`、`pending` 三种存量 | ✅ 变为 `published`、`rejected`、`pending`；`legacy_review_status_rows=0`；列注释同步 |
| 理由转可空 | 预置理由为空串与有理由两条 | ✅ 列定义变为 `DEFAULT NULL`，存量空串保留 |
| 关注计数回填 | 迁移时按 `pm_user_follow` 重算 `follower_count/following_count` | ✅ 空表时为 0 |
| 升级幂等 | 同一迁移脚本连续执行 2 次 | ✅ 第二次全部跳过，自检输出 `missing_columns=0`、`missing_tables=0` |
| 脏数据保护 | 预置 `visibility='friends'` 的存量行后升级 | ✅ 输出 `[WARN] 跳过 CHECK …` 并继续，不中断升级 |
| 全新建库后再跑迁移 | v2.1 全量库执行迁移脚本 | ✅ 无副作用（no-op） |

---

## 4. 新增表设计

### 4.1 `pm_user_follow` 关注关系（2026-11-16 新增）

| 列 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `follower_id` | BIGINT | PK 一部分 | 发起关注的人 |
| `followee_id` | BIGINT | PK 一部分 + CHECK `<>` | 被关注的人 |
| `created_at` | DATETIME(3) | 默认当前时间 | 关注时间 |

- 联合主键 `(follower_id, followee_id)` 保证重复关注幂等（重复插入由唯一键拒绝，服务端映射为成功）。
- 索引 `(followee_id, created_at DESC, follower_id)` 服务「粉丝列表」分页，`(follower_id, created_at DESC, followee_id)` 服务「关注列表」分页。
- 计数在 `pm_user_profile.follower_count / following_count`，与关系写入/删除同一事务维护（口径见 ADR-14）。
- CHECK 直接禁止自关注，避免只靠接口层校验。

### 4.2 `pm_pet_category` 一二级分类树

| 列 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | VARCHAR(64) | PK | 一级 `cat`、二级 `cat-1`；与契约 `id` 一致，前端 Mock 同口径 |
| `parent_id` | VARCHAR(64) | NOT NULL DEFAULT '' | 一级为空串（不是 NULL，见 ADR-01） |
| `level` | TINYINT UNSIGNED | NOT NULL + CHECK(1,2) | 层级 |
| `code` | VARCHAR(32) | DEFAULT '' | 一级与 `id` 一致，供 MBTI 判定 `cat/dog` |
| `name` | VARCHAR(64) | NOT NULL | 展示名 |
| `aliases` | JSON | NULL | 搜索别名数组（「英短」→ 英国短毛猫） |
| `enabled` | TINYINT(1) | DEFAULT 1 | 停用也下发，由前端过滤（契约 §5.7） |
| `sort_order` | INT | DEFAULT 0 | 同层顺序 |

唯一键 `(parent_id, name)` 防同级重名；索引 `(parent_id, sort_order)`（建树）、`(level, enabled, sort_order)`（取启用树）。
CHECK 保证「一级必有空 parent、二级必有 parent」的父子一致性。

### 4.3 `pet_photos` 宠物照片

`(pet_id, sort_order)` 唯一保证照片墙窗口顺序不冲突；`(pet_id, media_file_id)` 唯一防止同一张图重复挂载；
`sort_order <= 8` 与「建议最多 9 张」对齐；`media_file_id` 是唯一可信关联键，`url/width/height` 为展示快照。

### 4.4 `pet_photo_walls` 照片墙（一宠一墙）

主键即 `pet_id`。`photo_ids` 用 JSON 数组保存「按模板窗口顺序」的媒体 ID，`mode=multi|single`，
`single_photo_id` 服务单图切割模式，`gap` 固定 3。选 JSON 而不是关联表：墙是纯展示配置、整存整取、
不需要按窗口查询，JSON 避免每次保存都删插多行（契约 §4.7 的三个数组字段即天然 JSON 形状）。

### 4.5 `pet_likes` / `pet_weekly_stats` 宠物人气

- `pet_likes`：`(pet_id, user_id)` 联合主键，天生幂等；`(user_id, created_at)` 供「我点过谁」，`(pet_id, created_at)` 供周区间计数。
- `pet_weekly_stats`：`(pet_id, week_start)` 主键，`like_count` 由结算任务刷新；`(week_start, like_count DESC, pet_id)` 直接支撑周榜排序。
- `pets.like_count` 是累计获赞的冗余计数，与 `pet_likes` 同事务增减；周口径只看 `pet_weekly_stats`，两者不混用（契约 §5.33 同时要 `weeklyCount` 与 `totalCount`）。

### 4.6 `pet_ranking_periods` / `pet_ranking_snapshots` 榜单

- 周期批次表：`(period_type, period_start, category_l1_id)` 唯一，`status=draft|published`、`published_at`。
- 快照表：`(period_id, pet_id)` 唯一（一宠一条）+ `(period_id, rank_no, pet_id)` 唯一（允许同分并列同名次）。
- 快照里冗余 `name_snapshot/category_*/photo_url/like_count`，发布后即使宠物改名、改分类、掉赞也不影响历史榜单 —— 这是契约 §5.32「榜单发布后应固定名次和获赞数」的落地方式。
- 拆两张表而不是一张：发布是批次级原子操作（一个周期一个分类一次发布），单表需要把 `published_at` 在每行重复且无法表达「本批次已发布」。

### 4.7 `vote_images` 投票补充图片

`(vote_id, sort_order)` 唯一、`sort_order <= 2`（0~2 共 3 张），`(vote_id, media_file_id)` 唯一防重复。
与 `vote_options.image_file_id` 分开：前者是契约 §4.14 的投票级 `images[]`，后者是 PRD §5.3 的选项配图，两者语义不同，都保留（§6.2-13 确认维持现状）。

### 4.8 性格测试表（`pets-me-community-mbti.sql`，一期必执行）

- `mbti_questions`：`species + version + enabled + sort_order` 为取题索引；`options` JSON 固定两项；`is_tiebreaker` 标记决胜题；`version` 让结果可回溯题库版本。
- `pet_mbti_results`：`result_json` 保存完整计算快照（scores/percentages/dimensions/tieBreaks/answers/questionSnapshot），
  `(pet_id, created_at DESC)` 支撑「历史取第一条」，`bit_key` 用正则 CHECK 兜底四位 0/1。
- `pets.mbti_type_code` / `mbti_tested_at` 是最近结果投影，避免列表接口联表（开发方案 §5.5）。
- 2026-11-16 拍板进一期：本脚本与社区 DDL 同批执行，不再是"二期可选"。

---

## 5. 现有表调整与兼容影响

| 表 | 问题 | 依据 | v2 处置 | 现有代码影响 |
|---|---|---|---|---|
| `pm_user_profile` | 缺性别/可见性/生日；`nickname` 30 超过契约 20；`bio` 120 超过契约 60；缺宠物数、粉丝/关注数 | 契约 §4.2/§4.3/§5.4 + 2026-11-16 拍板做关注 | 补 `gender`、`is_gender_visible`、`birthday`、`pet_count`、`follower_count`、`following_count`；`nickname→VARCHAR(20)`、`bio→VARCHAR(60)`（迁移先截断） | 无（新增列带默认值；`ProfileService` 现有 insert 不带新列，走默认值） |
| `pets` | `species` 只有 cat/dog/other，无法表达契约分类树；缺二级分类、简介、获赞数 | 契约 §4.10、开发方案 §5.5、PRD §5.5 | `species→VARCHAR(64)`（语义=一级分类 ID）、`breed→VARCHAR(64)` 保留为名称快照、补 `category_id/intro/like_count/mbti_*` | 无（`PetService` 现有写 species/breed 仍成立） |
| `pet_timeline_items` / `pet_milestones` | 图片只存 URL，无法回查媒体归属 | `AGENTS.md` §12「业务库保存 fileId」 | 补 `media_file_id`（可空） | 无 |
| `pet_care_records` | 宠物主页提醒按 `pet_id` 查最近到期，只有 `(next_due_at,type)` 索引 | PRD §5.5 到期提醒 | 补 `(pet_id, next_due_at)` | 无 |
| `media_files` | 无去重索引；状态枚举未约束 | 契约 §4.5、开发方案 §5.2 | 补 `sha256` 索引、storage/status CHECK | 无 |
| `posts` | `species` 长度不够；缺二级分类与话题标签；无热榜/卡片类型索引；审核状态与契约枚举不一致 | 契约 §4.12、PRD §5.2、§6.2 第 15 条 | `species→VARCHAR(64)`，补 `category_id/tags`，补四个索引；`review_status` 枚举改 `draft/pending/published/rejected`（存量 `online→published`、`offline→rejected`） | **有**：`CommunityService`/`CommunityQueryMapper`/`CommunityMutationMapper`/`AuditService`/`ModerationService`/集成测试共 15 处 `online`、`offline` 字面量必须同批改（§6.2 第 15 条） |
| `post_images` | 同一帖可重复挂同一媒体 | 幂等要求 | 补 `(post_id, media_file_id)` 唯一 | 无（当前写入路径不会重复挂载） |
| `votes` | 缺关闭时间事实 | 定时任务可观测性 | 补 `closed_at`，迁移回填历史 `closed` 行的 `updated_at` | 无 |
| `vote_options` | 契约 `VoteOption` 少了 PRD 要求的选项配图 | PRD §5.3 | **保留** `image_file_id/image_url`；§6.2-13 拍板维持现状，契约暂不改 | 无 |
| `vote_ballots` | 契约允许空理由（§6.2 第 12 条拍板按契约） | 契约 §5.18 | `reason` 改为 `VARCHAR(200) DEFAULT NULL`；NULL 与空串等价，`reasonCount` 只统计非空理由 | 无（列变宽松；`VoteService` 现有非空校验需在下批代码中放开） |
| `messages` | 缺跳转目标 | 契约 §4.22、开发方案 §5.9 | 补 `target_type`（默认 `none`）、`target_id`、`(target_type,target_id)` | 无（存量消息 `target_type='none'`） |
| `audit_tasks` | 无法区分举报来源与抽查 | 开发方案 §5.5、PRD §5.8 | 补 `source`（默认 `publish`）、`report_id`、`(source, human_status, created_at)` | 无 |
| `pet_avatar_configs` | `tail` 必填但只有柯基有尾巴选项；渲染字段强制非空 | PRD §5.6 | `tail/render_task_id/render_version/manifest_version` 改为 `NOT NULL DEFAULT ''` | 无（现有写入均带值） |
| `feed_dismissals` | 粒度是 post，而接口是 vote | 契约 §5.21 | 不改结构，要求接口层做 vote→post 映射（§6.2 第 15 条） | 无 |
| `pm_user_follow`（新增） | 契约 `followerCount` 无落点 | 契约 §4.2 + 拍板做关注 | 见 §4.1 | 无（纯新增） |

> 兼容性结论：v2 对现有表**只新增列（可空或带默认值）、放宽长度、补索引与约束**；收窄只有 `nickname`、`bio` 两处，且迁移脚本先截断存量。因此现有 Java 代码无需改动即可继续运行。

---

## 6. 冲突清单与拍板结论

### 6.1 冲突清单（原始记录，结论见 §6.2）

| # | 冲突 | 双方证据 | v2 初始处置 | 现状 |
|---:|---|---|---|---|
|---:|---|---|---|---|
| 1 | 一级分类范围 | PRD §5.2「按宠物物种（猫/狗/其他）」；契约 §4.9/§5.7 与前端 Mock 为 10 个一级分类、117 个二级分类 | 表结构按分类树建，不写死枚举 | ✅ 已拍板：分类数量属数据问题，结构不变（§6.2-11） |
| 2 | 昵称长度 | 契约 §4.1「最多 20 字符」；旧设计文档「1~30 字」 | 取契约 20，DB 收紧 | 不阻塞 |
| 3 | 简介长度 | 契约 §4.3「最多 60」；旧设计「0~120 字」 | 取契约 60，DB 收紧 | 不阻塞 |
| 4 | 宠物名字长度 | 契约 §4.10「最多 30」；旧设计「1~20 字」 | 取契约 30，DB 放宽 | 不阻塞 |
| 5 | 投票理由是否必填 | PRD §5.3/§7.3「理由必填」；契约 §5.18「可为空字符串」 | 原按 PRD 建 `NOT NULL` | ✅ 已拍板改按契约：`reason` 转可空（§6.2-12） |
| 6 | 投票选项配图 | PRD §5.3「每项可选配 1 张图」；契约 §4.13 `VoteOption` 只有 `id/text/voteCount` | DB 保留配图列 | ✅ 已拍板维持现状，契约与前端暂不改（§6.2-13） |
| 7 | 审核状态枚举 | 实现与 DB 为 `pending/online/offline/rejected`；契约 §4.12 为 `draft/pending/published/rejected` | 原计划只做接口映射 | ✅ 已拍板按契约改库枚举（§6.2-15），代码待同批改 |
| 8 | `followerCount` 语义 | 契约 §4.2 必填；PRD 无关注关系 | 原不建 `follower_count` | ✅ 已拍板做关注：`followerCount`=粉丝数，并新增 `following_count`（§6.2-14） |
| 9 | MBTI 是否进一期 | PRD §2.3 列为二期；契约 §5.35-§5.37 已列接口 | 结构冻结、单独脚本 | ✅ 已拍板进一期，脚本必执行（§6.2-16） |
| 10 | 照片墙更新语义 | 契约 §5.26 用 `PUT` 但允许只提交 `photos/wall` | JSON 整存 | ✅ 已拍板按契约保留 `PUT`，后端按“字段缺失不修改”实现（§6.2-17） |
| 11 | 分类是否允许为空 | 契约 §4.10 `categoryId` 必填；存量宠物没有分类 | `pets.category_id` 可空（迁移只能留空），新建/更新时服务端强校验 | 不阻塞 |
| 12 | 帖子长正文 `body` | 契约 §4.12 可选；PRD §5.2 只要求 0~1000 字正文 | 不建 `body` 列，正文统一 `posts.content` | 不阻塞 |
| 13 | 话题标签形态 | PRD §5.2「话题标签」；契约 §4.12 `tags?: string[]` | 一期 `posts.tags` JSON 数组；标签字典表/标签聚合榜留到有运营需求时再建 | 不阻塞 |
| 14 | 分页模型 | 契约 §2.4 页码分页；原 `AGENTS.md` §5.1 游标分页 | 索引同时支撑两种排序 | ✅ 已拍板按契约页码分页，`AGENTS.md` 已同步（§6.2 补充项） |
| 15 | 不感兴趣粒度 | 契约 §5.21 以 vote 为单位；表以 post 为单位 | 结构复用 post 粒度（投票帖本身就是 post），接口层映射；若将来要「不看某作者」需扩展 | 不阻塞 |
| 16 | 时间轴/年表匿名访问 | 契约 §5.30/§5.31 标匿名；原 PRD §4「仅主人可见」 | 表结构不区分 | ✅ 已拍板按契约：随宠物可见性生效，PRD §4 已同步（§6.2 补充项） |
| 17 | 宠物数量上限如何防并发 | PRD §7.2 上限 3；实现按设计 §6.5 用 `pm_user` 行锁 + count | 沿用行锁方案，不新增 slot 唯一键（见 ADR-10） | 不阻塞 |

### 6.2 拍板结论（2026-11-16，与共享方案 §10.1 的 11–17 条一一对应）

| 编号 | 事项 | 结论 | 落地点 |
|---:|---|---|---|
| 11 | 一级分类范围 | 分类数量属数据问题，不影响表结构；正式清单由产品给 | 结构不变；种子数据待产出（前端 Mock 10 一级 / 117 二级可作初始来源） |
| 12 | 投票理由是否必填 | 非必填（按契约） | `vote_ballots.reason` → `DEFAULT NULL`；NULL 与空串等价；`reasonCount` 只统计非空理由；PRD §5.3/§7.3/§1.3 已同步 |
| 13 | 投票选项配图 | 维持现状，不动 | 保留 `vote_options.image_file_id/image_url`；契约与前端暂不改 |
| 14 | 用户统计口径 | 做关注功能 | 新增 `pm_user_follow` + `pm_user_profile.follower_count/following_count`；PRD §2.1/§4/§5.4/§5.10/§7 已同步；契约需补关注接口（共享方案 §10.2） |
| 15 | 审核状态 | 按契约改数据库枚举 | `posts.review_status` 改 `draft/pending/published/rejected`，存量 `online→published`、`offline→rejected`；字典已同步；**代码 15 处字面量需同批改** |
| 16 | MBTI 是否进一期 | 进一期 | `pets-me-community-mbti.sql` 改为必执行脚本；PRD §2.1/§2.3 已同步 |
| 17 | 照片墙保存语义 | 按契约 | 保留 `PUT /pets/{petId}`，后端实现“字段缺失即不修改”；表结构不变 |
| 补充 | 时间轴/年表匿名访问 | 按契约 | 随宠物可见性生效；PRD §4 隐私规则、§6 非功能需求已同步 |
| 补充 | 分页模型 | 按契约页码分页 | `page/pageSize`（默认 10、上限 50、返回 `total`）；`backend/AGENTS.md` §5.1、PRD §6 已同步；游标分页仅作过渡 |

> 结论同步范围：根目录 `PRD.md`（§1.3/§2.1/§2.2/§2.3/§4/§5.2/§5.3/§5.4/§5.9/§5.10/§6/§7）、
> `backend/AGENTS.md`（§4.2/§5.1/§5.2/§5.3/§5.5/§12）、`BACKEND_API_CONTRACT_DEVELOPMENT.md` §10.1/§10.2、
> `backend/sql/*`（主 DDL、迁移、MBTI、字典）。
> 仍需契约新增：关注接口（`POST/DELETE /users/{userId}/follow`、关注/粉丝列表）与 `followingCount`、`isFollowing` 字段。

---

## 7. 关键设计决策（ADR）

**ADR-01 分类主键用字符串业务 ID，`parent_id` 用空串而非 NULL。**
分类 ID 需要跨前后端稳定（`cat`、`cat-1`，与前端 Mock、`categoryL1Id` 契约字段完全一致），用自增数字会让契约再引入一层映射。
一级 `parent_id` 若用 NULL，`UNIQUE(parent_id, name)` 会因 NULL 互不相等而失效（同级重名无法拦截），故统一空串，同时正好满足契约「一级 `parentId` 固定为空字符串」。

**ADR-02 `pets.species` / `posts.species` 列名保留，语义升级为一级分类 ID。**
改名为 `category_l1_id` 需要同时改 Java 实体、Mapper XML、Service、响应 DTO 与集成测试（仅后端就有 27 处引用），且当前环境无 JDK21/Maven 无法编译验证。
折中：保留列名、注释写明语义、长度放宽到 64，并在 §12 登记改名任务，等具备编译回归环境后一次性改名（迁移 `ALTER TABLE … RENAME COLUMN`）。

**ADR-03 二级分类 `category_id` + 名称快照 `breed`。**
契约 `PetSummary.category` 需要 `{id,name,firstLevel}`；列表接口若每次都联表 `pm_pet_category` 会放大 3 只宠物 × N 个列表项的查询成本。保留 `breed` 作为二级分类名快照（PRD 里「品种」本来就是这个语义），只在一级分类需要 `code` 时联表。

**ADR-04 审核状态按契约迁移数据库枚举（2026-11-16 修订，原决策为「只做 API 映射」）。**
拍板要求数据库与契约同枚举，代价是必须同批改代码：`CommunityQueryMapper.xml`、`CommunityQueryMapper.java`、
`CommunityMutationMapper.java`、`CommunityService.java`（6 处）、`AuditService.java`、`ModerationService.java`、
集成测试共 15 处 `online`/`offline` 字面量。为避免半迁移，采用「先改代码再用新枚举查库」的上线顺序：
代码同时兼容新旧值 → 执行迁移 UPDATE → 收尾删除兼容分支。
管理端「下架」语义落 `rejected`（契约无独立下架态），原因写入 `audit_tasks.reject_reason`。

**ADR-05 投票理由可空（2026-11-16 修订，原决策为 `NOT NULL`）。**
拍板按契约，`reason` 转 `VARCHAR(200) DEFAULT NULL`。约定：NULL 与空串等价，接口层统一归一化为空字符串；
`reasonCount` 与理由列表只统计 `reason IS NOT NULL AND reason <> ''` 的记录；
写入侧不再强制非空，只校验 ≤200 字。这样既保留「填了就是讨论」的产品价值，也不阻断只投票不写理由的用户。

**ADR-06 榜单拆「周期批次 + 快照」两张表。**
一次发布 = 一个周期 + 一个分类的整批榜单，`published_at` 属于批次而非条目；拆表后发布可以原子化（`UPDATE periods SET status='published'`），且能表达「本周期尚未发布」这一状态，避免出现半批次脏数据。

**ADR-07 计数列口径与 `AGENTS.md` §12 保持一致。**
`posts.like_count`、`pets.like_count`、`votes.total_votes`、`vote_options.vote_count`、`pm_user_profile.*_count`
（含 `pet_count`、`follower_count`、`following_count`）落库、同事务维护；
`reasonCount` 继续从 `vote_ballots` 实时聚合（**只统计非空理由**），**但读查询必须走 `vote_id` 索引子查询**。
现有 `CommunityQueryMapper.xml` 的 feed 查询对 `vote_ballots` 做了全表 `GROUP BY` 派生表，属于典型反模式；本期不改代码，已在 §8.2 与 §11 登记为接口层必改项（进入代码同步任务时一并处理）。

**ADR-08 不建外键。**
与 RuoYi 基线一致；外键会在删除宠物/帖子、批量清理、分库迁移时为运维制造阻塞。一致性由「事务 + 唯一键 + 归属校验 + 补偿任务」保证，所有关系列（`pet_id`、`post_id`、`media_file_id`）必须在 Service 层校验归属。

**ADR-09 CHECK 约束只兜底高价值不变量。**
枚举值、层级/父子一致性、排序位区间、`pet_count ≤ 3`、`gender/可见性联动`、`bit_key` 格式。
理由：MySQL 8.0.16+ 才真正执行，5.7 会解析后忽略，所以约束是**第二道防线**，服务端校验仍是第一道；也因此迁移脚本在加约束前先检查存量违规行，避免升级失败（§10.3）。

**ADR-10 宠物上限沿用行锁方案，不加 slot 唯一键。**
设计 §6.5 已实现 `SELECT … FROM pm_user FOR UPDATE` + count，能串行化同用户新增。
「`slot_no` + `UNIQUE(user_id, slot_no)`」是更强的数据库级兜底，但需要回填存量、改造插入逻辑、处理删除后的空洞，且会与已评审的设计文档冲突，故列为备选（§12），本期不采纳。

**ADR-11 时间、字符集、ID 类型统一。**
时间统一 `DATETIME(3)`；日期统一 `DATE`；字符集 `utf8mb4` 且不显式指定排序规则（跟随实例，避免 MySQL 5.7 不认 `utf8mb4_0900_ai_ci`）；主键 `BIGINT`，对外 JSON 一律字符串化（契约 §2.3）。

**ADR-12 媒体关联一律以 `media_file_id` 为准。**
`url/width/height` 是展示快照，可被 CDN 域名切换改写；服务端不信任客户端上传时提交的 `url/size`，只认 `fileId` 回查（开发方案 §5.2）。

**ADR-13 中文搜索用 ngram 全文索引。**
契约 §5.8 要求搜索覆盖帖子正文与投票问题，`LIKE '%…%'` 无法走索引。`FULLTEXT … WITH PARSER ngram` 在 MySQL 5.7+ 内置可用，无需插件；需在实例配置 `ngram_token_size=2`（默认值即 2）以获得两字词命中。投票问题可复用同一策略（需要时再给 `votes.question` 加索引）。

**ADR-14 关注关系用单表 + 两张计数字段（2026-11-16 新增）。**
关注是双向可查的一对多关系：`pm_user_follow(follower_id, followee_id)` 一张表即可，无需正反两张表。
两个方向各建一个覆盖排序的索引，支撑「粉丝列表 / 关注列表」按时间分页。
`follower_count`、`following_count` 落在 `pm_user_profile`，与关系写入/删除同一事务加减，并用 `CHECK (follower_id <> followee_id)` 从库层面禁止自关注。
不做「关注动态流」的物化表：一期没有该需求，PRD §2.2 已明确不做。

**ADR-15 分页模型改为页码分页，表结构不改。**
2026-11-16 拍板按契约 `page/pageSize`（默认 10、上限 50、返回 `total`）。
页码分页需要稳定且唯一的次序键：Feed 用「推荐分 + `post_id`」，列表用「`created_at` + `id`」，
现有索引（`idx_posts_feed`、`idx_posts_feed_hot`、`idx_posts_user_created`、`idx_vote_ballots_reason_page`、
`idx_messages_user_page`、`idx_pet_timeline_pet_happened`）已同时覆盖两种分页，**不需要为分页新增任何索引或列**。
代价是每个列表要多一次 `COUNT(*)`，因此 `COUNT` 查询必须复用同一 `WHERE`（含 reviewer 个性化过滤条件），
且大表 `COUNT` 需要观察性能（见 §12 第 7 条）。

---

## 8. 索引与典型查询映射

### 8.1 主要查询路径

| 场景 | 表 | 走的索引 | 说明 |
|---|---|---|---|
| Feed 最新 | `posts` | `idx_posts_feed (review_status, published_at DESC, id DESC)` | 游标 `(score, id)` 稳定翻页 |
| Feed 最热 | `posts` | `idx_posts_feed_hot (review_status, like_count DESC, published_at DESC, id DESC)` | v2 新增，避免热榜全表排序 |
| Feed 按分类 | `posts` | `idx_posts_category (species, review_status)` | 一级分类等值 + 审核态等值 |
| Feed 卡片类型过滤 | `posts` | `idx_posts_card (card_type, review_status, published_at DESC)` | 契约 `contentType=post|vote` |
| 搜索 | `posts` | `ft_posts_content` | ngram 全文，两字词可命中 |
| 我的帖子 | `posts` | `idx_posts_user_created (user_id, created_at DESC, id DESC)` | |
| 帖子图片 | `post_images` | `uk_post_images_order (post_id, sort_order)` | 按窗口顺序直取 |
| 投票详情 | `votes` | `uk_votes_post_id` | 1:1 关系 |
| 投票截止扫描 | `votes` | `idx_votes_status_deadline (status, deadline_at)` | 每分钟扫描 |
| 理由分页 | `vote_ballots` | `idx_vote_ballots_reason_page (vote_id, created_at DESC, id DESC)` | 覆盖排序与游标 |
| 理由计数 | `vote_ballots` | `uk_vote_ballots_user (vote_id, user_id)` 前缀 | 必须写成 `SELECT COUNT(*) … WHERE vote_id=?` 子查询 |
| 我的投票 | `vote_ballots` | `idx_vote_ballots_user (user_id, created_at DESC)` | 参与者视角 |
| 我的宠物 | `pets` | `idx_pets_user_status (user_id, status, created_at)` | 稳定顺序 |
| 宠物照片/墙 | `pet_photos` / `pet_photo_walls` | `uk_pet_photos_order` / PK | |
| 提醒 | `pet_care_records` | `idx_pet_care_pet_due (pet_id, next_due_at)` + `idx_pet_care_due_type` | 单宠提醒 / 全量扫描分开 |
| 宠物周获赞 | `pet_weekly_stats` | PK `(pet_id, week_start)` | popularity 页面 |
| 周榜排序 | `pet_weekly_stats` | `idx_pet_weekly_rank (week_start, like_count DESC, pet_id)` | 结算任务 |
| 榜单详情 | `pet_ranking_snapshots` | `uk_pet_ranking_snapshot_rank` / `uk_pet_ranking_snapshot_pet` | 取榜 / 取我的名次 |
| 消息列表 | `messages` | `idx_messages_user_page (user_id, created_at DESC, id DESC)` | |
| 未读角标 | `messages` | `idx_messages_user_type_read (user_id, message_type, is_read)` | |
| 审核队列 | `audit_tasks` | `idx_audit_human_status`、`idx_audit_source` | 人工队列 / 举报来源 |
| 媒体清理 | `media_cleanup_tasks` | `idx_media_cleanup_status_retry` | 5 分钟重试任务 |
| 上传去重 | `media_files` | `idx_media_files_sha256` | v2 新增 |
| 粉丝列表 | `pm_user_follow` | `idx_pm_user_follow_followee (followee_id, created_at DESC, follower_id)` | v2.1 新增 |
| 关注列表 | `pm_user_follow` | `idx_pm_user_follow_follower (follower_id, created_at DESC, followee_id)` | v2.1 新增 |
| 是否已关注 | `pm_user_follow` | PK `(follower_id, followee_id)` | 点查幂等 |

### 8.2 页码分页（2026-11-16 拍板）的索引结论

页码分页需要「同一过滤条件下有序取一段 + 同一条件下 `COUNT(*)`」：

- 有序取段：复用 §8.1 的索引，无需新增。
- `COUNT(*)`：`WHERE review_status='published' AND ...` 走 `idx_posts_feed` 前缀即可完成索引覆盖计数；
  个性化过滤（已投/已 dismiss）会退化为 `NOT EXISTS` 子查询计数，量大时应缓存 `total` 或前端不展示总数。
- 结论：**分页模型变化不产生任何表结构变更**（ADR-15），只是接口层多一次计数查询。

### 8.3 已识别的查询反模式（属接口层改造，不在本次范围）

1. Feed 查询把 `vote_ballots` 聚合成派生表再 JOIN：随选票量增长会退化为全表扫描聚合。
   应改为 `(SELECT COUNT(*) FROM vote_ballots vb2 WHERE vb2.vote_id = v.id) AS reason_count`，
   走 `uk_vote_ballots_user` 前缀索引；或在量级临界点后按 ADR-07 引入 `votes.reason_count` 计数列。
2. `SELECT *` 包裹派生表的写法会强制物化临时表，建议显式列出列并直接 ORDER BY。
3. 搜索走 `LIKE '%…%'`，与 v2 的 ngram 全文索引不匹配，接口层需切换检索方式。

---

## 9. 容量与性能估算

| 表 | 3 千 DAU 估算行数 | 说明 |
|---|---:|---|
| `pm_user_profile` | 3 万 | 与 `pm_user` 等比 |
| `pets` | 6 万 | 人均 2 只，上限 3 |
| `pet_photos` | 54 万 | 人均 9 张 |
| `posts` | 30 万 | 含投票帖 |
| `post_images` | 180 万 | 人均 6 张 |
| `post_likes` | 600 万 | 主要写热点，联合主键顺序按 `post_id` 前缀便于按帖查 |
| `votes` / `vote_options` | 6 万 / 20 万 | |
| `vote_ballots` | 120 万 | 唯一键保证一人一票 |
| `pet_likes` | 90 万 | 与帖子点赞同量级偏小 |
| `pet_weekly_stats` | 6 万/周 | 可设 13 周滚动清理 |
| `pet_ranking_snapshots` | 3 千/周期/分类 | 发布后只读 |
| `messages` | 90 万 | 可按月归档 |
| `audit_tasks` | 30 万 | 可按月归档 |

结论：单库单表在 3 千 DAU、一年内的量级下无需分库分表；只需保证 Feed 与理由列表两类读查询走对索引。
达到 10 万 DAU 或 `post_likes` 千万级后，再考虑读副本、`votes.reason_count` 计数列、Feed 预生成（与 `AGENTS.md` §12 的「一期实时计算」一致）。

---

## 10. 迁移方案

### 10.1 执行顺序

```bash
# 1) 备份
mysqldump --single-transaction <db> > backup-before-v2.sql

# 2) 建缺失的新表（主 DDL 对新表是 IF NOT EXISTS，不会改动旧表结构）
mysql <db> < backend/sql/pets-me-community.sql

# 3) 补齐旧表的列/索引/约束并回填（幂等，可重复执行）
mysql <db> < backend/sql/migration/2026-11-16-pm-schema-v2.sql

# 4) 性格测试（已确认进一期，必执行）
# mysql <db> < backend/sql/pets-me-community-mbti.sql
```

### 10.2 回填与转换清单

| 对象 | 动作 | 说明 |
|---|---|---|
| `pm_user_profile.nickname` | 截断到 20 字符 | 与契约一致；被截断的行建议导出留档 |
| `pm_user_profile.bio` | 截断到 60 字符 | 同上 |
| `pets.species` / `posts.species` | `'other' → ''` | 空串即契约「未分类」，`other` 不是分类树里的合法 ID |
| `votes.closed_at` | `status='closed'` 行填 `updated_at` | 近似值，仅用于报表口径；如需精确需从任务日志回放 |
| `messages.target_type` | 默认 `'none'` | 存量消息没有结构化跳转目标，不回填猜测值 |
| `pets.like_count` | 默认 0 | 一期未上线宠物点赞，无历史数据 |
| `pets.category_id` | 保持 NULL | 存量 `breed` 是自由文本，无法自动映射到分类树，需人工或界面二次确认 |
| `audit_tasks.source` | 默认 `'publish'` | 旧任务都来自发布流程 |
| `posts.review_status` | `online → published`、`offline → rejected`、其他脏值 → `pending` | 2026-11-16 拍板按契约统一枚举；先摘旧 CHECK、再改数据、最后加新 CHECK，并同步列注释 |
| `vote_ballots.reason` | 改为可空（`DEFAULT NULL`） | 契约 §5.18；存量空串保持空串，不强制转 NULL |
| `pm_user_profile.follower_count/following_count` | 按 `pm_user_follow` 重算 | 首次升级时表为空，结果为 0；之后由业务事务维护 |
| `pets.idx_pets_user_status` | 2 列 `(user_id,status)` → 3 列 `(user_id,status,created_at)` | 同名索引只改列，`ADD INDEX` 会因重名跳过，迁移用「先 DROP 再 CREATE」并按实际列定义比对，重复执行不再重建 |

### 10.3 脏数据处置

- 加 CHECK 前先执行违规统计；有违规即打印 `[WARN] 跳过 CHECK …` 并继续，不让升级中断。
- 已实测的跳过场景：`posts.review_status='published'`、`pets.visibility='friends'`。
- 清洗原则：先按 §6 冲突结论确定目标枚举，再 `UPDATE` 归并，最后重跑迁移脚本补上缺失约束。

### 10.4 验证清单（已在本机执行）

```sql
-- 结构自检：迁移脚本末尾自动输出，两行都必须为 0
-- missing_columns / missing_tables

-- 抽查数据回填
SELECT CHAR_LENGTH(nickname) FROM pm_user_profile;                -- ≤ 20
SELECT COUNT(*) FROM pets  WHERE species = 'other';               -- 0
SELECT COUNT(*) FROM posts WHERE species = 'other';               -- 0
SELECT COUNT(*) FROM votes WHERE status='closed' AND closed_at IS NULL; -- 0
SHOW CREATE TABLE posts;                                          -- 含 tags / category_id / ft_posts_content
```

### 10.5 回滚

迁移只做「加表、加列、放宽长度、加索引、加约束」，唯一的数据改写是两处截断与 `'other' → ''`。

- 结构回滚：`ALTER TABLE … DROP COLUMN/DROP INDEX/DROP CHECK`（按 §10.2 清单反向逐个执行），或直接恢复 §10.1 的备份。
- 数据回滚：`nickname`/`bio` 的截断不可逆，必须依赖升级前备份；`'other' → ''` 可反向 `UPDATE … SET species='other' WHERE species=''`（但会误伤本来就没分类的行，不建议）。
- 因此升级窗口内**必须先备份**，且在低峰期执行（`ALTER` 大表会触发表重建，`post_likes`、`vote_ballots` 等大表考虑 `ALGORITHM=INPLACE, LOCK=NONE`，加索引本身支持在线）。

---

## 11. 落地顺序与验收标准

| 阶段 | 内容 | 依赖 | 验收 |
|---|---|---|---|
| D1 | 本文档 + 三个 DDL 评审通过 | 已完成（§6.2 拍板） | 结论已同步 PRD / AGENTS / 共享方案 |
| D2 | 开发库执行 v2.1 迁移 + MBTI 脚本 | D1 | §10.4 检查全绿；`legacy_review_status_rows=0` |
| D3 | 分类种子数据（10 一级 / 117 二级，来源前端 Mock + 产品正式清单） | §6.2-11 | 分类树接口可返回完整树 |
| D4 | Java 实体/Mapper/枚举常量与新表对齐（本次未做） | D2 | 编译通过；`ruoyi-generator` 导入新表生成 CRUD |
| D5 | 审核枚举代码改造（15 处字面量）+ 关注接口 + 分页改页码 + 理由放开非空 | D4 | 契约级联调通过；`published` 过滤生效 |
| D6 | 性格测试接口（题库/保存/历史） | D2/D4 | 三个 MBTI 接口联调通过 |

结构级验收标准：

1. 每个契约接口的必填字段都能在 §3.3 矩阵里定位到具体表列，或明确标注为「计算/映射字段」；
2. 每张表都有明确归属（小程序 / 管理端 / 任务），无孤儿表；
3. 所有唯一键都有对应业务规则说明（一人一票、一帖一投、一人一赞等）；
4. 所有计数列都有维护方与事务边界说明；
5. 迁移脚本在旧库、全新库、脏数据库三种场景下都能执行完（已实测）。

---

## 12. 后续与备选方案

1. **列名统一**：`pets.species`、`posts.species` 改名 `category_l1_id`（ADR-02），需在具备 JDK21 + Maven 的回归环境下一并提供代码改动。
2. **宠物 slot 唯一键**：`pets(user_id, slot_no)` + `CHECK slot_no BETWEEN 1 AND 3` 作为数量上限的数据库级兜底（ADR-10 备选）。
3. **`votes.reason_count` 计数列**：`vote_ballots` 达到千万级后，把实时聚合改为同事务维护的计数列。
4. **标签字典表**：`pm_post_tag` + `post_tag_relation`，支撑标签聚合页与搜索（PRD 一期只要求可选标签）。
5. **性格测试结果复核**：是否由后端重算 `bitKey/typeCode`（开发方案 §5.8）决定 `result_json` 是否需要额外存原始答案校验位；一期按“前端计算 + 后端结构校验 + 版本校验”执行。
6. **榜单结算口径**：周/月时区、同分并列规则、发布时间、保留周期（建议 13 周滚动）。
7. **页码分页的 `total` 性能**：Feed 个性化过滤下的 `COUNT(*)` 若成为瓶颈，按“缓存 total / 不展示总数 / 回退游标”三者之一决策，必须先改契约。
8. **消息归档**：`messages`、`audit_tasks` 按月归档到历史表。
9. **关注扩展**：关注动态流、互关标识、粉丝列表导出（PRD §2.2 明确一期不做，需要时再设计物化表）。

---

## 13. 变更记录

| 日期 | 版本 | 内容 |
|---|---|---|
| 2026-11-16 | v2.0 | 基于 PRD、接口契约草案与开发方案完成结构校验；新增 8 张表（61 列）与 2 张 MBTI 表；存量表补 18 列、调整 10 列；新增 38 个索引与 35 个 CHECK；交付幂等迁移脚本并在本机 MySQL 实测三条路径 |
| 2026-11-16 | v2.1 | 落实拍板结论（§6.2）：① 新增关注关系表 `pm_user_follow` 与粉丝/关注计数；② `posts.review_status` 改为契约枚举并迁移存量 `online→published`、`offline→rejected`；③ `vote_ballots.reason` 改为非必填；④ MBTI 确认进一期、脚本必执行；⑤ 时间轴/年表随可见性、分页改页码（表结构不变）。同步 PRD、`backend/AGENTS.md`、共享方案 §10.1/§10.2 与字典 SQL |
