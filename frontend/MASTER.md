# MASTER.md — Pets Me 前端结构与复用资产

> 版本：1.8
>
> 更新日期：2026-11-13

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
├── review-artifacts/          # H5 和页面视觉审查截图
├── scripts/
│   ├── check-components.mjs    # 全量 Vue SFC 静态检查
│   ├── check-mocks.mjs         # Mock 核心流程
│   ├── check-layout.mjs        # 混排布局
│   ├── check-routes.mjs        # 路由引用完整性
│   └── check-files.mjs         # 单文件行数门禁
├── vite.config.js
└── src/
    ├── components/
    │   ├── common/              # pm- 全局公共组件，easycom 自动注册
    │   └── business/            # 跨页面复用的业务组件
    ├── composables/             # 组合式逻辑
    ├── config/                  # 编译期环境配置入口
    ├── constants/               # 跨模块公共常量
    ├── custom-tab-bar/          # 微信原生自定义 TabBar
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
| `community` | `/pages/community/index` | Tab | 帖子/投票双内容流、搜索、筛选和悬浮发布 |
| `mine` | `/pages/mine/index` | Tab | 用户资料、宠物卡片和个人入口 |

分包路由：

| 分包 | 路径 | 说明 |
| --- | --- | --- |
| 社区 | `/packages/community/pages/search/index` | 搜索社区内容 |
| 社区 | `/packages/community/pages/post-detail/index` | 晒图帖详情与点赞 |
| 社区 | `/packages/community/pages/vote-detail/index` | 投票、结果和理由 |
| 发布 | `/packages/compose/pages/post/index` | 发布晒图帖 |
| 发布 | `/packages/compose/pages/vote/index` | 发起投票 |
| 宠物 | `/packages/pet/pages/detail/index` | 个宠空间 |
| 宠物 | `/packages/pet/pages/wall/index` | 照片墙管理与公开浏览 |
| 宠物 | `/packages/pet/pages/edit/index` | 添加或编辑宠物档案 |
| 宠物 | `/packages/pet/pages/care/index` | 疫苗与驱虫记录 |
| 宠物 | `/packages/pet/pages/timeline/index` | 时间轴 |
| 宠物 | `/packages/pet/pages/milestones/index` | 大事年表 |
| 宠物 | `/packages/pet/pages/card/index` | Canvas 分享名片 |
| 个人 | `/packages/profile/pages/posts/index` | 我的帖子 |
| 个人 | `/packages/profile/pages/votes/index` | 我的投票 |
| 个人 | `/packages/profile/pages/user/index` | 个人公开主页 |
| 个人 | `/packages/profile/pages/settings/index` | 设置、清缓存和退出登录 |
| 消息 | `/packages/message/pages/index/index` | 互动、服务和系统消息 |
路由规则：

