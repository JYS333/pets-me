# Pets Me 后端（RuoYi 基线）Agent 指南

## 0. 根目录共享文档

- 所有任务的共同规则先遵循根目录 [Pets Me 项目协作与共享文档规则](../AGENTS.md)。
- 产品范围和业务规则只读取根目录 [PRD.md](../PRD.md)，不得读取或引用 `backend/`、`frontend/` 下的副本。
- 小程序跨端接口目标和差异基准只读取根目录 [BACKEND_API_CONTRACT_DRAFT.md](../BACKEND_API_CONTRACT_DRAFT.md)。
- 前后端共用文档必须维护在 `pets-me/` 根目录。`backend/docs/` 和 `frontend/docs/` 中的同名文件是非权威跳转占位，不得修改其正文或据其实现。
- 共享文档的 `契约状态`、`实现状态` 和 `生效状态` 以根目录 `AGENTS.md` 为准。只有 `frozen + active` 的共享契约可作为强制跨端实现依据。
- 草案与旧社区契约、认证 OpenAPI 或现有代码冲突时，以根目录共享契约定义的目标为差异基准；契约尚未冻结时先报告冲突，不得把旧契约视为已冻结的新目标。

## 1. 项目定位与技术架构约束

- 当前仓库是可运行的 RuoYi 3.8.9 管理平台基线，不是已经完成的宠物社区后端。
- 技术栈与版本：JDK 21、Spring Boot 3.4.7、RuoYi 3.8.9、MyBatis Plus 3.5.12、PageHelper 1.4.7、Forest 1.8.0、MySQL、Redis、Quartz；管理前端为 Vue 2.6 + Element UI。
- 目标架构：微信小程序 → `ruoyi-front` 独立 API → MySQL、Redis、本地媒体目录、定时任务；后续媒体可切换 OSS/CDN。管理后台 `ruoyi-admin` 独立进程，共用基础设施和业务库，但认证、接口前缀、响应契约和安全边界相互独立。
- 分层与依赖规则：`ruoyi-admin` 是 Web 入口；`ruoyi-framework` 承载安全、AOP 和运行时配置；`ruoyi-system` 承载系统管理业务；`ruoyi-quartz`、`ruoyi-generator` 为独立能力模块；所有业务模块可依赖 `ruoyi-common`，禁止反向依赖。
- `ruoyi-front` 是独立启动的小程序 Spring Boot API 服务，默认端口 `8081`，拥有自己的 Controller、Service、Mapper、SecurityFilterChain、token 和 Redis 会话；不要与管理端 `ruoyi-admin` 合并启动。
- `ruoyi-front` 使用 Spring Boot 默认 Hikari 数据源和 `StringRedisTemplate`；不加载管理端 `DruidConfig`、`RedisConfig` 或 `SecurityConfig`。
- `ruoyi-api` 是可复用的外部接口适配库，使用 Forest 封装微信 `jscode2session`、`stable_token` 和 `getuserphonenumber`；不是独立服务，也不能依赖 `ruoyi-front`。
- 依赖方向为 `ruoyi-front → ruoyi-api`。`ruoyi-front` 不依赖 `ruoyi-framework`，避免带入管理端认证、`LoginUser`、`sys_user` 权限链和全局异常结构。
- 宠物社区实施时新增共享领域库 `ruoyi-pets`；`ruoyi-front` 和 `ruoyi-admin` 均可依赖，但领域层通过显式用户 ID 隔离两套认证域。
- 详见 [架构约束](docs/code-registry/architecture.md)。

## 2. 代码事实与功能模块

