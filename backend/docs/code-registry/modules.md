# 业务模块地图

> 当前实现包含 RuoYi 3.8.9 管理平台、微信小程序认证和宠物社区核心业务。登记册以源码事实为准。

## 认证与授权模块

- Controller：
  - `SysLoginController`：`POST /login`、`GET /getInfo`、`GET /getRouters`
  - `SysRegisterController`：`POST /register`
  - `SysProfileController`：`GET|PUT /system/user/profile`、`PUT /system/user/profile/updatePwd`、`POST /system/user/profile/avatar`
  - `CaptchaController`：`GET /captchaImage`
  - `SysIndexController`：`/`
- Service：`SysLoginService`、`SysRegisterService`、`SysPermissionService`、`TokenService`、`UserDetailsServiceImpl`、`ISysUserService`、`ISysMenuService`。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `JwtAuthenticationTokenFilter` | 认证过滤器 | 每个 HTTP 请求 | 从 JWT 和 Redis 恢复登录用户 | 活跃 |
  | `SysPermissionService` | 权限聚合组件 | 登录、`getInfo` | 汇总角色和菜单权限 | 活跃 |
  | `DataScopeAspect` | 数据权限切面 | `@DataScope` | 向查询参数拼接数据范围条件 | 活跃 |
  | `AsyncFactory` | 异步任务工厂 | 登录/操作日志 | 异步记录登录与操作日志 | 活跃 |

- 核心业务流程：
  - `SysLoginService#login`：登录前置校验 → AuthenticationManager → `UserDetailsServiceImpl` 查用户 → BCrypt 校验 → 异步记录登录 → 创建 JWT 标识 → 完整 `LoginUser` 写 Redis。当前验证码校验调用被注释，存在安全缺口，见 `changelog.md`。
  - `JwtAuthenticationTokenFilter#doFilterInternal`：解析 JWT → 按 token UUID 查 Redis 登录用户 → 距过期不足 20 分钟时续期 → 注入 SecurityContext。
  - `SysLoginController#getInfo`：查询角色权限和菜单权限；权限与缓存不一致时刷新 Redis 登录用户。
  - `SysRegisterService#register`：配置开关校验 → 可选验证码 → 用户名/密码长度与唯一性校验 → BCrypt 加密 → 插入用户。
- 关键依赖：Spring Security、JWT、Redis、`ISysUserService`、`ISysRoleService`、`ISysMenuService`、`ISysConfigService`。
- 借鉴指引：新增登录方式时复用 `TokenService`、`SecurityUtils`、`SysPasswordService`；不要另建并行 token 体系。新增受保护接口优先使用权限字符而不是仅判断“已登录”。

## 系统管理模块

- Controller 与接口清单：
  - `SysUserController` `/system/user`：`GET /list`、`POST /export`、`POST /importData`、`POST /importTemplate`、`GET /`、`GET /{userId}`、`POST /`、`PUT /`、`DELETE /{userIds}`、`PUT /resetPwd`、`PUT /changeStatus`、`GET|PUT /authRole...`、`GET /deptTree`。
  - `SysRoleController` `/system/role`：列表/导出/详情/新增/修改/删除、`PUT /dataScope`、`PUT /changeStatus`、`GET /optionselect`、`GET /authUser/{allocatedList|unallocatedList}`、`PUT /authUser/{cancel|cancelAll|selectAll}`、`GET /deptTree/{roleId}`。
  - `SysMenuController` `/system/menu`：列表、详情、`GET /treeselect`、`GET /roleMenuTreeselect/{roleId}`、新增、修改、删除。
  - `SysDeptController` `/system/dept`：列表、`GET /list/exclude/{deptId}`、详情、新增、修改、删除。
  - `SysPostController` `/system/post`：列表、导出、详情、新增、修改、删除、`GET /optionselect`。
  - `SysDictTypeController` `/system/dict/type`：列表、导出、详情、新增、修改、删除、`DELETE /refreshCache`、`GET /optionselect`。
  - `SysDictDataController` `/system/dict/data`：列表、导出、详情、`GET /type/{dictType}`、新增、修改、删除。
  - `SysConfigController` `/system/config`：列表、导出、详情、`GET /configKey/{configKey}`、新增、修改、删除、`DELETE /refreshCache`。
  - `SysNoticeController` `/system/notice`：列表、详情、新增、修改、删除。
