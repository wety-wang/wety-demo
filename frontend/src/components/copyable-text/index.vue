<script setup lang="ts">
/**
 * 通用可复制文本组件（CopyableText）
 *
 * 用于列表、详情页中的编码、键名、单号等高频字段展示：
 * - 支持单行溢出省略与悬浮 Tooltip 完整预览
 * - 支持一键点击复制（基于 a-typography-text copyable）
 * - 为空值（undefined/null/''）自动渲染统一占位符
 */
interface Props {
  /** 待展示的原始文本或数字 */
  text?: string | number | null
  /** 文本为空时的占位字符（默认 '-'） */
  emptyText?: string
  /** 是否开启单行省略与 Tooltip 完整提示（默认 true） */
  ellipsis?: boolean
  /** 是否允许一键复制（默认 true） */
  copyable?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  text: '',
  emptyText: '-',
  ellipsis: true,
  copyable: true,
})

// 将非空输入统一转为字符串，空值交由占位分支渲染
const displayText = computed(() => {
  if (props.text === undefined || props.text === null || props.text === '')
    return ''
  return String(props.text)
})
</script>

<template>
  <!-- 非空值：支持悬浮完整提示与点击复制 -->
  <a-tooltip v-if="displayText" :title="props.ellipsis ? displayText : undefined">
    <a-typography-text
      :copyable="props.copyable ? { text: displayText } : false"
      class="inline-flex items-center gap-1 max-w-full"
      :class="props.ellipsis ? 'truncate whitespace-nowrap' : 'whitespace-nowrap'"
    >
      <span :class="props.ellipsis ? 'truncate' : ''">{{ displayText }}</span>
    </a-typography-text>
  </a-tooltip>
  <!-- 空值兜底占位 -->
  <span v-else>{{ props.emptyText }}</span>
</template>
