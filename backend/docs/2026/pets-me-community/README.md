# Pets Me 宠物社区后端文档

> 更新日期：2026-11-12  
> 当前状态：社区核心业务、DDL、OpenAPI 和前端真实接口切换已实现；代码生成器回填、微信机审/订阅消息和真机验收待完成

| 文档 | 职责 |
|---|---|
| [需求基线](2026-11-12-pets-me-community-requirements.md) | 范围、角色、功能需求、Mock 映射、冲突、验收和开发阶段 |
| [系统设计](2026-11-12-pets-me-community-design.md) | 模块边界、数据模型、状态机、并发、安全、缓存、任务、测试和发布 |
| [接口与 Mock 对照契约](2026-11-12-pets-me-community-api-contract.md) | 接口、字段、响应、错误码和前端切换检查 |
| [字段映射规范](2026-11-12-pets-me-community-field-mapping.md) | Mock camelCase、数据库 snake_case、表列归属和派生字段规则 |
| [执行计划](2026-11-12-pets-me-community-plan.md) | 分阶段任务、代码生成器流程、自动生成与手写边界 |
| [OpenAPI](2026-11-12-pets-me-community-openapi.json) | 小程序接口的正式请求、响应、分页和错误契约 |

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

管理端菜单和任务脚本分别位于 `sql/pets-me-community-menus.sql`、`sql/pets-me-community-jobs.sql`，应在包含 RuoYi `sys_menu`、`sys_job` 的管理库执行。
