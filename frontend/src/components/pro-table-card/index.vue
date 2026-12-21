<script setup lang="ts">
/**
 * 通用表格卡片组件（ProTableCard）
 *
 * 内置刷新、密度切换、列设置（显隐/按住拖拽排序/左右固定/列宽手动调节与持久化）
 * 以及一屏自适应纵向滚动（autoScrollY），通过 useTableQuery 统一管理查询、分页与远程排序。
 */
import type { TableColumnType, TableProps } from 'ant-design-vue'
import type { TableRowSelection } from 'ant-design-vue/es/table/interface'
import type { AfterQueryResult, TablePaginationProps } from '~@/composables/table-query'
import {
  ColumnHeightOutlined,
  HolderOutlined,
  ReloadOutlined,
  SettingOutlined,
} from '@ant-design/icons-vue'
import { useTableQuery } from '~@/composables/table-query'

type TableSizeType = 'large' | 'middle' | 'small'
type ColumnFixedOverride = 'left' | 'right' | 'none'

interface TablePersistState {
  widths?: Record<string, number>
  visibleKeys?: Array<string | number>
  orderKeys?: Array<string | number>
  fixedMap?: Record<string, ColumnFixedOverride>
  density?: TableSizeType
}

interface Props<D = any> {
  /** 卡片标题 */
  title?: string
  /** 原始列定义（用于列显隐、排序、固定与宽度调整） */
  columns: TableColumnType<D>[]
  /** 查询接口：入参包含分页、排序与外部查询参数 */
  queryApi: (params?: any) => Promise<any>
  /** 查询后适配统一结构：content 与 pageable.totalRow */
  afterQuery?: (data: any) => AfterQueryResult<D> | Promise<AfterQueryResult<D>>
  /** 列设置中需要禁用勾选的列 dataIndex/key（可多个，如操作列等） */
  columnDisabledKeys?: string[] | number[] | symbol[]
  /** 外部查询参数（通常由查询表单维护） */
  queryParams?: Record<string, any>
  /** 是否开启分页（默认 true；关闭分页如树表请传 false） */
  showPagination?: boolean
  /** 分页自定义（覆盖默认值，注意不要传 boolean，关闭分页请使用 showPagination=false） */
  pagination?: Partial<TablePaginationProps>
  /** 是否在挂载时自动查询 */
  queryOnMounted?: boolean
  /** 工具栏可选项：默认全部显示 */
  showRefresh?: boolean
  showDensity?: boolean
  showColumnSetting?: boolean
  /** 默认表格密度 */
  defaultSize?: TableSizeType
  /** 是否默认开启所有数值宽度列的手动拖拽调宽 */
  columnResizable?: boolean
  /** 手动调宽最小/最大像素限制 */
  minColumnWidth?: number
  maxColumnWidth?: number
  /** 是否开启列配置 localStorage 持久化（默认 true） */
  enableCache?: boolean
  /** 列配置持久化存储键；不传时按路由+标题自动生成 */
  cacheKey?: string
  /** 是否自动计算表格纵向滚动高度（一屏固定容器 + 表格内部滚动） */
  autoScrollY?: boolean
  /** 自动纵向滚动最小保底高度 */
  minScrollY?: number
  /** 是否自动前置序号列（未自定义序号列时使用） */
  showIndexColumn?: boolean
  /** 单元格空值占位符（传空字符串 '' 关闭默认兜底） */
  emptyCellText?: string
  /** 透传给 a-table 的额外参数（如 scroll、bordered、rowClassName、class 等） */
  tableProps?: Omit<Partial<TableProps>, 'columns' | 'dataSource' | 'loading' | 'pagination' | 'size'> & { class?: any }
  /** 表格装饰：条纹背景与斑马纹 */
  striped?: boolean
  zebra?: boolean
  stripedClass?: string
  zebraRowClassName?: string
  /** 是否开启行选择 */
  enableRowSelection?: boolean
  /** 行选择额外配置 */
  rowSelectionProps?: Partial<TableRowSelection>
}

