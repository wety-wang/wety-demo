import type { MenuData } from '~@/layouts/basic-layout/typing'
import { logoutApi } from '~@/api/common/login'
import { getRouteMenusApi } from '~@/api/common/menu'
import { getUserInfoApi } from '~@/api/common/user'
import { useAccess } from '~@/composables/access'
import { useAccountName } from '~@/composables/account'
import router from '~@/router'
import { rootRoute } from '~@/router/constant'
import { generateFlatRoutes, generateRoutes, generateTreeRoutes } from '~@/router/generate-route'
import { DYNAMIC_LOAD_WAY, DynamicLoadEnum } from '~@/utils/constant'

export const useUserStore = defineStore('user', () => {
  const routerData = shallowRef()
  const menuData = shallowRef<MenuData>([])
  const userInfo = shallowRef<{
    id: number | string
    username: string
    nickname: string
    avatar: string
    email?: string
    phoneNumber?: string
    type?: string
    superAdmin?: number
    primaryDeptCode?: string
    primaryDeptName?: string
    roleNames?: string
    roleCodes?: string[]
    roles?: (string | number)[]
    allDataScope?: boolean
    assignableDataScopes?: number[]
    allowedDeptCodes?: string[]
  }>()
  const token = useAuthorization()
  const avatar = computed(() => userInfo.value?.avatar)
  const nickname = computed(() => userInfo.value?.nickname ?? userInfo.value?.username)
  const roles = computed(() => userInfo.value?.roles)
  const isSuperAdmin = computed(() => userInfo.value?.superAdmin === 1)

  const getMenuRoutes = async () => {
    // 后端菜单接口回退机制: 如果后端未提供菜单接口或请求失败，则回退到前端静态路由
    try {
      const data = await getRouteMenusApi()
      return generateTreeRoutes(data ?? [])
    }
    catch {
      const fallback = await generateRoutes()
      return {
        menuData: fallback.menuData,
        routeData: fallback.routeData,
      }
    }
  }

  const generateDynamicRoutes = async () => {
    const dynamicLoadWay = DYNAMIC_LOAD_WAY === DynamicLoadEnum.BACKEND ? getMenuRoutes : generateRoutes
    // 统一接收返回结构（包含 menuData、routeData）
    const { menuData: treeMenuData, routeData } = await dynamicLoadWay()

    // 根据权限码 access 进行过滤，避免父级菜单无可用子菜单时仍空壳展示
    const { hasAccess } = useAccess()
    const filterRoutesByAccess = (routes: any[]): any[] => {
      return routes
        .filter(route => !route.meta?.access || hasAccess(route.meta?.access))
        .map((route) => {
          if (!route.children?.length)
            return { ...route }
          const children = filterRoutesByAccess(route.children)
          const nextRoute = { ...route, children }
          if (nextRoute.redirect && children.length > 0 && !children.some(child => child.path === nextRoute.redirect))
            nextRoute.redirect = children[0].path
          return nextRoute
        })
        .filter(route => !route.children || route.children.length > 0)
    }
    const filterMenusByAccess = (menus: any[]): any[] => {
      return menus
        .filter(menu => !menu.access || hasAccess(menu.access))
        .map((menu) => {
          if (!menu.children?.length)
            return { ...menu }
          const children = filterMenusByAccess(menu.children)
          return { ...menu, children }
        })
        .filter(menu => !menu.children || menu.children.length > 0)
    }

    const filteredRoutes = filterRoutesByAccess(routeData)
    menuData.value = filterMenusByAccess(treeMenuData)

    routerData.value = {
      ...rootRoute,
      children: generateFlatRoutes(filteredRoutes),
    }
    return routerData.value
  }

  // 获取用户信息
  const getUserInfo = async () => {
    // 获取后端账户信息，并进行前端结构映射
    const data = await getUserInfoApi()
    userInfo.value = {
      id: data?.code,
      username: data?.loginName,
      nickname: data?.userName,
      avatar: '',
      email: data?.email,
      phoneNumber: data?.phoneNumber,
      type: data?.type,
      superAdmin: data?.superAdmin,
      primaryDeptCode: data?.primaryDeptCode,
      primaryDeptName: data?.primaryDeptName,
      roleNames: data?.roleNames,
      roleCodes: data?.roleCodes ?? [],
      roles: data?.permissionCodes ?? data?.roleCodes ?? [],
      allDataScope: data?.allDataScope,
      assignableDataScopes: data?.assignableDataScopes ?? [],
      allowedDeptCodes: data?.allowedDeptCodes ?? [],
    }
  }

  /**
   * 权限或角色变更后重新拉取当前账号信息并重建动态路由与侧边栏菜单
   */
  const refreshAuthPermissions = async () => {
    await getUserInfo()
    const dynamicRootName = routerData.value?.name
    if (dynamicRootName && router.hasRoute(dynamicRootName)) {
      router.removeRoute(dynamicRootName)
    }
    else if (rootRoute.name && router.hasRoute(rootRoute.name)) {
      router.removeRoute(rootRoute.name)
    }
    const currentRoute = await generateDynamicRoutes()
    router.addRoute(currentRoute)
  }

  /**
   * 彻底清空认证与权限状态（token、accountName、userInfo、菜单、多页签及已注册的动态路由）
   */
  const resetAuthState = () => {
    token.value = null
    const accountName = useAccountName()
    accountName.value = null
    userInfo.value = undefined
    menuData.value = []

    const multiTabStore = useMultiTab()
    multiTabStore.clear()
    const layoutMenuStore = useLayoutMenu()
    layoutMenuStore.clear()

    const dynamicRootName = routerData.value?.name
    if (dynamicRootName && router.hasRoute(dynamicRootName)) {
      router.removeRoute(dynamicRootName)
    }
    else if (rootRoute.name && router.hasRoute(rootRoute.name)) {
      router.removeRoute(rootRoute.name)
    }
    routerData.value = undefined
  }

  const logout = async () => {
    try {
      await logoutApi()
    }
    finally {
      resetAuthState()
    }
  }

  return {
    userInfo,
    roles,
    isSuperAdmin,
    getUserInfo,
    refreshAuthPermissions,
    resetAuthState,
    logout,
    routerData,
    menuData,
    generateDynamicRoutes,
    avatar,
    nickname,
  }
})
