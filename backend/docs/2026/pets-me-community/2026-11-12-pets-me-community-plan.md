# Pets Me 宠物社区后端执行计划

> 文档日期：2026-11-12  
> 当前阶段：字段来源、项目接口边界和执行计划已冻结，业务代码待实施  
> 执行原则：Mock 只提供接口业务字段，项目规范决定接口行为；数据库 snake_case、接口 camelCase、生成器优先、业务规则手写补齐
>
> 关联文档：[需求基线](2026-11-12-pets-me-community-requirements.md)、[系统设计](2026-11-12-pets-me-community-design.md)、[接口契约](2026-11-12-pets-me-community-api-contract.md)、[字段映射规范](2026-11-12-pets-me-community-field-mapping.md)
>
> 执行说明：本轮已完成可运行实现、DDL、OpenAPI 和真实接口切换。管理端与小程序已统一使用 `pets_me`；18 张表已导入代码生成器并完成字段配置、逐表 preview 和批量 ZIP 产物校验。生成 ZIP 未覆盖工作区，共享模块保留手写等价实现，避免生成模板覆盖已验证的事务、权限和状态机代码。

## 1. 目标

按前端现有 Mock 字段和页面闭环实现后端，不要求前端为普通字段改名。目标包括：

- 用户资料、帖子、Feed、投票、宠物、成长记录、消息、审核和形象配置接口。
- 数据库字段与 Mock 字段可解释映射。
- 可自动生成的 CRUD 代码通过 RuoYi 代码生成器产出。
- 手写代码只承载生成器无法表达的查询、状态机、权限、事务和外部调用。

## 2. 代码生成器事实

入口：`ruoyi-generator/src/main/java/com/ruoyi/generator/controller/GenController.java`

| 能力 | 接口 | 结论 |
|---|---|---|
| 查询数据库表 | `GET /tool/gen/db/list` | 导入前先创建并核对 DDL |
| 导入表 | `POST /tool/gen/importTable` | 自动生成 `gen_table` 和字段元数据 |
| 查看字段配置 | `GET /tool/gen/{tableId}` | 调整查询、必填、显示类型和字典 |
| 保存字段配置 | `PUT /tool/gen` | 生成前冻结字段策略 |
| 预览 | `GET /tool/gen/preview/{tableId}` | 生成前检查输出 |
| 下载 ZIP | `GET /tool/gen/download/{tableName}` | 默认推荐，避免覆盖工作区 |
| 批量下载 | `GET /tool/gen/batchGenCode` | 同模块多表一次生成 |
| 自定义路径生成 | `GET /tool/gen/genCode/{tableName}` | `allowOverwrite=false` 时禁用，不依赖 |
| 同步数据库 | `GET /tool/gen/synchDb/{tableName}` | DDL 变更后同步，保留已配置项 |

生成模板：

- Domain：`vm/java/model/domain/domain.java.vm`
- VO：`vm/java/model/vo/domainVo.java.vm`
- Query/Insert/Edit DTO：`vm/java/model/dto/*.vm`
- Mapper：`vm/java/mapper.java.vm`
- Service/Impl：`vm/java/service.java.vm`、`vm/java/serviceImpl.java.vm`
- 管理端 Controller：`vm/java/controller.java.vm`
- Mapper XML：`vm/xml/mapper.xml.vm`
- 菜单 SQL：`vm/sql/sql.vm`
- 管理页面：`vm/vue/index.vue.vm` 或 Element Plus 版本

生成器默认 Controller 使用 RuoYi `AjaxResult`、`@PreAuthorize` 和 `/module/business` 路径，因此只用于管理端；小程序 `/api/v1` Controller 必须手写。

## 3. 执行规则

1. 先在 `backend/sql/` 固化 DDL，禁止直接在生产库手工加字段后再补脚本。
2. DDL 字段名使用 snake_case，并与字段映射文档一致。
3. 每张表先导入代码生成器，配置模板类型、包名、模块名、业务名、查询字段、必填项、字典和显示控件。
4. 先用 `preview` 检查生成内容，再下载 ZIP；不要开启自定义路径覆盖。
5. 将生成代码按归属放入 `ruoyi-pets`、`ruoyi-admin` 或 `ruoyi-ui`，不要把所有文件堆在 `ruoyi-front`。
6. 先生成基础 CRUD，再补手写业务；手写代码不得复制生成器已有的 Mapper/Service CRUD。
7. DDL 变化后执行 `synchDb`，再重新预览和生成；不要手工维护 `gen_table_column` 与数据库两份定义。
8. 不使用 `/tool/gen/genValue` 写入 Mock 种子数据。该接口的 SQL 拼接能力已登记风险，种子数据使用受控 SQL 脚本。
9. 每次生成后检查编译、Mapper XML、包名、Controller 路径和菜单权限。

