import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'
import { downloadBlobPost } from '~@/utils/download'

/**
 * 文件资源分页查询 DTO
 */
export interface GeneralResourcePageQueryDTO extends PageQuery {
  original?: string
  storageType?: string
  extension?: string
}

/**
 * 文件资源 VO
 */
export interface GeneralResourceVO {
  code: string
  name: string
  uri: string
  original: string
  url: string
  storageType?: string
  fileSize?: number
  contentType?: string
  extension?: string
  createUser?: string
  createTime?: string
}

/**
 * 分页查询文件资源
 */
export async function listFilePageable(params: GeneralResourcePageQueryDTO) {
  return usePost<PageResult<GeneralResourceVO>>('/bac/system/file/listPageable', params)
}

/**
 * 上传文件
 */
export async function uploadResourceFile(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return usePost<GeneralResourceVO>('/bac/common/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/**
 * 文件管理专用上传文件（受按钮权限 103-04-03 控制）
 */
export async function uploadFileManageResource(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return usePost<GeneralResourceVO>('/bac/system/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/**
 * 删除文件资源
 */
export async function deleteFileResource(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/file/delete', data)
}

/**
 * 安全下载文件
 */
export async function downloadFileResource(code: string, originalFilename?: string) {
  return downloadBlobPost('/bac/common/file/download', { code }, originalFilename || code)
}
