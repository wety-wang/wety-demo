<script setup lang="ts">
import {
  ApartmentOutlined,
  IdcardOutlined,
  MailOutlined,
  PhoneOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
} from '@ant-design/icons-vue'
import ChangePasswordModal from '~@/components/change-password-modal/index.vue'

const router = useRouter()
const userStore = useUserStore()
const { userInfo, isSuperAdmin } = storeToRefs(userStore)
const changePasswordModalRef = ref<InstanceType<typeof ChangePasswordModal> | null>(null)

const displayName = computed(() => userInfo.value?.nickname || userInfo.value?.username || '未登录用户')
const loginName = computed(() => userInfo.value?.username || '-')
const accountId = computed(() => (userInfo.value?.id ? String(userInfo.value.id) : '-'))
const identityLabel = computed(() => (isSuperAdmin.value ? '超级管理员' : '普通账号'))
const deptName = computed(() => userInfo.value?.primaryDeptName || '未分配部门')
const email = computed(() => userInfo.value?.email || '未绑定')
const phoneNumber = computed(() => userInfo.value?.phoneNumber || '未绑定')
const roleList = computed(() => {
  const raw = userInfo.value?.roleNames
  if (!raw)
    return []
  return raw.split(/[,，]/).map(s => s.trim()).filter(Boolean)
})
</script>

<template>
  <page-container>
    <a-row :gutter="24">
      <a-col :xs="24" :lg="8" style="margin-bottom: 16px;">
        <a-card :bordered="false">
          <div class="flex flex-col items-center pt-2">
            <a-avatar :size="86" :src="userInfo?.avatar || undefined">
              <template #icon>
                <UserOutlined />
              </template>
            </a-avatar>
            <div class="mt-4 flex items-center gap-2">
              <span class="font-bold text-18px">{{ displayName }}</span>
              <a-tag :color="isSuperAdmin ? 'gold' : 'blue'">
                {{ identityLabel }}
              </a-tag>
            </div>
            <span class="mt-1 text-[var(--text-color-1)]">登录名：{{ loginName }}</span>
          </div>

          <a-divider />

          <div class="space-y-3 px-2">
            <div class="flex items-start gap-2">
              <SafetyCertificateOutlined class="mt-1 shrink-0 text-[var(--text-color-1)]" />
              <span class="shrink-0 whitespace-nowrap text-[var(--text-color-1)]">账号身份：</span>
              <span class="min-w-0 flex-1 break-all">{{ identityLabel }}</span>
            </div>
            <div class="flex items-start gap-2">
              <ApartmentOutlined class="mt-1 shrink-0 text-[var(--text-color-1)]" />
              <span class="shrink-0 whitespace-nowrap text-[var(--text-color-1)]">主属部门：</span>
              <span class="min-w-0 flex-1 break-all">{{ deptName }}</span>
            </div>
            <div class="flex items-start gap-2">
              <MailOutlined class="mt-1 shrink-0 text-[var(--text-color-1)]" />
              <span class="shrink-0 whitespace-nowrap text-[var(--text-color-1)]">联系邮箱：</span>
              <span class="min-w-0 flex-1 break-all">{{ email }}</span>
            </div>
            <div class="flex items-start gap-2">
              <PhoneOutlined class="mt-1 shrink-0 text-[var(--text-color-1)]" />
              <span class="shrink-0 whitespace-nowrap text-[var(--text-color-1)]">联系电话：</span>
              <span class="min-w-0 flex-1 break-all">{{ phoneNumber }}</span>
            </div>
            <div class="flex items-start gap-2">
              <IdcardOutlined class="mt-1 shrink-0 text-[var(--text-color-1)]" />
              <span class="shrink-0 whitespace-nowrap text-[var(--text-color-1)]">账号编码：</span>
              <span class="min-w-0 flex-1 break-all">{{ accountId }}</span>
            </div>
          </div>

          <a-divider />

          <div class="px-2">
            <div class="mb-2 font-medium">
              所属角色
            </div>
            <div v-if="roleList.length" class="flex flex-wrap gap-2">
              <a-tag v-for="role in roleList" :key="role" color="blue">
                {{ role }}
              </a-tag>
            </div>
            <span v-else class="text-[var(--text-color-1)]">{{ isSuperAdmin ? '超级管理员（拥有全量权限）' : '暂未分配角色' }}</span>
          </div>
        </a-card>
      </a-col>

      <a-col :xs="24" :lg="16">
        <a-card title="账户信息" :bordered="false">
          <template #extra>
            <a-space>
              <a-button @click="router.push('/account/settings')">
                个人设置
              </a-button>
              <a-button type="primary" @click="changePasswordModalRef?.open()">
                修改密码
              </a-button>
            </a-space>
          </template>

          <a-descriptions :column="2" bordered>
            <a-descriptions-item label="姓名">
              {{ displayName }}
            </a-descriptions-item>
            <a-descriptions-item label="登录名">
              {{ loginName }}
            </a-descriptions-item>
            <a-descriptions-item label="账号身份">
              <a-tag :color="isSuperAdmin ? 'gold' : 'blue'">
                {{ identityLabel }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="主部门">
              {{ deptName }}
            </a-descriptions-item>
            <a-descriptions-item label="邮箱">
              {{ email }}
            </a-descriptions-item>
            <a-descriptions-item label="手机号">
              {{ phoneNumber }}
            </a-descriptions-item>
            <a-descriptions-item label="账号编码" :span="2">
              {{ accountId }}
            </a-descriptions-item>
            <a-descriptions-item label="所属角色" :span="2">
              <template v-if="roleList.length">
                <a-tag v-for="role in roleList" :key="role" color="blue">
                  {{ role }}
                </a-tag>
              </template>
              <span v-else>{{ isSuperAdmin ? '超级管理员（全量权限）' : '暂未分配角色' }}</span>
            </a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>
    </a-row>

    <ChangePasswordModal ref="changePasswordModalRef" />
  </page-container>
</template>
