<script setup lang="ts">
/**
 * 通用条件导出按钮（ExportButton）
 *
 * 封装导出权限控制、防重复点击 loading 锁、可选导出前确认弹窗及查询参数读取，
 * 配合 utils/download.ts 中的 downloadBlobPost 使用，消除页面重复的 exporting 状态管理。
 */
import { DownloadOutlined } from '@ant-design/icons-vue'
import { Modal } from 'ant-design-vue'

interface Props {
  /** 导出接口调用函数，入参为当前查询参数对象 */
  exportApi: (params: Record<string, any>) => Promise<any>
  /** 查询参数对象或懒读取函数（推荐传 () => lastQueryParams 以获取最新条件） */
  params?: Record<string, any> | (() => Record<string, any>)
  /** 按钮显示文案（默认 '导出'） */
  text?: string
  /** 权限编码（不传则始终显示） */
  access?: string
  /** 可选导出确认提示文案，传入后点击先弹出 Modal.confirm */
  confirmText?: string
  /** 是否显示下载图标（默认 false） */
  showIcon?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  params: () => ({}),
  text: '导出',
  access: undefined,
  confirmText: '',
  showIcon: false,
})

const { hasAccess } = useAccess()
const exporting = ref(false)

const permitted = computed(() => !props.access || hasAccess(props.access))

/**
 * 执行导出请求并保证异常时正确释放 loading 状态
 */
async function executeExport() {
  if (exporting.value)
    return
  exporting.value = true
  try {
    const resolvedParams = typeof props.params === 'function' ? props.params() : (props.params || {})
    await props.exportApi({ ...resolvedParams })
  }
  finally {
    exporting.value = false
  }
}

function handleClick() {
  if (exporting.value)
    return
  if (props.confirmText) {
    Modal.confirm({
      title: '确认导出',
      content: props.confirmText,
      onOk: executeExport,
    })
    return
  }
  void executeExport()
}
</script>

<template>
  <a-button v-if="permitted" :loading="exporting" @click="handleClick">
    <DownloadOutlined v-if="props.showIcon" />
    {{ props.text }}
  </a-button>
</template>