- 当前管理端业务域为认证授权、系统管理、运行监控、文件与验证码、定时任务、代码生成；小程序登录、token 鉴权、手机号授权和宠物社区核心接口已在 `ruoyi-front` 实现。`ruoyi-pets` 承载用户资料、宠物、Feed、投票、消息、审核和形象领域。
- 前端已在 `frontend/src/mock/` 建立认证、媒体、社区、投票、宠物、消息和形象编辑器共 26 个 Mock 方法；2026-11-12 已全部关闭并通过 service 层切换真实接口。Mock 继续保留为离线演示和契约测试资产。
- PRD 明确要求的字段优先于 Mock 字段缺口：帖子详情多图、投票选项配图、举报、宠物可见性、`canEdit` 和形象异步状态必须进入接口与数据模型。
- 跨端接口的唯一边界目标来自根目录 [BACKEND_API_CONTRACT_DRAFT.md](../BACKEND_API_CONTRACT_DRAFT.md)。[社区需求基线](docs/2026/pets-me-community/2026-11-12-pets-me-community-requirements.md)、[系统设计](docs/2026/pets-me-community/2026-11-12-pets-me-community-design.md)、[当前实现契约](docs/2026/pets-me-community/2026-11-12-pets-me-community-api-contract.md)、[字段映射规范](docs/2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md) 和 [执行计划](docs/2026/pets-me-community/2026-11-12-pets-me-community-plan.md) 仅作为后端实现和数据模型依据；与根目录契约冲突时按共享文档状态规则处理。
- 管理端认证使用 `LoginUser`、JWT 会话标识和 Redis `LoginUser` 缓存，接口权限使用 `@PreAuthorize`，数据权限使用 `@DataScope`。
- 小程序首个需求为微信 code 登录、独立 token 鉴权和手机号授权。计划文档位于 `docs/2026/wechat-mini-program-auth/`，包含实施计划、认证设计、代码接口规划和 OpenAPI。
- 模块接口清单、Service 归属、核心流程和借鉴指引详见 [业务模块地图](docs/code-registry/modules.md)。

## 3. 微信小程序认证目标

### 3.1 本期范围

- 仅实现登录和手机号授权，不采集昵称、头像、性别、地区等微信资料。
- 登录流程：`wx.login` 的一次性 code → 微信 `jscode2session` → `openid` 和可选 `unionid` → 小程序用户查找/创建 → 签发 token。
- 手机号流程：小程序手机号授权 code → 微信稳定 Access Token → `getuserphonenumber` → 加密保存 → 返回脱敏手机号。
- 除登录和明确公开的浏览 GET 外，`/api/v1/**` 接口必须携带 `Authorization: Bearer <token>`。
- 认证契约为「Token + 用户信息 + 注册」三段式：`POST /auth/token` 只签发 Token，`GET /users/me` 返回全量资料，
  `POST /auth/register` 采集手机号（必填）、昵称（必填）、性别与城市（选填）；旧 `/auth/wechat/login`、
  `/auth/session`、`/auth/wechat/phone/manual` 在迁移期保留兼容。
- 当前实现中的登录响应只返回认证字段；根目录接口草案要求登录和会话响应返回 `{ token, user }`。该差异必须按共享契约状态处理，不得在契约评审前静默认定任一方为最终方案。

### 3.2 身份与安全边界

- 小程序用户使用独立业务表，例如 `pm_user`，不得写入或复用 `sys_user`。
- 小程序 token 与管理端 token 必须使用不同签发逻辑、Redis key 前缀和 `audience`，双端 token 不可互换。
- 主识别键为 `(app_id, openid)`。`openid` 只在同一小程序 AppID 内唯一；`unionid` 可能缺失，只保存为可选辅助标识，不能作为首期唯一主键。
- 不保存或返回 `session_key`；登录 code、手机号 code、AppSecret、微信 Access Token、原始 token 和手机号明文不得写入日志。
- 小程序 token 使用 JWT 会话标识 + Redis 登录态：JWT 仅保存 `jti`、`sub`、`aud`、`iss` 和 AppID，不保存 openid/unionid；Redis key 使用 `ruoyi:front:login_tokens:{jti}`，7 天 TTL，临期自动滑动刷新。
- 登录态除 JWT 与 Redis 外必须回库复核账号状态：`FrontTokenService` 调 `FrontUserSecurityMapper.selectSecurityState`
  校验 `pm_user.status` 与「登录时间之后是否有封禁/解封操作」，命中即删 Redis key 并返回未登录。
  管理端封禁/解封因此即时生效，禁用账号重新登录返回 403/`1003`。
