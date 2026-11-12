# SKILLS.md — Pets Me 前端能力选择手册

> 版本：2.0
>
> 更新日期：2026-11-12

## 一、使用原则

1. Skill 用于增强分析、设计和质量检查，不是项目事实源。
2. 每个能力域只保留一个默认入口，避免同类 skill 反复叠加。
3. 一个阶段最多启用 1～2 个 skill，跨阶段时按顺序执行。
4. 项目要求始终优先于 skill 默认建议。
5. Skill 不可用时说明限制并使用等效方法，不假装执行。
6. 产出必须能落到 `MASTER.md`、`DESIGN.md`、代码或测试结论中。

## 二、核心能力表

| 能力域 | 唯一默认 skill | 使用时机 | 必需产物 |
| --- | --- | --- | --- |
| 信息结构 | `information-architecture` | 新页面、社区信息分区、导航和内容分组 | 页面清单、内容层级、入口和导航关系 |
| 复杂状态 | `state-machine` | 发布、登录、上传、分页或跨页面流程 | 状态、事件、迁移、异常和恢复路径 |
| 视觉设计 | `frontend-design` | 新页面、视觉重构和组件风格统一 | 设计计划、令牌取舍、布局和实现建议 |
| 参考拆解 | `design-analysis` | 有截图、现有页面或明确参考站点 | 字体、颜色、间距、布局和组件属性实测 |
| 微交互 | `micro-interaction-spec` | 点赞、收藏、关注、发表评论等操作反馈 | 触发、规则、反馈、结束和失败回滚 |
| 表单 | `form-design` | 宠物资料、发帖、编辑、搜索筛选 | 字段、分组、校验、提交和草稿策略 |
| 综合质检 | `ux-ui-agent-skills` | 页面完成后的最终质量走查 | 层级、状态、可访问性、一致性问题和分级 |
| 位图资产 | `imagegen` | 明确需要宠物插画、头图或装饰图 | 与项目风格一致的图片文件和使用说明 |

不再单独指定：

- `design-brief`：由产品文档和 `information-architecture` 共同承接。
- `ui-ux-pro-max`：视觉入口统一使用 `frontend-design`。
- `loading-states`、`error-handling-ux`、`feedback-patterns`：状态结构由 `state-machine` 定义，表现由 `DESIGN.md` 约束。
- `visual-hierarchy`、`typography-scale`、`spacing-system`：质量检查统一进入 `ux-ui-agent-skills`。
- `aesthetic-usability`、`web-design-guidelines`：检查要求写入 `DESIGN.md` 和交付门禁。

## 三、成果来源调研

### 3.1 `awesome-design-md`

调研对象：[`VoltAgent/awesome-design-md`](https://github.com/VoltAgent/awesome-design-md)。

- 2026-11-12 检索时约 12.7 万 Star，MIT 许可。
- 定位是流行网站 `DESIGN.md` 分析样本合集，README 标记约 84 个设计系统。
- 样本包含视觉主题、颜色、排版、组件状态、布局、阴影、响应式规则和 Agent 提示词。
- 它提供的是静态设计系统知识和参考，不是一个可执行 skill。
- 它不覆盖需求澄清、信息架构、业务状态、表单逻辑、数据契约、可访问性验收或小程序实现。
- 样本来自公开品牌，不应直接复制品牌身份、专有字体、图片或页面结构。

结论：

- 不可以作为唯一 UI/UX 设计 skill。
- 可以作为唯一外部视觉参考库，与 `frontend-design` 配合。
- 项目最终视觉事实仍以 `DESIGN.md` 为准。
- 使用时至少比较两个相关样本，提炼结构规律，再映射到 Pets Me 的令牌和组件，不按品牌表面复制。

### 3.2 推荐工作方式

```text
产品/接口文档
  → information-architecture
  → state-machine（存在复杂流程时）
  → frontend-design（结合 awesome-design-md 参考）
  → 代码实现
  → ux-ui-agent-skills
```

`awesome-design-md` 只在“视觉参考”阶段启用，不参与技术架构和交付判断。

## 四、任务组合

| 任务 | 默认组合 | 最终产物 |
| --- | --- | --- |
| 新社区页面 | `information-architecture` → `frontend-design` | 页面层级、状态清单、视觉方案 |
| 发布/编辑流程 | `state-machine` → `form-design` | 状态表、字段表、校验和恢复路径 |
| 参考页面还原 | `design-analysis` → `frontend-design` | 实测属性、映射关系和实现方案 |
| 点赞/收藏反馈 | `micro-interaction-spec` | 即时反馈、防重复和失败回滚 |
| 页面完成检查 | `ux-ui-agent-skills` | 问题清单、严重度和修正建议 |
| 宠物视觉资产 | `imagegen` | 已确认的位图资产 |

## 五、产物边界

使用 skill 后必须说明：

1. 使用了哪个 skill，以及为什么。
2. 产出了哪些可执行结论。
3. 哪些建议被采纳、修改或拒绝。
4. 是否调整了 `DESIGN.md`、`MASTER.md` 或公共组件。
5. 哪些事项仍需产品、接口或真机验证确认。
