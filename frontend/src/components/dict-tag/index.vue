<script lang="ts" setup>
/**
 * 通用数据字典标签组件（DictTag）
 *
 * 基于 composables/dict.ts 的 useDict 自动匹配字典项名称与标签颜色，
 * 支持单值展示、数组/分隔符多值标签组、超出数量折叠以及本地 fallback 兜底。
 */
import type { DictOption } from '~@/composables/dict'
import { useDict } from '~@/composables/dict'

export interface DictFallbackItem {
  label: string
  color?: string
}

interface Props {
  /** 字典类型编码 */
  dictType: string
  /** 待展示的字典值（支持单值、值数组或配合 splitSeparator 使用的分隔字符串） */
  value?: string | number | boolean | Array<string | number> | null
  /** 本地回退映射表，服务端字典未加载或离线时兜底 */
  fallbackMap?: Record<string | number, DictFallbackItem>
  /** 空值占位文本（默认 '-'） */
  emptyText?: string
  /** 多值分隔符（仅当传入字符串且显式指定时按分隔符拆分，避免误伤含逗号的普通值） */
  splitSeparator?: string
  /** 多值模式下最多直接展示的标签数量，超出部分折叠为 +N 并悬浮提示 */
  maxCount?: number
}

const props = withDefaults(defineProps<Props>(), {
  value: undefined,
  fallbackMap: undefined,
  emptyText: '-',
  splitSeparator: undefined,
  maxCount: undefined,
})

// 将 fallbackMap 转为 useDict 所需的选项结构
const fallbackOptions: DictOption[] = props.fallbackMap
  ? Object.entries(props.fallbackMap).map(([key, meta], idx) => ({
      label: meta.label,
      value: key,
      tagType: meta.color || 'default',
      sortOrder: idx + 1,
    }))
  : []

const { getLabel, getTagType } = useDict(props.dictType, fallbackOptions)

// 将通用语义色映射为 Ant Design Vue Tag 颜色标识
function normalizeTagColor(rawType?: string) {
  if (!rawType || rawType === 'default')
    return 'default'
  if (rawType === 'info')
    return 'processing'
  if (rawType === 'danger')
    return 'error'
  return rawType
}

function resolveItemMeta(singleVal: string | number | boolean) {
  const fromDict = getLabel(singleVal, props.emptyText)
  const fallback = props.fallbackMap?.[singleVal as string | number]
    ?? props.fallbackMap?.[String(singleVal)]
  const label = fromDict !== String(singleVal) ? fromDict : (fallback?.label ?? fromDict)
  const rawType = getTagType(singleVal)
  const color = rawType && rawType !== 'default'
    ? normalizeTagColor(rawType)
    : normalizeTagColor(fallback?.color || rawType)
  return { key: String(singleVal), label, color }
}

// 统一归一化为标签元信息列表
const tagItems = computed(() => {
  const raw = props.value
  if (raw === undefined || raw === null || raw === '')
    return []
  let list: Array<string | number | boolean>
  if (Array.isArray(raw))
    list = raw.filter(v => v !== undefined && v !== null && v !== '')
  else if (props.splitSeparator && typeof raw === 'string')
    list = raw.split(props.splitSeparator).map(s => s.trim()).filter(Boolean)
  else
    list = [raw]
  return list.map(resolveItemMeta)
})

const visibleItems = computed(() => {
  if (!props.maxCount || tagItems.value.length <= props.maxCount)
    return tagItems.value
  return tagItems.value.slice(0, props.maxCount)
})

const overflowCount = computed(() => {
  if (!props.maxCount || tagItems.value.length <= props.maxCount)
    return 0
  return tagItems.value.length - props.maxCount
})
</script>

<template>
  <template v-if="tagItems.length === 1">
    <a-tag :color="tagItems[0].color">
      {{ tagItems[0].label }}
    </a-tag>
  </template>
  <a-space v-else-if="tagItems.length > 1" :size="[4, 4]" wrap>
    <a-tag v-for="item in visibleItems" :key="item.key" :color="item.color">
      {{ item.label }}
    </a-tag>
    <a-tooltip v-if="overflowCount > 0" :title="tagItems.slice(visibleItems.length).map(i => i.label).join('、')">
      <a-tag>+{{ overflowCount }}</a-tag>
    </a-tooltip>
  </a-space>
  <span v-else>{{ props.emptyText }}</span>
</template>
