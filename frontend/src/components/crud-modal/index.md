# CrudModal 标准弹窗壳

统一后台表单、配置与详情弹窗的宽度响应、防误触关闭、内容滚动与提交加载态。

## 组件定位
- 自动将传入宽度包装为 `min(width, 92vw)`，兼容窄屏与移动端
- 限制弹窗主体最大高度（默认 `70vh`），长表单内部滚动不撑破视口
- 默认关闭遮罩点击关闭（`maskClosable: false`）并启用 `destroy-on-close`

## 快速开始
```vue
<script setup lang="ts">
import CrudModal from '~@/components/crud-modal/index.vue'

const visible = ref(false)
const saving = ref(false)

async function handleOk() {
  saving.value = true
  try {
    // 校验并提交表单
    visible.value = false
  }
  finally {
    saving.value = false
  }
}
</script>

<template>
  <CrudModal
    v-model:open="visible"
    title="新增配置"
    :width="560"
    :confirm-loading="saving"
    @ok="handleOk"
  >
    <a-form layout="vertical">
      <a-form-item label="名称">
        <a-input />
      </a-form-item>
    </a-form>
  </CrudModal>
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `open` | 是否显示（支持 `v-model:open`） | `boolean` | 必填 |
| `title` | 弹窗标题 | `string` | 必填 |
| `width` | 桌面宽度（自动限制不超过 `92vw`） | `number \| string` | `560` |
| `confirmLoading` | 确认按钮加载状态 | `boolean` | `false` |
| `okText` | 确认按钮文案 | `string` | `'确定'` |
| `cancelText` | 取消按钮文案 | `string` | `'取消'` |
| `hideFooter` | 是否隐藏底部按钮栏 | `boolean` | `false` |
| `maskClosable` | 点击遮罩是否允许关闭 | `boolean` | `false` |
| `maxBodyHeight` | 主体最大高度（超出内部滚动） | `string` | `'70vh'` |

## 事件与插槽
- 事件：`update:open`、`ok`、`cancel`
- 插槽：`default`（主体内容）、`footer`（自定义底部栏，`hideFooter` 为 `false` 时生效）
