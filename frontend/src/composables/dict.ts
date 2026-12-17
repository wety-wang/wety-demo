import type { SysDictItemVO } from '~@/api/system/dict'
import { listDictItemsByType } from '~@/api/system/dict'

export interface DictOption {
  label: string
  value: string | number
  tagType?: string
  sortOrder?: number
}

const dictCache = new Map<string, SysDictItemVO[]>()
const pendingRequests = new Map<string, Promise<SysDictItemVO[]>>()

/**
 * 清除指定或全部字典缓存（可在字典项变更后调用）
 */
export function clearDictCache(dictType?: string) {
  if (dictType) {
    dictCache.delete(dictType)
    return
  }
  dictCache.clear()
}

async function fetchDictItems(dictType: string, force = false): Promise<SysDictItemVO[]> {
  const normalizedType = dictType.trim()
  if (!normalizedType)
    return []

  if (!force && dictCache.has(normalizedType))
    return dictCache.get(normalizedType)!

  if (!force && pendingRequests.has(normalizedType))
    return pendingRequests.get(normalizedType)!

  const requestPromise = listDictItemsByType(normalizedType)
    .then((res) => {
      const list = Array.isArray(res) ? res : []
      if (list.length > 0)
        dictCache.set(normalizedType, list)
      return list
    })
    .finally(() => {
      pendingRequests.delete(normalizedType)
    })

  pendingRequests.set(normalizedType, requestPromise)
  return requestPromise
}

/**
 * 通用数据字典 Composable：内置模块级缓存与并发请求去重，支持平滑回退
 */
export function useDict(dictType: string, fallback: DictOption[] = []) {
  const items = ref<SysDictItemVO[]>([])
  const loading = ref(false)

  const prefersNumericValue = computed(() =>
    fallback.length > 0 && typeof fallback[0]?.value === 'number',
  )

  const effectiveItems = computed<SysDictItemVO[]>(() => {
    if (items.value.length > 0)
      return items.value
    return fallback.map((opt, idx) => ({
      code: `fallback-${dictType}-${idx}`,
      dictType,
      itemLabel: opt.label,
      itemValue: String(opt.value),
      sortOrder: opt.sortOrder ?? idx + 1,
      status: 1,
      tagType: opt.tagType || 'default',
    }))
  })

  const options = computed<Array<{ label: string, value: string | number }>>(() => {
    return effectiveItems.value.map((item) => {
      let value: string | number = item.itemValue
      if (prefersNumericValue.value && item.itemValue !== '' && !Number.isNaN(Number(item.itemValue)))
        value = Number(item.itemValue)
      return {
        label: item.itemLabel,
        value,
      }
    })
  })

  function findItem(val: unknown): SysDictItemVO | undefined {
    if (val === undefined || val === null || val === '')
      return undefined
    const target = String(val)
    return effectiveItems.value.find(item => String(item.itemValue) === target)
  }

  function getLabel(val: unknown, emptyText = '-'): string {
    if (val === undefined || val === null || val === '')
      return emptyText
    const matched = findItem(val)
    return matched?.itemLabel ?? String(val)
  }

  function getTagType(val: unknown): string {
    const matched = findItem(val)
    return matched?.tagType || 'default'
  }

  async function load(force = false) {
    const normalizedType = dictType.trim()
    if (!normalizedType)
      return

    if (!force && dictCache.has(normalizedType)) {
      items.value = dictCache.get(normalizedType)!
      return
    }

    loading.value = true
    try {
      const list = await fetchDictItems(normalizedType, force)
      if (list.length > 0)
        items.value = list
    }
    catch {
      // 接口失败时保持为空，由 effectiveItems 平滑回退到 fallback
    }
    finally {
      loading.value = false
    }
  }

  function refresh() {
    return load(true)
  }

  load(false)

  return {
    items: effectiveItems,
    options,
    loading,
    getLabel,
    getTagType,
    refresh,
  }
}
