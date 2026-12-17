import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'

/**
 * 字典类型分页查询 DTO
 */
export interface SysDictTypePageQueryDTO extends PageQuery {
  /** 字典类型编码模糊搜索 */
  dictType?: string
  /** 字典类型名称模糊搜索 */
  dictName?: string
  /** 状态：1-启用，0-停用 */
  status?: number
}

/**
 * 字典类型 VO
 */
export interface SysDictTypeVO {
  /** 业务唯一编码 */
  code: string
  /** 字典类型编码 */
  dictType: string
  /** 字典类型名称 */
  dictName: string
  /** 状态：1-启用，0-停用 */
  status: number
  /** 备注 */
  remark?: string
  /** 创建时间 */
  createTime?: string
  /** 更新时间 */
  updateTime?: string
}

/**
 * 新增字典类型 DTO
 */
export interface SysDictTypeAddDTO {
  /** 字典类型编码 */
  dictType: string
  /** 字典类型名称 */
  dictName: string
  /** 状态：1-启用，0-停用 */
  status?: number
  /** 备注 */
  remark?: string
}

/**
 * 修改字典类型 DTO
 */
export interface SysDictTypeUpdateDTO {
  /** 业务唯一编码 */
  code: string
  /** 字典类型编码 */
  dictType: string
  /** 字典类型名称 */
  dictName: string
  /** 状态：1-启用，0-停用 */
  status?: number
  /** 备注 */
  remark?: string
}

/**
 * 字典项分页查询 DTO
 */
export interface SysDictItemPageQueryDTO extends PageQuery {
  /** 所属字典类型编码 */
  dictType?: string
  /** 字典项标签模糊搜索 */
  itemLabel?: string
  /** 字典项值模糊搜索 */
  itemValue?: string
  /** 状态：1-启用，0-停用 */
  status?: number
}

/**
 * 字典项 VO
 */
export interface SysDictItemVO {
  /** 业务唯一编码 */
  code: string
  /** 所属字典类型编码 */
  dictType: string
  /** 字典项展示标签 */
  itemLabel: string
  /** 字典项值 */
  itemValue: string
  /** 排序号 */
  sortOrder?: number
  /** 状态：1-启用，0-停用 */
  status: number
  /** 前端标签样式 */
  tagType?: string
  /** 备注 */
  remark?: string
  /** 创建时间 */
  createTime?: string
}

/**
 * 新增字典项 DTO
 */
export interface SysDictItemAddDTO {
  /** 所属字典类型编码 */
  dictType: string
  /** 字典项展示标签 */
  itemLabel: string
  /** 字典项值 */
  itemValue: string
  /** 排序号 */
  sortOrder?: number
  /** 状态：1-启用，0-停用 */
  status?: number
  /** 前端标签样式 */
  tagType?: string
  /** 备注 */
  remark?: string
}

/**
 * 修改字典项 DTO
 */
export interface SysDictItemUpdateDTO {
  /** 业务唯一编码 */
  code: string
  /** 所属字典类型编码 */
  dictType?: string
  /** 字典项展示标签 */
  itemLabel: string
  /** 字典项值 */
  itemValue: string
  /** 排序号 */
  sortOrder?: number
  /** 状态：1-启用，0-停用 */
  status?: number
  /** 前端标签样式 */
  tagType?: string
  /** 备注 */
  remark?: string
}

/**
 * 分页查询字典类型
 */
export async function listDictTypePageable(params: SysDictTypePageQueryDTO) {
  return usePost<PageResult<SysDictTypeVO>>('/bac/system/dict/type/listPageable', params)
}

/**
 * 新增字典类型
 */
export async function addDictType(data: SysDictTypeAddDTO) {
  return usePost<string>('/bac/system/dict/type/add', data)
}

/**
 * 修改字典类型
 */
export async function updateDictType(data: SysDictTypeUpdateDTO) {
  return usePost<string>('/bac/system/dict/type/update', data)
}

/**
 * 删除字典类型
 */
export async function deleteDictType(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/dict/type/delete', data)
}

/**
 * 分页查询字典项
 */
export async function listDictItemPageable(params: SysDictItemPageQueryDTO) {
  return usePost<PageResult<SysDictItemVO>>('/bac/system/dict/item/listPageable', params)
}

/**
 * 新增字典项
 */
export async function addDictItem(data: SysDictItemAddDTO) {
  return usePost<string>('/bac/system/dict/item/add', data)
}

/**
 * 修改字典项
 */
export async function updateDictItem(data: SysDictItemUpdateDTO) {
  return usePost<string>('/bac/system/dict/item/update', data)
}

/**
 * 删除字典项
 */
export async function deleteDictItem(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/dict/item/delete', data)
}

/**
 * 按字典类型查询启用的字典项列表
 */
export async function listDictItemsByType(dictType: string) {
  return useGet<SysDictItemVO[]>('/bac/system/dict/item/listByType', { dictType })
}
