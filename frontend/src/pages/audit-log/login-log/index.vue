<script setup lang="ts">
import type { TableColumnType } from 'ant-design-vue'
import type { LoginLogInfoVO } from '~@/api/audit-log/login'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import { Tag } from 'ant-design-vue'
import dayjs from 'dayjs'
import { h } from 'vue'
import { exportLoginLogs, listLoginLogPageable } from '~@/api/audit-log/login'
import ExportButton from '~@/components/export-button/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'

const lastQueryParams = ref<Record<string, any>>({})

async function queryLoginLogs(params: Record<string, any>) {
  lastQueryParams.value = { ...params }
  return listLoginLogPageable(params as any)
}

// 结果枚举映射（对齐后端 GlobalConst.SUCCESS / GlobalConst.FAIL）
const ResultMap: Record<any, { label: string, value: string, color: string }> = {
  'success': { label: '成功', value: 'success', color: 'success' },
  'fail': { label: '失败', value: 'fail', color: 'error' },
}

// 列定义
const columns: TableColumnType<LoginLogInfoVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => {
      return h('span', null, { default: () => index + 1 })
    },
    fixed: 'left',
  },
  { title: '登录名', dataIndex: 'accountLoginName', width: 105, sorter: true },
  { title: '用户名', dataIndex: 'accountName', width: 110, sorter: true },
  { title: '所属部门', dataIndex: 'deptName', width: 120, ellipsis: { showTitle: true }, customRender: ({ text }) => text || '-' },
  {
    title: '客户端IP',
    dataIndex: 'clientIp',
    width: 220,
    ellipsis: { showTitle: true },
    customRender: ({ record }) => {
      if (!record.clientIp)
        return '-'
      return record.loginLocation ? `${record.clientIp} (${record.loginLocation})` : record.clientIp
    },
  },
  {
    title: '结果',
    dataIndex: 'result',
    width: 80,
    align: 'center',
    customRender: ({ text }) => {
      const normalized = text === 'faild' ? 'fail' : text
      const meta = ResultMap[normalized] ?? { label: String(text ?? ''), color: 'default' }
      return h(Tag, { color: meta.color }, { default: () => meta.label })
    },
  },
  {
    title: '登录时间',
    dataIndex: 'operationTime',
    width: 165,
    sorter: true,
    customRender: ({ text }) => (text ? dayjs(text).format('YYYY-MM-DD HH:mm:ss') : ''),
  },
  {
    title: '描述',
    dataIndex: 'description',
    ellipsis: { showTitle: true },
    width: 200,
    resizable: true,
  },
]

// SuperTableCard 查询表单 schema
const formSchema: FormItemSchema[] = [
  // 基础字段
  { name: 'accountLoginName', label: '登录名', type: 'input', placeholder: '输入登录名' },
  { name: 'accountName', label: '用户名', type: 'input', placeholder: '输入用户名' },
  { name: 'result', label: '结果', type: 'select', placeholder: '请选择结果', options: Object.values(ResultMap) },
  { name: 'clientIp', label: '客户端IP', type: 'input', placeholder: '输入IP' },
  // 高级字段
  { name: 'operationTime', label: '登录时间', type: 'daterange', advanced: true },
]
</script>

<template>
  <page-container full-height>
    <SuperTableCard
      title="登录日志"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="queryLoginLogs"
      :table-props="{
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <ExportButton access="102-01-02" :export-api="exportLoginLogs" :params="() => lastQueryParams" />
      </template>
    </SuperTableCard>
  </page-container>
</template>
