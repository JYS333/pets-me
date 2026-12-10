# MASTER.md — Pets Me 前端结构与复用资产

> 版本：1.18
>
> 更新日期：2026-11-20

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
├── docs/
│   └── archive/               # 历史状态和旧验收记录，按需读取
├── .env
├── package.json
├── pnpm-lock.yaml
├── scripts/
│   ├── check-components.mjs    # 全量 Vue SFC 静态检查
│   ├── asset-loader.mjs        # Node Mock 检查的图片模块映射
│   ├── register-asset-loader.mjs # 注册图片模块映射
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
    ├── static/                  # 页面本地静态资源与公共图标
    ├── mock/
    │   ├── images/              # Mock 专用图片
    │   ├── modules/             # 按领域组织的 Mock 数据
    │   └── imageAssets.js       # Mock 图片导入表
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
| `community` | `/pages/community/index` | Tab | 帖子/投票双内容流、搜索、筛选和全屏创作层 |
| `mine` | `/pages/mine/index` | Tab | 用户资料、宠物卡片和个人入口 |

分包路由：

| 分包 | 路径 | 说明 |
| --- | --- | --- |
| 社区 | `/packages/community/pages/search/index` | 搜索日常、投票或用户 |
| 社区 | `/packages/community/pages/ranking/index` | 已结算宠物人气周榜/月榜、一级分类筛选和本人上榜轮播 |
| 社区 | `/packages/community/pages/post-detail/index` | 晒图帖详情、导航作者关注与点赞 |
| 社区 | `/packages/community/pages/vote-detail/index` | 投票、结果和理由 |
| 发布 | `/packages/compose/pages/post/index` | 发布晒图帖 |
| 发布 | `/packages/compose/pages/vote/index` | 发起投票 |
| 宠物 | `/packages/pet/pages/detail/index` | 个宠空间 |
| 宠物 | `/packages/pet/pages/wall/index` | 17 套照片墙模板编辑、单图切割和保存 |
| 宠物 | `/packages/pet/pages/edit/index` | 添加或编辑宠物档案 |
| 宠物 | `/packages/pet/pages/care/index` | 健康管理与照顾记录 |
| 宠物 | `/packages/pet/pages/timeline/index` | 时间线读写和可见性切换 |
| 宠物 | `/packages/pet/pages/co-care/index` | 主副养护人、邀请、移除、退出和权限说明 |
| 宠物 | `/packages/pet/pages/card/index` | Canvas 分享名片 |
| 宠物 | `/packages/pet/pages/mbti/index` | 猫狗专属 MBTI 答题、平局决胜与结果上传 |
| 宠物 | `/packages/pet/pages/mbti-result/index` | 性格画像、四维百分比与历史结果 |
| 个人 | `/packages/profile/pages/posts/index` | 我的帖子、双列瀑布流与长按删除 |
| 个人 | `/packages/profile/pages/votes/index` | 我的投票、发布/参与双 Tab、右侧“去发布”入口、纵向列表与发布记录长按删除 |
| 个人 | `/packages/profile/pages/following/index` | 我的关注、分页人员列表和公开主页入口 |
| 个人 | `/packages/profile/pages/audit-result/index` | 帖子/投票审核状态、驳回原因、修改重提和已发布内容入口 |
| 个人 | `/packages/profile/pages/user/index` | 个人公开主页 |
| 个人 | `/packages/profile/pages/edit/index` | 用户资料编辑 |
| 个人 | `/packages/profile/pages/settings/index` | 设置、清缓存与后台协议列表入口 |
| 个人 | `/packages/profile/pages/policy/index` | 按稳定关键字直接读取后台协议富文本 |
| 消息 | `/packages/message/pages/index/index` | 互动和系统消息 |
路由规则：

- 所有页面必须在 `src/pages.json` 注册。
- 当前使用自定义导航栏，全局 `navigationStyle` 为 `custom`。
- TabBar 使用 `custom: true`，实际视觉和交互由 `src/custom-tab-bar/` 自研实现。
- 当前只有“社区”和“我的”两个 Tab；所有 Tab 页的 TabBar 最右侧均有独立发布动作位，不参与 Tab 选中。
- Tab 页面根节点使用 `pm-tab-page`，为固定 TabBar 和安全区预留空间。
- 后续新增页面时同时更新本表、`src/pages.json` 和相关导航入口。
- 未知页面统一回到 `DEFAULT_HOME_PAGE`；目标为 Tab 页时优先使用 `switchTab`，失败后再用 `reLaunch` 兜底。
- 页面内跳转统一使用 `uni.$router`，禁止散落拼接跳转逻辑。
- `preloadRule` 在社区首页预加载社区、宠物、个人和发布分包；在“我的”页预加载个人、宠物、消息、发布和社区分包，网络条件为 `all`。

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
- 自定义组件内部依赖 `width/height: 100%` 填充时，调用方必须为组件宿主设置明确宽高，避免微信端百分比尺寸断链。

## 六、公共资产登记

