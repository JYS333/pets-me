# MASTER.md — Pets Me 前端结构与复用资产

> 版本：1.2
>
> 更新日期：2026-11-12

## 一、执行协议

1. 编码前先检索本文登记的目录、路由、状态、接口和公共资产。
2. 本文只定义工程结构与复用事实，不定义工作流、技能选择或视觉取值。
3. 新增、合并、替换或废弃公共资产时，在同一次改动中更新本文。
4. 引用资产前必须核对真实路径、导出名称和调用方式。

## 二、工程结构

```text
frontend/
├── AGENTS.md
├── MASTER.md
├── SKILLS.md
├── DESIGN.md
├── PROJECT_STATUS.md
├── .env
├── package.json
├── pnpm-lock.yaml
├── scripts/
│   └── check-components.mjs    # 全量 Vue SFC 静态检查
├── vite.config.js
└── src/
    ├── components/
    │   ├── common/              # pm- 全局公共组件，easycom 自动注册
    │   └── business/            # 跨页面复用的业务组件
    ├── composables/             # 组合式逻辑
    ├── config/                  # 编译期环境配置入口
    ├── constants/               # 跨模块公共常量
    ├── extend/                  # uni 原生能力、路由和全局事件扩展
    ├── pages/                   # 主包页面
    ├── packages/                # 后续业务分包
    ├── service/                 # 按领域拆分的接口方法
    ├── static/                  # 本地静态资源
    ├── store/
    │   └── modules/             # Pinia 领域 store
    ├── style/                   # 主题令牌与全局样式
    ├── utils/                   # 无页面依赖的通用能力
    ├── App.vue
    ├── main.js
    ├── manifest.json
    ├── pages.json
    └── uni.scss
```

目录约束：

- 页面私有组件放 `pages/<page>/components/`，跨页面复用后才进入 `components/`。
- `components/common/` 只放无社区业务语义的通用能力。
- `components/business/` 只放至少两个业务模块共用的组件。
- `service/` 只处理协议、字段归一化和领域动作，不保存页面状态。
- `utils/` 不依赖 Vue 页面、store 或具体业务模块。
- `packages/` 中按业务域建立分包，避免把非首屏页面放入主包。
- 不为尚不存在的业务提前创建空抽象，目录说明文件除外。

## 三、路由

当前路由：

| 名称 | 路径 | 可见性 | 说明 |
| --- | --- | --- | --- |
| `home` | `/pages/home/index` | 首屏 | 基建验证页，业务接入后改造 |

路由规则：

- 所有页面必须在 `src/pages.json` 注册。
- 当前使用自定义导航栏，全局 `navigationStyle` 为 `custom`。
- 当前未配置 tabBar；产品文档确认导航结构前不得自行添加。
- 后续新增页面时同时更新本表、`src/pages.json` 和相关导航入口。
- 未知页面统一回到 `DEFAULT_HOME_PAGE`。
- 页面内跳转统一使用 `uni.$router`，禁止散落拼接跳转逻辑。

## 四、命名规范

| 对象 | 规范 | 示例 |
| --- | --- | --- |
| 页面目录 | kebab-case | `pet-detail` |
| 页面入口 | `index.vue` | `pages/pet-detail/index.vue` |
| 公共组件目录 | `pm-` + kebab-case | `pm-post-card` |
| 组件入口 | `index.vue` | `components/common/pm-button/index.vue` |
| 业务组件目录 | kebab-case | `components/business/post-card` |
| composable | `use` + PascalCase，小驼峰导出 | `useNavbar.js` |
| store 文件 | 领域名小驼峰 | `user.js` |
| store 工厂 | `use` + PascalCase + `Store` | `useUserStore` |
| service 方法 | 动词开头的小驼峰 | `fetchFeed` |
| 普通函数 | 小驼峰 | `formatDate` |
| 常量 | UPPER_SNAKE_CASE | `DEFAULT_HOME_PAGE` |
| 事件 | `domain:action` | `auth:expired` |
| CSS 类 | `pm-block__element--modifier` | `pm-button__icon--loading` |
| CSS 变量 | `--pm-` + kebab-case | `--pm-color-primary` |

命名必须使用有意义的英文单词，禁止无解释缩写。布尔量使用 `is`、`has`、`can` 或 `should` 前缀。

## 五、组件注册

`src/pages.json` 配置：

```json
{
  "easycom": {
    "autoscan": true,
    "custom": {
      "^pm-(.*)": "@/components/common/pm-$1/index.vue"
    }
  }
}
```

