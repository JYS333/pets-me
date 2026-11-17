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