| 类型 | 路径 | 用途 | 使用方式 |
| --- | --- | --- | --- |
| 操作面板 | `src/components/common/pm-action-sheet/index.vue` | 底部操作选项和危险动作入口 | `v-model` 控制，传 `title`、`actions`，监听 `select`；动作支持 `icon`、`rotate`、`tone`、`openType` |
| 头像 | `src/components/common/pm-avatar/index.vue` | 用户/宠物头像、爪印默认态和加载失败兜底 | 传 `src`、`name`、`size`、`shape` |
| 品牌字标 | `src/components/common/pm-brand/index.vue` | 首页导航和登录场景的 `Pets Me.` 文字品牌 | 传 `size`，默认 `42rpx`；文字黑色、句点使用当前主题主色 |
| 按钮 | `src/components/common/pm-button/index.vue` | 统一按钮、前置图标、加载态与重复提交保护 | 传 `variant`、`size`、`icon`、`iconSize`、`iconRotate`、`loading`、`iconOnly`、`pill`、`openType`；支持转发 `getphonenumber` 事件；加载时前置图标原位替换为 Spinner 并禁用；紧凑胶囊用 `size="compact"`，危险操作用 `variant="danger"`，导航图标用 `variant="bare"` |
| 空态 | `src/components/common/pm-empty/index.vue` | 统一无装饰图标的空态、花漾标题和动作入口 | 传 `title`、`description`、`compact`，使用默认插槽放动作 |
| 筛选面板 | `src/components/common/pm-filter-sheet/index.vue` | 统一收纳分类、排序和扩展条件 | 用 `v-model` 控制显示，传 `groups`、`value`，监听 `confirm` |
| 图片 | `src/components/common/pm-image/index.vue` | 懒加载、比例容器、骨架和失败占位 | 传 `src`、`width`、`height`、`radius`、`mode`、`transparent`；失败时只显示简洁占位，不提供重试 |
| 输入 | `src/components/common/pm-input/index.vue` | 单行/多行输入、标签、错误和清除 | `v-model` 控制，传 `label`、`error`、`textarea`、`clearable`、`variant`、`controlRadius`、`type`；发布长文用 `plain`，微信昵称输入传 `type="nickname"` |
| 图标 | `src/components/common/pm-icon/index.vue` | 单色 SVG 图标渲染、统一染色和方向复用 | 传 `name`、`size`、`color`、`rotate`；图标文件放 `src/static/icons/<name>.svg` |
| Footer | `src/components/common/pm-footer/index.vue` | 页面透明悬浮操作区、悬浮发布胶囊与等高占位 | 默认插槽放操作；创作场景传 `variant="floating"`；页面不得覆写尺寸、定位、背景或安全区 |
| Loading | `src/components/common/pm-loading/index.vue` | 页面级或内联加载指示 | 传 `visible`、`text`、`fullscreen`、`size` |
| Tab 首屏 Loading | `src/components/common/pm-page-loading/index.vue` | Tab 页面首次进入的正文区品牌加载 | 传 `visible`；仅 Tab 页面使用，不覆盖 TabBar，调用方在结束前不得挂载页面正文 |
| 页面内 Loading | `src/components/common/pm-inline-loading/index.vue` | 瀑布流、宠物列表等内容区的局部等待占位 | 传 `visible`、`text`、`minHeight`；不得作为全屏遮罩 |
| 加载更多 | `src/components/common/pm-load-more/index.vue` | 信息流分页的加载、失败和到底状态 | 传 `status`，监听 `retry` |
| Modal | `src/components/common/pm-modal/index.vue` | 确认类双按钮弹窗和异步提交 | `v-model` 控制，传 `danger`、`loading`、`showFooter`，监听 `confirm`、`cancel`；内容区与 Footer 分区布局 |
| Navbar | `src/components/common/pm-navbar/index.vue` | 自定义导航栏、状态栏与胶囊避让 | 传 `title`、`align`（默认 `start`），按需关闭 `show-back`；传 `intercept-back` 后监听 `back` 接管返回 |
| 页头 | `src/components/common/pm-page-heading/index.vue` | 透明叙事式页头、主题色花漾尾句与胶囊避让 | 传 `eyebrow`、`title`、`accent`；导航栏下方内容区传 `embedded`，页面负责左右边距和后续内容 |
| Popup | `src/components/common/pm-popup/index.vue` | 底部或居中浮层容器、统一内容页头与可选 Footer | `v-model` 控制，传 `title`、`mode`、`maxHeight`、`panelHeight`；底部操作通过 `footer` 具名插槽提供；Bottom 模式固定遮罩关闭且不显示右上关闭键，Center 模式保留 `closeable`、`closeOnMask` |
| 搜索 | `src/components/common/pm-search-bar/index.vue` | 统一胶囊搜索输入、类型入口、清除和键盘搜索 | `v-model` 控制，传 `scopeLabel`、`scopeAriaLabel`；监听 `search`、`clear`、`scope-click`；固定使用 `999rpx` 控制圆角 |
| Skeleton | `src/components/common/pm-skeleton/index.vue` | 内容占位和异步加载骨架 | 传 `width`、`height`、`radius`、`animated` |
| 开关 | `src/components/common/pm-switch/index.vue` | 布尔状态切换 | `v-model` 控制，传 `disabled`、`ariaLabel` |
| Tabs | `src/components/common/pm-tabs/index.vue` | 横向分类、筛选和计数 | `v-model` 控制，传 `items`，监听 `change` |
| 标签 | `src/components/common/pm-tag/index.vue` | 状态、分类和轻量元信息 | 传 `label`、`tone`、`variant`、`size`、`dot`；设置状态用 `highlight`，审核成功/失败继续用固定 `success/danger` |
| 应用壳 | `src/components/business/app-shell/index.vue` | 页面内容容器和全局登录半屏 | 页面根节点包裹内容，不需要显式传参 |
| 主题设置项 | `src/packages/profile/pages/settings/components/ThemeSettingRow.vue` | 设置页主题入口和当前双色摘要 | 监听 `select`；颜色来自主题 Store，不由页面传值 |
| 主题选择器 | `src/packages/profile/pages/settings/components/ThemePicker.vue` | 当前 4 套开放预设、斜切双色预览和保存 | `v-model` 控制显示；登录用户提交设置接口，游客仅本地保存 |
| 双色预览 | `src/packages/profile/pages/settings/components/ThemeSwatch.vue` | 可复用的圆形斜切双色图形 | 传 `colors` 两项色值数组和 `size`（`rpx`）；组件本身无业务语义 |
| 登录半屏 | `src/components/business/auth-login-sheet/index.vue` | 登录引导、隐私协议确认和暂不登录动作 | `v-model` 控制，监听 `login`；登录前必须勾选隐私协议 |
| 手机号验证 | `src/components/business/auth-phone-sheet/index.vue` | Token 后未注册用户的资料注册；微信快速认证暂停使用 | `v-model` 控制，传 `loading`；监听 `register-submit`，提交 `{ phone, nickname, gender, city }`；Footer 为取消/确认注册，手机号使用数字键盘和 `11` 位上限，错误只使用 Toast |
| 晒图卡 | `src/components/business/feed-post-card/index.vue` | Feed 双列晒图卡与点赞 | 传 `item`，监听 `open`、`like` |
| 投票卡 | `src/components/business/feed-vote-card/index.vue` | Feed 通栏投票概览 | 传 `item`，监听 `open` |
| 图片选择 | `src/components/business/image-picker/index.vue` | 选图、压缩、预览、删除和可选排序 | `v-model` 控制，传 `max`、`disabled`、`sortable`；排序开启时仍按数组顺序回写 |
| 宠物照片墙 | `src/components/business/pet-photo-wall/index.vue` | 按 1/3/4/6/8/9 图模板显示的宠物照片墙 | 传 `photos`、`wall`、`schematic`；监听 `preview`；`1-a` 为单张 1:1，`schematic` 只画宫格结构 |
| 个人主页帖子流 | `src/components/business/profile-post-grid/index.vue` | 公开主页与我的帖子共用的双列瀑布流 | 传 `items`，监听 `open`、`longpress` |
| 审核状态标签 | `src/components/business/content-review-status/index.vue` | 待审核、已发布、已驳回的状态语义和可访问文本 | 传 `status`；状态不得只靠颜色表达 |
| 个人主页帖子流 | `src/components/business/profile-post-grid/index.vue` | 公开主页与我的帖子共用的双列瀑布流 | 传 `items`、`showReviewStatus`，监听 `open`、`longpress` |
| 个人主页投票流 | `src/components/business/profile-vote-list/index.vue` | 公开主页与我的投票共用的纵向列表 | 传 `items`、`showReviewStatus`，监听 `open`、`longpress`；右侧展示首图，非已发布状态叠图或独立展示 |
| 导航统计摘要 | `src/components/business/profile-nav-summary/index.vue` | 我的帖子与我的投票导航栏右侧的紧凑统计 | 传 `items`（`label/value`）和完整可访问 `label`；不发起请求 |
| 用户关注操作 | `src/components/business/user-follow-action/index.vue` | 公开主页和帖子导航共用的关注/取关按钮 | 传 `person`、`isSelf`；关注直接提交，取关使用确认弹窗；按钮高度固定 `72rpx` |
| 宠物性格卡 | `src/packages/pet/pages/detail/components/PetMbtiCard.vue` | 个宠页展示最新性格画像或测试入口 | 传 `petName`、`profile`、`canTest`；监听 `test`、`result` |
| 错位时空整组 | `src/packages/pet/pages/timeline/components/TimelineSpacetimePopup.vue` | 时间线整组记录弹窗 | 传 `modelValue`、`events`、`isLoading`、`error`、`showAttribution`；监听 `retry`；直接使用接口倒序结果 |
| 帖子关联宠物卡 | `src/packages/community/pages/post-detail/components/LinkedPetCard.vue` | 帖子详情反显关联宠物、MBTI 插画或进入箭头 | 传 `pet`；监听 `open`；有 `pet.mbti.typeCode` 时展示插画和 `CODE型` |
| 宠物分类选择 | `src/packages/pet/pages/edit/components/PetCategoryPicker.vue` | 一级分类 Tab、二级分类选择和别名搜索 | 传 `tree`、`selectedId`；监听 `select`；弹层固定 `60vh`，选项区独立滚动 |
| 照片墙模板 | `src/components/business/pet-photo-wall/layouts.js` | 17 套模板、数量、比例、窗口合并和默认布局 | 页面通过 `getPetWallLayout`、`getLayoutsByCount`、`buildLayoutCells` 复用 |
| 投票图片卡组 | `src/components/business/vote-image-deck/index.vue` | 投票列表和详情中最多 3 张图片的折叠展示与左滑切换 | 传 `images`，图片须包含 `url` 或 `tempFilePath` |
| 虚拟列表 | `src/components/business/virtual-feed/index.vue` | 帖子/投票双列、通栏或混合虚拟渲染 | 传 `items`、`height`、`layoutMode`，监听 `open`、`like`、`author`、`load-more`、`refresh`、`scroll`；只开放 Footer 插槽 |
| 发布编辑器 | `src/components/business/compose/` | 发帖、投票表单和共用宠物关联入口 | 独立发布页与社区全屏创作层共用，不复制表单 |
| 动态多宠选择 | `src/components/business/compose/post-pet-picker/index.vue` | 动态发布时横向多选关联宠物 | 传 `pets`、`selectedIds`；监听 `confirm`；Footer 左侧不关联、右侧完成 |
| 发布面板 | `src/components/common/pm-compose-panel/` | 全 Tab 共用的全屏发布动效、模式切换和未保存保护 | 由应用壳挂载，监听 TabBar 发布事件并复用发布编辑器 |
| 自定义 TabBar | `src/custom-tab-bar/` | 双 Tab、滑动选中态、发布动作和创作态原位变形 | 由 `pages.json` 的 custom TabBar 自动加载；`tabs.js` 是 Tab 路由、文案和图标的唯一注册表；`manager.js` 维护已确认选中态与单一切换事务，目标页面确认路由后完成，失败或超时后释放；`tab-icon.js` 为原生 image 注入图标颜色；发布动作触发创作层 |
| Tab 选中同步 | `src/composables/useTabbar.js` | Tab 页面显示时同步 TabBar 选中态 | Tab 页面调用 `useTabbar()`；只向所属页面的 TabBar 实例传递该页真实 route；不得在页面 `onHide` 关闭创作层，系统选图和拍照也会触发该生命周期 |
| 发布事件 | `src/custom-tab-bar/event-bus.js` | 原生 TabBar 与页面创作层通信 | 通过 App 全局存储传递发布打开、状态和强制关闭事件 |
| 分享参数 | `src/utils/share.js` | 解析 query/scene、生成站内分享路径 | `parseQueryString`、`parseScene`、`createSharePath` |
| 分享配置 | `src/constants/share.js` | 固定页分享 key、标题、图片和本地兜底配置 | `SHARE_CONFIG_KEYS`、`COMMUNITY_HOME_SHARE_DEFAULT`、`MINE_HOME_SHARE_DEFAULT` |

