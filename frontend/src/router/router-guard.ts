import { setRouteEmitter } from '~@/utils/route-listener'
import { useMetaTitle } from '~/composables/meta-title'
import router from '~/router'

const allowList = ['/login', '/error', '/401', '/404', '/403']
const loginPath = '/login'

router.beforeEach(async (to, _, next) => {
  setRouteEmitter(to)
  const userStore = useUserStore()
  const token = useAuthorization()
  if (!token.value) {
    // 如果 token 不存在就跳转到登录页面
    if (!allowList.includes(to.path) && !to.path.startsWith('/redirect')) {
      next({
        path: loginPath,
        query: {
          redirect: encodeURIComponent(to.fullPath),
        },
      })
      return
    }
  }
  else {
    if (!userStore.userInfo && !allowList.includes(to.path) && !to.path.startsWith('/redirect')) {
      try {
        // 获取用户信息
        await userStore.getUserInfo()
        // 获取路由菜单的信息
        const currentRoute = await userStore.generateDynamicRoutes()
        router.addRoute(currentRoute)
        next({
          ...to,
          replace: true,
        })
        return
      }
      catch {
        // 无论是 HTTP 401、业务码 401 还是网络异常，均清理会话状态并重定向登录页，防止越过守卫放行
        userStore.resetAuthState()
        next({
          path: loginPath,
          query: {
            redirect: encodeURIComponent(to.fullPath),
          },
          replace: true,
        })
        return
      }
    }
    else {
      // 如果当前是登录页面就跳转到首页
      if (to.path === loginPath) {
        next({
          path: '/',
        })
        return
      }
    }
  }
  next()
})

router.afterEach((to) => {
  useMetaTitle(to)
  useLoadingCheck()
  useScrollToTop()
})
