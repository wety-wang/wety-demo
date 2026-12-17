// 封装国密 SM2 加密工具：支持从后端动态获取并缓存 SM2 公钥，保留默认公钥兜底
import { sm2 } from 'sm-crypto'

/**
 * 默认 SM2 公钥（非压缩点，04 前缀十六进制），作为网络异常或同步调用时的兜底公钥
 */
export const SM2_PUBLIC_KEY
  = '0496801ca6cbe79ab75dc0a396e19d90cbaa248e1c1c990c49fce2912a73c0308862323dea0f96f3a8b4e5c19270a4c52242db5dbff9d1df593998ec442ec2b0a6'

let cachedPublicKey: string | null = null
let pendingFetch: Promise<string> | null = null

/**
 * 从后端动态拉取并缓存当前生效的 SM2 公钥
 *
 * @param force 是否忽略缓存强制重新拉取
 * @returns 有效的 SM2 公钥（异常时回退默认公钥）
 */
export async function initPublicKey(force = false): Promise<string> {
  if (!force && cachedPublicKey)
    return cachedPublicKey

  if (!force && pendingFetch)
    return pendingFetch

  pendingFetch = useGet<{ publicKey: string }>('/bac/common/publicKey', undefined, {
    token: false,
  })
    .then((res) => {
      const key = res?.publicKey?.trim()
      if (key) {
        cachedPublicKey = key
        return key
      }
      return cachedPublicKey || SM2_PUBLIC_KEY
    })
    .catch((err) => {
      console.warn('获取后端 SM2 公钥失败，将使用默认公钥兜底:', err)
      return cachedPublicKey || SM2_PUBLIC_KEY
    })
    .finally(() => {
      pendingFetch = null
    })

  return pendingFetch
}

/**
 * 获取当前已缓存的 SM2 公钥（若尚未初始化则返回默认公钥）
 */
export function getPublicKey(): string {
  return cachedPublicKey || SM2_PUBLIC_KEY
}

/**
 * 使用当前生效的 SM2 公钥对明文同步加密（cipherMode=0，C1C2C3 十六进制密文）
 */
export function encryptSM2(plainText: string): string {
  return sm2.doEncrypt(plainText, getPublicKey(), 0)
}

/**
 * 异步确保已拉取最新 SM2 公钥后再执行加密
 */
export async function encryptSM2Async(plainText: string): Promise<string> {
  const publicKey = await initPublicKey()
  return sm2.doEncrypt(plainText, publicKey, 0)
}
