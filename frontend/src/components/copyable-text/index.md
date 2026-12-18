# CopyableText 可复制文本

用于编码、键名、流水号等文本的统一展示组件，内置单行省略、悬浮完整提示、一键复制及空值占位兜底。

## 组件定位
- 替代页面中重复内联的 `<a-typography-text copyable ...>` 写法
- 避免长编码撑宽表格列，悬浮即可查看完整内容
- 统一空值展示为 `-`（可配置）

## 快速开始
```vue
<script setup lang="ts">
import CopyableText from '~@/components/copyable-text/index.vue'
</script>

<template>
  <!-- 默认启用单行省略、Tooltip 与点击复制 -->
  <CopyableText text="sys.account.initPassword" />

  <!-- 仅省略展示、关闭复制功能 -->
  <CopyableText text="DEMO_CODE_001" :copyable="false" empty-text="无" />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `text` | 待展示文本或数值 | `string \| number \| null` | `''` |
| `emptyText` | 空值时的兜底占位符 | `string` | `'-'` |
| `ellipsis` | 是否单行省略并开启 Tooltip 悬浮完整提示 | `boolean` | `true` |
| `copyable` | 是否启用一键复制按钮 | `boolean` | `true` |
