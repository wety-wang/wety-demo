<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { DeptTreeVO } from '~@/api/org/dept'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { deleteDept, queryDeptTree, updateDeptStatus } from '~@/api/org/dept'
import CopyableText from '~@/components/copyable-text/index.vue'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import { useDict } from '~@/composables/dict'
import { collectTreeKeys } from '~@/utils/tree'
import DeptEditModal from './components/dept-edit-modal/index.vue'

// 通用状态字典
const statusFallbackMap = {
  1: { label: '启用', color: 'success' },
  0: { label: '停用', color: 'error' },
}
const { options: statusOptions } = useDict('sys_common_status', [
  { label: '启用', value: 1, tagType: 'success' },
  { label: '停用', value: 0, tagType: 'error' },
])

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof DeptEditModal> | null>(null)
const treeData = ref<DeptTreeVO[]>([])
const expandedRowKeys = ref<string[]>([])

// 列定义
const columns: TableColumnType<DeptTreeVO>[] = [
  {
    title: '部门名称',
    dataIndex: 'name',
    key: 'name',
    width: 220,
    fixed: 'left',
  },
  {
    title: '部门编码',
    dataIndex: 'code',
    key: 'code',
    width: 190,
  },
  {
    title: '负责人',
    dataIndex: 'leaderAccountName',
    key: 'leaderAccountName',
    width: 120,
  },
  {
    title: '排序',
    dataIndex: 'sortOrder',
    key: 'sortOrder',
    width: 75,
    align: 'center',
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 90,
    align: 'center',
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 165,
  },
  {
    title: '操作',
    key: 'action',
    width: 230,
    fixed: 'right',
  },
]

const formSchema = computed<FormItemSchema[]>(() => [
  { name: 'name', label: '部门名称', type: 'input', placeholder: '请输入部门名称' },
  { name: 'status', label: '状态', type: 'select', placeholder: '请选择状态', options: statusOptions.value },
])

// 收集所有节点 code，用于全部展开
function collectAllKeys(list: DeptTreeVO[]): string[] {
  return collectTreeKeys(list, item => item.code).map(String)
}

async function queryDeptTreeList(params: Record<string, any>) {
  return queryDeptTree({
    name: params?.name?.trim() || undefined,
    status: params?.status,
  })
}

function handleAfterQuery(data: DeptTreeVO[]) {
  const list = Array.isArray(data) ? data : []
  treeData.value = list
  // 默认展开所有节点，方便查看层级结构
  expandedRowKeys.value = collectAllKeys(list)
  return {
    content: list,
    pageable: { totalRow: list.length },
  }
}

function expandAll() {
  expandedRowKeys.value = collectAllKeys(treeData.value)
}

function collapseAll() {
  expandedRowKeys.value = []
}

function openAddRoot() {
  const defaultParent = treeData.value[0]?.code
  editModalRef.value?.open({ parentCode: defaultParent })
}

function openAddChild(record: DeptTreeVO | Record<string, any>) {
  editModalRef.value?.open({ parentCode: (record as DeptTreeVO).code })
}

function openEdit(record: DeptTreeVO | Record<string, any>) {
  editModalRef.value?.open({ record: record as DeptTreeVO })
}

function buildRowActions(record: DeptTreeVO | Record<string, any>): TableActionItem[] {
  const dept = record as DeptTreeVO
  const targetStatus = dept.status === 1 ? 0 : 1
  const actionText = targetStatus === 1 ? '启用' : '停用'
  return [
    {
      label: '新增子部门',
      access: '101-01-02',
      onClick: () => openAddChild(dept),
    },
    {
      label: '修改',
      access: '101-01-03',
      onClick: () => openEdit(dept),
    },
    {
      label: actionText,
      access: '101-01-05',
      disabled: dept.parentCode === '0' && dept.status === 1,
      confirm: {
        title: `确认${actionText}该部门？`,
        content: `确定${actionText}部门【${dept.name}】？`,
      },
      onClick: async () => {
        await updateDeptStatus({ code: dept.code, status: targetStatus })
        message.success(`${actionText}成功`)
        superRef.value?.initQuery()
      },
    },
    {
      label: '删除',
      access: '101-01-04',
      danger: true,
      disabled: dept.parentCode === '0',
      confirm: {
        title: '确认删除该部门？',
        content: `确定删除部门【${dept.name}】？存在子部门或关联用户时将拒绝删除。`,
      },
      onClick: async () => {
        await deleteDept({ code: dept.code })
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
      title="部门管理"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="queryDeptTreeList"
      :after-query="handleAfterQuery"
      :show-pagination="false"
      :table-props="{
        rowKey: 'code',
        bordered: true,
        scroll: { x: 'max-content' },
        expandedRowKeys,
        onExpandedRowsChange: (keys: any[]) => { expandedRowKeys = keys.map(String) },
      }"
    >
      <template #table-extra>
        <a-space>
          <a-button @click="expandAll">
            展开全部
          </a-button>
          <a-button @click="collapseAll">
            折叠全部
          </a-button>
          <a-button v-access="'101-01-02'" type="primary" @click="openAddRoot">
            新增部门
          </a-button>
        </a-space>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'code'">
          <CopyableText :text="record.code" />
        </template>
        <template v-else-if="column.key === 'status'">
          <DictTag dict-type="sys_common_status" :value="record.status" :fallback-map="statusFallbackMap" />
        </template>
        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" :max-visible="4" />
        </template>
      </template>
    </SuperTableCard>

    <!-- 部门新增/编辑弹窗 -->
    <DeptEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
  </page-container>
</template>
