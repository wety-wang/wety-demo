import { message } from 'ant-design-vue'
import { requestInstance } from './request'

/**
 * Excel 导入单行错误明细
 */
export interface ExcelImportRowErrorVO {
  rowIndex: number
  message: string
}

/**
 * Excel 导入汇总结果
 */
export interface ExcelImportResultVO {
  totalCount: number
  successCount: number
  failCount: number
  errors: ExcelImportRowErrorVO[]
}

/**
 * 发起 POST 请求下载二进制文件流，自动处理错误 JSON 与文件名解析。
 */
export async function downloadBlobPost(url: string, data?: Record<string, any>, fallbackFileName = 'export.xlsx') {
  const blob: Blob = await requestInstance.request({
    url,
    method: 'POST',
    data: data ?? {},
    responseType: 'blob',
  })

  if (blob instanceof Blob && blob.type.includes('application/json')) {
    const text = await blob.text()
    try {
      const json = JSON.parse(text)
      const errMsg = json?.message || '文件下载失败'
      message.error(errMsg)
      throw new Error(errMsg)
    }
    catch (err: any) {
      if (err instanceof SyntaxError) {
        message.error('文件下载失败')
      }
      throw err
    }
  }

  const downloadUrl = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = downloadUrl
  link.download = fallbackFileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(downloadUrl)
}