const props = withDefaults(defineProps<Props<any>>(), {
  title: '',
  queryParams: () => ({}),
  showPagination: true,
  pagination: undefined,
  queryOnMounted: true,
  showRefresh: true,
  showDensity: true,
  showColumnSetting: true,
  defaultSize: 'large',
  columnResizable: true,
  minColumnWidth: 60,
  maxColumnWidth: 800,
  enableCache: true,
  cacheKey: undefined,
  autoScrollY: true,
  minScrollY: 240,
  showIndexColumn: false,
  emptyCellText: '-',
  columnDisabledKeys: () => ['action'],
  tableProps: () => ({}),
  striped: true,
  zebra: false,
  stripedClass: 'ant-table-striped',
  zebraRowClassName: 'table-striped',
  enableRowSelection: false,
  rowSelectionProps: () => ({}),
})

const emit = defineEmits<{
  /**
   * 表格选择变化事件
   */
  (e: 'selectionChange', selectedRowKeys: any[], selectedRows: any[]): void
}>()

const route = useRoute()

// 持久化存储 Key（仅当 enableCache 为 true 时启用）
const resolvedCacheKey = computed(() => {
  if (!props.enableCache)
    return ''
  return props.cacheKey || `wety:pro-table:${route.path}:${props.title || 'default'}`
})

function readPersistState(): TablePersistState {
  if (!resolvedCacheKey.value || typeof window === 'undefined')
    return {}
  try {
    const raw = window.localStorage.getItem(resolvedCacheKey.value)
    return raw ? (JSON.parse(raw) as TablePersistState) : {}
  }
  catch {
    return {}
  }
}

function writePersistState(stateToSave: TablePersistState) {
  if (!resolvedCacheKey.value || typeof window === 'undefined')
    return
  try {
    window.localStorage.setItem(resolvedCacheKey.value, JSON.stringify(stateToSave))
  }
  catch {
    // 忽略浏览器隐私模式或容量满导致的存储异常
  }
}

function clearPersistState() {
  if (!resolvedCacheKey.value || typeof window === 'undefined')
    return
  try {
    window.localStorage.removeItem(resolvedCacheKey.value)
  }
  catch {
    // 忽略存储清理异常
  }
}

// 通用表格查询组合式（仅当 showPagination 为 false 时关闭分页）
const {
  state,
  sortState,
  initQuery,
  resetQuery,
  refresh,
} = useTableQuery({
  columns: props.columns,
  queryApi: props.queryApi,
  afterQuery: props.afterQuery,
  columnDisabledKeys: props.columnDisabledKeys,
  pagination: props.showPagination ? props.pagination : false,
  queryOnMounted: props.queryOnMounted,
})

// 合并行选择配置
const rowSelectionWithEmit = computed(() => {
  const base = state.rowSelections
  const extra = props.rowSelectionProps || {}
  return {
    ...base,
    ...extra,
    onChange(selectedRowKeys: any[], selectedRows: any[]) {
      base?.onChange?.(selectedRowKeys, selectedRows)
      emit('selectionChange', selectedRowKeys, selectedRows)
    },
  }
})

// =============================
// 表格密度 & 列设置（显隐/拖拽排序/固定/列宽调整）
// =============================
const initialPersisted = readPersistState()
const dropdownVisible = ref(false)
const tableSize = ref<TableSizeType>(initialPersisted.density ?? props.defaultSize)

// 原始列集合（可选注入内置序号列）
const normalizedSourceColumns = computed<TableColumnType<any>[]>(() => {
  const baseCols = props.columns ?? []
  if (!props.showIndexColumn)
    return baseCols
  const hasIndex = baseCols.some(c => (c as any)?.dataIndex === 'index' || (c as any)?.key === '__index')
  if (hasIndex)
    return baseCols
  const indexCol: TableColumnType<any> = {
    title: '序号',
    dataIndex: '__index',
    key: '__index',
    width: 65,
    align: 'center',
    fixed: 'left',
    resizable: false,
    customRender: ({ index }) => h('span', null, { default: () => index + 1 }),
  }
  return [indexCol, ...baseCols]
})

function resolveColumnKey(item: TableColumnType<any>, index: number): string | number {
  const key = (item as any)?.dataIndex ?? (item as any)?.key
  return key ?? `__col_${index}`
}

const disabledSet = computed(() => {
  return new Set(props.columnDisabledKeys?.filter(v => v !== undefined && v !== null) || [])
})

function isColumnDisabled(item: TableColumnType<any>): boolean {
  const di = (item as any)?.dataIndex
  const k = (item as any)?.key
  return disabledSet.value.has(di) || disabledSet.value.has(k) || k === '__index'
}