推荐生成参数：

| 参数 | 值 |
|---|---|
| 模板 | 单表 CRUD；主从表仅在明确需要生成管理页面时使用 |
| 包名 | `com.ruoyi.pets` |
| 模块名 | `pets` |
| 业务名 | 按表使用 `pet`、`care`、`post`、`vote`、`message`、`avatar`、`audit` |
| 前端类型 | 当前管理端为 Element UI，使用默认模板 |
| 生成方式 | ZIP 下载后归位 |
| ID | 大整数，不暴露给 JavaScript 时为字符串 |

表级生成配置：

| 表 | 类名 | 业务名 | 模板 | 说明 |
|---|---|---|---|---|
| `pm_user_profile` | `PmUserProfile` | `profile` | CRUD | 用户资料和统计管理 |
| `pets` | `Pet` | `pet` | CRUD | 宠物档案管理 |
| `pet_care_records` | `PetCareRecord` | `care` | CRUD | 健康记录管理 |
| `pet_timeline_items` | `PetTimelineItem` | `timeline` | CRUD | 时间轴管理 |
| `pet_milestones` | `PetMilestone` | `milestone` | CRUD | 大事年表管理 |
| `media_files` | `MediaFile` | `media` | CRUD | 管理端媒体查询 |
| `media_cleanup_tasks` | `MediaCleanupTask` | `mediaCleanup` | CRUD | 删除后的文件清理任务 |
| `posts` | `Post` | `post` | CRUD | 内容管理 |
| `post_images` | `PostImage` | `postImage` | CRUD | 可使用主子表模板 |
| `post_likes` | `PostLike` | `postLike` | CRUD | 查询为主，关闭新增编辑 |
| `feed_dismissals` | `FeedDismissal` | `dismissal` | CRUD | 查询为主，关闭新增编辑 |
| `votes` | `Vote` | `vote` | CRUD | 投票管理 |
| `vote_options` | `VoteOption` | `voteOption` | CRUD | 与 `votes` 使用主子表模板 |
| `vote_ballots` | `VoteBallot` | `ballot` | CRUD | 理由和投票查询 |
| `messages` | `Message` | `message` | CRUD | 消息管理 |
| `audit_tasks` | `AuditTask` | `audit` | CRUD | 审核队列基础 |
| `reports` | `Report` | `report` | CRUD | 举报审核管理 |
| `pet_avatar_configs` | `PetAvatarConfig` | `avatar` | CRUD | 形象配置查询 |

如果主子表模板生成的 Controller 不适合管理端业务路径，只复用生成的 Domain、Mapper、XML、Service 和前端页面骨架，Controller 按管理端需求调整。

生成器的主键模板默认使用 `IdType.ASSIGN_ID`。以下共享主键必须在生成后改为 `IdType.INPUT`，由业务显式传入：

- `pm_user_profile.user_id`，等于 `pm_user.id`。
- 其他以业务外键充当主键的表，按同样规则处理。

`post_likes` 和 `feed_dismissals` 使用联合主键，生成器单主键模型无法完整表达，代码生成后需手写 Mapper 主键条件。

## 4. 自动生成与手写边界

