# 宠物分类与 MBTI 内容落库差异评审（2026-11-17）

> 文档类型：backend-design
>
> 契约状态：in_review
>
> 实现状态：implemented（DDL、种子脚本、前端代码与后端 Java 均已同步；宠物主流程的其余 v3 迁移仍未完成）
>
> 生效状态：active（数据准备与内容事实源已按本文收敛）
>
> 更新日期：2026-11-17
>
> 负责人：后端、前端
>
> 替代关系：无

## 1. 输入

本轮新增三份内容文档，内容声明可直接入库：

| 文档 | 内容 | 规模 |
| --- | --- | --- |
| `backend/docs/2026/宠物分类.md` | 宠物一二级分类树，含搜索别名与合规提示 | 10 一级 / 110 二级 |
| `backend/docs/2026/宠物MBTI-题库与计分规则.md` | 4 维 16 型定义、计分规则、题库 | 64 基础题 + 8 决胜题 |
| `backend/docs/2026/宠物MBTI-16型结果.md` | 16 型英文词、中文名、画像、标签、相处建议 | 16 型 |

对照基线：`sql/pets-me-community.sql`（schema v3.0）、`sql/pets-me-community-mbti.sql`、
`2026-11-17-pets-me-schema-v3-design.md`、根目录 `BACKEND_API_CONTRACT_DRAFT.md` §4.18–4.20 / §5.7 / §5.35–5.37、
前端 `src/constants/mbti.js`、`src/mock/modules/petCategories.js`、`src/mock/modules/mbtiQuestions.js`。

## 2. 结论摘要

1. **分类树：无结构冲突。** `pm_pet_category` 的 `id/parent_id/level/code/name/aliases/enabled/sort_order`
   已经覆盖文档需求（含"括号内别名存 alias 字段"与"猛兽默认 `enabled=0`"），此前只是没有种子数据。
   → 直接生成 `sql/pets-me-community-pet-categories.sql`，表结构不变。
2. **MBTI 题库：无结构冲突。** 文档题库的维度、题数、决胜题设计与 `mbti_questions` 一致，差异只在措辞
   （文档用半角 `/` 分隔，Mock 用"或"）。→ 以文档为内容事实源灌库，并把 Mock 文案对齐到文档。
3. **16 型文案：全量内容冲突。** 位键（`bit_key`）映射完全一致，但 16 型中有 14 型的类型词、
   中文名、画像、标签或建议与前端常量不同。→ 以新文档为准，重写前端常量，`bit_key` 语义不变，
   因此历史结果与新文案不冲突。
4. **文档"入库建议表结构"与 DDL 有差异，评估后保留 DDL、补两张缺失能力。**
   → 新增 `mbti_types`（承载 16 型文案，解决"只有 `type_code` 无法校验与展示"的问题），
   新增 `pets.mbti_bit_key`（`PetMbtiSummary` 契约要 `bitKey`，避免宠物列表回落实时聚合），
   题库 `option_a/option_b/pole_a/pole_b` 四列保留原有的 `options` JSON 方案。

## 3. 差异矩阵

### 3.1 分类树

| 项 | 文档 | 既有设计 | 处理 |
| --- | --- | --- | --- |
| 分类规模 | 文末写"共 10 个一级、102 个二级" | —— | 文档算错：清单实为 110 个二级，102 是"默认启用"的数量。已修正文档 |
| 别名存储 | 括号内为别名，入库存 alias 字段 | `aliases` JSON | 一致，别名全部落入 `aliases`，`name` 只放规范名 |
| 猛兽合规 | 建议 `enabled=0` | `enabled` 列已存在 | 一致，一级分类与其 7 个二级全部 `enabled=0` |
| 球蟒 | 备注为 CITES 附录物种 | 无种子 | 按备注落 `enabled=0`（与前端 Mock 既有处理一致） |
| 兜底行 | "每个物种均有其他兜底" | —— | 10 个一级分类均有一行兜底。⚠️ 龙猫与豚鼠的兜底行名为「其他」，与其余「其他 XX」不一致，见 §6 |
| 二级 id | 未规定 | 注释示例 `cat-1` | 采用 `一级 id-序号`，与前端 Mock 完全一致，`sort_order` 单独维护展示顺序 |

### 3.2 MBTI 题库

