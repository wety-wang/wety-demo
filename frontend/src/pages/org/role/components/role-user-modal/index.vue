<script setup lang="ts">
import type { CodeNameDTO } from '~@/api/constant'
import type { RoleUserInfoVO } from '~@/api/org/role'
import { message, Modal } from 'ant-design-vue'
import { addRoleUser, deleteRoleUser, listAllUser, listRoleUserPageable } from '~@/api/org/role'

const { hasAccess } = useAccess()
const userStore = useUserStore()
const currentUserCode = computed(() => String(userStore.userInfo?.id ?? ''))

const visible = ref(false)
const roleCode = ref<string>('')
const loading = ref(false)

const query = reactive({ userName: '' })
const pageNumber = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dataSource = ref<RoleUserInfoVO[]>([])

async function open(code: string) {
  roleCode.value = code
  query.userName = ''
  pageNumber.value = 1
  dataSource.value = []
  total.value = 0
  visible.value = true
  await fetchList()
}

async function fetchList() {
  loading.value = true
  try {
    const page = await listRoleUserPageable({
      roleCode: roleCode.value,
      userName: query.userName || undefined,
      pageNumber: pageNumber.value,
      pageSize: pageSize.value,
    })
    dataSource.value = page?.content || []
    total.value = page?.totalElements || 0
  }
  finally {
    loading.value = false
  }
}

async function handleDelete(record: RoleUserInfoVO) {
  Modal.confirm({
    title: '确认移除',
    content: `确定将用户【${record.accountName || record.loginName || record.accountCode}】从角色移除？`,
    async onOk() {
      await deleteRoleUser({ roleCode: record.roleCode, accountCode: record.accountCode })
      if (record.accountCode === currentUserCode.value) {
        await userStore.refreshAuthPermissions().catch(() => {})
      }
      message.success('移除成功')
      await fetchList()
    },
  })
}

function close() {
  visible.value = false
}

// 添加用户选择弹窗
const addVisible = ref(false)
const addLoading = ref(false)
const addTableKey = ref(0)
const addQuery = reactive({ name: '' })
const addPageNumber = ref(1)
const addPageSize = ref(10)
const addDataSourceRaw = ref<CodeNameDTO[]>([])
const selectedRowKeys = ref<(string | number)[]>([])

const addTotalComputed = computed(() => {
  const q = addQuery.name?.trim()
  const list = addDataSourceRaw.value || []
  const filtered = q ? list.filter(item => (item.name || '').includes(q)) : list
  return filtered.length
})

const addTableData = computed(() => {
  const q = addQuery.name?.trim()
  const list = addDataSourceRaw.value || []
  const filtered = q ? list.filter(item => (item.name || '').includes(q)) : list
  const start = (addPageNumber.value - 1) * addPageSize.value
  const end = start + addPageSize.value
  return filtered.slice(start, end)
})

async function openAdd() {
  addQuery.name = ''
  addPageNumber.value = 1
  selectedRowKeys.value = []
  addDataSourceRaw.value = []
  addTableKey.value += 1
  addVisible.value = true
  await fetchAddList()
}

async function fetchAddList() {
  addLoading.value = true
  try {
    const res = await listAllUser(roleCode.value)
    addDataSourceRaw.value = res || []
  }
  finally {
    addLoading.value = false
  }
}

async function handleAddOk() {
  if (!selectedRowKeys.value.length) {
    message.warning('请先选择需要添加的用户')
    return
  }
  addLoading.value = true
  try {
    const accountCodes = selectedRowKeys.value.map(k => String(k))
    await addRoleUser({ roleCode: roleCode.value, accountCodes })
    if (accountCodes.includes(currentUserCode.value)) {
      await userStore.refreshAuthPermissions().catch(() => {})
    }
    message.success('添加成功')
    addVisible.value = false
    selectedRowKeys.value = []
    await fetchList()
  }
  finally {
    addLoading.value = false
  }
}

function handleAddCancel() {
  addVisible.value = false
  selectedRowKeys.value = []
}

function onAddSelectionChange(keys: (string | number)[], _rows: any[]) {
  selectedRowKeys.value = keys
}

defineExpose({ open })
</script>

<template>
  <CrudModal v-model:open="visible" title="角色成员" :width="900" :confirm-loading="loading" hide-footer @cancel="close">
    <div style="margin-bottom: 12px; display: flex; gap: 8px; align-items: center;">
      <a-input v-model:value="query.userName" allow-clear placeholder="按用户名称筛选" style="width: 240px;" />
      <a-button type="primary" @click="fetchList">
        查询
      </a-button>
      <a-button @click="() => { query.userName = ''; fetchList() }">
        重置
      </a-button>
      <a-button v-if="hasAccess('101-04-08')" type="primary" ghost style="margin-left: auto" @click="openAdd">
        添加用户
      </a-button>
    </div>

    <a-table
      :data-source="dataSource"
      :loading="loading"
      :pagination="{ current: pageNumber, pageSize, total, onChange: (p: number, s: number) => { pageNumber = p; pageSize = s; fetchList() } }"
      row-key="accountCode"
      bordered
      size="middle"
    >
      <a-table-column key="accountName" title="用户姓名" data-index="accountName">
        <template #default="{ text }">
          {{ text || '-' }}
        </template>
      </a-table-column>
      <a-table-column key="loginName" title="登录名" data-index="loginName">
        <template #default="{ text }">
          {{ text || '-' }}
        </template>
      </a-table-column>
      <a-table-column key="action" title="操作" :width="120">
        <template #default="{ record }">
          <a-button
            v-if="hasAccess('101-04-09')"
            type="link"
            danger
            @click="handleDelete(record)"
          >
            移除
          </a-button>
        </template>
      </a-table-column>
    </a-table>

    <CrudModal v-model:open="addVisible" title="选择用户" :width="900" :confirm-loading="addLoading" @ok="handleAddOk" @cancel="handleAddCancel">
      <div style="margin-bottom: 12px; display: flex; gap: 8px; align-items: center;">
        <a-input v-model:value="addQuery.name" allow-clear placeholder="按用户姓名筛选" style="width: 240px;" />
        <a-button type="primary" @click="() => { addPageNumber = 1 }">
          查询
        </a-button>
        <a-button @click="() => { addQuery.name = ''; addPageNumber = 1 }">
          重置
        </a-button>
      </div>
      <a-table
        :key="addTableKey"
        :data-source="addTableData"
        :loading="addLoading"
        :pagination="{ current: addPageNumber, pageSize: addPageSize, total: addTotalComputed, onChange: (p: number, s: number) => { addPageNumber = p; addPageSize = s } }"
        row-key="code"
        bordered
        size="middle"
        :row-selection="{ selectedRowKeys, onChange: onAddSelectionChange }"
      >
        <a-table-column key="name" title="用户姓名" data-index="name" />
      </a-table>
    </CrudModal>
  </CrudModal>
</template>
