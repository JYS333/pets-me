# Pets Me 页面配置 API 实现说明

> 文档类型：backend-implementation-contract
>
> 契约状态：in_review
>
> 实现状态：implemented
>
> 生效状态：pending
>
> 更新日期：2026-11-23
>
> 负责人：后端
>
> 替代关系：无
>
> 跨端唯一正文：[根目录 BACKEND_API_CONTRACT_DRAFT.md](../../../../BACKEND_API_CONTRACT_DRAFT.md)

## 一、目标

给运营一个「按 key 取图位」的配置能力，用于首页 Banner、活动头图等不需要发版就能更换的图片位：

1. 同一个 key 可以配置一张或多张图片（Banner 轮播）。
2. 小程序按 key 匿名读取，未配置时返回空数组，前端可以直接不渲染该图片位。
3. 每张图片可配置**点击跳转方式与跳转路径**（`jumpType` / `jumpPath`），Banner 位因此可以直接承接活动。
4. 管理端可视化维护：上传图片、排序、启停、跳转与删除；图片地址与尺寸以服务端解析结果为准。
5. 图片沿用小程序媒体管线（类型/像素校验、服务端重编码、引用计数回收），不新开一套存储。

### 1.1 与「分享配置」的分工（2026-11-23 明确）

| 能力 | 表 | 小程序接口 | 管的是 |
| --- | --- | --- | --- |
| 页面配置（本文件） | `pm_page_assets` | `GET /api/v1/page-assets` | 运营**图片位**：图片 + 排序 + 点击跳转 |
| 分享配置 | `pm_share_config` | `GET /api/v1/share-configs` | **分享卡片**：标题、分享图、站内链接 |

两者互不覆盖、也不共用 key：页面配置的 key 由运营自拟（如 `home-banner`、`activity-spring`），
分享配置的 key 固定为 `share-home`、`share-mine`。历史上页面配置曾兼做「分享图」，该用法已废弃。

字段与规则以根目录共享契约 v0.23 §5.40 为准，本文件只说明后端落位与实现取舍。

## 二、数据模型

新增表 `pm_page_assets`（建表在 `sql/pets-me-community.sql`，存量库执行 `sql/pets-me-page-assets-2026-11-20.sql`，
可重复执行；跳转字段的存量升级执行 `sql/pets-me-page-assets-jump-2026-11-23.sql`，一次性）：

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `asset_key` | 页面资源键，CHECK 约束 `^[a-z0-9][a-z0-9-]{0,63}$` |
| `media_file_id` | 引用 `media_files.id`，CHECK `> 0` |
| `url` / `width` / `height` | 上传解析结果快照，避免每次取图回查媒体表 |
| `title` / `remark` | 运营标题/文案与备注，可为空 |
| `sort_order` | 同 key 下排序，小的在前 |
| `enabled` | 是否生效；停用后小程序立即取不到 |
| `jump_type` | 点击跳转方式，CHECK 限定 `none`/`page`/`tab`/`webview`/`copy`，默认 `none` |
| `jump_path` | 与方式匹配的目标：站内页面路径 / http(s) 地址 / 复制文案；`none` 时为空串 |
| `created_by` / `updated_by` / `created_at` / `updated_at` | 审计列 |

索引与约束：

- 唯一键 `uk_page_assets_key_file (asset_key, media_file_id)`：同一 key 下同一张图只能配置一次。
- `idx_page_assets_key (asset_key, enabled, sort_order)`：小程序取图只走这一条索引。

## 三、接口落位

小程序（`ruoyi-front`）：

- `PageAssetController` `GET /api/v1/page-assets`，匿名可读（已加入 `FrontSecurityConfig` 白名单）。
- `PageAssetService.resolve(keys)`：单次最多 20 个 key，key 统一转小写并校验；只查 `enabled=true`，按
  `sort_order`、`id` 升序；**请求里每个 key 都返回，未配置为空数组**，前端无需判空。
- 每个图片项返回 `jumpType` / `jumpPath`；`jumpType=none` 或历史行为不跳转时 `jumpPath` 恒为空串。

管理端（`ruoyi-admin`）：

- `PageAssetAdminController` `/pet-admin/page-assets`：
  - `GET /list`：分页，支持 `assetKey`、`enabled`、`keyword`；
  - `GET /keys`：配置键概览（`total` / `enabledCount`），供页面下拉与「哪些 key 有图」判断；
  - `GET /{id}`、`POST`、`PUT`、`DELETE /{ids}`；
  - `POST /upload`：复用 `MediaStorageService.upload`（类型/像素校验 + 服务端重编码），返回
    `{fileId,url,width,height}`；新增配置时服务端再 `publish` 该文件。