- Service：`ISysUserService`/`SysUserServiceImpl`、`ISysRoleService`/`SysRoleServiceImpl`、`ISysMenuService`/`SysMenuServiceImpl`、`ISysDeptService`/`SysDeptServiceImpl`、`ISysPostService`/`SysPostServiceImpl`、`ISysDictTypeService`/`SysDictTypeServiceImpl`、`ISysDictDataService`/`SysDictDataServiceImpl`、`ISysConfigService`/`SysConfigServiceImpl`、`ISysNoticeService`/`SysNoticeServiceImpl`。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `DataScopeAspect` | 数据权限切面 | Service 上 `@DataScope` | 根据角色范围生成 Mapper 查询条件 | 活跃 |
  | `DictUtils` | 缓存组件 | 字典 Service、导入导出 | 读写 Redis 字典缓存 | 活跃 |
  | `SysConfigServiceImpl#init` | 启动初始化 | `@PostConstruct` | 加载系统参数到 Redis | 活跃 |
  | `SysDictTypeServiceImpl#init` | 启动初始化 | `@PostConstruct` | 加载正常状态字典到 Redis | 活跃 |

- 核心业务流程：
  - `SysUserServiceImpl#insertUser`：插入用户 → 批量写岗位关联 → 批量写角色关联，整体事务。
  - `SysUserServiceImpl#updateUser`：删旧角色/岗位关联 → 写新关联 → 更新用户，整体事务。
  - `SysRoleServiceImpl#authDataScope`：更新角色数据范围 → 删除旧角色部门关联 → 写入新部门范围。
  - `SysDeptServiceImpl#updateDept`：更新当前部门 ancestors → 批量修正子部门 ancestors → 启用部门时同步启用上级部门。
  - `SysDictTypeServiceImpl`、`SysConfigServiceImpl`：启动预热 Redis；新增、修改、删除和重置时同步缓存。
- 关键依赖：系统 Mapper/XML、PageHelper、Redis、Spring AOP、`SecurityUtils`。
- 借鉴指引：新增系统实体优先复用 RuoYi 的 `I*Service`、`Sys*Controller`、`@PreAuthorize`、`@Log`、`@DataScope` 模式；用户查询优先查 `base-services.md`，不要直接查 `sys_user`。

## 运行监控模块

- Controller：
  - `SysUserOnlineController` `/monitor/online`：`GET /list`、`DELETE /{tokenId}`
  - `SysOperlogController` `/monitor/operlog`：`GET /list`、`POST /export`、`DELETE /{operIds}`、`DELETE /clean`
  - `SysLogininforController` `/monitor/logininfor`：`GET /list`、`POST /export`、`DELETE /{infoIds}`、`DELETE /clean`、`GET /unlock/{userName}`
  - `ServerController` `/monitor/server`：`GET /`
  - `CacheController` `/monitor/cache`：`GET /`、`GET /getNames`、`GET /getKeys/{cacheName}`、`GET /getValue/{cacheName}/{cacheKey}`、删除指定 cache、`DELETE /clearCacheAll`
- Service：`ISysUserOnlineService`、`ISysOperLogService`、`ISysLogininforService`；服务器指标由 `ServerController` 直接采集，缓存监控直接使用 `RedisCache`。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `LogAspect` | 操作日志切面 | Controller 上 `@Log` | 采集请求、用户、耗时和异常 | 活跃 |
  | `AsyncFactory` | 异步任务工厂 | `LogAspect`、登录流程 | 异步落登录/操作日志 | 活跃 |
  | `SysUserOnlineServiceImpl` | 登录态转换组件 | 在线用户 Controller | 将 Redis 登录用户转为在线视图 | 活跃 |

- 核心业务流程：
  - 在线用户：扫描 `login_tokens:*` → 逐项读取 `LoginUser` → 按 IP/用户名转换 → 分页返回；强退直接删除对应 Redis key。
  - 操作日志：`@Log` 切面采集上下文 → `AsyncFactory.recordOper` → 延迟提交到 scheduled executor → 写操作日志表。
  - 缓存监控：按 cacheName 和 cacheKey 枚举 Redis 键值，支持按 key 或全部清理。
