<script setup lang="ts">
/**
 * 通用左右分栏布局组件（SplitLayout）
 *
 * 适用于“左树右表”（如用户管理）、“左导航右内容”（如个人设置）等主从分栏页面：
 * - 左侧栏支持固定宽度、一键展开/收起以及可选鼠标拖拽调节宽度
 * - 右侧主内容区强制设置 flex-1 min-w-0，避免内部宽表格横向撑破页面布局
 * - 移动端（isMobile）下自动切换为上下堆叠，消除窄屏挤占与溢出
 */
import { MenuFoldOutlined, MenuUnfoldOutlined } from '@ant-design/icons-vue'

interface Props {
  /** 左侧栏初始宽度（像素，默认 260） */
  leftWidth?: number
  /** 启用拖拽时左侧栏允许的最小宽度（像素，默认 200） */
  minLeftWidth?: number
  /** 启用拖拽时左侧栏允许的最大宽度（像素，默认 480） */
  maxLeftWidth?: number
  /** 是否显示左侧栏折叠/展开按钮（默认 true） */
  collapsible?: boolean
  /** 是否允许鼠标拖拽分隔线调节左侧栏宽度（默认 false） */
  resizable?: boolean
  /** 左右栏间距（像素，默认 16） */
  gutter?: number
  /** 移动端断点下是否自动转为上下堆叠布局（默认 true） */
  responsiveStack?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  leftWidth: 260,
  minLeftWidth: 200,
  maxLeftWidth: 480,
  collapsible: true,
  resizable: false,
  gutter: 16,
  responsiveStack: true,
})

const { isMobile } = useQueryBreakpoints()
const collapsed = ref(false)
const currentWidth = ref(props.leftWidth)
const dragging = ref(false)

function toggleCollapsed() {
  collapsed.value = !collapsed.value
}

/**
 * 启动拖拽调宽：绑定全局 mousemove/mouseup，拖拽结束后自动解绑
 */
function startResize(e: MouseEvent) {
  if (!props.resizable || collapsed.value || isMobile.value)
    return
  e.preventDefault()
  dragging.value = true
  const startX = e.clientX
  const startWidth = currentWidth.value

  const onMouseMove = (moveEvent: MouseEvent) => {
    const next = startWidth + (moveEvent.clientX - startX)
    currentWidth.value = Math.round(Math.min(props.maxLeftWidth, Math.max(props.minLeftWidth, next)))
  }

  const onMouseUp = () => {
    dragging.value = false
    window.removeEventListener('mousemove', onMouseMove)
    window.removeEventListener('mouseup', onMouseUp)
  }

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
}

// 移动端且开启 responsiveStack 时改为上下垂直排列
const isStacked = computed(() => props.responsiveStack && isMobile.value)

const leftStyle = computed(() => {
  if (isStacked.value)
    return { width: '100%' }
  if (collapsed.value)
    return { width: '0px', overflow: 'hidden', opacity: 0 }
  return { width: `${currentWidth.value}px` }
})
</script>

<template>
  <div
    class="flex w-full flex-1 min-h-0"
    :class="isStacked ? 'flex-col' : 'flex-row items-stretch'"
    :style="{ gap: collapsed && !isStacked ? '8px' : `${props.gutter}px` }"
  >
    <!-- 左侧栏 -->
    <aside
      v-show="!collapsed || isStacked"
      class="flex-shrink-0 transition-all duration-200 min-h-0 flex flex-col"
      :class="dragging ? '!transition-none select-none' : ''"
      :style="leftStyle"
    >
      <slot name="left" :collapsed="collapsed" :toggle-collapsed="toggleCollapsed" />
    </aside>

    <!-- 拖拽分隔条与折叠切换按钮（桌面端显示） -->
    <div
      v-if="!isStacked && (props.resizable || props.collapsible)"
      class="relative flex-shrink-0 flex items-center justify-center"
      :class="props.resizable && !collapsed ? 'w-6px cursor-col-resize group' : 'w-auto'"
      @mousedown="startResize"
    >
      <div
        v-if="props.resizable && !collapsed"
        class="h-full w-2px rounded bg-transparent group-hover:bg-[var(--pro-ant-color-primary,#1677ff)] transition-colors"
      />
      <a-tooltip v-if="props.collapsible" :title="collapsed ? '展开侧栏' : '收起侧栏'">
        <a-button
          size="small"
          shape="circle"
          class="!flex items-center justify-center z-2 shadow-sm"
          :class="props.resizable && !collapsed ? 'absolute top-12px' : 'self-start mt-8px'"
          @click.stop="toggleCollapsed"
        >
          <MenuUnfoldOutlined v-if="collapsed" />
          <MenuFoldOutlined v-else />
        </a-button>
      </a-tooltip>
    </div>

    <!-- 右侧主内容区：min-w-0 防止宽表格撑破弹性容器 -->
    <main class="flex-1 min-w-0 min-h-0 flex flex-col">
      <slot />
    </main>
  </div>
</template>
