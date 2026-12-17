<script setup lang="ts">
import type { FormInstance } from 'ant-design-vue'
import { UserOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { updateProfileApi } from '~@/api/common/user'

const userStore = useUserStore()
const { userInfo, isSuperAdmin } = storeToRefs(userStore)

const formRef = ref<FormInstance>()
const submitLoading = ref(false)

const formState = reactive({
  userName: '',
  email: '',
  phoneNumber: '',
})

const readonlyInfo = computed(() => ({
  username: userInfo.value?.username || '-',
  identity: isSuperAdmin.value ? '超级管理员' : '普通账号',
  primaryDeptName: userInfo.value?.primaryDeptName || '未分配部门',
}))

function syncFormFromUserInfo() {
  formState.userName = userInfo.value?.nickname || ''
  formState.email = userInfo.value?.email || ''
  formState.phoneNumber = userInfo.value?.phoneNumber || ''
  formRef.value?.clearValidate()
}

watch(
  userInfo,
  () => {
    syncFormFromUserInfo()
  },
  { immediate: true },
)

function validateUserName(_rule: any, value: string) {
  const trimmed = value?.trim() || ''
  if (!trimmed)
    return Promise.reject(new Error('请输入真实姓名'))
  if (trimmed.length > 100)
    return Promise.reject(new Error('真实姓名长度不能超过 100 个字符'))
  return Promise.resolve()
}

function validateEmail(_rule: any, value: string) {
  const trimmed = value?.trim() || ''
  if (!trimmed)
    return Promise.resolve()
  if (trimmed.length > 100)
    return Promise.reject(new Error('电子邮箱长度不能超过 100 个字符'))
  if (!/^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/.test(trimmed))
    return Promise.reject(new Error('请输入正确的电子邮箱格式'))
  return Promise.resolve()
}

function validatePhoneNumber(_rule: any, value: string) {
  const trimmed = value?.trim() || ''
  if (!trimmed)
    return Promise.resolve()
  if (!/^1[3-9]\d{9}$/.test(trimmed))
    return Promise.reject(new Error('请输入正确的 11 位中国大陆手机号'))
  return Promise.resolve()
}

async function handleSubmit() {
  if (submitLoading.value)
    return
  try {
    await formRef.value?.validate()
    submitLoading.value = true
    await updateProfileApi({
      userName: formState.userName.trim(),
      email: formState.email.trim() || undefined,
      phoneNumber: formState.phoneNumber.trim() || undefined,
    })
    await userStore.getUserInfo()
    message.success('个人资料更新成功')
  }
  catch {
    // 校验失败或接口异常由全局拦截器提示
  }
  finally {
    submitLoading.value = false
  }
}
</script>

<template>
  <!-- 标题：基本设置 -->
  <a-card title="基本设置" :bordered="false">
    <a-row :gutter="24">
      <a-col :xs="24" :md="14">
        <a-form
          ref="formRef"
          layout="vertical"
          :model="formState"
          style="max-width: 420px;"
        >
          <a-form-item
            name="userName"
            label="真实姓名"
            :rules="[{ required: true, validator: validateUserName }]"
          >
            <a-input
              v-model:value="formState.userName"
              :maxlength="100"
              allow-clear
              placeholder="请输入真实姓名"
            />
          </a-form-item>

          <a-form-item
            name="email"
            label="电子邮箱"
            :rules="[{ validator: validateEmail }]"
          >
            <a-input
              v-model:value="formState.email"
              :maxlength="100"
              allow-clear
              placeholder="请输入电子邮箱"
            />
          </a-form-item>

          <a-form-item
            name="phoneNumber"
            label="联系电话"
            :rules="[{ validator: validatePhoneNumber }]"
          >
            <a-input
              v-model:value="formState.phoneNumber"
              :maxlength="11"
              allow-clear
              placeholder="请输入 11 位手机号码"
            />
          </a-form-item>

          <a-form-item label="登录名" extra="由组织管理员维护，暂不支持自行修改">
            <a-input :value="readonlyInfo.username" disabled />
          </a-form-item>

          <a-form-item label="账号身份" extra="由组织管理员维护">
            <a-input :value="readonlyInfo.identity" disabled />
          </a-form-item>

          <a-form-item label="主部门" extra="由组织管理员在「用户管理」中维护">
            <a-input :value="readonlyInfo.primaryDeptName" disabled />
          </a-form-item>

          <a-form-item>
            <a-space>
              <a-button type="primary" :loading="submitLoading" @click="handleSubmit">
                保存修改
              </a-button>
              <a-button :disabled="submitLoading" @click="syncFormFromUserInfo">
                重置
              </a-button>
            </a-space>
          </a-form-item>
        </a-form>
      </a-col>
      <a-col :xs="24" :md="10">
        <p class="font-medium mb-3">
          头像
        </p>
        <div class="flex flex-col items-start">
          <a-avatar :size="96" :src="userInfo?.avatar || undefined">
            <template #icon>
              <UserOutlined />
            </template>
          </a-avatar>
          <span class="mt-3 text-12px text-[var(--text-color-1)]">
            当前使用系统默认头像
          </span>
        </div>
      </a-col>
    </a-row>
  </a-card>
</template>