因此 `components/common/pm-button/index.vue` 可直接写 `<pm-button />`，不手动注册。

约束：

- 只有 `components/common/pm-*/index.vue` 享受全局 easycom。
- 页面私有组件和业务组件必须显式导入。
- 新增 `pm-*` 组件时必须符合 `DESIGN.md`，并登记到本文资产表。

## 六、公共资产登记

| 类型 | 路径 | 用途 | 使用方式 |
| --- | --- | --- | --- |
| 操作面板 | `src/components/common/pm-action-sheet/index.vue` | 底部操作选项和危险动作入口 | `v-model` 控制，传 `title`、`actions`，监听 `select` |
| 头像 | `src/components/common/pm-avatar/index.vue` | 用户/宠物头像、加载和文字兜底 | 传 `src`、`name`、`size`、`shape` |
| 按钮 | `src/components/common/pm-button/index.vue` | 统一按钮、加载态与重复提交保护 | 传 `variant`、`size`、`loading`、`iconOnly`，危险操作用 `variant="danger"` |
| 空态 | `src/components/common/pm-empty/index.vue` | 统一空态、品牌爪印和动作入口 | 传 `title`、`description`、`compact`，使用默认插槽放动作 |
| 图片 | `src/components/common/pm-image/index.vue` | 懒加载、比例容器、骨架、失败和重试 | 传 `src`、`width`、`height`、`radius`、`mode`、`retryable` |
| 输入 | `src/components/common/pm-input/index.vue` | 单行/多行输入、标签、错误和清除 | `v-model` 控制，传 `label`、`error`、`textarea`、`clearable` |
| Loading | `src/components/common/pm-loading/index.vue` | 页面级或内联加载指示 | 传 `visible`、`text`、`fullscreen`、`size` |
| 加载更多 | `src/components/common/pm-load-more/index.vue` | 信息流分页的加载、失败和到底状态 | 传 `status`，监听 `retry` |
| Modal | `src/components/common/pm-modal/index.vue` | 确认类双按钮弹窗和异步提交 | `v-model` 控制，传 `danger`、`loading`，监听 `confirm`、`cancel` |
| Navbar | `src/components/common/pm-navbar/index.vue` | 自定义导航栏和状态栏适配 | 传 `title`，按需关闭 `show-back`，使用命名插槽 |
| Popup | `src/components/common/pm-popup/index.vue` | 底部或居中浮层容器 | `v-model` 控制，传 `title`、`mode`、`closeable`、`maxHeight` |
| 搜索 | `src/components/common/pm-search-bar/index.vue` | 统一搜索输入、清除和键盘搜索 | `v-model` 控制，监听 `search`、`clear` |
| Skeleton | `src/components/common/pm-skeleton/index.vue` | 内容占位和异步加载骨架 | 传 `width`、`height`、`radius`、`animated` |
| Tabs | `src/components/common/pm-tabs/index.vue` | 横向分类、筛选和计数 | `v-model` 控制，传 `items`，监听 `change` |
| 标签 | `src/components/common/pm-tag/index.vue` | 状态、分类和轻量元信息 | 传 `label`、`tone`、`variant`、`size`、`dot` |

复用约束：

- 先扩展现有组件受控能力，不为少量视觉差异复制整套组件。
- 修改公共组件 props 或事件前搜索全部调用方。
- 无业务语义的交互基础能力进入 `components/common/`。
- 帖子卡片、宠物资料卡、评论项等社区语义组件进入 `components/business/`。

暂不提前创建：

- `pm-image-uploader`：需要发布流程、文件限制和上传接口契约。
- 帖子卡片、评论输入、宠物资料卡：属于业务组件，需要产品和接口文档。
- 视频播放器和媒体查看器：需要内容规格、封面策略和审核要求。

## 七、状态边界

| 状态 | 归属 |
| --- | --- |
| 启动参数 | `useAppStore.launchOptions` |
| 登录 Token、当前用户资料 | `useUserStore` |
| 页面筛选、输入、弹窗开关 | 页面或页面组件局部状态 |
| 草稿、临时图片和进行中上传 | 页面或对应 composable |
| 多个页面共享的社区领域状态 | 对应领域 store |
| 接口服务端缓存 | service 层或明确命名的 store，不复制多份 |

约束：

