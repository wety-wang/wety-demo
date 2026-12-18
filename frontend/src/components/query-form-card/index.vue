<script setup lang="ts">
import type { FormInstance } from 'ant-design-vue'
import type { FormItemSchema, FormOptionItem } from './schema'
// 通用查询条件组件：用于表格或其他数据查询场景
// 提供：
// - 响应式栅格与基础/高级查询字段渲染
// - 回车快捷查询、异步选项加载与日期范围自动拆分
// - 必填与规则校验、查询/重置按钮与插槽扩展
import { DownOutlined, UpOutlined } from '@ant-design/icons-vue'

interface Props {
  // 查询表单 schema
  formSchema: FormItemSchema[]
  // v-model 绑定的查询参数对象
  modelValue: Record<string, any>
  // 是否默认展开高级查询项
  defaultExpand?: boolean
  // 标签栅格（可选，默认 { span: 7 }）
  labelCol?: { span?: number, offset?: number, flex?: string | number }
}

const props = withDefaults(defineProps<Props>(), {
  defaultExpand: false,
  labelCol: () => ({ span: 7 }),
})

// 事件：提交查询、重置，以及 v-model
const emit = defineEmits<{
  (e: 'submit', params: Record<string, any>): void
  (e: 'reset', params: Record<string, any>): void
  (e: 'update:modelValue', params: Record<string, any>): void
}>()

// 展开/收起高级查询项
const expand = ref<boolean>(props.defaultExpand)
function expandChange() {
  expand.value = !expand.value
}

// 异步选项加载缓存与加载态
const asyncOptionsMap = ref<Record<string, FormOptionItem[]>>({})
const asyncLoadingMap = ref<Record<string, boolean>>({})

async function loadSchemaAsyncOptions() {
  const tasks = (props.formSchema || [])
    .filter(item => typeof item.loadOptions === 'function')
    .map(async (item) => {
      asyncLoadingMap.value = { ...asyncLoadingMap.value, [item.name]: true }
      try {
        const res = await item.loadOptions!()
        asyncOptionsMap.value = { ...asyncOptionsMap.value, [item.name]: Array.isArray(res) ? res : [] }
      }
      catch {
        // 异步选项加载失败时保留空选项，避免阻断其余条件查询
      }
      finally {
        asyncLoadingMap.value = { ...asyncLoadingMap.value, [item.name]: false }
      }
    })
  await Promise.all(tasks)
}

onMounted(() => {
  void loadSchemaAsyncOptions()
})

// 获取字段的最终选项 / 树数据
function resolveItemOptions(item: FormItemSchema): FormOptionItem[] {
  return asyncOptionsMap.value[item.name] ?? item.options ?? []
}

function resolveTreeData(item: FormItemSchema) {
  return item.componentProps?.treeData ?? asyncOptionsMap.value[item.name] ?? item.options ?? []
}

// 内部查询参数：使用外部 v-model 的对象引用，保持双向绑定
const queryParams = reactive<Record<string, any>>({})
Object.assign(queryParams, props.modelValue || {})

// 同步外部 v-model 变化（若父级替换对象）
watch(
  () => props.modelValue,
  (val) => {
    Object.assign(queryParams, val || {})
  },
  { deep: true },
)

// 计算字段是否显示
function isItemVisible(item: FormItemSchema): boolean {
  if (typeof item.hidden === 'function')
    return !item.hidden(queryParams)
  return !item.hidden
}

// 计算栅格属性：若显式传 span 则保持固定 span，否则使用响应式断点
function resolveColProps(item: FormItemSchema) {
  if (item.span !== undefined)
    return { span: item.span }
  return {
    xs: item.xs ?? 24,
    sm: item.sm ?? 12,
    md: item.md ?? 12,
    lg: item.lg ?? 8,
    xl: item.xl ?? 6,
  }
}

// 基础与高级字段集合
const basicFields = computed(() => (props.formSchema || []).filter(i => !i.advanced && isItemVisible(i)))
const advancedFields = computed(() => (props.formSchema || []).filter(i => !!i.advanced && isItemVisible(i)))

// 计算是否存在高级查询项：
// 1) 来自 schema 的高级字段（i.advanced 为真）
// 2) 来自插槽 form-advanced-extra（父组件可能追加高级自定义字段）
const slots = useSlots()
const hasAdvancedSchema = computed(() => (props.formSchema || []).some(i => !!(i as any)?.advanced))
const hasAdvancedSlot = computed(() => !!slots['form-advanced-extra'])
const hasAdvanced = computed(() => hasAdvancedSchema.value || hasAdvancedSlot.value)

// 表单引用：用于执行整表单校验与重置
const formRef = ref<FormInstance | null>(null)

// 供插槽与外部调用的便捷 setter
function setQueryParam(name: string, value: any) {
  queryParams[name] = value
  emit('update:modelValue', { ...queryParams })
}

