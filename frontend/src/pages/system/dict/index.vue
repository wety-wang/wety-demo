<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysDictTypeVO } from '~@/api/system/dict'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { deleteDictType, listDictTypePageable } from '~@/api/system/dict'
import CopyableText from '~@/components/copyable-text/index.vue'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import { useDict } from '~@/composables/dict'
import DictItemDrawer from './components/dict-item-drawer/index.vue'
import DictTypeEditModal from './components/dict-type-edit-modal/index.vue'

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
const columns: TableColumnType<SysDictTypeVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '字典名称',
    dataIndex: 'dictName',
    key: 'dictName',
    width: 160,
    sorter: true,
  },
  {
    title: '字典类型',
    dataIndex: 'dictType',
    key: 'dictType',
    width: 200,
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
    width: 210,
    fixed: 'right',
  },
]

// 查询表单 Schema
const formSchema = computed<FormItemSchema[]>(() => [
  { name: 'dictName', label: '字典名称', type: 'input', placeholder: '请输入字典名称' },
  { name: 'dictType', label: '字典类型', type: 'input', placeholder: '请输入字典类型编码' },
  { name: 'status', label: '状态', type: 'select', placeholder: '请选择状态', options: statusOptions.value },
])

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof DictTypeEditModal> | null>(null)
const itemDrawerRef = ref<InstanceType<typeof DictItemDrawer> | null>(null)

function openEdit(record?: SysDictTypeVO | Record<string, any>) {
  editModalRef.value?.open(record as SysDictTypeVO | undefined)
}

function openItems(record: SysDictTypeVO | Record<string, any>) {
  itemDrawerRef.value?.open(record as SysDictTypeVO)
}

function buildRowActions(record: SysDictTypeVO | Record<string, any>): TableActionItem[] {
  const dict = record as SysDictTypeVO
  return [
    {
      label: '字典项管理',
      access: '103-01-05',
      onClick: () => openItems(dict),
    },
    {
      label: '修改',
      access: '103-01-03',
      onClick: () => openEdit(dict),
    },
    {
      label: '删除',
      access: '103-01-04',
      danger: true,
      confirm: {
        title: '确认删除该字典类型？',
        content: `确定删除字典【${dict.dictName}（${dict.dictType}）】？`,
      },
      onClick: async () => {
        await deleteDictType({ code: dict.code })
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
      title="数据字典"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listDictTypePageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-button v-access="'103-01-02'" type="primary" @click="openEdit()">
          新增字典类型
        </a-button>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'dictType'">
          <CopyableText :text="record.dictType" />
        </template>

        <template v-else-if="column.key === 'status'">
          <DictTag dict-type="sys_common_status" :value="record.status" :fallback-map="statusFallbackMap" />
        </template>

        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" />
        </template>
      </template>
    </SuperTableCard>

    <DictTypeEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
    <DictItemDrawer ref="itemDrawerRef" />
  </page-container>
</template>