const allColumnKeys = computed(() =>
  normalizedSourceColumns.value.map((item, idx) => resolveColumnKey(item, idx)),
)

const disabledKeyList = computed<(string | number)[]>(() => {
  const list: Array<string | number> = []
  normalizedSourceColumns.value.forEach((item, idx) => {
    if (isColumnDisabled(item))
      list.push(resolveColumnKey(item, idx))
  })
  return list
})

function reconcileOrderKeys(sourceKeys: Array<string | number>, saved?: Array<string | number>) {
  if (!saved?.length)
    return [...sourceKeys]
  const sourceSet = new Set(sourceKeys)
  const result = saved.filter(k => sourceSet.has(k))
  const resultSet = new Set(result)
  for (let i = 0; i < sourceKeys.length; i++) {
    const key = sourceKeys[i]
    if (resultSet.has(key))
      continue
    // 将代码新增列插在最近一个前置已知列之后，保持自然列顺序
    let insertAt = 0
    for (let prev = i - 1; prev >= 0; prev--) {
      const idx = result.indexOf(sourceKeys[prev])
      if (idx !== -1) {
        insertAt = idx + 1
        break
      }
    }
    result.splice(insertAt, 0, key)
    resultSet.add(key)
  }
  return result
}

function reconcileVisibleKeys(
  sourceKeys: Array<string | number>,
  saved?: Array<string | number>,
  knownOrderKeys?: Array<string | number>,
) {
  if (!saved)
    return [...sourceKeys]
  const sourceSet = new Set(sourceKeys)
  const validSaved = saved.filter(k => sourceSet.has(k))
  const knownSet = knownOrderKeys?.length ? new Set(knownOrderKeys) : null
  // 代码新增列（不在旧持久化 orderKeys 中）默认展示，避免历史缓存吞掉新列
  const newlyAdded = knownSet ? sourceKeys.filter(k => !knownSet.has(k)) : []
  return Array.from(new Set([...validSaved, ...newlyAdded, ...disabledKeyList.value]))
}

// 列状态：顺序、显隐、宽度覆盖、固定位置覆盖
const columnOrderKeys = ref<Array<string | number>>(reconcileOrderKeys(allColumnKeys.value, initialPersisted.orderKeys))
const columnWidthMap = ref<Record<string, number>>({ ...(initialPersisted.widths || {}) })
const columnFixedMap = ref<Record<string, ColumnFixedOverride>>({ ...(initialPersisted.fixedMap || {}) })

const initialVisible = reconcileVisibleKeys(
  allColumnKeys.value,
  initialPersisted.visibleKeys,
  initialPersisted.orderKeys,
)
const columnSelectState = reactive({
  indeterminate: initialVisible.length > 0 && initialVisible.length < allColumnKeys.value.length,
  checkAll: initialVisible.length === allColumnKeys.value.length,
  checkList: initialVisible,
})

const persistColumnsStateDebounced = useDebounceFn(() => {
  writePersistState({
    widths: columnWidthMap.value,
    visibleKeys: columnSelectState.checkList,
    orderKeys: columnOrderKeys.value,
    fixedMap: columnFixedMap.value,
    density: tableSize.value,
  })
}, 200)

// 当外部 columns 变更时，平滑融合新增列并保留已持久化状态
watch(
  allColumnKeys,
  (nextKeys, prevKeys) => {
    const saved = readPersistState()
    const knownKeys = prevKeys?.length ? prevKeys : saved.orderKeys
    columnOrderKeys.value = reconcileOrderKeys(nextKeys, columnOrderKeys.value.length ? columnOrderKeys.value : saved.orderKeys)
    const enforcedVisible = reconcileVisibleKeys(
      nextKeys,
      columnSelectState.checkList.length ? columnSelectState.checkList : saved.visibleKeys,
      knownKeys,
    )
    columnSelectState.checkList = enforcedVisible
    columnSelectState.indeterminate = enforcedVisible.length > 0 && enforcedVisible.length < nextKeys.length
    columnSelectState.checkAll = enforcedVisible.length === nextKeys.length
  },
)

// 按当前排序构建列设置列表（用于展示控制项）
const orderedColumnEntries = computed(() => {
  const colMap = new Map<string | number, TableColumnType<any>>()
  normalizedSourceColumns.value.forEach((col, idx) => {
    colMap.set(resolveColumnKey(col, idx), col)
  })
  return columnOrderKeys.value
    .map((key) => {
      const col = colMap.get(key)
      return col ? { key, col } : null
    })
    .filter((entry): entry is { key: string | number, col: TableColumnType<any> } => entry !== null)
})

