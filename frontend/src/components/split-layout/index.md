# SplitLayout 左右分栏布局

用于“左树右表”、“左菜单右表单”等主从分栏场景的公共布局容器，自动处理弹性防撑破、侧栏折叠、拖拽调宽与移动端响应式堆叠。

## 组件定位
- 替代手写 `a-row` / `a-col` 固定栅格，避免固定像素菜单在窄屏下溢出遮挡
- 右侧内容区默认具备 `flex-1 min-w-0`，保障内部宽表格横向滚动正常触发
- 支持侧栏一键收起及鼠标拖拽调宽

## 快速开始
```vue
<script setup lang="ts">
import SearchTreePanel from '~@/components/search-tree-panel/index.vue'
import SplitLayout from '~@/components/split-layout/index.vue'
</script>

<template>
  <page-container full-height>
    <SplitLayout :left-width="260" resizable collapsible>
      <template #left>
        <SearchTreePanel title="组织部门" :tree-data="treeData" />
      </template>

      <SuperTableCard title="用户管理" :columns="columns" :form-schema="formSchema" :query-api="queryApi" />
    </SplitLayout>
  </page-container>
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `leftWidth` | 左侧栏初始宽度（像素） | `number` | `260` |
| `minLeftWidth` | 拖拽调宽最小宽度（像素） | `number` | `200` |
| `maxLeftWidth` | 拖拽调宽最大宽度（像素） | `number` | `480` |
| `collapsible` | 是否允许折叠/展开侧栏 | `boolean` | `true` |
| `resizable` | 是否允许拖拽分隔条调节左侧栏宽度 | `boolean` | `false` |
| `gutter` | 左右栏间距（像素） | `number` | `16` |
| `responsiveStack` | 移动端是否自动转为上下堆叠 | `boolean` | `true` |

## 插槽
| 插槽名 | 说明 | 作用域参数 |
| :--- | :--- | :--- |
| `left` | 左侧边栏内容 | `{ collapsed, toggleCollapsed }` |
| `default` | 右侧主内容区 | - |