- 权限：`pets:pageAsset:list|add|edit|remove|upload`；菜单 21038（页面配置）+ 21039-21042（按钮）。
- 页面：`ruoyi-ui/src/views/pets/page-assets/index.vue`（按 key 筛选、缩略图预览、上传并批量建配置、
  排序、跳转方式与路径、启停开关、编辑与删除）。

## 四、实现取舍

1. **地址与尺寸不信任客户端**：新增配置只接受 `fileId`，`url/width/height` 由服务端从 `media_files` 读。
2. **换图走「删除 + 新增」**：`PUT` 只改 key/标题/排序/启停/备注，避免同一行指向两张不同图片造成缓存不一致。
3. **删除即回收**：删除配置后调用 `MediaStorageService.releaseIfUnreferenced`，图片仍被其他业务引用时不会被删。
4. **key 不做字典枚举**：运营可以按页面自行命名；管理端下拉给 `share-home` / `share-mine` / `home-banner` 三个建议值，
   但允许自由输入。若将来需要限制枚举，再加字典并同步数据库约束。
5. **不返回停用图片**：停用等价于「对小程序隐身」，配置行与图片仍保留，便于快速恢复。
6. **跳转由服务端校验形态**：`page`/`tab` 必须以单个 `/` 开头且不含空白与 `://`，`tab` 额外禁止 query
   （`wx.switchTab` 会丢弃参数）；`webview` 必须是以 `http(s)://` 开头的完整地址，`javascript:` 一类直接拒绝；
   `copy` 要求非空文案。改成 `none` 时强制清空 `jumpPath`，避免停用跳转后残留旧地址。
7. **多图共用一次上传的跳转**：上传弹窗里的跳转配置会应用到这一批图片；需要每图不同跳转时，
   先上传再逐条编辑（批量换跳转还没做，等运营真的需要再加）。

## 五、验证

单元测试 `PageAssetServiceTest`（9 例）：

- 按 key 分组、保持请求顺序、未配置 key 返回空数组；
- 缺少 key、非法 key、超过 20 个 key 都抛业务异常；
- 新增时 `publish` 媒体、尺寸取服务端值；
- 图片不存在、重复配置同一图片被拒绝；
- 删除时按引用回收媒体、忽略不存在的 ID；
- 管理端列表校验非法 key；
- 新增时保存跳转方式与路径，`none` 强制清空路径（2026-11-23 新增）；
- 非法跳转方式、非 `/` 开头路径、`//` 协议相对地址、`tab` 带 query、非 http(s) 网页地址、
  空复制文案全部拒绝（2026-11-23 新增）；
- 修改时不传跳转字段保持原值，改成 `none` 清空路径（2026-11-23 新增）。

集成测试 `PageAssetIntegrationTest`（2 例，真实 MySQL）：

- 三个 key 批量查询 → 只返回启用项、按 `sortOrder` 升序、未配置 key 为空数组；
- 单 key 查询正常；无参数与非法 key 返回 400。

管理端联调：`/pet-admin/page-assets/upload` 上传后新增配置，`/api/v1/page-assets` 立即返回该图片；
停用后立即消失；删除后媒体文件按引用计数回收。

## 六、前端接入建议

- 首页 Banner：`GET /api/v1/page-assets?key=home-banner`，按数组顺序渲染轮播；数组为空则不渲染该图片位。
- 点击行为按 `jumpType` 分发：`page` → `wx.navigateTo(jumpPath)`，`tab` → `wx.switchTab(jumpPath)`，
  `webview` → 打开承载页 `navigateTo('/packages/common/pages/webview/index?url=' + encodeURIComponent(jumpPath))`
  （需要小程序侧新增承载页并在公众平台配置业务域名），`copy` → `wx.setClipboardData`，`none` 不绑定点击。
- 一次进首页只发一次请求，多个图片位用 `keys=home-banner,activity-spring` 批量取，避免多次往返。
- 分享卡片（标题、分享图、链接）不走本接口，用 `GET /api/v1/share-configs?key=share-home|share-mine`。
- `webview` 承载页与业务域名配置尚未在前端落地，前端接入 `webview` 类型前需先补这一层。
