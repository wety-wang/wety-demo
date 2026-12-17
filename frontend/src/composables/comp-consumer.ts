import type { VNode } from 'vue'
import type { RouteLocationNormalizedLoaded } from 'vue-router'

export function useCompConsumer() {
  const currentRoute = useRoute()

  const getComp = (component: VNode, targetRoute?: RouteLocationNormalizedLoaded): VNode => {
    const routeName = (targetRoute?.name ?? currentRoute.name) as string | undefined
    if (!component || !routeName)
      return component

    // 直接在组件定义上同步路由 name 供 KeepAlive :include 匹配，避免复用已挂载的旧 VNode 实例
    const compType = component.type as Record<string, any> | undefined
    if (compType && typeof compType === 'object' && compType.name !== routeName)
      compType.name = routeName

    return component
  }

  return {
    getComp,
  }
}
