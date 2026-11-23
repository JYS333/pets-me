# Pets Me 协议规范 API 实现说明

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
> 跨端唯一正文：[根目录 BACKEND_API_CONTRACT_DRAFT.md](../../../../BACKEND_API_CONTRACT_DRAFT.md) §5.41

## 一、目标

给运营一个不需要发版就能改协议正文的入口：小程序设置页「协议与规范」按列表生成入口，详情页按稳定
关键字取正文，管理端维护标题、正文与排序。

1. 匿名可读：协议在注册前后都要能看，不能要求登录。
2. 关键字是稳定标识：设置页入口、登录确认浮层和外部深链都按它寻址，创建后不可修改。
3. 正文是富文本：由运营录入，必须过滤脚本、事件属性与危险 URL 后再入库和下发。
4. `privacy`（用户隐私协议）是强约束项：必须保持启用且不可删除。

字段与规则以根目录共享契约 v0.23 §5.41 为准，本文件只说明后端落位与实现取舍。

## 二、数据模型

新增表 `pm_policy`（建表在 `sql/pets-me-community.sql`；存量库执行可重复执行的
`sql/pets-me-policy-2026-11-23.sql`，该脚本同时写入三条初始化记录与菜单 21047-21050）：

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `keyword` | 稳定协议关键字，CHECK `^[a-z0-9][a-z0-9-]{0,63}$`，唯一键 |
| `title` | 展示名称，≤100 字符 |
| `content` | HTML 正文，入库前经白名单过滤 |
| `enabled` | 是否启用；停用后列表与详情都不可见 |
| `sort_order` | 列表排序，小的在前 |
| `remark` | 管理备注，≤255 字符 |
| `created_by` / `updated_by` / `created_at` / `updated_at` | 审计列 |

索引：

- 唯一键 `uk_pm_policy_keyword (keyword)`：深链与设置页入口按关键字寻址，必须全局唯一。
- `idx_pm_policy_enabled_sort (enabled, sort_order, id)`：小程序列表只走这一条索引。

初始化内容只写占位正文（明确标注「运营需在管理端替换为正式条款」），不把前端占位文案当正式内容。

## 三、接口落位

小程序（`ruoyi-front`）：

- `PolicyController` `GET /api/v1/policies`：只返回 `enabled=true`，按 `sortOrder`、`keyword` 升序。
- `PolicyController` `GET /api/v1/policies/{keyword}`：未找到或已停用一律返回 HTTP `404`、`code=2008`
  （契约里的 `POLICY_NOT_FOUND`）；小程序无需区分「不存在」与「已下线」。
- 两个接口都在 `FrontSecurityConfig` 匿名白名单内。

管理端（`ruoyi-admin`）：

- `PolicyAdminController` `/pet-admin/policies`：
  - `GET /list`：分页，支持 `keyword`、`title`、`enabled`；
  - `GET /keywords`：关键字清单，供页面提示「入口已被占用」；
  - `GET /{keyword}`：单条详情，包含停用项与全文；
  - `POST`：新增 `{ keyword, title, content, enabled?, sortOrder?, remark? }`；
  - `PUT /{keyword}`：修改 `{ title?, content?, enabled?, sortOrder?, remark? }`；
  - `DELETE /{keyword}`：删除普通协议。
- 权限：`pets:policy:list|add|edit|remove`；菜单 21047（协议配置）+ 21048-21050（按钮）。
- 页面：`ruoyi-ui/src/views/pets/policies/index.vue`（列表 + 关键字/标题/状态筛选 + 富文本编辑 + 预览弹窗）。
- 「数据总览」通用资源页新增 `policies` 资源（`PetCommunityAdminController`）。

## 四、实现取舍

1. **关键字不可改**：`PUT` 请求体里的 `keyword` 与路径不一致直接拒绝，避免深链与设置页入口失联。
2. **`privacy` 加保护**：不允许删除、不允许停用；其它协议可自由增删改与停用。
3. **正文过滤两道**：入库时清洗一次，下发时再清洗一次，防止历史脏数据把脚本带到端上。
   `HtmlSanitizer` 基于 jsoup `Safelist.relaxed()`，额外移除 `img`/`form`/`input`/`button`/`select`/
   `textarea` 与 `a[target]`，链接协议只放行 `http`/`https`/`mailto`。
4. **不保留 Markdown**：契约定义 `content` 为 `rich-text` 可渲染的 HTML，运营录入即为 HTML，
   避免再引入一套 Markdown 渲染与过滤链。
5. **列表与详情分离**：列表不带正文，设置页一次只拉入口；详情按需拉取，避免首屏拉全量协议正文。

## 五、验证

单元测试 `PolicyServiceTest`（7 例）：

- 列表映射与排序字段；
- 详情清洗：`onclick`、`<script>`、`javascript:` 链接全部被剥离，正常段落保留；
- 未找到、已停用、非法关键字都返回 `POLICY_NOT_FOUND`；
- 新增清洗正文并记录操作人；重复关键字被拒绝；
- 非法关键字、纯空白正文被拒绝；
- 修改时关键字变更被拒绝、`privacy` 不允许停用、正常修改回写标题与正文；
- `privacy` 删除被拒绝，普通协议可正常删除。

管理端联调：新增 `return-refund` → 小程序列表立即出现；改成停用 → 列表与详情同时消失；
删除后列表不再返回。`privacy` 的删除按钮在前端禁用且后端二次拦截。
