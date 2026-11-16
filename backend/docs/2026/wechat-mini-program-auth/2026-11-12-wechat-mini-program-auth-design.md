# 微信小程序登录与手机号授权设计

> 设计范围：只包含登录、token 鉴权和手机号授权。  
> 代码状态：登录、token 鉴权和手机号授权基础闭环已实现，待真实环境联调。

## 1. 关键结论

1. 小程序用户与管理端用户属于两个安全域。小程序用户使用独立的 `pm_user` 身份表，不写入、不复用 `sys_user`。
2. 小程序 token 使用独立签发、独立 Redis key、独立 `audience` 和独立校验过滤器；两端 token 不可互换。
3. 账号主识别键使用 `app_id + openid`。`openid` 只在一个小程序 `appid` 内唯一；`unionid` 可能缺失，只作为可选辅助标识。
4. 一期不保存 `session_key`。手机号授权使用 `getPhoneNumber` 返回的临时 `code` 和微信 Access Token 完成，不依赖解密 `session_key`。
5. 一期不采集昵称、头像、性别和地区。登录响应只返回认证必需字段。
6. token 使用 JWT 会话标识 + Redis 登录态，简化迁移自 `mcenter`：JWT 只保存 `jti` 和 `audience` 等必要声明，完整小程序登录态存 Redis。该方案不修改管理端现有 JWT 会话。

## 2. 当前代码事实与约束

- 管理端是 RuoYi 平台基线；小程序认证已独立落在 `ruoyi-front`，不进入 `ruoyi-admin`。
- 管理端 `TokenService` 依赖 `LoginUser` 和 `SysUser`，JWT 中只保存 Redis 会话 UUID；不能直接用于小程序用户。
- 管理端 `ruoyi-framework` 中存在 `SecurityConfig`、`TokenService` 和 `RedisConfig`。`ruoyi-front` 不依赖该模块，不直接复用这些 Bean。
- 现有 `application.yml` 中存在明文 Redis 密码和 token 密钥。小程序 AppSecret 和手机号加密密钥不得复制这种做法。
- 小程序 API 规划使用 `{code,msg,data}` 且成功码为 `0`，需要独立响应处理，不能改变管理端响应契约。

## 3. 目标架构

```text
微信小程序
    │  code
    ▼
POST /api/v1/auth/wechat/login
    │
    ├─ ruoyi-api 模块 ──> 微信 jscode2session
    │                  └─ openid / 可选 unionid
    ├─ ruoyi-front 模块 ──> pm_user
    └─ 小程序 TokenService ──> Redis ruoyi:front:login_tokens:{jti}

携带 Authorization: Bearer <token>
    │
    ▼
POST /api/v1/auth/wechat/phone
    ├─ ruoyi-api 模块 ──> 微信 stable_token
    ├─ ruoyi-api 模块 ──> 微信 getuserphonenumber
    └─ ruoyi-front 模块 ──> pm_user_phone（手机号加密）
```

推荐目录：

```text
ruoyi-front/
  src/main/java/com/ruoyi/front/
    controller/auth/
    service/auth/
    domain/command/
    domain/response/
    domain/entity/
    security/
    config/
ruoyi-api/
  src/main/java/com/ruoyi/api/wechat/
    model/
    exception/
```

当前已实现 `ruoyi-front` 独立启动入口、认证 Controller、Service、MyBatis Mapper、token、安全链和配置；`ruoyi-api` 已使用 Forest 实现微信 HTTP 适配。

## 4. 安全链设计

管理端和小程序端是两个独立 Spring Boot 进程：

| 服务 | 默认端口 | 认证对象 | 放行规则 | 失败响应 |
|---|---|---|---|---|
| `ruoyi-admin` | 8080 | 管理端 `LoginUser` | 保持现有 RuoYi 白名单 | 现有 `AjaxResult` |
| `ruoyi-front` | 8081 | 小程序 `FrontLoginUser` | 仅 `POST /api/v1/auth/wechat/login` 和服务健康检查匿名 | HTTP 401/403 + `{code,msg,data}` |

`ruoyi-front` 安全链规则：

- 仅接受 `Authorization: Bearer <token>`。
- token 校验通过后加载 `FrontLoginUser`，写入 SecurityContext。
- JWT 校验 issuer、audience 和 HMAC 签名，再从 Redis 读取 `FrontLoginUser`，不接受管理端 token。
- token 缺失、格式错误、过期、被撤销或 audience 不匹配均返回 HTTP 401。
- 用户状态禁用返回 HTTP 403。
- 登录、手机号授权接口按 IP 和用户维度限流。

