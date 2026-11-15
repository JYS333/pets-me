# Pets Me 小程序前端

宠物社区微信小程序前端。技术栈为 Vue 3、UniApp、Vite 和 Pinia，参考
`mcenter-miniprogram` 的工程分层后重新组织，不继承其业务代码。

- 临时 AppID：`wx1913441095e6ca44`
- 目标平台：微信小程序
- 公共组件前缀：`pm-`
- 当前状态：初版业务闭环已完成，使用本地 Mock 数据

## AI 开发文档

所有任务先读 `AGENTS.md`，其余文档按任务范围读取相关章节，不要求整份读完：

1. [AGENTS.md](./AGENTS.md)：范围、工作流和交付门禁。
2. [PROJECT_STATUS.md](./PROJECT_STATUS.md)：当前阶段、活动批次、未开发项和依赖。
3. [MASTER.md](./MASTER.md)：目录、路由、状态、接口和复用资产。
4. [DESIGN.md](./DESIGN.md)：视觉令牌、页面骨架和组件规范。
5. [SKILLS.md](./SKILLS.md)：分析、设计和质量能力的选择规则。

截图、日志等 Review 临时证据默认放在系统临时目录，不纳入仓库；原型的本地 HTML 文件不作为源码上下文整文件加载。

完整历史状态和首轮验收记录位于 [docs/archive/PROJECT_STATUS_2026-11-13.md](./docs/archive/PROJECT_STATUS_2026-11-13.md)，常规开发不读取。

## 启动

```bash
pnpm install
pnpm dev
```

微信开发者工具导入 `dist/dev/mp-weixin`。

如果终端持续显示编译完成但模拟器没有更新，先执行以下命令重建开发者工具的文件监听：

```bash
/Applications/wechatwebdevtools.app/Contents/MacOS/cli reset-fileutils \
  --project "$PWD/dist/dev/mp-weixin"
```

代码审查和 review 触发规则见 `AGENTS.md` 6.6。需要实际渲染时启动 H5：

```bash
pnpm dev:h5
```

小程序构建与静态检查：

```bash
pnpm check:foundation
```

## 目录说明

```text
src/
├─ components/common   # pm- 全局公共组件，由 easycom 自动注册
├─ composables         # 组合式函数
├─ config              # 编译期环境配置
├─ constants           # 跨模块常量
├─ custom-tab-bar      # 微信原生自定义 TabBar
├─ extend              # uni 原生能力与路由扩展
├─ pages               # 主包页面
├─ packages            # 后续业务分包
├─ service             # 领域 API
├─ static              # 本地静态资源
├─ store               # Pinia 模块
├─ style               # 主题变量与全局样式
└─ utils               # 无业务依赖的通用方法
```

## 约定

- 公共组件统一使用 `pm-` 前缀，并按 `components/common/pm-name/index.vue` 组织。
- 页面私有组件放在页面目录的 `components/` 下，不作为全局组件。
- 视觉值优先使用 `src/style/theme.scss` 中的 CSS 变量。
- 业务接口放在 `src/service/`，不得在页面中直接调用 `uni.request`。
- 单个文件尽量不超过 300 行，复杂页面拆分为页面组件和 SCSS 文件。

## 环境变量

当前公共配置位于 `.env`。本地开发默认使用 Mock，不配置本地 API 地址。测试和生产
域名确定后，再通过对应配置接入 `VITE_API_BASE_URL`。
