# 调研发现与技术决策

## 现有代码基线（2026-12-18）

1. **组件自动导入**：`frontend/plugins/index.ts` 通过 `unplugin-vue-components` 自动扫描 `src/components`，`src/components/<kebab-name>/index.vue` 可直接作为 `<PascalName />` 使用；`AutoImport` 自动导入 `vue`、`vue-router`、`@vueuse/core`、`pinia`、`src/stores`、`src/composables`。
2. **表格组件现状**：
   - `ProTableCard` 已有 `@resize-column="handleResizeColumn"`，但仅 `login-log/index.vue` 有一列设置 `resizable: true`；缺少自动开启、宽度夹紧、持久化和列排序。
   - 注释声明了“密度”但未实现 `:size` 切换；仅支持列显隐。
   - `SuperTableCard` 透传 `pagination`，但 `useTableQuery` 在初始化时始终合并 `defaultPagination`，未处理 `pagination: false` 树表场景，且 `afterQuery` 默认期待 `{ content, pageable }`，对直接返回数组的树表需要兼容。
3. **查询表单现状**：
   - `QueryFormCard` 栅格固定 `:span="item.span ?? 6"`，未设响应式断点；输入框无回车提交；部分页面在 `onMounted` 手动请求再回填 `formSchema`。
4. **页面与布局现状**：
   - `reset.css` 中 `body { overflow: hidden }`，`#app { height: 100%; overflow-x: hidden }`，`#app` 为外层纵向滚动容器。
   - `PageContainer` 用 `mx--24px mt--24px` 抵消 `BasicLayout` 的 `margin: 24px`，且有 `300ms` 定时器延迟更新 `currentItem`。
   - `basic-layout/index.less` 与 `multi-tab/index.vue` 存在 `#f0f2f5`、`rgb(42, 44, 44)`、`bg-white dark:bg-#242525` 等硬编码背景色。
   - `account/settings.vue` 使用 `span=4` + 固定 `width: 250px` 菜单，存在窄屏溢出风险。
   - 16+ 处重复 `Modal.confirm`，9+ 个重复弹窗逻辑，3 处导出防重逻辑，多处树过滤/收集 key 逻辑。
