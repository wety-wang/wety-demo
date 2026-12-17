import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'

export interface SysNoticeVO {
  code: string
  title: string
  noticeType: number
  content: string
  status: number
  publishTime?: string
  updateTime?: string
  read?: boolean
}

export interface SysNoticePageQueryDTO extends PageQuery {
  title?: string
  noticeType?: number
  status?: number
}

export interface SysNoticeAddDTO {
  title: string
  noticeType: number
  content: string
  publishNow?: boolean
}

export interface SysNoticeUpdateDTO {
  code: string
  title: string
  noticeType: number
  content: string
}

export interface SysNoticePublishDTO {
  code: string
  status: number
}

export interface UnreadCountVO {
  count: number
}

export async function listNoticePageable(params: SysNoticePageQueryDTO) {
  return usePost<PageResult<SysNoticeVO>>('/bac/system/notice/listPageable', params)
}

export async function addNotice(data: SysNoticeAddDTO) {
  return usePost<string>('/bac/system/notice/add', data)
}

export async function updateNotice(data: SysNoticeUpdateDTO) {
  return usePost<string>('/bac/system/notice/update', data)
}

export async function deleteNotice(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/notice/delete', data)
}

export async function publishNotice(data: SysNoticePublishDTO) {
  return usePost<string>('/bac/system/notice/publish', data)
}

export async function listMyNotices(params: PageQuery) {
  return usePost<PageResult<SysNoticeVO>>('/bac/common/notice/myList', params)
}

export async function getUnreadNoticeCount() {
  return useGet<UnreadCountVO>('/bac/common/notice/unreadCount')
}

export async function markNoticeRead(data: UniversalCodeDTO) {
  return usePost<string>('/bac/common/notice/markRead', data)
}

export async function markAllNoticesRead() {
  return usePost<string>('/bac/common/notice/markAllRead', {})
}