| 项 | 文档 | 既有设计 | 处理 |
| --- | --- | --- | --- |
| 维度 | E 精力 / A 依恋 / B 胆量 / N 情绪 | `MBTI_DIMENSIONS` 与 `ck_mbti_questions_dimension` 一致 | 一致，不改 |
| 题量 | 每维抽 4 题；每维每物种 8 基础 + 1 决胜 | 前端 `QUESTIONS_PER_DIMENSION = 4`；Mock 36 题/物种 | 一致，灌库 72 题 |
| 题号 | 文档未编决胜题号 | Mock 用 `EC0/ED0/...` | 沿用 Mock 编号，`is_tiebreaker=1`、`sort_order=99` |
| 选项结构 | 每题 A/B 两极文本 | `options` JSON `[{key,pole,text}]` | 一致；文档建议的 `option_a/option_b/pole_a/pole_b` 四列不采用 |
| 选项顺序 | 建议随机打乱 | 前端 `createQuestionFromBank` 打乱 | 一致，库内顺序只表示极性 |
| 措辞 | 半角 `/` 分隔 | Mock 用"或/、" | 以文档为准，Mock 22 处文案对齐 |

### 3.3 16 型结果

位键映射（E/A/B/N，1=活跃/粘人/胆大/敏感）完全一致，16 个位键一一对应，仅文案冲突：

| bit_key | 组合 | 文档 | 原前端常量 | 结论 |
| --- | --- | --- | --- | --- |
| `1110` | E高A高B高N稳 | GOGO 永动小马达 | GOGO 永动小马达 | 不变 |
| `1111` | E高A高B高N敏 | ZOOM 脱缰风火轮 | YOYO 溜溜球 | 文档 |
| `1100` | E高A高B低N稳 | SHADOW 跟脚小尾巴 | TAIL 小尾巴 | 文档 |
| `1101` | E高A高B低N敏 | DRAMA 一惊一乍戏精 | DRAMA 戏精 | 文档 |
| `1010` | E高A低B高N稳 | BOSS 探险小队长 | DORA 探险家 | 文档 |
| `1011` | E高A低B高N敏 | SNEAK 鬼鬼祟祟拆家贼 | NINJA 神出鬼没 | 文档 |
| `1000` | E高A低B低N稳 | SOLO 自娱自乐玩家 | DJ 自嗨 | 文档 |
| `1001` | E高A低B低N敏 | GHOST 社恐阿飘 | AFK 非诚勿扰 | 文档 |
| `0110` | E低A高B高N稳 | ANGEL 人间小天使 | ANGEL 人间小天使 | 不变 |
| `0111` | E低A高B高N敏 | BABY 娇气小宝宝 | EMO 多愁善感 | 文档 |
| `0100` | E低A高B低N稳 | PILLOW 人形抱枕 | USB only you | 文档 |
| `0101` | E低A高B低N敏 | HOME 只恋家的胆小鬼 | SNAIL 移动城堡 | 文档 |
| `0010` | E低A低B高N稳 | JUDGE 高冷观察员 | KING 陛下 | 文档 |
| `0011` | E低A低B高N敏 | GRUMP 一点就着老哥 | HULK 绿巨人 | 文档 |
| `0000` | E低A低B低N稳 | REST 一块猫饼 | TREE 树 | 文档 |
| `0001` | E低A低B低N敏 | SLEEP 睡不醒选手 | SLEEP 睡不醒 | 文档 |

文档内部小问题：命名规则写"四字中文名"，实际 9 个名称超过四字（如「只恋家的胆小鬼」「鬼鬼祟祟拆家贼」）。
按实际内容修正为"简短中文名（4–7 字，不强求四字）"，不改具体名称。

### 3.4 文档"入库建议表结构" vs DDL

| 文档建议 | 最终实现 | 理由 |
| --- | --- | --- |
| `mbti_questions(..., option_a, option_b, pole_a, pole_b, ...)` | `options` JSON 固定两项 | 两选项结构由 `MbtiQuestion` 契约固定，JSON 一次到位，避免 4 列必须同时非空的一致性约束 |
| `mbti_results(..., scores(json), percentages(json), answers(json), ...)` | `pet_mbti_results.result_json` 单一快照 + `bit_key/type_code/type_name/category_id/test_version` 提出为列 | 快照只读不改，合并为一列；需要查询和统计的位键、类型、版本单独成列 |
| ——（无类型文案表） | 新增 `mbti_types` | 16 型文案需要落库给后台维护、给后端校验位键与类型词，前端展示也以它为准 |
| `pets 表新增 mbti_type, mbti_tested_at` | `pets.mbti_type_code` + **新增 `mbti_bit_key`** + `mbti_tested_at` | `PetMbtiSummary` 契约要求 `bitKey`，宠物列表/详情直接读投影，不再按宠物聚合结果表 |

