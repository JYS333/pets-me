# Pets Me 个宠档案隐私与照片墙 API 实现说明

> 文档类型：backend-implementation-contract
>
> 契约状态：in_review
>
> 实现状态：implemented
>
> 生效状态：pending
>
> 更新日期：2026-11-20
>
> 负责人：后端
>
> 替代关系：无
>
> 跨端唯一正文：[根目录 BACKEND_API_CONTRACT_DRAFT.md](../../../../BACKEND_API_CONTRACT_DRAFT.md)

## 一、目标

本轮后端需要补齐以下个宠档案能力：

1. 绝育状态支持单独控制是否公开。
2. 照片墙支持整体公开或关闭公开。
3. 照片墙支持 `1-a` 单张 1:1 模板。
4. 宠物只有一个封面时，默认返回单张照片墙。
5. 查询个宠权限时，不向无权访客泄露绝育状态、照片墙照片和墙配置。
6. 宠物喜爱统计返回非空更新时间。

接口字段以根目录共享契约 v0.14 为准，本文件只记录后端落位和实施要求。

## 二、数据库变更

`pets` 表新增：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `neutered_visible` | `TINYINT(1)` | `0` | 是否公开绝育状态 |
| `wall_public` | `TINYINT(1)` | `1` | 是否公开照片墙 |

建议迁移 SQL：

```sql
ALTER TABLE pets
  ADD COLUMN neutered_visible TINYINT(1) NOT NULL DEFAULT 0
    COMMENT '是否公开绝育状态' AFTER neutered,
  ADD COLUMN wall_public TINYINT(1) NOT NULL DEFAULT 1
    COMMENT '是否公开照片墙' AFTER timeline_public;
```

`wall_public` 默认 `true` 以保持现有宠物公开照片行为；`neutered_visible` 默认 `false` 与现有“仅自己可见”文案一致。

`pet_photo_walls` 不需要新增公开字段，公开开关统一维护在 `pets.wall_public`。

## 三、请求与响应

### 3.1 创建宠物

在 `CreatePetCommand` 增加：

- `Boolean isNeuteredVisible`
- `Boolean wallPublic`

默认值：

- `isNeuteredVisible=null/false` 时写 `0`。
- `wallPublic=null/true` 时写 `1`。

创建时：

- 将两个字段写入 `pets`。
- 若前端传入 `wall`，按现有逻辑保存墙配置。
- 若未传 `wall`，仍需让详情响应具备默认照片墙：只有一张照片时返回 `1-a`、`mode=multi`、`photoIds=[该照片]`。

### 3.2 更新宠物

在 `PatchPetCommand` 增加：

- `Boolean isNeuteredVisible`
- `Boolean wallPublic`

字段为 `null` 时不修改；布尔值明确写入。照片墙公开开关不增加独立管理接口。

### 3.3 详情响应

`PetSummary` 增加：

- `isNeuteredVisible`
- `wallPublic`

访问规则：

| 访问者 | `neutered` | `photos` | `wall` |
| --- | --- | --- | --- |
| 主管理员 | 实际值 | 全部照片 | 实际墙配置 |
| 共同养护成员 | 实际值 | 全部照片 | 实际墙配置 |
| 访客且状态公开 | 实际值 | `wallPublic=true` 时全部公开照片，否则 `[]` | 未公开时为 `null` |
| 访客且状态未公开 | `null` | `wallPublic=true` 时全部公开照片，否则 `[]` | 未公开时为 `null` |

`avatarUrl` 始终可作为宠物封面返回，不受 `wallPublic` 影响。

## 四、单张照片墙

后端照片墙校验需要：

- `WALL_MULTI_COUNTS` 增加 `1`。
- 新增合法模板 `1-a`，计算结果为 1 张照片。
- `mode=multi` 时允许 `1-a`，`photoIds` 恰好 1 项。
- `mode=single` 仍只支持 `4/9` 张切割模板。

当宠物只有封面一张照片：

```json
{
  "layoutId": "1-a",
  "mode": "multi",
  "photoIds": ["封面照片 ID"],
  "singlePhotoId": "封面照片 ID",
  "gap": 3
}
```

前端详情页会兼容旧墙配置：若当前可见照片只有一张，即使后端仍返回旧的多宫格墙，也按 `1-a` 展示。

## 五、喜爱统计

`GET /pets/{petId}/popularity` 保持路径不变，但 `PetPopularity` 需要补充：

