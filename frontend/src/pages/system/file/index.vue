<script lang="ts" setup>
import type { TableColumnType, UploadProps } from 'ant-design-vue'
import type { GeneralResourceVO } from '~@/api/system/file'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import { UploadOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import {
  deleteFileResource,
  downloadFileResource,
  listFilePageable,
  uploadResourceFile,
} from '~@/api/system/file'
import SuperTableCard from '~@/components/super-table-card/index.vue'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const uploading = ref(false)

const storageTypeOptions = [
  { label: 'LOCAL', value: 'LOCAL' },
  { label: 'S3', value: 'S3' },
]

function formatFileSize(bytes?: number) {
  if (!bytes || bytes <= 0)
    return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let idx = 0
  let size = bytes
  while (size >= 1024 && idx < units.length - 1) {
    size /= 1024
    idx++
  }
  return `${size.toFixed(idx === 0 ? 0 : 1)} ${units[idx]}`
}

const columns: TableColumnType<GeneralResourceVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '原始文件名',
    dataIndex: 'original',
    key: 'original',
    width: 220,
    ellipsis: { showTitle: true },
    sorter: true,
  },
  {
    title: '扩展名',
    dataIndex: 'extension',
    key: 'extension',
    width: 90,
    align: 'center',
    customRender: ({ text }) => text || '-',
  },
  {
    title: '文件大小',
    dataIndex: 'fileSize',
    key: 'fileSize',
    width: 110,
    align: 'right',
    customRender: ({ text }) => formatFileSize(text),
  },
  {
    title: '存储引擎',
    dataIndex: 'storageType',
    key: 'storageType',
    width: 100,
    align: 'center',
  },
  {
    title: '资源编码',
    dataIndex: 'code',
    key: 'code',
    width: 210,
    ellipsis: { showTitle: true },
  },
  {
    title: '上传时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 165,
    sorter: true,
  },
  {
    title: '操作',
    key: 'action',
    width: 140,
    fixed: 'right',
    align: 'center',
  },
]

const formSchema: FormItemSchema[] = [
  { name: 'original', label: '文件名', type: 'input', placeholder: '请输入文件名' },
  { name: 'storageType', label: '存储引擎', type: 'select', placeholder: '请选择', options: storageTypeOptions },
  { name: 'extension', label: '扩展名', type: 'input', placeholder: '如 png / pdf' },
]

const customRequest: UploadProps['customRequest'] = async (options) => {
  const file = options.file as File
  uploading.value = true
  try {
    await uploadResourceFile(file)
    message.success(`上传成功：${file.name}`)
    superRef.value?.initQuery()
    options.onSuccess?.({}, file as any)
  }
  catch (err: any) {
    options.onError?.(err)
  }
  finally {
    uploading.value = false
  }
}

async function handleDownload(record: GeneralResourceVO | Record<string, any>) {
  const item = record as GeneralResourceVO
  await downloadFileResource(item.code, item.original || item.name)
}

function handleDelete(record: GeneralResourceVO | Record<string, any>) {
  const item = record as GeneralResourceVO
  Modal.confirm({
    title: '确认删除该文件？',
    content: `确定删除文件【${item.original || item.name}】？删除后将无法继续下载。`,
    async onOk() {
      await deleteFileResource({ code: item.code })
      message.success('删除成功')
      superRef.value?.initQuery()
    },
  })
}
</script>

<template>
  <page-container>
    <SuperTableCard
      ref="superRef"
      title="文件管理"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listFilePageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-upload :custom-request="customRequest" :show-upload-list="false">
          <a-button type="primary" :loading="uploading">
            <UploadOutlined />
            上传文件
          </a-button>
        </a-upload>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'storageType'">
          <a-tag :color="record.storageType === 'S3' ? 'purple' : 'blue'">
            {{ record.storageType || 'LOCAL' }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space :size="4">
            <a-button type="link" size="small" @click="handleDownload(record)">
              下载
            </a-button>
            <a-button
              v-access="'103-04-02'"
              type="link"
              size="small"
              danger
              @click="handleDelete(record)"
            >
              删除
            </a-button>
          </a-space>
        </template>
      </template>
    </SuperTableCard>
  </page-container>
</template>
