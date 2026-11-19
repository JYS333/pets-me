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

## 冲突与人工确认

- `StringUtils`、`DictUtils` 与 `ISysDictTypeService` 都提供字典转换/读取入口，但职责分别是转换工具、缓存工具和业务查询，暂不按重复能力处理。
- `PRD.md`、小程序认证需求和 `AGENTS.md` 中的目标业务设计尚未经过代码验证；登记册只把它们作为规划输入。