| 表/能力 | 自动生成 | 必须手写 |
|---|---|---|
| `pm_user_profile` | Domain、VO、DTO、Mapper、XML、Service、管理端 Controller | 登录后资料 upsert、统计聚合、接口归属校验 |
| `pets` | 完整 CRUD 和管理页面 | 用户归属、3 只上限、提醒投影、隐私字段裁剪 |
| `pet_care_records` | 完整 CRUD 和管理页面 | 到期提醒事件、幂等键、主人权限 |
| `pet_timeline_items` | 完整 CRUD 和管理页面 | 社区同步、按主人权限查询 |
| `pet_milestones` | 完整 CRUD 和管理页面 | 生日/到家/健康系统事件生成 |
| `media_files` | Domain、Mapper、管理端查询 | 图片上传、类型和文件头校验、服务端重编码、引用状态 |
| `posts` | Domain、VO、DTO、Mapper、XML、Service 基础 CRUD | 发帖事务、审核状态机、Feed 查询、公开字段白名单 |
| `post_images` | 主子表 Domain、Mapper、批量插入 | 图片排序、首图回填、媒体归属校验 |
| `post_likes` | Domain、Mapper、基础查询 | 点赞/取消幂等、计数事务、用户态 `isLiked` |
| `feed_dismissals` | Domain、Mapper | 叉掉幂等、推荐流排除 |
| `votes` | Domain、VO、DTO、Mapper、XML、Service 基础 CRUD | 创建、提交、截止、结果裁剪、审核联动 |
| `vote_options` | 主子表 Domain、Mapper、批量插入 | 数量、顺序、选项归属校验 |
| `vote_ballots` | Domain、Mapper、管理端查询 | 唯一投票、理由、计数事务、理由分页 |
| `messages` | Domain、VO、DTO、Mapper、XML、Service、管理端查询 | 消息生成、批量已读、订阅消息投递 |
| `audit_tasks` | Domain、VO、DTO、Mapper、XML、Service、审核管理页 | 机审回调、人工审核、下架通知 |
| `reports` | Domain、VO、DTO、Mapper、XML、Service、举报管理页 | 重复举报幂等、审核流转、内容处置 |
| `media_cleanup_tasks` | Domain、Mapper、管理端查询 | 物理删除后的文件清理、失败重试 |
| `pet_avatar_configs` | Domain、VO、DTO、Mapper、XML、Service、管理端查询 | 配置校验、合成、失败重试、回写头像 |

## 5. 阶段计划

### P0 契约、DDL 与生成器基线

- [x] 确认 Mock 仅作为接口业务字段名和层级来源；其余接口规范按项目要求执行。
- [x] 确认 API camelCase、数据库 snake_case。
- [x] 完成字段映射规范。
- [x] 阅读代码生成器入口、模板和输出边界。
- [x] 按映射文档编写 `backend/sql/pets-me-community.sql`。
- [x] 在开发库执行 DDL，并验证脚本可重复执行。
- [x] 导入代码生成器。
- [x] 为每张表配置 `gen_table_column` 的查询、必填、控件、字典和列表属性。
- [x] 预览各表生成结果，确认包名、类名、Mapper XML 和菜单 SQL。
- [x] 冻结 OpenAPI 和错误码。
- [x] 登记本地媒体、未来 OSS、微信内容安全和订阅消息配置项。

验收：DDL 可重复执行；生成代码可编译；Mock 字段均有映射结论；不存在未决字段名。

### P1 共享模块与用户资料

- [x] 新增 `ruoyi-pets` Maven 模块并接入 `ruoyi-front`、`ruoyi-admin`。
- [x] 生成 `pm_user_profile` 基础 CRUD。
- [x] 实现登录后资料幂等创建。
- [x] 实现 `GET /users/me`，返回 Mock 的 `id`、`nickname`、`avatarUrl`、`bio`、`stats`。
- [x] 保持项目登录路径和项目认证响应，登录不返回 `user`。
- [x] 实现项目会话校验响应，资料统一由 `GET /users/me` 获取。

验收：登录、冷启动校验、个人页和默认资料字段与 Mock 一致。

### P2 宠物与成长记录

- [x] 生成 `pets`、`pet_care_records`、`pet_timeline_items`、`pet_milestones` 基础代码。
- [x] 实现 `GET /pets/mine`、`GET /pets/{id}`、新增和编辑。
- [x] 实现 3 只上限并发控制。
- [x] 实现宠物 `visibility=public|private` 和 `canEdit` 权限投影。
- [x] 实现健康记录、时间轴、大事年表读写和主人权限。
- [x] 实现提醒计算与 Mock `reminder` 结构。
- [x] 生成管理端宠物、健康、时间轴、年表页面。

验收：Mock 字段完整返回；非主人不能读取私有成长记录；并发新增不超过 3 只。

### P3 媒体、帖子与 Feed

- [x] 生成 `media_files`、`posts`、`post_images`、`post_likes`、`feed_dismissals` 基础代码。
- [x] 实现图片上传并返回 Mock 字段，状态按项目媒体状态机。
- [x] 实现发帖请求兼容 `images[]`、`petId`、`petSpecies`。
- [x] 帖子详情返回有序多图和关联宠物公开卡片。
- [x] 实现审核状态 `pending|online|offline|rejected`。
- [x] 实现 Feed 的 `cursor/limit/list/nextCursor/hasMore` 响应。
- [x] 实现详情、点赞和叉掉。
- [x] 生成管理端内容管理页面。

