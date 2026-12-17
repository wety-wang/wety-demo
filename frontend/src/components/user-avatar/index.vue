<script setup lang="ts">
import { LockOutlined, LogoutOutlined, ProfileOutlined, UserOutlined } from '@ant-design/icons-vue'
import ChangePasswordModal from '~@/components/change-password-modal/index.vue'

const message = useMessage()
const userStore = useUserStore()
const multiTabStore = useMultiTab()
const layoutMenuStore = useLayoutMenu()
const router = useRouter()
const { avatar, nickname } = storeToRefs(userStore)
const changePasswordModalRef = ref<InstanceType<typeof ChangePasswordModal> | null>(null)

async function handleClick({ key }: any) {
  if (key === 'changePassword') {
    changePasswordModalRef.value?.open()
    return
  }
  if (key === 'logout') {
    const hide = message.loading('退出登录...', 0)
    try {
      await userStore.logout()
    }
    finally {
      hide()
      message.success('退出登录成功', 3)
      router.push({
        path: '/login',
      }).then(() => {
        multiTabStore.clear()
        layoutMenuStore.clear()
      })
    }
  }
}
</script>

<template>
  <a-dropdown>
    <span hover="bg-[var(--hover-color)]" flex items-center h-48px px-12px cursor-pointer class="transition-all-300">
      <!-- 当用户无头像（空/undefined）时，使用 Ant Design 的 UserOutlined 图标作为默认头像 -->
      <a-avatar :src="avatar || undefined" mr-8px size="small">
        <template #icon>
          <UserOutlined />
        </template>
      </a-avatar>
      <span class="anticon">{{ nickname }}</span>
    </span>
    <template #overlay>
      <a-menu @click="handleClick">
        <a-menu-item key="0">
          <template #icon>
            <UserOutlined />
          </template>
          <RouterLink to="/account/center">
            个人中心
          </RouterLink>
        </a-menu-item>
        <a-menu-item key="1">
          <template #icon>
            <ProfileOutlined />
          </template>
          <RouterLink to="/account/settings">
            个人设置
          </RouterLink>
        </a-menu-item>
        <a-menu-item key="changePassword">
          <template #icon>
            <LockOutlined />
          </template>
          修改密码
        </a-menu-item>
        <a-menu-divider />
        <a-menu-item key="logout">
          <template #icon>
            <LogoutOutlined />
          </template>
          退出登录
        </a-menu-item>
      </a-menu>
    </template>
  </a-dropdown>
  <ChangePasswordModal ref="changePasswordModalRef" />
</template>
