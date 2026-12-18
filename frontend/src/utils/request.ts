import type { AxiosError, AxiosInstance, AxiosRequestConfig, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { Modal } from 'ant-design-vue'
import axios from 'axios'
import { ContentTypeEnum, RequestEnum } from '~#/http-enum'
import { STORAGE_AUTHORIZE_KEY, useAuthorization } from '~/composables/authorization'
import router from '~/router'
import { AxiosLoading } from './loading'

export interface ResponseBody<T = any> {
  code: string
  data?: T
  message?: string
  duration?: number
}

export interface RequestConfigExtra {
  token?: boolean
  loading?: boolean
}

const instance: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API ?? '/',
  timeout: 60000,
  headers: { 'Content-Type': ContentTypeEnum.JSON },
})

export { instance as requestInstance }

const axiosLoading = new AxiosLoading()

/** 401/互踢弹窗互斥锁，防止并发请求或 SSE 与请求同时触发重复弹窗 */
let isRedirectingToLogin = false

export function handleUnauthorized(errorMsg?: string) {
  const userStore = useUserStore()
  const token = useAuthorization()
  token.value = null

  const currentRoute = router.currentRoute.value
  if (currentRoute.path === '/login') {
    userStore.resetAuthState()
    isRedirectingToLogin = false
    return
  }

  if (isRedirectingToLogin)
    return

  isRedirectingToLogin = true
  const redirectParam = currentRoute.query?.redirect as string | undefined
  const targetRedirect = redirectParam || encodeURIComponent(currentRoute.fullPath)

  const finishAndRedirect = () => {
    userStore.resetAuthState()
    if (router.currentRoute.value.path === '/login') {
      isRedirectingToLogin = false
      return Promise.resolve()
    }
    return router
      .replace({
        path: '/login',
        query: targetRedirect ? { redirect: targetRedirect } : undefined,
      })
      .finally(() => {
        setTimeout(() => {
          isRedirectingToLogin = false
        }, 300)
      })
  }

  const modal = useModal() ?? Modal
  if (!modal?.warning) {
    void finishAndRedirect()
    return
  }

  modal.warning({
    title: '登录失效提示',
    content: errorMsg || '登录状态已失效，请重新登录',
    okText: '确认',
    centered: true,
    keyboard: false,
    maskClosable: false,
    closable: false,
    onOk: () => finishAndRedirect(),
    onCancel: () => finishAndRedirect(),
  })
}

async function requestHandler(config: InternalAxiosRequestConfig & RequestConfigExtra): Promise<InternalAxiosRequestConfig> {
  const token = useAuthorization()

  if (token.value && config.token !== false) {
    const authHeader = token.value.startsWith('Bearer ') ? token.value : `Bearer ${token.value}`
    config.headers.set(STORAGE_AUTHORIZE_KEY, authHeader)
  }

  // 将 Accept-Language 固定为中文，避免浏览器或应用内切换影响后端行为
  config.headers.set('Accept-Language', 'zh-CN')

  if (config.loading)
    axiosLoading.addLoading()
  return config
}

function responseHandler(response: AxiosResponse): any {
  const res = response.data as ResponseBody

  if (res && typeof res === 'object' && 'code' in res) {
    const businessCode = String((res as any).code)
    if (businessCode !== '200') {
      const businessMsg = (res as any).message || (res as any).msg || '服务错误'

      if (businessCode === '401') {
        handleUnauthorized(businessMsg)
      }
      else {
        const notification = useNotification()
        notification?.error({
          message: businessCode,
          description: businessMsg,
          duration: 3,
        })
      }

      return Promise.reject(new Error(businessMsg))
    }
    return res.data
  }
  // 兜底：非统一结构（如图片/文件流），直接原样返回
  return res
}

function errorHandler(error: AxiosError): Promise<any> {
  const notification = useNotification()
  let errorMsg = '网络请求异常，请稍后重试'

  if (error.response) {
    const { data, status, statusText } = error.response as AxiosResponse<ResponseBody>
    errorMsg = data?.message || (data as any)?.msg || statusText || `请求错误(${status})`

    if (status === 401) {
      handleUnauthorized(errorMsg)
    }
    else if (status === 403) {
      notification?.error({
        message: '403',
        description: errorMsg,
        duration: 3,
      })
    }
    else if (status === 500) {
      notification?.error({
        message: '500',
        description: errorMsg,
        duration: 3,
      })
    }
    else {
      notification?.error({
        message: '服务错误',
        description: errorMsg,
        duration: 3,
      })
    }
  }
  else {
    const isTimeout = error.code === 'ECONNABORTED' || error.message?.toLowerCase().includes('timeout')
    const isOffline = typeof navigator !== 'undefined' && !navigator.onLine
    if (isTimeout)
      errorMsg = '请求超时，请稍后重试'
    else if (isOffline || error.message === 'Network Error')
      errorMsg = '网络异常，请检查网络连接'
    else
      errorMsg = error.message || errorMsg

    notification?.error({
      message: '网络异常',
      description: errorMsg,
      duration: 3,
    })
  }

  return Promise.reject(error instanceof Error ? error : new Error(errorMsg))
}

interface AxiosOptions<T> {
  url: string
  params?: T
  data?: T
}

instance.interceptors.request.use(requestHandler)
instance.interceptors.response.use(responseHandler, errorHandler)

function instancePromise<R = any, T = any>(options: AxiosOptions<T> & RequestConfigExtra): Promise<R> {
  const { loading } = options
  return new Promise((resolve, reject) => {
    instance.request(options).then((res) => {
      resolve(res as any)
    }).catch((e: Error | AxiosError) => {
      reject(e)
    }).finally(() => {
      if (loading) {
        axiosLoading.closeLoading()
      }
    })
  })
}

export function useGet<R = any, T = any>(url: string, params?: T, config?: AxiosRequestConfig & RequestConfigExtra): Promise<R> {
  const options = {
    url,
    params,
    method: RequestEnum.GET,
    ...config,
  }
  return instancePromise<R, T>(options)
}

export function usePost<R = any, T = any>(url: string, data?: T, config?: AxiosRequestConfig & RequestConfigExtra): Promise<R> {
  const options = {
    url,
    data,
    method: RequestEnum.POST,
    ...config,
  }
  return instancePromise<R, T>(options)
}

export function usePut<R = any, T = any>(url: string, data?: T, config?: AxiosRequestConfig & RequestConfigExtra): Promise<R> {
  const options = {
    url,
    data,
    method: RequestEnum.PUT,
    ...config,
  }
  return instancePromise<R, T>(options)
}

export function useDelete<R = any, T = any>(url: string, data?: T, config?: AxiosRequestConfig & RequestConfigExtra): Promise<R> {
  const options = {
    url,
    data,
    method: RequestEnum.DELETE,
    ...config,
  }
  return instancePromise<R, T>(options)
}
