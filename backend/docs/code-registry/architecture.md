# 项目技术架构约束

> 首次扫描日期：2026-11-12。以下区分当前代码事实与目标规划；目标业务未实现时不得当作代码事实。

## 技术栈与版本

| 类别 | 当前事实 | 依据 |
|---|---|---|
| 项目版本 | RuoYi 3.8.9 | 根 `pom.xml` |
| Java | JDK 21 | 根 `pom.xml` 的 `java.version`；Lombok 1.18.48，Maven Compiler 3.14.1 |
| Spring Boot | 3.4.7 BOM | 根 `pom.xml` |
| Web/安全 | Spring MVC、Spring Security、JWT、Redis 登录态、BCrypt | `SecurityConfig`、`TokenService` |
| 持久层 | MyBatis Plus 3.5.12、MyBatis XML、PageHelper 1.4.7 | 根 `pom.xml`、`application.yml` |
| 数据库 | 管理端 MySQL/Druid 主从配置；front 独立使用 MySQL/Hikari | `application-druid.yml`、`ruoyi-front/application.yml` |
| 缓存 | Redis，Fastjson2 值序列化 | `RedisConfig`、`RedisCache` |
| 调度 | Quartz，任务定义从 `sys_job` 初始化 | `SysJobServiceImpl` |
| 代码生成 | Velocity 2.3 + 数据库元数据 | `ruoyi-generator` |
| 管理前端 | Vue 2.6.12、Element UI 2.15.14、Vue CLI 4 | `ruoyi-ui/package.json` |

## 模块划分

| 模块 | 职责 | 关键依赖 |
|---|---|---|
| `ruoyi-admin` | 启动入口、Web Controller、全局 Web 配置、打可执行包 | `ruoyi-framework`、`ruoyi-quartz`、`ruoyi-generator` |
| `ruoyi-framework` | Spring Security、JWT、AOP、数据源路由、线程池、Web 通用配置 | `ruoyi-system` |
| `ruoyi-system` | 用户、角色、菜单、部门、岗位、字典、参数、通知、日志等系统管理 | `ruoyi-common` |
| `ruoyi-common` | 通用实体、工具、异常、Redis 封装、注解、过滤器、常量 | 无本项目业务模块依赖 |
| `ruoyi-quartz` | 定时任务定义、调度同步、执行与日志 | `ruoyi-common` |
| `ruoyi-generator` | 数据库表导入、模板预览、代码/DDL 生成 | `ruoyi-common` |
| `ruoyi-ui` | RuoYi 管理后台前端 | 后端 HTTP API |

### 小程序模块

| 目录 | 建议构件 | 状态 | 职责 |
|---|---|---|---|
| `ruoyi-front` | `ruoyi-front` | 已实现基础认证 | 独立 Spring Boot API 服务，登录、JWT+Redis token、手机号授权、MyBatis 持久化和独立安全链 |
| `ruoyi-api` | `ruoyi-api` | 已实现 | Forest 微信外部调用、Access Token 缓存、超时和错误翻译 |

`ruoyi-front` 可独立打包启动，默认端口 `8081`；`ruoyi-api` 为 jar 库，不提供启动入口。两者均不依赖 `ruoyi-admin`。

## 分层与依赖规则

- 请求链路：Controller → Service 接口 → Service 实现 → Mapper/XML → 数据库。
- Web Controller 位于 `ruoyi-admin`；系统管理 Service 位于 `ruoyi-system`；安全、数据和日志切面位于 `ruoyi-framework`。
- `ruoyi-system` 依赖 `ruoyi-common`；`ruoyi-framework` 依赖 `ruoyi-system`；`ruoyi-admin` 聚合 framework、quartz、generator。不要从底层模块反向依赖 `ruoyi-admin`。
- 小程序依赖为 `ruoyi-front → ruoyi-api`；`ruoyi-front` 可依赖 `ruoyi-common`，不得依赖 `ruoyi-admin` 或 `ruoyi-framework`；`ruoyi-api` 不得依赖业务模块和系统管理模块。
- 宠物社区实施时建议新增共享领域库 `ruoyi-pets`，由 `ruoyi-front` 和 `ruoyi-admin` 共同依赖；它只依赖 `ruoyi-common`，通过显式 `viewerUserId` / `operatorId` 隔离两套认证域。该模块尚未创建，方案见 [社区系统设计](../2026/pets-me-community/2026-11-12-pets-me-community-design.md)。
- 普通业务表的基础代码优先通过 `ruoyi-generator` 生成，包括 Domain、VO、DTO、Mapper、XML、Service/Impl、管理端 Controller、菜单 SQL 和管理页面。小程序 `/api/v1` 聚合接口和复杂业务规则手写，不复制生成器 CRUD。
- 数据库字段使用 snake_case，小程序接口字段使用 camelCase；Mock 只提供业务字段名和层级，其他接口规范按项目要求执行。字段归属和派生规则见 [字段映射规范](../2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md)。
- Controller 负责参数接收、权限注解、日志注解和响应封装；可复用业务规则放 Service，数据范围过滤通过 `@DataScope` 在 Service 层生效。
- Quartz 允许反射调用的任务包白名单为 `com.ruoyi.quartz.task`，新增可调度任务应放在该包。

