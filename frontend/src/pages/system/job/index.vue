<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysJobVO } from '~@/api/system/job'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import { message, Modal } from 'ant-design-vue'
import { deleteJob, listJobPageable, runJobOnce, updateJobStatus } from '~@/api/system/job'
import DictTag from '~@/components/dict-tag/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import JobEditModal from './components/job-edit-modal/index.vue'
import JobLogDrawer from './components/job-log-drawer/index.vue'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof JobEditModal> | null>(null)
const logDrawerRef = ref<InstanceType<typeof JobLogDrawer> | null>(null)

const jobStatusFallbackMap = {
  1: { label: '运行中', color: 'success' },
  0: { label: '已暂停', color: 'default' },
}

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

const formSchema: FormItemSchema[] = [
  { name: 'jobName', label: '任务名称', type: 'input', placeholder: '请输入任务名称' },
  { name: 'jobGroup', label: '任务分组', type: 'input', placeholder: '请输入分组' },
  {
    name: 'status',
    label: '状态',
    type: 'select',
    placeholder: '请选择',
    options: [
      { label: '运行中', value: 1 },
      { label: '已暂停', value: 0 },
    ],
  },
]

function openEdit(record?: SysJobVO | Record<string, any>) {
  editModalRef.value?.open(record as SysJobVO | undefined)
}

function openLogs(record: SysJobVO | Record<string, any>) {
  logDrawerRef.value?.open(record as SysJobVO)
}

function handleToggleStatus(record: SysJobVO | Record<string, any>) {
  const job = record as SysJobVO
  const target = job.status === 1 ? 0 : 1
  const text = target === 1 ? '恢复运行' : '暂停'
  Modal.confirm({
    title: `确认${text}该任务？`,
    content: `确定${text}定时任务【${job.jobName}】？`,
    async onOk() {
      await updateJobStatus({ code: job.code, status: target })
      message.success(`${text}成功`)
      superRef.value?.initQuery()
    },
  })
}

function handleRunOnce(record: SysJobVO | Record<string, any>) {
  const job = record as SysJobVO
  Modal.confirm({
    title: '确认立即执行一次？',
    content: `确定立即异步触发一次【${job.jobName}】？`,
    async onOk() {
      await runJobOnce({ code: job.code })
      message.success('已触发执行，请稍后查看执行日志')
    },
  })
}

function handleDelete(record: SysJobVO | Record<string, any>) {
  const job = record as SysJobVO
  Modal.confirm({
    title: '确认删除该任务？',
    content: `确定删除定时任务【${job.jobName}】？`,
    async onOk() {
      await deleteJob({ code: job.code })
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
        <template v-if="column.key === 'status'">
          <DictTag dict-type="sys_job_status" :value="record.status" :fallback-map="jobStatusFallbackMap" />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space :size="4">
            <a-button v-access="'103-06-03'" type="link" size="small" @click="openEdit(record)">
              修改
            </a-button>
            <a-button v-access="'103-06-05'" type="link" size="small" @click="handleToggleStatus(record)">
              {{ record.status === 1 ? '暂停' : '启用' }}
            </a-button>
            <a-button v-access="'103-06-05'" type="link" size="small" @click="handleRunOnce(record)">
              执行一次
            </a-button>
            <a-button v-access="'103-06-06'" type="link" size="small" @click="openLogs(record)">
              日志
            </a-button>
            <a-button v-access="'103-06-04'" type="link" size="small" danger @click="handleDelete(record)">
              删除
            </a-button>
          </a-space>
        </template>
      </template>
    </SuperTableCard>

    <JobEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
    <JobLogDrawer ref="logDrawerRef" />
  </page-container>
</template>
