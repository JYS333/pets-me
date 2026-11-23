# Pets Me 项目协作与共享文档规则

> 文档类型：shared-rule
>
> 契约状态：frozen
>
> 实现状态：verified
>
> 生效状态：active
>
> 更新日期：2026-11-16
>
> 负责人：前端、后端
>
> 替代关系：无
>
> 版本：1.0
> 适用范围：`pets-me/` 根目录、`frontend/` 和 `backend/`

## 一、规则优先级

发生冲突时按以下顺序处理：

1. 用户在当前任务中明确确认的需求或例外。
2. 根目录 `PRD.md` 中的产品范围、角色、权限和业务规则。
3. 根目录中状态为 `frozen` 的共享接口契约。
4. 本文件中的共享文档、状态和协作规则。
5. `frontend/AGENTS.md`、`backend/AGENTS.md` 及其子项目规则。
6. 现有代码和子项目内的设计、实现说明。

`PRD.md` 定义“产品要做什么”，接口契约定义“前后端如何交互”。两者冲突时不得由开发人员自行选择，应停止相关实现并记录冲突，由产品和前后端共同确认。

## 二、共享文档位置

前后端共用、跨端验收或需要双方共同遵守的文档必须放在 `pets-me/` 根目录，不得只在 `frontend/` 或 `backend/` 中维护正文。

当前根目录共享文档：

| 文档 | 职责 | 当前状态 |
| --- | --- | --- |
| `PRD.md` | 产品范围、角色、权限和业务规则 | `in_review + partial + pending` |
| `BACKEND_API_CONTRACT_DRAFT.md` | 当前小程序接口目标和差异基准 | `in_review + implemented + pending` |
| `BACKEND_API_CONTRACT_DEVELOPMENT.md` | 前后端接口收敛方案、改造顺序和验收标准 | `in_review + implemented + pending` |
| `README.md` | 仓库入口和当前共享文档状态摘要 | `in_review + partial + active` |

规则：

1. 根目录 `PRD.md` 和 `BACKEND_API_CONTRACT_DRAFT.md` 是唯一正文。
2. `frontend/docs/` 或 `backend/docs/` 中的同名文件只能作为指向根目录的跳转占位，状态标记为 `superseded`，不得继续维护完整内容。
3. 共享文档移动、改名、冻结或替代时，必须同时更新根目录本文件、前端入口、后端入口和所有引用。
4. 子项目文档只记录本端实现、设计、任务和验收；不得自行定义跨端接口契约。
5. OpenAPI、字段映射、错误码和状态机中涉及双方交互的内容，必须在根目录共享契约或根目录专题文档中登记入口。

## 三、文档状态

所有共享文档必须使用以下三项独立状态。不得用“正式”“完成”“已实现”等模糊词语代替。

### 3.1 契约状态

| 状态 | 含义 | 是否可作为开发依据 |
| --- | --- | --- |
| `draft` | 内容编写中，尚未进入评审 | 否，仅可用于分析 |
| `in_review` | 已提交前后端评审，存在待确认项 | 可用于差异分析，不得作为冻结依据 |
| `frozen` | 已评审确认，变更需版本升级和变更记录 | 是 |
| `superseded` | 已被新版本替代 | 否，仅保留追溯 |
| `deprecated` | 已废弃且没有现行替代版本 | 否，仅保留追溯 |

### 3.2 实现状态

| 状态 | 含义 |
| --- | --- |
| `not_started` | 尚未开始实现 |
| `partial` | 部分接口或字段已实现，仍有明确缺口 |
| `implemented` | 约定范围内已完成代码实现，尚未完成完整验收 |
| `verified` | 已完成代码、接口、前后端联调和验收 |
| `not_applicable` | 该文档不描述实现进度，例如规则、索引或跳转占位 |

实现状态只描述代码事实，不得反向证明契约已经冻结。

### 3.3 生效状态

| 状态 | 含义 |
| --- | --- |
| `pending` | 尚未成为强制约束，不得据此推动跨端改造 |
| `active` | 当前生效，开发必须遵守 |
| `inactive` | 当前不生效，仅供追溯 |

只有契约状态为 `frozen` 且生效状态为 `active` 的共享文档，才能作为强制跨端实现依据。

## 四、文档头部格式

共享文档至少包含以下元数据：

```markdown
> 文档类型：shared-product | shared-contract | shared-plan
>
> 契约状态：draft | in_review | frozen | superseded | deprecated
>
> 实现状态：not_started | partial | implemented | verified | not_applicable
>
> 生效状态：pending | active | inactive
>
> 更新日期：YYYY-MM-DD
>
> 负责人：前端、后端、产品或安全角色
>
> 替代关系：无，或被替代文档路径
```

OpenAPI JSON 应在 `info` 中同步使用 `x-contract-status`、`x-implementation-status`、`x-effective-status` 和 `x-supersedes`。

## 五、当前冲突处理

当前根目录接口草案仍为 `in_review`，社区旧接口文档和认证 OpenAPI 是实现历史或子领域说明，不能覆盖根目录共享契约。

在根目录接口契约冻结前：

1. 前端不得关闭 Mock 并宣称正式联调完成。
2. 后端不得以旧 OpenAPI 的路径、分页、响应信封或错误码作为新增实现依据。
3. 前后端发现草案与 PRD、现有实现或安全规则冲突时，应记录到共享开发方案并等待确认。
4. 已实现代码可以用于差异分析，但不得反过来将草案标记为已冻结。

## 六、共享文档变更流程

1. 修改根目录唯一正文，并更新头部状态、日期和变更记录。
2. 检查前端、后端入口和相关引用是否仍然有效。
3. 契约冻结或发生破坏性变更时，提升版本并列出影响接口。
4. 被替代文档保留历史，标记 `superseded` 和替代文档路径，不得继续维护双份正文。
5. 实现完成后单独更新实现状态，不自动把契约状态改为 `frozen`。