// 查询：校验通过后规范化多选与日期范围参数并触发 submit
async function doSubmit() {
  try {
    await formRef.value?.validate()
    const normalized: Record<string, any> = { ...queryParams }
    const parentsMap: Record<string, Set<any>> = {}

    for (const item of (props.formSchema || [])) {
      const name = item.name
      if (item.type === 'select') {
        const isMultiple = item.componentProps?.mode === 'multiple'
        const val = normalized[name]
        if (isMultiple) {
          if (val == null)
            normalized[name] = []
          else if (!Array.isArray(val))
            normalized[name] = [val]
        }
      }
      else if (item.type === 'treeSelect') {
        const isMultiple = !!(item.componentProps?.multiple || item.componentProps?.treeCheckable)
        const val = normalized[name]
        if (!parentsMap[name]) {
          const parents = new Set<any>()
          const traverse = (nodes: any[]) => {
            if (!nodes)
              return
            for (const n of nodes) {
              if (n && Array.isArray(n.children) && n.children.length) {
                parents.add(n.value)
                traverse(n.children)
              }
            }
          }
          traverse(resolveTreeData(item))
          parentsMap[name] = parents
        }
        const parents = parentsMap[name]
        if (isMultiple) {
          const arr = val == null ? [] : (Array.isArray(val) ? val : [val])
          const isLabelInValue = !!item.componentProps?.labelInValue
          if (item.valueStrategy !== 'all') {
            normalized[name] = isLabelInValue
              ? arr.filter((it: any) => !parents.has(it?.value))
              : arr.filter((v: any) => !parents.has(v))
          }
          else {
            normalized[name] = arr
          }
        }
      }
      else if (item.type === 'daterange' && item.rangeFields?.length === 2) {
        const [startKey, endKey] = item.rangeFields
        const rangeVal = normalized[name]
        normalized[startKey] = Array.isArray(rangeVal) ? rangeVal[0] : undefined
        normalized[endKey] = Array.isArray(rangeVal) ? rangeVal[1] : undefined
        delete normalized[name]
      }
    }

    emit('submit', normalized)
  }
  catch {
    // 校验失败时不触发
  }
}

// 重置：清空 schema 内字段（含拆分后的 rangeFields）并重置校验，再触发 reset 事件
function doReset() {
  for (const item of props.formSchema) {
    queryParams[item.name] = undefined
    if (item.rangeFields?.length === 2) {
      queryParams[item.rangeFields[0]] = undefined
      queryParams[item.rangeFields[1]] = undefined
    }
  }
  formRef.value?.resetFields()
  emit('update:modelValue', { ...queryParams })
  emit('reset', { ...queryParams })
}

// 暴露能力：供父组件直接控制
defineExpose({
  validate: () => formRef.value?.validate(),
  reset: () => doReset(),
  reloadOptions: loadSchemaAsyncOptions,
  setParam: setQueryParam,
  queryParams,
})

// Select：支持通过 componentProps.searchFields 指定匹配字段，默认 ['label']
function defaultSelectFilterOption(input: string, option: any, fields?: string[]) {
  if (includesByFields(input, option, fields))
    return true
  const text = (`${option?.title ?? ''}`).toLowerCase()
  return text.includes((input ?? '').toLowerCase())
}

// TreeSelect：支持通过 componentProps.searchFields 指定匹配字段，默认 ['label']
function defaultTreeFilterNode(input: string, treeNode: any, fields?: string[], fieldNames?: { label?: string, value?: string, children?: string }) {
  const normalizedFields = (fields && fields.length ? fields : ['label']).map(f =>
    f === 'label' ? (fieldNames?.label ?? 'title') : f,
  )
  if (includesByFields(input, treeNode, normalizedFields))
    return true
  const text = (`${treeNode?.title ?? ''}`).toLowerCase()
  return text.includes((input ?? '').toLowerCase())
}

// 通用：按给定字段数组进行大小写不敏感匹配
function includesByFields(input: string, obj: any, fields?: string[]) {
  const keywords = (input ?? '').toLowerCase()
  const keys = (fields && fields.length ? fields : ['label'])
  for (const key of keys) {
    const val = obj?.[key]
    if (val != null && String(val).toLowerCase().includes(keywords))
      return true
  }
  return false
}

// 基础区与高级区共用渲染配置，避免模板重复维护两套控件逻辑
const formSections = computed(() => [
  { key: 'basic', fields: basicFields.value, visible: true },
  { key: 'advanced', fields: advancedFields.value, visible: hasAdvanced.value && expand.value },
])
</script>

