<script lang="ts" setup>
import type { DictOption } from '~@/composables/dict'
import { useDict } from '~@/composables/dict'

export interface DictFallbackItem {
  label: string
  color?: string
}

interface Props {
  dictType: string
  value?: string | number | boolean | null
  fallbackMap?: Record<string | number, DictFallbackItem>
  emptyText?: string
}

const props = withDefaults(defineProps<Props>(), {
  value: undefined,
  fallbackMap: undefined,
  emptyText: '-',
})

const fallbackOptions: DictOption[] = props.fallbackMap
  ? Object.entries(props.fallbackMap).map(([key, meta], idx) => ({
      label: meta.label,
      value: key,
      tagType: meta.color || 'default',
      sortOrder: idx + 1,
    }))
  : []

const { getLabel, getTagType } = useDict(props.dictType, fallbackOptions)

const hasValue = computed(() => props.value !== undefined && props.value !== null && props.value !== '')

const tagLabel = computed(() => {
  if (!hasValue.value)
    return props.emptyText
  const fromDict = getLabel(props.value, props.emptyText)
  if (fromDict !== String(props.value))
    return fromDict
  const fallback = props.fallbackMap?.[props.value as string | number]
    ?? props.fallbackMap?.[String(props.value)]
  return fallback?.label ?? fromDict
})

function normalizeTagColor(rawType?: string) {
  if (!rawType || rawType === 'default')
    return 'default'
  if (rawType === 'info')
    return 'processing'
  if (rawType === 'danger')
    return 'error'
  return rawType
}

const tagColor = computed(() => {
  if (!hasValue.value)
    return 'default'
  const rawType = getTagType(props.value)
  if (rawType && rawType !== 'default')
    return normalizeTagColor(rawType)
  const fallbackColor = props.fallbackMap?.[props.value as string | number]?.color
    ?? props.fallbackMap?.[String(props.value)]?.color
  return normalizeTagColor(fallbackColor || rawType)
})
</script>

<template>
  <a-tag v-if="hasValue" :color="tagColor">
    {{ tagLabel }}
  </a-tag>
  <span v-else>{{ emptyText }}</span>
</template>
