# Pets Me 用户可扩展设置 API 实现说明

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
> 跨端唯一正文：[根目录 BACKEND_API_CONTRACT_DRAFT.md](../../../../BACKEND_API_CONTRACT_DRAFT.md) §5.4.1

## 一、目标

主题等用户偏好独立成资源，不混进 `UserProfile`：

1. `GET /api/v1/users/me/settings` 取当前用户设置，未落库返回默认值而不是 404。
2. `PATCH /api/v1/users/me/settings` 只做部分更新，后续主题以外的偏好继续在同一接口扩展。
3. 服务端只保存稳定主题键，不保存颜色值、不推导色阶；颜色令牌包由前端负责。
4. 登记 10 个主题键，首轮只放行已通过前端验收的 4 套。

字段与规则以根目录共享契约 v0.23 §5.4.1 为准，本文件只说明后端落位与实现取舍。

## 二、数据模型

新增表 `pm_user_setting`（建表在 `sql/pets-me-community.sql`；存量库执行可重复执行的
`sql/pets-me-user-setting-2026-11-23.sql`）：

| 字段 | 说明 |
| --- | --- |
| `user_id` | 主键，小程序用户 ID（`pm_user.id`），一人一行 |
| `theme_key` | 主题稳定键，如 `theme-01`；`NULL` 表示沿用客户端本地主题 |
| `created_at` / `updated_at` | 审计列 |

约束：

- `ck_pm_user_setting_theme`：`theme_key IS NULL` 或匹配 `^theme-(0[1-9]|10)$`，
  挡掉拼错的键；是否「已开放」由服务层白名单判断。

## 三、接口落位

小程序（`ruoyi-front`）：

- `UserSettingController` `/api/v1/users/me/settings`（需要 Token）：
  - `GET`：返回 `{ themeKey }`；没有记录时返回 `{ themeKey: null }`。
  - `PATCH`：请求体 `{ themeKey? }`，返回更新后的完整设置。
- 未在 `FrontSecurityConfig` 白名单内，走默认 `authenticated()`，与管理端 token 不通用。

语义细节：

- `themeKey` 缺省（字段不存在或为 `null`）→ 不改主题。
- `themeKey` 为空字符串 → 清空服务端选择，客户端回退本地主题。
- `themeKey` 未登记或已登记但未开放 → HTTP `400`、`code=1005`（契约的 `INVALID_THEME_PRESET`）。

主题键开放状态（`UserSettingService.ENABLED_THEME_KEYS`）：

| 状态 | 键 |
| --- | --- |
| 启用 | `theme-01`、`theme-02`、`theme-03`、`theme-09` |
| 预留 | `theme-04`、`theme-05`、`theme-06`、`theme-07`、`theme-08`、`theme-10` |

「数据总览」通用资源页新增 `user-settings` 资源（只读），便于排障时查看某用户选了哪套主题。

## 四、实现取舍

1. **独立表而不是加列到 `pm_user_profile`**：偏好会持续增加，独立表可避免用户资料表被偏好字段撑大，
   也让「资料更新」与「设置更新」两个事务互不干扰。
2. **不做全局默认值落库**：未选择时存 `NULL`，客户端保留本地主题；避免把某个主题硬编码成「默认」后
   以后换默认主题要写迁移脚本。
3. **服务层白名单而不是数据库枚举**：预留键要随前端精修逐步放开，改服务层常量 + 重启即可，不动 DDL。
4. **`GET` 不写库**：读取不触发 upsert，避免读接口产生写事务与主从延迟问题。

## 五、验证

单元测试 `UserSettingServiceTest`（4 例）：

- 没有记录时 `GET` 返回 `themeKey=null`；
- 首次选择时插入一行并回写 `themeKey`；
- 字段缺省保持原值，空字符串清空为 `NULL`；
- 未登记键与预留键都被拒绝，错误码 `1005`，且不产生写入。

联调步骤：用联调 Token 调 `GET /api/v1/users/me/settings`（首次 `themeKey=null`）→
`PATCH {"themeKey":"theme-03"}` → 再 `GET` 得到 `theme-03` → `PATCH {"themeKey":"theme-04"}` 返回 400/`1005` →
`PATCH {"themeKey":""}` 回到 `null`。