- 关键依赖：Redis、OSHI、系统日志 Service、线程池。
- 借鉴指引：新增审计能力优先扩展 `@Log`/`LogAspect`；新增登录态查询复用 `TokenService` 和 `RedisCache`。在线用户列表当前存在参数绑定错误，修复前不要照搬。

## 文件、验证码与重复提交模块

- Controller：
  - `CommonController` `/common`：`GET /download`、`POST /upload`、`POST /uploads`、`GET /download/resource`
  - `CaptchaController`：`GET /captchaImage`
- Service：`ServerConfig` 生成访问 URL，`ISysConfigService` 控制验证码开关，`RedisCache` 保存验证码；文件处理主要为工具类。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `FileUploadUtils` | 上传组件 | `CommonController`、头像上传 | 文件大小/扩展名校验、重命名和落盘 | 活跃 |
  | `FileUtils` | 下载组件 | `CommonController` | 下载白名单、路径校验、响应头与文件输出 | 活跃 |
  | `SameUrlDataInterceptor` | 防重提交拦截器 | `@RepeatSubmit` | 基于 Redis 比较 URL、body 和时间窗口 | 活跃，当前业务未使用 |

- 核心业务流程：
  - 上传：获取 profile 路径 → 校验文件名长度、大小和扩展名 → 日期目录 + 序列号重命名 → 写文件 → 返回 `/profile/...` 路径与完整 URL。
  - 下载：校验 `..` 和扩展名 → 拼接 profile 目录 → 设置附件响应头 → 写响应流，可选删除临时文件。
  - 验证码：读取开关 → 生成 UUID 和图片/算术题 → 答案写 Redis 2 分钟 → 返回 Base64 图片和 UUID。
  - 防重提交：生成 URL + token 的 Redis key → 比较请求体和时间窗口 → 拦截重复请求。
- 关键依赖：本地文件系统、Redis、Kaptcha、Servlet API。
- 借鉴指引：新增上传先复用 `FileUploadUtils` 并显式传允许扩展名；新增下载必须使用 `FileUtils.checkAllowDownload`。若迁移到 OSS，应保留现有校验层并替换存储实现。

## 定时任务模块

- Controller：
  - `SysJobController` `/monitor/job`：`GET /list`、`POST /export`、`GET /{jobId}`、`POST /`、`PUT /`、`PUT /changeStatus`、`PUT /run`、`DELETE /{jobIds}`
  - `SysJobLogController` `/monitor/jobLog`：`GET /list`、`POST /export`、`GET /{jobLogId}`、`DELETE /{jobLogIds}`、`DELETE /clean`
- Service：`ISysJobService`/`SysJobServiceImpl`、`ISysJobLogService`/`SysJobLogServiceImpl`。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `AbstractQuartzJob` | 定时任务基类 | Quartz | 执行前后日志与异常处理 | 活跃 |
  | `QuartzJobExecution` | 定时任务执行器 | Quartz | 允许并发执行任务方法 | 活跃 |
  | `QuartzDisallowConcurrentExecution` | 定时任务执行器 | Quartz | 禁止并发执行任务方法 | 活跃 |
  | `JobInvokeUtil` | 反射调用组件 | Quartz 执行器 | 按白名单解析 Bean 和方法并调用 | 活跃 |
  | `RyTask` | 示例任务 | `ryTask` Bean | 演示无参/有参/多参任务 | 活跃，仅示例 |

- 核心业务流程：
  - 启动初始化：`scheduler.clear()` → 查询全部 `sys_job` → 按 cron 和并发策略重建 Quartz Job/Trigger。
  - 新增/更新：先写 `sys_job`，再创建或重建 scheduler 任务；修改失败可能留下数据库与调度器不一致，当前未看到补偿逻辑。
  - 立即执行：读取最新任务配置 → 检查 JobKey → `triggerJob` 并传入任务属性。
  - 执行：`AbstractQuartzJob` 记录开始时间 → 选择允许/禁止并发执行器 → `JobInvokeUtil` 反射调用目标方法 → 记录任务日志。
