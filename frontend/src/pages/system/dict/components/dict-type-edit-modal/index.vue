<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import type { SysDictTypeAddDTO, SysDictTypeUpdateDTO, SysDictTypeVO } from '~@/api/system/dict'
import { message } from 'ant-design-vue'
import { addDictType, updateDictType } from '~@/api/system/dict'

const emit = defineEmits<(e: 'ok') => void>()

const visible = ref(false)
const confirmLoading = ref(false)
const isUpdate = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive<{
  code?: string
  dictName: string
  dictType: string
  status: number
  remark?: string
}>({
  code: undefined,
  dictName: '',
  dictType: '',
  status: 1,
  remark: '',
})

const title = computed(() => (isUpdate.value ? '修改字典类型' : '新增字典类型'))

function open(record?: SysDictTypeVO) {
  visible.value = true
  formRef.value?.clearValidate()
  if (record?.code) {
    isUpdate.value = true
    formData.code = record.code
    formData.dictName = record.dictName
    formData.dictType = record.dictType
    formData.status = record.status ?? 1
    formData.remark = record.remark || ''
  }
  else {
    isUpdate.value = false
    formData.code = undefined
    formData.dictName = ''
    formData.dictType = ''
    formData.status = 1
    formData.remark = ''
  }
}

async function handleOk() {
  try {
    await formRef.value?.validate()
    confirmLoading.value = true
    if (isUpdate.value && formData.code) {
      const payload: SysDictTypeUpdateDTO = {
        code: formData.code,
        dictType: formData.dictType.trim(),
        dictName: formData.dictName.trim(),
        status: formData.status,
        remark: formData.remark?.trim() || undefined,
      }
      await updateDictType(payload)
      message.success('字典类型修改成功')
    }
    else {
      const payload: SysDictTypeAddDTO = {
        dictType: formData.dictType.trim(),
        dictName: formData.dictName.trim(),
        status: formData.status,
        remark: formData.remark?.trim() || undefined,
      }
      await addDictType(payload)
      message.success('字典类型新增成功')
    }
    visible.value = false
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
    :width="520"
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
        name="dictName"
        label="字典名称"
        :rules="[{ required: true, message: '请输入字典名称' }]"
      >
        <a-input v-model:value="formData.dictName" :maxlength="100" placeholder="请输入字典名称，如：用户状态" />
      </a-form-item>

      <a-form-item
        name="dictType"
        label="字典类型"
        :rules="[{ required: true, message: '请输入字典类型编码' }]"
      >
        <a-input v-model:value="formData.dictType" :maxlength="64" placeholder="请输入唯一类型编码，如：sys_user_status" />
      </a-form-item>

      <a-form-item name="status" label="状态">
        <a-radio-group v-model:value="formData.status">
          <a-radio :value="1">
            启用
          </a-radio>
          <a-radio :value="0">
            停用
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
