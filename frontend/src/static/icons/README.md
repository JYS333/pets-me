# Pets Me 图标资源规范

图标放在本目录，文件名即 `<pm-icon name="..." />` 的 `name`。

## 基础要求

- 使用有效 `viewBox`，允许 24、1024 等不同坐标栅格。
- 统一为透明背景的单色图形，组件通过 CSS mask 按 `currentColor` 染色。
- 文件名使用有意义的小写 kebab-case。
- 不包含背景块、阴影、文字、嵌入图片、脚本、外链或动画。
- 只放入本项目确认过授权的图标。
- 多色品牌 Logo、宠物插画和照片不得放入本目录。

## 当前图标

| 分组 | 文件名 | 用途 |
| --- | --- | --- |
| 导航 | `arrow-left.svg` | 所有方向的箭头，通过 `rotate` 复用 |
| 导航 | `menu.svg` | 菜单、更多列表 |
| 导航 | `more.svg` | 顶栏更多操作 |
| 导航 | `sidebar.svg` | 分栏、面板 |
| 导航 | `close.svg` | 关闭、移除 |
| 导航 | `close-fill.svg` | 输入清除、实心关闭 |
| 基础操作 | `search.svg` | 搜索 |
| 基础操作 | `filter.svg` | 筛选 |
| 基础操作 | `copy.svg` | 复制 |
| 基础操作 | `delete.svg` | 删除 |
| 基础操作 | `download.svg` | 保存、下载 |
| 基础操作 | `upload.svg` | 上传 |
| 基础操作 | `edit.svg` | 编辑 |
| 基础操作 | `eraser.svg` | 清除缓存 |
| 基础操作 | `setting.svg` | 设置 |
| 基础操作 | `retry.svg` | 重试、刷新 |
| 基础操作 | `share.svg` | 分享 |
| 基础操作 | `camera.svg` | 拍照、选图 |
| 基础操作 | `image.svg` | 图片、图片失败 |
| 基础操作 | `transfer.svg` | 转移、交换 |
| 内容 | `paw.svg` | 社区、宠物、空态 |
| 内容 | `profile.svg` | 我的、用户 |
| 内容 | `publish.svg` | 发布内容 |
| 内容 | `posts.svg` | 我的帖子、内容列表 |
| 内容 | `vote.svg` | 投票、结果 |
| 内容 | `rank.svg` | 宠物人气榜入口 |
| 内容 | `bell.svg` | 消息、提醒 |
| 状态 | `visible.svg` | 时间线可见、预览 |
| 状态 | `invisible.svg` | 时间线不可见 |
| 状态 | `alert-circle.svg` | 错误、警告、说明 |
| 状态 | `badge-check.svg` | 完成、认证 |
| 状态 | `tips.svg` | 提示、测试说明 |
| 状态 | `checked.svg` | 选中 |
| 状态 | `checked-fill.svg` | 选中、实心完成 |
| 状态 | `unchecked.svg` | 未选中 |
| 状态 | `spinner.svg` | 加载图形 |
| 状态 | `thumbs-up.svg` | 点赞、认可 |
| 状态 | `thumbs-down.svg` | 不喜欢、反对 |
| 状态 | `support.svg` | 个宠空间喜欢、支持 |
| 宠物 | `calendar.svg` | 日期、生日和日历事件 |
| 宠物 | `vaccine.svg` | 疫苗记录 |
| 宠物 | `pill.svg` | 驱虫、药品 |
| 其他 | `home.svg` | 首页 |
| 其他 | `location.svg` | 位置 |
| 其他 | `microphone.svg` | 语音输入 |

## 暂不补图标

以下语义优先用项目现有花漾字或文字层级表达，不增加图标：

- 日期、生日、到期时间：`日`。
- 投票时长、截止时间：`时`。
- 宠物档案、疫苗、时间线：`档`、`苗`、`时`。
- 形象编辑、登录权限：直接使用菜单文字或短字符标记。
- 列表进入：复用 `arrow-left` 并旋转。
- 添加：使用花漾字 `+`，不新增独立图标。

## 组件用法

```vue
<pm-icon name="search" :size="40" />

<pm-icon
  name="alert-circle"
  :size="48"
  color="var(--pm-color-warning)"
  aria-label="加载失败"
/>

<!-- 右箭头 -->
<pm-icon name="arrow-left" :rotate="180" />

<!-- 下箭头 -->
<pm-icon name="arrow-left" :rotate="270" />
```

- 数字 `size` 单位为 `rpx`，默认 `40rpx`。
- `color` 默认继承父级 `currentColor`。
- `rotate` 数字按角度解释，也支持 `90deg` 等字符串。
- 图标放在有文字或 `aria-label` 的按钮内时保持装饰性，不重复朗读。
- 图标独立表达信息时传 `aria-label`。
- 新增、删除或重命名图标后运行 `pnpm check:icons`。
