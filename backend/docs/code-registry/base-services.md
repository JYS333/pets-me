# 基础数据获取登记

> 优先通过 Service 接口获取基础数据，不要在业务代码中直接拼查 `sys_*` 表。缓存结论来自当前实现。

## 查询用户

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `ISysUserService.selectUserList` | `List<SysUser> selectUserList(SysUser user)` | 按条件查询用户，应用数据范围 | 无 |
| `ISysUserService.selectAllocatedList` | `List<SysUser> selectAllocatedList(SysUser user)` | 查询已分配指定角色的用户 | 无 |
| `ISysUserService.selectUnallocatedList` | `List<SysUser> selectUnallocatedList(SysUser user)` | 查询未分配指定角色的用户 | 无 |
| `ISysUserService.selectUserByUserName` | `SysUser selectUserByUserName(String userName)` | 登录、鉴权场景按用户名查询 | 无 |
| `ISysUserService.selectUserById` | `SysUser selectUserById(Long userId)` | 按用户 ID 查询 | 无 |
| `ISysUserService.checkUserNameUnique` | `boolean checkUserNameUnique(SysUser user)` | 校验用户名唯一 | 无 |
| `ISysUserService.checkPhoneUnique` | `boolean checkPhoneUnique(SysUser user)` | 校验手机号唯一 | 无 |
| `ISysUserService.checkEmailUnique` | `boolean checkEmailUnique(SysUser user)` | 校验邮箱唯一 | 无 |
| `ISysUserService.checkUserDataScope` | `void checkUserDataScope(Long userId)` | 校验当前用户是否有目标用户数据权限 | 无 |
| `ISysUserService.selectUserRoleGroup` | `String selectUserRoleGroup(String userName)` | 返回逗号拼接的角色名 | 无 |
| `ISysUserService.selectUserPostGroup` | `String selectUserPostGroup(String userName)` | 返回逗号拼接的岗位名 | 无 |

## 查询当前登录用户

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `TokenService.getLoginUser` | `LoginUser getLoginUser(HttpServletRequest request)` | 从 Authorization Header 解析 JWT 标识并按 Redis key 获取完整登录用户 | Redis，默认 30 分钟 |
| `SecurityUtils.getLoginUser` | `LoginUser getLoginUser()` | 从 Spring Security 上下文获取当前用户 | 当前请求内 |
| `SecurityUtils.getUserId` | `Long getUserId()` | 获取当前用户 ID | 当前请求内 |
| `SecurityUtils.getDeptId` | `Long getDeptId()` | 获取当前用户部门 ID | 当前请求内 |

## 查询组织与部门

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `ISysDeptService.selectDeptList` | `List<SysDept> selectDeptList(SysDept dept)` | 按条件查询部门，应用数据范围 | 无 |
| `ISysDeptService.selectDeptTreeList` | `List<TreeSelect> selectDeptTreeList(SysDept dept)` | 查询并转换成前端部门树 | 无 |
| `ISysDeptService.buildDeptTree` | `List<SysDept> buildDeptTree(List<SysDept> depts)` | 将部门列表构造为树 | 无 |
| `ISysDeptService.selectDeptById` | `SysDept selectDeptById(Long deptId)` | 按部门 ID 查询 | 无 |
| `ISysDeptService.selectNormalChildrenDeptById` | `int selectNormalChildrenDeptById(Long deptId)` | 查询正常状态的子部门数量 | 无 |
| `ISysDeptService.checkDeptDataScope` | `void checkDeptDataScope(Long deptId)` | 校验当前用户对目标部门的数据权限 | 无 |

## 查询角色、菜单与权限

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `SysPermissionService.getRolePermission` | `Set<String> getRolePermission(SysUser user)` | 计算用户角色标识集合 | 无；结果写入登录用户缓存 |
| `SysPermissionService.getMenuPermission` | `Set<String> getMenuPermission(SysUser user)` | 计算用户权限字符集合 | 无；结果写入登录用户缓存 |
| `ISysRoleService.selectRolesByUserId` | `List<SysRole> selectRolesByUserId(Long userId)` | 查询用户角色并标记已分配角色 | 无 |
| `ISysRoleService.selectRolePermissionByUserId` | `Set<String> selectRolePermissionByUserId(Long userId)` | 查询用户角色权限标识 | 无 |
| `ISysRoleService.selectRoleAll` | `List<SysRole> selectRoleAll()` | 查询全部角色，应用数据范围 | 无 |
| `ISysMenuService.selectMenuTreeByUserId` | `List<SysMenu> selectMenuTreeByUserId(Long userId)` | 查询用户可见菜单树 | 无 |
| `ISysMenuService.selectMenuPermsByUserId` | `Set<String> selectMenuPermsByUserId(Long userId)` | 查询用户菜单权限字符 | 无 |
| `ISysMenuService.selectMenuPermsByRoleId` | `Set<String> selectMenuPermsByRoleId(Long roleId)` | 查询角色菜单权限字符 | 无 |
| `ISysMenuService.buildMenus` | `List<RouterVo> buildMenus(List<SysMenu> menus)` | 将菜单转换为前端路由 | 无 |