全局固定组件契约：

| 组件 | 状态 | 职责 | 约束 |
| --- | --- | --- | --- |
| `pm-footer` | 已实现 | 页面透明悬浮操作 Footer | 属于 `components/common/`；负责固定定位、占位、内容布局和全局样式类；页面只通过默认插槽放操作 |

`pm-icon` 契约：

- SVG 文件按 `src/static/icons/<name>.svg` 命名，组件通过文件名自动加载，不维护第二份注册表。
- 组件负责将 SVG 转为 CSS mask，使用 `background-color` 染色；仅支持单色结构和透明背景。
- 微信原生 `custom-tab-bar` 使用本地 SVG 图片，运行时按当前主题辅助加强色重新染色，不使用页面内的 Vue `pm-icon` 渲染。
- 数字 `size` 按 `rpx` 解释，默认 `40`；`color` 默认继承 `currentColor`；`rotate` 支持角度数字或 CSS 角度字符串。
- 图标内部节点固定为块级尺寸盒并归零自身行高，微信组件宿主节点不得参与图标与单行文字的行盒尺寸计算。
- 图标只提供装饰语义时不传 `aria-label`；独立表达信息时传入可读标签。
- 图标样式和可访问性要求由 `DESIGN.md` 唯一约束。

`pm-footer` 契约：