- store 只保存跨页面共享或需要显式恢复的状态。
- Token 和用户资料的持久化统一经过 `src/utils/storage.js`。
- `pinia-plugin-persistedstate` 仅用于非敏感、可恢复的跨页面状态。
- 页面卸载时清理定时器、监听器、上传任务和临时资源。
- 后端响应不得原样复制到多个 store。

## 八、全局扩展

| 能力 | 入口 | 约定 |
| --- | --- | --- |
| Toast | `uni.$showToast(title, duration)` | 统一无图标提示 |
| Modal | `uni.$showModal(options)` | 原生确认弹窗 |
| Loading | `uni.$showLoading()` / `uni.$hideLoading()` | 并发计数，自动超时 |
| DOM 查询 | `uni.$queryDomRect(selector, context)` | 返回 Promise |
| 路由 | `uni.$router` | `navigateTo`、`redirectTo`、`reLaunch`、`switchTab`、`navigateBack`、`returnHome` |
| 鉴权失效 | `APP_EVENTS.AUTH_EXPIRED` | 请求层发事件，`installAuthEvents` 清理用户会话 |

`src/main.js` 负责安装原生扩展和路由，`src/App.vue` 负责安装鉴权事件及启动参数写入。

## 九、请求与接口层

请求入口：`src/utils/request.js`。

```js
request({
  url: '/path',
  method: 'GET',
  data: {},
  header: {},
  timeout: 15000,
  loading: false,
  auth: true,
})
```

请求层职责：

- 拼接 `Config.apiBaseUrl`。
- 注入 `Bearer Token`。
- 处理超时、HTTP 错误和网络失败。
- HTTP 401 时发送 `APP_EVENTS.AUTH_EXPIRED`。
- 默认返回 `response.data`，不猜测业务包装。
- 统一抛出 `RequestError`，包含 `statusCode`、`response` 或原始 `cause`。

领域接口约束：

- 文件放在 `src/service/<domain>.js`。
- 页面只调用 service 方法；service 调用 `request`，页面不直接调用 `request`。
- 业务响应码、分页包装和空数据归一化留在 service 层。
- 接口契约确定前，`VITE_API_BASE_URL` 保持为空，不创建猜测性接口。
- 文件上传能力接入时先扩展统一请求层，再供 service 使用。

## 十、环境与配置

环境读取链路：

```text
.env* → vite.config.js → __APP_CONFIG__ → src/config/index.js → Config
```

当前配置：

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_ID` | 微信小程序 AppID |
| `VITE_APP_NAME` | 应用名称 |
| `VITE_API_BASE_URL` | 后端 API 根地址；当前为空，域名确定后再配置 |
| `VITE_REQUEST_TIMEOUT` | 请求超时，单位毫秒 |

约定：

- 业务代码只从 `@/config` 读取配置。
- 当前不建立本地 API 环境文件；本地开发默认使用 Mock。
- 测试和生产域名就绪后，只增加测试、生产对应配置，不增加预发环境。
- 新增配置时同步更新 `.env`、`vite.config.js`、`shims-uni.d.ts` 和 `src/config/index.js`。
- AppID 同时存在于 `.env` 与 `src/manifest.json`，更换 AppID 时必须同步修改两处。
- `.env.local` 和 `.env.*.local` 不提交。
- 任何密钥不得放入 `VITE_*` 变量，`VITE_*` 会进入客户端构建产物。

## 十一、样式与资源

- 主题入口：`src/style/theme.scss`。
- 全局样式入口：`src/style/index.scss`，由 `App.vue` 引入。
- `src/uni.scss` 不承担运行时样式，只保留 UniApp 注入说明。
- 页面和组件样式默认使用 `<style lang="scss" scoped>`。
- 颜色、字体、间距、圆角、动效和层级优先使用 `DESIGN.md` 登记的 CSS 变量。
- 本地图片放 `src/static/`；需要构建处理的资源按实际能力放入 `src/static/`。
- 外部图片必须来自明确业务域名，不依赖公共 CDN。
- 禁止用 `!important` 覆盖公共组件，除非写明不可替代原因和影响范围。

## 十二、资产变更清单

- [ ] 已搜索现有页面、组件、composable、store 和 service。
- [ ] 已确认资产层级、名称、依赖方向和生命周期。
- [ ] 已检查全部调用方。
- [ ] 已验证加载、空、失败和清理路径。
- [ ] 已更新本文资产登记。
- [ ] 涉及视觉时已遵循 `DESIGN.md`。
- [ ] `pnpm build` 通过。
