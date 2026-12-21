<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import type { SysNoticeVO } from '~@/api/system/notice'
import { message } from 'ant-design-vue'
import { addNotice, updateNotice } from '~@/api/system/notice'
import DictSelect from '~@/components/dict-select/index.vue'

const emit = defineEmits<(e: 'ok') => void>()

const noticeTypeFallback = [
  { label: '系统通知', value: 1, tagType: 'info' },
  { label: '平台公告', value: 2, tagType: 'warning' },
]

const visible = ref(false)
const confirmLoading = ref(false)
const isUpdate = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive({
  code: '',
  title: '',
  noticeType: 1,
  content: '',
  publishNow: true,
})

function open(record?: SysNoticeVO) {
  visible.value = true
  formRef.value?.clearValidate()
  if (record?.code) {
    isUpdate.value = true
    formData.code = record.code
    formData.title = record.title
    formData.noticeType = record.noticeType
    formData.content = record.content
    formData.publishNow = false
  }
  else {
    isUpdate.value = false
    formData.code = ''
    formData.title = ''
    formData.noticeType = 1
    formData.content = ''
    formData.publishNow = true
  }
}

async function handleOk() {
  try {
    await formRef.value?.validate()
  }
  catch {
    return
  }
  confirmLoading.value = true
  try {
    if (isUpdate.value) {
      await updateNotice({
        code: formData.code,
        title: formData.title.trim(),
        noticeType: formData.noticeType,
        content: formData.content.trim(),
      })
      message.success('修改成功')
    }
    else {
      await addNotice({
        title: formData.title.trim(),
        noticeType: formData.noticeType,
        content: formData.content.trim(),
        publishNow: formData.publishNow,
      })
      message.success('新增成功')
    }
    visible.value = false
    emit('ok')
  }
  catch {
    // 业务校验或接口错误已由全局拦截器统一提示，保持弹窗开启供修改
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
    :title="isUpdate ? '修改通知公告' : '新增通知公告'"
    :confirm-loading="confirmLoading"
    :width="640"
    @ok="handleOk"
  >
    <a-form ref="formRef" :model="formData" :label-col="{ span: 4 }" :wrapper-col="{ span: 19 }">
      <a-form-item label="标题" name="title" :rules="[{ required: true, message: '请输入标题' }]">
        <a-input v-model:value="formData.title" placeholder="请输入通知标题" :maxlength="200" />
      </a-form-item>
      <a-form-item label="类型" name="noticeType" :rules="[{ required: true, message: '请选择类型' }]">
        <DictSelect
          v-model="formData.noticeType"
          dict-type="sys_notice_type"
          :fallback="noticeTypeFallback"
          :allow-clear="false"
          placeholder="请选择通知类型"
        />
      </a-form-item>
      <a-form-item label="内容" name="content" :rules="[{ required: true, message: '请输入内容' }]">
        <a-textarea v-model:value="formData.content" placeholder="请输入通知正文" :rows="6" :maxlength="10000" show-count />
      </a-form-item>
      <a-form-item v-if="!isUpdate" label="立即发布">
        <a-switch v-model:checked="formData.publishNow" checked-children="发布并推送" un-checked-children="存为草稿" />
      </a-form-item>
    </a-form>
  </CrudModal>
</template>
