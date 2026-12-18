<script lang="ts" setup>
/**
 * 通用单文件上传按钮（FileUploadButton）
 *
 * 封装权限控制、客户端扩展名与大小校验、customRequest 受控上传及 loading 状态锁，
 * 上传成功后抛出 success 事件供外层刷新列表或回填资源编码。
 */
import type { UploadProps } from 'ant-design-vue'
import { UploadOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'

interface Props {
  /** 上传接口调用函数（接收原生 File 对象） */
  uploadApi: (file: File) => Promise<any>
  /** 按钮显示文案（默认 '上传文件'） */
  text?: string
  /** 按钮视觉类型（默认 'primary'） */
  type?: 'primary' | 'default' | 'dashed' | 'link' | 'text'
  /** 权限编码（不传则不做权限控制） */
  access?: string
  /** 允许的文件类型或后缀列表，如 '.png,.jpg,.pdf' */
  accept?: string
  /** 单文件体积上限（单位 MB，不传则不限制） */
  maxSizeMb?: number
  /** 上传成功后是否自动弹出成功提示（默认 true） */
  showSuccessMessage?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  text: '上传文件',
  type: 'primary',
  access: undefined,
  accept: undefined,
  maxSizeMb: undefined,
  showSuccessMessage: true,
})

const emit = defineEmits<{
  (e: 'success', file: File, res: any): void
  (e: 'error', err: any): void
}>()

const { hasAccess } = useAccess()
const uploading = ref(false)
const permitted = computed(() => !props.access || hasAccess(props.access))

/**
 * 上传前置校验：检查文件大小上限与后缀白名单
 */
const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  if (props.maxSizeMb && file.size > props.maxSizeMb * 1024 * 1024) {
    message.warning(`文件大小不能超过 ${props.maxSizeMb} MB`)
    return false
  }
  if (props.accept) {
    const allowedExts = props.accept
      .split(',')
      .map(s => s.trim().toLowerCase())
      .filter(s => s.startsWith('.'))
    if (allowedExts.length) {
      const lowerName = file.name.toLowerCase()
      const matched = allowedExts.some(ext => lowerName.endsWith(ext))
      if (!matched) {
        message.warning(`仅支持上传 ${allowedExts.join(' / ')} 格式文件`)
        return false
      }
    }
  }
  return true
}

/**
 * 接管上传请求，统一维护 loading 状态并透传成功/失败事件
 */
const customRequest: UploadProps['customRequest'] = async (options) => {
  const file = options.file as File
  uploading.value = true
  try {
    const res = await props.uploadApi(file)
    if (props.showSuccessMessage)
      message.success(`上传成功：${file.name}`)
    options.onSuccess?.(res ?? {}, file as any)
    emit('success', file, res)
  }
  catch (err: any) {
    options.onError?.(err)
    emit('error', err)
  }
  finally {
    uploading.value = false
  }
}
</script>

<template>
  <a-upload
    v-if="permitted"
    :accept="props.accept"
    :before-upload="beforeUpload"
    :custom-request="customRequest"
    :show-upload-list="false"
  >
    <a-button :type="props.type" :loading="uploading">
      <UploadOutlined />
      {{ props.text }}
    </a-button>
  </a-upload>
</template>
