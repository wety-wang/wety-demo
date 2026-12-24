<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { OperationLogInfoVO, PermissionHolder } from '~@/api/audit-log/operation'
import type { CodeNameDTO } from '~@/api/constant'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import { Tag, Tooltip } from 'ant-design-vue'
import dayjs from 'dayjs'
import { h } from 'vue'
import { exportOperationLogs, listAllUser, listOperationLogPageable, queryModuleTree } from '~@/api/audit-log/operation'
import ExportButton from '~@/components/export-button/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'

const lastQueryParams = ref<Record<string, any>>({})

async function queryOperationLogs(params: Record<string, any>) {
  lastQueryParams.value = { ...params }
  return listOperationLogPageable(params as any)
}

// 操作类型枚举映射
const OperationTypeMap: Record<any, { label: string, value: string }> = {
  'create': { label: '新增', value: 'create' },
  'update': { label: '修改', value: 'update' },
  'delete': { label: '删除', value: 'delete' },
  'query': { label: '查询', value: 'query' },
}

// 操作结果枚举映射
const OperationResultMap: Record<any, { label: string, value: string, color: string }> = {
  'success': { label: '成功', value: 'success', color: 'success' },
  'fail': { label: '失败', value: 'fail', color: 'error' },
}

const columns: TableColumnType<OperationLogInfoVO>[] = [
  { title: '序号', dataIndex: 'index', width: 65, align: 'center', customRender: ({ index }) => h('span', null, { default: () => index + 1 }) },
  { title: '模块', dataIndex: 'modelName', width: 110, key: 'modelName' },
  { title: '操作人', dataIndex: 'accountCode', width: 150, key: 'accountCode', ellipsis: { showTitle: true }, customRender: ({ record }) => h('span', null, { default: () => `${record.accountName}(${record.accountLoginName})` }) },
  { title: '所属部门', dataIndex: 'deptName', width: 120, key: 'deptName', ellipsis: { showTitle: true }, customRender: ({ text }) => text || '-' },
  { title: '客户端IP', dataIndex: 'clientIp', width: 125, key: 'clientIp' },
  {
    title: '操作类型',
    dataIndex: 'operationType',
    width: 90,
    align: 'center',
    key: 'operationType',
    customRender: ({ text }) => {
      const meta = OperationTypeMap[text] ?? { label: String(text ?? ''), color: 'default' }
      return h('span', null, { default: () => meta.label })
    },
  },
  {
    title: '操作时间',
    dataIndex: 'operationTime',
    width: 165,
    key: 'operationTime',
    customRender: ({ text }) => (text ? dayjs(text).format('YYYY-MM-DD HH:mm:ss') : ''),
  },
  {
    title: '操作结果',
    dataIndex: 'result',
    width: 90,
    align: 'center',
    key: 'result',
    customRender: ({ text, record }) => {
      const meta = OperationResultMap[text] ?? { label: String(text ?? ''), color: 'default' }
      const tag = h(
        Tag,
        {
          color: meta.color,
          style: text === 'fail' && record.failReason ? { cursor: 'pointer' } : undefined,
        },
        { default: () => meta.label },
      )
      if (text === 'fail' && record.failReason) {
        return h(
          Tooltip,
          { title: `失败原因：${record.failReason}`, overlayStyle: { maxWidth: '360px' } },
          { default: () => tag },
        )
      }
      return tag
    },
  },
  { title: '描述', dataIndex: 'description', width: 260, ellipsis: { showTitle: true }, key: 'description' },
  { title: '耗时(ms)', dataIndex: 'durationMs', width: 90, align: 'center', key: 'durationMs' },
]

// 将后端返回的权限树转换为 TreeSelect 可用的树形数据
function transformModuleTreeToTreeData(tree: PermissionHolder[] | undefined): Array<{ label: string, title: string, value: string, children?: any[] }> {
  if (!tree || !tree.length)
    return []
  // 仅保留 showTreeNode !== 'no' 的节点（后端控制前端展示）
  return tree.filter(node => !node.showTreeNode || node.showTreeNode === 'yes')
    .map((node) => {
      const item: any = { label: node.name, title: node.name, value: node.code }
      if (node.children && node.children.length)
        item.children = transformModuleTreeToTreeData(node.children)
      return item
    })
}

const formSchema: FormItemSchema[] = [
  {
    name: 'modelCodes',
    label: '模块',
    type: 'treeSelect',
    placeholder: '选择模块',
    valueStrategy: 'leaf',
    loadOptions: async () => transformModuleTreeToTreeData(await queryModuleTree()),
    componentProps: { allowClear: true, showSearch: true, treeCheckable: true, multiple: true, maxTagCount: 2 },
  },
  {
    name: 'accountCodes',
    label: '用户',
    type: 'select',
    placeholder: '选择用户',
    loadOptions: async () => {
      const users: CodeNameDTO[] = await listAllUser()
      return (users || []).map(u => ({ label: u.name, value: u.code }))
    },
    componentProps: { mode: 'multiple', allowClear: true, showSearch: true, maxTagCount: 2 },
  },
  { name: 'operationTypes', label: '操作类型', type: 'select', placeholder: '选择操作类型', options: Object.values(OperationTypeMap), componentProps: { mode: 'multiple', allowClear: true, maxTagCount: 2 } },
  { name: 'result', label: '结果', type: 'select', placeholder: '请选择结果', options: Object.values(OperationResultMap) },
  // 高级字段
  { name: 'operationTime', label: '操作时间', type: 'daterange', advanced: true, componentProps: { valueFormat: 'YYYY-MM-DD' } },
  { name: 'clientIp', label: '客户端IP', type: 'input', placeholder: '输入IP', advanced: true },
]
</script>

<template>
  <page-container full-height>
    <SuperTableCard
      title="操作日志"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="queryOperationLogs"
      :table-props="{
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <ExportButton access="102-02-02" :export-api="exportOperationLogs" :params="() => lastQueryParams" />
      </template>
    </SuperTableCard>
  </page-container>
</template>
