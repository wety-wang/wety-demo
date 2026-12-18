<script setup lang="ts">
/**
 * 标准业务弹窗壳组件（CrudModal）
 *
 * 统一封装后台新增/编辑/选择类弹窗的基础行为：
 * - 响应式宽度：自动限制为 min(width, 92vw)，防止小屏幕弹窗超出视口
 * - 内容区最大高度约束与独立纵向滚动，避免长表单弹窗撑出屏幕
 * - 统一开启 destroy-on-close 与防误触 maskClosable=false
 */
interface Props {
  /** 是否打开弹窗（支持 v-model:open） */
  open: boolean
  /** 弹窗标题 */
  title: string
  /** 桌面端基准宽度（数字按 px 处理，自动限制不超过 92vw，默认 560） */
  width?: number | string
  /** 确认按钮提交加载状态 */
  confirmLoading?: boolean
  /** 确认按钮文案（默认 '确定'） */
  okText?: string
  /** 取消按钮文案（默认 '取消'） */
  cancelText?: string
  /** 是否隐藏底部按钮栏（仅查看或内部自带按钮时使用，默认 false） */
  hideFooter?: boolean
  /** 点击遮罩层是否允许关闭（默认 false，防止表单误触丢失输入） */
  maskClosable?: boolean
  /** 弹窗内容区域最大高度，超出后在弹窗内部滚动（默认 '70vh'） */
  maxBodyHeight?: string
}

const props = withDefaults(defineProps<Props>(), {
  width: 560,
  confirmLoading: false,
  okText: '确定',
  cancelText: '取消',
  hideFooter: false,
  maskClosable: false,
  maxBodyHeight: '70vh',
})

const emit = defineEmits<{
  (e: 'update:open', val: boolean): void
  (e: 'ok'): void
  (e: 'cancel'): void
}>()

// 统一计算响应式宽度，保证移动端或窄屏下不溢出屏幕
const responsiveWidth = computed(() => {
  if (typeof props.width === 'number')
    return `min(${props.width}px, 92vw)`
  if (/^\d+$/.test(props.width.trim()))
    return `min(${props.width.trim()}px, 92vw)`
  return `min(${props.width}, 92vw)`
})

function handleUpdateOpen(val: boolean) {
  emit('update:open', val)
}

function handleOk() {
  emit('ok')
}

function handleCancel() {
  emit('update:open', false)
  emit('cancel')
}
</script>

<template>
  <a-modal
    :open="props.open"
    :title="props.title"
    :width="responsiveWidth"
    :confirm-loading="props.confirmLoading"
    :ok-text="props.okText"
    :cancel-text="props.cancelText"
    :mask-closable="props.maskClosable"
    :footer="props.hideFooter ? null : undefined"
    destroy-on-close
    @update:open="handleUpdateOpen"
    @ok="handleOk"
    @cancel="handleCancel"
  >
    <!-- 限制内容区最大高度并留出右侧滚动条安全间距 -->
    <div :style="{ maxHeight: props.maxBodyHeight, overflowY: 'auto', overflowX: 'hidden', paddingRight: '4px' }">
      <slot />
    </div>
    <template v-if="$slots.footer && !props.hideFooter" #footer>
      <slot name="footer" />
    </template>
  </a-modal>
</template>
