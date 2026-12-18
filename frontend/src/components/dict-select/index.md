# DictSelect 字典下拉选择

基于 `useDict` 封装的表单字典选择组件，传入 `dictType` 即可自动拉取并缓存字典选项，支持本地回退、单/多选与关键字检索。

## 组件定位
- 用于弹窗表单、页面表单中快速渲染字典下拉框，无需手动调用 `useDict`
- 复用模块级字典缓存与并发去重，同页多处引用只请求一次接口

## 快速开始
```vue
<script setup lang="ts">
import DictSelect from '~@/components/dict-select/index.vue'

const status = ref<number | undefined>(1)
const fallback = [
  { label: '启用', value: 1 },
  { label: '停用', value: 0 },
]
</script>

<template>
  <DictSelect v-model="status" dict-type="sys_common_status" :fallback="fallback" />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `dictType` | 字典类型编码 | `string` | 必填 |
| `modelValue` | 绑定值（支持 `v-model`） | `string \| number \| Array<string \| number> \| null` | `undefined` |
| `fallback` | 回退选项数组 | `DictOption[]` | `[]` |
| `placeholder` | 占位提示 | `string` | `'请选择'` |
| `mode` | 多选模式 | `'multiple' \| 'tags'` | `undefined` |
| `allowClear` | 是否允许清除 | `boolean` | `true` |
| `disabled` | 是否禁用 | `boolean` | `false` |

## 事件
| 事件名 | 说明 | 回调参数 |
| :--- | :--- | :--- |
| `update:modelValue` | 绑定值变化时触发 | `(value)` |
| `change` | 选中项变化时触发 | `(value)` |