## 5. 数据模型

### 5.1 `pm_user`

| 字段 | 类型建议 | 约束与说明 |
|---|---|---|
| `id` | `BIGINT` | 主键 |
| `app_id` | `VARCHAR(64)` | 小程序 AppID，非空 |
| `openid` | `VARCHAR(64)` | 微信用户在该 AppID 下的标识，非空 |
| `unionid` | `VARCHAR(64)` | 可空；仅在微信返回时保存，不参与首期主查询 |
| `status` | `CHAR(1)` | `0=正常`、`1=禁用`，默认 `0` |
| `created_at` | `DATETIME` | 创建时间 |
| `updated_at` | `DATETIME` | 更新时间 |
| `last_login_at` | `DATETIME` | 最近登录时间 |

唯一约束：`UNIQUE(app_id, openid)`。普通索引：`(unionid)`。

### 5.2 `pm_user_phone`

| 字段 | 类型建议 | 约束与说明 |
|---|---|---|
| `id` | `BIGINT` | 主键 |
| `user_id` | `BIGINT` | 关联 `pm_user.id`，非空且唯一 |
| `country_code` | `VARCHAR(8)` | 例如 `86`，来自微信响应 |
| `phone_ciphertext` | `VARBINARY(256)` 或 `TEXT` | AES-GCM 密文，包含随机 nonce/版本信息 |
| `phone_hash` | `CHAR(64)` | 使用独立 HMAC 密钥生成的确定性索引值 |
| `authorized_at` | `DATETIME` | 最近一次授权成功时间 |
| `created_at` | `DATETIME` | 创建时间 |
| `updated_at` | `DATETIME` | 更新时间 |

一期不设置 `phone_hash` 唯一约束，也不根据手机号自动合并账号。手机号仅作为已验证联系方式，不作为登录凭据。

### 5.3 会话

不新增 `user_tokens` 数据库表。小程序登录态保存在 Redis：

```text
key   = ruoyi:front:login_tokens:{jti}
value = FrontLoginUser { userId, appId, loginTime, expireTime, phoneBound, status }
ttl   = 7 days
```

JWT 不保存 openid、unionid 或手机号。Redis TTL 是登录态是否有效的权威来源；活跃会话在临近过期 30 分钟时滑动刷新至 7 天。

## 6. Token 方案

- token：HMAC 签名 JWT，包含 `jti`、`sub=userId`、`aud=wechat-mini-program`、`iss=ruoyi-front`、`iat` 和 `appId`。
- 响应字段：`token`、`tokenType=Bearer`、`expiresIn=604800`、`phoneBound`。
- 请求头：`Authorization: Bearer <token>`。
- 服务端先校验 JWT 签名、issuer 和 audience，再使用 `jti` 读取 Redis 登录态。
- Redis 登录态 7 天有效，临近过期 30 分钟自动滑动刷新；本期不单独提供 refresh token 接口。
- 管理端和小程序使用不同 secret、issuer、audience、Redis key，两个方向的 token 均不可互换。

该方式保留 `mcenter` 的 JWT 会话标识 + Redis 登录态思路，但去掉了多来源会员体系和 JWT 中的 openid/unionid，减少敏感声明。

## 7. 登录流程

`POST /api/v1/auth/wechat/login`

1. 校验 `code` 非空、长度合理，不记录原始 code。
2. 按 IP 和 code 摘要执行限流。
3. `ruoyi-api` 模块调用微信 `jscode2session`，参数包含 AppID、AppSecret、code 和 `grant_type=authorization_code`。
4. 校验微信返回的 `openid` 非空；`unionid` 允许缺失。
5. 按 `(app_id, openid)` 查询 `pm_user`。
6. 不存在则在事务中创建；并发首次登录依赖唯一约束兜底，冲突后重新查询。
7. `unionid` 有值且本地为空时可补齐；已有值不同时告警并保持原值，不能静默覆盖。
8. 检查用户状态，签发小程序 token，更新 `last_login_at`。
9. 返回 JWT token 与最小认证状态，不返回 `openid`、`unionid` 或 `session_key`。

微信错误映射：

| 场景 | HTTP | 业务码 | 前端提示 |
|---|---|---|---|
| code 无效或过期 | 400 | `1101` | 登录凭证已失效，请重试 |
| 微信接口不可用 | 503 | `1102` | 微信服务暂不可用 |
| 参数错误 | 400 | `1001` | 请求参数错误 |
| 触发限流 | 429 | `1004` | 操作过于频繁 |

## 8. 手机号授权流程

