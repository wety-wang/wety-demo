<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import type { SysDictItemAddDTO, SysDictItemUpdateDTO, SysDictItemVO } from '~@/api/system/dict'
import { message } from 'ant-design-vue'
import { addDictItem, updateDictItem } from '~@/api/system/dict'
import { clearDictCache } from '~@/composables/dict'

const emit = defineEmits<(e: 'ok') => void>()

interface OpenOptions {
  dictType: string
  record?: SysDictItemVO
}

const tagTypeOptions = [
  { label: '默认（default）', value: 'default' },
  { label: '成功（success）', value: 'success' },
  { label: '信息（info）', value: 'info' },
  { label: '警告（warning）', value: 'warning' },
  { label: '错误（error）', value: 'error' },
]

const visible = ref(false)
const confirmLoading = ref(false)
const isUpdate = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive<{
  code?: string
  dictType: string
  itemLabel: string
  itemValue: string
  sortOrder: number
  status: number
  tagType: string
  remark?: string
}>({
  code: undefined,
  dictType: '',
  itemLabel: '',
  itemValue: '',
  sortOrder: 0,
  status: 1,
  tagType: 'default',
  remark: '',
})

const title = computed(() => (isUpdate.value ? '修改字典项' : '新增字典项'))

function open(options: OpenOptions) {
  visible.value = true
  formRef.value?.clearValidate()
  formData.dictType = options.dictType
  if (options.record?.code) {
    const record = options.record
    isUpdate.value = true
    formData.code = record.code
    formData.itemLabel = record.itemLabel
    formData.itemValue = record.itemValue
    formData.sortOrder = record.sortOrder ?? 0
    formData.status = record.status ?? 1
    formData.tagType = record.tagType || 'default'
    formData.remark = record.remark || ''
  }
  else {
    isUpdate.value = false
    formData.code = undefined
    formData.itemLabel = ''
    formData.itemValue = ''
    formData.sortOrder = 0
    formData.status = 1
    formData.tagType = 'default'
    formData.remark = ''
  }
}

async function handleOk() {
  try {
    await formRef.value?.validate()
    confirmLoading.value = true
    if (isUpdate.value && formData.code) {
      const payload: SysDictItemUpdateDTO = {
        code: formData.code,
        dictType: formData.dictType,
        itemLabel: formData.itemLabel.trim(),
        itemValue: formData.itemValue.trim(),
        sortOrder: formData.sortOrder,
        status: formData.status,
        tagType: formData.tagType || 'default',
        remark: formData.remark?.trim() || undefined,
      }
      await updateDictItem(payload)
      message.success('字典项修改成功')
    }
    else {
      const payload: SysDictItemAddDTO = {
        dictType: formData.dictType,
        itemLabel: formData.itemLabel.trim(),
        itemValue: formData.itemValue.trim(),
        sortOrder: formData.sortOrder,
        status: formData.status,
        tagType: formData.tagType || 'default',
        remark: formData.remark?.trim() || undefined,
      }
      await addDictItem(payload)
      message.success('字典项新增成功')
    }
    visible.value = false
    clearDictCache(formData.dictType)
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
      <a-form-item label="字典类型">
        <a-input :value="formData.dictType" disabled />
      </a-form-item>

      <a-form-item
        name="itemLabel"
        label="字典标签"
        :rules="[{ required: true, message: '请输入字典标签' }]"
      >
        <a-input v-model:value="formData.itemLabel" :maxlength="100" placeholder="请输入展示标签，如：启用" />
      </a-form-item>

      <a-form-item
        name="itemValue"
        label="字典值"
        :rules="[{ required: true, message: '请输入字典值' }]"
      >
        <a-input v-model:value="formData.itemValue" :maxlength="100" placeholder="请输入字典值，如：1" />
      </a-form-item>

      <a-form-item name="tagType" label="标签样式">
        <a-select v-model:value="formData.tagType" :options="tagTypeOptions" placeholder="请选择标签样式" />
      </a-form-item>

      <a-form-item name="sortOrder" label="显示排序">
        <a-input-number v-model:value="formData.sortOrder" :min="0" :max="99999" style="width: 100%;" />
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
