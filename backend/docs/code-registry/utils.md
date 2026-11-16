# 公共工具类登记

> 收录无状态或可直接复用的公共能力。使用前仍应检查异常语义和线程上下文要求。

## 字符串、日期与数值

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `String nvl(T value, T defaultValue)` | 空值时返回默认值 | 继承 Apache Commons StringUtils |
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `boolean isEmpty(String str)` | 字符串空判断 | 同时有集合、数组、Map 重载 |
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `String hide(CharSequence str, int startInclude, int endExclude)` | 隐藏指定区间内容 | 可用于一般脱敏 |
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `String format(String template, Object... params)` | 使用 `{}` 占位符格式化 | 项目内日志/提示常用 |
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `String convertToCamelCase(String name)` | 下划线命名转驼峰 | 代码生成和字段转换常用 |
| StringUtils | `com.ruoyi.common.utils.StringUtils` | `String toUnderScoreCase(String str)` | 驼峰转下划线 | 代码生成常用 |
| DateUtils | `com.ruoyi.common.utils.DateUtils` | `Date getNowDate()` | 获取当前时间 | 无 |
| DateUtils | `com.ruoyi.common.utils.DateUtils` | `String dateTimeNow(String format)` | 按格式输出当前时间 | 每次创建 `SimpleDateFormat`，不共享实例 |
| DateUtils | `com.ruoyi.common.utils.DateUtils` | `Date parseDate(Object str)` | 自动尝试多种日期格式 | 无 |
| DateUtils | `com.ruoyi.common.utils.DateUtils` | `int differentDaysByMillisecond(Date date1, Date date2)` | 按毫秒差计算天数 | 无 |
| DateUtils | `com.ruoyi.common.utils.DateUtils` | `Date toDate(LocalDateTime temporalAccessor)` | `LocalDateTime` 转 `Date` | 无 |
| Arith | `com.ruoyi.common.utils.Arith` | `double add(double v1, double v2)` | 基于 BigDecimal 的精确加法 | 返回 double；高精度金额场景应直接使用 BigDecimal |
| Arith | `com.ruoyi.common.utils.Arith` | `double div(double v1, double v2, int scale)` | 指定精度除法 | 默认除法精度为 10 |
| SqlUtil | `com.ruoyi.common.utils.sql.SqlUtil` | `String escapeOrderBySql(String value)` | 校验并返回排序字段 | 防注入校验，最大长度 500 |

## 安全、会话与脱敏

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `LoginUser getLoginUser()` | 获取当前登录用户 | 未登录抛 `ServiceException(401)` |
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `Long getUserId()` | 获取当前用户 ID | 依赖请求安全上下文 |
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `String encryptPassword(String password)` | BCrypt 加密密码 | 每次创建编码器，线程安全 |
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `boolean matchesPassword(String rawPassword, String encodedPassword)` | 校验原始密码与密文 | 无 |
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `boolean hasPermi(String permission)` | 判断当前用户是否具备权限 | 支持通配和 `*:*:*` |
| SecurityUtils | `com.ruoyi.common.utils.SecurityUtils` | `boolean hasRole(String role)` | 判断当前用户是否具备角色 | `admin` 视为超级管理员 |
| DesensitizedUtil | `com.ruoyi.common.utils.DesensitizedUtil` | `String password(String password)` | 将密码替换为等长星号 | 无 |
| DesensitizedUtil | `com.ruoyi.common.utils.DesensitizedUtil` | `String carLicense(String carLicense)` | 对普通/新能源车牌中间位脱敏 | 无 |
| IdUtils | `com.ruoyi.common.utils.uuid.IdUtils` | `String simpleUUID()` | 生成无横线 UUID | 无 |
| IdUtils | `com.ruoyi.common.utils.uuid.IdUtils` | `String fastUUID()` | 生成快速 UUID 字符串 | 登录 token 标识使用 |
| IdUtils | `com.ruoyi.common.utils.uuid.IdUtils` | `Long snowflakeId()` | 生成雪花 ID | 方法同步 |
| ServletUtils | `com.ruoyi.common.utils.ServletUtils` | `HttpServletRequest getRequest()` | 获取当前请求 | 非请求线程可能返回 `null` |
| ServletUtils | `com.ruoyi.common.utils.ServletUtils` | `Map<String, String> getParamMap(ServletRequest request)` | 获取参数并拼接数组值 | 无 |
| ServletUtils | `com.ruoyi.common.utils.ServletUtils` | `String getClientIP()` | 获取客户端 IP | 委托 Hutool JakartaServletUtil |
| IpUtils | `com.ruoyi.common.utils.ip.IpUtils` | `String getIpAddr()` | 从当前请求获取客户端 IP | 支持代理头 |
| IpUtils | `com.ruoyi.common.utils.ip.IpUtils` | `boolean internalIp(String ip)` | 判断内网 IP | 支持 10/8、172.16/12、192.168/16 |
| IpUtils | `com.ruoyi.common.utils.ip.IpUtils` | `boolean isMatchedIp(String filter, String ip)` | 按精确 IP、通配或网段匹配 | 登录黑名单使用 |

## 分页、字典与国际化

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| PageUtils | `com.ruoyi.common.utils.PageUtils` | `void startPage()` | 从请求参数启动 PageHelper 分页 | 必须在查询前调用 |
| PageUtils | `com.ruoyi.common.utils.PageUtils` | `void clearPage()` | 清理分页线程变量 | 异常/异步链路需注意清理 |
| DictUtils | `com.ruoyi.common.utils.DictUtils` | `String getDictLabel(String dictType, String dictValue)` | 字典值转标签 | 数据来自 Redis |
| DictUtils | `com.ruoyi.common.utils.DictUtils` | `String getDictValue(String dictType, String dictLabel)` | 字典标签转值 | 数据来自 Redis |
| DictUtils | `com.ruoyi.common.utils.DictUtils` | `void clearDictCache()` | 清空所有字典缓存 | 无 |
| MessageUtils | `com.ruoyi.common.utils.MessageUtils` | `String message(String code, Object... args)` | 获取国际化消息 | 依赖 Spring `MessageSource` |

