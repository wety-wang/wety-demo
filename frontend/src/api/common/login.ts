import { encryptSM2Async } from '~/utils/crypto'

// 系统公开配置返回
export interface PublicConfigVO {
  siteName: string
  captchaEnabled: boolean
  passwordMinLength: number
}

// SM2 公钥返回
export interface PublicKeyResultModel {
  publicKey: string
}

// 无状态图形验证码返回
export interface CaptchaResultModel {
  captchaKey: string
  imageBase64: string
}

// 登录参数（账号登录）
export interface LoginParams {
  loginName: string
  password: string
  checkCode?: string
  captchaKey?: string
  type?: 'account'
}

// 登录参数（手机号登录）
export interface LoginMobileParams {
  mobile: string
  code: string
  type: 'mobile'
}

// 登录返回
export interface LoginResultModel {
  accountCode: string
  loginName: string
  userName: string
  token: string
}

// 修改密码参数
export interface EditPasswordParams {
  currentPassword: string
  newPassword: string
}

/**
 * 获取系统公开配置（系统名称、验证码开关、密码最小长度）
 */
export function getPublicConfigApi() {
  return useGet<PublicConfigVO>('/bac/common/publicConfig', undefined, {
    token: false,
  })
}

/**
 * 获取后端当前生效的 SM2 公钥
 */
export function getPublicKeyApi() {
  return useGet<PublicKeyResultModel>('/bac/common/publicKey', undefined, {
    token: false,
  })
}

/**
 * 获取无状态图形验证码
 */
export function getCaptchaApi() {
  return useGet<CaptchaResultModel>('/bac/common/captcha', undefined, {
    token: false,
  })
}

/**
 * 账号登录（密码经最新 SM2 公钥加密）
 */
export async function loginApi(params: LoginParams | LoginMobileParams) {
  const isMobile = 'mobile' in (params as any)
  let payload: LoginMobileParams | Record<string, any>
  if (isMobile) {
    payload = params as LoginMobileParams
  }
  else {
    const accountParams = params as LoginParams
    payload = {
      loginName: accountParams.loginName,
      password: await encryptSM2Async(accountParams.password),
    }
    if (accountParams.checkCode !== undefined)
      payload.checkCode = accountParams.checkCode
    if (accountParams.captchaKey !== undefined)
      payload.captchaKey = accountParams.captchaKey
  }
  return usePost<LoginResultModel, typeof payload>('/bac/common/login', payload, {
    token: false,
    loading: true,
  })
}

/**
 * 退出登录
 */
export function logoutApi() {
  return usePost('/bac/common/logout', undefined, {
    loading: true,
  })
}

/**
 * 修改当前登录账号密码（旧密码与新密码经 SM2 公钥加密）
 */
export async function editPasswordApi(params: EditPasswordParams) {
  const [currentPassword, newPassword] = await Promise.all([
    encryptSM2Async(params.currentPassword),
    encryptSM2Async(params.newPassword),
  ])
  return usePost<string, EditPasswordParams>('/bac/common/editPassword', {
    currentPassword,
    newPassword,
  }, {
    loading: true,
  })
}
