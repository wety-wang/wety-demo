# ExcelImportModal 通用 Excel 批量导入弹窗

标准化封装模板下载、单文件受控选择、导入接口提交以及 `ExcelImportResultVO` 成功/失败明细展示流程。

## 组件定位
- 对接后端标准 `ExcelImportResultVO` 返回格式（`totalCount` / `successCount` / `failCount` / `errors`）
- 内置 `downloadingTemplate` 与 `uploading` 防连点加载态
- 打开时自动清空上一次文件和校验失败表格

## 快速开始
```vue
<script setup lang="ts">
import { downloadUserImportTemplate, importUsersData } from '~@/api/org/user'
import ExcelImportModal from '~@/components/excel-import-modal/index.vue'

const importModalRef = ref<InstanceType<typeof ExcelImportModal> | null>(null)

function openImport() {
  importModalRef.value?.open()
}

function handleImportSuccess() {
  // 刷新列表数据
}
</script>

<template>
  <a-button @click="openImport">
    批量导入
  </a-button>

  <ExcelImportModal
    ref="importModalRef"
    title="批量导入用户"
    success-entity-label="用户记录"
    :template-api="downloadUserImportTemplate"
    :import-api="importUsersData"
    @ok="handleImportSuccess"
  />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `title` | 弹窗标题 | `string` | `'批量导入数据'` |
| `tipText` | 模板提示说明 | `string` | `'请按模板格式填写（单次最多 5000 行）'` |
| `templateApi` | 下载导入模板的函数 | `() => Promise<any>` | `undefined` |
| `importApi` | 执行导入上传的函数 | `(file: File) => Promise<ExcelImportResultVO>` | 必填 |
| `accept` | 允许的文件扩展名 | `string` | `'.xlsx,.xls'` |
| `successEntityLabel` | 成功提示中的业务对象名称 | `string` | `'记录'` |

## 暴露方法与事件
- 暴露方法：`open()` — 打开弹窗并重置内部文件与结果状态
- 事件：`ok(result: ExcelImportResultVO)` — 当成功导入条数大于 0 时触发
