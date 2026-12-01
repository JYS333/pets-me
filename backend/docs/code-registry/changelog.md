# 登记变更与待整理

## 变更记录

| 日期 | 类型 | 内容 | 来源 |
|---|---|---|---|
| 2026-11-12 | 新增 | 首次扫描并创建 AGENTS.md 与七份代码登记册 | 首次建册 |
| 2026-11-12 | 核对 | 确认当前 Java 代码为 RuoYi 3.8.9 基线，宠物业务仍处于设计阶段 | `pom.xml`、目标设计、源码检索 |
| 2026-11-12 | 新增 | 将原后端技术指导合并到 `AGENTS.md`，删除独立 `BACKEND.md`，避免事实与目标分散 | `AGENTS.md`、需求文档迁移 |
| 2026-11-12 | 规划 | 新增微信小程序登录与手机号授权实施计划、认证设计、代码接口规划和 OpenAPI | `docs/2026/wechat-mini-program-auth/` |
| 2026-11-12 | 规划 | 创建 `ruoyi-front`、`ruoyi-api` Maven 契约模块、认证 Service/token/外部调用接口和最小模型，未实现业务逻辑 | 根 `pom.xml`、`ruoyi-front/`、`ruoyi-api/` |
| 2026-11-12 | 实现 | `ruoyi-front` 完成独立启动、微信登录、JWT+Redis token、手机号授权、MyBatis 持久化、独立安全链和基础测试；`ruoyi-api` 完成 Forest 微信适配 | `ruoyi-front/`、`ruoyi-api/`、`sql/pets-me-front-auth.sql` |
| 2026-11-12 | 构建 | 项目 Java 版本切换为 JDK 21，升级 Lombok、Maven Compiler 和 Surefire | 根 `pom.xml` |
| 2026-11-12 | 验证 | `ruoyi-front` 可执行 jar 独立启动；401/400 安全与校验响应通过烟测 | `ruoyi-front/target/ruoyi-front.jar` |
| 2026-11-12 | 规划 | 根据根 PRD 和前端 26 个 Mock 方法补充宠物社区后端需求基线、系统设计及接口/Mock 对照契约；仍未新增业务 Java 实现 | `docs/2026/pets-me-community/`、`frontend/src/mock/` |
| 2026-11-12 | 规范 | 确认 Mock 仅提供接口业务字段，响应包装、分页、路径、状态和错误码按项目规范；补充字段映射、代码生成器执行规则和分阶段计划 | `docs/2026/pets-me-community/`、`AGENTS.md`、`ruoyi-generator` |
| 2026-11-12 | 决策 | 按 PRD 恢复多图详情、选项配图、举报和宠物可见性；形象改异步状态；一期本地媒体；删除采用物理删除并清理图片 | `docs/2026/pets-me-community/` |
| 2026-11-12 | 实现 | 新增 `ruoyi-pets`、18 张社区表、小程序 `/api/v1` 聚合接口、管理端 `/pet-admin`、Quartz 任务和本地形象合成 | `ruoyi-pets/`、`ruoyi-front/`、`ruoyi-admin/`、`ruoyi-quartz/`、`sql/` |
| 2026-11-12 | 验证 | 6 个后端测试通过，覆盖完整社区流、并发宠物上限、并发投票、举报幂等、异步形象和原有认证安全测试 | Maven Surefire |
| 2026-11-12 | 接入 | 关闭前端全部 26 个 Mock 方法，补充响应解包、游标分页适配和本地 API 环境配置 | `frontend/src/service/`、`frontend/.env.development` |
| 2026-11-12 | 生成 | 18 张表导入代码生成器，完成字段/字典/控件配置与 preview，批量 ZIP 校验得到 18 Domain、18 Mapper XML、18 Vue 和 18 菜单 SQL | `backend/bin/configure-pets-generator.ps1` |
| 2026-11-12 | 安全 | 管理端数据库、Redis、token 和 Druid 控制台配置改为环境变量；管理端与小程序统一使用 `pets_me` | `ruoyi-admin/src/main/resources/`、`ruoyi-admin/.env.example` |
| 2026-11-17 | 实现 | 微信内容安全与订阅消息端口化（ContentSecurityPort/SubscribeMessagePort + front 适配器）、Redis 限流、媒体引用计数回收、Feed 分类加权、manifest 资源化与动画帧 | `ruoyi-api/`、`ruoyi-pets/`、`ruoyi-front/` |
| 2026-11-17 | 实现 | 管理端 7 个专用页面（内容/审核举报/分类/MBTI/榜单/媒体清理）与 api 模块、菜单 SQL、springdoc OpenAPI 快照测试、docker 部署脚本 | `ruoyi-ui/`、`sql/`、`docker/` |
| 2026-11-17 | 实现 | 后端 Java 全量同步 schema v3.0：34 张表实体/Mapper、17 个领域服务、10 个小程序 Controller 与管理端资源/审核接口重写，删除 `PetMilestone`/`PetTimelineItem` | `ruoyi-pets/`、`ruoyi-front/`、`ruoyi-admin/`、`ruoyi-quartz/` |
| 2026-11-17 | 验证 | `CommunityFlowIntegrationTest` 重写为 v3 端到端（认证、分类、宠物/照片墙、共同养护、时间线、健康记录、发帖/点赞/举报、投票、榜单、消息）并通过 | `ruoyi-front/src/test/` |
| 2026-11-17 | 实现 | 宠物分类与 MBTI 内容的 Java 侧落地：`PetCategoryService`、`MbtiService`、3 张新表实体与 Mapper、`/api/v1/pet-categories` 与 `/api/v1/mbti/questions`、`/api/v1/pets/{petId}/mbti-results` 接口 | `ruoyi-pets/`、`ruoyi-front/` |
| 2026-11-17 | 验证 | 新增 `MbtiServiceTest`，覆盖题库下发、归属与分类校验、位键一致性、决胜题校验和投影回写 | `ruoyi-pets/src/test/` |
| 2026-11-20 | 实现 | 合同待实现项落地：`POST /api/v1/auth/wechat/phone/manual` 白名单手机号手工认证。新增 `FrontManualPhoneAuthProperties`、`ManualPhoneWhitelist`、`ManualPhoneCommand`、`FrontAuthErrorCode`、`PhoneAuthChannel/PhoneAuthResult`、`PmPhoneAuthLog`+Mapper、`PhoneAuthAuditService`；`WechatAuthServiceImpl` 抽出统一 `bindPhone`（唯一性校验+幂等写入+审计），手工与微信快速认证共用 | `ruoyi-front/`、`sql/pets-me-front-auth.sql` |
| 2026-11-20 | 实现 | `pm_user_phone.phone_hash` 由普通索引改为唯一索引 `uk_pm_user_phone_hash`，新增审计表 `pm_phone_auth_logs`；限流新增动作 `phone-manual` | `sql/pets-me-front-auth.sql`、`config/FrontRateLimitProperties.java` |
| 2026-11-20 | 调整 | `PetsErrorCode.USER_NOT_FOUND` 业务码由 `1203` 改为 `1204`：`1203` 被根目录契约固定给 `MANUAL_PHONE_NOT_ALLOWED`，避免两个语义共用一个码 | `ruoyi-pets/domain/PetsErrorCode.java` |
| 2026-11-20 | 验证 | 新增 `ManualPhoneWhitelistTest`（5 例）与 `ManualPhoneAuthIntegrationTest`（9 例，覆盖无 token/格式错误/非白名单/成功绑定/重复提交/手机号被占用/账号禁用/数据库白名单启停/重复新增）并通过；OpenAPI 快照重新生成 | `ruoyi-front/src/test/`、`docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json` |
| 2026-11-20 | 实现 | 白名单改为管理端可维护：新增 `pm_phone_whitelist` 表、`ruoyi-pets` 的 `PhoneWhitelistService`、`PhoneWhitelistAdminController`（`/pet-admin/phone-whitelist`）、`ruoyi-ui` 页面与菜单（21026-21029）、`api/pets/index.js` 4 个方法 | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/` |
| 2026-11-20 | 重构 | 手机号加密下沉到共享库：`PhoneCryptoService`/`PhoneEncryptionResult`/`PhoneCryptoProperties` 从 `ruoyi-front` 移到 `ruoyi-pets`，配置前缀由 `front.phone.crypto` 改为 `pets.phone.crypto`；管理端通过 `RUOYI_PHONE_AES_KEY`/`RUOYI_PHONE_HMAC_KEY` 注入同一份密钥 | `ruoyi-pets/security`、`ruoyi-pets/config`、两端 `application.yml`、`docker-compose.yml` |
| 2026-11-20 | 部署 | ECS 上线：`/data/logs` 日志目录、`pm_phone_auth_logs`/`pm_phone_whitelist` 建表、`pm_user_phone.phone_hash` 唯一索引、菜单 21026-21029 入库、front/admin jar 与 ruoyi-ui 产物更新；端到端验证管理端新增号码即时生效、停用后 403/1203、删除后清空 | `docker/DEPLOYMENT.md` |
| 2026-11-20 | 实现 | 认证三段式迁移：新增 `POST /api/v1/auth/token`（匿名，返回 token/tokenType/expiresIn/expiresAt）与 `POST /api/v1/auth/register`（phone+nickname 必填、gender/city 选填），`GET /users/me` 升级为全量 `UserProfile`（city/phoneBound/phoneMasked/registrationStatus/accountStatus/createdAt/updatedAt）；新增 `UserAccountPort` + `FrontUserAccountAdapter`、`ProfileService#completeRegistration`、审计渠道 `register`、限流动作 `register` | `ruoyi-front/`、`ruoyi-pets/` |
| 2026-11-20 | 数据库 | `pm_user_profile` 增加 `city`（VARCHAR(32)）与 `registered_at`（DATETIME(3)）及索引 `idx_pm_user_profile_registered_at` | `sql/pets-me-community.sql` |
| 2026-11-20 | 实现 | 管理端「注册用户」只读页：`RegisteredUserQueryMapper`（`mapper/pets/RegisteredUserMapper.xml`）聚合 `pm_user`+`pm_user_profile`+`pm_user_phone`，`RegisteredUserService` 解密后脱敏；`RegisteredUserAdminController` `/pet-admin/users`（`pets:user:list`）、页面 `views/pets/registered-users`、菜单 21030 | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/` |
| 2026-11-20 | 验证 | 新增 `RegisterFlowIntegrationTest`（10 例）覆盖 Token 匿名契约、注册落库（昵称/性别/城市）、选填缺省、幂等、非白名单、参数校验、手机号被占用、管理端注册用户查询与筛选 | `ruoyi-front/src/test/` |
| 2026-11-19 | 数据库 | 新增 `pm_region`（省市区三级字典，GB/T 2260 编码，唯一键 `(level, code)`）并灌入种子：省 34 / 市 366 / 县 3439；`posts` 增加 `province_id`+`province_name`（幂等补列）与 `idx_posts_province` | `sql/pets-me-region.sql`、`sql/pets-me-community.sql` |
| 2026-11-19 | 实现 | IP → 省份：本地 `ip2region_v4.xdb`（xdb v3，`org.lionsoul:ip2region:3.3.8`）内存二分 + `pm_region` 名称归一化；新增 `RegionService`、`IpRegionService`、`RegionResponses`、`RegionRef`、`RegionSupport`；发帖与投票在 `CommunityService.create`/`VoteService.create` 写入省份快照 | `ruoyi-pets/`、`ruoyi-front/` |
| 2026-11-19 | 接口 | 小程序新增匿名接口 `GET /api/v1/regions/tree`（三级结构，含 id/code/名称）与 `GET /api/v1/regions/locate`（按 X-Real-IP/XFF 或显式 `ip` 解析省份），`PostView` 增加 `provinceId`/`provinceName` | `ruoyi-front/`、`docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json` |
| 2026-11-19 | 实现 | 管理端省市区维护：`RegionAdminController` `/pet-admin/region`（list/get/add/edit/remove，`pets:region:*`）、页面 `views/pets/region/index.vue`、菜单 21031–21034 | `ruoyi-admin/`、`ruoyi-ui/`、`sql/pets-me-community-menus.sql` |
| 2026-11-19 | 验证 | 新增 `RegionServiceTest`（5 例）、`IpRegionServiceTest`（4 例，真实 xdb 解析）、`ClientIpResolverTest`（6 例）、`RegionFlowIntegrationTest`（3 例，含 XFF 落库）；生产环境 `114.114.114.114 → 江苏省`、`8.8.8.8 → located=false` 实测通过 | `ruoyi-pets/src/test/`、`ruoyi-front/src/test/` |
| 2026-11-19 | 数据库 | 新增 `post_pets`（帖子关联宠物，最多 3 只，`(post_id, pet_id)` 联合主键 + `sort_order` + 分类快照），`posts.pet_id` 保留首个宠物兼容既有联表 | `sql/pets-me-community.sql` |
| 2026-11-19 | 接口 | 新增 `GET /api/v1/community/votes/participated`（我参与的投票，按本人选票时间倒序分页，只含已发布）；发帖接受 `petIds`/`petCategoryL1Ids`，`Post` 出参新增 `petIds`/`linkedPets`；时间线事件出参新增 `photoFiles` | `ruoyi-front/`、`ruoyi-pets/` |
| 2026-11-19 | 修复 | `PetTimelineService` 用 `Long` 引用比较判断 `createdBy` 与 `userId/viewerId`，id > 127 时恒为 false（导致成员自建节点 `canEdit=false`，既有 `CommunityFlowIntegrationTest` 因此长期失败）；改 `Objects.equals` 后全量测试通过 | `ruoyi-pets/src/main/java/com/ruoyi/pets/service/pet/PetTimelineService.java` |
| 2026-11-19 | 前端 | 关闭最后两个 Mock：`vote.participated-votes` 接真实接口；`pet.timeline-update` 用 `photoFiles[].fileId` 回填照片 | `frontend/src/service/vote.js`、`frontend/src/packages/pet/pages/timeline/timelineModel.js`、`frontend/src/mock/config.js` |
| 2026-11-19 | 管理端 | 内容页帖子列表新增「IP 属地」列（`provinceName`，由通用资源接口直接返回） | `ruoyi-ui/src/views/pets/content/index.vue` |
| 2026-11-19 | 验证 | 新增 `CommunityGapIntegrationTest`（5 例）：多宠发帖与分类命中、多宠参数校验、我参与的投票排序/分页/匿名 401、时间线 `photoFiles` 与编辑保留照片 | `ruoyi-front/src/test/` |
| 2026-11-20 | 实现 | 管理端内容聚合：`PetContentAdminController` `/pet-admin/content`（posts/pets/media 只读聚合 + 删除帖子），`AdminContentService` 批量补齐图片、作者、关联宠物、投票选项、IP 属地、宠物相册/照片墙/健康记录/时间线/共养成员 | `ruoyi-admin/`、`ruoyi-pets/` |
| 2026-11-20 | 实现 | 管理端导出：`AdminExportService` + `AdminContentExcel`（@Excel 列定义），9 个 `POST /pet-admin/content/*/export` 覆盖帖子/宠物/投票/媒体/审核任务/举报/省市区/手机号白名单/注册用户，手机号只导脱敏值 | `ruoyi-pets/`、`ruoyi-admin/` |
| 2026-11-20 | 前端 | 内容页重写为「帖子/宠物/投票/媒体」四页签：缩略图与可放大预览、帖子详情（图片+投票选项+关联宠物）、帖子编辑/下架/删除、宠物详情（相册/健康/时间线/共养）、筛选与 Excel 导出；审核、举报、注册用户、省市区、白名单页补导出按钮；「数据总览」页开放并加 CSV/JSON 导出与图片预览 | `ruoyi-ui/`、`sql/pets-me-community-menus.sql` |
| 2026-11-20 | 实现 | 管理端「注册用户」升级为「用户管理」：`RegisteredUserAdminController` 新增 `POST /pet-admin/users/{userId}/status`（封禁/解封，`pets:user:edit`，原因去空格后 1-200 字必填）、`GET /pet-admin/users/{userId}/status-logs`、`GET /pet-admin/users/{userId}/content`（`type=posts|pets`）；`RegisteredUserService.updateStatus` 用 `FOR UPDATE` 行锁串行同一用户，状态更新与审计写同一事务，状态未变化直接拒绝不写假日志；`AdminContentService.postsOfUser`/`petsOfOwner` 提供用户内容视图 | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/` |
| 2026-11-20 | 安全 | 小程序 Token 校验回库复核账号状态：新增 `FrontUserSecurityMapper.selectSecurityState`（读 `pm_user.status`，并判断是否存在 `created_at >= 登录时间` 的状态日志），`FrontTokenService#getLoginUser` 命中禁用或晚于登录时间的状态操作时直接返回 `null` 并删除 Redis 登录态；登录链路（`WechatAuthServiceImpl#issueToken`）原本已拒绝禁用账号（403/`1003`），两条路径合起来实现「封禁即时踢下线」 | `ruoyi-front/` |
| 2026-11-20 | 数据库 | 新增 `pm_user_status_logs`（小程序用户封禁/解封审计：`before_status`/`after_status`/`reason`/`operator_id`/`operator_name` 快照 + `created_by`/`updated_by`），CHECK 约束限定状态枚举且要求前后状态不同；建表脚本 `sql/pets-me-front-auth.sql`（幂等，可整文件重放），索引 `(user_id, created_at DESC, id DESC)` 与 `(operator_id, created_at DESC)` | `sql/pets-me-front-auth.sql` |
| 2026-11-20 | 菜单 | 菜单 21030 改名「用户管理」（备注改为查看/封禁解封/内容审计），新增按钮菜单 21035「用户封禁/解封」（`pets:user:edit`） | `sql/pets-me-community-menus.sql` |
| 2026-11-20 | 验证 | 新增 `RegisteredUserServiceTest`（4 例：状态+审计同一次调用、状态未变化拒绝且不落日志、原因空白前置拒绝、日志倒序与字段映射安全）与 `FrontTokenServiceTest`（禁用账号使既有 Token 失效并删除 Redis key）；生产端到端验证见 `docker/DEPLOYMENT.md` 三·八 | `ruoyi-pets/src/test/`、`ruoyi-front/src/test/` |
| 2026-11-20 | 部署 | ECS 上线用户管理：建 `pm_user_status_logs`、菜单 21030/21035 入库、两个 jar 与 ruoyi-ui 产物更新；生产实测封禁后旧 Token 立即 401/`1002`、审计日志与内容接口正常、解封后旧 Token 仍失效而新登录可用 | `docker/DEPLOYMENT.md` |
| 2026-11-20 | 实现 | 个宠档案隐私（契约 v0.15）：`pets` 新增 `neutered_visible`（默认 0）/`wall_public`（默认 1），`Pet` 与 `CreatePetCommand`/`PatchPetCommand` 增加 `isNeuteredVisible`/`wallPublic`；`PetService.toSummary`/`toDetail` 按 `PetAccess.Role` 做字段级过滤（访客未公开时 `neutered=null`、`photos=[]`、`wall=null`，封面始终可读），`ProfileService.toPetSummaryCard` 同步访客口径 | `ruoyi-pets/`、`sql/pets-me-community.sql` |
| 2026-11-20 | 实现 | 照片墙支持 `1-a` 单张 1:1：`WALL_MULTI_COUNTS` 增加 `1`，只有一张照片且未保存墙配置时详情自动回退 `1-a`；`mode=single` 仍只接受 4/9 | `PetService` |
| 2026-11-20 | 实现 | 喜爱统计补 `weekEnd` 与非空 `updatedAt`：`RankingService.ensureWeeklyStats` 在无统计行时补零值行（并发插入冲突回读），`PetPopularity` 增加两字段 | `RankingService`、`CommunityResponses.PetPopularity` |
| 2026-11-20 | 修复 | `PetsErrorCode.CONTENT_REVIEW_STATE_INVALID`（2007）未登记在冲突分支，重提非 rejected 内容实际返回 500；已并入 `FrontGlobalExceptionHandler` 的 409 分支，与契约一致 | `FrontGlobalExceptionHandler` |
| 2026-11-20 | 实现 | 管理端站内信：`MessageAdminController` `/pet-admin/messages`（`list`/`stats`/`send`，权限 `pets:message:list|send`）+ `MessageAdminService` + `MessageAdminQueryMapper`（`MessageAdminMapper.xml` 左连 `pm_user_profile` 取昵称）；人工发送只写 `type=system`/`targetType=none`，标题 1-64 字、正文 1-500 字、单次上限 500 人；页面 `views/pets/messages/index.vue`、菜单 21036/21037 | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/pets-me-community-menus.sql` |
| 2026-11-20 | 管理端 | 内容页宠物列表与详情新增「绝育（公开状态）」「照片墙公开」列；审核举报页审核队列新增「父任务」「回调追踪」列（图片机审子任务 `parent_audit_id`/`provider_trace_id`） | `views/pets/content/index.vue`、`views/pets/moderation/index.vue` |
| 2026-11-20 | 验证 | 新增 `PetPrivacyIntegrationTest`（5 例）与 `ContentResubmitIntegrationTest`（3 例），真实 MySQL/Redis 全通过；前端四个审核重提 Mock 关闭（`frontend/src/mock/config.js` 29 个方法全部为 false） | `ruoyi-front/src/test/` |
| 2026-11-20 | 文档 | 后端完成状态同步：根目录契约 v0.17.1（实现状态 `partial`→`implemented`，逐项标注「后端已实现并在生产验证」、视频上传按 PRD 不做、剩余三项属前端；删除帖子/取消投票/删除投票去掉「暂定」），开发方案 v2.8，根 `AGENTS.md`/`README.md` 状态摘要同步；`DEPLOYMENT.md` 新增媒体落盘位置与备份说明（宿主机 Docker 卷 `pets-me_media-data`） | `BACKEND_API_CONTRACT_DRAFT.md`、`BACKEND_API_CONTRACT_DEVELOPMENT.md`、`docker/DEPLOYMENT.md` |
| 2026-11-20 | 复核 | 复核健康记录 8 类枚举改造（他人提交）：`PetCareTypes` 作为唯一定义处、DDL/字典/请求校验一致，符合规范；修正 `PetsTaskService.label` 把非驱虫类型统一写成「疫苗」的缺陷，改为 `PetCareTypes.labelOf` 并补 `PetCareTypesTest` 展示名断言 | `ruoyi-pets/` |
| 2026-11-20 | 数据库 | 新增 `pm_page_assets`（页面图片配置：`asset_key`、`media_file_id`、地址/尺寸快照、`sort_order`、`enabled`、审计列；唯一键 `(asset_key, media_file_id)`，CHECK 约束 key 格式与 `media_file_id > 0`），建表在主脚本，存量库脚本 `sql/pets-me-page-assets-2026-11-20.sql`（可重复执行） | `sql/` |
| 2026-11-20 | 接口 | 小程序新增匿名接口 `GET /api/v1/page-assets?key=&keys=`（按 key 取一张或多张已启用图片，未配置返回空数组，单次最多 20 个 key，兼容中英文分隔符） | `ruoyi-front/` |
| 2026-11-20 | 实现 | 管理端页面图片配置：`PageAssetAdminController` `/pet-admin/page-assets`（list/keys/{id}/add/edit/remove + `POST /upload` 复用 `MediaStorageService` 上传并 publish），权限 `pets:pageAsset:list|add|edit|remove|upload`，菜单 21038-21042，页面 `views/pets/page-assets/index.vue`（按 key 筛选、缩略图预览、批量上传建配置、排序、启停、删除） | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/` |
| 2026-11-20 | 验证 | 新增 `PageAssetServiceTest`（6 例）与 `PageAssetIntegrationTest`（2 例，真实 MySQL），`PetCareTypesTest` 扩到 3 例；`mvn -pl ruoyi-pets,ruoyi-front -am test` 通过 | `ruoyi-pets/src/test/`、`ruoyi-front/src/test/` |
| 2026-11-20 | 数据库 | 存量库一次性升级脚本 `sql/pets-me-pet-profile-2026-11-20.sql`（`pets.neutered_visible`/`wall_public`）；内容审核修复脚本 `sql/pets-me-content-review-2026-11-20.sql`（`messages.target_type` CHECK 扩到 `post_review`/`vote_review`，`audit_tasks.parent_audit_id` + 索引） | `sql/` |
| 2026-11-20 | 实现 | 审核闭环：文本 `msgSecCheck` + 图片逐张 `mediaCheckAsync`、图片回调子任务 `parent_audit_id`、自动/人工审核统一回写状态与计数、审核消息 `post_review/vote_review` 和按任务轮次去重；补齐审核结果字段、帖子/投票原位重提、举报/下架原因和投票 ID 映射修复 | `ruoyi-pets/`、`ruoyi-front/`、`sql/` |
| 2026-11-20 | 验证 | `AuditServiceTest` 6 例覆盖文本自动通过/驳回、投票人工审核映射、图片通过/风险和迟到复核；微信适配与回调签名 4 例通过；`ruoyi-pets` 全量测试通过，小程序/管理端全量编译通过，OpenAPI 快照重新生成 | `ruoyi-pets/src/test/`、`docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json` |
| 2026-11-20 | 实现 | 健康记录扩展为 8 类并新增洗护 `grooming`：新增 `PetCareTypes` 统一白名单，扩展请求正则、Service 校验、健康记录与时间线 CHECK、`pets_care_type` 字典；新增存量库升级脚本和实现说明 | `ruoyi-pets/`、`sql/`、`docs/2026/pets-me-care-records/` |
| 2026-11-20 | 验证 | `PetCareTypesTest` 2 例通过；`ApiDocsSnapshotTest` 通过并刷新健康记录类型正则；`CommunityFlowIntegrationTest` 已编译，因本地无 MySQL/Redis 未执行；JDK 17 兼容编译通过，待 JDK 21 CI 复验 | `ruoyi-pets/src/test/`、`ruoyi-front/src/test/`、OpenAPI 快照 |
| 2026-11-20 | 实现 | 固定页面分享配置：新增 `pm_share_config`、`PmShareConfig`、`ShareConfigService`、匿名接口 `GET /api/v1/share-configs/{configKey}`（契约 v0.17）及管理端 `/pet-admin/share-configs` 与“分享配置”页面；首页 `community_home`、我的页 `mine_home` 由后台维护，动态内容页继续按页面字段生成 | `ruoyi-pets/`、`ruoyi-front/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/`、`docs/2026/pets-me-share-config/` |
| 2026-11-23 | 接口 | 分享配置收敛为单一匿名接口 `GET /api/v1/share-configs?key=`，key 改为 `share-home`、`share-mine`；配置键允许连字符，SQL 幂等迁移旧 key 并保留已有标题、图片和链接 | `frontend/`、`ruoyi-front/`、`ruoyi-pets/`、`ruoyi-ui/`、`sql/`、根目录契约 |
| 2026-11-23 | 接口 | 新增联调专用登录 `POST /api/v1/auth/dev/login`（跳过微信 code，按 `openid/unionid` 查建 `pm_user` 并签发 Token）：`FrontDevLoginProperties`（`front.dev-login.*`，默认关闭）+ `X-Dev-Login-Secret` 密钥闸门 + 独立限流动作 `dev-login`，错误码 `1206`；`openid/unionid` 落库与微信登录一致，已有 `unionid` 不覆盖 | `ruoyi-front/`、根目录契约、`docs/2026/wechat-mini-program-auth/` |
| 2026-11-23 | 实现 | 管理端「用户管理」视图补充小程序身份：`RegisteredUserView`/`RegisteredUserRow`/`RegisteredUserMapper.xml` 增加 `appId`/`openid`/`unionid`，页面列表与详情展示（不导出、不进小程序响应） | `ruoyi-pets/`、`ruoyi-ui/` |
| 2026-11-23 | 修复 | 用户统计口径收口：删除 `CommunityQueryMapper` 中与契约冲突的 `countPublishedPosts/countCreatedVotes/sumReceivedLikes` 现算查询（删除帖子不回退获赞，现算会与计数列漂移），`ProfileService.stats` 与 `toProfile` 统一走私有 `toStats(PmUserProfile)`，四项统计以 `pm_user_profile` 计数列为唯一来源 | `ruoyi-pets/` |
| 2026-11-23 | 修复 | 管理端「页面配置」上传弹窗的配置 key 由 `el-select`（含 `allow-create`）改为文本框直填，查询区下拉仅保留库里已配置的 key 作为筛选选项；`ShareConfigIntegrationTest` 3 例、`DevLoginIntegrationTest` 3 例、`DevLoginDisabledIntegrationTest` 1 例通过 | `ruoyi-ui/`、`ruoyi-front/src/test/` |
| 2026-11-20 | 验证 | 新增 `ShareConfigServiceTest` 5 例；Java 模块兼容编译通过，`ApiDocsSnapshotTest` 通过并快照分享配置接口；当前机器仅有 JDK 17，使用 `-Djava.version=17` 验证源码兼容，待 JDK 21 CI 按项目基线复验 | `ruoyi-pets/src/test/`、`docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json` |
| 2026-11-23 | 实现 | 页面配置新增点击跳转：`pm_page_assets` 加 `jump_type`/`jump_path`（取值 `none`/`page`/`tab`/`webview`/`copy`），`PageAssetService` 按类型校验路径（`tab` 禁 query、`webview` 只收 http(s)、`copy` 非空），管理端 `POST/PUT /pet-admin/page-assets` 与页面同步支持；契约明确页面配置（图片位 + 跳转）与分享配置（分享卡片）职责分离 | `ruoyi-pets/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/pets-me-page-assets-jump-2026-11-23.sql` |
| 2026-11-23 | 实现 | 协议规范 `pm_policy` + `PolicyService`/`PolicyAdminController`：匿名 `GET /api/v1/policies`、`/policies/{keyword}`，管理端 `/pet-admin/policies/*`（菜单 21047-21050），关键字不可改、`privacy` 不可删不可停用，正文经 jsoup 白名单入库与下发各过滤一次 | `ruoyi-pets/`、`ruoyi-front/`、`ruoyi-admin/`、`ruoyi-ui/`、`sql/pets-me-policy-2026-11-23.sql` |
| 2026-11-23 | 实现 | 用户可扩展设置 `pm_user_setting` + `UserSettingService`：`GET/PATCH /api/v1/users/me/settings`，登记 10 个主题键只放行 4 个，错误码 `INVALID_THEME_PRESET=1005` | `ruoyi-pets/`、`ruoyi-front/`、`sql/pets-me-user-setting-2026-11-23.sql` |
| 2026-11-23 | 新增 | 引入 jsoup 1.16.1（`ruoyi-pets`）作为协议正文富文本白名单过滤器，`support/HtmlSanitizer` 统一入口 | 根 `pom.xml`、`ruoyi-pets/pom.xml` |

## AI 生成代码待整理清单

| 日期 | 内容 | 当前位置 | 建议归属 | 状态 |
|---|---|---|---|---|
| 2026-11-12 | 数据库、Redis、Druid 控制台和 JWT 密钥存在明文配置 | `ruoyi-admin/src/main/resources/application.yml`、`application-druid.yml` | 已改环境变量；历史已暴露凭据仍需轮换 | 代码已处理 |
| 2026-11-12 | 创建/解析 Token 时输出完整 token，并打印 JWT Header/Payload | `TokenService#createToken`、`TokenService#parseToken` | 删除敏感日志，仅保留脱敏关联标识 | 待处理 |
| 2026-11-12 | 登录主流程中的验证码校验调用被注释，`/login` 实际不校验验证码 | `SysLoginService#login` | 恢复受配置控制的验证码校验并补测试 | 待处理 |
| 2026-11-12 | 在线用户列表两个参数都绑定为 `ipaddr`，用户名过滤不可用 | `SysUserOnlineController#list` | 第二个参数改为 `@RequestParam("userName")` | 待处理 |
| 2026-11-12 | `genValue` 将表名、列名和值直接拼入 SQL，存在注入与数据破坏风险 | `GenTableServiceImpl#genValue` | 参数化 SQL、字段白名单或移除该能力 | 待处理 |
| 2026-11-12 | Druid 控制台路径被全局放行，且配置中存在默认控制台账号 | `SecurityConfig#filterChain`、`application-druid.yml` | 生产禁用或限定内网/角色访问 | 待处理 |
| 2026-11-12 | 小程序 `/api/v1`、`code=0` 与管理端 RuoYi 返回契约并存 | 小程序规划、`AjaxResult`、`TableDataInfo` | 已通过独立响应适配器和安全链隔离 | 已实现 |
| 2026-11-12 | 小程序与管理端需要独立认证域，但同进程应避免两套 token 算法重复维护 | 认证设计、现有 `TokenService` | 先隔离认证策略，后续按需抽取通用 token 编解码原语 | 待人工确认 |
| 2026-11-12 | 调度任务数据库更新与 Quartz 更新缺少跨资源补偿 | `SysJobServiceImpl` | 明确失败回滚、对账任务或重建策略 | 待人工确认 |
| 2026-11-20 | 管理端业务异常丢失业务码：`RegisteredUserService` 抛 `PetsBusinessException`（`1001` 参数错误 / `1204` 用户不存在），但管理端走 RuoYi 全局异常处理，实际返回 HTTP 200 + `{"code":500,"msg":"…"}`，小程序侧的细分业务码在管理端不可见 | `ruoyi-admin` 全局异常处理、`RegisteredUserAdminController` | 为 `/pet-admin/**` 增加 `@RestControllerAdvice` 映射 `PetsBusinessException` → 对应 HTTP 状态 + `code`，或明确管理端只保证 `msg` 可展示（当前契约按后者描述） | 待人工确认 |
| 2026-11-30 | 实现 | 时间线错位时空分组（契约 v0.26）：`pet_timeline_events` 新增 `spacetime_group_id` （CHECK 限定 `origin=manual`）+ `idx_pet_timeline_spacetime`，`idx_pet_timeline_order` 改为 `(pet_id, occurred_at DESC, id DESC)`；`PetTimelineService` 新增 `spacetimeGroup` 整组读取、`resolveSpacetimeGroup` 原子建组/入组、`dissolveSpacetimeGroup` 不足 2 条自动解散、`groupVisibleCounts` 按查看者算可见数量；新增 `TimelineSpacetimeGroup` 响应、`PetsErrorCode.TIMELINE_SPACETIME_SOURCE_INVALID(4010)`/`TIMELINE_SPACETIME_GROUP_NOT_FOUND(4011)`、匿名白名单与 HTTP 状态映射 | `ruoyi-pets/service/pet/PetTimelineService.java`、`ruoyi-front/`、`sql/pets-me-timeline-spacetime-2026-11-30.sql` |
| 2026-12-01 | 修复 | `PUT /pets/{petId}/wall` 400：`PetService#syncPhotos` 整体替换照片时按 `media_file_id` 复用原 `pet_photos.id`（原实现整表删除再插入导致 ID 抖动，客户端两步写入的第二步必然失效），`PetService#pruneWall` 仅在被引用照片被删除时重置照片墙；新增 `PetWallIntegrationTest` | `ruoyi-pets/service/pet/PetService.java`、`ruoyi-front/src/test/` |

## 冲突与人工确认

- `StringUtils`、`DictUtils` 与 `ISysDictTypeService` 都提供字典转换/读取入口，但职责分别是转换工具、缓存工具和业务查询，暂不按重复能力处理。
- `PRD.md`、小程序认证需求和 `AGENTS.md` 中的目标业务设计尚未经过代码验证；登记册只把它们作为规划输入。
