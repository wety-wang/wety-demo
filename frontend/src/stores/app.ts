import type { ThemeConfig } from 'ant-design-vue/es/config-provider/context'
import type { PublicConfigVO } from '~@/api/common/login'
import type { AnimationNameValueType } from '~@/config/default-setting'
import type { ContentWidth, LayoutType, ThemeType } from '~@/layouts/basic-layout/typing'
import { theme as antdTheme } from 'ant-design-vue/es'
import { getPublicConfigApi } from '~@/api/common/login'
import { syncDocumentTitle } from '~@/composables/meta-title'
import defaultSetting from '~@/config/default-setting'

export interface LayoutSetting {
  title?: string
  logo?: string
  theme: ThemeType
  collapsed: boolean
  drawerVisible: boolean
  colorPrimary?: string
  layout?: LayoutType
  contentWidth?: ContentWidth
  fixedHeader?: boolean
  fixedSider?: boolean
  splitMenus?: boolean
  watermark?: boolean
  header?: boolean
  footer?: boolean
  menu?: boolean
  menuHeader?: boolean
  colorWeak?: boolean
  colorGray?: boolean
  multiTab?: boolean
  multiTabFixed?: boolean
  headerHeight?: number
  copyright?: string
  keepAlive?: boolean
  accordionMode?: boolean
  leftCollapsed?: boolean
  compactAlgorithm?: boolean
  animationName?: AnimationNameValueType
}

