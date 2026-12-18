<script lang="ts" setup>
import { downloadUserImportTemplate, importUsersData } from '~@/api/org/user'
import ExcelImportModal from '~@/components/excel-import-modal/index.vue'

const emit = defineEmits<(e: 'ok') => void>()

const modalRef = ref<InstanceType<typeof ExcelImportModal> | null>(null)

function open() {
  modalRef.value?.open()
}

defineExpose({ open })
</script>

<template>
  <ExcelImportModal
    ref="modalRef"
    title="批量导入用户"
    tip-text="请按模板格式填写（单次最多 5000 行）"
    success-entity-label="用户记录"
    :template-api="downloadUserImportTemplate"
    :import-api="importUsersData"
    @ok="emit('ok')"
  />
</template>