- 所有页面必须在 `src/pages.json` 注册。
- 当前使用自定义导航栏，全局 `navigationStyle` 为 `custom`。
- TabBar 使用 `custom: true`，实际视觉和交互由 `src/custom-tab-bar/` 自研实现。
- 当前只有“社区”和“我的”两个 Tab；社区页右下角提供悬浮发布入口，不占用 Tab 位。
- Tab 页面根节点使用 `pm-tab-page`，为固定 TabBar 和安全区预留空间。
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
| 筛选面板 | `src/components/common/pm-filter-sheet/index.vue` | 统一收纳分类、排序和扩展条件 | 用 `v-model` 控制显示，传 `groups`、`value`，监听 `confirm` |
| 图片 | `src/components/common/pm-image/index.vue` | 懒加载、比例容器、骨架、失败和重试 | 传 `src`、`width`、`height`、`radius`、`mode`、`retryable` |
| 输入 | `src/components/common/pm-input/index.vue` | 单行/多行输入、标签、错误和清除 | `v-model` 控制，传 `label`、`error`、`textarea`、`clearable`、`variant`；发布长文用 `plain` |
| 图标 | `src/components/common/pm-icon/index.vue` | 单色 SVG 图标渲染、统一染色和方向复用 | 传 `name`、`size`、`color`、`rotate`；图标文件放 `src/static/icons/<name>.svg` |
| Footer | `src/components/common/pm-footer/index.vue` | 页面固定操作区与等高占位 | 默认插槽放操作；页面不得覆写尺寸、定位和安全区 |
| Loading | `src/components/common/pm-loading/index.vue` | 页面级或内联加载指示 | 传 `visible`、`text`、`fullscreen`、`size` |
| 加载更多 | `src/components/common/pm-load-more/index.vue` | 信息流分页的加载、失败和到底状态 | 传 `status`，监听 `retry` |
| Modal | `src/components/common/pm-modal/index.vue` | 确认类双按钮弹窗和异步提交 | `v-model` 控制，传 `danger`、`loading`，监听 `confirm`、`cancel` |
| Navbar | `src/components/common/pm-navbar/index.vue` | 自定义导航栏、状态栏与胶囊避让 | 传 `title`、`align`（默认 `start`），按需关闭 `show-back`；传 `intercept-back` 后监听 `back` 接管返回 |
| Popup | `src/components/common/pm-popup/index.vue` | 底部或居中浮层容器 | `v-model` 控制，传 `title`、`mode`、`closeable`、`maxHeight` |
| 搜索 | `src/components/common/pm-search-bar/index.vue` | 统一搜索输入、清除和键盘搜索 | `v-model` 控制，监听 `search`、`clear` |
| Skeleton | `src/components/common/pm-skeleton/index.vue` | 内容占位和异步加载骨架 | 传 `width`、`height`、`radius`、`animated` |
| 开关 | `src/components/common/pm-switch/index.vue` | 布尔状态切换 | `v-model` 控制，传 `disabled` |
| Tabs | `src/components/common/pm-tabs/index.vue` | 横向分类、筛选和计数 | `v-model` 控制，传 `items`，监听 `change` |
| 标签 | `src/components/common/pm-tag/index.vue` | 状态、分类和轻量元信息 | 传 `label`、`tone`、`variant`、`size`、`dot` |
| 应用壳 | `src/components/business/app-shell/index.vue` | 页面内容容器和全局登录半屏 | 页面根节点包裹内容，不需要显式传参 |
| 登录半屏 | `src/components/business/auth-login-sheet/index.vue` | 登录引导和暂不登录动作 | `v-model` 控制，监听 `login` |
| 晒图卡 | `src/components/business/feed-post-card/index.vue` | Feed 双列晒图卡与点赞 | 传 `item`，监听 `open`、`like` |
| 投票卡 | `src/components/business/feed-vote-card/index.vue` | Feed 通栏投票概览 | 传 `item`，监听 `open` |
| 图片选择 | `src/components/business/image-picker/index.vue` | 选图、压缩、预览和删除 | `v-model` 控制，传 `max`、`disabled` |
| 宠物照片墙 | `src/components/business/pet-photo-wall/index.vue` | 个宠空间和照片墙页的错落照片布局 | 传 `photos`、`managing`、`coverId`，监听 `preview`、`manage` |
| 虚拟列表 | `src/components/business/virtual-feed/index.vue` | 双列、通栏或混合虚拟渲染 | 传 `items`、`height`、`layoutMode`，监听 `load-more`、`refresh`、`scroll` |
| 自定义 TabBar | `src/custom-tab-bar/` | 双入口底栏与选中态同步 | 由 `pages.json` 的 custom TabBar 自动加载；不承载发布按钮 |
| Tab 选中同步 | `src/composables/useTabbar.js` | Tab 页面显示时同步 TabBar 选中态 | Tab 页面调用 `useTabbar()` |
| 分享参数 | `src/utils/share.js` | 解析 query/scene、生成站内分享路径 | `parseQueryString`、`parseScene`、`createSharePath` |

