<script lang="ts" setup>
import type { UploadFile } from 'ant-design-vue'
import type { ExcelImportResultVO } from '~@/utils/download'
import { UploadOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { downloadUserImportTemplate, importUsersData } from '~@/api/org/user'

const emit = defineEmits<(e: 'ok') => void>()

const visible = ref(false)
const uploading = ref(false)
const downloadingTemplate = ref(false)
const fileList = ref<UploadFile[]>([])
const importResult = ref<ExcelImportResultVO | null>(null)

function open() {
  visible.value = true
  fileList.value = []
  importResult.value = null
}

function handleBeforeUpload(file: UploadFile) {
  fileList.value = [file]
  importResult.value = null
  return false
}

function handleRemove() {
  fileList.value = []
}

async function handleDownloadTemplate() {
  if (downloadingTemplate.value)
    return
  downloadingTemplate.value = true
  try {
    await downloadUserImportTemplate()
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
    const res = await importUsersData(rawFile)
    importResult.value = res
    if (res.successCount > 0) {
      message.success(`成功导入 ${res.successCount} 条用户记录`)
      emit('ok')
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
  <a-modal
    v-model:open="visible"
    title="批量导入用户"
    :width="640"
    :confirm-loading="uploading"
    ok-text="开始导入"
    @ok="handleUpload"
  >
    <a-space direction="vertical" class="w-full" :size="12">
      <div class="flex items-center justify-between">
        <span>请按模板格式填写（单次最多 5000 行）</span>
        <a-button type="link" :loading="downloadingTemplate" @click="handleDownloadTemplate">
          下载导入模板
        </a-button>
      </div>

      <a-upload
        :file-list="fileList"
        :before-upload="handleBeforeUpload"
        accept=".xlsx,.xls"
        :max-count="1"
        @remove="handleRemove"
      >
        <a-button>
          <UploadOutlined />
          选择 Excel 文件
        </a-button>
      </a-upload>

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
  </a-modal>
</template>
