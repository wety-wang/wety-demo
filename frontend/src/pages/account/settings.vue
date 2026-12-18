<script setup lang="ts">
import SplitLayout from '~@/components/split-layout/index.vue'
import accountSetting from './components/account-setting.vue'
import basicSetting from './components/basic-setting.vue'
import messageSetting from './components/message-setting.vue'
import securitySetting from './components/security-setting.vue'

const selectedKeys = ref(['1'])
const { isMobile } = useQueryBreakpoints()

const items = computed(() => {
  return [
    {
      key: '1',
      label: '基本设置',
      title: '基本设置',
    },
    {
      key: '2',
      label: '安全设置',
      title: '安全设置',
    },
    {
      key: '3',
      label: '账号绑定',
      title: '账号绑定',
    },
    {
      key: '4',
      label: '消息通知',
      title: '消息通知',
    },
  ]
})
</script>

<template>
  <a-card>
    <SplitLayout :left-width="220" :collapsible="!isMobile">
      <template #left>
        <a-menu
          v-model:selected-keys="selectedKeys"
          class="w-full !border-e-0"
          :mode="isMobile ? 'horizontal' : 'inline'"
          :items="items"
        />
      </template>

      <div class="px-12px">
        <basicSetting v-if="selectedKeys[0] === '1'" />
        <securitySetting v-if="selectedKeys[0] === '2'" />
        <accountSetting v-if="selectedKeys[0] === '3'" />
        <messageSetting v-if="selectedKeys[0] === '4'" />
      </div>
    </SplitLayout>
  </a-card>
</template>

<style scoped lang="less">

</style>
