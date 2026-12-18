<script lang="ts" setup>
/**
 * 通用 Excel 批量导入弹窗（ExcelImportModal）
 *
 * 标准化封装“下载导入模板 -> 选择单个文件 -> 上传解析 -> 汇总统计与错误行展示”完整流程：
 * - 基于 CrudModal 保证弹窗尺寸与内容滚动自适应
 * - 对接 utils/download.ts 的 ExcelImportResultVO 统一展示成功/失败条数及错误行明细表
 * - 暴露 open() 方法供父组件通过 ref 唤起并自动重置上次导入状态
 */
import type { UploadFile } from 'ant-design-vue'
import type { ExcelImportResultVO } from '~@/utils/download'
import { UploadOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import CrudModal from '~@/components/crud-modal/index.vue'

interface Props {
  /** 弹窗标题 */
  title?: string
  /** 模板与导入说明文案 */
  tipText?: string
  /** 下载模板 API（不传则隐藏“下载导入模板”按钮） */
  templateApi?: () => Promise<any>
  /** 执行上传导入 API，需返回标准 ExcelImportResultVO */
  importApi: (file: File) => Promise<ExcelImportResultVO>
  /** 允许选择的 Excel 文件后缀（默认 '.xlsx,.xls'） */
  accept?: string
  /** 成功提示中的业务实体名称，如“用户记录” */
  successEntityLabel?: string
}

const props = withDefaults(defineProps<Props>(), {
  title: '批量导入数据',
  tipText: '请按模板格式填写（单次最多 5000 行）',
  templateApi: undefined,
  accept: '.xlsx,.xls',
  successEntityLabel: '记录',
})

const emit = defineEmits<(e: 'ok', result: ExcelImportResultVO) => void>()

const visible = ref(false)
const uploading = ref(false)
const downloadingTemplate = ref(false)
const fileList = ref<UploadFile[]>([])
const importResult = ref<ExcelImportResultVO | null>(null)

/**
 * 打开导入弹窗并重置上次选择的文件与导入结果
 */
function open() {
  visible.value = true
  fileList.value = []
  importResult.value = null
}

// 阻止 a-upload 自动上传，改为由“开始导入”按钮统一受控提交
function handleBeforeUpload(file: UploadFile) {
  fileList.value = [file]
  importResult.value = null
  return false
}

function handleRemove() {
  fileList.value = []
}

async function handleDownloadTemplate() {
  if (!props.templateApi || downloadingTemplate.value)
    return
  downloadingTemplate.value = true
  try {
    await props.templateApi()
  }
  finally {
    downloadingTemplate.value = false
  }
}

async function handleUpload() {
  const target = fileList.value[0]
  const rawFile = (target?.originFileObj || target) as File | undefined
  if (!rawFile) {
    message.warning('请先选择需要导入的 Excel 文件')
    return
  }
  uploading.value = true
  try {
    const res = await props.importApi(rawFile)
    importResult.value = res
    if (res.successCount > 0) {
      message.success(`成功导入 ${res.successCount} 条${props.successEntityLabel}`)
      emit('ok', res)
    }
    else if (res.failCount > 0) {
      message.warning('导入完成，存在校验失败记录')
    }
    else {
      message.info('文件中未包含可导入的数据行')
    }
  }
  finally {
    uploading.value = false
  }
}

defineExpose({ open })
</script>

<template>
  <CrudModal
    v-model:open="visible"
    :title="props.title"
    :width="640"
    :confirm-loading="uploading"
    ok-text="开始导入"
    @ok="handleUpload"
  >
    <a-space direction="vertical" class="w-full" :size="12">
      <!-- 顶部操作提示与模板下载入口 -->
      <div class="flex items-center justify-between gap-8px flex-wrap">
        <span>{{ props.tipText }}</span>
        <a-button v-if="props.templateApi" type="link" :loading="downloadingTemplate" @click="handleDownloadTemplate">
          下载导入模板
        </a-button>
      </div>

      <!-- 受控单文件选择器 -->
      <a-upload
        :file-list="fileList"
        :before-upload="handleBeforeUpload"
        :accept="props.accept"
        :max-count="1"
        @remove="handleRemove"
      >
        <a-button>
          <UploadOutlined />
          选择 Excel 文件
        </a-button>
      </a-upload>

      <!-- 导入汇总及逐行错误明细 -->
      <template v-if="importResult">
        <a-alert
          :type="importResult.failCount > 0 ? 'warning' : 'success'"
          :message="`共处理 ${importResult.totalCount} 行：成功 ${importResult.successCount} 行，失败 ${importResult.failCount} 行`"
          show-icon
        />
        <a-table
          v-if="importResult.errors?.length"
          :data-source="importResult.errors"
          :columns="[
            { title: '行号', dataIndex: 'rowIndex', width: 80, align: 'center' },
            { title: '失败原因', dataIndex: 'message' },
          ]"
          :pagination="{ pageSize: 5 }"
          size="small"
          row-key="rowIndex"
        />
      </template>
    </a-space>
  </CrudModal>
</template>
