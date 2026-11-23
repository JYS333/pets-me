# Pets Me 固定页面分享配置实现说明

> 文档类型：shared-contract
>
> 契约状态：in_review
>
> 实现状态：verified
>
> 生效状态：active
>
> 更新日期：2026-11-23
>
> 负责人：前端、后端
>
> 替代关系：无

## 一、范围

本能力只维护没有业务内容变量的固定页面分享信息，当前包括：

| 页面 | 配置键 | 默认链接 |
| --- | --- | --- |
| 社区首页 | `share-home` | `/pages/community/index` |
| 我的页 | `share-mine` | `/pages/mine/index` |

帖子详情、投票详情、个宠主页和个人主页继续由小程序根据当前内容动态生成分享标题、图片和链接。

## 二、数据模型

表 `pm_share_config`：

| 字段 | 说明 |
| --- | --- |
| `config_key` | 页面唯一配置键，创建后不可修改 |
| `page_name` | 管理端辨识用页面名称 |
| `enabled` | 是否允许当前页分享 |
| `title` | 分享标题 |
| `image_url` | 端内静态资源路径或稳定业务图片地址 |
| `link_path` | 小程序站内页面路径 |
| `remark` | 管理备注 |
| `created_by` / `updated_by` | 管理端操作人 |
| `created_at` / `updated_at` | 创建和更新时间 |

配置键只允许小写字母、数字和连字符。启用分享时标题和站内链接必填，链接必须以单个 `/` 开头。

## 三、小程序接口

`GET /api/v1/share-configs?key=share-home`，匿名。

响应：

```json
{
  "code": 0,
  "msg": "success",
  "data": {
    "configKey": "share-home",
    "enabled": true,
    "title": "Pets Me｜小世界，大陪伴。",
    "imageUrl": "/static/images/share-default.jpg",
    "link": "/pages/community/index"
  }
}
```

- 配置不存在时 `data` 字段缺省（统一信封 `@JsonInclude(NON_NULL)`，等价于 `data=null`）。
- `enabled=false` 时仍返回配置，小程序据此隐藏分享菜单。
- 缺失 `key` 参数、`key` 含大写或下划线时返回 HTTP `400` + 业务码 `1001`。
- 接口不可用时小程序继续使用本地默认值，不阻断分享。

调用示例：

```bash
# 首页固定分享配置（匿名）
curl -sS 'http://60.205.106.113:8080/api/v1/share-configs?key=share-home'

# 我的页
curl -sS 'http://60.205.106.113:8080/api/v1/share-configs?key=share-mine'
```

> 小程序侧 `src/service/share.js` 用 `GET /share-configs` + query 参数 `key` 调用；不要再使用
> v0.17 的路径参数形式 `GET /share-configs/{configKey}`，该形式已下线。

## 四、管理端接口

路径：`/pet-admin/share-configs`

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| `GET` | `/list` | `pets:shareConfig:list` | 配置列表 |
| `GET` | `/{id}` | `pets:shareConfig:list` | 配置详情 |
| `POST` | `/` | `pets:shareConfig:add` | 新增配置 |
| `PUT` | `/{id}` | `pets:shareConfig:edit` | 编辑配置 |
| `DELETE` | `/{ids}` | `pets:shareConfig:remove` | 物理删除 |

管理页面：`ruoyi-ui/src/views/pets/share-configs/index.vue`。菜单为 21043，按钮菜单为 21044–21046。

配置键在新增时手工填写（文本框），服务端没有单独的「配置键字典」；页面图片配置
（`views/pets/page-assets/index.vue`）的上传弹窗同样改为直接输入 key，查询区的 key 下拉选项
来自数据库中已配置的 key，只用于筛选。

## 五、部署

1. 执行 `sql/pets-me-share-config-2026-11-20.sql` 建表，并迁移旧的 `community_home`/`mine_home` 为 `share-home`/`share-mine`。
2. 执行 `sql/pets-me-community-menus.sql` 更新分享配置菜单与权限。
3. 更新 `ruoyi-front`、`ruoyi-admin` 和 `ruoyi-ui` 产物。
4. 小程序端确保 `src/static/images/share-default.jpg` 已随包发布，或在管理页替换为稳定业务图片地址。

## 六、验证

- `ShareConfigServiceTest` 5 例通过（配置键规则、启用必填、编辑不可改键、停用仍返回）。
- `ShareConfigIntegrationTest` 3 例通过：匿名按 `key` 取配置、停用配置仍返回 `enabled=false`、
  未配置 key 时 `data` 字段缺省、缺参数/非法 key 返回 400/`1001`。
- `ApiDocsSnapshotTest` 通过并写入分享配置路径与响应模型（query 参数 `key`）。
- 匿名放行：`FrontSecurityConfig` 已把 `/api/v1/share-configs` 加进 GET 白名单，无需 Token。
- 数据库脚本 `sql/pets-me-share-config-2026-11-20.sql` 可重复执行：建表 + 旧 key
  `community_home`/`mine_home` 幂等迁移为 `share-home`/`share-mine` + 默认种子。
