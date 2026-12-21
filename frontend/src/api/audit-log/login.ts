import type { PageQuery, PageResult } from '~@/utils/pagination'
import { downloadBlobPost } from '~@/utils/download'

export interface LoginLogInfoVO {
  id?: number
  accountCode?: string
  accountLoginName?: string
  accountName?: string
  deptCode?: string
  deptName?: string
  operationTime?: string
  result?: string
  description?: string
  lastOperationTime?: string
  clientIp?: string
  loginLocation?: string
  logoutTime?: string
  userAgent?: string
}

export interface LoginLogPageQuery extends PageQuery {
  accountLoginName?: string
  accountName?: string
  result?: string
  clientIp?: string
}

export async function listLoginLogPageable(params: LoginLogPageQuery) {
  return usePost<PageResult<LoginLogInfoVO>>('/bac/log/loginLog/listPageable', params)
}

export async function exportLoginLogs(params: Partial<LoginLogPageQuery>) {
  return downloadBlobPost('/bac/log/loginLog/export', params, '登录日志.xlsx')
}
