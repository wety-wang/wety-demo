<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysNoticeVO } from '~@/api/system/notice'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { deleteNotice, listNoticePageable, publishNotice } from '~@/api/system/notice'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import { useDict } from '~@/composables/dict'
import NoticeEditModal from './components/notice-edit-modal/index.vue'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof NoticeEditModal> | null>(null)

const noticeTypeFallbackMap = {
  1: { label: '系统通知', color: 'processing' },
  2: { label: '平台公告', color: 'warning' },
}
const { options: noticeTypeOptions } = useDict('sys_notice_type', [
  { label: '系统通知', value: 1, tagType: 'info' },
  { label: '平台公告', value: 2, tagType: 'warning' },
])

const noticeStatusMap: Record<number, { label: string, color: string }> = {
  0: { label: '草稿', color: 'default' },
  1: { label: '已发布', color: 'success' },
  2: { label: '已撤回', color: 'error' },
}
const noticeStatusOptions = [
  { label: '草稿', value: 0 },
  { label: '已发布', value: 1 },
  { label: '已撤回', value: 2 },
]

const columns: TableColumnType<SysNoticeVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '标题',
    dataIndex: 'title',
    key: 'title',
    width: 220,
    ellipsis: { showTitle: true },
  },
  {
    title: '类型',
    dataIndex: 'noticeType',
    key: 'noticeType',
    width: 110,
    align: 'center',
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 100,
    align: 'center',
  },
  {
    title: '发布时间',
    dataIndex: 'publishTime',
    key: 'publishTime',
    width: 165,
    customRender: ({ text }) => text || '-',
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165,
    sorter: true,
  },
  {
    title: '操作',
    key: 'action',
    width: 200,
    fixed: 'right',
    align: 'center',
  },
]

const formSchema = computed<FormItemSchema[]>(() => [
  { name: 'title', label: '标题', type: 'input', placeholder: '请输入标题' },
  {
    name: 'noticeType',
    label: '类型',
    type: 'select',
    placeholder: '请选择',
    options: noticeTypeOptions.value,
  },
  {
    name: 'status',
    label: '状态',
    type: 'select',
    placeholder: '请选择',
    options: noticeStatusOptions,
  },
])

function openEdit(record?: SysNoticeVO | Record<string, any>) {
  editModalRef.value?.open(record as SysNoticeVO | undefined)
}

function buildRowActions(record: SysNoticeVO | Record<string, any>): TableActionItem[] {
  const item = record as SysNoticeVO
  const targetStatus = item.status !== 1 ? 1 : 2
  const publishText = targetStatus === 1 ? '发布并实时推送' : '撤回'
  return [
    {
      label: '修改',
      access: '103-05-03',
      onClick: () => openEdit(item),
    },
    {
      label: targetStatus === 1 ? '发布' : '撤回',
      access: '103-05-05',
      confirm: {
        title: `确认${publishText}该通知？`,
        content: `确定${publishText}【${item.title}】？`,
      },
      onClick: async () => {
        await publishNotice({ code: item.code, status: targetStatus })
        message.success(`${targetStatus === 1 ? '发布' : '撤回'}成功`)
        superRef.value?.initQuery()
      },
    },
    {
      label: '删除',
      access: '103-05-04',
      danger: true,
      confirm: {
        title: '确认删除该通知？',
        content: `确定删除【${item.title}】？`,
      },
      onClick: async () => {
        await deleteNotice({ code: item.code })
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
      title="通知公告"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listNoticePageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-button v-access="'103-05-02'" type="primary" @click="openEdit()">
          新增公告
        </a-button>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'noticeType'">
          <DictTag dict-type="sys_notice_type" :value="record.noticeType" :fallback-map="noticeTypeFallbackMap" />
        </template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="noticeStatusMap[record.status]?.color || 'default'">
            {{ noticeStatusMap[record.status]?.label ?? record.status }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" />
        </template>
      </template>
    </SuperTableCard>

    <NoticeEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
  </page-container>
</template>
