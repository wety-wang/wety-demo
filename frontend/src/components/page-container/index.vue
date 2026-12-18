<script setup lang="ts">
/**
 * 通用页面容器组件（PageContainer）
 *
 * 为业务页面提供统一的顶部页头（面包屑、标题、extra 操作区）与内容容器：
 * - 默认保留标准页头，需精简页头时可显式传入 :compact="true" 或 :show-header="false"
 * - 传入 :full-height="true" 时启用弹性高度链，配合表格组件的 autoScrollY 实现一屏内部滚动
 * - 自动适配布局系统的 Fluid（流式）与 Fixed（定宽 1200px）内容宽度设置
 */
import type { VNodeChild } from 'vue'
import { isFunction } from '@v-c/utils'
import { useLayoutState } from '~/layouts/basic-layout/context'
import { useLayoutMenuInject } from './context.ts'

const props = withDefaults(defineProps<{
  /** 页面标题（不传时自动读取当前路由对应的菜单标题） */
  title?: string
  /** 是否显示顶部页头区域（默认 true） */
  showHeader?: boolean
  /** 是否开启精简头部模式（隐藏重复大标题，仅保留面包屑与可选 extra；需显式传入） */
  compact?: boolean
  /** 是否启用一屏弹性容器布局（配合 SuperTableCard / ProTableCard 的 autoScrollY） */
  fullHeight?: boolean
}>(), {
  showHeader: false,
  compact: true,
  fullHeight: false,
})

const slots = defineSlots<{
  default: (props: any) => any
  title?: (props: any) => any
  content?: (props: any) => any
  extraContent?: (props: any) => any
  extra?: (props: any) => any
  footer?: (props: any) => any
}>()

const { layoutMenu: layoutMenuStore, appStore } = useLayoutMenuInject()
const { layoutSetting } = (storeToRefs as any)(appStore)
const { menuDataMap } = (storeToRefs as any)(layoutMenuStore)
const route = useRoute()

// 同步解析当前激活路由对应的菜单元信息，避免切页时面包屑与标题延迟闪动
const currentItem = computed(() => {
  const key: string = (route.meta?.originPath as string | undefined) ?? route.path
  if (key && menuDataMap.value?.has(key))
    return menuDataMap.value.get(key)
  return {} as any
})

const { contentWidth } = useLayoutState()

// 最外层容器类名：开启 fullHeight 时约束弹性高度，防止内层表格把整页撑长
const containerCls = computed(() => {
  const cls = ['ant-pro-page-container']
  if (props.fullHeight)
    cls.push('flex flex-col flex-1 min-h-0')
  return cls
})

// 内容区类名：根据系统配置自动切换 Fluid 全宽或 Fixed 1200px 居中
const contentCls = computed(() => {
  const cls: string[] = [
    'flex flex-col flex-1',
  ]
  if (props.fullHeight)
    cls.push('min-h-0')
  if (contentWidth.value === 'Fluid')
    cls.push('w-full')
  else if (contentWidth.value === 'Fixed')
    cls.push('max-w-1200px w-1200px', 'mx-auto')

  return cls
})

/**
 * 兼容字符串、VNode 与函数形式的菜单标题渲染
 */
function renderTitle(title: VNodeChild | (() => VNodeChild)) {
  if (isFunction(title))
    return title()

  return title
}
</script>

<template>
  <div :class="containerCls">
    <!-- 顶部页头区域：通过负边距无缝衔接 BasicLayout 内容区 -->
    <div
      v-if="props.showHeader"
      class="bg-[var(--bg-color)] px-24px mx--24px mt--24px"
      :class="[
        props.compact ? 'py-10px mb-16px' : (layoutSetting.multiTab ? 'pb-16px mb-24px' : 'py-16px mb-24px'),
      ]"
    >
      <div class="flex items-center justify-between gap-12px">
        <a-breadcrumb v-if="!currentItem.hideInBreadcrumb">
          <template v-if="currentItem.matched?.length">
            <a-breadcrumb-item v-for="item in currentItem.matched" :key="item.path">
              {{ renderTitle(item.title) }}
            </a-breadcrumb-item>
          </template>
          <a-breadcrumb-item>
            {{ renderTitle(currentItem.title) }}
          </a-breadcrumb-item>
        </a-breadcrumb>
        <!-- 精简模式下将 #extra 操作区并入面包屑右侧 -->
        <div v-if="props.compact && slots.extra" class="ml-auto">
          <slot name="extra" />
        </div>
      </div>

      <!-- 标准模式下展示页面大标题与右侧操作区；精简模式仅当显式传入 #title 插槽时展示 -->
      <div v-if="!props.compact || slots.title" flex mt-8px justify-between>
        <div flex items-center my-4px of-hidden>
          <slot name="title">
            <span text-20px line-height-32px mr-12px mb-0 truncate font-600>{{ renderTitle(props.title ?? currentItem.title) }}</span>
          </slot>
        </div>
        <div v-if="!props.compact">
          <slot name="extra" />
        </div>
      </div>

      <!-- 扩展描述内容区与附加信息区 -->
      <div v-if="!props.compact && (slots.content || slots.extraContent)" pt-12px>
        <div flex w-full>
          <div flex-auto>
            <slot name="content" />
          </div>
          <div flex-shrink-0>
            <slot name="extraContent" />
          </div>
        </div>
      </div>
      <slot v-if="!props.compact" name="footer" />
    </div>

    <!-- 页面主内容区 -->
    <div :class="contentCls">
      <slot />
    </div>
  </div>
</template>
