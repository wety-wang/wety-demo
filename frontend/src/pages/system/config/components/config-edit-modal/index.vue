<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import type { SelectValue } from 'ant-design-vue/es/select'
import type { SysConfigAddDTO, SysConfigType, SysConfigUpdateDTO, SysConfigVO } from '~@/api/system/config'
import { message } from 'ant-design-vue'
import { addSysConfig, updateSysConfig } from '~@/api/system/config'

const emit = defineEmits<(e: 'ok') => void>()

const configTypeOptions = [
  { label: '字符串（STRING）', value: 'STRING' },
  { label: '数字（NUMBER）', value: 'NUMBER' },
  { label: '布尔（BOOLEAN）', value: 'BOOLEAN' },
  { label: 'JSON（JSON）', value: 'JSON' },
]

const visible = ref(false)
const confirmLoading = ref(false)
const isUpdate = ref(false)
const formRef = ref<FormInstance>()
const appStore = useAppStore()

const formData = reactive<{
  code?: string
  configName: string
  configKey: string
  configValue: string
  configType: SysConfigType | string
  builtIn: number
  remark?: string
}>({
  code: undefined,
  configName: '',
  configKey: '',
  configValue: '',
  configType: 'STRING',
  builtIn: 0,
  remark: '',
})

const title = computed(() => (isUpdate.value ? '修改系统参数' : '新增系统参数'))

function validateConfigValue(_rule: any, value: string) {
  if (value === undefined || value === null || String(value).trim() === '')
    return Promise.reject(new Error('请输入参数键值'))

  const trimmed = String(value).trim()
  if (formData.configType === 'NUMBER' && !Number.isFinite(Number(trimmed)))
    return Promise.reject(new Error('数字类型参数请输入合法数值'))

  if (formData.configType === 'BOOLEAN' && !['true', 'false'].includes(trimmed.toLowerCase()))
    return Promise.reject(new Error('布尔类型参数请输入 true 或 false'))

  if (formData.configType === 'JSON') {
    try {
      JSON.parse(trimmed)
    }
    catch {
      return Promise.reject(new Error('JSON 类型参数请输入合法的 JSON 格式'))
    }
  }
  return Promise.resolve()
}

function handleConfigTypeChange(nextType: SelectValue) {
  if (nextType === 'BOOLEAN') {
    const normalized = String(formData.configValue).trim().toLowerCase()
    formData.configValue = normalized === 'true' ? 'true' : 'false'
  }
}

function open(record?: SysConfigVO) {
  visible.value = true
  formRef.value?.clearValidate()
  if (record?.code) {
    isUpdate.value = true
    formData.code = record.code
    formData.configName = record.configName
    formData.configKey = record.configKey
    formData.configType = record.configType || 'STRING'
    const rawValue = record.configValue ?? ''
    formData.configValue = formData.configType === 'BOOLEAN'
      ? (String(rawValue).trim().toLowerCase() === 'true' ? 'true' : 'false')
      : rawValue
    formData.builtIn = record.builtIn ?? 0
    formData.remark = record.remark || ''
  }
  else {
    isUpdate.value = false
    formData.code = undefined
    formData.configName = ''
    formData.configKey = ''
    formData.configValue = ''
    formData.configType = 'STRING'
    formData.builtIn = 0
    formData.remark = ''
  }
}

async function handleOk() {
  try {
    await formRef.value?.validate()
    confirmLoading.value = true
    if (isUpdate.value && formData.code) {
      const payload: SysConfigUpdateDTO = {
        code: formData.code,
        configKey: formData.configKey.trim(),
        configName: formData.configName.trim(),
        configValue: formData.configValue,
        configType: formData.configType,
        builtIn: formData.builtIn,
        remark: formData.remark?.trim() || undefined,
      }
      await updateSysConfig(payload)
      message.success('系统参数修改成功')
    }
    else {
      const payload: SysConfigAddDTO = {
        configKey: formData.configKey.trim(),
        configName: formData.configName.trim(),
        configValue: formData.configValue,
        configType: formData.configType,
        builtIn: formData.builtIn,
        remark: formData.remark?.trim() || undefined,
      }
      await addSysConfig(payload)
      message.success('系统参数新增成功')
    }
    visible.value = false
    await appStore.loadPublicConfig(true)
    emit('ok')
  }
  catch {
    // 校验或接口异常阻断关闭
  }
  finally {
    confirmLoading.value = false
  }
}

function handleCancel() {
  formRef.value?.resetFields()
  visible.value = false
}

defineExpose({ open })
</script>

<template>
  <CrudModal
    v-model:open="visible"
    :title="title"
    :confirm-loading="confirmLoading"
    :width="560"
    @ok="handleOk"
    @cancel="handleCancel"
  >
    <a-form
      ref="formRef"
      class="modal-validate-form"
      :model="formData"
      :label-col="{ style: { width: '96px' } }"
      :wrapper-col="{ flex: 1 }"
    >
      <a-form-item
        name="configName"
        label="参数名称"
        :rules="[{ required: true, message: '请输入参数名称' }]"
      >
        <a-input v-model:value="formData.configName" :maxlength="100" placeholder="请输入参数名称" />
      </a-form-item>

      <a-form-item
        name="configKey"
        label="参数键名"
        :rules="[{ required: true, message: '请输入参数键名' }]"
      >
        <a-input
          v-model:value="formData.configKey"
          :disabled="isUpdate"
          :maxlength="100"
          placeholder="如：sys.account.initPassword"
        />
      </a-form-item>

      <a-form-item
        name="configType"
        label="参数类型"
        :rules="[{ required: true, message: '请选择参数类型' }]"
      >
        <a-select
          v-model:value="formData.configType"
          :disabled="isUpdate && formData.builtIn === 1"
          :options="configTypeOptions"
          placeholder="请选择参数类型"
          @change="handleConfigTypeChange"
        />
      </a-form-item>

      <a-form-item
        name="configValue"
        label="参数键值"
        :rules="[{ required: true, validator: validateConfigValue }]"
      >
        <a-radio-group
          v-if="formData.configType === 'BOOLEAN'"
          v-model:value="formData.configValue"
        >
          <a-radio value="true">
            是（true）
          </a-radio>
          <a-radio value="false">
            否（false）
          </a-radio>
        </a-radio-group>
        <a-input
          v-else-if="formData.configType === 'NUMBER'"
          v-model:value="formData.configValue"
          :maxlength="50"
          placeholder="请输入数字"
        />
        <a-textarea
          v-else
          v-model:value="formData.configValue"
          :maxlength="2000"
          :rows="3"
          placeholder="请输入参数键值"
        />
      </a-form-item>

      <a-form-item name="builtIn" label="系统内置">
        <a-radio-group v-model:value="formData.builtIn" :disabled="isUpdate">
          <a-radio :value="0">
            否
          </a-radio>
          <a-radio :value="1">
            是
          </a-radio>
        </a-radio-group>
      </a-form-item>

      <a-form-item name="remark" label="备注">
        <a-textarea v-model:value="formData.remark" :maxlength="500" :rows="3" placeholder="请输入备注" />
      </a-form-item>
    </a-form>
  </CrudModal>
</template>

<style scoped lang="less">
.modal-validate-form {
  :deep(.ant-form-item-explain),
  :deep(.ant-form-item-explain-error) {
    line-height: 1.6;
    padding-bottom: 2px;
  }

  :deep(.ant-form-show-help-item) {
    overflow: visible;
  }
}
</style>