- `weekEnd`
- `updatedAt`

`updatedAt` 规则：

1. 优先返回当前周 `pet_weekly_stats.updated_at`。
2. 当前周尚无统计行时，服务端应确保创建零值统计行后返回其 `updated_at`。
3. `weekEnd` 返回 `weekStart + 6 天`。
4. `updatedAt` 必须非空，前端不再接受空字符串。

文案层已将“获赞”调整为“获得喜爱数”，接口字段 `likeCount/weeklyLikeCount` 不变。

## 六、前端兼容

- 创建和编辑页已经提交 `isNeuteredVisible`、`wallPublic`。
- 前端详情页在访客无权限时额外隐藏照片墙，但后端仍必须执行字段级过滤。
- 主页不提供公开开关，只展示当前访问者有权看到的内容。
- 当前端拿到 `updatedAt` 后可直接展示真实更新时间。

## 七、测试与验收

后端至少覆盖：

1. 创建时设置 `isNeuteredVisible` 和 `wallPublic`，详情响应正确回显。
2. 编辑时单独切换两个公开字段，其他档案字段不变。
3. 访客读取未公开绝育状态时 `neutered=null`。
4. 访客读取未公开照片墙时 `photos=[]`、`wall=null`，封面仍可读取。
5. 主管理员和共同养护成员始终可读取真实绝育状态与完整照片墙。
6. 只有一张照片时默认返回并允许保存 `1-a` 单张墙。
7. 照片墙编辑保存 `1-a` 后，详情返回 1 张照片和 1:1 模板。
8. 喜爱统计返回 `weekEnd` 和非空 `updatedAt`。

前端对应能力已实现；后端完成后关闭相关前端 Mock 并完成联调。

## 八、后端落位与验证（2026-11-20 已完成）

代码落位：

| 项 | 落位 |
| --- | --- |
| 数据库 | `sql/pets-me-community.sql` 的 `pets` 建表新增 `neutered_visible`/`wall_public`；存量库执行一次性升级脚本 `sql/pets-me-pet-profile-2026-11-20.sql` |
| 实体与入参 | `Pet` 增加 `neuteredVisible`/`wallPublic`；`CreatePetCommand`、`PatchPetCommand` 增加同名 `isNeuteredVisible`（`Boolean`）与 `wallPublic`（`Boolean`） |
| 默认值 | 创建时 `isNeuteredVisible` 非 `true` 即写 `0`；`wallPublic` 非 `false` 即写 `1`（保持既有公开照片行为） |
| 字段级过滤 | `PetService.toSummary`/`toDetail` 按 `PetAccess.Role` 过滤：访客在未公开时 `neutered=null`、`photos=[]`、`wall=null`，`avatarUrl` 始终返回；主管理员与共同养护成员始终可见真实值 |
| 单张照片墙 | `WALL_MULTI_COUNTS` 增加 `1`，`layoutId=1-a` 合法；只有一张照片且未保存墙配置时，详情直接回退为 `1-a` 单张 1:1 |
| 喜爱统计 | `RankingService.popularity` 返回 `weekEnd`（`weekStart+6`）与非空 `updatedAt`（当前周统计行，缺失时补零值行，并发插入冲突回读） |
| 公开主页卡片 | `ProfileService.toPetSummaryCard` 同样按访客口径输出，不泄露绝育状态与照片墙 |

验证记录（2026-11-20，本地 MySQL/Redis 真实集成测试 `PetPrivacyIntegrationTest`，5 例全通过）：

1. 默认不公开绝育：作者可见 `neutered=true` 与 `1-a` 单张墙；访客得到 `neutered=null`、`photos=[]`、`wall=null`，封面仍可读。
2. 共同养护成员始终可读真实绝育状态与完整照片墙。
3. `PATCH` 只切换 `isNeuteredVisible`/`wallPublic`，其他档案字段不变，切换后访客可见。
4. 照片墙保存 `1-a` 成功；`mode=single` 传 `1-a` 仍按「只支持 4/9」拒绝（400）。
5. `GET /pets/{petId}/popularity` 返回 `weekStart`/`weekEnd`/非空 `updatedAt`，计数为 0 时不报错。

`PetPrivacyIntegrationTest` 覆盖上述五项，`mvn -pl ruoyi-front -am test` 通过；前端对应 Mock 均为关闭状态（`pet.detail`/`pet.save`/`pet.popularity`）。