## 4. 数据库变更

`schema v3.0` 局部升级（本项目无历史库，不写迁移脚本）：

1. 新增表 `mbti_types`：`bit_key` 主键、`type_code` 唯一、`type_name/portrait/tags/advice/version/enabled/sort_order`，
   `ck_mbti_types_bit_key` 校验 `^[01]{4}$`。
2. `pets` 新增 `mbti_bit_key CHAR(4)`，并新增两条约束：
   - `ck_pets_mbti_bit_key`：`NULL` 或 `^[01]{4}$`；
   - `ck_pets_mbti_projection`：`mbti_type_code` 与 `mbti_bit_key` 必须同时为空或同时有值。
3. 结构计数变化：33 → 34 表，398 → 412 列，索引 125 → 128（含主键，按 `table + index` 去重），
   CHECK 48 → 51。

## 5. 代码与脚本改动

| 类型 | 文件 |
| --- | --- |
| 新增种子 | `backend/sql/pets-me-community-pet-categories.sql`（120 行：10 一级 + 110 二级） |
| 新增种子 | `backend/sql/pets-me-community-mbti-data.sql`（72 题 + 16 型） |
| 建表变更 | `backend/sql/pets-me-community-mbti.sql`（新增 `mbti_types`，补执行顺序说明） |
| 建表变更 | `backend/sql/pets-me-community.sql`（`pets.mbti_bit_key` + 两条约束，补执行顺序说明） |
| 后端文档 | `2026-11-17-pets-me-schema-v3-design.md`（表清单、计数、数据初始化、代码同步状态） |
| 后端文档 | `docs/2026/宠物分类.md`、`docs/2026/宠物MBTI-16型结果.md`、`docs/2026/宠物MBTI-题库与计分规则.md`（事实源与落库脚本登记、内部不一致修正） |
| 后端文档 | `backend/AGENTS.md`（表清单与脚本说明） |
| 前端代码 | `frontend/src/constants/mbti.js`（16 型文案全量替换） |
| 前端代码 | `frontend/src/mock/modules/mbtiQuestions.js`（22 处文案对齐）、`petCategories.js`（事实源注释） |
| 前端校验 | `frontend/scripts/check-mocks.mjs`（分类 110/102/停用 7/别名/球蟒；每维 8+1 题；16 型位键与字段） |
| 前端文档 | `frontend/PROJECT_STATUS.md`（本批次记录） |
| 后端代码 | `ruoyi-pets`：`PetCategory`、`MbtiQuestion`、`MbtiType`、`PetMbtiResult` 实体，`PetCategoryMapper`、`MbtiQuestionMapper`、`MbtiTypeMapper`、`PetMbtiResultMapper` |
| 后端代码 | `ruoyi-pets`：`PetCategoryService#listTree`、`MbtiService#listQuestions/saveResult/listResults`，错误码 `MBTI_RESULT_INVALID/MBTI_CATEGORY_UNSUPPORTED/MBTI_CONTENT_UNAVAILABLE` |
| 后端代码 | `ruoyi-front`：`PetCategoryController`（`GET /api/v1/pet-categories`）、`MbtiController`（`GET /api/v1/mbti/questions`、`POST|GET /api/v1/pets/{petId}/mbti-results`）；分类树按契约放行未登录访问 |
| 后端测试 | `MbtiServiceTest`（11 项单测）、`MbtiContentIntegrationTest`（4 项端到端，需本地 MySQL + Redis） |

## 6. 待确认项

1. 兜底行命名：「龙猫与豚鼠」的兜底行叫「其他」，与其余「其他 XX」不一致；「其他异宠」一级分类与它的兜底行同名。
   两处都会让宠物档案快照（`pets.category_name_snapshot`）与全局搜索出现歧义，建议展示时带一级分类名，或统一改名。
2. 结果页是否补「性格标签 + 相处建议」区：内容已入库，但 `DESIGN.md` 已定稿"不展示画像与相处建议区"，
   当前保持不展示。