## 查询字典

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `ISysDictTypeService.selectDictDataByType` | `List<SysDictData> selectDictDataByType(String dictType)` | 按字典类型获取字典项 | 先读 Redis `sys_dict:*`，未命中查库后回填 |
| `ISysDictDataService.selectDictLabel` | `String selectDictLabel(String dictType, String dictValue)` | 字典值转标签 | 依赖字典缓存 |
| `DictUtils.getDictLabel` | `String getDictLabel(String dictType, String dictValue)` | 轻量转换字典值，支持逗号分隔多值 | Redis |
| `DictUtils.getDictValue` | `String getDictValue(String dictType, String dictLabel)` | 轻量转换字典标签，支持逗号分隔多值 | Redis |
| `ISysDictTypeService.resetDictCache` | `void resetDictCache()` | 清空并重新加载全部字典缓存 | Redis |

## 查询系统参数

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `ISysConfigService.selectConfigByKey` | `String selectConfigByKey(String configKey)` | 按参数键读取配置值 | Redis `sys_config:*`，未命中查库后回填 |
| `ISysConfigService.selectCaptchaEnabled` | `boolean selectCaptchaEnabled()` | 读取 `sys.account.captchaEnabled`，缺省为开启 | Redis |
| `ISysConfigService.resetConfigCache` | `void resetConfigCache()` | 清空并重新加载全部参数缓存 | Redis |

## 在线用户

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `SysUserOnlineController.list` | `TableDataInfo list(String ipaddr, String userName)` | 扫描 `login_tokens:*` 并过滤在线用户 | Redis |
| `ISysUserOnlineService.loginUserToUserOnline` | `SysUserOnline loginUserToUserOnline(LoginUser user)` | 将登录态对象转换为在线用户视图 | 无 |

> 当前在线用户列表方法的两个请求参数都声明为 `@RequestParam("ipaddr")`，用户名过滤实际不可用，已登记到 `changelog.md`。

## 宠物社区基础能力

| 方法入口 | 签名 | 说明 | 缓存 |
|---|---|---|---|
| `ProfileService.getUser` | `User getUser(long userId)` | 幂等创建并返回当前用户社区资料与统计 | 无 |
| `PetService.listMine` | `List<PetProfile> listMine(long userId)` | 主人宠物列表和到期提醒投影 | 无 |
| `PetService.requireOwnedPet` | `Pet requireOwnedPet(long petId, long userId)` | 统一校验宠物归属 | 无 |
| `MediaStorageService.requireOwnedFile` | `MediaFile requireOwnedFile(long userId, long fileId)` | 回查媒体归属和可用状态 | 无 |
| `CommunityService.feed` | `CursorPage<PostView> feed(...)` | 公开 Feed、用户态和游标分页 | 无 |
| `VoteService.participate` | `PostView participate(long userId, long voteId, ...)` | 行锁、唯一约束、计数事务和理由校验 | 无 |
| `MessageService.createService` | `void createService(...)` | 使用 `dedupe_key` 幂等创建服务消息 | 数据库唯一约束 |
| `AvatarService.render` | `AvatarResult render(long petId)` | 本地异步形象合成与状态回写 | 无 |
| `PetsTaskService` | `closeExpiredVotes/sendCareReminders/...` | Quartz 可重入任务入口 | 数据库幂等键 |
| `RegionService.listTree` | `List<ProvinceLevel> listTree(boolean enabledOnly)` | 省市区三级树（id/code/名称），小程序只取启用项 | 整表内存索引，写操作失效 |
| `RegionService.matchProvince` | `RegionRef matchProvince(String rawName)` | IP 库省名 → `pm_region` 稳定 id/code（去行政后缀归一化） | 同上 |
| `IpRegionService.provinceOf` | `RegionRef provinceOf(String ip)` | 本地 ip2region v4 xdb 二分查 IP 省份；境外/内网/非法 IP 返回 null | ip→结果 LRU 8192 |
| `ContentRegionResolver.currentProvince` | `RegionRef currentProvince()` | `ruoyi-front` 内容发布地省份取数入口（含真实客户端 IP 提取） | 无 |
| `RegionSupport.apply` | `void apply(Post post, RegionRef region)` | 统一写 `province_id`/`province_name` 快照，解析不到写 NULL | 无 |
