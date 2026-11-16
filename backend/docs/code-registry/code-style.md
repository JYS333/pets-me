# 项目特有代码规范

> 仅登记当前 RuoYi 基线与通用团队规范不同、且已由代码稳定体现的约定。疑似反模式不在本文件登记，统一进入 `changelog.md` 待确认。

## 命名与分层

- Service 接口使用 `I<业务>Service`，实现类使用 `<业务>ServiceImpl`；领域实体常以 `Sys` 前缀命名。
- 管理端 Controller 放在 `com.ruoyi.web.controller.<domain>`，系统模块实现放在 `com.ruoyi.system`；小程序 Controller 放在 `com.ruoyi.front.controller.<domain>`。
- 新增系统管理能力优先沿用 Controller、`I*Service`、Mapper/XML 三层结构，不直接在 Controller 写持久化逻辑。

## Controller 与响应

- Controller 通常继承 `BaseController`，分页列表先调用 `startPage()`，查询后调用 `getDataTable(list)`。
- 普通响应使用 `AjaxResult`；分页响应使用 `TableDataInfo`，字段为 `code`、`msg`、`rows`、`total`。
- `AjaxResult` 当前成功码沿用 `HttpStatus.SUCCESS = 200`，仅用于管理端。
- 小程序 `/api/v1/**` 规划独立响应 `{code,msg,data}` 和成功码 `0`，不得通过修改 `AjaxResult` 影响管理端。
- 新增、修改、删除结果通常通过 `toAjax(int)` 或 `toAjax(boolean)` 封装。

## 权限、日志与数据权限

- 接口权限格式：`@PreAuthorize("@ss.hasPermi('module:entity:action')")`，超级管理员拥有 `*:*:*`。
- 需要操作审计的写接口增加 `@Log(title = "...", businessType = BusinessType.X)`。
- 需要按角色数据范围过滤的查询在 Service 实现上增加 `@DataScope(deptAlias = "d", userAlias = "u")`；Mapper 查询需使用对应的 `params.dataScope`。
- 多数据源方法使用 `@DataSource(DataSourceType.MASTER/SLAVE)`，不要手工切换数据源上下文。

## 异常与安全

- 业务异常使用 `ServiceException`，由 `GlobalExceptionHandler` 统一转换为 `AjaxResult`。
- 密码使用 `SecurityUtils.encryptPassword` 和 `matchesPassword`，底层为 BCrypt。
- 敏感参数通过 `@Log(excludeParamNames = {...})` 排除；公共默认排除字段包括密码相关字段。
- 文件上传统一使用 `FileUploadUtils`，下载路径先经过 `FileUtils.checkAllowDownload`，禁止目录上跳。

## 序列化与时间

- Controller 日期参数由 `BaseController#initBinder` 使用 `DateUtils.parseDate` 解析。
- JSON 输出不序列化 `null`，`Long` 输出为字符串，时间固定为 `GMT+8` 和 `yyyy-MM-dd HH:mm:ss`。

## 日志

- 业务代码使用 Lombok `@Slf4j` 或 SLF4J 记录日志，避免使用 `System.out`。
- 操作审计优先使用 `@Log`，不要在每个写接口手写审计表插入代码。
- 当前代码中仍有 Token/请求体打印到日志的偏差，已在 `changelog.md` 登记为待安全整改。
- 小程序代码不得记录登录 code、手机号 code、`session_key`、微信 Access Token、AppSecret、原始 token 或手机号明文。

## 小程序认证边界

- 小程序 Controller、Service、Mapper、安全链和 DTO/VO 放在 `ruoyi-front`，微信 HTTP 调用放在 `ruoyi-api`。
- 小程序用户身份和管理端 `LoginUser` 分离；不得将小程序用户写入 `sys_user`。
- 小程序 token 与管理端 token 使用不同 audience、签发逻辑和 Redis key，禁止互相兼容。
- `openid` 只在同一 `appid` 内唯一；主查询使用 `(app_id, openid)`，`unionid` 允许为空，不能作为首期唯一主键。
- 小程序 JWT 只保存会话标识和 AppID，不保存 openid、unionid 或手机号；Redis 登录态与 JWT 必须同时校验。

## 社区字段与代码生成

- 小程序接口业务字段名和字段层级参考 `frontend/src/mock/modules/`，JSON 使用 camelCase；数据库字段使用 snake_case。
- 响应包装、分页、路径、状态枚举、错误码、列表封装、鉴权、数据归属、审核和隐私按项目规范执行，不从 Mock 复制。
- 可持久化字段按语义落表；`isLiked`、`hasVoted`、`selectedOptionId`、`reminder` 等用户态或聚合值按查询动态组装。
- 普通单表 CRUD 先通过 `ruoyi-generator` 生成 Domain、VO、DTO、Mapper、XML、Service/Impl、管理端 Controller、菜单 SQL 和管理页面，再补手写业务。
- 小程序 `/api/v1` 聚合 Controller 不复用生成器默认 Controller；复杂查询、状态机、事务、幂等、权限和外部调用手写。
- 生成前逐列配置查询、必填、控件和字典；DDL 变更后执行 `synchDb`。默认使用 ZIP 下载，不使用 `genValue` 写种子数据。
- 一期媒体使用本地文件存储，保留 OSS/CDN 和微信内容安全、订阅消息配置项；业务删除执行物理删除并通过清理任务回收图片文件。
