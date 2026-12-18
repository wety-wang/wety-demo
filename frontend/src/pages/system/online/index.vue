<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { OnlineSessionVO } from '~@/api/system/online'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { forceLogoutSession, listOnlineSessionPageable } from '~@/api/system/online'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'

const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)

const columns: TableColumnType<OnlineSessionVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '登录名',
    dataIndex: 'loginName',
    key: 'loginName',
    width: 140,
    sorter: true,
  },
  {
    title: '姓名',
    dataIndex: 'userName',
    key: 'userName',
    width: 120,
    customRender: ({ text }) => text || '-',
  },
  {
    title: '会话摘要',
    dataIndex: 'maskedToken',
    key: 'maskedToken',
    width: 150,
  },
  {
    title: '登录IP',
    dataIndex: 'loginIp',
    key: 'loginIp',
    width: 140,
    customRender: ({ text }) => text || '-',
  },
  {
    title: '浏览器',
    dataIndex: 'browser',
    key: 'browser',
    width: 130,
    customRender: ({ text }) => text || '-',
  },
  {
    title: '操作系统',
    dataIndex: 'os',
    key: 'os',
    width: 130,
    customRender: ({ text }) => text || '-',
  },
  {
    title: '登录时间',
    dataIndex: 'loginTime',
    key: 'loginTime',
    width: 165,
    sorter: true,
  },
  {
    title: '最后活跃',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165,
    sorter: true,
  },
  {
    title: '操作',
    key: 'action',
    width: 100,
    fixed: 'right',
    align: 'center',
  },
]

const formSchema: FormItemSchema[] = [
  { name: 'loginName', label: '登录名', type: 'input', placeholder: '请输入登录名' },
  { name: 'userName', label: '姓名', type: 'input', placeholder: '请输入姓名' },
  { name: 'loginIp', label: '登录IP', type: 'input', placeholder: '请输入IP' },
]

function buildRowActions(record: OnlineSessionVO | Record<string, any>): TableActionItem[] {
  const session = record as OnlineSessionVO
  return [
    {
      label: '强退',
      access: '103-03-02',
      danger: true,
      disabled: !!session.current,
      confirm: {
        title: '确认强制下线？',
        content: `确定将用户【${session.userName || session.loginName || session.accountCode}】的会话强制下线？`,
      },
      onClick: async () => {
        await forceLogoutSession({ code: session.code })
        message.success('已强制下线')
        superRef.value?.initQuery()
      },
    },
  ]
}
</script>

<template>
  <page-container full-height>
    <SuperTableCard
      ref="superRef"
      title="在线用户"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listOnlineSessionPageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'loginName'">
          <a-space :size="4">
            <span>{{ record.loginName || '-' }}</span>
            <a-tag v-if="record.current" color="processing">
              当前
            </a-tag>
          </a-space>
        </template>
        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" />
        </template>
      </template>
    </SuperTableCard>
  </page-container>
</template>
