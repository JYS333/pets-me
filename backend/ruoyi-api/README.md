# ruoyi-api

外部接口适配库，当前用于微信小程序开放平台。模块不提供启动入口。

## 实现

- HTTP 框架：Forest 1.8.0
- Spring Boot 3 AutoConfiguration
- 微信 `jscode2session`
- 微信 `stable_token`
- 微信 `getuserphonenumber`
- Redis Access Token 缓存和刷新锁
- 稳定的本地异常码和脱敏日志

## 依赖方向

```text
ruoyi-front -> ruoyi-api
```

`ruoyi-api` 不依赖 `ruoyi-front`、`ruoyi-admin` 或 `ruoyi-system`。

## Forest 选择

本次是固定公网微信 API，不涉及 Spring Cloud 服务发现、负载均衡和微服务契约，因此使用 Forest。OpenFeign 更适合已经完整使用 Spring Cloud 的项目；当前项目引入 OpenFeign 会额外引入整套 Spring Cloud 兼容约束。

## 关键约束

- 一次性 code 请求不自动重试。
- Forest 请求/响应日志关闭。
- AppSecret、Access Token、`session_key`、code 和手机号不写日志。
- Access Token 按 AppID 缓存，刷新使用 Redis 分布式锁。
- 收到 Access Token 失效错误时最多刷新一次。

配置由宿主应用 `ruoyi-front` 提供，前缀为 `wechat.miniprogram`。
