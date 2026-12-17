import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'

/** 系统参数类型 */
export type SysConfigType = 'STRING' | 'NUMBER' | 'BOOLEAN' | 'JSON'

/**
 * 系统参数分页查询 DTO
 */
export interface SysConfigPageQueryDTO extends PageQuery {
  /** 参数键名模糊搜索 */
  configKey?: string
  /** 参数名称模糊搜索 */
  configName?: string
  /** 参数类型筛选 */
  configType?: SysConfigType | string
  /** 是否系统内置：1-是，0-否 */
  builtIn?: number
}

/**
 * 系统参数 VO
 */
export interface SysConfigVO {
  /** 业务唯一编码 */
  code: string
  /** 参数键名 */
  configKey: string
  /** 参数名称 */
  configName: string
  /** 参数键值 */
  configValue: string
  /** 参数类型：STRING/NUMBER/BOOLEAN/JSON */
  configType: SysConfigType | string
  /** 是否系统内置：1-是，0-否 */
  builtIn: number
  /** 备注 */
  remark?: string
  /** 创建时间 */
  createTime?: string
  /** 更新时间 */
  updateTime?: string
}

/**
 * 新增系统参数 DTO
 */
export interface SysConfigAddDTO {
  /** 参数键名 */
  configKey: string
  /** 参数名称 */
  configName: string
  /** 参数键值 */
  configValue: string
  /** 参数类型 */
  configType?: SysConfigType | string
  /** 是否系统内置：1-是，0-否 */
  builtIn?: number
  /** 备注 */
  remark?: string
}

/**
 * 修改系统参数 DTO
 */
export interface SysConfigUpdateDTO {
  /** 业务唯一编码 */
  code: string
  /** 参数键名 */
  configKey: string
  /** 参数名称 */
  configName: string
  /** 参数键值 */
  configValue: string
  /** 参数类型 */
  configType?: SysConfigType | string
  /** 是否系统内置：1-是，0-否 */
  builtIn?: number
  /** 备注 */
  remark?: string
}

/**
 * 分页查询系统参数
 */
export async function listSysConfigPageable(params: SysConfigPageQueryDTO) {
  return usePost<PageResult<SysConfigVO>>('/bac/system/config/listPageable', params)
}

/**
 * 新增系统参数
 */
export async function addSysConfig(data: SysConfigAddDTO) {
  return usePost<string>('/bac/system/config/add', data)
}

/**
 * 修改系统参数
 */
export async function updateSysConfig(data: SysConfigUpdateDTO) {
  return usePost<string>('/bac/system/config/update', data)
}

/**
 * 删除系统参数
 */
export async function deleteSysConfig(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/config/delete', data)
}

/**
 * 按参数键名获取系统参数
 */
export async function getSysConfigByKey(configKey: string) {
  return useGet<SysConfigVO>('/bac/system/config/getByKey', { configKey })
}
