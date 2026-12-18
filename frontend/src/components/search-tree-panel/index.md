# SearchTreePanel 可搜索树形面板

带搜索过滤、关键字命中自动展开、加载态与“全部”重置按钮的树形卡片面板，常与 `SplitLayout` 搭配用于左树右表页面。

## 组件定位
- 基于 `utils/tree.ts` 自动完成关键字过滤并保留命中节点的完整祖先路径
- 通过 `fieldNames` 适配不同后端树实体字段（默认 `{ key: 'code', title: 'name', children: 'children' }`）
- 卡片体内置 `minHeight: 0; overflowY: auto`，与 `SplitLayout` 配合时支持独立内部滚动

## 快速开始
```vue
<script setup lang="ts">
import SearchTreePanel from '~@/components/search-tree-panel/index.vue'

const deptTreeRaw = ref([])
const selectedKeys = ref<string[]>([])
const loading = ref(false)

function onSelect(keys: Array<string | number>, info: any) {
  console.log('选中节点:', keys, info?.node?.raw)
}

function onReset() {
  // 重置为查看全部
}
</script>

<template>
  <SearchTreePanel
    v-model:selected-keys="selectedKeys"
    title="组织部门"
    :tree-data="deptTreeRaw"
    :loading="loading"
    search-placeholder="搜索部门名称"
    all-button-text="全部部门"
    @select="onSelect"
    @reset="onReset"
  />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `title` | 面板卡片标题 | `string` | `''` |
| `treeData` | 原始树数据数组 | `any[]` | 必填 |
| `fieldNames` | 节点字段映射 | `{ key?: string; title?: string; children?: string }` | `{ key: 'code', title: 'name', children: 'children' }` |
| `loading` | 加载状态 | `boolean` | `false` |
| `selectedKeys` | 当前选中节点 key（支持 `v-model:selected-keys`） | `Array<string \| number>` | `[]` |
| `searchPlaceholder` | 搜索框占位符 | `string` | `'输入关键字搜索'` |
| `emptyText` | 空状态文案 | `string` | `'暂无数据'` |
| `showAllButton` | 是否显示右上角重置按钮 | `boolean` | `true` |
| `allButtonText` | 右上角重置按钮文案 | `string` | `'全部'` |
| `defaultExpandAll` | 是否默认全部展开 | `boolean` | `true` |

## 事件与插槽
- 事件：`update:selectedKeys`、`select(keys, info)`、`reset()`
- 插槽：`extra`（覆盖右上角默认“全部”按钮区域）
