<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysJobVO } from '~@/api/system/job'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { deleteJob, listJobPageable, runJobOnce, updateJobStatus } from '~@/api/system/job'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import { useDict } from '~@/composables/dict'
import JobEditModal from './components/job-edit-modal/index.vue'
import JobLogDrawer from './components/job-log-drawer/index.vue'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof JobEditModal> | null>(null)
const logDrawerRef = ref<InstanceType<typeof JobLogDrawer> | null>(null)

const jobGroupFallbackMap = {
  SYSTEM: { label: '系统任务', color: 'processing' },
  DEFAULT: { label: '默认分组', color: 'default' },
}
const { options: jobGroupOptions } = useDict('sys_job_group', [
  { label: '系统任务', value: 'SYSTEM', tagType: 'info' },
  { label: '默认分组', value: 'DEFAULT', tagType: 'default' },
])

const jobStatusOptions = [
  { label: '运行中', value: 1 },
  { label: '已暂停', value: 0 },
]

const columns: TableColumnType<SysJobVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '任务名称',
    dataIndex: 'jobName',
    key: 'jobName',
    width: 170,
  },
  {
    title: '分组',
    dataIndex: 'jobGroup',
    key: 'jobGroup',
    width: 100,
    align: 'center',
  },
  {
    title: '处理器',
    key: 'handler',
    width: 240,
    ellipsis: { showTitle: true },
    customRender: ({ record }) => `${record.beanName}.${record.methodName}`,
  },
  {
    title: 'Cron表达式',
    dataIndex: 'cronExpression',
    key: 'cronExpression',
    width: 140,
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 100,
    align: 'center',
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
    width: 250,
    fixed: 'right',
    align: 'center',
  },
]

const formSchema = computed<FormItemSchema[]>(() => [
  { name: 'jobName', label: '任务名称', type: 'input', placeholder: '请输入任务名称' },
  { name: 'jobGroup', label: '任务分组', type: 'select', placeholder: '请选择分组', options: jobGroupOptions.value },
  {
    name: 'status',
    label: '状态',
    type: 'select',
    placeholder: '请选择',
    options: jobStatusOptions,
  },
])

function openEdit(record?: SysJobVO | Record<string, any>) {
  editModalRef.value?.open(record as SysJobVO | undefined)
}

function openLogs(record: SysJobVO | Record<string, any>) {
  logDrawerRef.value?.open(record as SysJobVO)
}

function buildRowActions(record: SysJobVO | Record<string, any>): TableActionItem[] {
  const job = record as SysJobVO
  const targetStatus = job.status === 1 ? 0 : 1
  const toggleText = targetStatus === 1 ? '恢复运行' : '暂停'
  return [
    {
      label: '修改',
      access: '103-06-03',
      onClick: () => openEdit(job),
    },
    {
      label: job.status === 1 ? '暂停' : '启用',
      access: '103-06-05',
      confirm: {
        title: `确认${toggleText}该任务？`,
        content: `确定${toggleText}定时任务【${job.jobName}】？`,
      },
      onClick: async () => {
        await updateJobStatus({ code: job.code, status: targetStatus })
        message.success(`${toggleText}成功`)
        superRef.value?.initQuery()
      },
    },
    {
      label: '执行一次',
      access: '103-06-05',
      confirm: {
        title: '确认立即执行一次？',
        content: `确定立即异步触发一次【${job.jobName}】？`,
      },
      onClick: async () => {
        await runJobOnce({ code: job.code })
        message.success('已触发执行，请稍后查看执行日志')
      },
    },
    {
      label: '日志',
      access: '103-06-06',
      onClick: () => openLogs(job),
    },
    {
      label: '删除',
      access: '103-06-04',
      danger: true,
      confirm: {
        title: '确认删除该任务？',
        content: `确定删除定时任务【${job.jobName}】？`,
      },
      onClick: async () => {
        await deleteJob({ code: job.code })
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
      title="定时任务"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listJobPageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-button v-access="'103-06-02'" type="primary" @click="openEdit()">
          新增任务
        </a-button>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'jobGroup'">
          <DictTag dict-type="sys_job_group" :value="record.jobGroup" :fallback-map="jobGroupFallbackMap" />
        </template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="record.status === 1 ? 'success' : 'default'">
            {{ record.status === 1 ? '运行中' : '已暂停' }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" :max-visible="4" />
        </template>
      </template>
    </SuperTableCard>

    <JobEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
    <JobLogDrawer ref="logDrawerRef" />
  </page-container>
</template>
