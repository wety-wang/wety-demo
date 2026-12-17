<script setup lang="ts">
import ChangePasswordModal from '~@/components/change-password-modal/index.vue'

interface DataItem {
  key: string
  title: string
  desc: string
  actionText: string
  enabled: boolean
}

const userStore = useUserStore()
const { userInfo } = storeToRefs(userStore)
const changePasswordModalRef = ref<InstanceType<typeof ChangePasswordModal> | null>(null)

function maskPhone(phone?: string) {
  if (!phone)
    return ''
  if (phone.length === 11)
    return `${phone.slice(0, 3)}****${phone.slice(7)}`
  return phone
}

const data = computed<DataItem[]>(() => {
  const phone = userInfo.value?.phoneNumber
  const email = userInfo.value?.email
  return [
    {
      key: 'password',
      title: '账户密码',
      desc: '建议定期修改密码，确保账号安全',
      actionText: '修改',
      enabled: true,
    },
    {
      key: 'phone',
      title: '手机绑定',
      desc: phone ? `已绑定手机：${maskPhone(phone)}` : '未绑定',
      actionText: '暂未开通',
      enabled: false,
    },
    {
      key: 'email',
      title: '备用邮箱',
      desc: email ? `已绑定邮箱：${email}` : '未绑定',
      actionText: '暂未开通',
      enabled: false,
    },
    {
      key: 'question',
      title: '密保问题',
      desc: '暂未开通密保问题设置',
      actionText: '暂未开通',
      enabled: false,
    },
    {
      key: 'mfa',
      title: 'MFA 设备',
      desc: '暂未开通多因素认证',
      actionText: '暂未开通',
      enabled: false,
    },
  ]
})

function handleAction(item: DataItem) {
  if (item.key === 'password' && item.enabled)
    changePasswordModalRef.value?.open()
}
</script>

<template>
  <!-- 标题：安全设置 -->
  <a-card title="安全设置" :bordered="false">
    <a-list item-layout="horizontal" :data-source="data">
      <template #renderItem="{ item }">
        <a-list-item>
          <a-list-item-meta :description="item.desc">
            <template #title>
              <span class="font-medium">{{ item.title }}</span>
            </template>
          </a-list-item-meta>
          <template #actions>
            <a-button
              v-if="item.enabled"
              type="link"
              @click="handleAction(item)"
            >
              {{ item.actionText }}
            </a-button>
            <a-button
              v-else
              type="link"
              disabled
            >
              {{ item.actionText }}
            </a-button>
          </template>
        </a-list-item>
      </template>
    </a-list>

    <ChangePasswordModal ref="changePasswordModalRef" />
  </a-card>
</template>

<style scoped lang="less">
:deep(.ant-card-body) {
  padding-left: 0 !important;
}
</style>