export const useAppStore = defineStore('app', () => {
  const { darkAlgorithm, compactAlgorithm, defaultAlgorithm } = antdTheme
  const defaultSiteName = import.meta.env.VITE_GLOB_APP_TITLE || 'Wety Admin'
  const layoutSetting = reactive<LayoutSetting>(defaultSetting)
  const publicConfig = ref<PublicConfigVO>({
    siteName: defaultSiteName,
    captchaEnabled: true,
    passwordMinLength: 6,
  })
  const publicConfigLoaded = ref(false)
  let publicConfigPromise: Promise<PublicConfigVO> | null = null

  watch(
    () => layoutSetting.title,
    (title) => {
      syncDocumentTitle(title)
    },
  )

  /**
   * 加载系统公开配置（支持并发去重与强制刷新），并同步更新系统名称与网页标题
   */
  const loadPublicConfig = async (force = false): Promise<PublicConfigVO> => {
    if (publicConfigPromise)
      return publicConfigPromise
    if (!force && publicConfigLoaded.value)
      return publicConfig.value

    const fetchPublicConfig = async () => {
      try {
        const res = await getPublicConfigApi()
        if (res) {
          const siteName = res.siteName?.trim() || defaultSiteName
          const parsedMinLength = Number(res.passwordMinLength)
          const passwordMinLength = Number.isFinite(parsedMinLength) && parsedMinLength > 0
            ? Math.floor(parsedMinLength)
            : 6
          publicConfig.value = {
            siteName,
            captchaEnabled: res.captchaEnabled !== false,
            passwordMinLength,
          }
          layoutSetting.title = siteName
          syncDocumentTitle(siteName)
          publicConfigLoaded.value = true
        }
      }
      catch {
        // 公开配置拉取失败时保留当前配置，避免阻断登录或主界面渲染
      }
      finally {
        publicConfigPromise = null
      }
      return publicConfig.value
    }

    publicConfigPromise = fetchPublicConfig()
    return publicConfigPromise
  }
  const themeConfig = reactive<ThemeConfig>({
    algorithm: [antdTheme.defaultAlgorithm],
    token: {
      colorBgContainer: '#fff',
      colorPrimary: layoutSetting.colorPrimary,
    },
    components: {},
  })
  const toggleCompact = (isCompact = true) => {
    // 判断是否存在compactAlgorithm
    if (Array.isArray(themeConfig.algorithm)) {
      const index = themeConfig.algorithm.findIndex(item => item === compactAlgorithm)
      if (index >= 0 && isCompact) {
        return
      }
    }
    layoutSetting.compactAlgorithm = isCompact
    const algorithm = isDark.value ? [darkAlgorithm] : [defaultAlgorithm]
    isCompact && algorithm.push(compactAlgorithm)
    themeConfig.algorithm = algorithm
  }
  const toggleTheme = (theme: ThemeType) => {
    toggleCompact(layoutSetting.compactAlgorithm)
    if (layoutSetting.theme === theme)
      return
    layoutSetting.theme = theme
    if (theme === 'light' || theme === 'inverted') {
      if (themeConfig.token)
        themeConfig.token.colorBgContainer = '#fff'
      if (themeConfig.components?.Menu)
        delete themeConfig.components.Menu
      toggleDark(false)
    }
    else if (theme === 'dark') {
      toggleDark(true)
      if (themeConfig.token)
        themeConfig.token.colorBgContainer = 'rgb(36, 37, 37)'
      if (themeConfig.components) {
        themeConfig.components = {
          ...themeConfig.components,
          Menu: {
            colorItemBg: 'rgb(36, 37, 37)',
            colorSubItemBg: 'rgb(36, 37, 37)',
            menuSubMenuBg: 'rgb(36, 37, 37)',
          } as any,
        }
      }
    }
  }

  const toggleDrawerVisible = (visible: boolean) => {
    layoutSetting.drawerVisible = visible
  }

  const toggleColorPrimary = (color: string) => {
    layoutSetting.colorPrimary = color
    if (themeConfig.token)
      themeConfig.token.colorPrimary = color
  }

  // 监听isDark的变化
  watch(
    isDark,
    () => {
      if (isDark.value)
        toggleTheme('dark')
      else
        toggleTheme('light')
    },
    {
      immediate: true,
    },
  )

  const toggleCollapsed = (collapsed: boolean) => {
    layoutSetting.collapsed = collapsed
  }

  function toggleGray(isGray = true) {
    layoutSetting.colorGray = isGray
    const dom = document.querySelector('body')
    if (dom) {
      if (isGray) {
        toggleWeak(false)
        dom.style.filter = 'grayscale(100%)'
      }
      else { dom.style.filter = '' }
    }
  }
  if (layoutSetting.colorGray)
    toggleGray(true)

  function toggleWeak(isWeak = true) {
    layoutSetting.colorWeak = isWeak
    const dom = document.querySelector('body')
    if (dom) {
      if (isWeak) {
        toggleGray(false)
        dom.style.filter = 'invert(80%)'
      }
      else { dom.style.filter = '' }
    }
  }
  if (layoutSetting.colorWeak)
    toggleWeak(true)

  const toggleLayout = (layout: LayoutType) => {
    if (layoutSetting.theme === 'inverted' && layout === 'mix')
      layoutSetting.theme = 'light'

    if (layout !== 'mix')
      layoutSetting.splitMenus = false
    else layoutSetting.leftCollapsed = true

    if (layout === 'top')
      layoutSetting.contentWidth = 'Fixed'
    else layoutSetting.contentWidth = 'Fluid'

    layoutSetting.layout = layout
  }

  const changeSettingLayout = (key: keyof LayoutSetting, value: any) => {
    if (key === 'theme')
      toggleTheme(value as ThemeType)
    else if (key === 'colorPrimary')
      toggleColorPrimary(value)
    else if (key === 'layout')
      toggleLayout(value as LayoutType)
    else if (key === 'compactAlgorithm')
      toggleCompact(value)
    else if (key === 'colorWeak')
      toggleWeak(value)
    else if (key === 'colorGray')
      toggleGray(value)
    else if (key in layoutSetting)
      (layoutSetting as any)[key] = value
  }
  return {
    layoutSetting,
    publicConfig,
    loadPublicConfig,
    theme: themeConfig,
    toggleTheme,
    toggleCollapsed,
    toggleDrawerVisible,
    changeSettingLayout,
    toggleColorPrimary,
    toggleGray,
    toggleWeak,
  }
})
