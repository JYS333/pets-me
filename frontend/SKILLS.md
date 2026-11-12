# SKILLS.md — Pets Me 前端能力选择手册

> 版本：1.0
>
> 更新日期：2026-11-12

## 一、定位

Skill 用于增强需求分析、方案设计、交互推演和质量检查，不是项目事实源，也不能替代
`AGENTS.md`、`MASTER.md`、`DESIGN.md`、代码或接口契约。

使用原则：

1. 一个阶段最多启用 1～2 个核心 skill。
2. 按最终产物选择 skill，不因关键词相似重复叠加。
3. skill 输出是提案或检查报告；实施仍须服从项目文档。
4. skill 不可用时说明情况并使用等效方法，不假装已经执行。
5. 不得用 skill 生成的新技术栈、视觉体系或目录结构覆盖项目约定。

## 二、需求与信息架构

| Skill | 使用时机 | 必需产物 |
| --- | --- | --- |
| `design-brief` | 目标、边界或验收不清 | 目标、用户、约束、范围和成功标准 |
| `information-architecture` | 新增页面、社区信息分区或导航层级 | 页面清单、内容层级、入口和关系 |
| `navigation-patterns` | 需要决定 tab、页面栈或返回路径 | 导航模型、跳转关系、返回行为 |
| `state-machine` | 发布、评论、登录或上传存在多状态 | 状态、事件、迁移、非法状态和恢复 |

推荐顺序：`design-brief` → `information-architecture` → `state-machine`。

导航结构未确认时，只产出方案，不直接添加 tabBar 或新路由。

## 三、视觉与交互

| Skill | 使用时机 | 必需产物 |
| --- | --- | --- |
| `design-analysis` | 有截图、现有页面或参考站点 | 实际字体、颜色、间距、布局和组件属性 |
| `frontend-design` | 新页面需要确定视觉方向 | 层级、布局、排版和可实施的设计建议 |
| `ui-ux-pro-max` | 需要检索风格、配色或社区交互模式 | 2～3 个候选及明确取舍 |
| `responsive-design` | 需要检查不同尺寸小程序的布局 | 不同屏宽下的布局和操作变化 |
| `micro-interaction-spec` | 点赞、收藏、发布反馈等交互细节不清 | 触发、规则、反馈、结束和异常条件 |
| `animation-principles` | 已确定动效，需要调整节奏 | 时长、缓动、层级和性能注意事项 |

推荐组合：

- 有参考图：`design-analysis` → `frontend-design`
- 无参考图的新页面：`design-brief` + `frontend-design`
- 交互反馈：`micro-interaction-spec`，必要时补充 `animation-principles`

`DESIGN.md` 已定义的颜色、字体、间距和动效边界不得被 skill 提案覆盖，除非用户明确批准新方向。

## 四、异步、表单和错误

| Skill | 使用时机 | 必需产物 |
| --- | --- | --- |
| `loading-states` | 信息流首屏、上传、发布或提交需要等待 | 加载方式、骨架范围、进度和恢复路径 |
| `error-handling-ux` | 请求失败、校验失败或业务受限 | 错误位置、文案、重试和退出路径 |
| `feedback-patterns` | 发布、点赞、收藏、删除或保存 | 即时反馈、确认和状态回写 |
| `form-design` | 宠物资料、发布内容或多个字段表单 | 字段、分组、校验、提交和草稿策略 |
| `search-ux` | 搜索社区内容、用户或宠物 | 查询、空结果、筛选和结果呈现 |

推荐组合：

- 发布流程：`state-machine` + `form-design`
- 长请求：`state-machine` + `loading-states`
- 提交失败：`error-handling-ux` + `feedback-patterns`

空态本身由 `pm-empty` 和 `DESIGN.md` 约束，不额外叠加同类 skill。

## 五、内容与资产

| Skill | 使用时机 | 必需产物 |
| --- | --- | --- |
| `content-strategy` | 社区模块的内容类型、归属或运营结构不清 | 内容模型、分类和职责 |
| `imagegen` | 明确需要新的宠物插画、头图或装饰位图 | 品牌一致的图片文件和用途说明 |

`imagegen` 不负责页面布局或代码实现。生成资产必须经过用户确认后放入 `src/static/`，
不得在运行时依赖公共 CDN。

## 六、质量走查

| Skill | 使用时机 | 检查范围 |
| --- | --- | --- |
| `visual-hierarchy` | 页面元素齐备但视觉主次不清 | 用户第一视觉落点、层级和操作优先级 |
| `typography-scale` | 多页面字号和行高混乱 | 字号层级、字重和行高 |
| `spacing-system` | 间距不一致或页面节奏松散 | 间距比例和组件内外部关系 |
| `aesthetic-usability` | 功能可用但观感或一致性较差 | 视觉完整度和可用性感知 |
| `ux-ui-agent-skills` | 页面完成后的综合检查 | 可访问性、状态、响应式和一致性 |
| `web-design-guidelines` | 检查 Web 相关语义和可访问性 | 语义、焦点、对比度和交互习惯 |

质量 skill 在功能完成后再启用，不同时主导设计方案。最终仍需在微信开发者工具中验证
真实渲染和交互，skill 报告不能替代真机或开发者工具检查。

## 七、任务组合模板

| 任务 | 建议组合 | 最终必须产出 |
| --- | --- | --- |
| 新社区页面 | `design-brief` → `information-architecture` → `frontend-design` | 页面范围、页面结构、状态清单 |
| 发布/编辑流程 | `state-machine` + `form-design` | 状态表、字段表、校验和恢复路径 |
| 信息流加载 | `loading-states` + `feedback-patterns` | 骨架、分页、空态和失败重试 |
| 点赞收藏 | `micro-interaction-spec` + `feedback-patterns` | 乐观更新、回滚和防重复策略 |
| 搜索与筛选 | `information-architecture` + `search-ux` | 查询结构、空结果和筛选规则 |
| 页面质量走查 | `visual-hierarchy` + `ux-ui-agent-skills` | 问题清单、严重度和修正建议 |
| 参考图还原 | `design-analysis` → `frontend-design` | 实测属性、布局映射和实现方案 |

## 八、产物边界

使用 skill 后在交付说明中写明：

1. 使用了哪些 skill，以及为什么。
2. skill 产出了什么可执行结论。
3. 哪些结论被采纳、修改或拒绝。
4. 是否产生与 `DESIGN.md` 或 `MASTER.md` 的冲突。
5. 哪些内容仍需要用户确认。