- 小程序 token 密钥、issuer 和 audience 与管理端完全独立，管理端 token 不可用于 `ruoyi-front`，反向亦然。
- `/api/v1/**` 当前实现使用独立安全链和 `{code,msg,data}` 响应，成功码为 `0`；根目录接口草案要求字符串 `code`、`message` 和可选 `requestId`。这是待收敛差异，最终以冻结后的根目录共享契约为准。管理端继续使用 `AjaxResult`，小程序契约变更不得改变管理端响应。
- 详细方案见 [认证设计](docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md)，接口见 [OpenAPI](docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-openapi.json)。

## 4. 目标业务数据模型

以下宠物业务表已实现，具体字段约束仍以 DDL 和社区设计文档为准。

### 4.1 小程序认证一期最小表

| 表 | 关键字段与约束 |
|---|---|
| `pm_user` | 已实现：`id`, `app_id`, `openid`, `unionid(可空)`, `status`, `created_at`, `updated_at`, `last_login_at`；唯一键 `(app_id, openid)` |
| `pm_user_phone` | 已实现：`id`, `user_id(唯一)`, `country_code`, `phone_ciphertext`, `phone_hash(唯一)`, `authorized_at`, `created_at`, `updated_at` |
| `pm_phone_whitelist` | 已实现：白名单手机号（手工认证），`phone_ciphertext` + `phone_hash(唯一)` + `phone_masked` + `remark` + `enabled` + `expires_at`，由管理端维护 |
| `pm_phone_auth_logs` | 已实现：手机号认证/注册审计，成功与失败尝试都落库（`channel=register/wechat/manual`），只存脱敏值与 HMAC 索引 |
| `pm_user_status_logs` | 已实现：小程序用户封禁/解封审计（`before_status`/`after_status`/`reason`/`operator_id`/`operator_name` 快照），CHECK 约束限定 `active|disabled` 且前后状态必须不同；由管理端「用户管理」页面写入，`FrontTokenService` 用它判定旧登录态是否失效 |

### 4.2 后续宠物业务表

宠物社区的完整字段、索引、状态机和约束只维护在 [数据库结构设计（v3.0）](docs/2026/pets-me-community/2026-11-17-pets-me-schema-v3-design.md)。当前目标业务域包括：

- 用户资料与统计：`pm_user_profile`，公开用户号用于用户搜索；`city`（注册选填）与 `registered_at`（完成手机号注册时间）标记注册状态
- 关注关系：`pm_user_follow`（粉丝数/关注数计数在 `pm_user_profile`，同一事务维护）
- 分类树：`pm_pet_category`
- 省市区字典：`pm_region`（省 34 / 市 366 / 县 3439，GB/T 2260 编码，唯一键 `(level, code)`；建表与种子 `sql/pets-me-region.sql`），`posts` 的 `province_id`/`province_name` 是发布地省份快照
- 宠物与成长记录：`pets`、`pet_photos`、`pet_photo_walls`、`pet_care_records`（类型见 `PetCareTypes`，8 类）、`pet_timeline_events`、`pet_timeline_photos`；
  `pets.neutered_visible`（默认 0）与 `pets.wall_public`（默认 1）控制访客可见性，照片墙多图模板含 `1-a` 单张 1:1
- 共同养护：`pets.admin_user_id`、`pet_care_members`、`pet_care_member_logs`
- 宠物人气与榜单：`pet_likes`、`pet_weekly_stats`、`pet_ranking_periods`、`pet_ranking_snapshots`
- 内容与互动：`media_files`、`posts`、`post_images`、`post_pets`（帖子关联宠物，最多 3 只，`(post_id, pet_id)` 联合主键 + `sort_order`）、`post_likes`、`feed_dismissals`
- 投票：`votes`、`vote_options`、`vote_images`、`vote_ballots`
- 消息、审核与举报：`messages`、`audit_tasks`、`reports`
- 页面图片配置：`pm_page_assets`（按 `asset_key` 配置一张或多张图片，供分享图、Banner 使用；图片走 `media_files`，删除按引用回收）
- 媒体清理：`media_cleanup_tasks`
- 性格测试（一期，2026-11-16 由二期移入）：`mbti_questions`、`mbti_types`、`pet_mbti_results`，建表脚本 `sql/pets-me-community-mbti.sql`，内容种子 `sql/pets-me-community-mbti-data.sql`（题库 72 题 + 16 型文案），必须与社区 DDL 一起执行；宠物列表的最新结果由 `pets.mbti_type_code` / `pets.mbti_bit_key` / `pets.mbti_tested_at` 投影，三列同生同灭。

