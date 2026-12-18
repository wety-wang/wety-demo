<script lang="ts" setup>
/**
 * 通用数据字典下拉选择组件（DictSelect）
 *
 * 基于 composables/dict.ts 的 useDict 封装，自动拉取指定 dictType 的字典项并缓存，
 * 接口不可用时自动平滑回退到 fallback 选项。
 */
import type { DictOption } from '~@/composables/dict'
import { useDict } from '~@/composables/dict'

interface Props {
  /** 字典类型编码（如 sys_common_status） */
  dictType: string
  /** 绑定值（支持单选值或多选数组） */
  modelValue?: string | number | Array<string | number> | null
  /** 回退选项（未加载到服务端字典时使用；首项 value 为数字时自动按数字解析字典值） */
  fallback?: DictOption[]
  /** 占位提示 */
  placeholder?: string
  /** 选择模式：单选不传，多选传 'multiple' 或 'tags' */
  mode?: 'multiple' | 'tags'
  /** 是否允许清空 */
  allowClear?: boolean
  /** 是否禁用 */
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: undefined,
  fallback: () => [],
  placeholder: '请选择',
  mode: undefined,
  allowClear: true,
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | number | Array<string | number> | undefined): void
  (e: 'change', value: any): void
}>()

// 借助模块级字典缓存与并发去重，同页面多处复用不会重复发请求
const { options, loading } = useDict(props.dictType, props.fallback)

function handleChange(val: any) {
  emit('update:modelValue', val)
  emit('change', val)
}
</script>

<template>
  <a-select
    :value="props.modelValue ?? undefined"
    :options="options"
    :loading="loading"
    :placeholder="props.placeholder"
    :mode="props.mode"
    :allow-clear="props.allowClear"
    :disabled="props.disabled"
    show-search
    option-filter-prop="label"
    class="w-full"
    @change="handleChange"
  />
</template>