function resolveEffectiveFixed(key: string | number, col: TableColumnType<any>): 'left' | 'right' | undefined {
  const strKey = String(key)
  if (Object.prototype.hasOwnProperty.call(columnFixedMap.value, strKey)) {
    const override = columnFixedMap.value[strKey]
    return override === 'none' ? undefined : override
  }
  if (col.fixed === true || col.fixed === 'left')
    return 'left'
  if (col.fixed === 'right')
    return 'right'
  return undefined
}

// 最终渲染给 a-table 的可见列：按 左固定 -> 常规 -> 右固定 归组，保证 AntDV stickyOffsets 正确生效
const filterColumns = computed<TableColumnType<any>[]>(() => {
  const visibleSet = new Set(columnSelectState.checkList)
  const built = orderedColumnEntries.value
    .filter(({ key }) => visibleSet.has(key))
    .map(({ key, col }) => {
      const strKey = String(key)
      const overriddenWidth = columnWidthMap.value[strKey]
      const rawWidth: unknown = overriddenWidth ?? col.width
      const numericWidth = typeof rawWidth === 'number'
        ? rawWidth
        : (typeof rawWidth === 'string' && /^\d+$/.test(rawWidth.trim()) ? Number(rawWidth) : undefined)
      const fixedVal = resolveEffectiveFixed(key, col)
      // 固定列必须具备数值宽度以便 AntDV 计算 sticky 偏移
      const finalWidth = numericWidth ?? (fixedVal ? 120 : col.width)
      const canResize = props.columnResizable && col.resizable !== false && typeof finalWidth === 'number'
      const hasCustomRender = typeof col.customRender === 'function'
      const shouldFillEmpty = !hasCustomRender
        && !!props.emptyCellText
        && (col as any).dataIndex !== undefined
        && (col as any).dataIndex !== 'index'
        && (col as any).dataIndex !== '__index'

      return {
        ...col,
        width: finalWidth,
        resizable: canResize ? true : col.resizable,
        fixed: fixedVal,
        customRender: shouldFillEmpty
          ? ({ text }: { text: any }) => (text === undefined || text === null || text === '' ? props.emptyCellText : text)
          : col.customRender,
        __colKey: strKey,
      } as TableColumnType<any>
    })

  const leftCols = built.filter(c => c.fixed === 'left')
  const middleCols = built.filter(c => !c.fixed)
  const rightCols = built.filter(c => c.fixed === 'right')
  return [...leftCols, ...middleCols, ...rightCols]
})

function syncCheckSummary(list: Array<string | number>) {
  const total = allColumnKeys.value.length
  const len = list.length
  columnSelectState.indeterminate = !!len && len < total
  columnSelectState.checkAll = len === total
}

function handleCheckAllChange(e: any) {
  const checked = !!e?.target?.checked
  const baseList = checked ? allColumnKeys.value : []
  const nextList = Array.from(new Set([...baseList, ...disabledKeyList.value]))
  columnSelectState.checkList = nextList
  syncCheckSummary(nextList)
  persistColumnsStateDebounced()
}

function handleCheckChange(value: any) {
  const enforced = Array.from(new Set([...(value as Array<string | number>), ...disabledKeyList.value]))
  columnSelectState.checkList = enforced
  syncCheckSummary(enforced)
  persistColumnsStateDebounced()
}

function toggleSingleColumn(key: string | number, checked: boolean) {
  const current = new Set(columnSelectState.checkList)
  if (checked)
    current.add(key)
  else
    current.delete(key)
  handleCheckChange(Array.from(current))
}

/**
 * 切换列固定方向，并同步将列排序归组到左侧/中间/右侧区域
 */