全部宠物业务 Java 已按 v3.0 落地（2026-11-17）：实体、Mapper、Service 与小程序/管理端接口均使用 v3 列，`PetMilestone`、`PetTimelineItem` 已删除；领域服务包括 `ProfileService`、`FollowService`、`PetCategoryService`、`PetService`、`PetAccess`、`PetCoCareService`、`PetTimelineService`、`CommunityService`、`VoteService`、`RankingService`、`MessageService`、`AuditService`、`ModerationService`、`MediaStorageService`、`AvatarService`、`PetsTaskService`、`MbtiService`、`PageAssetService`、`ShareConfigService`。

上述一期表由 `sql/pets-me-community.sql`（schema v3.0）和 `sql/pets-me-community-mbti.sql` 创建；分类树与 MBTI 内容分别由 `sql/pets-me-community-pet-categories.sql`（`docs/2026/宠物分类.md`）和 `sql/pets-me-community-mbti-data.sql`（`docs/2026/宠物MBTI-题库与计分规则.md`、`docs/2026/宠物MBTI-16型结果.md`）灌入，三份内容文档是唯一事实源，前端 `constants/mbti.js` 与 Mock 分类树/题库必须与其逐字一致。项目按全新库设计，不保留历史库迁移脚本；旧 `species/breed`、`pet_milestones`、`pet_timeline_items` 不得继续出现在新增代码中。Java 侧已完成 v3 同步，宠物主流程不再引用 `species/breed`、`pet_milestones`、`pet_timeline_items`。

数据库字段统一使用 snake_case，小程序接口 JSON 统一使用 camelCase。Mock 中存在且需要持久化的事实字段优先落表；`isLiked`、`hasVoted`、`selectedOptionId`、`reminder` 等用户态或聚合字段通过联表和计算返回，不建立全局同名列。完整映射见 [字段映射规范](docs/2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md)。

所有业务表必须包含 `created_by` 和 `updated_by`，值为操作用户 ID；系统自动任务无法归属具体用户时允许为空。时间线事件的 `created_by` 是原作者，后续编辑只更新 `updated_by`，不得覆盖原作者。
- 时间线事件响应同时返回 `photos`（展示 URL）与 `photoFiles`（`fileId`/`url`/`width`/`height`，同序同数量）；前端编辑必须用 `photoFiles[].fileId` 回填，否则 PATCH 会被当成「删除全部照片」。
- Long 主键比较一律用 `Objects.equals`：`createdBy == userId` 这类引用比较在 id > 127 时恒为 false（已踩过）。

## 5. API 规范与核心业务流程

### 5.1 API 规范

- 以下内容是当前实现基线，不是优先于根目录共享契约的最终规范。接口路径、响应信封、分页、错误码和鉴权发生冲突时，先按根目录共享契约状态判断，并记录实现差异。

- 小程序接口前缀为 `/api/v1`，REST 风格；统一响应 `{code,msg,data}`，`code=0` 成功；业务错误码分段规划为 1xxx 通用、2xxx 社区、3xxx 投票、4xxx 个宠。
- 鉴权：除登录和明确声明的浏览接口外全部需要小程序 token；Header 使用 `Authorization: Bearer <token>`。
- 分页：按根目录接口契约统一页码分页 `page + pageSize`，默认 10、上限 50；返回 `list`、`page`、`pageSize`、`total`、`hasMore`。游标 `cursor + limit` 是待删除的历史实现，不再是目标规范。
- 浏览放行接口仅限 feed 列表/详情/宠物主页公开信息，不得返回隐私字段。
- HTTP 状态表达传输和认证语义，业务码表达具体原因；不要统一返回 HTTP 200 掩盖 401、403 或 429。
- Mock 只提供接口业务字段名和层级；列表形态、状态值、分页、路径、鉴权、数据归属和隐私边界按项目规范执行。

