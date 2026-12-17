<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { PositionInfoVO } from '~@/api/org/position'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import { message, Modal } from 'ant-design-vue'
import { deletePosition, listPositionPageable, updatePositionStatus } from '~@/api/org/position'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import { useDict } from '~@/composables/dict'
import PositionEditModal from './components/position-edit-modal/index.vue'

const { hasAccess } = useAccess()

// 通用状态字典
const statusFallbackMap = {
  1: { label: '启用', color: 'success' },
  0: { label: '停用', color: 'error' },
}
const { options: statusOptions } = useDict('sys_common_status', [
  { label: '启用', value: 1, tagType: 'success' },
  { label: '停用', value: 0, tagType: 'error' },
])

// 表格列定义
const columns: TableColumnType<PositionInfoVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '岗位名称',
    dataIndex: 'name',
    key: 'name',
    width: 150,
    sorter: true,
  },
  {
    title: '岗位编码',
    dataIndex: 'postCode',
    key: 'postCode',
    width: 140,
    sorter: true,
  },
  {
    title: '排序',
    dataIndex: 'sortOrder',
    key: 'sortOrder',
    width: 75,
    align: 'center',
    sorter: true,
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 85,
    align: 'center',
  },
  {
    title: '备注',
    dataIndex: 'remark',
    key: 'remark',
    width: 200,
    ellipsis: { showTitle: true },
    customRender: ({ text }) => text || '-',
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 165,
    sorter: true,
  },
  {
    title: '操作',
    key: 'action',
    width: 180,
    fixed: 'right',
  },
]

// 查询表单 Schema
const formSchema = computed<FormItemSchema[]>(() => [
  { name: 'name', label: '岗位名称', type: 'input', placeholder: '请输入岗位名称' },
  { name: 'postCode', label: '岗位编码', type: 'input', placeholder: '请输入岗位编码' },
  { name: 'status', label: '状态', type: 'select', placeholder: '请选择状态', options: statusOptions.value },
])

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof PositionEditModal> | null>(null)

function openEdit(record?: PositionInfoVO | Record<string, any>) {
  editModalRef.value?.open(record as PositionInfoVO | undefined)
}

function handleToggleStatus(record: PositionInfoVO | Record<string, any>) {
  const pos = record as PositionInfoVO
  const targetStatus = pos.status === 1 ? 0 : 1
  const actionText = targetStatus === 1 ? '启用' : '停用'
  Modal.confirm({
    title: `确认${actionText}该岗位？`,
    content: `确定${actionText}岗位【${pos.name}】？`,
    async onOk() {
      await updatePositionStatus({ code: pos.code, status: targetStatus })
      message.success(`${actionText}成功`)
      superRef.value?.initQuery()
    },
  })
}

function handleDelete(record: PositionInfoVO | Record<string, any>) {
  const pos = record as PositionInfoVO
  Modal.confirm({
    title: '确认删除该岗位？',
    content: `确定删除岗位【${pos.name}】？`,
    async onOk() {
      await deletePosition({ code: pos.code })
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
      title="岗位管理"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listPositionPageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-button v-access="'101-02-02'" type="primary" @click="openEdit()">
          新增岗位
        </a-button>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'postCode'">
          <span class="inline-flex items-center gap-1 whitespace-nowrap">{{ record.postCode }}</span>
        </template>
        <template v-else-if="column.key === 'status'">
          <DictTag dict-type="sys_common_status" :value="record.status" :fallback-map="statusFallbackMap" />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space :size="4">
            <a-button v-if="hasAccess('101-02-03')" type="link" size="small" @click="openEdit(record)">
              修改
            </a-button>
            <a-button v-if="hasAccess('101-02-05')" type="link" size="small" @click="handleToggleStatus(record)">
              {{ record.status === 1 ? '停用' : '启用' }}
            </a-button>
            <a-button v-if="hasAccess('101-02-04')" type="link" size="small" danger @click="handleDelete(record)">
              删除
            </a-button>
          </a-space>
        </template>
      </template>
    </SuperTableCard>

    <PositionEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
  </page-container>
</template>
