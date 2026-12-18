<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysJobLogVO, SysJobVO } from '~@/api/system/job'
import { listJobLogPageable } from '~@/api/system/job'

const visible = ref(false)
const loading = ref(false)
const currentJob = ref<SysJobVO | null>(null)
const logs = ref<SysJobLogVO[]>([])
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
})

const columns: TableColumnType<SysJobLogVO>[] = [
  { title: '开始时间', dataIndex: 'startTime', width: 165 },
  { title: '耗时(ms)', dataIndex: 'durationMs', width: 95, align: 'right' },
  { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
  { title: '异常信息', dataIndex: 'errorMessage', ellipsis: { showTitle: true }, customRender: ({ text }) => text || '-' },
]

async function loadLogs() {
  if (!currentJob.value)
    return
  loading.value = true
  try {
    const res = await listJobLogPageable({
      jobCode: currentJob.value.code,
      pageNumber: pagination.current,
      pageSize: pagination.pageSize,
    })
    logs.value = res?.content || []
    pagination.total = res?.pageable?.totalRow ?? 0
  }
  finally {
    loading.value = false
  }
}

function open(job: SysJobVO) {
  currentJob.value = job
  pagination.current = 1
  visible.value = true
  loadLogs()
}

function handleTableChange(pag: any) {
  pagination.current = pag.current || 1
  pagination.pageSize = pag.pageSize || 10
  loadLogs()
}

defineExpose({ open })
</script>

<template>
  <CrudDrawer
    v-model:open="visible"
    :title="currentJob ? `执行日志 - ${currentJob.jobName}` : '执行日志'"
    :width="760"
  >
    <a-table
      :loading="loading"
      :columns="columns"
      :data-source="logs"
      :pagination="pagination"
      row-key="code"
      size="small"
      bordered
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === 1 ? 'success' : 'error'">
            {{ record.status === 1 ? '成功' : '失败' }}
          </a-tag>
        </template>
      </template>
    </a-table>
  </CrudDrawer>
</template>
