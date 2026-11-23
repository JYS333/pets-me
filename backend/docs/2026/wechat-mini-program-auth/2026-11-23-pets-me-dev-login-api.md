# Pets Me 联调专用登录（跳过微信 code）

> 文档类型：backend-impl
>
> 契约状态：in_review（根目录 `BACKEND_API_CONTRACT_DRAFT.md` v0.20 §5.1.1）
>
> 实现状态：implemented
>
> 生效状态：active（仅联调/测试环境；生产保持关闭）
>
> 更新日期：2026-11-23
>
> 负责人：后端
>
> 替代关系：无

## 一、目的与边界

小程序正式登录必须先拿微信 `wx.login` 的 code，再用 `jscode2session` 换 `openid`。这条链路在
Postman/curl 这类工具里无法直接构造，联调时只能依赖微信开发者工具，效率低且无法自动化。

本接口用调用方给出的 `openid`（可选 `unionid`）替代微信 code，走**同一条**账号查建与 Token 签发逻辑，
让工具侧可以直接拿到小程序 Token 调其它接口。

边界：

- 只用于接口联调与自动化验证，不是小程序正式登录入口，**生产环境必须保持关闭**。
- 不做手机号校验、不做微信资料采集；注册（绑定手机号）仍走 `POST /auth/register`。
- 不返回 `session_key`；`openid`/`unionid` 只在联调响应中出现，正式登录链路仍不返回。

## 二、配置开关

`ruoyi-front` 的 `application.yml`：

```yaml
front:
  dev-login:
    enabled: ${RUOYI_FRONT_DEV_LOGIN_ENABLED:false}
    secret: ${RUOYI_FRONT_DEV_LOGIN_SECRET:}
    app-id: ${WECHAT_MINI_APP_ID:}
    allow-create: ${RUOYI_FRONT_DEV_LOGIN_ALLOW_CREATE:true}
  rate-limit:
    limits:
      dev-login: ${RUOYI_FRONT_RATE_LIMIT_DEV_LOGIN:60}
```

| 变量 | 默认 | 说明 |
| --- | --- | --- |
| `RUOYI_FRONT_DEV_LOGIN_ENABLED` | `false` | 入口总开关；`false` 时统一 403/`1206` |
| `RUOYI_FRONT_DEV_LOGIN_SECRET` | 空 | 必需；为空时即使 `enabled=true` 也一律拒绝，避免「只开开关就裸奔」 |
| `WECHAT_MINI_APP_ID` | 空 | 账号归属 AppID，请求体 `appId` 可覆盖 |
| `RUOYI_FRONT_DEV_LOGIN_ALLOW_CREATE` | `true` | `false` 时只允许登录已存在账号 |
| `RUOYI_FRONT_RATE_LIMIT_DEV_LOGIN` | `60` | 每 IP 每分钟调用上限（独立计数，不占用正式登录配额） |

## 三、接口

`POST /api/v1/auth/dev/login`，匿名（安全过滤器放行，实际由密钥闸门控制）。

请求头 `X-Dev-Login-Secret: <RUOYI_FRONT_DEV_LOGIN_SECRET 的值>`。

请求体：

| 字段 | 类型 | 必填 | 约束 |
| --- | --- | --- | --- |
| `openid` | string | 是 | `^[A-Za-z0-9_-]{4,64}$` |
| `unionid` | string | 否 | 空串或同上规则 |
| `appId` | string | 否 | ≤64；留空取服务端配置 |

成功响应（HTTP 200）：

```json
{
  "code": 0,
  "msg": "success",
  "data": {
    "token": "<JWT>",
    "tokenType": "Bearer",
    "expiresIn": 604800,
    "expiresAt": "2026-11-30T12:00:00+08:00",
    "userId": "2",
    "appId": "wx1913441095e6ca44",
    "openid": "devlogin-openid-0001",
    "unionid": "devlogin-unionid-0001",
    "created": true
  }
}
```

同时回写响应头 `Authorization: Bearer <JWT>` 与 `EXPIRES-IN: <秒>`，与 `POST /auth/token` 一致。

失败响应：

| 场景 | HTTP | `code` | `msg` |
| --- | --- | --- | --- |
| 入口未开启 | 403 | `1206` | 联调登录入口未开启 |
| 未配置密钥 | 403 | `1206` | 联调登录未配置密钥，已拒绝 |
| 密钥不匹配 | 403 | `1206` | 联调登录密钥不正确 |
| `openid` 格式不合规 | 400 | `1001` | 请求参数错误 |
| 禁止建号且账号不存在 | 404 | `1001` | 该 openid 尚未注册，联调入口已禁止自动建号 |
| 账号被禁用 | 403 | `1003` | 账号已被禁用 |
| 同一 IP 超限 | 429 | `1004` | 操作过于频繁 |

## 四、identity 落库

与微信登录完全一致：

| 表/列 | 内容 |
| --- | --- |
| `pm_user.app_id` | 请求体 `appId` 或服务端配置 |
| `pm_user.openid` | 请求体 `openid`，唯一键 `(app_id, openid)` |
| `pm_user.unionid` | 请求体 `unionid`；本地已有值时**不覆盖**，仅 `WARN` 记录 |
| `pm_user.last_login_at` | 每次调用刷新 |
| `pm_user_profile` | 首次登录懒创建（默认昵称、公开用户号等） |

管理端「用户管理」列表与详情已展示 `appId / openid / unionid`，便于把联调账号对回具体用户；
这三列不进入 Excel 导出，也不进入小程序任何响应。

## 五、联调步骤

```bash
BASE=http://60.205.106.113:8081/api/v1
SECRET=<RUOYI_FRONT_DEV_LOGIN_SECRET>

# 1) 取 Token
TOKEN=$(curl -sS -X POST "$BASE/auth/dev/login" \
  -H 'Content-Type: application/json' \
  -H "X-Dev-Login-Secret: $SECRET" \
  -d '{"openid":"devlogin-openid-0001","unionid":"devlogin-unionid-0001"}' \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["data"]["token"])')

# 2) 用 Token 调需要登录的接口
curl -sS "$BASE/users/me" -H "Authorization: Bearer $TOKEN"
curl -sS "$BASE/community/posts/mine?page=1&pageSize=10" -H "Authorization: Bearer $TOKEN"
```

绑定手机号（注册）仍走原有白名单流程，手机号必须在 `pm_phone_whitelist` 中：

```bash
curl -sS -X POST "$BASE/auth/register" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"phone":"13800000000","nickname":"联调账号","gender":1,"city":"北京"}'
```

## 六、验证

- `DevLoginIntegrationTest`（3 例）：新建账号并落 `openid/unionid`、重复登录复用账号且不覆盖 `unionid`、
  缺密钥/错密钥返回 403 `1206`、非法 `openid` 返回 400 `1001`。
- `DevLoginDisabledIntegrationTest`（1 例）：无任何配置时默认关闭，返回 403 `1206`。
- 本地需 MySQL/Redis；连接参数见 `application.yml`，日志目录用 `LOG_PATH` 覆盖（默认 `/logs`）。

## 七、体检项（红线区影响）

认证链属于红线区，本接口的三条约束必须在评审中确认：

1. 默认关闭且必须配置密钥，密钥只来自环境变量，不写进仓库。
2. `FrontSecurityConfig` 只放行 `POST /api/v1/auth/dev/login` 本身，其它 `/api/v1/**` 仍需 Token。
3. 关闭时错误码固定 `1206`，不区分「账号是否存在」，避免被当作账号探测入口。
