<script setup lang="ts">
/**
 * 标准业务抽屉壳组件（CrudDrawer）
 *
 * 用于字典项管理、任务日志、详情侧滑等抽屉场景：
 * - 响应式宽度：自动限制为 min(width, 94vw)，兼容中小屏设备
 * - 统一头部内边距与 destroy-on-close 生命周期行为
 */
interface Props {
  /** 是否打开抽屉（支持 v-model:open） */
  open: boolean
  /** 抽屉标题（支持通过 #title 插槽覆盖） */
  title?: string
  /** 桌面端基准宽度（数字按 px 处理，自动限制不超过 94vw，默认 780） */
  width?: number | string
  /** 关闭后是否销毁内部 DOM 与子组件状态（默认 true） */
  destroyOnClose?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  title: '',
  width: 780,
  destroyOnClose: true,
})

const emit = defineEmits<{
  (e: 'update:open', val: boolean): void
  (e: 'close'): void
}>()

// 统一计算响应式宽度，避免宽抽屉在窄屏下溢出
const responsiveWidth = computed(() => {
  if (typeof props.width === 'number')
    return `min(${props.width}px, 94vw)`
  if (/^\d+$/.test(props.width.trim()))
    return `min(${props.width.trim()}px, 94vw)`
  return `min(${props.width}, 94vw)`
})

function handleClose() {
  emit('update:open', false)
  emit('close')
}
</script>

<template>
  <a-drawer
    :open="props.open"
    :title="props.title"
    :width="responsiveWidth"
    :destroy-on-close="props.destroyOnClose"
    :header-style="{ padding: '14px 20px' }"
    @update:open="(v: boolean) => emit('update:open', v)"
    @close="handleClose"
  >
    <template v-if="$slots.title" #title>
      <slot name="title" />
    </template>
    <template v-if="$slots.extra" #extra>
      <slot name="extra" />
    </template>
    <slot />
    <template v-if="$slots.footer" #footer>
      <slot name="footer" />
    </template>
  </a-drawer>
</template>
