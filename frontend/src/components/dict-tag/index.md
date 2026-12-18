# DictTag 数据字典标签

基于 `useDict` 自动将字典值渲染为带颜色语义的 `a-tag` 标签，支持本地 `fallbackMap` 兜底、数组/分隔符多值标签组以及超长折叠。

## 组件定位
- 替代业务表格与详情页中手写枚举映射 + `<a-tag>` 的重复逻辑
- 自动兼容 `info` → `processing`、`danger` → `error` 等后端字典 tagType 命名

## 快速开始
```vue
<script setup lang="ts">
import DictTag from '~@/components/dict-tag/index.vue'

const statusFallbackMap = {
  1: { label: '启用', color: 'success' },
  0: { label: '停用', color: 'error' },
}
</script>

<template>
  <!-- 单值渲染 -->
  <DictTag dict-type="sys_common_status" :value="1" :fallback-map="statusFallbackMap" />

  <!-- 多值数组渲染，最多显示 2 个，其余折叠为 +N -->
  <DictTag dict-type="sys_notice_type" :value="[1, 2, 3]" :max-count="2" />

  <!-- 分隔符字符串渲染 -->
  <DictTag dict-type="sys_notice_type" value="1,2" split-separator="," />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `dictType` | 字典类型编码 | `string` | 必填 |
| `value` | 字典值（单值、数组或分隔符字符串） | `string \| number \| boolean \| Array<string \| number> \| null` | `undefined` |
| `fallbackMap` | 本地回退映射表 | `Record<string \| number, DictFallbackItem>` | `undefined` |
| `emptyText` | 空值占位符 | `string` | `'-'` |
| `splitSeparator` | 多值字符串分隔符 | `string` | `undefined` |
| `maxCount` | 多值模式最多展示标签数，超出折叠为 `+N` | `number` | `undefined` |