- 关键依赖：Quartz、C3P0、`sys_job`/`sys_job_log`、Spring Bean。
- 借鉴指引：新增可调度任务放在 `com.ruoyi.quartz.task`，通过任务配置选择是否禁止并发；业务幂等不能只依赖 `@DisallowConcurrentExecution`，仍需数据库唯一约束或 Redis 锁。

## 代码生成模块

- Controller：`GenController` `/tool/gen`
  - `GET /list`、`GET /{tableId}`、`GET /db/list`、`GET /column/{tableId}`、`GET /preview/{tableId}`
  - `POST /importTable`、`POST /createTable`、`POST /genValue`
  - `PUT /`、`DELETE /{tableIds}`
  - `GET /download/{tableName}`、`GET /genCode/{tableName}`、`GET /synchDb/{tableName}`、`GET /batchGenCode`
- Service：`IGenTableService`/`GenTableServiceImpl`、`IGenTableColumnService`/`GenTableColumnServiceImpl`。
- 业务逻辑载体：

  | 类名 | 类型 | 触发源 | 职责 | 状态 |
  |---|---|---|---|---|
  | `GenUtils` | 元数据转换组件 | 导入/同步表结构 | 表名、列类型、控件类型初始化 | 活跃 |
  | `VelocityUtils` | 模板上下文组件 | 预览/生成代码 | 模板选择、上下文和输出路径计算 | 活跃 |
  | `VelocityInitializer` | 模板引擎初始化 | 首次生成 | 配置 Velocity | 活跃 |

- 核心业务流程：
  - 导入表：读取数据库表元数据 → `GenUtils.initTable` → 保存 `gen_table` → 初始化并保存 `gen_table_column`。
  - 预览：装配主子表和主键上下文 → 选择模板 → Velocity 渲染并返回模板内容。
  - 下载：多模板渲染 → 写入 ZIP → 返回字节数组；自定义路径模式直接覆盖目标目录文件。
  - 同步：比较 `gen_table_column` 和数据库列 → 新增、更新、删除差异，更新时保留字典/查询/必填等配置。
- 关键依赖：数据库元数据、Velocity、`gen_table`/`gen_table_column`、本地文件系统。
- 借鉴指引：新增模板从 `VelocityUtils.getTemplateList` 和 `getFileName` 接入；不要在没有安全评审的情况下复用 `genValue` 的 SQL 拼接实现，详见 `changelog.md`。

## Swagger 演示接口

- Controller：`TestController` `/test/user`：`GET /list`、`GET /{userId}`、`POST /save`、`PUT /update`、`DELETE /{userId}`
- Service：无。
- 业务逻辑载体：Controller 内的静态 `LinkedHashMap`，仅用于 Swagger 演示。
- 核心业务流程：直接在内存 Map 中增删改查用户。
- 关键依赖：无数据库。
- 借鉴指引：不可用于真实业务，不要复用其中的内存数据结构和明文密码示例。

## 微信小程序认证

- Controller：`ruoyi-front` 已实现 `POST /api/v1/auth/wechat/login`、`GET /api/v1/auth/session`、
  `POST /api/v1/auth/wechat/phone`（小程序暂停使用）、`POST /api/v1/auth/wechat/phone/manual`（当前唯一手机号入口）。
- Service：`WechatAuthServiceImpl`、`PhoneAuthAuditService`、`FrontTokenService`、`PhoneCryptoService`、
  `ManualPhoneWhitelist`；外部调用 `ForestWechatMiniProgramApi`。
