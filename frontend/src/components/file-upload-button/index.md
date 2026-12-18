# FileUploadButton 通用文件上传按钮

封装权限校验、文件大小与后缀前端校验、受控上传请求及加载态的单文件上传按钮组件。

## 组件定位
- 消除业务页面手写 `a-upload` `customRequest` 与 `uploading` 状态的样板代码
- 支持配置 `maxSizeMb` 和 `accept`（按扩展名校验），提前拦截不合法文件

## 快速开始
```vue
<script setup lang="ts">
import { uploadResourceFile } from '~@/api/system/file'
import FileUploadButton from '~@/components/file-upload-button/index.vue'

function handleSuccess() {
  // 上传完成后刷新列表
}
</script>

<template>
  <FileUploadButton
    access="103-04-01"
    accept=".png,.jpg,.pdf"
    :max-size-mb="10"
    :upload-api="uploadResourceFile"
    @success="handleSuccess"
  />
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `uploadApi` | 上传请求函数，接收 `File` 对象 | `(file: File) => Promise<any>` | 必填 |
| `text` | 按钮文案 | `string` | `'上传文件'` |
| `type` | 按钮样式类型 | `'primary' \| 'default' \| 'dashed' \| 'link' \| 'text'` | `'primary'` |
| `access` | 权限编码 | `string` | `undefined` |
| `accept` | 允许上传的文件后缀（逗号分隔） | `string` | `undefined` |
| `maxSizeMb` | 允许的最大文件体积（MB） | `number` | `undefined` |
| `showSuccessMessage` | 是否自动弹出上传成功提示 | `boolean` | `true` |

## 事件
| 事件名 | 说明 | 回调参数 |
| :--- | :--- | :--- |
| `success` | 上传成功时触发 | `(file: File, res: any)` |
| `error` | 上传失败时触发 | `(err: any)` |