### 5.2 feed 流

- 输入：`contentType`、`category`、`sort(recommended|latest|hot)`、`query`、`page`、`pageSize`。
- recommend：时间衰减 + 用户宠物标签匹配（物种/品种），权重可配置；过滤用户已投 vote、已 dismiss 和已截止 vote。
- hot：`like_count` + 投票参与度加权 / 时间衰减。
- 返回项包含 `cardType`、`coverUrl`、`imageWidth` 和 `imageHeight`，供前端布局占位。
- 帖子可关联最多 3 只宠物：创建时按 `petIds`（`petId` 为单宠兼容）写 `post_pets`，`posts.pet_id` 保留首个宠物以兼容既有联表；出参为 `petIds` + `linkedPets`（与 `petIds` 同序）。按分类筛选时命中主分类或任一关联宠物的分类。

### 5.3 投票

- 投票与发放同一事务：校验未截止、未投过（唯一约束兜底），插入选票并原子递增选项票数和总票数；理由为非必填（≤200 字），NULL 与空串等价，`reasonCount` 只统计非空理由。
- 定时任务每分钟扫描 `votes.deadline_at`，关闭到期投票并通知发起人。
- 投票提交同时递增 `vote_options.vote_count` 和 `votes.total_votes`；`reasonCount` 由 `vote_ballots` 聚合。
- 理由列表按 `vote_id` 分页，返回投票者展示信息、选项、理由和时间。
- 「我参与的投票」`GET /community/votes/participated`：按本人 `vote_ballots.created_at` 倒序分页，只含已发布投票，与「我的投票」（发起人视角）区分开。

### 5.4 形象合成管线

- 前端提交配置 → 校验基底、颜色和花纹归属 → 入队 → worker 按版本化 manifest 叠图 → 写入本地媒体目录 → 回写 `pet_avatar_configs`。
- 静态图导出 PNG；动画模板逐帧执行同一管线。失败重试 3 次，仍失败则返回可提示错误。
- manifest 一期存 `ruoyi-pets/src/main/resources/pets/avatar-manifest.json` 并版本化，启动时加载、缺失时退回内置最小值；
  静态图 + 动画帧（帧数与时长来自 `manifest.animation`）写入本地媒体目录，`frame_urls` 记录帧地址。

### 5.5 审核流

- 发布同步机审：文本走 `msgSecCheck`（`ContentSecurityPort`），图片走 `mediaCheckAsync` 异步提交并把
  `trace_id` 写入 `audit_tasks.provider_trace_id`；未开启 `wechat.content-security.enabled` 时由
  `NoopContentSecurity` 放行（本地与测试环境默认关闭）。
- 机审 risky 直接落 `rejected` 并发站内消息，review 转人工队列；机审不可用时按 review 处理，避免漏审。
- 机审通过置 `published`；不通过置 `rejected` 并通知原因。审核状态枚举与契约一致：`draft|pending|published|rejected`，管理端「下架」也落 `rejected` 并在 `audit_tasks.reject_reason` 记录原因。
- 写入 `audit_tasks` 供后台抽查；人工驳回必须填写原因，站内系统消息通知作者。
- 举报进入同一审核队列，不能绕过机器或人工审核直接发布。

### 5.6 省市区与 IP 归属地

- 字典接口匿名可读：`GET /api/v1/regions/tree`（三级结构，`provinceId/provinceCode/provinceDesc` + `citys[].countys[]`）、
  `GET /api/v1/regions/locate?ip=`（不传 `ip` 用真实客户端 IP）。管理端维护接口 `/pet-admin/region`（`pets:region:*`）。