## 构建与运行

- 构建：在仓库根执行 `mvn clean package`。
- 后端入口：`com.ruoyi.RuoYiApplication`，默认端口 `8080`，上下文路径 `/`。
- 可执行包：`ruoyi-admin/target/ruoyi-admin.jar`；`ry.sh`/`ry.bat` 默认从当前目录查找 `ruoyi-admin.jar`。
- 启动：将 jar 放到脚本所在目录后执行 `./ry.sh start`，或执行 `java -jar ruoyi-admin.jar`。
- 前端开发：进入 `ruoyi-ui` 后执行 `npm run dev`；构建执行 `npm run build:prod`。
- 测试：管理端基线仍无业务测试；`ruoyi-front` 已有 token 编解码、手机号加密和 Forest 自动装配测试，`ruoyi-api` 有自动装配测试。

## 关键运行配置

- 激活配置：`spring.profiles.active=druid`。
- 文件根目录：`ruoyi.profile`，当前示例为 `D:/ruoyi/uploadPath`。
- 登录令牌：Header 为 `Authorization`，支持 `Bearer ` 前缀；用户权限对象缓存于 Redis。
- 上传限制：单文件 10 MB，单请求 20 MB；工具类自身默认上限为 50 MB。
- 时间与时区：JSON 时间格式 `yyyy-MM-dd HH:mm:ss`，时区 `GMT+8`；同时将 `Long` 序列化为字符串，避免前端精度丢失。
- XSS：过滤器启用，排除 `/system/notice`；匹配 `/system/*`、`/monitor/*`、`/tool/*`。
- 当前 `application.yml` 含明文 Redis 密码和 token 密钥，已登记为待整改；小程序 AppSecret 和手机号加密密钥禁止沿用该方式。

## 关键技术决策与现状

- 采用 JWT 标识登录会话，完整 `LoginUser` 存 Redis；JWT 本身不承载完整权限集合。
- 采用接口权限 `@PreAuthorize("@ss.hasPermi(...)")` 和 Service 数据权限 `@DataScope` 双重控制。
- 操作日志由 `@Log` + AOP 生成，并通过异步管理器落库。
- 小程序 REST API 使用 `/api/v1`、业务 `code=0` 和项目游标分页，与管理端 `AjaxResult`、PageHelper 分页并存但契约独立。
- 社区一期媒体使用服务端本地存储和受控访问地址；保留 `media.oss.*` 配置，后续替换存储实现。
- 删除业务数据采用物理删除，事务提交后清理关联本地图片，失败任务进入 `media_cleanup_tasks` 重试。
- 小程序使用独立认证域、JWT+Redis 登录态和 Redis key；管理端 `LoginUser`、`TokenService` 和权限对象不复用于小程序。
- `ruoyi-front` 是独立 Spring Boot 进程，默认端口 `8081`；与管理端共用 MySQL/Redis 基础设施，但不依赖 `ruoyi-framework` 的 RedisConfig 或 SecurityConfig。
- front 使用 Hikari 和 Spring Boot 自动装配的 `StringRedisTemplate`；管理端继续使用自定义 Druid 和 FastJson2 RedisTemplate。
- 认证详细设计与接口见 [微信小程序登录与手机号授权设计](../2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md) 和 [OpenAPI](../2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-openapi.json)。
- 前端当前有 26 个默认开启的业务 Mock 方法，覆盖认证、社区、投票、宠物、消息和形象编辑。社区后端需求、数据模型、状态机、并发方案和接口边界见 [需求基线](../2026/pets-me-community/2026-11-12-pets-me-community-requirements.md)、[系统设计](../2026/pets-me-community/2026-11-12-pets-me-community-design.md) 和 [接口契约](../2026/pets-me-community/2026-11-12-pets-me-community-api-contract.md)。
