# Pets Me 小程序后端

RuoYi 3.8.9 / Spring Boot 3.4.7 后端工程，使用 JDK 21 构建。

## 服务

| 服务 | 模块 | 默认端口 | 说明 |
|---|---|---|---|
| 管理端 | `ruoyi-admin` | 8080 | RuoYi 系统管理、权限、监控、定时任务和代码生成 |
| 小程序 API | `ruoyi-front` | 8081 | 微信认证与宠物社区 API |
| 社区领域 | `ruoyi-pets` | 无 | 用户、宠物、Feed、投票、消息、审核和形象领域 |
| 微信适配库 | `ruoyi-api` | 无 | Forest 外部接口与模型，不是独立服务 |

## 构建

```powershell
$env:JAVA_HOME='D:\Software\Java\jdk-21.0.9'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn -pl ruoyi-front -am test
```

小程序服务配置、环境变量和启动方式见 [ruoyi-front/README.md](ruoyi-front/README.md)。认证设计见 [微信小程序登录与手机号授权](docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md)。

## 文档

- 项目共享规则与文档状态：[根目录 AGENTS.md](../AGENTS.md)
- 产品需求：[根目录 PRD.md](../PRD.md)
- 当前跨端接口目标：[根目录接口契约草案](../BACKEND_API_CONTRACT_DRAFT.md)
- 接口差异与改造方案：[根目录开发方案](../BACKEND_API_CONTRACT_DEVELOPMENT.md)
- 微信登录与手机号授权：[认证设计](docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md)
- 宠物社区需求基线：[需求文档](docs/2026/pets-me-community/2026-11-12-pets-me-community-requirements.md)
- 宠物社区系统设计：[系统设计](docs/2026/pets-me-community/2026-11-12-pets-me-community-design.md)
- 当前后端实现快照：[社区接口说明](docs/2026/pets-me-community/2026-11-12-pets-me-community-api-contract.md)
- Mock 与数据库字段映射：[字段映射规范](docs/2026/pets-me-community/2026-11-12-pets-me-community-field-mapping.md)
- 分阶段开发与代码生成：[执行计划](docs/2026/pets-me-community/2026-11-12-pets-me-community-plan.md)
- 审核结果与修改重提：[API 实现说明](docs/2026/pets-me-content-review/2026-11-20-pets-me-content-review-api.md)
- 个宠隐私、照片墙与喜爱统计：[API 实现说明](docs/2026/pets-me-pet-profile/2026-11-20-pets-me-pet-profile-api.md)
- 当前后端实现 OpenAPI：[社区 OpenAPI 快照](docs/2026/pets-me-community/2026-11-12-pets-me-community-openapi.json)

跨端接口正文只维护在仓库根目录。上述社区接口说明和 OpenAPI 用于追溯当前实现，不与根目录待评审契约争夺事实源。

## 数据初始化

新库依次执行：

```powershell
# ry_20240629.sql 会重建 RuoYi 系统表，只允许在全新开发库执行。
mysql -u root -p pets_me < sql/ry_20240629.sql
mysql -u root -p pets_me < sql/pets-me-front-auth.sql
mysql -u root -p pets_me < sql/pets-me-community.sql
mysql -u root -p pets_me < sql/pets-me-community-dicts.sql
mysql -u root -p pets_me < sql/pets-me-community-menus.sql
mysql -u root -p pets_me < sql/pets-me-community-jobs.sql
```

已有 RuoYi 库只执行后五个增量脚本。已执行旧版社区表的库还需要执行一次：

```powershell
mysql -u root -p pets_me < sql/pets-me-content-review-2026-11-20.sql
```

管理端与小程序默认共享 `pets_me`。微信内容安全启用时需同时配置
`WECHAT_CONTENT_SECURITY_ENABLED=true`、`WECHAT_CALLBACK_TOKEN`，并在微信后台
配置明文回调地址 `/api/v1/wechat/callback/content-security`。正式图片审核要求
`PET_MEDIA_PUBLIC_BASE_URL` 可被微信公网访问。订阅消息模板仍按环境变量配置。
