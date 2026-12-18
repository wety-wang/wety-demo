<script setup lang="ts">
/**
 * 通用表格操作列按钮组（TableActions）
 *
 * 将各业务列表页操作列中重复的权限校验、危险样式、Modal.confirm 二次确认
 * 以及多按钮“更多”折叠逻辑收口为配置式渲染。
 */
import { DownOutlined } from '@ant-design/icons-vue'
import { Modal } from 'ant-design-vue'

export interface TableActionItem {
  /** 操作按钮文案 */
  label: string
  /** 权限编码（与全局 useAccess().hasAccess 一致，未传则不做权限拦截） */
  access?: string
  /** 是否显示该按钮（默认 true） */
  visible?: boolean
  /** 是否禁用该按钮（默认 false） */
  disabled?: boolean
  /** 是否为危险操作（按钮及确认框确认按钮标红） */
  danger?: boolean
  /** 二次确认弹窗配置：配置后点击将先弹出 Modal.confirm，确认后再执行 onClick */
  confirm?: {
    title: string
    content?: string
    okText?: string
    cancelText?: string
  }
  /** 点击回调（支持同步或异步 Promise） */
  onClick: () => void | Promise<void>
}

interface Props {
  /** 操作项配置数组 */
  items: TableActionItem[]
  /** 最多直接平铺展示的按钮数量，超出部分自动折叠到“更多”下拉菜单（默认 3） */
  maxVisible?: number
}

const props = withDefaults(defineProps<Props>(), {
  maxVisible: 3,
})

const { hasAccess } = useAccess()

// 先按 visible 与权限码过滤出当前用户可见的操作项
const visibleItems = computed(() => {
  return (props.items || []).filter((item) => {
    if (item.visible === false)
      return false
    if (item.access && !hasAccess(item.access))
      return false
    return true
  })
})

// 直接展示在行内的按钮集合（超出 maxVisible 时预留 1 个位置给“更多”）
const directItems = computed(() => {
  if (visibleItems.value.length <= props.maxVisible)
    return visibleItems.value
  return visibleItems.value.slice(0, Math.max(1, props.maxVisible - 1))
})

// 收拢到“更多”下拉菜单中的按钮集合
const collapsedItems = computed(() => {
  if (visibleItems.value.length <= props.maxVisible)
    return []
  return visibleItems.value.slice(Math.max(1, props.maxVisible - 1))
})

/**
 * 统一触发操作：若配置了 confirm 则先弹出二次确认框，否则直接执行回调
 */
function handleAction(item: TableActionItem) {
  if (item.disabled)
    return
  if (item.confirm) {
    Modal.confirm({
      title: item.confirm.title,
      content: item.confirm.content,
      okText: item.confirm.okText,
      cancelText: item.confirm.cancelText,
      okButtonProps: item.danger ? { danger: true } : undefined,
      async onOk() {
        await item.onClick()
      },
    })
    return
  }
  void item.onClick()
}
</script>

<template>
  <a-space v-if="visibleItems.length" :size="4">
    <!-- 直接展示的快捷操作按钮 -->
    <a-button
      v-for="(item, idx) in directItems"
      :key="`${item.label}-${idx}`"
      type="link"
      size="small"
      :danger="item.danger"
      :disabled="item.disabled"
      @click="handleAction(item)"
    >
      {{ item.label }}
    </a-button>

    <!-- 超出阈值时自动收拢至“更多”下拉 -->
    <a-dropdown v-if="collapsedItems.length" trigger="click">
      <a-button type="link" size="small">
        更多
        <DownOutlined />
      </a-button>
      <template #overlay>
        <a-menu>
          <a-menu-item
            v-for="(item, idx) in collapsedItems"
            :key="`${item.label}-${idx}`"
            :disabled="item.disabled"
            :danger="item.danger"
            @click="handleAction(item)"
          >
            {{ item.label }}
          </a-menu-item>
        </a-menu>
      </template>
    </a-dropdown>
  </a-space>
  <span v-else>-</span>
</template>