- IP 库是打进 jar 的本地 `ip2region_v4.xdb`（`ruoyi-pets/src/main/resources/ip/`），不调用在线 IP 服务；
  更新步骤见 `tools/ip/README.md`，区域种子生成脚本见 `tools/region/build_region_sql.py`。
- 内容发布地省份：帖子与投票在创建时用 `ContentRegionResolver.currentProvince()` 解析，经 `RegionSupport` 写
  `province_id`/`province_name`；解析不到（境外/内网/未收录/IPv6）写 NULL，禁止写「未知」等占位值。
  原始 IP、城市与 ISP 不落库。评论/回复在一期不做，后续新增内容表沿用同两列与同一入口。
- 客户端 IP 取值优先级：`X-Real-IP`（nginx 覆盖写入，不可伪造）→ `X-Forwarded-For` 最左段 → `getRemoteAddr()`，
  见 `ClientIpResolver`；改动这条链路必须同步 `ClientIpResolverTest`。

### 5.7 消息

- 互动、服务、系统三类消息统一入 `messages`，`payload` 保存类型化 JSON；`dedupe_key` 保证重复事件只落一条。
- 服务事件同时尝试发送微信订阅消息（`SubscribeMessagePort`，模板键 `care-reminder`/`vote-closed`/`audit-result`）；
  未开启 `wechat.subscribe.enabled` 时使用 `NoopSubscribeMessage`，发送失败不影响站内消息。

## 6. 定时任务清单

| 任务 | 频率 | 动作 |
|---|---|---|
| 投票截止扫描 | 每分钟 | 关闭到期投票、通知发起人 |
| 疫苗/驱虫到期扫描 | 每天 | 到期前 7 天发服务消息，必须幂等 |
| 媒体文件清理重试 | 每 5 分钟 | 重试物理删除后未清理成功的本地文件 |
| 统计聚合 | 每小时 | 生成后台看板数据，可后置实现 |

新增 Quartz 任务必须放在 `com.ruoyi.quartz.task` 白名单包，业务幂等不能只依赖禁止并发，仍需唯一约束或分布式锁。

## 7. 代码风格与日志规范

- 默认遵循团队标准规范；本项目现有命名、接口返回、权限注解、数据权限和日志写法详见 [项目特有规范](docs/code-registry/code-style.md)。
- 管理端页面按业务域组织在 `ruoyi-ui/src/views/pets/`（内容、审核举报、分类、MBTI、榜单、媒体清理、手机号白名单、用户管理、站内信、页面配置、分享配置、省市区、数据总览），
  api 模块在 `ruoyi-ui/src/api/pets/index.js`；通用资源式 `/pet-admin/{resource}` 作为兜底与只读查询入口。
- 管理端「看数据」有两条口径，新增业务表时必须至少落到第二条：
  1. 聚合视图 `PetContentAdminController` `/pet-admin/content`：帖子（图片、作者、关联宠物、投票选项、IP 属地）、
     宠物详情（相册/照片墙/健康记录/时间线/共养成员）、媒体文件；数据由 `AdminContentService` 批量补齐，不做逐行查询。
  2. 通用资源页「数据总览」（`views/pets/community/index.vue` + `/pet-admin/{resource}`）：覆盖全部 30+ 张业务表，
     支持查看/编辑/删除，以及 CSV、JSON 导出；新增表只要登记到 `PetCommunityAdminController` 的 resources 清单就能在这个页面看到。
- 导出：`AdminExportService` + `@Excel` 模型（`domain/excel/AdminContentExcel`）覆盖帖子/宠物/投票/媒体/审核任务/举报/省市区/
  手机号白名单/注册用户；统一 `POST /pet-admin/content/{resource}/export`，前端用 `this.download(...)`。
  手机号只导脱敏值，任何隐私字段（疫苗细节、手机号明文）不进 Excel。