<template>
  <a-card mb-4>
    <a-form ref="formRef" :label-col="props.labelCol" :model="queryParams">
      <template v-for="section in formSections" :key="section.key">
        <a-row v-if="section.visible" :gutter="[15, 0]">
          <template v-for="item in section.fields" :key="item.name">
            <a-col v-bind="resolveColProps(item)">
              <a-form-item
                :name="item.name"
                :label="item.label"
                :rules="item.rules ?? (item.required ? [{ required: true, message: `${item.label}为必填项` }] : undefined)"
              >
                <!-- 输入框（支持回车直接查询） -->
                <a-input
                  v-if="(item.type ?? 'input') === 'input'"
                  v-model:value="queryParams[item.name]"
                  :placeholder="item.placeholder ?? (`请输入${item.label}`)"
                  allow-clear
                  v-bind="item.componentProps || {}"
                  @press-enter="doSubmit"
                />
                <!-- 下拉选择 -->
                <a-select
                  v-else-if="item.type === 'select'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :options="resolveItemOptions(item)"
                  :loading="asyncLoadingMap[item.name]"
                  :placeholder="item.placeholder ?? (`请选择${item.label}`)"
                  allow-clear
                  :show-search="item.componentProps?.showSearch ?? true"
                  :filter-option="item.componentProps?.filterOption ?? ((input: string, option: any) => defaultSelectFilterOption(input, option, item.componentProps?.searchFields))"
                  v-bind="item.componentProps || {}"
                />
                <!-- 树形下拉选择 -->
                <a-tree-select
                  v-else-if="item.type === 'treeSelect'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :tree-data="resolveTreeData(item)"
                  :loading="asyncLoadingMap[item.name]"
                  :placeholder="item.placeholder ?? (`请选择${item.label}`)"
                  allow-clear
                  :show-search="item.componentProps?.showSearch ?? true"
                  :filter-tree-node="item.componentProps?.filterTreeNode ?? ((input: string, node: any) => defaultTreeFilterNode(input, node, item.componentProps?.searchFields, item.componentProps?.fieldNames))"
                  v-bind="item.componentProps || {}"
                />
                <!-- 单选 -->
                <a-radio-group
                  v-else-if="item.type === 'radio'"
                  v-model:value="queryParams[item.name]"
                  v-bind="item.componentProps || {}"
                >
                  <a-radio v-for="opt in resolveItemOptions(item)" :key="opt.value" :value="opt.value">
                    {{ opt.label }}
                  </a-radio>
                </a-radio-group>
                <!-- 多选（复选框组） -->
                <a-checkbox-group
                  v-else-if="item.type === 'checkbox'"
                  v-model:value="queryParams[item.name]"
                  :options="resolveItemOptions(item)"
                  v-bind="item.componentProps || {}"
                />
                <!-- 日期选择 -->
                <a-date-picker
                  v-else-if="item.type === 'date'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :placeholder="item.placeholder ?? (`请选择${item.label}`)"
                  :value-format="item.componentProps?.valueFormat ?? 'YYYY-MM-DD'"
                  v-bind="item.componentProps || {}"
                />
                <!-- 日期范围选择 -->
                <a-range-picker
                  v-else-if="item.type === 'daterange'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :value-format="item.componentProps?.valueFormat ?? 'YYYY-MM-DD'"
                  v-bind="item.componentProps || {}"
                />
                <!-- 日期时间选择 -->
                <a-date-picker
                  v-else-if="item.type === 'datetime'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :placeholder="item.placeholder ?? (`请选择${item.label}`)"
                  :show-time="item.componentProps?.showTime ?? true"
                  :value-format="item.componentProps?.valueFormat ?? 'YYYY-MM-DD HH:mm:ss'"
                  v-bind="item.componentProps || {}"
                />
                <!-- 时间选择 -->
                <a-time-picker
                  v-else-if="item.type === 'time'"
                  v-model:value="queryParams[item.name]"
                  class="w-full"
                  :placeholder="item.placeholder ?? (`请选择${item.label}`)"
                  :value-format="item.componentProps?.valueFormat ?? 'HH:mm:ss'"
                  v-bind="item.componentProps || {}"
                />
              </a-form-item>
            </a-col>
          </template>
          <!-- 自定义表单字段插槽 -->
          <slot v-if="section.key === 'basic'" name="form-extra" :query-params="queryParams" :set-param="setQueryParam" />
          <slot v-else name="form-advanced-extra" :query-params="queryParams" :set-param="setQueryParam" />
        </a-row>
      </template>

      <!-- 查询操作按钮 -->
      <a-row :span="24" style="text-align: right">
        <a-col :span="24">
          <a-space flex justify-end w-full>
            <!-- 当不存在高级字段与高级插槽时，不显示展开/收起按钮 -->
            <a-button v-if="hasAdvanced" type="link" @click="expandChange">
              {{ expand ? '收起' : '展开' }}
              <UpOutlined v-if="expand" />
              <DownOutlined v-else />
            </a-button>
            <a-button type="primary" @click="doSubmit">
              查询
            </a-button>
            <a-button @click="doReset">
              重置
            </a-button>
            <!-- 查询操作扩展插槽 -->
            <slot name="query-actions" :query-params="queryParams" />
          </a-space>
        </a-col>
      </a-row>
    </a-form>
  </a-card>
</template>

<style scoped>
/* 轻量样式占位，可根据全局主题调整 */
</style>
