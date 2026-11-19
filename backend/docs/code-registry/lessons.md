# 经验总结

| 日期 | 类型 | 标题 | 要点 | 关联 |
|---|---|---|---|---|
| 2026-11-12 | 最佳实践 | 先区分目标设计与代码事实 | 仓库说明文档可能描述尚未实现的业务；建册必须以 POM、注解、类和方法签名为准，并把规划单独标注 | `AGENTS.md`、`modules.md` |
| 2026-11-12 | 最佳实践 | 注册反模式而不是隐藏反模式 | 扫描发现敏感日志、明文配置、未启用校验等问题时，不登记为可复用模式，应进入 changelog 待处理，避免后续 AI 复制 | `changelog.md` |
| 2026-11-12 | 设计决策 | RuoYi 基线优先复用框架能力 | 登录态、权限、数据范围、审计、分页和上传已有统一入口；新业务应先查登记册再扩展，避免并行实现 | `base-services.md`、`utils.md` |
| 2026-11-12 | 踩坑 | PowerShell 执行环境需显式指定 | 当前执行器默认 shell 可能落到 Bash，PowerShell 命令会直接失败；扫描命令应显式使用 PowerShell | 本次建册过程 |
| 2026-11-12 | 设计决策 | 外部用户与管理用户必须隔离认证域 | 小程序用户不能复用 `sys_user`、`LoginUser` 和管理端 token；可复用底层缓存工具，但 token 必须 audience 隔离并双向拒绝 | `AGENTS.md`、微信认证设计 |
| 2026-11-12 | 踩坑 | 微信身份键不能只用 `unionid` | `openid` 只在一个 AppID 内唯一，`unionid` 可能缺失；主键应使用 `(app_id, openid)`，`unionid` 仅作可选辅助字段 | 微信认证设计 |
| 2026-11-12 | 安全基线 | 一次性授权 code 不自动重试 | 登录 code 和手机号 code 均为一次性凭据，超时重试会放大不可诊断失败；只对稳定 Access Token 获取等幂等请求做有限重试 | 微信认证设计 |
| 2026-11-12 | 设计决策 | 外部微信调用使用 Forest | 当前无 Spring Cloud 服务发现和负载均衡需求，Forest 能覆盖固定公网接口且依赖更轻；OpenFeign 更适合已有 Spring Cloud 微服务体系 | `ruoyi-api` |
| 2026-11-12 | 架构决策 | front 独立启动且不复用 framework 安全链 | 管理端 `SecurityConfig`、`TokenService` 与 `LoginUser` 绑定 `sys_user` 权限体系；front 使用独立端口、JWT audience 和 Redis key，避免认证越界 | `ruoyi-front` |
| 2026-11-12 | 踩坑 | 不复制 framework 数据源配置 | 管理端 DruidConfig 是自定义 Bean；front 不扫描 framework，应使用 Spring Boot 默认 Hikari，避免误用未装配的 Druid 或多数据源属性 | `ruoyi-front/application.yml` |
| 2026-11-12 | 设计决策 | Mock 只提供接口业务字段 | Mock 仅决定业务字段名和层级；响应包装、分页、路径、状态枚举、错误码、鉴权和安全规则按项目规范 | `docs/2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md` |
| 2026-11-12 | 产品决策 | PRD 缺口优先补齐项目字段 | 多图详情、选项配图、举报、宠物可见性、`canEdit` 和形象异步状态属于 PRD 项目扩展，不受 Mock 是否已有字段限制 | `docs/2026/pets-me-community/2026-11-12-pets-me-community-requirements.md` |
| 2026-11-12 | 存储决策 | 一期本地媒体并保留 OSS 配置 | 图片保存到服务端本地目录；OSS/CDN 和微信内容安全、订阅消息配置保留占位，后续切换存储实现 | `docs/2026/pets-me-community/2026-11-12-pets-me-community-design.md` |
| 2026-11-12 | 数据决策 | 业务删除采用物理删除 | 事务内删除业务及关联数据，提交后清理本地图片；文件失败写入可重试清理任务 | `docs/2026/pets-me-community/2026-11-12-pets-me-community-design.md` |
| 2026-11-12 | 开发规则 | 单表 CRUD 生成器优先 | 先建 DDL 并导入 `ruoyi-generator`，生成基础代码后手写业务；默认 ZIP 归位、关闭覆盖、禁用 `genValue` 造数 | `docs/2026/pets-me-community/2026-11-12-pets-me-community-plan.md` |
| 2026-11-17 | 设计决策 | 微信能力端口化，领域层不依赖 SDK | 领域层定义 `ContentSecurityPort`/`SubscribeMessagePort`，`ruoyi-api` 与适配器放在 `ruoyi-front`，用 `@ConditionalOnProperty` 切换 Noop 与真实实现；既避免 pets 依赖微信客户端，也让测试默认不触发外呼 | `ruoyi-pets/service/audit`、`ruoyi-front/audit` |
| 2026-11-17 | 踩坑 | MyBatis 共享 `<sql>` 片段不能引用未传参的数字 | `rowColumns` 里加入 `viewerCategories` 条件后，`selectPostRow` 因未传该参数直接 BindingException；条件列必须只放在真正传参的 select 里 | `CommunityQueryMapper.xml` |
| 2026-11-17 | 设计决策 | OpenAPI 快照由测试生成而非手写 | 引入 springdoc，`ApiDocsSnapshotTest` 从 `/v3/api-docs` 生成 JSON 并注入 `x-*` 状态，避免文档与实现漂移；旧快照标记 `superseded` | `ruoyi-front`、`docs/2026/pets-me-community` |
| 2026-11-17 | 踩坑 | 公开主页不能无条件懒建资料 | `getPublicProfile` 先 `ensureProfile` 会给任意用户 ID 建 `pm_user_profile`，实测 `GET /users/1/profile` 直接造出脏行；必须先校验 `pm_user` 存在（`selectActiveUserId`），不存在返回 `1203` | `ProfileService#getPublicProfile` |
| 2026-11-17 | 踩坑 | 榜单“全站榜”不能用空分类查最近批次 | `selectLatestPublished(type, null)` 会命中最后插入的任意分类批次（可能为空榜）；接口未指定分类时必须显式按 `category_l1_id='all'` 取批次 | `RankingService#rankings` |
| 2026-11-17 | 踩坑 | 本机 8080 被 nginx 占用，Spring 只拿到 IPv6 | 两者分别绑定 IPv4/IPv6 的 `*:8080`，`curl 127.0.0.1` 会打到 nginx；本机验证管理端要用 `http://[::1]:8080`，部署时给管理端换端口 | 本地联调 |
| 2026-11-17 | 踩坑 | `Set.of(...).contains(null)` 会抛 NPE | 用不可变集合做枚举白名单时，先判空再 `contains`；否则可选查询参数为 null 时直接 500 | `CommunityService#feed`、`MessageService#notify` |
| 2026-11-17 | 踩坑 | 增量编译残留 class 导致模块编译失败 | 改动共享模块后若出现 `NoSuchFileException ...$Inner.class`，先 `mvn clean` 再构建，不要怀疑源码 | `ruoyi-common` 增量编译 |
| 2026-11-17 | 踩坑 | 枚举列必须与 DDL CHECK 对齐 | `audit_tasks.source` 只允许 `publish/report/spot_check`，写 `machine` 会被约束拒绝；新增枚举值先改 DDL 或映射到既有值 | `AuditService#submit` |
| 2026-11-17 | 踩坑 | v3 DDL 已切换但旧 Service 未同步 | `sql/pets-me-community.sql` 已是 v3.0，而 `ProfileService`/`PetService` 仍按 v1 列写入，`mvn test` 会因 `pm_user_profile.public_user_no` 等缺列直接失败；新增功能不要搭在这条链路上 | `docs/2026/pets-me-community/2026-11-17-pets-me-category-mbti-content-review.md` |
| 2026-11-17 | 设计决策 | 新功能先用独立查询对象接 v3 列 | 性格测试需要 `pets.admin_user_id/category_l1_id/category_id/mbti_*`，用 `PetMbtiTarget` + 专用 Mapper 查询，避免为一个小功能提前重构 500 行的 `PetService` | `PetMbtiResultMapper`、`PetMbtiTarget` |
| 2026-11-17 | 设计决策 | 内容类表用种子脚本而不是代码常量 | 分类树、题库、16 型文案由 `sql/pets-me-community-*.sql` 维护，Java 只读不写死；端上常量与脚本逐字对齐并用测试锁住 | `sql/pets-me-community-pet-categories.sql`、`constants/mbti.js` |
| 2026-11-17 | 安全基线 | 端上计算结果必须服务端复核 | 性格测试由端上计算，服务端仍要校验四维得分、百分比、位键与决胜题一致性、题目快照非空，并以 `mbti_types` 的规范类型名落库，避免脏数据进历史记录 | `MbtiService#validateResult` |
| 2026-11-18 | 踩坑 | Quartz cron 不能同时指定 day-of-month 和 day-of-week | 种子脚本 `'0 5 0 * * MON'` 让 `SysJobServiceImpl.init()` 抛 `CronExpression ... is invalid`，admin 启动即失败并无限重启；必须写成 `'0 5 0 ? * MON'`。新增 `sys_job` 种子后要跑启动验证，不能只看 SQL 执行成功 | `sql/pets-me-community-jobs.sql` |
| 2026-11-18 | 踩坑 | 容器内导入 SQL 必须显式 `--default-character-set=utf8mb4` | mysql 客户端在 `C/POSIX` locale 下默认 latin1，UTF-8 中文被二次编码入库（“管理员”存成 `C3A7C2AE...`，显示 `ç®¡çå`）。`character_set_server` 为 utf8mb4 不代表客户端连接字符集正确；初始化脚本须显式指定，并可给容器加 `LANG=C.UTF-8` | `docker/mysql-init.sh` |
| 2026-11-18 | 踩坑 | CentOS 7 内核 3.10 上 nginx 1.31.x 无法启动 | 报 `pwrite() "/run/nginx.pid" failed (1: Operation not permitted)`，把 `pid` 改到 `/tmp` 同样失败；实测 1.26/1.27/1.28/1.29 正常。老内核环境部署必须锁定 nginx 镜像版本，不要用浮动 tag | `docker/DEPLOYMENT.md` |
| 2026-11-18 | 安全基线 | 管理端登录验证码后端未校验 | `SysLoginService.login()` 中 `validateCaptcha(...)` 被注释，而 `sys_config` 仍为 `true`、接口仍返回 `captchaEnabled: true`，登录页照样要求填码——只有干扰没有防护。属认证红线区，未擅自改动，待评审后恢复校验 | `SysLoginService.java:67`、`docker/DEPLOYMENT.md` |
| 2026-11-19 | 踩坑 | Forest `@BaseRequest` 不能用 Spring 配置项名，也不能含连字符 | `@BaseRequest(baseURL = "${wechat.miniprogram.base-url}")` 在**发请求前**就抛 `ForestTemplateSyntaxError: Character '-'`；改成驼峰 `${wechat.miniprogram.baseUrl}` 后又抛 `ForestVariableUndefinedException: Cannot resolve variable 'wechat'`——**Forest 的 `${}` 只解析 Forest 自己的变量，不读 Spring Environment**。正确做法是在 `application.yml` 里配 `forest.variables.<不带连字符的变量名>`，注解引用该变量名 | `WechatMiniProgramForestClient.java`、`ruoyi-front/application.yml` |
| 2026-11-19 | 踩坑 | 微信登录链路此前从未被真实调用过 | 上述 Forest 注解自初始提交 `452ed7e` 起就是坏的，而 `ruoyi-api`/`ruoyi-front` 测试**没有任何用例调用 `codeToSession`**，所以问题一直被掩盖，直到首次真实部署才暴露。带外部依赖的客户端接口至少要有一个真实调用（或契约测试）覆盖，否则“接了线”不等于“能跑” | `ruoyi-api/src/test`、`docker/DEPLOYMENT.md` |
| 2026-11-19 | 踩坑 | nginx 托管 Web 游戏的三个陷阱 | ①`/usr/share/nginx/html` 已是只读挂载，其下再挂子目录会 `read-only file system`，应挂到独立路径 + `alias`；②在 location 内写 `types {}` 会**整体替换**继承的 `mime.types`，js/html/wasm 全变 `application/octet-stream`，Godot 的 `instantiateStreaming` 会失败；③替换单文件 bind mount（如 `default.conf`）后 `nginx -s reload` 仍读旧 inode，必须重启容器；④静态文件权限不足表现为 **403 而非 404** | `docker/DEPLOYMENT.md`、`nginx/default.conf` |
| 2026-11-20 | 踩坑 | 业务错误码必须先查契约再分配 | 契约把 `1203` 固定给「手机号不在白名单」，而 `PetsErrorCode.USER_NOT_FOUND` 早已占用 `1203`，两个语义共用一个码会让排查完全失去方向。新增错误码前先查根目录契约的错误码表；冲突时让契约优先，改自己的一侧并登记 | `ruoyi-pets/domain/PetsErrorCode.java`、`ruoyi-front/domain/FrontAuthErrorCode.java` |
| 2026-11-20 | 安全基线 | 白名单入口的安全默认值必须是「全拒」 | `front.phone.manual-auth.whitelist` 留空时若按「不限制」处理，一次漏配就等于开放任意手机号注册。实现上空白名单 == 拒绝，漏配只表现为「不在白名单」，不会变成后门；同时开关关闭与不在白名单返回同一个业务码（1203），不向客户端泄露配置状态 | `ManualPhoneWhitelist`、`WechatAuthServiceImpl#authorizePhoneManually` |
| 2026-11-20 | 设计 | 手机号唯一性必须先查再写、并用唯一索引兜底 | 只做先查后写会在并发下写出两个账号绑同一手机号；只用唯一索引则报错不可读。正确做法是：先按 `phone_hash` 查一次给出可读错误（409/1205），写入时捕获 `DuplicateKeyException` 统一转换。审计同理——审计失败绝不能把认证主流程带崩 | `WechatAuthServiceImpl#bindPhone`、`PhoneAuthAuditService` |
| 2026-11-20 | 踩坑 | `@SpringBootTest` 依赖的环境变量必须显式传入 | 本仓库 `application.yml` 用 `${RUOYI_FRONT_TOKEN_SECRET}` 这类无默认值占位，本地未导出环境变量时所有集成测试直接启动失败。复现命令需带上 `-D` 系统属性：token secret、AES/HMAC 密钥、`WECHAT_MINI_APP_ID/SECRET` | `docker/DEPLOYMENT.md`、`ruoyi-front/src/test/` |
| 2026-11-20 | 踩坑 | 替换 jar 后 `docker compose up -d` 不会重建容器 | compose 只在配置变化时重建；`jars/ruoyi-front.jar` 是单文件 bind mount，宿主机 `mv` 换文件后容器里仍是**旧 inode**（`docker exec stat /app/app.jar` 时间不变），等于没更新。正确做法：换文件后 `docker compose up -d --force-recreate <service>`，并用 `docker inspect -f '{{.State.StartedAt}}'` + 容器内 `stat` 双重确认 | `docker/DEPLOYMENT.md` |
| 2026-11-20 | 踩坑 | 从别的分支部署回 main 的 jar 会丢日志配置 | 服务器 compose 早前按 `dev-zhb` 的 logback（按日期分目录写 `/logs/yyyy-MM-dd/`）搭好了挂载；直接用 main 构建的 jar 覆盖后，logback 退回 `./logs/ruoyi-front`，`/data/logs` 里文件不再更新（表现为“日志停了”）。跨分支部署前必须核对 jar 内的 logback/xml 与服务器挂载是否匹配 | `ruoyi-front/src/main/resources/logback-spring.xml`、`ruoyi-admin/src/main/resources/logback-plus.xml` |
| 2026-11-20 | 踩坑 | 同一个 application.yml 里不能出现两个同名顶层键 | 追加配置时在文件后段又写了一个顶层 `pets:`，YAML 解析直接抛 `while constructing a mapping`，Spring 启动即失败（本地 `yaml.safe_load` 可提前发现）。改配置后先跑一次 YAML 解析或最小启动验证 | `ruoyi-front/src/main/resources/application.yml` |
| 2026-11-20 | 踩坑 | 本地跑 `@SpringBootTest` 要显式给 `LOG_PATH` | logback 默认 `LOG_HOME=${LOG_PATH:-/logs}` 是容器路径，本地跑测试会抛 `Failed to create parent directories for [/logs/...]`，整个上下文起不来。本地命令要带 `-DLOG_PATH=target/test-logs` | `logback-spring.xml`、`ruoyi-front/src/test/` |
| 2026-11-20 | 踩坑 | 「精确搜索」参数被当作模糊关键字过滤掉 | 管理端注册用户查询里，手机号要按 HMAC 精确命中：服务层把完整手机号换算成 hash 后把模糊关键字置空，但 XML 把 hash 条件写在 `keyword != ''` 的 `<if>` 里 → 条件整体跳过，搜索退化成全量返回。集成测试当时用 `anyMatch` 断言，正好掩盖了这个 bug。精确匹配条件必须与模糊条件并列，断言要校验「结果集大小」而不是「包含」 | `RegisteredUserMapper.xml`、`RegisterFlowIntegrationTest` |
