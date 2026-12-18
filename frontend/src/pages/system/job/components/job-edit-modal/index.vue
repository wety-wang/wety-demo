<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import type { JobHandlerOptionVO, SysJobVO } from '~@/api/system/job'
import { message } from 'ant-design-vue'
import { addJob, listJobHandlers, updateJob } from '~@/api/system/job'
import DictSelect from '~@/components/dict-select/index.vue'

const emit = defineEmits<(e: 'ok') => void>()

const jobGroupFallback = [
  { label: '系统任务', value: 'SYSTEM', tagType: 'info' },
  { label: '默认分组', value: 'DEFAULT', tagType: 'default' },
]

const visible = ref(false)
const confirmLoading = ref(false)
const isUpdate = ref(false)
const formRef = ref<FormInstance>()
const handlers = ref<JobHandlerOptionVO[]>([])

const formData = reactive({
  code: '',
  jobName: '',
  jobGroup: 'SYSTEM',
  handlerKey: '',
  beanName: '',
  methodName: '',
  methodParams: '',
  cronExpression: '0 0 3 * * ?',
  status: 0,
  concurrent: 0,
  remark: '',
})

const handlerOptions = computed(() =>
  handlers.value.map(h => ({
    label: `${h.beanName}.${h.methodName}（${h.description}）`,
    value: `${h.beanName}#${h.methodName}`,
  })),
)

function handleHandlerChange(val: any) {
  const [beanName, methodName] = String(val || '').split('#')
  formData.beanName = beanName || ''
  formData.methodName = methodName || ''
}

async function open(record?: SysJobVO) {
  visible.value = true
  formRef.value?.clearValidate()
  handlers.value = await listJobHandlers().catch(() => [])

  if (record?.code) {
    isUpdate.value = true
    formData.code = record.code
    formData.jobName = record.jobName
    formData.jobGroup = record.jobGroup || 'DEFAULT'
    formData.beanName = record.beanName
    formData.methodName = record.methodName
    formData.handlerKey = `${record.beanName}#${record.methodName}`
    formData.methodParams = record.methodParams || ''
    formData.cronExpression = record.cronExpression
    formData.status = record.status
    formData.concurrent = record.concurrent
    formData.remark = record.remark || ''
  }
  else {
    isUpdate.value = false
    formData.code = ''
    formData.jobName = ''
    formData.jobGroup = 'SYSTEM'
    const first = handlers.value[0]
    formData.handlerKey = first ? `${first.beanName}#${first.methodName}` : ''
    formData.beanName = first?.beanName || ''
    formData.methodName = first?.methodName || ''
    formData.methodParams = ''
    formData.cronExpression = '0 0 3 * * ?'
    formData.status = 0
    formData.concurrent = 0
    formData.remark = ''
  }
}

async function handleOk() {
  await formRef.value?.validate()
  confirmLoading.value = true
  try {
    if (isUpdate.value) {
      await updateJob({
        code: formData.code,
        jobName: formData.jobName.trim(),
        jobGroup: formData.jobGroup.trim() || 'DEFAULT',
        beanName: formData.beanName,
        methodName: formData.methodName,
        methodParams: formData.methodParams.trim() || undefined,
        cronExpression: formData.cronExpression.trim(),
        concurrent: formData.concurrent,
        remark: formData.remark.trim() || undefined,
      })
      message.success('修改成功')
    }
    else {
      await addJob({
        jobName: formData.jobName.trim(),
        jobGroup: formData.jobGroup.trim() || 'DEFAULT',
        beanName: formData.beanName,
        methodName: formData.methodName,
        methodParams: formData.methodParams.trim() || undefined,
        cronExpression: formData.cronExpression.trim(),
        status: formData.status,
        concurrent: formData.concurrent,
        remark: formData.remark.trim() || undefined,
      })
      message.success('新增成功')
    }
    visible.value = false
    emit('ok')
  }
  finally {
    confirmLoading.value = false
  }
}

defineExpose({ open })
</script>

<template>
  <CrudModal
    v-model:open="visible"
    :title="isUpdate ? '修改定时任务' : '新增定时任务'"
    :confirm-loading="confirmLoading"
    :width="620"
    @ok="handleOk"
  >
    <a-form ref="formRef" :model="formData" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
      <a-form-item label="任务名称" name="jobName" :rules="[{ required: true, message: '请输入任务名称' }]">
        <a-input v-model:value="formData.jobName" placeholder="请输入任务名称" />
      </a-form-item>
      <a-form-item label="任务分组" name="jobGroup">
        <DictSelect
          v-model="formData.jobGroup"
          dict-type="sys_job_group"
          :fallback="jobGroupFallback"
          :allow-clear="false"
          placeholder="请选择任务分组"
        />
      </a-form-item>
      <a-form-item label="任务处理器" name="handlerKey" :rules="[{ required: true, message: '请选择任务处理器' }]">
        <a-select
          v-model:value="formData.handlerKey"
          :options="handlerOptions"
          placeholder="请选择白名单处理器"
          @change="handleHandlerChange"
        />
      </a-form-item>
      <a-form-item label="方法参数" name="methodParams">
        <a-input v-model:value="formData.methodParams" placeholder="可选字符串/JSON参数" />
      </a-form-item>
      <a-form-item label="Cron表达式" name="cronExpression" :rules="[{ required: true, message: '请输入Spring Cron表达式' }]">
        <a-input v-model:value="formData.cronExpression" placeholder="如 0 0 3 * * ?" />
      </a-form-item>
      <a-form-item label="并发执行">
        <a-radio-group v-model:value="formData.concurrent">
          <a-radio :value="0">
            禁止并发
          </a-radio>
          <a-radio :value="1">
            允许并发
          </a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item v-if="!isUpdate" label="初始状态">
        <a-radio-group v-model:value="formData.status">
          <a-radio :value="1">
            立即运行
          </a-radio>
          <a-radio :value="0">
            暂不启动
          </a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item label="备注" name="remark">
        <a-textarea v-model:value="formData.remark" :rows="2" :maxlength="500" />
      </a-form-item>
    </a-form>
  </CrudModal>
</template>
