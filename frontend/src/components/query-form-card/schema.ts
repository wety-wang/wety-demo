// 通用查询表单项 Schema 类型定义
// 说明：组件化抽象，用于各种查询场景（表格或非表格）
export interface FormOptionItem {
  label: string
  value: any
  children?: any[]
  [key: string]: any
}

export interface FormItemSchema {
  // 字段名，与查询参数键一致
  name: string
  // 标签文本
  label: string
  // 组件类型：支持多类输入组件
  // input：输入框；select：下拉选择；radio：单选；checkbox：多选；date：日期；daterange：日期范围；datetime：日期时间；time：时间；treeSelect：树形下拉选择
  type?: 'input' | 'select' | 'radio' | 'checkbox' | 'date' | 'daterange' | 'datetime' | 'time' | 'treeSelect'
  // 占位提示
  placeholder?: string
  // 固定栅格宽度（若设置则覆盖默认响应式断点）
  span?: number
  // 响应式栅格断点（未设置 span 时生效，默认 xs:24, sm:12, md:12, lg:8, xl:6）
  xs?: number
  sm?: number
  md?: number
  lg?: number
  xl?: number
  // 是否为高级字段（默认 false；展开时显示）
  advanced?: boolean
  // 是否隐藏该字段（支持函数联动）
  hidden?: boolean | ((queryParams: Record<string, any>) => boolean)
  // 组件额外属性（透传给具体的 a-* 组件）
  componentProps?: Record<string, any>
  // 选项配置：用于 select/radio/checkbox；对于 treeSelect，支持嵌套 children 形成树
  options?: FormOptionItem[]
  // 异步选项加载器：挂载时自动执行并填充选项（treeSelect 会映射为 treeData）
  loadOptions?: () => Promise<FormOptionItem[]>
  // 日期范围拆分字段（仅对 daterange 生效，如 ['startTime', 'endTime']）
  rangeFields?: [string, string]
  // 是否必填（简单必填校验）
  required?: boolean
  // 自定义校验规则（透传给 a-form-item）
  rules?: Array<Record<string, any>>
  // 值传递策略（仅对 treeSelect 生效）'leaf'：仅传递叶子节点值（默认）；'all'：传递所有选中节点（含父级）
  valueStrategy?: 'leaf' | 'all'
}