全局固定组件契约：

| 组件 | 状态 | 职责 | 约束 |
| --- | --- | --- | --- |
| `pm-footer` | 已实现 | 页面固定操作 Footer | 属于 `components/common/`；负责固定定位、占位、内容布局和全局样式类；页面只通过默认插槽放操作 |

`pm-icon` 契约：

- SVG 文件按 `src/static/icons/<name>.svg` 命名，组件通过文件名自动加载，不维护第二份注册表。
- 组件负责将 SVG 转为 CSS mask，使用 `background-color` 染色；仅支持单色结构和透明背景。
- 数字 `size` 按 `rpx` 解释，默认 `40`；`color` 默认继承 `currentColor`；`rotate` 支持角度数字或 CSS 角度字符串。
- 图标只提供装饰语义时不传 `aria-label`；独立表达信息时传入可读标签。
- 图标样式和可访问性要求由 `DESIGN.md` 唯一约束。

`pm-footer` 契约：

- 所有页面级固定操作 Footer 必须迁移到该组件。
- 页面不得自行声明 Footer 高度、内边距、定位、边框、阴影或安全区。
- 组件默认固定在底部，并向页面提供等高占位能力，避免内容被遮挡。
- 页面只传入操作内容，不传尺寸类覆盖参数。
- 视觉尺寸与安全区规则由 `DESIGN.md` 唯一约束。

`pm-filter-sheet` 契约（已实现）：

- 页面只保留一个紧凑筛选入口，不直接展开全部分类和排序控件。
- 组件接收结构化筛选分组、当前值和已选数量。
- 组件负责底部面板、选项状态、重置和确认动作。
- 页面负责业务字段映射和结果加载，不复制筛选面板视觉。
- 视觉尺寸、选项样式和动效由 `DESIGN.md` 唯一约束。

复用约束：

- 先扩展现有组件受控能力，不为少量视觉差异复制整套组件。
- 修改公共组件 props 或事件前搜索全部调用方。
- 无业务语义的交互基础能力进入 `components/common/`。
- 帖子卡片、宠物资料卡、评论项等社区语义组件进入 `components/business/`。

暂不提前创建：

- 评论输入：一期明确不做评论区。
- 举报面板：一期暂缓。
- 视频播放器和媒体查看器：一期明确不做视频。
- 个宠空间照片墙与照片管理：已实现，复用 `pet-photo-wall`。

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
| 登录成功/失败/取消 | `AUTH_LOGIN_SUCCESS` 等事件 | 请求层据此重放或释放 401 请求 |
| Feed 变更 | `APP_EVENTS.FEED_CHANGED` | 点赞、投票或隐藏后刷新 Feed |
| 宠物变更 | `APP_EVENTS.PET_CHANGED` | 保存档案或形象后刷新宠物信息 |

`src/main.js` 负责安装原生扩展和路由，`src/App.vue` 负责安装鉴权事件及启动参数写入。

全局 composable：

| 路径 | 职责 |
| --- | --- |
| `src/composables/useNavbar.js` | 状态栏、胶囊与导航高度 |
| `src/composables/useTabbar.js` | 自定义 TabBar 选中态同步 |
| `src/composables/useAuthGuard.js` | 写操作前等待登录完成 |
| `src/composables/usePageShare.js` | 页面分享配置注册 |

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
- HTTP 401 时挂起请求、发送 `APP_EVENTS.AUTH_EXPIRED`，登录成功后只重放一次。
- 默认返回 `response.data`，不猜测业务包装。
- 统一抛出 `RequestError`，包含 `statusCode`、`response` 或原始 `cause`。
- 文件上传通过 `uploadFile()` 统一封装。

领域接口约束：

- 文件放在 `src/service/<domain>.js`。
- 页面只调用 service 方法；service 调用 `request`，页面不直接调用 `request`。
- 业务响应码、分页包装和空数据归一化留在 service 层。
- 接口契约确定前，`VITE_API_BASE_URL` 保持为空，不创建猜测性接口。
- 文件上传能力接入时先扩展统一请求层，再供 service 使用。