`POST /api/v1/auth/wechat/phone`

1. 从小程序认证上下文读取 `userId`，无有效 token 直接拒绝。
2. 校验前端 `button open-type="getPhoneNumber"` 事件返回的 `code`。
3. `ruoyi-api` 模块获取并缓存微信 `stable_token`，缓存时长应早于微信返回的过期时间。
4. 使用 `stable_token` 调用 `wxa/business/getuserphonenumber`。
5. 校验 `purePhoneNumber` 和 `countryCode`，生成规范化手机号。
6. 使用 AES-GCM 加密手机号，使用独立 HMAC key 生成 `phone_hash`。
7. 按 `user_id` 新增或更新 `pm_user_phone`，同一用户重复授权保持幂等。
8. 返回 `phoneBound=true`、脱敏手机号和授权时间，不返回明文手机号。

一次性 code 在请求超时后不自动重试，避免二次调用造成不可诊断的失败。仅 `stable_token` 获取等安全幂等请求可有限重试。

## 9. 外部接口适配层

`ruoyi-api` 模块只暴露微信能力，不包含小程序的用户、token 或数据库逻辑。

建议接口：

- `WechatMiniProgramApi#codeToSession(code)`：登录 code 换会话标识。
- `WechatMiniProgramApi#getPhoneNumber(code)`：手机号 code 换手机号信息。
- `WechatMiniProgramApi#getStableAccessToken(forceRefresh)`：为内部调用提供缓存的稳定 Access Token。

外部调用规范：

- 使用独立配置对象和 `@ConfigurationProperties`，不在方法内拼接密钥。
- 连接超时建议 3 秒，读取超时建议 5 秒。
- 错误日志只记录微信 `errcode`、脱敏请求标识和耗时。
- 不记录 AppSecret、Access Token、`session_key`、登录 code、手机号 code 和手机号明文。
- 收到 Access Token 失效错误时仅刷新一次后重试；手机号和登录 code 本身不自动重试。
- Access Token 缓存使用 `ruoyi:wechat:access-token:{appId}`，刷新锁使用 `ruoyi:wechat:access-token-lock:{appId}`。

配置只允许使用环境变量或配置中心：

```yaml
wechat:
  miniprogram:
    enabled: true
    base-url: https://api.weixin.qq.com
    app-id: ${WECHAT_MINI_APP_ID}
    app-secret: ${WECHAT_MINI_APP_SECRET}
    connect-timeout: 3s
    read-timeout: 5s
    access-token-safety-seconds: 300
front:
  token:
    header: Authorization
    secret: ${RUOYI_FRONT_TOKEN_SECRET}
    issuer: ruoyi-front
    audience: wechat-mini-program
    expire-minutes: 10080
    refresh-threshold-minutes: 30
  phone:
    crypto:
      aes-key: ${RUOYI_FRONT_PHONE_AES_KEY}
      hmac-key: ${RUOYI_FRONT_PHONE_HMAC_KEY}
```

## 10. 响应与错误

小程序接口统一响应：

```json
{
  "code": 0,
  "msg": "success",
  "data": {}
}
```

- HTTP 状态表达传输和认证语义；业务码表达具体原因。
- 管理端继续使用 `AjaxResult`，小程序使用独立 `MiniApiResponse`。
- 小程序异常处理应限定在 `com.ruoyi.front` 包，避免改变管理端全局异常契约。
- 生产环境不返回微信原始错误文本、堆栈、SQL 或内部类名。

## 11. 测试设计

已覆盖单元测试：

- `unionid` 有值、为空、与本地冲突三种登录分支。
- 首次登录并发创建用户时唯一约束兜底。
- token 生成、签名、issuer 和 audience 校验。
- 手机号加密、HMAC 索引、脱敏和重复授权幂等。
- 微信错误码到本地错误码的映射。

集成测试：

- 登录接口匿名可用，手机号接口必须携带 token。
- 管理端 token 访问小程序接口失败，小程序 token 访问管理端接口失败。
- 微信接口超时、Access Token 过期和手机号 code 失效。
- 限流触发和敏感字段不出现在响应/日志中。

## 12. 发布前置条件

- AppID、AppSecret、AES key、HMAC key、token pepper 已通过环境变量注入。
- 微信合法域名、HTTPS 证书和小程序隐私协议完成配置。
- 数据库迁移、Redis 清理策略和备份已完成。
- 已轮换当前仓库中明文出现的 Redis 凭据和 JWT 密钥。
- OpenAPI 已同步到接口平台，且不包含任何真实密钥。
