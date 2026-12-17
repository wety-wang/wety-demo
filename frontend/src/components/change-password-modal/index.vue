<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue'
import { message } from 'ant-design-vue'
import { editPasswordApi } from '~@/api/common/login'

const visible = ref(false)
const confirmLoading = ref(false)
const formRef = ref<FormInstance>()

const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()
const passwordMinLength = computed(() => appStore.publicConfig.passwordMinLength || 6)
const passwordMaxLength = computed(() => Math.max(32, passwordMinLength.value))

const formData = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
})

function open() {
  formData.currentPassword = ''
  formData.newPassword = ''
  formData.confirmPassword = ''
  formRef.value?.clearValidate()
  visible.value = true
}

function validateNewPassword(_rule: any, value: string) {
  if (!value)
    return Promise.reject(new Error('请输入新密码'))
  if (value.length < passwordMinLength.value || value.length > passwordMaxLength.value)
    return Promise.reject(new Error(`新密码长度需在 ${passwordMinLength.value}~${passwordMaxLength.value} 位之间`))
  if (formData.currentPassword && value === formData.currentPassword)
    return Promise.reject(new Error('新密码不能与当前密码相同'))
  return Promise.resolve()
}

function validateConfirmPassword(_rule: any, value: string) {
  if (!value)
    return Promise.reject(new Error('请再次输入新密码'))
  if (value !== formData.newPassword)
    return Promise.reject(new Error('两次输入的新密码不一致'))
  return Promise.resolve()
}

async function handleOk() {
  try {
    await formRef.value?.validate()
    confirmLoading.value = true
    await editPasswordApi({
      currentPassword: formData.currentPassword,
      newPassword: formData.newPassword,
    })
    visible.value = false
    message.success('密码修改成功，请重新登录')
    userStore.resetAuthState()
    await router.replace('/login')
  }
  catch {
    // 校验或接口异常由全局拦截器提示，阻断关闭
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
  <a-modal
    v-model:open="visible"
    title="修改密码"
    :confirm-loading="confirmLoading"
    width="460px"
    destroy-on-close
    @ok="handleOk"
    @cancel="handleCancel"
  >
    <a-form
      ref="formRef"
      class="change-password-form"
      :model="formData"
      :label-col="{ style: { width: '96px' } }"
      :wrapper-col="{ flex: 1 }"
    >
      <a-form-item
        name="currentPassword"
        label="当前密码"
        :rules="[{ required: true, message: '请输入当前密码' }]"
      >
        <a-input-password
          v-model:value="formData.currentPassword"
          :maxlength="32"
          autocomplete="current-password"
          placeholder="请输入当前密码"
        />
      </a-form-item>

      <a-form-item
        name="newPassword"
        label="新密码"
        :rules="[{ required: true, validator: validateNewPassword }]"
      >
        <a-input-password
          v-model:value="formData.newPassword"
          :maxlength="passwordMaxLength"
          autocomplete="new-password"
          :placeholder="`请输入新密码（${passwordMinLength}~${passwordMaxLength}位，不能与当前密码相同）`"
        />
      </a-form-item>

      <a-form-item
        name="confirmPassword"
        label="确认新密码"
        :rules="[{ required: true, validator: validateConfirmPassword }]"
      >
        <a-input-password
          v-model:value="formData.confirmPassword"
          :maxlength="passwordMaxLength"
          autocomplete="new-password"
          placeholder="请再次输入新密码"
        />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<style scoped lang="less">
.change-password-form {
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
