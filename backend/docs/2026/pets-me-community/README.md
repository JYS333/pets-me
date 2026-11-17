# Pets Me 宠物社区后端文档

> 更新日期：2026-11-12  
> 当前状态：社区核心业务、DDL 和当前实现接口已完成；跨端契约仍以根目录待评审草案为最新目标
> 文档定位：后端实现、数据模型和迁移说明，不是前后端共享契约的唯一事实源

| 文档 | 职责 |
|---|---|
| [根目录接口草案](../../../../BACKEND_API_CONTRACT_DRAFT.md) | 最新跨端接口目标，当前为 `in_review + pending` |
| [根目录接口开发方案](../../../../BACKEND_API_CONTRACT_DEVELOPMENT.md) | 当前实现与目标契约的差异和改造计划 |
| [需求基线](2026-11-12-pets-me-community-requirements.md) | 范围、角色、功能需求、Mock 映射、冲突、验收和开发阶段 |
| [系统设计](2026-11-12-pets-me-community-design.md) | 模块边界、数据模型、状态机、并发、安全、缓存、任务、测试和发布 |
| [**数据库结构设计方案（v2）**](2026-11-16-pets-me-community-schema-design.md) | 结构校验结论、新增/调整表、冲突清单、决策记录、索引方案、迁移与验收 |
| [当前接口实现快照](2026-11-12-pets-me-community-api-contract.md) | 后端现有接口、字段、响应和错误码，供差异分析 |
| [字段映射规范](2026-11-12-pets-me-community-field-mapping.md) | Mock camelCase、数据库 snake_case、表列归属和派生字段规则 |
| [执行计划](2026-11-12-pets-me-community-plan.md) | 分阶段任务、代码生成器流程、自动生成与手写边界 |
| [当前 OpenAPI 快照](2026-11-12-pets-me-community-openapi.json) | 当前代码实现的机器可读快照，不代表已冻结的跨端契约 |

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
mysql -u root -p pets_me < sql/pets-me-community-dicts.sql
mysql -u root -p pets_me < sql/pets-me-community-menus.sql
mysql -u root -p pets_me < sql/pets-me-community-jobs.sql

$env:JAVA_HOME='<JDK 21 目录>'
mvn -pl ruoyi-front -am test
pnpm --dir ..\frontend check:foundation
```

`sql/pets-me-community.sql` 已升级为 schema v2.1：新增分类树、宠物照片墙、宠物人气与榜单、投票补充图片、
关注关系等 9 张表；审核状态按契约改为 `draft/pending/published/rejected`；投票理由改为非必填。
已经执行过 v1 的库不要重跑主文件，按 [数据库结构设计方案（v2）](2026-11-16-pets-me-community-schema-design.md) §10 的顺序执行
`sql/migration/2026-11-16-pm-schema-v2.sql` 做幂等升级。

性格测试（MBTI）已确认进一期，`sql/pets-me-community-mbti.sql` 必须执行，放在社区 DDL 之后。

管理端菜单和任务脚本分别位于 `sql/pets-me-community-menus.sql`、`sql/pets-me-community-jobs.sql`，应在包含 RuoYi `sys_menu`、`sys_job` 的管理库执行。