- 业务逻辑载体：`ruoyi-front` 是独立 Spring Boot 服务，默认端口 `8081`；`ruoyi-api` 是 Forest 外部接口库。
- 核心业务流程：
  - 登录：`wx.login` code → Forest 调用微信 `jscode2session` → `openid` 和可选 `unionid` → 按 `(app_id, openid)` 查建 `pm_user` → 签发 JWT 会话标识 → Redis 保存 `FrontLoginUser`。
  - 手机号（微信快速认证）：有效小程序 token → 微信 `stable_token` → `getuserphonenumber` → 手机号加密和 HMAC 索引写入 `pm_user_phone` → 返回脱敏手机号。
  - 手机号（白名单手工认证，当前唯一入口）：有效小程序 token → 校验格式/白名单/账号状态/手机号唯一性 →
    写 `pm_user_phone` → 刷新 `phoneBound` → 记 `pm_phone_auth_logs` 审计。
    白名单来自 `front.phone.manual-auth.whitelist`（环境变量），为空即全拒；限流动作 `phone-manual` 默认 5 次/60 秒。
- 关键依赖：Spring Security 双安全链、Redis、微信开放平台、MySQL、手机号加密密钥。
- 借鉴指引：
  - 不使用管理端 `TokenService`、`LoginUser`、`RedisConfig` 或 `SecurityConfig`；前端服务使用 Spring Boot 自动装配的 `StringRedisTemplate` 和独立请求过滤器。
  - Controller 不得直接调用微信 HTTP；微信调用统一进入 `ruoyi-api` 模块。
  - 管理端 token 与小程序 token 必须双向拒绝，不能仅通过“是否已认证”判断。
- 注册链路：`POST /auth/token` → `GET /users/me` → `POST /auth/register`；注册写入 `pm_user_phone` 与
  `pm_user_profile`（昵称/性别/城市/`registered_at`），审计记 `channel=register`。
- 账号状态端口：`ruoyi-pets` 的 `UserAccountPort`，由 `ruoyi-front` 的 `FrontUserAccountAdapter` 实现，
  为 `UserProfile` 提供 `phoneBound/phoneMasked/accountStatus`（解密后脱敏）。
- 管理端：`PhoneWhitelistAdminController` `/pet-admin/phone-whitelist`（`pets:phoneWhitelist:list|add|edit|remove`）
  维护 `pm_phone_whitelist`；页面 `ruoyi-ui/src/views/pets/phone-whitelist/index.vue`（菜单 21026，宠物社区 → 手机号白名单）。
- 管理端：`RegisteredUserAdminController` `/pet-admin/users` 查询 + 封禁/解封（`pets:user:list` 查询、`pets:user:edit` 写）：
  列表与详情由 `RegisteredUserService` 聚合 `pm_user`+`pm_user_profile`+`pm_user_phone` 并脱敏手机号；`POST /{userId}/status`
  在同一事务写账号状态与 `pm_user_status_logs` 审计（原因必填 1-200 字，`FOR UPDATE` 行锁串行同一用户，状态未变化拒绝写假日志）；
  `GET /{userId}/status-logs` 查审计历史；`GET /{userId}/content` 看该用户的帖子/投票或宠物
  （`AdminContentService.postsOfUser`/`petsOfOwner`）。页面 `ruoyi-ui/src/views/pets/registered-users/index.vue`（菜单 21030，按钮 21035）。
- 封禁即时生效：`FrontTokenService#getLoginUser` 除校验 JWT 与 Redis 登录态外，还经 `FrontUserSecurityMapper.selectSecurityState`
  回库复核 `pm_user.status` 并判断是否存在 `created_at >= 登录时间` 的状态操作；命中即返回 `null` 并删除 Redis key，
  所以管理端封禁/解封后旧 Token 在下一次请求即失效（小程序侧 401/`1002`），登录链路仍对禁用账号返回 403/`1003`。
- 共享领域服务：`ruoyi-pets` 的 `PhoneWhitelistService`（判定 + CRUD）与 `PhoneCryptoService`／`PhoneCryptoProperties`
  （两端共用 `pets.phone.crypto` 密钥）；小程序侧只通过 `ManualPhoneWhitelist` 做「数据库白名单 ∪ 环境变量兜底」判定。
- 文档：[实施计划](../2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-plan.md)、[认证设计](../2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md)、[OpenAPI](../2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-openapi.json)。

## 宠物社区