- 新增普通业务表时先创建 DDL，再使用 `ruoyi-generator` 导入表结构并生成 Domain、VO、Query/Insert/Edit DTO、Mapper、Mapper XML、Service/Impl、管理端 Controller、菜单 SQL 和管理页面。生成代码必须按 [执行计划](docs/2026/pets-me-community/2026-11-12-pets-me-community-plan.md) 归入 `ruoyi-pets`、`ruoyi-admin` 或 `ruoyi-ui`。
- 不手写生成器已覆盖的单表 CRUD。手写内容限定为小程序 `/api/v1` 聚合接口、复杂查询、状态机、事务、幂等、权限、审核、消息和外部调用。
- 生成前必须配置字段查询、必填、控件和字典属性；DDL 变化后执行 `synchDb`。默认通过 ZIP 下载后归位，不开启自定义路径覆盖，不使用存在 SQL 拼接风险的 `genValue` 写种子数据。
- 协作时默认不自动调用任何 skill；仅当用户明确引用 skill 时使用。对需求或指令中的事实、前提和风险保持专业怀疑，发现冲突时先给出证据和建议。
- 业务代码禁止 `System.out`；日志不得输出完整 token、JWT Header/Payload、登录 code、手机号、AppSecret 或微信 Access Token。
- Controller 负责参数、权限、日志和响应；业务规则放 Service；持久化访问使用 Mapper，禁止在 Controller 写 SQL。

## 8. 代码资产登记册

开发前先查登记册，禁止重复造轮子；新建公共能力、接口或基础查询后必须回写登记：

- [公共工具类](docs/code-registry/utils.md)
- [基础数据获取](docs/code-registry/base-services.md)
- [业务模块地图](docs/code-registry/modules.md)
- [登记变更与待整理](docs/code-registry/changelog.md)

## 9. 需求文档管理

- 根目录 `PRD.md` 和 `BACKEND_API_CONTRACT_DRAFT.md` 是前后端共享正文。子项目中不得维护同名完整副本；历史副本必须标记为 `superseded` 并链接回根目录唯一正文。
- 后端专属需求设计、计划等统一存放 `./docs/{yyyy}/{需求名称}/`，按年份、按需求描述建目录。
- 文件命名：`yyyy-MM-dd-描述-plan.md`、`yyyy-MM-dd-描述-prd.md`、`yyyy-MM-dd-描述-design.md` 等。
- 接口文档统一生成 OpenAPI 3.0 JSON：`yyyy-MM-dd-描述-openapi.json`，与需求文档放在同一目录；字段说明、取值来源和枚举值写入 schema 的 `description`。如同步 Apifox，凭据不得写入仓库。
- 当前实现 OpenAPI 必须明确标记 `x-contract-status`、`x-implementation-status`、`x-effective-status` 和 `x-supersedes`；不得只写“正式”或“尚未实现”等容易失真的自由文本。
- 小程序 OpenAPI 由 springdoc 运行期生成（`OpenApiConfig` 提供元信息与 Bearer 方案），快照由
  `ApiDocsSnapshotTest` 写入 `docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json`；
  新增接口必须带 `@Tag` 与 `@Operation(summary/description)`，匿名接口标 `@SecurityRequirements`，否则快照测试会失败。
- 开发前先确认需求目录是否存在，已存在时沿用；计划文档需在文内维护步骤执行状态。
- 微信小程序认证需求目录：[微信小程序登录与手机号授权](docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-plan.md)。
- 省市区与 IP 归属地需求目录：[省市区与 IP 归属地](docs/2026/pets-me-region/2026-11-19-pets-me-region-design.md)。
- 宠物社区需求目录：[需求基线](docs/2026/pets-me-community/2026-11-12-pets-me-community-requirements.md)、[系统设计](docs/2026/pets-me-community/2026-11-12-pets-me-community-design.md)、[接口与 Mock 对照](docs/2026/pets-me-community/2026-11-12-pets-me-community-api-contract.md)、[字段映射](docs/2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md)、[执行计划](docs/2026/pets-me-community/2026-11-12-pets-me-community-plan.md)。
- 内容审核结果与修改重提：[后端 API 实现说明](docs/2026/pets-me-content-review/2026-11-20-pets-me-content-review-api.md)。
- 个宠档案隐私、照片墙与喜爱统计：[后端 API 实现说明](docs/2026/pets-me-pet-profile/2026-11-20-pets-me-pet-profile-api.md)。

