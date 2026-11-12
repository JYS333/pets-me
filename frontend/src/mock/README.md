# Mock 数据层

Mock 按领域放在 `modules/`，由 `config.js` 中的方法级开关控制。服务层只通过
`isMockEnabled()` 判断，不在页面中直接引用 Mock。

当前方法：

| 方法 | 模块 | 状态 |
| --- | --- | --- |
| `auth.login` | `modules/auth.js` | Mock |
| `auth.verify` | `modules/auth.js` | Mock |
| `auth.profile` | `modules/auth.js` | Mock |
| `media.upload` | `modules/media.js` | Mock |

开发场景：

- `default`：正常数据。
- `empty`：空数据。
- `error`：业务失败。
- `slow`：慢请求。
- `unauthorized`：登录失效。

通过 `setMockScenario()` 切换场景。真实接口完成后，将对应 `MOCK_METHODS` 值改为
`false`，并在 service 中接入真实请求。