## 文件与 HTTP

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| FileUploadUtils | `com.ruoyi.common.utils.file.FileUploadUtils` | `String upload(String baseDir, MultipartFile file)` | 使用默认扩展名白名单保存上传文件 | 返回 `/profile/...` 路径 |
| FileUploadUtils | `com.ruoyi.common.utils.file.FileUploadUtils` | `String upload(String baseDir, MultipartFile file, String[] allowedExtension)` | 指定扩展名白名单上传 | 默认单文件上限 50 MB |
| FileUploadUtils | `com.ruoyi.common.utils.file.FileUploadUtils` | `void assertAllowed(MultipartFile file, String[] allowedExtension)` | 校验文件大小和扩展名 | 不替代真实文件内容检测 |
| FileUtils | `com.ruoyi.common.utils.file.FileUtils` | `boolean checkAllowDownload(String resource)` | 校验下载路径和扩展名 | 禁止 `..` 和未允许类型 |
| FileUtils | `com.ruoyi.common.utils.file.FileUtils` | `String getName(String fileName)` | 从 Unix/Windows 路径取文件名 | 无 |
| FileUtils | `com.ruoyi.common.utils.file.FileUtils` | `void writeBytes(String filePath, OutputStream os)` | 将本地文件写入响应流 | 会关闭输出流 |
| FileUtils | `com.ruoyi.common.utils.file.FileUtils` | `boolean deleteFile(String filePath)` | 删除单个本地文件 | 不可恢复 |
| ImageUtils | `com.ruoyi.common.utils.file.ImageUtils` | `byte[] getImage(String imagePath)` | 读取图片字节 | 支持本地/远程地址，使用前确认输入可信 |
| EscapeUtil | `com.ruoyi.common.utils.html.EscapeUtil` | `String clean(String content)` | 清理危险 HTML | XSS 相关 |
| HttpHelper | `com.ruoyi.common.utils.http.HttpHelper` | `String getBodyString(ServletRequest request)` | 读取请求体字符串 | 需配合可重复读包装器 |

## 反射、Bean、线程与 Excel

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| BeanUtils | `com.ruoyi.common.utils.bean.BeanUtils` | `void copyBeanProp(Object dest, Object src)` | 复制同名属性 | 仅项目自定义实现 |
| BeanValidators | `com.ruoyi.common.utils.bean.BeanValidators` | `void validateWithException(Validator validator, Object object, Class<?>... groups)` | 执行 Bean Validation 并抛异常 | 导入场景使用 |
| ReflectUtils | `com.ruoyi.common.utils.reflect.ReflectUtils` | `E invokeGetter(Object obj, String propertyName)` | 反射读取属性 | 无 |
| ReflectUtils | `com.ruoyi.common.utils.reflect.ReflectUtils` | `void invokeSetter(Object obj, String propertyName, E value)` | 反射写属性 | 无 |
| SpringUtils | `com.ruoyi.common.utils.spring.SpringUtils` | `T getBean(Class<T> clz)` | 从 Spring 容器获取 Bean | 非请求线程可使用 |
| SpringUtils | `com.ruoyi.common.utils.spring.SpringUtils` | `T getAopProxy(T invoker)` | 获取代理对象 | 解决同类调用 AOP 不生效 |
| Threads | `com.ruoyi.common.utils.Threads` | `void shutdownAndAwaitTermination(ExecutorService pool)` | 优雅关闭线程池 | 无 |
| ExcelUtil | `com.ruoyi.common.utils.poi.ExcelUtil` | `List<T> importExcel(InputStream is)` | 按 `@Excel` 注解导入 Excel | 结果依赖实例初始化配置 |
| ExcelUtil | `com.ruoyi.common.utils.poi.ExcelUtil` | `AjaxResult exportExcel(List<T> list, String sheetName)` | 导出 Excel 并返回文件信息 | 通常由 Controller 调用 |
| ExceptionUtil | `com.ruoyi.common.utils.ExceptionUtil` | `String getRootErrorMessage(Exception e)` | 获取根异常消息 | 无 |

## 公共缓存组件

| 类名 | 路径 | 方法签名 | 功能说明 | 备注 |
|---|---|---|---|---|
| RedisCache | `com.ruoyi.common.core.redis.RedisCache` | `void setCacheObject(String key, T value)` | 写入普通缓存对象 | Spring Bean，不是静态工具类 |
| RedisCache | `com.ruoyi.common.core.redis.RedisCache` | `void setCacheObject(String key, T value, Integer timeout, TimeUnit timeUnit)` | 写入带 TTL 的缓存对象 | 推荐所有临时状态显式设置 TTL |
| RedisCache | `com.ruoyi.common.core.redis.RedisCache` | `T getCacheObject(String key)` | 读取缓存对象 | 反序列化类型由调用方保证 |
| RedisCache | `com.ruoyi.common.core.redis.RedisCache` | `boolean deleteObject(String key)` | 删除单个 key | 无 |
| RedisCache | `com.ruoyi.common.core.redis.RedisCache` | `Collection<String> keys(String pattern)` | 按模式扫描 key | 大 key 空间避免全量扫描 |
