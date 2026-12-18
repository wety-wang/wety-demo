<script setup lang="ts">
/**
 * 超级表格卡片组件（SuperTableCard）
 *
 * 组合封装 QueryFormCard（查询条件）+ ProTableCard（工具栏、分页、列设置、自适应滚动），
 * 业务页面仅需提供列定义、查询接口与表单 Schema 即可快速落地标准列表页或树表页。
 */
import type { TableColumnType, TableProps } from 'ant-design-vue'
import type { TableRowSelection } from 'ant-design-vue/es/table/interface'
import type { FormItemSchema } from '~@/components/query-form-card/schema'
import type { AfterQueryResult, TablePaginationProps } from '~@/composables/table-query'
import ProTableCard from '~@/components/pro-table-card/index.vue'
import QueryFormCard from '~@/components/query-form-card/index.vue'

interface Props<D = any> {
  /** 卡片标题（传递给内部 ProTableCard） */
  title?: string
  /** 列定义 */
  columns: TableColumnType<D>[]
  /** 查询接口 */
  queryApi: (params?: any) => Promise<any>
  /** 查询结果适配 */
  afterQuery?: (data: any) => AfterQueryResult<D> | Promise<AfterQueryResult<D>>
  /** 查询表单 schema */
  formSchema: FormItemSchema[]
  /** 初始查询参数（可选） */
  queryParams?: Record<string, any>
  /** ProTableCard 透传配置 */
  showRefresh?: boolean
  showDensity?: boolean
  showColumnSetting?: boolean
  defaultSize?: 'large' | 'middle' | 'small'
  columnResizable?: boolean
  minColumnWidth?: number
  maxColumnWidth?: number
  enableCache?: boolean
  cacheKey?: string
  autoScrollY?: boolean
  minScrollY?: number
  showIndexColumn?: boolean
  emptyCellText?: string
  columnDisabledKeys?: string[] | number[] | symbol[]
  /** 是否开启分页（默认 true；无分页树表请传 false） */
  showPagination?: boolean
  /** 分页覆盖配置 */
  pagination?: Partial<TablePaginationProps>
  queryOnMounted?: boolean
  /** 表格额外属性透传（将被传给内部 ProTableCard 的 a-table） */
  tableProps?: Omit<Partial<TableProps>, 'columns' | 'dataSource' | 'loading' | 'pagination' | 'size'> & { class?: any }
  /** 表格装饰开关：条纹与斑马 */
  striped?: boolean
  zebra?: boolean
  stripedClass?: string
  zebraRowClassName?: string
  /** 是否开启行选择 */
  enableRowSelection?: boolean
  rowSelectionProps?: Partial<TableRowSelection>
}

const props = withDefaults(defineProps<Props>(), {
  title: '',
  queryParams: () => ({}),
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
  showPagination: true,
  pagination: undefined,
  queryOnMounted: true,
  tableProps: () => ({}),
  striped: false,
  zebra: false,
  stripedClass: 'ant-table-striped',
  zebraRowClassName: 'table-striped',
  enableRowSelection: false,
  rowSelectionProps: () => ({}),
})

const emit = defineEmits<{
  (e: 'selectionChange', selectedRowKeys: any[], selectedRows: any[]): void
}>()

const queryFormRef = ref<InstanceType<typeof QueryFormCard> | null>(null)
const queryParams = reactive<Record<string, any>>({})

function initLocalQueryParams() {
  for (const item of props.formSchema) {
    if (!(item.name in queryParams))
      queryParams[item.name] = undefined
  }
  Object.assign(queryParams, props.queryParams || {})
}
initLocalQueryParams()

watch(
  () => props.queryParams,
  (val) => {
    Object.assign(queryParams, val || {})
  },
  { deep: true },
)

const tableRef = ref<InstanceType<typeof ProTableCard> | null>(null)

function initQuery() {
  tableRef.value?.initQuery()
}

function refresh() {
  tableRef.value?.refresh()
}

function handleFormSubmit(params?: Record<string, any>) {
  // 清空旧的 rangeFields 残留并合并最新提交参数
  for (const item of props.formSchema) {
    if (item.type === 'daterange' && item.rangeFields?.length === 2) {
      delete queryParams[item.rangeFields[0]]
      delete queryParams[item.rangeFields[1]]
    }
  }
  Object.assign(queryParams, params || {})
  tableRef.value?.initQuery()
}

function handleFormReset() {
  tableRef.value?.initQuery()
}

function resetQuery() {
  queryFormRef.value?.reset()
  tableRef.value?.initQuery()
}

function handleSelectionChange(selectedRowKeys: any[], selectedRows: any[]) {
  emit('selectionChange', selectedRowKeys, selectedRows)
}

const state = computed(() => tableRef.value?.state)

defineExpose({ initQuery, resetQuery, refresh, queryParams, state })

const slots = useSlots()
const hasFormAdvancedExtra = computed(() => !!slots['form-advanced-extra'])
</script>

<template>
  <div>
    <!-- 查询条件卡片 -->
    <QueryFormCard
      ref="queryFormRef"
      :form-schema="props.formSchema"
      :model-value="queryParams"
      @update:model-value="(v) => Object.assign(queryParams, v || {})"
      @submit="handleFormSubmit"
      @reset="handleFormReset"
    >
      <template #form-extra="{ queryParams: qp, setParam }">
        <slot name="form-extra" :query-params="qp" :set-param="setParam" />
      </template>
      <template v-if="hasFormAdvancedExtra" #form-advanced-extra="{ queryParams: qp, setParam }">
        <slot name="form-advanced-extra" :query-params="qp" :set-param="setParam" />
      </template>
      <template #query-actions="{ queryParams: qp }">
        <slot name="query-actions" :query-params="qp" />
      </template>
    </QueryFormCard>

    <!-- 通用表格卡片 -->
    <ProTableCard
      ref="tableRef"
      :title="props.title"
      :columns="props.columns"
      :query-params="queryParams"
      :query-api="props.queryApi"
      :after-query="props.afterQuery"
      :show-refresh="props.showRefresh"
      :show-density="props.showDensity"
      :show-column-setting="props.showColumnSetting"
      :default-size="props.defaultSize"
      :column-resizable="props.columnResizable"
      :min-column-width="props.minColumnWidth"
      :max-column-width="props.maxColumnWidth"
      :enable-cache="props.enableCache"
      :cache-key="props.cacheKey"
      :auto-scroll-y="props.autoScrollY"
      :min-scroll-y="props.minScrollY"
      :show-index-column="props.showIndexColumn"
      :empty-cell-text="props.emptyCellText"
      :column-disabled-keys="props.columnDisabledKeys"
      :show-pagination="props.showPagination"
      :pagination="props.pagination"
      :query-on-mounted="props.queryOnMounted"
      :table-props="props.tableProps"
      :striped="props.striped"
      :zebra="props.zebra"
      :striped-class="props.stripedClass"
      :zebra-row-class-name="props.zebraRowClassName"
      :enable-row-selection="props.enableRowSelection"
      :row-selection-props="props.rowSelectionProps"
      @selection-change="handleSelectionChange"
    >
      <template #extra>
        <slot name="table-extra" />
      </template>
      <template #bodyCell="{ column, record, index }">
        <slot name="bodyCell" :column="column" :record="record" :index="index" />
      </template>
    </ProTableCard>
  </div>
</template>

<style scoped>
/* 保持样式轻量，遵循全局主题 */
</style>
