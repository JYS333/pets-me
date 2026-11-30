# Pets Me 宠物社区小程序

> 文档类型：shared-index
>
> 契约状态：in_review
>
> 实现状态：partial
>
> 生效状态：active
>
> 更新日期：2026-11-30
>
> 负责人：前端、后端
>
> 替代关系：无

本仓库采用前后端分目录协作：

- `frontend/`：微信小程序前端，由前端开发维护。
- `backend/`：社区服务端，由后端开发维护。

小程序临时 AppID：`wx1913441095e6ca44`。

## 共享文档入口

前后端共同遵守的文档统一放在仓库根目录：

| 文档 | 职责 | 当前状态 |
| --- | --- | --- |
| [AGENTS.md](AGENTS.md) | 共享文档位置、生命周期状态和冲突处理 | `active` |
| [PRD.md](PRD.md) | 产品范围、角色、权限和业务规则 | `in_review + pending` |
| [BACKEND_API_CONTRACT_DRAFT.md](BACKEND_API_CONTRACT_DRAFT.md) | 最新跨端接口目标 | `in_review + partial + pending` |
| [BACKEND_API_CONTRACT_DEVELOPMENT.md](BACKEND_API_CONTRACT_DEVELOPMENT.md) | 接口差异、改造顺序和验收标准 | `in_review + partial + pending` |

`frontend/docs/` 和 `backend/docs/` 中的同名完整副本已降为跳转占位，不得继续维护或作为开发依据。

## 当前阶段

- 前端页面和 Mock 业务闭环已完成，认证流程已按 Token、用户信息和注册三段式完成前后端迁移与真实接口联调。
- 数据库已按全新项目切换为 schema v3.0，旧大事年表和数据迁移设计已移除。
- 宠物分类（10 一级 / 110 二级）与 MBTI（题库 72 题 + 16 型文案）内容已生成种子脚本，前端常量与 Mock 已同源对齐。
- 后端认证、社区、宠物、消息等核心能力已按 schema v3.0 全量同步，接口路径与字段对齐根目录契约；
  内容安全/订阅消息/限流/媒体回收/榜单结算已接线，管理端提供了分类、MBTI、审核举报、榜单与媒体清理页面。
- 健康记录已扩展为疫苗、驱虫、绝育、体检、就诊、洗护、用药和其他治疗；固定页面分享配置、协议配置和用户设置方案已登记，契约升级至 v0.22；
  现有库部署需执行 `backend/sql/pets-me-care-types-2026-11-20.sql`、`backend/sql/pets-me-share-config-2026-11-20.sql`
  与 `backend/sql/pets-me-user-content-stats-2026-11-23.sql`（用户内容计数回填）；
  2026-11-23 还需执行 `pets-me-page-assets-jump-2026-11-23.sql`（页面配置跳转字段）、
  `pets-me-policy-2026-11-23.sql`（协议表 + 种子 + 菜单 21047-21050）、
  `pets-me-user-setting-2026-11-23.sql`（用户设置表）；
  2026-11-30 需执行 `pets-me-timeline-spacetime-2026-11-30.sql`（时间线错位时空分组列、CHECK 约束与排序索引）。
- 错位时空时间线（契约 v0.26）：`pet_timeline_events.spacetime_group_id` 扁平分组，新增节点可传
  `spacetimeSourceId` 原子建组/入组，`GET /api/v1/pets/{petId}/timeline/spacetime-groups/{groupId}`
  按查看者可见范围整组倒序读取，组内有效记录不足 2 条自动解散；后端已实现，前端入口与整组弹窗待接入。
- 固定页面分享配置统一为匿名接口 `GET /api/v1/share-configs?key=share-home|share-mine`（契约 v0.19），
  管理端「宠物社区 → 分享配置」维护；页面配置的图片 key 由运营在文本框直填，没有单独的 key 字典。
- **页面配置与分享配置是两个功能，定位不同**（契约 v0.23）：页面配置（`pm_page_assets`，
  `GET /api/v1/page-assets`）管运营图片位（首页 Banner 等），每张图可配点击跳转
  `jumpType`（`none|page|tab|webview|copy`）+ `jumpPath`；分享配置（`pm_share_config`，
  `GET /api/v1/share-configs`）管分享卡片的标题、分享图和站内链接。两者不共用 key、互不覆盖。
- 协议规范（契约 v0.23）：`GET /api/v1/policies`、`GET /api/v1/policies/{keyword}` 匿名可读，
  管理端「宠物社区 → 协议配置」维护 `pm_policy`；关键字创建后不可改，`privacy` 不可删不可停用，
  正文经白名单过滤后入库。
- 用户可扩展设置（契约 v0.23）：`GET/PATCH /api/v1/users/me/settings` 已由后端实现（`pm_user_setting`），
  登记 10 个主题键、首轮开放 `theme-01/02/03/09`；前端关闭 `settings.detail/save` 与
  `policy.list/detail` 四个 Mock 后即可正式联调。
- 联调专用登录 `POST /api/v1/auth/dev/login`（契约 v0.20）：跳过微信 code，按 `openid/unionid` 签发 Token，
  默认关闭且必须配置 `RUOYI_FRONT_DEV_LOGIN_SECRET` 并携带 `X-Dev-Login-Secret` 请求头，生产保持关闭；
  说明见 `backend/docs/2026/wechat-mini-program-auth/2026-11-23-pets-me-dev-login-api.md`。
- 用户内容统计（发布内容/累计获赞/获得喜爱/我的粉丝）以 `pm_user_profile` 计数列为唯一口径，
  帖子点赞、参与投票、小宠喜爱分别由写路径与实时聚合维护；存量数据用计数回填脚本修正。
- 关注与粉丝（契约 v0.24）：前端公开主页已接入关注/取关与二次确认；既有接口继续维护关注关系和计数，
  新关注互动消息、取关不通知及同一对用户 24 小时通知限频待后端实现。
- 用户设置新增可扩展资源 `GET/PATCH /api/v1/users/me/settings`：登记 10 个稳定主题键；首轮开放原陶红/鼠尾草绿、
  黑玫红暗色、深蓝米白和凡戴克棕四套，其余六套暂作预留。前端已接入 service 和显式 Mock，后端实现后关闭 Mock 并完成联调。
- 白名单手机号手工认证已后端落地（`POST /api/v1/auth/wechat/phone/manual`）：校验手机号格式/白名单/账号状态/
  手机号唯一性，成功与失败均写审计表 `pm_phone_auth_logs`，按用户限流。白名单在管理端
  「宠物社区 → 手机号白名单」维护（表 `pm_phone_whitelist`，改完即时生效），环境变量白名单仅作应急兜底。
  前端关闭 Mock 后即可正式联调。
- 一键部署见 `backend/docker/`（MySQL + Redis + ruoyi-front + ruoyi-admin），OpenAPI 快照由测试生成。
- 管理端「宠物社区 → 用户管理」支持查看注册用户、封禁/解封（原因必填并留痕 `pm_user_status_logs`）与查看其内容；
  `ruoyi-front` 校验 Token 时回库复核账号状态，封禁后已有登录态下一次请求即 401/`1002`，解封不恢复旧登录态。
- 已部署环境登记见 [`backend/docker/DEPLOYMENT.md`](backend/docker/DEPLOYMENT.md)：阿里云 ECS
  `i-2ze8uhsi4rslbg2g66np`（cn-beijing），公网 IP `60.205.106.113`，
  管理端 <http://60.205.106.113:8080/>，小程序 API <http://60.205.106.113:8081/api/v1/>。
- 根目录接口契约仍在评审，尚未达到 `frozen + active`，不得宣称已完成正式联调。
