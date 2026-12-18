# ExportButton 通用条件导出按钮

封装权限校验、防重复点击 `loading` 锁与查询条件传递的导出按钮，通常放置在 `SuperTableCard` 的 `#table-extra` 插槽中。

## 组件定位
- 消除各列表页重复编写 `exporting` 状态锁与 `try/finally`
- 支持传入函数动态获取最近一次查询参数
- 内置 `access` 权限码控制与可选导出前确认弹窗

## 快速开始
```vue
<script setup lang="ts">
import { exportUsers } from '~@/api/org/user'
import ExportButton from '~@/components/export-button/index.vue'

const lastQueryParams = ref<Record<string, any>>({})
</script>

<template>
  <ExportButton
    access="101-03-07"
    :export-api="exportUsers"
    :params="() => lastQueryParams"
    show-icon
  />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `exportApi` | 导出请求函数，接收查询参数对象 | `(params: Record<string, any>) => Promise<any>` | 必填 |
| `params` | 当前查询条件对象或获取函数 | `Record<string, any> \| (() => Record<string, any>)` | `{}` |
| `text` | 按钮文案 | `string` | `'导出'` |
| `access` | 权限编码（通过 `useAccess().hasAccess` 校验） | `string` | `undefined` |
| `confirmText` | 导出前确认弹窗提示内容（不传则直接导出） | `string` | `''` |
| `showIcon` | 是否展示下载图标 | `boolean` | `false` |
