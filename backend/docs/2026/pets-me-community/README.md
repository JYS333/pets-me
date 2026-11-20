# Pets Me 宠物社区后端文档

> 更新日期：2026-11-20
>
> 当前状态：schema v3.0、宠物社区主流程、健康记录 8 类枚举与 OpenAPI 快照已实现
>
> 文档定位：后端实现和数据模型说明，不是前后端共享契约的唯一事实源

| 文档 | 职责 |
|---|---|
| [根目录接口草案](../../../../BACKEND_API_CONTRACT_DRAFT.md) | 最新跨端接口目标，当前为 `in_review + pending` |
| [根目录接口开发方案](../../../../BACKEND_API_CONTRACT_DEVELOPMENT.md) | 当前实现与目标契约的差异和改造计划 |
| [需求基线](2026-11-12-pets-me-community-requirements.md) | 范围、角色、功能需求、Mock 映射、冲突、验收和开发阶段 |
| [系统设计](2026-11-12-pets-me-community-design.md) | 模块边界、数据模型、状态机、并发、安全、缓存、任务、测试和发布 |
| [**数据库结构设计（v3.0）**](2026-11-17-pets-me-schema-v3-design.md) | 全新项目目标模型、表清单、接口映射、约束和索引 |
| [分类与 MBTI 内容落库差异评审](2026-11-17-pets-me-category-mbti-content-review.md) | 三份内容文档与 DDL/契约/前端实现的差异、处理结论和待确认项 |
| [当前接口实现快照](2026-11-12-pets-me-community-api-contract.md) | 后端现有接口、字段、响应和错误码，供差异分析 |
| [字段映射规范](2026-11-12-pets-me-community-field-mapping.md) | Mock camelCase、数据库 snake_case、表列归属和派生字段规则 |
| [执行计划](2026-11-12-pets-me-community-plan.md) | 分阶段任务、代码生成器流程、自动生成与手写边界 |
| [健康记录类型扩展实现](../pets-me-care-records/2026-11-20-pets-me-care-record-types-api.md) | 8 类枚举、洗护 `grooming`、数据库升级、时间线约束和验证 |
| [**v3.0 OpenAPI 快照**](2026-11-17-pets-me-community-api-openapi.json) | 由 `ApiDocsSnapshotTest` 从 `/v3/api-docs` 生成：57 路径 / 71 操作 / 134 schema，含 Bearer 鉴权、13 个中文分组标签、每个操作的中文摘要，20 个匿名可读操作显式标注 `security: []` |
| [历史 OpenAPI 快照](2026-11-12-pets-me-community-openapi.json) | v1 实现快照，已 `superseded`，仅保留追溯 |

## 输入与边界

- 产品输入：[根目录 PRD](../../../../PRD.md)
- 页面数据输入：`frontend/src/mock/` 和 `frontend/src/service/`
- 已实现后端能力：微信登录、小程序 token、手机号授权、用户资料、宠物、健康记录、成长时间轴、Feed、帖子、媒体、点赞、投票、消息、举报、审核动作、定时任务和本地形象合成。
- 待完成能力：代码生成器导入与逐列配置、微信内容安全、微信订阅消息、正式美术资产、真机联调和发布前备份。

前端 Mock 用于页面闭环，不是后端已完成证明。Mock 只提供接口业务字段名和层级；其余接口规范按项目要求执行，详见字段映射规范和执行计划。

当前已确认：帖子详情多图、投票选项配图、举报和宠物可见性按 PRD；审核、分页、路径和认证按项目规范；形象合成异步化；一期图片使用本地存储并保留 OSS/微信配置项；业务删除采用物理删除并清理图片文件。

## 初始化与验证

```powershell
mysql -u root -p pets_me < sql/pets-me-front-auth.sql
mysql -u root -p pets_me < sql/pets-me-community.sql
mysql -u root -p pets_me < sql/pets-me-community-mbti.sql
mysql -u root -p pets_me < sql/pets-me-community-mbti-data.sql
mysql -u root -p pets_me < sql/pets-me-community-pet-categories.sql
mysql -u root -p pets_me < sql/pets-me-community-dicts.sql
mysql -u root -p pets_me < sql/pets-me-community-menus.sql
mysql -u root -p pets_me < sql/pets-me-community-jobs.sql

$env:JAVA_HOME='<JDK 21 目录>'
mvn -pl ruoyi-front -am test
pnpm --dir ..\frontend check:foundation
```

`sql/pets-me-community.sql` 为 schema v3.0：只支持全新库，不保留历史迁移脚本。
旧 `pet_milestones`、`pet_timeline_items`、`species`、`breed` 已从目标模型移除。
时间线使用 `pet_timeline_events + pet_timeline_photos`，宠物顺序由 `pets.sort_order` 持久化。

管理端页面位于 `ruoyi-ui/src/views/pets/`：`content` 内容管理（宠物/帖子/投票）、`moderation` 审核与举报、
`category` 分类维护、`mbti` 题库与 16 型文案、`ranking` 榜单与结算、`media/cleanup` 媒体清理，
另有隐藏的 `community/index` 通用数据页兜底；接口模块在 `ruoyi-ui/src/api/pets/index.js`。

再生成 OpenAPI：改动接口后执行
`mvn -pl ruoyi-front -am test -Dtest=ApiDocsSnapshotTest`，测试会把 `/v3/api-docs` 的最新定义写回本目录的
`2026-11-17-pets-me-community-api-openapi.json`（手改 JSON 会被覆盖）。

本地部署验证（2026-11-17）：`ruoyi-front.jar` 与 `ruoyi-admin.jar` 均以真实 MySQL/Redis 启动成功；
前端 API 匿名/鉴权/OpenAPI 端点、管理端登录、6 个 `/pet-admin` 资源列表与榜单结算全部实测通过；
`ruoyi-ui` 生产构建成功（144 个 chunk，6 个新页面路由均产出）。

部署：`backend/docker/` 提供 `docker-compose.yml`、`Dockerfile` 与按序初始化的 `mysql-init.sh`，
复制 `.env.example` 为 `.env` 后 `docker compose up -d --build` 即可拉起 MySQL、Redis、小程序 API 与管理端。

性格测试（MBTI）已确认进一期，`sql/pets-me-community-mbti.sql`（`mbti_questions`、`mbti_types`、
`pet_mbti_results`）必须执行，放在社区 DDL 之后；内容由 `sql/pets-me-community-mbti-data.sql` 灌入
（题库 72 题 + 16 型），分类树由 `sql/pets-me-community-pet-categories.sql` 灌入（10 一级 / 110 二级）。
两份种子脚本以主键 UPSERT，可重复执行；内容事实源为 `docs/2026/宠物分类.md`、
`docs/2026/宠物MBTI-题库与计分规则.md`、`docs/2026/宠物MBTI-16型结果.md`。

管理端菜单和任务脚本分别位于 `sql/pets-me-community-menus.sql`、`sql/pets-me-community-jobs.sql`，应在包含 RuoYi `sys_menu`、`sys_job` 的管理库执行。
