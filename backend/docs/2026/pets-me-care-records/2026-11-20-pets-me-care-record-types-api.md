# Pets Me 健康记录类型扩展 API 实现说明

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

健康记录从仅支持疫苗、驱虫扩展为 8 个稳定业务类型，并新增“洗护”。

枚举以根目录共享契约 v0.16 为准：

| 值 | 展示名 |
| --- | --- |
| `vaccine` | 疫苗 |
| `deworm` | 驱虫 |
| `neuter` | 绝育 |
| `checkup` | 体检 |
| `visit` | 就诊 |
| `grooming` | 洗护 |
| `medication` | 用药 |
| `other-treatment` | 其他治疗 |

`CareRecord.type` 与来源时间线 `TimelineEvent.careType` 必须使用同一枚举。图标、颜色和排序由前端维护，
后端只保证稳定值、展示字典和持久化约束。

## 二、后端改造

### 2.1 请求与业务校验

- `CreateCareRecordCommand.type` 的正则扩展为上述 8 个值。
- `PetService` 使用统一白名单 `PetCareTypes.SUPPORTED` 校验导入和修改。
- 不在请求层维护展示名；中文名称由 `pets_care_type` 字典提供给后台。

### 2.2 数据库

`pet_care_records.type` 的 `ck_pet_care_type` 扩展为 8 值。

`pet_timeline_events.care_type` 的 `ck_pet_timeline_source` 同步扩展为 8 值，确保：

- 手动时间线节点不携带 `care_type`。
- 来源为 `care` 的节点必须有合法 `care_type` 和唯一来源记录 ID。

全新库直接使用新版 `sql/pets-me-community.sql`。

现有库执行：

```bash
mysql -u root -p pets_me < sql/pets-me-care-types-2026-11-20.sql
```

升级脚本同时更新两个 CHECK 约束、`pets_care_type` 字典类型说明和 8 个字典项，可重复执行。

### 2.3 管理端

管理端健康记录继续直接返回 `type` 原值，字典项用于类型展示和筛选。无需新增专用配置接口；
若运营需要动态增删类型，必须另行设计小程序类型列表接口，并同步改变代码白名单和数据库约束。

## 三、兼容性

- 已存在的 `vaccine/deworm` 数据无需迁移。
- 新增数据可使用全部 8 个值。
- `nextDueAt` 对全部类型继续允许为空；`remindCareDue` 会扫描所有带 `next_due_at` 的记录，
  提醒文案的类型展示名统一由 `PetCareTypes.labelOf` 提供（后端自用；管理端展示仍取 `pets_care_type` 字典）。
- 管理端和真实数据库未执行升级脚本时，新增扩展类型会保存失败，因此应和前端版本同批部署。

## 四、验证

1. `grooming` 可通过 `POST /pets/{petId}/care-records` 创建。
2. 创建后自动生成的时间线节点 `careType=grooming`。
3. 既有疫苗记录创建和时间线同步不回归。
4. OpenAPI 快照显示 `CreateCareRecordCommand.type` 的完整枚举正则。
5. `PetCareTypesTest` 验证正则与白名单保持同步，并拒绝未知类型。

本地验证结果：

- `mvn -pl ruoyi-pets -am -Djava.version=17 -DskipTests compile` 通过。当前开发机仅有 JDK 17，
  正式提交前仍应在项目要求的 JDK 21 CI 中复验。
- `PetCareTypesTest` 2 例通过。
- `ApiDocsSnapshotTest` 通过，OpenAPI 快照中的 `type` 正则已更新为 8 个值。
- `CommunityFlowIntegrationTest` 已增加洗护写入和时间线投影断言并通过测试编译；
  当前机器未运行 MySQL/Redis，因此未执行该真实集成用例。

## 五、后端规范复核与修正（2026-11-20 复核）

复核结论：枚举、DDL 约束、字典与请求校验四处保持一致，`PetCareTypes` 作为唯一定义处，符合后端规范；
发现并修正一处文案缺陷：

- `PetsTaskService.label(type)` 原实现为 `"deworm".equals(type) ? "驱虫" : "疫苗"`，扩展到 8 类后，
  `grooming`/`checkup` 等类型的到期提醒会被写成「疫苗将在 X 到期」。
  现改为 `PetCareTypes.labelOf(type)`，并在 `PetCareTypes` 内维护 8 个展示名（后端自用），
  `PetCareTypesTest` 增加「每种类型都必须有展示名」断言。

复核同时确认：

- `pet_care_records.type` 与 `pet_timeline_events.care_type` 的 CHECK 约束均在主脚本和升级脚本中同步；
- `pets_care_type` 字典的主脚本、升级脚本与前端展示顺序一致；
- 时间线自动投影只复制 `care_type`，不复制展示名，避免字典变更后历史数据漂移。
