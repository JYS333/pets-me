# Service 层

领域接口按业务模块拆分文件，统一使用 `@/utils/request`：

```js
import request from '@/utils/request'

export function fetchFeed(params) {
  return request({ url: '/feed', data: params })
}
```

页面不直接拼接接口地址，也不直接调用 `uni.request`。
