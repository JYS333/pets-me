# ruoyi-front

微信小程序独立 API 服务，默认端口 `8081`。它与管理端 `ruoyi-admin` 是两个独立 Spring Boot 进程，共用 MySQL/Redis 基础设施，但不共享认证链。

## 能力

- `POST /api/v1/auth/wechat/login`
- `POST /api/v1/auth/wechat/phone`
- JWT 会话标识 + Redis `FrontLoginUser` 登录态
- 管理端与小程序独立 secret、issuer、audience 和 Redis key
- 手机号 AES-GCM 加密、HMAC 索引和脱敏返回
- Forest 封装微信外部调用
- Actuator 健康检查

## 与管理端认证的边界

- 不依赖 `ruoyi-framework`。
- 不使用管理端 `SecurityConfig`、`JwtAuthenticationTokenFilter`、`TokenService`、`LoginUser` 或 `login_tokens:*`。
- Redis 使用 Spring Boot 自动装配的 `StringRedisTemplate`，小程序登录态前缀为 `ruoyi:front:login_tokens:`。
- 管理端 token 无法通过小程序 JWT 密钥、issuer 和 audience 校验；小程序 token 也不会被管理端识别。

## 环境要求

- JDK 21
- Maven 3.6+
- MySQL 8
- Redis

## 初始化

1. 执行 [pets-me-front-auth.sql](../sql/pets-me-front-auth.sql)。
2. 参考 [.env.example](.env.example) 设置环境变量。`RUOYI_FRONT_TOKEN_SECRET`、`RUOYI_FRONT_PHONE_AES_KEY` 和 `RUOYI_FRONT_PHONE_HMAC_KEY` 必须使用 Base64 编码的强随机值。
3. 确保 `WECHAT_MINI_APP_ID` 和 `WECHAT_MINI_APP_SECRET` 来自密钥管理系统或运行环境。

生成 256 bit 随机密钥示例：

```bash
openssl rand -base64 32
```

## 构建与启动

```bash
mvn -pl ruoyi-front -am clean package
java -jar ruoyi-front/target/ruoyi-front.jar
```

本机默认 JDK 可能是 JDK 8，运行时必须显式切换：

```powershell
$env:JAVA_HOME='D:\Software\Java\jdk-21.0.9'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn -pl ruoyi-front -am test
```

## 接口示例

```bash
curl -X POST 'http://127.0.0.1:8081/api/v1/auth/wechat/login' \
  -H 'Content-Type: application/json' \
  -d '{"code":"wx.login-code"}'
```

```bash
curl -X POST 'http://127.0.0.1:8081/api/v1/auth/wechat/phone' \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer <token>' \
  -d '{"code":"getPhoneNumber-code"}'
```

## 配置要点

| 配置 | 默认值 | 说明 |
|---|---|---|
| `server.port` | `8081` | 独立 API 服务端口 |
| `front.token.expire-minutes` | `10080` | Redis 登录态 7 天 |
| `front.token.refresh-threshold-minutes` | `30` | 临期 30 分钟滑动刷新 |
| `wechat.miniprogram.connect-timeout` | `3s` | 微信连接超时 |
| `wechat.miniprogram.read-timeout` | `5s` | 微信读取超时 |
| `wechat.miniprogram.access-token-safety-seconds` | `300` | Access Token 提前刷新 |
| `forest.max-retry-count` | `0` | 一次性 code 不自动重试 |

OpenAPI：[接口定义](../docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-openapi.json)