验收：Feed 晒图/投票卡字段与 Mock 一致；点赞幂等；未发布内容不可公开。

### P4 投票

- [x] 生成 `votes`、`vote_options`、`vote_ballots` 基础代码。
- [x] 使用项目数据模型：`votes.id` 为主键，`votes.post_id` 唯一关联 `posts.id`。
- [x] 实现投票创建，`options` 使用 `{text,imageFileId?}` 项目扩展结构，并兼容 `durationHours`、`petId`、`petSpecies`。
- [x] 投票选项按 PRD 支持可选 `imageFileId` 和响应 `imageUrl`。
- [x] 实现参与投票、唯一约束和 `total_votes` 事务更新；`reasonCount` 从理由记录聚合。
- [x] 实现理由分页和详情 `reasons` 摘要。
- [x] 实现投票截止任务和推荐流排除。
- [x] 生成管理端投票查询和选项主子表页面。

验收：理由必填时 `reasonCount` 与已落库投票记录一致；重复投票被拒绝；总票数计数不漂移。

### P5 消息、审核与定时任务

- [x] 生成 `messages`、`audit_tasks` 基础代码。
- [x] 实现消息列表、全部已读和三类筛选。
- [x] 实现点赞、投票、审核、到期等消息生成。
- [x] 实现人工审核状态机和后台审核入口；外部微信机审适配仍待接入。
- [x] 实现举报提交、重复举报幂等和后台处理流程。
- [x] 实现投票截止、健康提醒、生日大事记任务；审核超时告警仍待接入。
- [x] 实现媒体清理任务重试。
- [ ] 接入微信订阅消息，失败不回滚站内消息。

验收：消息字段与 Mock 一致；任务可重入；审核和通知可追溯。

### P6 形象系统

- [x] 完成 `pet_avatar_configs` 基础代码（手写实现，未走生成器）。
- [x] 提供版本化 manifest。
- [x] 实现配置校验和保存，接口 config 使用 camelCase。
- [x] 实现异步静态图合成、`taskId/renderStatus`、状态查询和失败重试。
- [x] 实现管理端形象配置查询。

验收：Mock 的配置字段可保存回读；非法配置被拒绝；合成结果可追溯。

### P7 联调与切换

- [x] 逐模块关闭前端 `MOCK_METHODS`，后端 API 字段保持不变。
- [x] 执行接口契约测试和核心权限测试。
- [x] 执行并发投票、宠物上限和重复举报幂等测试。
- [ ] 执行审核、下架、封禁和消息通知回归。
- [ ] 执行物理删除、级联清理和本地文件删除重试。
- [ ] 完成发布前置检查和数据备份。

验收：前端页面无需修改普通字段名即可切换真实接口；剩余差异仅限已登记的安全或兼容适配。

## 6. 每张表的生成检查清单

- [x] 表名和字段名全部 snake_case。
- [x] 表注释、字段注释完整。
- [x] 枚举状态配置为字典和选择控件。
- [x] 必填字段正确。
- [x] 非查询内部字段关闭查询、列表或编辑暴露。
- [x] 图片/文件字段配置显示控件。
- [x] 状态和类型字段配置 `select` 及字典。
- [x] 主键类型与前端输出字符串策略一致。
- [x] 共享主键使用 `IdType.INPUT`，联合主键表不套用生成器的单主键插入方法。
- [x] Entity 不包含 `isLiked`、`hasVoted`、`reminder` 等派生字段。
- [x] 管理端 Controller 未用于 `/api/v1`。
- [x] Mapper XML 查询字段和索引匹配执行计划。
- [x] 菜单权限标识统一使用 `pets:*:*`。

## 7. 风险控制

- 生成器默认把多数字段设为列表、查询和插入字段，导入后必须逐列审查。
- 生成器自定义路径覆盖默认关闭，继续使用 ZIP；不要在共享工作区开启覆盖。
- 生成器默认 Controller 是管理端契约，不能直接暴露成小程序接口。
- `genValue` 存在 SQL 拼接风险，不作为种子数据工具。
- 共享表结构变更必须同步执行 `synchDb`，并重新检查手写 Mapper。
- Mock 的页码字段和数组返回不进入正式接口；项目统一使用游标分页。
- Mock 只提供字段，不放宽权限；健康、审核和微信身份仍必须限制访问。
- 一期媒体只启用本地存储；`media.oss.*` 和微信内容安全/订阅消息配置项保留占位。
- 删除业务数据使用物理删除；文件清理失败由 `media_cleanup_tasks` 重试。
