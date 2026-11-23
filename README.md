# Pets Me 宠物社区小程序

> 文档类型：shared-index
>
> 契约状态：in_review
>
> 实现状态：partial
>
> 生效状态：active
>
> 更新日期：2026-11-20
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
| [BACKEND_API_CONTRACT_DRAFT.md](BACKEND_API_CONTRACT_DRAFT.md) | 最新跨端接口目标 | `in_review + implemented + pending` |
| [BACKEND_API_CONTRACT_DEVELOPMENT.md](BACKEND_API_CONTRACT_DEVELOPMENT.md) | 接口差异、改造顺序和验收标准 | `in_review + implemented + pending` |

`frontend/docs/` 和 `backend/docs/` 中的同名完整副本已降为跳转占位，不得继续维护或作为开发依据。

## 当前阶段

- 前端页面和 Mock 业务闭环已完成，认证流程已按 Token、用户信息和注册三段式完成前后端迁移与真实接口联调。
- 数据库已按全新项目切换为 schema v3.0，旧大事年表和数据迁移设计已移除。
- 宠物分类（10 一级 / 110 二级）与 MBTI（题库 72 题 + 16 型文案）内容已生成种子脚本，前端常量与 Mock 已同源对齐。
- 后端认证、社区、宠物、消息等核心能力已按 schema v3.0 全量同步，接口路径与字段对齐根目录契约；
  内容安全/订阅消息/限流/媒体回收/榜单结算已接线，管理端提供了分类、MBTI、审核举报、榜单与媒体清理页面。
- 健康记录已扩展为疫苗、驱虫、绝育、体检、就诊、洗护、用药和其他治疗；固定页面分享配置与管理端维护已接入，契约升级至 v0.17；
  现有库部署需执行 `backend/sql/pets-me-care-types-2026-11-20.sql`。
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
