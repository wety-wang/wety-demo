# 前端公共组件封装与页面布局优化任务计划

## 任务目标

按已确认的统一方案，分 4 个阶段对 `frontend/` 的公共组件与页面布局进行系统性封装和升级：
- `PageContainer`：默认保持现有头部行为，支持显式传 `:compact="true"`、`:show-header="false"`、`:full-height="true"`。
- 全站列表页默认开启“一屏固定容器 + 表格内部纵向滚动”（`autoScrollY`）。
- 按 Phase 1 → Phase 2 → Phase 3 → Phase 4 逐阶段交付并验证。

## 分阶段计划

### Phase 1：布局底座 + 表格/查询核心升级
- [x] `ProTableCard` / `SuperTableCard` / `useTableQuery`：完善手动列宽拖拽（自动 `resizable`、min/max 夹紧、`localStorage` 持久化列宽/显隐/列序）、列顺序调整与固定切换、密度切换、序号与空值兜底、一屏滚动 `autoScrollY`、树表无分页兼容
- [x] `QueryFormCard` & `schema.ts`：响应式断点栅格、回车查询、`rangeFields` 日期拆分、`loadOptions` 异步加载
- [x] `PageContainer` & `basic-layout/index.less` & `multi-tab/index.vue`：显式 `compact`/`showHeader`/`fullHeight`、清理 300ms timer、替换硬编码背景色为 CSS 变量
- [x] 验证：`vue-tsc`、`eslint`、`vite build`

### Phase 2：高频列表与交互公共组件沉淀 + 列表页迁移
- [x] 新增 `TableActions`、`ExportButton`、`CopyableText`、`DictSelect`，升级 `DictTag` 支持多值数组
- [x] 迁移全站业务列表页（含 `org/dept` 树表迁入 `SuperTableCard`）
- [x] 验证：`vue-tsc`、`eslint`、`vite build`

### Phase 3：分栏布局、弹窗/抽屉壳与导入组件标准化
- [x] 新增 `SplitLayout`、`CrudModal`、`CrudDrawer`、`ExcelImportModal`
- [x] 迁移 `org/user`、`account/settings`、各业务编辑弹窗及抽屉
- [x] 验证：`vite build`、`vue-tsc`、`eslint`

### Phase 4：树工具沉淀、文件上传组件与文档同步
- [x] 扩展 `utils/tree.ts`、`utils/tools.ts`，新增 `SearchTreePanel`、`FileUploadButton`
- [x] 更新组件文档（`pro-table-card/index.md`、`super-table-card/index.md`、`query-form-card/index.md`）
- [x] 全量验证：`vite build`、`vue-tsc`、`eslint`