- 所有页面级固定操作 Footer 必须迁移到该组件。
- 页面不得自行声明 Footer 高度、内边距、定位、边框、阴影或安全区。
- 组件默认固定在底部并使用透明背景，只让操作按钮悬浮；空白区域允许页面滚动，同时向页面提供等高占位能力，避免末端内容被按钮遮挡。
- `floating` 变体只用于创作层和独立发布页，胶囊尺寸、安全区与按钮布局由组件负责。
- 创作页通过默认插槽放独立主操作和关闭圆钮；两者均为 `88rpx` 高、`999rpx` 圆角，关闭圆钮与 TabBar 发布动作同位。
- 页面只传入操作内容，不传尺寸类覆盖参数。
- 视觉尺寸与安全区规则由 `DESIGN.md` 唯一约束。

`pm-page-heading` 契约：

- 用于带说明页面的透明页头，只呈现英文眉题与中文主标题。
- 组件负责状态栏间距和微信胶囊避让，不再额外叠加 `pm-navbar`。
- `embedded` 模式用于导航栏下方的内容区页头，只渲染眉题和标题，不重复计算状态栏或胶囊避让。
- `tone="primary"` 使用当前主题主色语义，`tone="secondary"` 使用当前主题辅助色语义。
- 页面负责左右安全边距和页头之后的业务内容；Tab 页可按信息密度省略页头。
- 中文标题支持拆成 `title + accent`；`accent` 使用主题色和花漾字体，保持首页同一视觉语言。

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
- `virtual-feed` 的网格、列表和混合布局必须保留传入 `items` 的对象引用，不得为追加布局字段复制信息流项，否则页面内联状态更新无法回写。