3. 题库版本升级策略：改文案是否必须升 `version`（现约定必须），旧结果是否保留旧文案快照。
4. 猛兽分类后续是否面向海外开放；开放前是否需要独立的合规审核开关，而不只靠 `enabled`。
5. MBTI 是否扩展到 cat/dog 之外的一级分类（当前 `mbti_questions.species` 与契约都只允许猫狗）。

## 7. 验证记录

- 空库按 `front-auth → community → mbti → mbti-data → pet-categories` 顺序执行成功。
- 计数校验：`pm_pet_category` 120 行（一级 10 / 二级 110 / 启用二级 102）、`mbti_questions` 72 行（决胜题 8）、
  `mbti_types` 16 行。
- 幂等：两份种子脚本连续执行两次，行数与内容不变。
- 负例全部被拒绝：非法分类层级、父子层级不一致、非法 `bit_key`、非法 `species`、
  `pets.mbti_type_code` 与 `mbti_bit_key` 只填其一、非法 `mbti_bit_key` 格式。
- 前端 `node --import ./scripts/register-asset-loader.mjs scripts/check-mocks.mjs` 通过。
- 后端 `MbtiServiceTest` 11 项单测通过（题库下发、物种/分类/归属校验、位键与百分比一致性、决胜题规则、投影回写）。
- 后端 `MbtiContentIntegrationTest` 4 项端到端通过：分类树匿名可读且带别名与停用项、题库需登录且仅猫狗、
  保存结果写快照并回写宠物投影、非管理员/非猫狗/篡改类型词分别返回 4003、4005、4004。

复现命令（需 JDK 21、本地 MySQL 已执行全部 sql 脚本、本地 Redis，并设置
`RUOYI_FRONT_TOKEN_SECRET`、`RUOYI_FRONT_PHONE_AES_KEY`、`RUOYI_FRONT_PHONE_HMAC_KEY`、
`WECHAT_MINI_APP_ID`、`WECHAT_MINI_APP_SECRET`）：

```bash
cd backend
mvn -pl ruoyi-front -am test -Dtest='MbtiServiceTest,MbtiContentIntegrationTest'
```

跑全量 `mvn -pl ruoyi-front -am test` 时，既有 `CommunityFlowIntegrationTest` 仍会因 v3 列
（`public_user_no`、`pets.admin_user_id`、`pet_timeline_items` 等）未同步而失败。

## 8. 后端实现与后续

已实现（`ruoyi-pets` + `ruoyi-front`）：

- 分类树：`PetCategoryService#listTree` 读 `pm_pet_category`（含停用项），别名 JSON 解析失败按空别名降级，不让脏数据拖垮整棵树。
- 题库：`MbtiService#listQuestions` 取该物种 `enabled=1` 的最大 `version` 下发；选项不是两项的坏行跳过并告警。
- 结果保存：`saveResult` 在同一事务内校验归属（`pets.admin_user_id`）、分类（仅 cat/dog）、
  四维得分（各 4 题）、百分比（= 得分 × 25）、位键与结论一致、平局必须有决胜题作答、非平局不得带决胜题、
  题目快照非空；类型词与位键必须与 `mbti_types` 对上，类型中文名一律以库为准后写快照；
  随后写 `pet_mbti_results` 并同事务回写 `pets.mbti_type_code/mbti_bit_key/mbti_tested_at`。
- 历史：`listResults` 私有主页仅主管理员可见，公开主页登录用户可见，按时间倒序。
- 错误码：`4003` 非宠物管理员、`4004` 结果结构非法、`4005` 分类不支持、`4006` 题库不可用；
  前两者映射 400，题库不可用映射 503。

仍未完成（属宠物主流程 v3 迁移，不属于本次内容落地）：

- `PetService`/`PetProfile` 仍是 v1 模型（`userId/species/breed`），尚未输出 `category_*` 与
  `mbti` 摘要，宠物详情页的画像卡需等这次重构完成后才能读真实数据。
- `ProfileService#ensureProfile` 仍按 v1 写 `pm_user_profile`（缺 `public_user_no`），需随 v3 一并修。
- 已有 `CommunityFlowIntegrationTest` 面向 v1 表结构，跑全量测试会失败，属既有已知缺口；
  本次新增的 `MbtiServiceTest` 与 `MbtiContentIntegrationTest` 单独通过。
- 后台管理（`/pet-admin`）尚未提供分类与 16 型文案的维护界面，如需运营后台编辑，按代码生成器流程补 CRUD。
