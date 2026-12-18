# CrudDrawer 标准抽屉壳

统一后台侧滑抽屉的响应式宽度、头部样式与关闭销毁行为，适用于子列表管理、日志查看和详情抽屉。

## 组件定位
- 自动将宽度收敛为 `min(width, 94vw)`，避免小屏幕下抽屉过宽无法关闭
- 透传 `title`、`extra`、`default`、`footer` 四个标准插槽

## 快速开始
```vue
<script setup lang="ts">
import CrudDrawer from '~@/components/crud-drawer/index.vue'

const visible = ref(false)
</script>

<template>
  <CrudDrawer v-model:open="visible" title="执行日志" :width="760">
    <template #extra>
      <a-button type="primary">
        刷新
      </a-button>
    </template>
    <div>抽屉主体内容</div>
  </CrudDrawer>
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `open` | 是否显示（支持 `v-model:open`） | `boolean` | 必填 |
| `title` | 抽屉标题 | `string` | `''` |
| `width` | 桌面宽度（自动限制不超过 `94vw`） | `number \| string` | `780` |
| `destroyOnClose` | 关闭后是否销毁子组件 | `boolean` | `true` |

## 事件与插槽
- 事件：`update:open`、`close`
- 插槽：`title`、`extra`、`default`、`footer`