暂不提前创建：

- 评论输入：一期明确不做评论区。
- 举报面板：一期暂缓。
- 视频播放器和媒体查看器：一期明确不做视频。
- 个宠空间照片墙与照片管理：已实现；展示和编辑统一复用 `pet-photo-wall` 及其 17 套模板。

## 七、状态边界

| 状态 | 归属 |
| --- | --- |
| 启动参数 | `useAppStore.launchOptions` |
| 登录 Token、Token 到期时间、当前用户资料、注册状态、单次启动恢复和浮层 | `useUserStore` |
| 页面筛选、输入、弹窗开关 | 页面或页面组件局部状态 |
| 草稿、临时图片和进行中上传 | 页面或对应 composable |
| 多个页面共享的社区领域状态 | 对应领域 store |
| 接口服务端缓存 | service 层或明确命名的 store，不复制多份 |

约束：

- store 只保存跨页面共享或需要显式恢复的状态。
- Token 和用户资料的持久化统一经过 `src/utils/storage.js`。
- Tab 首屏统一等待 `useUserStore.bootstrapSession()`，并发调用复用同一次启动恢复任务。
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
| Feed 待审核发布 | `APP_EVENTS.FEED_PUBLISHED` | 发布成功后向前端 Feed 首位插入待审核项，接口刷新后移除 |
| 宠物变更 | `APP_EVENTS.PET_CHANGED` | 保存档案或形象后刷新宠物信息 |

`src/main.js` 负责安装原生扩展和路由，`src/App.vue` 负责安装鉴权事件及启动参数写入。

全局 composable：

