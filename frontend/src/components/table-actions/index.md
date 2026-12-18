# TableActions 表格操作列按钮组

用于统一表格操作列的权限判断、危险操作二次确认以及多按钮自动折叠交互，避免在各列表页重复手写 `a-space`、`v-access` 与 `Modal.confirm`。

## 组件定位
- 声明式传入操作项数组，自动按 `visible` 和 `access` 权限码过滤
- 内置 `Modal.confirm` 二次确认与危险按钮高亮
- 操作数量超出 `maxVisible` 时自动折叠到“更多”下拉菜单，防止操作列过宽

## 快速开始
```vue
<script setup lang="ts">
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import TableActions from '~@/components/table-actions/index.vue'

function buildActions(record: Record<string, any>): TableActionItem[] {
  return [
    {
      label: '修改',
      access: '101-02-03',
      onClick: () => openEdit(record),
    },
    {
      label: '删除',
      access: '101-02-04',
      danger: true,
      confirm: {
        title: '确认删除？',
        content: `确定删除【${record.name}】？`,
      },
      onClick: async () => {
        await removeRecord(record.code)
      },
    },
  ]
}
</script>

<template>
  <TableActions :items="buildActions(record)" :max-visible="3" />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `items` | 操作项配置数组 | `TableActionItem[]` | 必填 |
| `maxVisible` | 最多直接展示的按钮个数，超出则折叠为“更多” | `number` | `3` |

## TableActionItem 字段说明
| 字段 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `label` | 按钮文案 | `string` | 必填 |
| `access` | 权限编码（通过 `useAccess().hasAccess` 校验） | `string` | `undefined` |
| `visible` | 是否显示 | `boolean` | `true` |
| `disabled` | 是否禁用 | `boolean` | `false` |
| `danger` | 是否标红为危险操作 | `boolean` | `false` |
| `confirm` | 二次确认框配置（`title` / `content` / `okText` / `cancelText`） | `object` | `undefined` |
| `onClick` | 点击或确认后的执行回调 | `() => void \| Promise<void>` | 必填 |
