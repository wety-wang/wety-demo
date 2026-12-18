<script setup lang="ts">
/**
 * 通用可搜索树形面板组件（SearchTreePanel）
 *
 * 常置于 SplitLayout 左侧栏，封装了关键字搜索框、树节点递归过滤（保留命中节点祖先路径）、
 * 搜索时自动展开命中路径、加载态旋钮以及“全部”重置按钮。
 */
import { collectTreeKeys, filterTree, mapTree } from '~@/utils/tree'

export interface TreePanelNode {
  key: string | number
  title: string
  children?: TreePanelNode[]
  [key: string]: any
}

interface Props {
  /** 面板卡片标题 */
  title?: string
  /** 原始树形数据 */
  treeData: any[]
  /** 原始数据字段映射（默认 key='code', title='name', children='children'） */
  fieldNames?: { key?: string, title?: string, children?: string }
  /** 树数据加载态 */
  loading?: boolean
  /** 当前选中节点 key 集合（支持 v-model:selectedKeys） */
  selectedKeys?: Array<string | number>
  /** 搜索框占位提示 */
  searchPlaceholder?: string
  /** 无数据或筛选无命中时的空态文案 */
  emptyText?: string
  /** 是否在右上角展示“全部”重置按钮（默认 true） */
  showAllButton?: boolean
  /** “全部”按钮文案（默认 '全部'） */
  allButtonText?: string
  /** 数据初始化或清空搜索后是否默认全部展开（默认 true） */
  defaultExpandAll?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  title: '',
  fieldNames: () => ({ key: 'code', title: 'name', children: 'children' }),
  loading: false,
  selectedKeys: () => [],
  searchPlaceholder: '输入关键字搜索',
  emptyText: '暂无数据',
  showAllButton: true,
  allButtonText: '全部',
  defaultExpandAll: true,
})

const emit = defineEmits<{
  (e: 'update:selectedKeys', keys: Array<string | number>): void
  (e: 'select', keys: Array<string | number>, info: any): void
  (e: 'reset'): void
}>()

const keyword = ref('')
const expandedKeys = ref<Array<string | number>>([])

// 将外部业务树结构按 fieldNames 统一映射为含 key/title/raw 的标准树节点
const normalizedTree = computed<TreePanelNode[]>(() => {
  const keyField = props.fieldNames?.key || 'code'
  const titleField = props.fieldNames?.title || 'name'
  const childrenField = props.fieldNames?.children || 'children'

  const convert = (nodes: any[]): TreePanelNode[] => {
    return (nodes || []).map((node) => {
      const children = node?.[childrenField]
      return {
        key: node?.[keyField] ?? node?.key,
        title: String(node?.[titleField] ?? node?.title ?? ''),
        raw: node,
        children: Array.isArray(children) && children.length ? convert(children) : undefined,
      }
    })
  }
  return convert(props.treeData)
})

// 按关键字大小写不敏感过滤树（自动保留命中节点的祖先路径）
const filteredTree = computed<TreePanelNode[]>(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw)
    return normalizedTree.value
  return filterTree(normalizedTree.value, node => node.title.toLowerCase().includes(kw))
})

const antTreeData = computed(() =>
  mapTree(filteredTree.value, node => ({
    key: node.key,
    title: node.title,
    raw: node.raw,
  })),
)

// 搜索词变化或首次加载树数据时自动展开节点，确保命中结果立即可见
watch(
  [() => props.treeData, keyword],
  ([, kw]) => {
    if (String(kw || '').trim() || props.defaultExpandAll)
      expandedKeys.value = collectTreeKeys(filteredTree.value, node => node.key)
  },
  { immediate: true },
)

function handleSelect(keys: Array<string | number>, info: any) {
  emit('update:selectedKeys', keys)
  emit('select', keys, info)
}

function handleResetAll() {
  emit('update:selectedKeys', [])
  emit('reset')
}
</script>

<template>
  <a-card
    :title="props.title"
    :bordered="false"
    size="small"
    class="h-full flex flex-col"
    :body-style="{ flex: 1, minHeight: 0, overflowY: 'auto' }"
  >
    <template #extra>
      <slot name="extra">
        <a-button v-if="props.showAllButton" type="link" size="small" @click="handleResetAll">
          {{ props.allButtonText }}
        </a-button>
      </slot>
    </template>

    <a-input-search
      v-model:value="keyword"
      :placeholder="props.searchPlaceholder"
      allow-clear
      style="margin-bottom: 12px;"
    />

    <a-spin :spinning="props.loading">
      <a-tree
        v-if="antTreeData.length"
        v-model:expanded-keys="expandedKeys"
        :selected-keys="props.selectedKeys"
        :tree-data="antTreeData"
        block-node
        @select="handleSelect"
      />
      <a-empty v-else :description="props.emptyText" />
    </a-spin>
  </a-card>
</template>