当前 service：

| 模块 | 职责 |
| --- | --- |
| `src/service/auth.js` | 登录、会话校验和当前用户 |
| `src/service/community.js` | Feed（帖子/投票内容类型）、帖子、点赞、隐藏投票和发布 |
| `src/service/vote.js` | 投票详情、提交、理由和我的投票 |
| `src/service/pet.js` | 宠物、健康记录、时间轴和大事年表 |
| `src/service/profile.js` | 个人公开主页及用户公开内容 |
| `src/service/media.js` | 图片上传 |
| `src/service/message.js` | 消息列表与已读 |

## 十、Mock 层

| 路径 | 职责 |
| --- | --- |
| `src/mock/config.js` | 方法级 Mock 开关 |
| `src/mock/helpers.js` | 延迟、场景和错误模拟 |
| `src/mock/modules/` | 按领域组织的 Mock 数据 |

宠物 Mock 进一步拆分为 `pet.js`、`petProfiles.js` 和 `petActivity.js`；公开主页数据位于 `profile.js`。

约束：

- 页面不得直接引用 `src/mock/`，只能通过 service。
- 真实接口接入后把对应 `MOCK_METHODS` 改为 `false`。
- Mock 响应必须保持与后端契约相同的层级、分页和状态字段。

## 十一、环境与配置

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

视觉审查：

- H5 仅用于浏览器布局和交互复核，不是产品发布目标。
- H5 不承担像素级视觉验收，不作为 rpx 换算、原生 TabBar 或微信 API 行为的最终依据。
- 启动命令：`pnpm dev:h5`。
- 构建命令：`pnpm build:h5`。
- H5 不支持微信自定义 TabBar 的原生效果，相关页面必须在微信开发者工具复核。
- 当前截图归档在 `review-artifacts/2026-11-12/`。

## 十二、样式与资源

- 主题入口：`src/style/theme.scss`。
- 全局样式入口：`src/style/index.scss`，由 `App.vue` 引入。
- `src/uni.scss` 不承担运行时样式，只保留 UniApp 注入说明。
- 页面和组件样式默认使用 `<style lang="scss" scoped>`。
- 颜色、字体、间距、圆角、动效和层级优先使用 `DESIGN.md` 登记的 CSS 变量。
- 本地图片放 `src/static/`；需要构建处理的资源按实际能力放入 `src/static/`。
- 外部图片必须来自明确业务域名，不依赖公共 CDN。
- 禁止用 `!important` 覆盖公共组件，除非写明不可替代原因和影响范围。

通用能力：

| 路径 | 职责 |
| --- | --- |
| `src/utils/font.js` | Gothic、Gothic Bold、Lingxin 的 CDN 加载与缓存 |
| `src/utils/media.js` | 选图、尺寸压缩和上传前准备 |
| `src/utils/share.js` | query/scene 解析与分享路径生成 |
| `src/utils/subscribe.js` | 订阅消息授权封装 |
| `src/config/subscriptions.js` | 订阅消息模板 ID 登记 |
| `src/static/images/default-avatar.png` | 默认用户头像 |
| `src/static/images/mock-*.jpg` | 个宠空间和社区 Mock 宠物照片 |
| `src/static/icons/` | 单色 SVG 公共图标；文件和用法见目录内 `README.md` |

## 十三、资产变更清单

- [ ] 已搜索现有页面、组件、composable、store 和 service。
- [ ] 已确认资产层级、名称、依赖方向和生命周期。
- [ ] 已检查全部调用方。
- [ ] 已验证加载、空、失败和清理路径。
- [ ] 已更新本文资产登记。
- [ ] 涉及视觉时已遵循 `DESIGN.md`。
- [ ] `pnpm check:foundation` 通过。
