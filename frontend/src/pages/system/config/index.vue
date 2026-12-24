<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysConfigVO } from '~@/api/system/config'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { TableActionItem } from '~@/components/table-actions/index.vue'
import { message } from 'ant-design-vue'
import { deleteSysConfig, listSysConfigPageable } from '~@/api/system/config'
import CopyableText from '~@/components/copyable-text/index.vue'
import SuperTableCard from '~@/components/super-table-card/index.vue'
import TableActions from '~@/components/table-actions/index.vue'
import ConfigEditModal from './components/config-edit-modal/index.vue'

// 参数类型选项
const configTypeOptions = [
  { label: 'STRING', value: 'STRING' },
  { label: 'NUMBER', value: 'NUMBER' },
  { label: 'BOOLEAN', value: 'BOOLEAN' },
  { label: 'JSON', value: 'JSON' },
]

// 内置标识选项
const builtInOptions = [
  { label: '内置', value: 1 },
  { label: '自定义', value: 0 },
]

// 表格列定义
const columns: TableColumnType<SysConfigVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
    fixed: 'left',
  },
  {
    title: '参数名称',
    dataIndex: 'configName',
    key: 'configName',
    width: 170,
    sorter: true,
  },
  {
    title: '参数键名',
    dataIndex: 'configKey',
    key: 'configKey',
    width: 210,
    sorter: true,
  },
  {
    title: '参数键值',
    dataIndex: 'configValue',
    key: 'configValue',
    width: 180,
    ellipsis: { showTitle: true },
  },
  {
    title: '参数类型',
    dataIndex: 'configType',
    key: 'configType',
    width: 100,
    align: 'center',
  },
  {
    title: '系统内置',
    dataIndex: 'builtIn',
    key: 'builtIn',
    width: 95,
    align: 'center',
  },
  {
    title: '备注',
    dataIndex: 'remark',
    key: 'remark',
    width: 180,
    ellipsis: { showTitle: true },
    customRender: ({ text }) => text || '-',
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165,
    sorter: true,
  },
  {
    title: '操作',
    key: 'action',
    width: 130,
    fixed: 'right',
  },
]

// 查询表单 Schema
const formSchema: FormItemSchema[] = [
  { name: 'configName', label: '参数名称', type: 'input', placeholder: '请输入参数名称' },
  { name: 'configKey', label: '参数键名', type: 'input', placeholder: '请输入参数键名' },
  { name: 'configType', label: '参数类型', type: 'select', placeholder: '请选择类型', options: configTypeOptions },
  { name: 'builtIn', label: '是否内置', type: 'select', placeholder: '请选择', options: builtInOptions },
]

const appStore = useAppStore()
const superRef = ref<InstanceType<typeof SuperTableCard> | null>(null)
const editModalRef = ref<InstanceType<typeof ConfigEditModal> | null>(null)

function openEdit(record?: SysConfigVO | Record<string, any>) {
  editModalRef.value?.open(record as SysConfigVO | undefined)
}

function buildRowActions(record: SysConfigVO | Record<string, any>): TableActionItem[] {
  const cfg = record as SysConfigVO
  return [
    {
      label: '修改',
      access: '103-02-03',
      onClick: () => openEdit(cfg),
    },
    {
      label: '删除',
      access: '103-02-04',
      danger: true,
      disabled: cfg.builtIn === 1,
      confirm: {
        title: '确认删除该系统参数？',
        content: `确定删除参数【${cfg.configName}（${cfg.configKey}）】？`,
      },
      onClick: async () => {
        await deleteSysConfig({ code: cfg.code })
        message.success('删除成功')
        await appStore.loadPublicConfig(true)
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
      title="系统参数"
      :columns="columns"
      :form-schema="formSchema"
      :query-api="async (params) => await listSysConfigPageable(params)"
      :table-props="{
        rowKey: 'code',
        scroll: { x: 'max-content' },
        bordered: true,
      }"
    >
      <template #table-extra>
        <a-button v-access="'103-02-02'" type="primary" @click="openEdit()">
          新增参数
        </a-button>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'configName'">
          <a-space :size="4">
            <span>{{ record.configName }}</span>
            <a-tag v-if="record.builtIn === 1" color="gold">
              内置
            </a-tag>
          </a-space>
        </template>

        <template v-else-if="column.key === 'configKey'">
          <CopyableText :text="record.configKey" />
        </template>

        <template v-else-if="column.key === 'configValue'">
          <a-tag
            v-if="record.configType === 'BOOLEAN'"
            :color="String(record.configValue).trim().toLowerCase() === 'true' ? 'green' : 'default'"
          >
            {{ String(record.configValue).trim().toLowerCase() === 'true' ? '是 (true)' : '否 (false)' }}
          </a-tag>
          <span v-else>{{ record.configValue }}</span>
        </template>

        <template v-else-if="column.key === 'configType'">
          <a-tag color="blue">
            {{ record.configType || 'STRING' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'builtIn'">
          <a-tag :color="record.builtIn === 1 ? 'gold' : 'default'">
            {{ record.builtIn === 1 ? '内置' : '自定义' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'action'">
          <TableActions :items="buildRowActions(record)" />
        </template>
      </template>
    </SuperTableCard>

    <ConfigEditModal ref="editModalRef" @ok="superRef?.initQuery()" />
  </page-container>
</template>
