# 微信小程序认证代码接口

> `ruoyi-front` 是独立 Spring Boot 服务，`ruoyi-api` 是 Forest 外部接口库。

## 1. 模块依赖

```text
ruoyi-front（独立服务，默认 8081）
  ├─ ruoyi-api
  └─ ruoyi-common

ruoyi-admin（独立管理端，默认 8080）
  └─ ruoyi-framework
```

- `ruoyi-api` 只负责微信 HTTP 调用和响应转换。
- `ruoyi-front` 负责身份、token、手机号授权、持久化和对外 Controller。
- `ruoyi-front` 不依赖 `ruoyi-admin`，也不依赖 `ruoyi-framework`。
- 两个模块均不得反向依赖 `ruoyi-admin`。

## 2. `ruoyi-front` 结构

```text
ruoyi-front/
  src/main/java/com/ruoyi/front/
    RuoYiFrontApplication.java
    controller/auth/WechatAuthController.java
    service/auth/IWechatAuthService.java
    service/auth/WechatAuthServiceImpl.java
    domain/command/WechatLoginCommand.java
    domain/command/WechatPhoneCommand.java
    domain/response/WechatLoginResponse.java
    domain/response/WechatPhoneResponse.java
    domain/entity/PmUser.java
    domain/entity/PmUserPhone.java
    mapper/PmUserMapper.java
    mapper/PmUserPhoneMapper.java
    security/FrontLoginUser.java
    security/FrontTokenJwtCodec.java
    security/FrontTokenService.java
    security/FrontAuthenticationFilter.java
    security/IMiniProgramTokenService.java
    security/MiniProgramToken.java
    security/PhoneCryptoService.java
    config/FrontSecurityConfig.java
    config/FrontTokenProperties.java
    config/PhoneCryptoProperties.java
    exception/MiniApiException.java
    web/MiniApiResponse.java
    web/FrontGlobalExceptionHandler.java
```

`ruoyi-front` 使用自己的 `SecurityFilterChain`、JWT 编解码和 Spring Boot 自动装配的 `StringRedisTemplate`，不加载管理端 `TokenService`、`LoginUser`、`RedisConfig` 或 `SecurityConfig`。

## 3. 业务 Service 契约

```java
public interface IWechatAuthService {
    WechatLoginResponse login(WechatLoginCommand command);
    WechatPhoneResponse authorizePhone(long userId, WechatPhoneCommand command, String clientIp);
    WechatPhoneResponse authorizePhoneManually(long userId, ManualPhoneCommand command, String clientIp);
}
```

- `login` 完成 code 换 openid、按 `(app_id, openid)` 查建用户和 token 签发。
- `authorizePhone` / `authorizePhoneManually` 从认证上下文获得用户 ID，不信任请求体传入的用户 ID；
  两者共用 `bindPhone`（唯一性校验 + 幂等写入 + 登录态刷新 + 审计），只是手机号来源不同。
- `authorizePhoneManually` 依次校验手机号格式、白名单（`ManualPhoneWhitelist`）、账号状态、手机号唯一性。
- `clientIp` 只用于审计落库，不进业务判断。
- 返回对象不包含 `openid`、`unionid`、`session_key` 或手机号明文。
- 一次性 code、原始 token、Access Token 和手机号相关 record 覆盖 `toString` 并脱敏。

## 4. Token Service 契约

```java
public interface IMiniProgramTokenService {
    MiniProgramToken issue(FrontLoginUser loginUser);
    FrontLoginUser getLoginUser(HttpServletRequest request);
    void verifyToken(FrontLoginUser loginUser);
    void refreshToken(FrontLoginUser loginUser);
}
```

- JWT 包含 `jti`、`sub`、`aud`、`iss`、`iat` 和 `appId`，不包含 openid、unionid 或手机号。
- Redis key 为 `ruoyi:front:login_tokens:{jti}`，值为 JSON 序列化的 `FrontLoginUser`。
- 登录态默认 7 天，剩余不足 30 分钟时滑动刷新。
- 管理端和小程序使用不同 secret、issuer、audience 和 Redis key。
- `FrontAuthenticationFilter` 只有在 JWT 和 Redis 登录态同时有效时写入 SecurityContext。