## 10. 文档自我完善机制

- 查-写-修闭环：开发前查册、交付前回写登记册、发现失真当场修正。
- 共享文档只更新根目录正文；子项目只更新引用链接和本端实现状态。
- 任务完成、踩坑、设计决策、故障复盘后登记到 [经验总结](docs/code-registry/lessons.md)。
- AI 生成代码若重复既有能力，先登记到 `changelog.md`，确认归属后再归位。
- 本指南及登记册由 `code-asset-registry` skill 维护。

## 11. 改动红线区

- 认证鉴权、用户/角色/菜单权限、数据权限、数据库与 Redis 连接配置、上传下载安全规则属于红线区；改动前需在需求目录说明影响面并评审。
- Quartz 调度器、代码生成器的 DDL/任意 SQL 能力、全局异常处理和公共响应结构属于高影响区域；变更必须补验证方案。
- 小程序接入会调整 Spring Security 安全链和新增认证域，属于红线改动；必须隔离 `/api/v1/**`，验证管理端与小程序 token 不可互换。
- AppSecret、手机号 AES/HMAC 密钥、token pepper、数据库和 Redis 凭据只能来自环境变量或配置中心，禁止写入仓库。管理端历史明文配置已迁出，仍需在实际环境轮换曾暴露的凭据。

## 12. 安全、合规与性能

- 限流已实现：`FrontRateLimiter` 用 Redis 固定窗口计数，覆盖 `login`、`post-create`、`vote-create`、`media-upload`，
  窗口与阈值由 `front.rate-limit.*` 配置，超限返回 `1004`；Redis 异常时放行并告警。
- 删除宠物/帖子/投票后调用 `MediaStorageService#releaseIfUnreferenced`，按引用计数决定是否回收媒体文件。
- 一期媒体保存在服务器本地目录，业务库保存 `fileId`、`object_key` 和访问地址；保留 OSS/CDN 配置结构，后续再切换对象存储。
- 微信内容安全、订阅消息模板、本地媒体目录和未来 OSS 凭据必须保留配置项，具体值只允许来自环境变量或配置中心。
- 疫苗、档案细节等隐私字段只在主人上下文返回；公开接口必须使用字段白名单。
- 每日数据库备份；一期本地媒体目录纳入备份，后续接 OSS 时开启版本控制；生产日志禁止记录敏感请求体。
- 删除业务数据使用物理删除；删除事务提交后清理关联本地图片，失败任务进入 `media_cleanup_tasks` 重试。
- 小程序前端服务配置见 `ruoyi-front/src/main/resources/application.yml`，环境变量模板见 `ruoyi-front/.env.example`；敏感值不得提交。
- 小程序建表脚本为 `sql/pets-me-front-auth.sql`，执行前必须确认目标库。
- 区域字典：`pm_region` 整表读进内存索引（`RegionService`），写操作后失效；`posts.province_id` 建索引供后续同城筛选。
- 高频索引：`posts(review_status, published_at DESC, id DESC)`、`posts(review_status, like_count DESC, published_at DESC)`、`posts(user_id, created_at DESC)`、`votes(status, deadline_at)`、`vote_ballots(vote_id)`、`vote_ballots(vote_id, user_id 唯一)`、`pet_timeline_events(pet_id, occurred_at DESC, created_at DESC, id DESC)`、`messages(user_id, created_at DESC, id DESC)`、`messages(user_id, message_type, is_read)`；完整清单见 [数据库结构设计（v3.0）](docs/2026/pets-me-community/2026-11-17-pets-me-schema-v3-design.md)。
- 计数列（`posts.like_count`、`pets.like_count`、`votes.total_votes`、`vote_options.vote_count`、`pm_user_profile.post_count/like_count/created_vote_count/pet_count/follower_count/following_count`）落库并配合缓存；`reasonCount` 从 `vote_ballots` 聚合（只统计非空理由），读查询必须走 `vote_id` 索引子查询，禁止全表 `GROUP BY`。Feed 一期实时计算，达到容量阈值前不做预生成。
