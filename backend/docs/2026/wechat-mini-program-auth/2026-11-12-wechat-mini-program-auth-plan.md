# 微信小程序登录与手机号授权实施计划

> 需求目录：`docs/2026/wechat-mini-program-auth/`  
> 当前阶段：基础认证闭环已实现并通过模块测试，待真实微信环境和数据库联调。  
> 关联设计：[认证方案](2026-11-12-wechat-mini-program-auth-design.md)、[代码接口规划](2026-11-12-wechat-mini-program-auth-interfaces.md)、[OpenAPI](2026-11-12-wechat-mini-program-auth-openapi.json)。

## 1. 目标与边界

本期只落地以下能力：

- 小程序通过 `wx.login` 的临时 `code` 登录。
- 服务端调用微信接口换取 `openid`，可选获得 `unionid`。
- 按 `app_id + openid` 查找或创建小程序用户，并签发独立 token。
- 小程序携带 token 调用微信手机号授权接口。
- 服务端通过手机号授权 `code` 换取并保存手机号。

本期明确不做：

- 采集昵称、头像、性别、地区等微信资料。
- 将小程序用户写入或复用 `sys_user` 管理端账号。
- 允许小程序 token 访问管理端接口，或允许管理端 token 访问小程序接口。
- 手机号登录、账号合并、退出登录、刷新 token、消息订阅和宠物业务接口。
- feed、投票、宠物资料、消息订阅等后续业务接口。

## 2. 模块规划

`ruoyi-front` 是独立启动的 Spring Boot 服务，`ruoyi-api` 是 Forest 外部接口库：

| 目录 | 建议 Maven 构件 | 职责 |
|---|---|---|
| `ruoyi-front/` | `ruoyi-front` | 独立 API 服务：Controller、Service、Mapper、JWT+Redis token、安全链、配置和建表脚本 |
| `ruoyi-api/` | `ruoyi-api` | Forest 微信外部调用：会话换取、稳定 Access Token、手机号接口、缓存和错误翻译 |

依赖方向规划：

```text
ruoyi-front（独立 Spring Boot 服务，默认 8081）
  ├─ ruoyi-api
  └─ ruoyi-common

ruoyi-admin（独立管理端，默认 8080）
  └─ ruoyi-framework
```

`ruoyi-front` 禁止依赖 `ruoyi-admin` 和 `ruoyi-framework`；`ruoyi-api` 禁止依赖 `ruoyi-front`、`ruoyi-system` 和 `ruoyi-admin`。管理端与小程序共用 MySQL 和 Redis 基础设施，但使用独立进程、认证链和 Redis 命名空间。

## 3. 实施步骤

| 状态 | 步骤 | 产出 | 验收条件 |
|---|---|---|---|
| [x] | 梳理现有 RuoYi 认证、模块和响应结构 | 认证设计文档 | 明确管理端与小程序认证边界 |
| [x] | 固化登录与手机号授权接口 | OpenAPI 3.0 JSON | 请求、响应、错误码和字段来源完整 |
| [x] | 创建 `ruoyi-front`、`ruoyi-api` 模块 | Maven 模块和依赖管理 | 依赖方向明确 |
| [x] | 项目切换到 JDK 21 | Java、Lombok、Compiler、Surefire 配置 | JDK 21 编译和测试通过 |
| [x] | 合并原后端技术指导到 `AGENTS.md` 并删除独立源文件 | 新的 `AGENTS.md` | 不再存在指向已删除文档的依赖链接，历史变更记录除外 |
| [x] | 确认模块命名与认证边界 | 独立 front 服务、独立 JWT audience 和 Redis key | 管理端认证组件不复用 |
| [x] | 创建认证相关数据表和索引 | [建表脚本](../../../sql/pets-me-front-auth.sql) | 唯一键、可空 `unionid` 和手机号加密字段符合设计 |
| [x] | 实现微信外部接口适配层 | Forest 客户端、稳定 token 缓存、错误翻译 | 自动装配测试通过 |
| [x] | 实现登录、token 和手机号授权 | 独立 Controller、Service、Mapper、SecurityFilterChain | 单元测试和打包通过 |
| [x] | 创建独立运行配置 | `application.yml`、本地 profile、日志和环境变量模板 | 默认端口 8081，敏感配置全部外置 |
| [x] | 独立启动烟测 | `ruoyi-front.jar` | 未带 token 返回 401，空登录参数返回 400 |
| [x] | 实现白名单手机号手工认证 | 白名单配置、`POST /api/v1/auth/wechat/phone/manual`、审计表 `pm_phone_auth_logs`、限流 `phone-manual` | 单元 + 端到端测试通过；非白名单 403/1203、手机号被占用 409/1205、成功后 `/auth/session` 的 `phoneBound=true` |
| [ ] | 联调与发布评审 | 测试报告、发布方案 | 小程序真机、过期 token、越权 token 和限流场景通过 |

## 4. 联调前检查

- `ruoyi-front` 已使用独立 `SecurityFilterChain`；管理端 `SecurityConfig` 未修改。
- 小程序 AppSecret、token 密钥和手机号加密密钥已改为环境变量占位，启动时必须提供。
- 对当前仓库中已明文出现的 Redis 密码、JWT 密钥和数据库配置执行凭据轮换。
- 小程序已有独立异常处理和统一响应，管理端现有 `AjaxResult` 契约未改变。
- 明确手机号是否允许换绑，以及同一手机号是否限制绑定多个微信账号；一期默认不自动合并账号。

## 5. 验收清单

- 首次登录创建最小用户记录，二次登录不重复创建。
- `unionid` 缺失时仍可登录；`unionid` 不被当作唯一主识别键。
- 登录响应不返回 `openid`、`unionid`、`session_key` 或手机号明文。
- 手机号授权必须携带有效小程序 token，授权后只返回脱敏手机号。
- 管理端 token 调用 `/api/v1/**` 返回 401，小程序 token 调用管理端受保护接口返回 401。
- 过期、被篡改、已撤销或状态禁用用户的 token 均不可用。
- 日志中不出现 `code`、`session_key`、微信 Access Token、AppSecret、原始 token 或手机号明文。
- 微信接口超时、限流和业务错误码能转换为稳定的本地错误码，不向前端泄露上游细节。