## 5. `ruoyi-api` 结构

```text
ruoyi-api/
  src/main/java/com/ruoyi/api/wechat/
    WechatMiniProgramApi.java
    client/WechatMiniProgramForestClient.java
    config/WechatMiniProgramApiAutoConfiguration.java
    config/WechatMiniProgramProperties.java
    service/ForestWechatMiniProgramApi.java
    exception/WechatApiException.java
    model/WechatAccessToken.java
    model/WechatAccessTokenResponse.java
    model/WechatCodeSession.java
    model/WechatPhoneInfo.java
    model/WechatPhoneRequest.java
    model/WechatPhoneResponse.java
    model/WechatSessionResponse.java
    model/WechatStableTokenRequest.java
```

## 6. 微信外部接口契约

```java
public interface WechatMiniProgramApi {
    WechatCodeSession codeToSession(String code);
    WechatPhoneInfo getPhoneNumber(String code);
}
```

```java
public record WechatCodeSession(String appId, String openid, String unionid) {
}

public record WechatPhoneInfo(
        String phoneNumber,
        String purePhoneNumber,
        String countryCode) {
}
```

`WechatCodeSession` 不暴露 `session_key`。`WechatPhoneInfo` 只在 `ruoyi-api` 到 `ruoyi-front` 的内部链路中短暂存在，最终落库前必须加密。

Forest 调用策略：

- `jscode2session` 和手机号 code 接口不自动重试。
- `stable_token` 使用 Redis 缓存和分布式刷新锁。
- Access Token 失效时仅刷新一次。
- 全局 Forest 日志关闭，不输出请求体或响应体。

## 7. 持久化契约

```java
public interface PmUserMapper extends BaseMapper<PmUser> {
}

public interface PmUserPhoneMapper extends BaseMapper<PmUserPhone> {
}

public interface PmPhoneAuthLogMapper extends BaseMapper<PmPhoneAuthLog> {
}
```

`pm_user_phone.phone_hash` 为唯一索引：同一手机号只能绑定一个账号。审计写入统一走
`PhoneAuthAuditService`，只落脱敏值与 HMAC 索引，写失败仅告警。

Service 使用 Lambda Wrapper 查询和更新。并发创建依赖 `UNIQUE(app_id, openid)`，捕获重复键后重新查询，不能只依赖先查后插。

## 7.1 白名单管理端接口

```java
@RestController
@RequestMapping("/pet-admin/phone-whitelist")
public class PhoneWhitelistAdminController {
    TableDataInfo list();                                   // GET /list
    AjaxResult getInfo(long id);                            // GET /{id}
    AjaxResult add(Map<String, Object> body);               // POST   { phone, remark, expiresAt }
    AjaxResult update(Map<String, Object> body);            // PUT    { id, remark, enabled, expiresAt }
    AjaxResult remove(long[] ids);                          // DELETE /{ids}
}
```

- 权限：`pets:phoneWhitelist:list|add|edit|remove`；操作人取 `SecurityUtils.getUserId()` 写入 `created_by/updated_by`。
- 响应只含脱敏手机号（`phoneMasked`）、备注、启用状态、有效期与审计列；实体上的 `phoneCiphertext`/`phoneHash` 用 `@JsonIgnore` 屏蔽。
- 业务规则在 `ruoyi-pets` 的 `PhoneWhitelistService`：格式校验、重复检测、HMAC 判定、过期判断。

## 8. 与现有能力的复用边界

| 能力 | 结论 |
|---|---|
| Spring Boot `StringRedisTemplate` | `ruoyi-front` 直接使用，不扫描管理端 RedisConfig |
| `ServiceException` | 不复用；小程序错误码单独映射 |
| `AjaxResult` | 不复用为小程序公共响应 |
| 管理端 `TokenService` | 不复用；使用独立 JWT 和 Redis key |
| `LoginUser` | 不复用；使用 `FrontLoginUser` |
| `SecurityUtils` | 不复用；使用 `FrontSecurityUtils` |
| 微信 HTTP 调用 | 统一放入 `ruoyi-api`，Controller/Service 不直接发 HTTP |