function toggleFixedColumn(key: string | number, col: TableColumnType<any>, target: 'left' | 'right') {
  const strKey = String(key)
  const currentFixed = resolveEffectiveFixed(key, col)
  const nextFixed: ColumnFixedOverride = currentFixed === target ? 'none' : target
  columnFixedMap.value = { ...columnFixedMap.value, [strKey]: nextFixed }

  // 将列顺序列按当前固定状态重新归组，确保列表顺序与表头位置一致
  const colMap = new Map<string | number, TableColumnType<any>>()
  normalizedSourceColumns.value.forEach((c, idx) => {
    colMap.set(resolveColumnKey(c, idx), c)
  })
  const leftKeys: Array<string | number> = []
  const middleKeys: Array<string | number> = []
  const rightKeys: Array<string | number> = []
  for (const k of columnOrderKeys.value) {
    const c = colMap.get(k)
    if (!c)
      continue
    const fixed = k === key ? (nextFixed === 'none' ? undefined : nextFixed) : resolveEffectiveFixed(k, c)
    if (fixed === 'left')
      leftKeys.push(k)
    else if (fixed === 'right')
      rightKeys.push(k)
    else
      middleKeys.push(k)
  }
  columnOrderKeys.value = [...leftKeys, ...middleKeys, ...rightKeys]
  persistColumnsStateDebounced()
}

// =============================
// 列设置：按住上下拖拽排序
// =============================
const draggingIndex = ref<number | null>(null)
const dragOverIndex = ref<number | null>(null)

function handleDragStart(index: number, e: DragEvent) {
  draggingIndex.value = index
  dragOverIndex.value = index
  if (e.dataTransfer) {
    e.dataTransfer.effectAllowed = 'move'
    e.dataTransfer.setData('text/plain', String(index))
  }
}

function handleDragEnter(index: number) {
  if (draggingIndex.value === null || draggingIndex.value === index)
    return
  dragOverIndex.value = index
  const nextOrder = [...columnOrderKeys.value]
  const [moved] = nextOrder.splice(draggingIndex.value, 1)
  nextOrder.splice(index, 0, moved)
  columnOrderKeys.value = nextOrder
  draggingIndex.value = index
}

function handleDragOver(e: DragEvent) {
  if (e.dataTransfer)
    e.dataTransfer.dropEffect = 'move'
}

function handleDragEnd() {
  if (draggingIndex.value !== null)
    persistColumnsStateDebounced()
  draggingIndex.value = null
  dragOverIndex.value = null
}

function handleDensityChange({ key }: { key: string | number }) {
  tableSize.value = key as TableSizeType
  persistColumnsStateDebounced()
  nextTick(measureTableParts)
}

function handleResetChange() {
  columnOrderKeys.value = [...allColumnKeys.value]
  columnWidthMap.value = {}
  columnFixedMap.value = {}
  tableSize.value = props.defaultSize
  columnSelectState.checkList = [...allColumnKeys.value]
  syncCheckSummary(columnSelectState.checkList)
  clearPersistState()
  nextTick(measureTableParts)
}

// 表格列宽度拖拽调整：夹紧边界并持久化
function handleResizeColumn(w: number, col: TableColumnType<any>) {
  const clamped = Math.round(Math.min(props.maxColumnWidth, Math.max(props.minColumnWidth, w)))
  const colKey = String((col as any).__colKey ?? (col as any).dataIndex ?? (col as any).key ?? '')
  col.width = clamped
  if (colKey) {
    columnWidthMap.value = { ...columnWidthMap.value, [colKey]: clamped }
    persistColumnsStateDebounced()
  }
}

// =============================
// 一屏自适应纵向滚动计算（autoScrollY）
// =============================
const tableContainerRef = ref<HTMLElement | null>(null)
const { top: containerTop, update: updateContainerBounding } = useElementBounding(tableContainerRef)
const { height: windowHeight } = useWindowSize()
const theadHeight = ref(47)
const paginationHeight = ref(56)
const footerHeight = ref(0)

function measureTableParts() {
  const root = tableContainerRef.value
  if (!root)
    return
  const theadEl = root.querySelector('.ant-table-thead') as HTMLElement | null
  if (theadEl?.offsetHeight)
    theadHeight.value = theadEl.offsetHeight

  const pagEl = root.querySelector('.ant-table-pagination') as HTMLElement | null
  if (pagEl)
    paginationHeight.value = pagEl.offsetHeight + 16
  else
    paginationHeight.value = (state.pagination !== false && state.dataSource.length > 0) ? 56 : 0

  const footerEl = document.querySelector('.ant-layout-footer') as HTMLElement | null
  footerHeight.value = footerEl ? footerEl.offsetHeight : 0
}

