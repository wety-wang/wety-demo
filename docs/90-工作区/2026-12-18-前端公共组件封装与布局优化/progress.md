# 实施进度记录

## 2026-12-18

- **方案确认**：确认 `PageContainer` 默认保留现有头部（显式传 `compact`）、列表页默认开启一屏固定容器 + 表格内部纵向滚动、按 Phase 1 → Phase 4 逐阶段交付。
- **Phase 1 完成并验证**：
  - 改造 `useTableQuery` 支持 `pagination: false` 无分页/树表与数组返回适配。
  - 升级 `ProTableCard` / `SuperTableCard`：自动 `columnResizable`、`minColumnWidth`/`maxColumnWidth` 夹紧、`localStorage` 持久化列宽/显隐/列序/固定/密度、列上下排序与左右固定切换、密度切换、`autoScrollY` 一屏纵向滚动、序号列与空值占位。
  - 升级 `QueryFormCard` / `schema.ts`：响应式断点、回车查询、`rangeFields` 日期范围拆分、`loadOptions` 异步加载、`hidden` 联动。
  - 升级 `PageContainer`（`showHeader`、`compact`、`fullHeight`、消除 300ms 延迟 timer）及 `basic-layout/index.less`、`multi-tab/index.vue` CSS 变量对齐。
  - 验证通过：`vue-tsc --noEmit`、`eslint src --fix`、`vite build`。
- **Phase 2 完成并验证**：
  - 新增 `TableActions`、`ExportButton`、`CopyableText`、`DictSelect`，升级 `DictTag` 支持多值数组与 `maxCount` 折叠。
  - 迁移 12 个业务列表页（`org/dept` 树表、`org/user`、`org/role`、`org/position`、`system/dict`、`system/config`、`system/job`、`system/notice`、`system/online`、`system/file`、`audit-log/login-log`、`audit-log/operation-log`）。
  - 验证通过：`vue-tsc --noEmit`、`eslint src --fix`、`vite build`。
- **Phase 3 完成并验证**：
  - 新增 `SplitLayout`、`CrudModal`、`CrudDrawer`、`ExcelImportModal`。
  - 迁移 `account/settings.vue`、`org/user/index.vue`、`user-import-modal`、13 个业务弹窗及 2 个业务抽屉。
  - 验证通过：`vite build`、`vue-tsc --noEmit`、`eslint src --fix`。
- **Phase 4 完成**：
  - 扩展 `utils/tree.ts`（`filterTree`、`collectTreeKeys`、`mapTree`）与 `utils/tools.ts`（`formatFileSize`）。
  - 新增 `SearchTreePanel`、`FileUploadButton`，并重构 `org/user`、`org/dept`、`role-data-scope-modal`、`system/file`。
  - 更新 `pro-table-card/index.md`、`super-table-card/index.md`、`query-form-card/index.md`。
- **文档与注释补齐完成**：
  - 为全部新增及升级的公共组件（`copyable-text`、`crud-drawer`、`crud-modal`、`dict-select`、`dict-tag`、`excel-import-modal`、`export-button`、`file-upload-button`、`page-container`、`search-tree-panel`、`split-layout`、`table-actions`）补齐详细中文注释与各自 `index.md` 使用说明。
  - 完善 `pro-table-card/index.md`、`super-table-card/index.md`、`query-form-card/index.md` 示例与参数说明。
- **问题修复与交互升级**：
  - 移除 `ProTableCard` / `SuperTableCard` 中 `pagination`、`cacheKey`、`emptyCellText` 联合类型的 `| false`（改为 `showPagination`、`enableCache` 布尔开关），修复 Vue 3 将未传 `pagination` 强转为 `false` 导致请求缺失 `pageNumber` 的问题（同步更新 `org/dept/index.vue`）。
  - 修复列设置固定列逻辑：按 左固定 → 常规 → 右固定 归组排序并兜底数值宽度，确保 `sticky` 固定即时生效。
  - 将列设置排序从上下双按钮改造为按住上下拖拽排序交互（基于 `HolderOutlined` + HTML5 Drag & Drop）。
