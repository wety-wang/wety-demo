import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'

/**
 * 在线会话分页查询 DTO
 */
export interface OnlineSessionPageQueryDTO extends PageQuery {
  loginName?: string
  userName?: string
  loginIp?: string
}

/**
 * 在线会话信息 VO
 */
export interface OnlineSessionVO {
  code: string
  accountCode: string
  loginName?: string
  userName?: string
  maskedToken?: string
  loginIp?: string
  browser?: string
  os?: string
  loginTime?: string
  updateTime?: string
  expireTime?: string
  current?: boolean
}

/**
 * 分页查询在线会话
 */
export async function listOnlineSessionPageable(params: OnlineSessionPageQueryDTO) {
  return usePost<PageResult<OnlineSessionVO>>('/bac/system/online/listPageable', params)
}

/**
 * 强制下线指定在线会话
 */
export async function forceLogoutSession(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/online/forceLogout', data)
}