- Controller：
  - `ruoyi-front`：`UserController`、`MediaController`、`CommunityController`、`VoteController`、`PetController`、`PetCategoryController`、`RegionController`、`RankingController`、`MbtiController`、`AvatarController`、`MessageController`、`PageAssetController`、`ShareConfigController`、`PolicyController`、`UserSettingController`，统一位于 `/api/v1`。
  - `ruoyi-admin`：`PetCommunityAdminController` `/pet-admin/{resource}`、`PetCommunityModerationController` `/pet-admin/moderation`、`RegionAdminController` `/pet-admin/region`、`PageAssetAdminController` `/pet-admin/page-assets`、`ShareConfigAdminController` `/pet-admin/share-configs`、`PolicyAdminController` `/pet-admin/policies`。
- Service：`ruoyi-pets` 提供 `ProfileService`、`FollowService`、`PetService`、`PetAccess`、`PetCoCareService`、`PetTimelineService`、`PetCategoryService`、`RankingService`、`MbtiService`、`MediaStorageService`、`CommunityService`、`VoteService`、`MessageService`、`AuditService`、`ModerationService`、`AvatarService`、`PetsTaskService`、`ViewAssembler`、`PageAssetService`、`ShareConfigService`、`PolicyService`、`UserSettingService`。
- 健康记录枚举：`PetCareTypes` 统一维护 8 个合法值与请求正则，`CareRecord.type` 和来源时间线 `careType` 共用。
- 个宠档案隐私（契约 v0.15）：`pets.neutered_visible`/`wall_public` 控制访客可见性，`PetService` 在装配
  `PetSummary`/`PetDetail` 时按 `PetAccess.Role` 过滤（访客未公开时 `neutered=null`、`photos=[]`、`wall=null`，
  封面 `avatarUrl` 始终返回）；照片墙多图模板包含 `1-a` 单张 1:1，只有一张照片时详情自动回退；喜爱统计由
  `RankingService.popularity` 返回 `weekEnd` 与非空 `updatedAt`（缺失时补零值周统计行）。
- 管理端站内信：`MessageAdminController` `/pet-admin/messages`（`pets:message:list` 查看、`pets:message:send` 发送），
  `MessageAdminService` 只允许人工补发 `type=system`、`targetType=none` 的系统通知（标题 1-64 字、正文 1-500 字、
  单次最多 500 人），查询走 `MessageAdminQueryMapper`（左连 `pm_user_profile` 取昵称与用户号）；
  页面 `ruoyi-ui/src/views/pets/messages/index.vue`（菜单 21036/21037）。互动、服务与审核结果消息仍只由业务事件写入。
- 页面配置（契约 v0.23 §5.40）：`pm_page_assets` + `PageAssetService`，一个 `asset_key` 下可配一张或多张图片；
  小程序 `GET /api/v1/page-assets`（匿名，单次最多 20 个 key，未配置返回空数组）由 `PageAssetController` 提供；
  管理端 `PageAssetAdminController` `/pet-admin/page-assets`（`pets:pageAsset:*`）含 `POST /upload`，
  复用 `MediaStorageService` 做类型/像素校验与重编码后 `publish`，地址与尺寸不接受客户端传值；
  页面 `ruoyi-ui/src/views/pets/page-assets/index.vue`（菜单 21038-21042）。
  每张图片带 `jump_type`/`jump_path`（`none|page|tab|webview|copy`）：`page`/`tab` 校验站内路径
  （`tab` 禁 query）、`webview` 只收 `http(s)://`、`copy` 要求非空文案，改成 `none` 强制清空路径。
  与「分享配置」是两件事：本表管图片位 + 跳转，`pm_share_config` 管分享卡片。
- 固定页面分享配置：`ShareConfigService` 读取 `pm_share_config`，匿名接口 `GET /api/v1/share-configs?key=`
  返回 `ShareConfigView`；当前种子为首页 `share-home`、我的页 `share-mine`。管理端
  `ShareConfigAdminController` `/pet-admin/share-configs`（`pets:shareConfig:*`）维护配置，
  页面 `ruoyi-ui/src/views/pets/share-configs/index.vue`（菜单 21043-21046）。动态内容页不读取本表。
  配置键由运营在文本框直填（无 key 字典），页面图片配置的上传弹窗同样直填 key。
