import type { RouteLocationNormalizedLoaded, RouteRecordRaw } from 'vue-router'

const currentRouteTitle = ref<string>()

/**
 * 根据当前路由标题与系统名称同步浏览器标签页标题
 */
export function syncDocumentTitle(siteTitle?: string) {
  const pageTitle = currentRouteTitle.value
  const resolvedSiteTitle = siteTitle?.trim() || import.meta.env.VITE_GLOB_APP_TITLE || 'Wety Admin'
  const fullTitle = pageTitle ? `${pageTitle} - ${resolvedSiteTitle}` : resolvedSiteTitle
  if (typeof document !== 'undefined')
    document.title = fullTitle
}

export function useMetaTitle(route: RouteRecordRaw | RouteLocationNormalizedLoaded) {
  const { title } = route.meta ?? {}
  currentRouteTitle.value = typeof title === 'string' && title.trim() ? title.trim() : undefined
  const appStore = useAppStore()
  syncDocumentTitle(appStore.layoutSetting.title)
}