const computedScrollY = computed<number | undefined>(() => {
  if (!props.autoScrollY)
    return undefined
  // 48px = 卡片 body 下内边距(24px) + 外层布局底边距(24px)
  const available = Math.floor(
    windowHeight.value - containerTop.value - theadHeight.value - paginationHeight.value - footerHeight.value - 48,
  )
  return Math.max(props.minScrollY, available)
})

watch(
  [() => state.dataSource.length, () => state.loading, windowHeight, containerTop],
  () => {
    if (!props.autoScrollY)
      return
    nextTick(measureTableParts)
  },
)

onMounted(() => {
  if (props.autoScrollY)
    nextTick(measureTableParts)
})

onActivated(() => {
  if (props.autoScrollY) {
    nextTick(() => {
      updateContainerBounding()
      measureTableParts()
    })
  }
})

// 合并 tableProps 与条纹/斑马/滚动配置
const tablePropsMerged = computed(() => {
  const base = props.tableProps || {}
  const classes: string[] = []
  if (typeof (base as any).class === 'string')
    classes.push((base as any).class)
  else if (Array.isArray((base as any).class))
    classes.push(...(base as any).class)
  if (props.striped)
    classes.push(props.stripedClass || 'ant-table-striped')
  const mergedClass = classes.filter(Boolean).join(' ').trim() || undefined

  const userRowClassName = (base as any).rowClassName
  const zebraClass = props.zebraRowClassName || 'table-striped'
  const enableZebra = !!props.zebra
  const composedRowClassName = (record: any, index: number) => {
    const userClass = typeof userRowClassName === 'function'
      ? userRowClassName(record, index)
      : (typeof userRowClassName === 'string' ? userRowClassName : '')
    const zebra = enableZebra && (index % 2 === 1) ? zebraClass : ''
    return [userClass, zebra].filter(Boolean).join(' ').trim()
  }

  const baseScroll = (base as any).scroll
  const mergedScroll = (props.autoScrollY && baseScroll?.y === undefined)
    ? {
        x: 'max-content',
        ...(baseScroll || {}),
        y: computedScrollY.value,
      }
    : (baseScroll ?? { x: 'max-content' })

  return {
    ...base,
    scroll: mergedScroll,
    class: mergedClass,
    rowClassName: (userRowClassName || enableZebra) ? composedRowClassName : userRowClassName,
  }
})

// 同步外部查询参数到组合式内部
watch(
  () => props.queryParams,
  (val) => {
    state.queryParams = val || {}
  },
  { deep: true, immediate: true },
)

defineExpose({ initQuery, resetQuery, refresh, state })

// Table 排序变更
function handleTableChange(_pagination: any, _filters: any, sorter: any, extra: any) {
  if (extra?.action !== 'sort')
    return
  const s = Array.isArray(sorter) ? sorter[0] : sorter
  const orderMap: Record<string, string> = { ascend: 'asc', descend: 'desc' }
  const nextOrder = orderMap[s?.order as string] ?? ''
  const nextColumn = (s?.field ?? s?.columnKey) ?? ''
  if (state.pagination !== false) {
    state.pagination.order = nextOrder
    state.pagination.column = nextOrder ? nextColumn : ''
  }
  else {
    sortState.order = nextOrder
    sortState.column = nextOrder ? nextColumn : ''
  }
  initQuery()
}
</script>

