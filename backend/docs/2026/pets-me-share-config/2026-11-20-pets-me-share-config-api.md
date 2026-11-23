# Pets Me 固定页面分享配置实现说明

> 文档类型：shared-contract
>
> 契约状态：in_review
>
> 实现状态：implemented
>
> 生效状态：pending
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

- 配置不存在时 `data=null`。
- `enabled=false` 时仍返回配置，小程序据此隐藏分享菜单。
- 接口不可用时小程序继续使用本地默认值，不阻断分享。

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

## 五、部署

1. 执行 `sql/pets-me-share-config-2026-11-20.sql` 建表，并迁移旧的 `community_home`/`mine_home` 为 `share-home`/`share-mine`。
2. 执行 `sql/pets-me-community-menus.sql` 更新分享配置菜单与权限。
3. 更新 `ruoyi-front`、`ruoyi-admin` 和 `ruoyi-ui` 产物。
4. 小程序端确保 `src/static/images/share-default.jpg` 已随包发布，或在管理页替换为稳定业务图片地址。

## 六、验证

- `ruoyi-pets` 全量测试 38 例通过，其中 `ShareConfigServiceTest` 5 例。
- Java 模块编译通过。
- `ApiDocsSnapshotTest` 通过并写入分享配置路径与响应模型。
- 前端 `check:components`、`check:routes` 和微信小程序生产构建通过。
