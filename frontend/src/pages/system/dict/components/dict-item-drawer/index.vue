<script lang="ts" setup>
import type { TableColumnType } from 'ant-design-vue'
import type { SysDictItemVO, SysDictTypeVO } from '~@/api/system/dict'
import { message, Modal } from 'ant-design-vue'
import { deleteDictItem, listDictItemPageable } from '~@/api/system/dict'
import DictTag from '~@/components/dict-tag/index.vue'
import { clearDictCache, useDict } from '~@/composables/dict'
import DictItemEditModal from '../dict-item-edit-modal/index.vue'

const visible = ref(false)
const loading = ref(false)
const currentDictType = ref<SysDictTypeVO | null>(null)

const query = reactive<{
  itemLabel?: string
  itemValue?: string
  status?: number
}>({
  itemLabel: undefined,
  itemValue: undefined,
  status: undefined,
})

const pageNumber = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dataSource = ref<SysDictItemVO[]>([])
const itemEditModalRef = ref<InstanceType<typeof DictItemEditModal> | null>(null)

const statusFallbackMap = {
  1: { label: '启用', color: 'success' },
  0: { label: '停用', color: 'error' },
}
const { options: statusOptions } = useDict('sys_common_status', [
  { label: '启用', value: 1, tagType: 'success' },
  { label: '停用', value: 0, tagType: 'error' },
])

const columns: TableColumnType<SysDictItemVO>[] = [
  {
    title: '序号',
    dataIndex: 'index',
    width: 65,
    align: 'center',
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
  },
  {
    title: '字典标签',
    dataIndex: 'itemLabel',
    key: 'itemLabel',
    width: 140,
  },
  {
    title: '字典值',
    dataIndex: 'itemValue',
    key: 'itemValue',
    width: 120,
  },
  {
    title: '排序',
    dataIndex: 'sortOrder',
    key: 'sortOrder',
    width: 75,
    align: 'center',
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 85,
    align: 'center',
  },
  {
    title: '备注',
    dataIndex: 'remark',
    key: 'remark',
    width: 160,
    ellipsis: { showTitle: true },
    customRender: ({ text }) => text || '-',
  },
  {
    title: '操作',
    key: 'action',
    width: 125,
    fixed: 'right',
  },
]

function resolveTagColor(tagType?: string) {
  if (!tagType || tagType === 'default')
    return 'default'
  if (tagType === 'info')
    return 'processing'
  return tagType
}

async function fetchList() {
  if (!currentDictType.value?.dictType)
    return
  loading.value = true
  try {
    const page = await listDictItemPageable({
      dictType: currentDictType.value.dictType,
      itemLabel: query.itemLabel?.trim() || undefined,
      itemValue: query.itemValue?.trim() || undefined,
      status: query.status,
      pageNumber: pageNumber.value,
      pageSize: pageSize.value,
    })
    dataSource.value = page?.content || []
    total.value = page?.pageable?.totalRow ?? page?.totalElements ?? 0
  }
  finally {
    loading.value = false
  }
}

function open(dictTypeRecord: SysDictTypeVO) {
  currentDictType.value = dictTypeRecord
  query.itemLabel = undefined
  query.itemValue = undefined
  query.status = undefined
  pageNumber.value = 1
  visible.value = true
  fetchList()
}

function handleSearch() {
  pageNumber.value = 1
  fetchList()
}

function handleReset() {
  query.itemLabel = undefined
  query.itemValue = undefined
  query.status = undefined
  pageNumber.value = 1
  fetchList()
}

function openItemEdit(record?: SysDictItemVO | Record<string, any>) {
  if (!currentDictType.value?.dictType)
    return
  itemEditModalRef.value?.open({
    dictType: currentDictType.value.dictType,
    record: record as SysDictItemVO | undefined,
  })
}

function handleDeleteItem(record: SysDictItemVO | Record<string, any>) {
  const item = record as SysDictItemVO
  Modal.confirm({
    title: '确认删除该字典项？',
    content: `确定删除字典项【${item.itemLabel}】？`,
    async onOk() {
      await deleteDictItem({ code: item.code })
      clearDictCache(currentDictType.value?.dictType)
      message.success('删除成功')
      await fetchList()
    },
  })
}

function handlePageChange(p: number, s: number) {
  pageNumber.value = p
  pageSize.value = s
  fetchList()
}

defineExpose({ open })
</script>

<template>
  <a-drawer
    v-model:open="visible"
    width="860px"
    :header-style="{ padding: '14px 20px' }"
    destroy-on-close
  >
    <template #title>
      <div class="truncate pr-2" :title="`字典项管理 - ${currentDictType?.dictName || ''}（${currentDictType?.dictType || ''}）`">
        字典项管理 - {{ currentDictType?.dictName || '' }}（{{ currentDictType?.dictType || '' }}）
      </div>
    </template>

    <template #extra>
      <a-button v-access="'103-01-06'" type="primary" class="flex-shrink-0" @click="openItemEdit()">
        新增字典项
      </a-button>
    </template>

    <div style="margin-bottom: 16px; display: flex; flex-wrap: wrap; gap: 8px; align-items: center;">
      <a-input
        v-model:value="query.itemLabel"
        placeholder="字典标签"
        allow-clear
        style="width: 160px;"
        @press-enter="handleSearch"
      />
      <a-input
        v-model:value="query.itemValue"
        placeholder="字典值"
        allow-clear
        style="width: 160px;"
        @press-enter="handleSearch"
      />
      <a-select
        v-model:value="query.status"
        placeholder="状态"
        allow-clear
        :options="statusOptions"
        style="width: 110px;"
      />
      <a-button type="primary" :loading="loading" @click="handleSearch">
        查询
      </a-button>
      <a-button @click="handleReset">
        重置
      </a-button>
    </div>

    <a-table
      :columns="columns"
      :data-source="dataSource"
      :loading="loading"
      :pagination="{
        current: pageNumber,
        pageSize,
        total,
        showSizeChanger: true,
        showTotal: (t: number) => `共有 ${t} 条数据`,
        onChange: handlePageChange,
      }"
      row-key="code"
      bordered
      size="middle"
      :scroll="{ x: 'max-content' }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'itemLabel'">
          <a-tag :color="resolveTagColor(record.tagType)">
            {{ record.itemLabel }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'itemValue'">
          <span class="inline-flex items-center gap-1 whitespace-nowrap">{{ record.itemValue }}</span>
        </template>

        <template v-else-if="column.key === 'status'">
          <DictTag dict-type="sys_common_status" :value="record.status" :fallback-map="statusFallbackMap" />
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space :size="4">
            <a-button v-access="'103-01-07'" type="link" size="small" @click="openItemEdit(record)">
              修改
            </a-button>
            <a-button v-access="'103-01-08'" type="link" size="small" danger @click="handleDeleteItem(record)">
              删除
            </a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <DictItemEditModal ref="itemEditModalRef" @ok="fetchList" />
  </a-drawer>
</template>
