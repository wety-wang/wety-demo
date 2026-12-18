<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { GeneralResourceVO } from '~@/api/system/file'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import {
  deleteFileResource,
  downloadFileResource,
  listFilePageable,
  uploadFileManageResource,
} from '~@/api/system/file'
import CopyableText from '~@/components/copyable-text/index.vue'
import FileUploadButton from '~@/components/file-upload-button/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import { formatFileSize } from '~@/utils/tools'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)

const storageTypeOptions = [
  { label: 'LOCAL', value: 'LOCAL' },
  { label: 'S3', value: 'S3' },
]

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

async function handleDownload(record: GeneralResourceVO | Record<string, any>) {
  const item = record as GeneralResourceVO
  await downloadFileResource(item.code, item.original || item.name)
}

function buildRowActions(record: GeneralResourceVO | Record<string, any>): TableActionItem[] {
  const item = record as GeneralResourceVO
  return [
    {
      label: '下载',
      onClick: () => handleDownload(item),
    },
    {
      label: '删除',
      access: '103-04-02',
      danger: true,
      confirm: {
        title: '确认删除该文件？',
        content: `确定删除文件【${item.original || item.name}】？删除后将无法继续下载。`,
      },
      onClick: async () => {
        await deleteFileResource({ code: item.code })
        message.success('删除成功')
        superRef.value?.initQuery()
      },
    },
  ]
}
</script>

<template>
  <page-container full-height>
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
        <FileUploadButton access="103-04-03" :upload-api="uploadFileManageResource" @success="() => superRef?.initQuery()" />
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'code'">
          <CopyableText :text="record.code" />
        </template>
        <template v-else-if="column.key === 'storageType'">
          <a-tag :color="record.storageType === 'S3' ? 'purple' : 'blue'">
            {{ record.storageType || 'LOCAL' }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" />
        </template>
      </template>
    </SuperTableCard>
  </page-container>
</template>