| 路径 | 职责 |
| --- | --- |
| `src/composables/useNavbar.js` | 状态栏、胶囊与导航高度 |
| `src/composables/useTabbar.js` | 自定义 TabBar 选中态同步 |
| `src/composables/compose/useComposePost.js` | 发帖草稿、图片上传和提交 |
| `src/composables/compose/useComposeVote.js` | 投票草稿、校验和提交 |
| `src/composables/compose/reviewResubmission.js` | 审核驳回内容回填、已有图片复用和重提请 payload |
| `src/composables/compose/useVoteDraftPersistence.js` | 投票草稿恢复、自动保存和提交后清理 |
| `src/composables/compose/publishedFeedItem.js` | 构造待审核帖子/投票并发送前端首条展示事件 |
| `src/composables/useAuthGuard.js` | 写操作前等待登录完成 |
| `src/composables/useContentDeletion.js` | 本人帖子/投票长按确认删除、失败恢复和 Feed 刷新 |
| `src/pages/community/useCommunityHeader.js` | 社区页头初始化滚动锁和折叠滞回 |
| `src/composables/useTabPageLoading.js` | Tab 首屏最短展示时长与完成控制 |
| `src/composables/usePageShare.js` | 页面分享开关、微信菜单同步及“页面字段 > 接口配置 > 本地默认值”解析 |
| `src/composables/usePetAccess.js` | 统一解析个宠主养护人、副养护人、访客角色及时间线管理能力 |
| `src/packages/pet/pages/timeline/useTimelineEditor.js` | 时间线新增、编辑与错位时空补录提交 |
| `src/packages/pet/pages/timeline/useTimelineEditorForm.js` | 时间线编辑字段、校验和未保存保护 |
| `src/packages/pet/pages/timeline/useTimelineSpacetime.js` | 错位时空整组读取、加载失败与请求竞态 |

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
  auth: true, // true 强制登录；optional 有 Token 时校验并携带；false 匿名
})
```

请求层职责：

- 拼接 `Config.apiBaseUrl`。
- 发送 `auth: true` 请求前校验 Token 是否存在且未进入 30 秒过期安全窗口。
- Token 缺失或过期时，先调用 `POST /auth/token`，再按需调用 `GET /users/me`，完成后发送原请求。
- 同一时刻只允许一个 Token 获取请求，并发业务请求排队等待同一结果。
- 只向 `auth: true` 请求注入有效 `Bearer Token`；`auth: optional` 仅在本地有 Token 时完成校验后携带。
- 处理超时、HTTP 错误和网络失败。
- HTTP 401 时清除 Token 和用户资料，自动重新获取 Token、刷新用户信息并只重放一次；再次失败后进入登录引导。
- 默认返回 `response.data`，不猜测业务包装。
- 统一抛出 `RequestError`，包含 `statusCode`、`response` 或原始 `cause`。
- 文件上传通过 `uploadFile()` 统一封装。

领域接口约束：

- 文件放在 `src/service/<domain>.js`。
- 页面只调用 service 方法；service 调用 `request`，页面不直接调用 `request`。
- 业务响应码、分页包装和空数据归一化留在 service 层。
- 统一响应信封兼容 `code=0/200`，认证 service 已接入统一解包。
- 接口契约确定前，不创建猜测性接口。
- 文件上传能力接入时先扩展统一请求层，再供 service 使用。

当前 service：

| 模块 | 职责 |
| --- | --- |
| `src/service/auth.js` | Token 获取、当前用户全量信息、用户注册和后续可选手机号快速授权 |
| `src/service/community.js` | Feed、帖子详情、点赞、删除、发布、审核结果读取和帖子重提 |
| `src/service/vote.js` | 投票详情、提交、理由、发布/参与记录、删除、审核结果读取和投票重提 |
| `src/service/pet.js` | 宠物、档案隐私、共同养护关系、喜爱统计、已结算排行、照片墙、健康记录、时间线读写和错位时空整组读取 |
| `src/service/petCategory.js` | 动态宠物分类树、二级分类解析和猫狗测试能力判断 |
| `src/service/petMbti.js` | MBTI 题库、结果上传和历史结果 |
| `src/service/profile.js` | 用户搜索、个人公开主页、用户公开资料更新、关注/取关、关注列表及公开内容 |
| `src/service/policy.js` | 协议规范列表与按关键字读取详情 |
| `src/service/media.js` | 图片上传 |
| `src/service/share.js` | 按页面 key 获取首页、我的页等固定页面分享配置 |
| `src/service/message.js` | 消息列表与已读；审核消息由页面按 `post_review/vote_review` 跳转审核结果 |

接口契约草案：

- 唯一草案文档：根目录 `../BACKEND_API_CONTRACT_DRAFT.md`。
- 当前状态为 `in_review + pending`，供前后端评审，不代表契约已冻结。
- 前后端接口差异和改造方案：根目录 `../BACKEND_API_CONTRACT_DEVELOPMENT.md`。
- 接口路径、请求字段、响应模型、错误码和待确认冲突统一维护在该文档，不在本文重复定义。

用户资料更新契约：

- 方法：`updateCurrentProfile(profile)`，对应 `PATCH /users/me`。
- 请求字段：`nickname`、`gender`、`isGenderVisible`、`birthday`、`bio`，以及更换头像后由 `/media/images` 返回的 `avatarFileId`。
- `gender` 使用 `1` 男生、`2` 女生、`0` 不愿透露；为 `0` 时
  `isGenderVisible` 必须归一化为 `false`。
- `nickname` 最多 20 个字符，`bio` 最多 60 个字符，`birthday` 可为空字符串。
- 响应返回更新后的当前用户资料；页面保存成功后写入 `useUserStore`。
- 页面只调用 `updateCurrentProfile(profile)`；不得直接拼接用户资料更新请求。

用户搜索前端契约：

- `searchUsers({ query, page, pageSize })` 按昵称或稳定用户号匹配公开用户摘要。
- 返回分页结构 `{ list, page, pageSize, total, hasMore }`；公开摘要包含 `id`、`userNo`、`nickname`、`avatarUrl` 和 `bio`。
- 正式接口地址待后端契约；`profile.search-users` 当前使用 Mock，非 Mock 分支保持待接入错误。

内容删除契约：

- 方法：`deletePost(postId)` 和 `deleteVote(voteId)`。
- 仅内容作者可删除；成功返回 `{ id }`，失败时页面保留原内容并允许重试。
- 删除成功后页面更新当前内容列表、帖子数和 Tab 数量，并发送 `APP_EVENTS.FEED_CHANGED`。
- `community.delete-post` 和 `vote.delete-vote` 当前使用 Mock；正式接口地址待后端契约，不得在页面直接拼接请求。

宠物删除契约：

- 方法：`deletePet(petId)`，对应 `DELETE /pets/:petId`。
- 仅宠物主人可删除；成功返回 `{ id }`。
- 删除成功后页面发送 `APP_EVENTS.PET_CHANGED` 并返回上一页。
- `pet.delete` 当前使用 Mock；失败时保留当前个宠主页内容。

宠物时间线契约：

- `GET /pets/:petId/timeline` 返回 `{ petId, visibility, events }`；`visibility` 是整条时间线总开关，主养护人和副养护人始终查看全部节点，访客仅查看总开关开启且单条公开的节点。
- 手动记录支持 `createTimelineEvent`、`updateTimelineEvent` 和 `deleteTimelineEvent`；自动照顾记录只能编辑，删除入口进入 `/packages/pet/pages/care/index?petId=:petId`。
- 错位时空通过 `fetchTimelineSpacetimeGroup(petId, groupId)` 读取当前查看者可见记录；新增手动节点时可传 `spacetimeSourceId`，由后端在同一事务内建组或入组。
- 只有可编辑的手写记录显示“新增错位时空图”；照顾记录不得入组。组内实际有效记录不足 2 条时由后端自动解散。
- `updateTimelineVisibility(petId, visibility)` 仅允许主养护人调用；`deleteCareRecord` 删除来源事项时同步移除对应时间线投影。
- 照顾记录支持 `updateCareRecord(petId, recordId, payload)`；修改类型、名称、产品和日期后同步更新对应时间线投影。
- 事件包含 `title`、`body`、`photos`、`photoFiles`、`occurredAt`、`createdAt`、`updatedAt`、`createdBy`、`updatedBy`、`visibility`、`origin`、`careType`、`sourceId`、`spacetimeGroupId` 和 `spacetimeVisibleCount`。
- 主时间线和错位时空整组均按发生时间倒序；同一发生时间只按 ID 倒序，`createdAt` 不参与排序。
- 错位时空图标使用 `flower.svg` 和“错位时空”文本；仅 `spacetimeVisibleCount >= 2` 时显示。
- `photos` 与 `photoFiles` 同序同数量，数组顺序即用户排序，首图作为主图。
- 主养护人可管理全部节点；副养护人只能管理自己撰写的节点和单条公开／私密设置。修改后更新人成为最后修改者，原作者不变。
- 手动时间线记录要求文字和照片至少存在一项；纯图片记录允许空标题、空正文，展示层使用“一张照片”兜底。
- 契约 v0.26 仍为 `in_review + pending`；时间线读取、写入、删除、可见性和错位时空整组读取已接真实接口，Mock 关闭。

共同养护前端契约：

- `fetchPetMembers(petId)` 返回宠物基本信息、`myRole`、`memberLimit`、主养护人摘要和当前副养护人列表。
- 宠物列表和详情提供 `myRole=admin/member/visitor`；成员宠物计入“我的宠物伙伴”和 3 只上限，但公开主页不反显共养关系。
- `bindPetMember(petId, userId)` 仅主养护人可调用；服务端校验稳定用户 ID、自绑定、重复绑定、名额和双方 3 只宠物上限。
- `removePetMember(petId, userId)` 仅主养护人可调用；`leavePetCoCare(petId)` 仅当前副养护人可调用。
- 移除或退出只删除成员关系，历史时间线、原作者和最后更新人继续保留。
- 正式接口地址待后端契约；`pet.members`、`pet.member-*` 当前使用 Mock。

宠物分类前端契约：

- `fetchPetCategories()` 返回一级分类树；每项包含 `id`、`code`、`name`、`enabled`、`aliases`、`children`；`code` 是猫、狗等稳定业务标识。
- 二级分类包含 `id`、`parentId`、`name`、`aliases`、`enabled`；停用一级或二级分类不进入页面选项。
- 宠物保存字段使用 `categoryId` 指向二级分类，不提交一级分类 ID；详情和列表响应需提供二级分类名称及一级分类标识。
- 正式接口地址和响应包装待后端契约；`pet.categories` 当前使用 Mock。

MBTI 前端契约：

- 题库题项包含 `id`、`species`、`dimension`、`question`、`options`、`isTiebreaker`、`enabled`；仅取猫、狗对应题库。
- 每次测试从每维基础题随机抽 4 题；`2:2` 时追加固定决胜题，决胜题只决定类型极向，不参与百分比计算。
- 上传字段包含 `petId` 和完整 `result`；结果包含题型代码、四维基础得分、百分比、决胜记录、答案和题目快照。
- 正式题库、结果上传和历史接口地址待后端契约；`pet.mbti-*` 当前使用 Mock。

## 十、Mock 层

| 路径 | 职责 |
| --- | --- |
| `src/mock/config.js` | 方法级 Mock 开关 |
| `src/mock/helpers.js` | 延迟、场景和错误模拟 |
| `src/mock/imageAssets.js` | Mock 图片的 Vite 资源导入与统一地址表 |
| `src/mock/images/` | 仅由 Mock 使用的宠物照片 |
| `src/mock/modules/` | 按领域组织的 Mock 数据 |

宠物 Mock 进一步拆分为 `pet.js`、`petProfiles.js`、`petActivity.js` 和 `petRanking.js`；公开主页数据位于 `profile.js`。

约束：

- 页面不得直接引用 `src/mock/`，只能通过 service。
- Mock 图片必须经 `src/mock/imageAssets.js` 导入，不直接拼接 `/static` 或构建产物路径。
- 删除 Mock 领域或场景时，同时清理不再被 `imageAssets.js` 引用的图片。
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
| `VITE_API_BASE_URL` | 后端 API 根地址；开发环境使用测试地址，生产地址待提供 |
| `VITE_REQUEST_TIMEOUT` | 请求超时，单位毫秒 |

约定：

- 业务代码只从 `@/config` 读取配置。
- 开发环境通过 `.env.development` 连接测试 API；Mock 开关仍由 `src/mock/config.js` 独立控制。
- 生产域名就绪后通过 `.env.production` 配置，不增加预发环境。
- Vite 环境变量只在启动时注入；修改 `.env*` 后必须重启 `pnpm dev`，小程序请求不经过开发代理。
- 新增配置时同步更新 `.env`、`vite.config.js`、`shims-uni.d.ts` 和 `src/config/index.js`。
- AppID 同时存在于 `.env` 与 `src/manifest.json`，更换 AppID 时必须同步修改两处。
- `.env.local` 和 `.env.*.local` 不提交。
- 任何密钥不得放入 `VITE_*` 变量，`VITE_*` 会进入客户端构建产物。

Review 环境：

- Review 范围和触发条件以 `AGENTS.md` 6.6 为准。
- H5 启动命令：`pnpm dev:h5`。
- 截图、日志等临时证据放在系统临时目录，不提交到仓库。

## 十二、样式与资源

- 默认主题令牌：`src/style/theme.scss`。
- 主题预设与色阶生成：`src/constants/themePresets.js`。
- 运行时主题状态：`src/store/modules/theme.js`，由 `app-shell` 注入 CSS 变量。
- 用户设置 service：`src/service/settings.js`，对接 `GET/PATCH /users/me/settings`。
- 全局样式入口：`src/style/index.scss`，由 `App.vue` 引入。
- `src/uni.scss` 不承担运行时样式，只保留 UniApp 注入说明。
- 页面和组件样式默认使用 `<style lang="scss" scoped>`。
- 颜色、字体、间距、圆角、动效和层级优先使用 `DESIGN.md` 登记的 CSS 变量。
- 页面自有本地图片放 `src/static/`；Mock 专用图片放 `src/mock/images/`。
- Mock 图片通过 `src/mock/imageAssets.js` 静态导入，由 Vite 生成平台可访问地址。
- 外部图片必须来自明确业务域名，不依赖公共 CDN。
- 禁止用 `!important` 覆盖公共组件，除非写明不可替代原因和影响范围。

通用能力：

| 路径 | 职责 |
| --- | --- |
| `src/utils/font.js` | Gothic、Gothic Bold、Lingxin 的 CDN 加载与缓存 |
| `src/utils/media.js` | 选图、尺寸压缩和上传前准备 |
| `src/utils/viewport.js` | 系统 px 与设计 rpx 转换、窗口和安全区测量 |
| `src/utils/share.js` | query/scene 解析与分享路径生成 |
| `src/utils/subscribe.js` | 订阅消息授权封装 |
| `src/config/subscriptions.js` | 订阅消息模板 ID 登记 |
| `src/constants/themePresets.js` | 10 套登记主题键、当前 4 套开放、原始色组、明暗中性令牌和对比度约束 |
| `src/extend/theme.js` | 登录成功后同步远端用户设置 |
| `src/style/utilities.scss` | 全局排版预置、字号行高组合、图标文字对齐和必填标识工具类 |
| `src/constants/mbtiImages.js` | 16 性格代码到插画地址的映射及按 `typeCode` 反查 |
| `src/static/icons/` | 单色 SVG 公共图标；文件和用法见目录内 `README.md` |
| `src/mock/images/` | 个宠空间和社区 Mock 照片；通过 `imageAssets.js` 引用 |
| `src/mock/modules/communityGalleries.js` | 按宠物物种组织的动态详情 Mock Gallery |
| `src/mock/modules/petCategories.js` | 动态一、二级宠物分类 Mock，含别名和停用分类 |
| `src/mock/modules/petTimeline.js` | 时间线读取、写入、删除、可见性和来源记录投影 Mock |
| `src/mock/modules/mbtiQuestions.js` | 猫狗 MBTI 基础题与决胜题 Mock |
| `src/mock/modules/mbti.js` | MBTI 结果上传、最新画像和历史记录 Mock |

## 十三、资产变更清单

- [ ] 已搜索可复用的现有资产。
- [ ] 已确认资产层级、依赖方向，并检查全部调用方。
- [ ] 已验证受影响的加载、空、失败和清理路径。
- [ ] 已更新本文资产登记。
- [ ] `pnpm check:foundation` 通过。