- 协议规范（契约 v0.23 §5.41）：`pm_policy` + `PolicyService`，小程序 `GET /api/v1/policies`、
  `GET /api/v1/policies/{keyword}`（匿名，未找到或停用返回 404/`2008`）；管理端 `PolicyAdminController`
  `/pet-admin/policies`（`pets:policy:*`），关键字创建后不可修改，`privacy` 不可删除且不可停用；
  正文经 `support/HtmlSanitizer`（jsoup 白名单）入库与下发各过滤一次；
  页面 `ruoyi-ui/src/views/pets/policies/index.vue`（菜单 21047-21050）。
- 用户可扩展设置（契约 v0.23 §5.4.1）：`pm_user_setting`（主键 `user_id`）+ `UserSettingService`；
  `GET/PATCH /api/v1/users/me/settings` 由 `UserSettingController` 提供，`themeKey` 缺省不改、空串清空；
  登记 10 个主题键，仅 `theme-01/02/03/09` 可写，其余返回 400/`1005`（`INVALID_THEME_PRESET`）。
- 联调登录：`WechatAuthController#devLogin`（`POST /api/v1/auth/dev/login`）+ `FrontDevLoginProperties`
  （`front.dev-login.enabled/secret/app-id/allow-create`），与微信登录共用 `WechatAuthServiceImpl.issueToken`，
  跳过 `jscode2session`，`openid/unionid` 落 `pm_user`；管理端「用户管理」展示 `appId/openid/unionid` 便于对账。
  入口默认关闭，生产保持关闭，详见 `docs/2026/wechat-mini-program-auth/2026-11-23-pets-me-dev-login-api.md`。
- 用户内容统计：`pm_user_profile.post_count/like_count/created_vote_count/follower_count/following_count`
  是展示口径的唯一来源，`ProfileService.toStats` 再叠加实时聚合的 `countParticipatedVotes` 与
  `PetMapper.sumOwnedPetLikes`；不要再从 `posts` 现算帖子/获赞，Stale 计数用
  `sql/pets-me-user-content-stats-2026-11-23.sql` 回填。
- 持久化：schema v3.0 全量 34 张社区表均有实体与 Mapper；固定页面分享配置另增 `pm_share_config`，
  页面图片配置另增 `pm_page_assets`；聚合查询集中在 `CommunityQueryMapper.xml`，
  互动写入集中在 `CommunityMutationMapper`。DDL 位于 `sql/pets-me-community.sql` 与 `sql/pets-me-community-mbti.sql`，
  分类/MBTI 内容种子在 `sql/pets-me-community-pet-categories.sql`、`sql/pets-me-community-mbti-data.sql`。
- 核心流程：
  - Feed：公开 `online` 内容，推荐/最新/热门排序，游标分页，过滤本人已投、已叉掉和已截止投票。
  - 发帖：媒体归属回查 → `posts/post_images/post_pets/audit_tasks` 事务 → 文本机审/图片异步子任务 → 自动或人工结论统一回写 → 多图详情和宠物公开卡片；
    多宠关联最多 3 只（`petIds`），`posts.pet_id` 保留首个宠物兼容老联表，出参 `petIds`+`linkedPets` 由
    `ViewAssembler#linkedPetsByPost` 批量取，分类筛选同时匹配 `post_pets`。
  - 点赞：联合主键幂等写入，事务同步计数，重复请求返回数据库当前状态。
  - 投票：行锁 + 唯一约束 + 选项/总票事务递增；理由从 `vote_ballots` 聚合；
    「我参与的」按 `vote_ballots.created_at` 倒序分页（`CommunityService#participatedVotes`）。
  - 宠物：`PetService` 按 `admin_user_id` 管理档案与照片墙，`PetAccess` 统一判定 admin/member/visitor 与权限矩阵；主管理员最多 3 只，`sort_order` 唯一键兜底。
  - 共同养护：`PetCoCareService` 绑定/移除/退出，先锁宠物行再校验名额与槽位，写 `pet_care_member_logs`。
  - 时间线：`PetTimelineService` 事件 + 照片，双层可见性（`pets.timeline_public` × 节点 `visibility`），成员只能改自己创建的节点；
    响应同时返回 `photos`（URL）与 `photoFiles`（`fileId`/`url`/宽高），编辑据此回填照片。
  - 人气与榜单：`RankingService` 维护 `pet_likes`、`pet_weekly_stats` 与已发布快照读取。
  - 消息与任务：点赞、投票、审核、健康提醒和生日事件创建站内消息；审核消息使用
    `post_review/vote_review` 和任务级去重键；微信图片结果由明文回调入口回写；
    Quartz 入口为 `petsCommunityTask`。
  - 形象：版本化 manifest、配置校验、异步程序化 PNG 合成、状态查询和失败状态回写。
  - 宠物分类：`PetCategoryService#listTree` 读取 `pm_pet_category`，停用项一起下发由端上过滤；内容由 `sql/pets-me-community-pet-categories.sql` 维护，代码不硬编码品种。
  - 性格测试：`MbtiService#listQuestions` 按物种下发 `mbti_questions` 当前版本题库；`saveResult` 校验归属、分类（仅 cat/dog）、四维得分、位键与决胜题一致性，写 `pet_mbti_results` 快照并同事务回写 `pets.mbti_type_code/mbti_bit_key/mbti_tested_at`；类型词与类型名以 `mbti_types` 为准。