<template>
  <a-card :title="props.title">
    <template #extra>
      <a-space size="middle">
        <!-- 插槽：允许追加自定义操作按钮到工具栏 -->
        <slot name="extra" />
        <!-- 刷新按钮 -->
        <a-tooltip v-if="props.showRefresh" title="刷新">
          <ReloadOutlined class="cursor-pointer hover:text-[var(--pro-ant-color-primary,#1677ff)]" @click="refresh" />
        </a-tooltip>
        <!-- 表格密度切换 -->
        <a-tooltip v-if="props.showDensity" title="密度">
          <a-dropdown trigger="click">
            <ColumnHeightOutlined class="cursor-pointer hover:text-[var(--pro-ant-color-primary,#1677ff)]" />
            <template #overlay>
              <a-menu :selected-keys="[tableSize]" @click="handleDensityChange">
                <a-menu-item key="large">
                  宽松
                </a-menu-item>
                <a-menu-item key="middle">
                  默认
                </a-menu-item>
                <a-menu-item key="small">
                  紧凑
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </a-tooltip>
        <!-- 列设置：支持列显隐、按住上下拖拽排序、左右固定切换与一键重置 -->
        <a-tooltip v-if="props.showColumnSetting" title="列设置">
          <a-dropdown v-model:open="dropdownVisible" trigger="click" placement="bottomRight">
            <SettingOutlined class="cursor-pointer hover:text-[var(--pro-ant-color-primary,#1677ff)]" />
            <template #overlay>
              <a-card size="small" class="w-280px shadow-md" :body-style="{ padding: '8px 12px', maxHeight: '360px', overflowY: 'auto' }">
                <template #title>
                  <a-checkbox
                    v-model:checked="columnSelectState.checkAll"
                    :indeterminate="columnSelectState.indeterminate"
                    @change="handleCheckAllChange"
                  >
                    列设置
                  </a-checkbox>
                </template>
                <template #extra>
                  <a-button type="link" size="small" @click="handleResetChange">
                    重置
                  </a-button>
                </template>
                <div class="flex flex-col gap-4px">
                  <div
                    v-for="(entry, idx) in orderedColumnEntries"
                    :key="entry.key"
                    draggable="true"
                    class="flex items-center justify-between gap-6px rounded px-6px py-3px cursor-grab active:cursor-grabbing select-none transition-colors hover:bg-[var(--hover-color)]"
                    :class="[
                      draggingIndex === idx ? 'opacity-50 bg-[var(--hover-color)]' : '',
                      dragOverIndex === idx && draggingIndex !== null && draggingIndex !== idx ? 'ring-1 ring-[var(--pro-ant-color-primary,#1677ff)]' : '',
                    ]"
                    @dragstart="handleDragStart(idx, $event)"
                    @dragenter.prevent="handleDragEnter(idx)"
                    @dragover.prevent="handleDragOver"
                    @drop.prevent="handleDragEnd"
                    @dragend="handleDragEnd"
                  >
                    <div class="flex items-center gap-6px flex-1 min-w-0">
                      <HolderOutlined class="text-12px opacity-45 flex-shrink-0" />
                      <a-checkbox
                        class="flex-1 min-w-0 truncate"
                        :checked="columnSelectState.checkList.includes(entry.key)"
                        :disabled="isColumnDisabled(entry.col)"
                        @click.stop
                        @change="(e: any) => toggleSingleColumn(entry.key, !!e?.target?.checked)"
                      >
                        <span class="truncate">{{ entry.col.title }}</span>
                      </a-checkbox>
                    </div>
                    <div class="flex items-center gap-2px flex-shrink-0 text-12px" @click.stop>
                      <a-tooltip title="固定到左侧">
                        <a-button
                          type="text"
                          size="small"
                          class="!px-4px !h-22px text-11px"
                          :class="resolveEffectiveFixed(entry.key, entry.col) === 'left' ? '!text-[var(--pro-ant-color-primary,#1677ff)] font-600' : 'opacity-55'"
                          @click.stop="toggleFixedColumn(entry.key, entry.col, 'left')"
                        >
                          左
                        </a-button>
                      </a-tooltip>
                      <a-tooltip title="固定到右侧">
                        <a-button
                          type="text"
                          size="small"
                          class="!px-4px !h-22px text-11px"
                          :class="resolveEffectiveFixed(entry.key, entry.col) === 'right' ? '!text-[var(--pro-ant-color-primary,#1677ff)] font-600' : 'opacity-55'"
                          @click.stop="toggleFixedColumn(entry.key, entry.col, 'right')"
                        >
                          右
                        </a-button>
                      </a-tooltip>
                    </div>
                  </div>
                </div>
              </a-card>
            </template>
          </a-dropdown>
        </a-tooltip>
      </a-space>
    </template>

    <div ref="tableContainerRef">
      <a-table
        v-bind="tablePropsMerged"
        :size="tableSize"
        :loading="state.loading"
        :columns="filterColumns"
        :data-source="state.dataSource"
        :pagination="state.pagination"
        :row-selection="props.enableRowSelection ? rowSelectionWithEmit : undefined"
        @change="handleTableChange"
        @resize-column="handleResizeColumn"
      >
        <template #bodyCell="{ column, record, index }">
          <slot name="bodyCell" :column="column" :record="record" :index="index" />
        </template>
      </a-table>
    </div>
  </a-card>
</template>

<style scoped>
</style>
