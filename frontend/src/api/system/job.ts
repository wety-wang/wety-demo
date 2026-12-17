import type { UniversalCodeDTO } from '~@/api/constant'
import type { PageQuery, PageResult } from '~@/utils/pagination'

export interface SysJobVO {
  code: string
  jobName: string
  jobGroup: string
  beanName: string
  methodName: string
  methodParams?: string
  cronExpression: string
  status: number
  concurrent: number
  remark?: string
  updateTime?: string
}

export interface SysJobLogVO {
  code: string
  jobCode: string
  jobName: string
  beanName: string
  methodName: string
  methodParams?: string
  status: number
  durationMs: number
  errorMessage?: string
  startTime: string
  endTime: string
}

export interface JobHandlerOptionVO {
  beanName: string
  methodName: string
  description: string
}

export interface SysJobPageQueryDTO extends PageQuery {
  jobName?: string
  jobGroup?: string
  status?: number
}

export interface SysJobLogPageQueryDTO extends PageQuery {
  jobCode?: string
  status?: number
}

export interface SysJobAddDTO {
  jobName: string
  jobGroup?: string
  beanName: string
  methodName: string
  methodParams?: string
  cronExpression: string
  status?: number
  concurrent?: number
  remark?: string
}

export interface SysJobUpdateDTO {
  code: string
  jobName: string
  jobGroup?: string
  beanName: string
  methodName: string
  methodParams?: string
  cronExpression: string
  concurrent?: number
  remark?: string
}

export interface SysJobStatusUpdateDTO {
  code: string
  status: number
}

export async function listJobPageable(params: SysJobPageQueryDTO) {
  return usePost<PageResult<SysJobVO>>('/bac/system/job/listPageable', params)
}

export async function listJobHandlers() {
  return useGet<JobHandlerOptionVO[]>('/bac/system/job/handlers')
}

export async function addJob(data: SysJobAddDTO) {
  return usePost<string>('/bac/system/job/add', data)
}

export async function updateJob(data: SysJobUpdateDTO) {
  return usePost<string>('/bac/system/job/update', data)
}

export async function deleteJob(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/job/delete', data)
}

export async function updateJobStatus(data: SysJobStatusUpdateDTO) {
  return usePost<string>('/bac/system/job/updateStatus', data)
}

export async function runJobOnce(data: UniversalCodeDTO) {
  return usePost<string>('/bac/system/job/runOnce', data)
}

export async function listJobLogPageable(params: SysJobLogPageQueryDTO) {
  return usePost<PageResult<SysJobLogVO>>('/bac/system/job/log/listPageable', params)
}