- 内容安全/订阅消息：领域层定义 `ContentSecurityPort`、`SubscribeMessagePort`，`ruoyi-front` 用
  `WechatContentSecurityAdapter`、`WechatSubscribeMessageAdapter` 对接 `ruoyi-api` 的 msgSecCheck/media_check_async/
  subscribe/send；未开启开关时使用领域层 Noop 实现。
- 限流：`ruoyi-front` 的 `FrontRateLimiter` 基于 Redis 固定窗口，覆盖登录、发帖、投票、上传。
- 省市区与 IP 归属地：`ruoyi-pets` 的 `RegionService`（`pm_region` 整表索引、三级树、CRUD 校验与名称归一化）、
  `IpRegionService`（本地 `ip2region_v4.xdb` 内存二分，`Version.IPv4`）、`RegionSupport`（内容表省份快照）；
  `ruoyi-front` 的 `RegionController` `/api/v1/regions/{tree,locate}`（匿名可读）、`ClientIpResolver`（真实客户端 IP）、
  `ContentRegionResolver`（发帖/投票落省份）；`ruoyi-admin` 的 `RegionAdminController` `/pet-admin/region`；
  管理页面 `ruoyi-ui/src/views/pets/region/index.vue`。数据由 `sql/pets-me-region.sql` 灌入（省 34 / 市 366 / 县 3439），
  IP 库替换步骤见 `tools/ip/README.md`。
- 管理端页面：`ruoyi-ui/src/views/pets/{content,moderation,category,mbti,ranking,media,community,region,phone-whitelist,registered-users,share-configs}`，
  api 模块 `ruoyi-ui/src/api/pets/index.js`；菜单见 `sql/pets-me-community-menus.sql`。
- 管理端查看与导出：`PetContentAdminController` `/pet-admin/content`（posts/pets/media 聚合 + 9 个 `*/export`），
  `AdminContentService`（帖子图片/作者/关联宠物/投票选项、宠物相册/照片墙/健康记录/时间线/共养成员、媒体，
  一律批量 `IN` 查询），`AdminExportService` + `domain/excel/AdminContentExcel`（@Excel 列定义，导出脱敏）。
  内容页新增「媒体」页签，帖子/投票页签直接显示缩略图并可点开大图；「数据总览」页面对全部业务表提供
  查看/编辑/删除 + CSV/JSON 导出。
- 文档：OpenAPI 快照由 `ApiDocsSnapshotTest` 从 `/v3/api-docs` 生成到
  `docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json`（57 条路径）。
- 部署：`docker/docker-compose.yml` + `docker/Dockerfile` + `docker/mysql-init.sh`（按序初始化 11 个脚本）。
- 文档：[OpenAPI](../2026/pets-me-community/2026-11-12-pets-me-community-openapi.json)、[执行计划](../2026/pets-me-community/2026-11-12-pets-me-community-plan.md)、[分类与 MBTI 内容落库差异评审](../2026/pets-me-community/2026-11-17-pets-me-category-mbti-content-review.md)。
