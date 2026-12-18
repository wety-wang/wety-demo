<script setup lang="ts">
import type { SysNoticeVO } from '~@/api/system/notice'
import { BellOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import {
  getUnreadNoticeCount,
  listMyNotices,
  markAllNoticesRead,
  markNoticeRead,
} from '~@/api/system/notice'
import DictTag from '~@/components/dict-tag/index.vue'
import { useDict } from '~@/composables/dict'
import { handleUnauthorized } from '~@/utils/request'
import { useAuthorization } from '~/composables/authorization'

const noticeTypeFallbackMap = {
  1: { label: '系统通知', color: 'processing' },
  2: { label: '平台公告', color: 'warning' },
}
const { getLabel: getNoticeTypeLabel } = useDict('sys_notice_type', [
  { label: '系统通知', value: 1, tagType: 'info' },
  { label: '平台公告', value: 2, tagType: 'warning' },
])

const token = useAuthorization()
const notification = useNotification()

const open = ref(false)
const loading = ref(false)
const unreadCount = ref(0)
const notices = ref<SysNoticeVO[]>([])

let abortController: AbortController | null = null
let reconnectTimer: ReturnType<typeof setTimeout> | null = null
let stopped = false

async function fetchUnreadCount() {
  if (!token.value)
    return
  try {
    const res = await getUnreadNoticeCount()
    unreadCount.value = res?.count ?? 0
  }
  catch {
    // 忽略瞬时轮询错误
  }
}

async function fetchMyNoticeList() {
  if (!token.value)
    return
  loading.value = true
  try {
    const res = await listMyNotices({ pageNumber: 1, pageSize: 10 })
    notices.value = res?.content || []
  }
  finally {
    loading.value = false
  }
}

function handleOpenChange(visible: boolean) {
  open.value = visible
  if (visible) {
    fetchMyNoticeList()
  }
}

async function handleReadItem(item: SysNoticeVO) {
  if (!item.read) {
    await markNoticeRead({ code: item.code })
    item.read = true
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  }
  Modal.info({
    title: item.title,
    width: 520,
    content: h('div', { style: 'white-space: pre-wrap; max-height: 360px; overflow-y: auto; line-height: 1.6;' }, item.content),
  })
}

async function handleMarkAllRead() {
  await markAllNoticesRead()
  notices.value = notices.value.map(item => ({ ...item, read: true }))
  unreadCount.value = 0
  message.success('已全部标为已读')
}

function parseSseChunk(chunk: string, onEvent: (eventName: string, data: string) => void) {
  const blocks = chunk.split(/\r?\n\r?\n/)
  for (const block of blocks) {
    if (!block.trim())
      continue
    let eventName = 'message'
    const dataLines: string[] = []
    for (const line of block.split(/\r?\n/)) {
      if (line.startsWith('event:'))
        eventName = line.slice(6).trim()
      else if (line.startsWith('data:'))
        dataLines.push(line.slice(5).trim())
    }
    if (dataLines.length > 0)
      onEvent(eventName, dataLines.join('\n'))
  }
}

async function connectSseStream() {
  if (stopped || !token.value)
    return

  abortController?.abort()
  abortController = new AbortController()

  const baseApi = (import.meta.env.VITE_APP_BASE_API ?? '/api').replace(/\/$/, '')
  const authHeader = token.value.startsWith('Bearer ') ? token.value : `Bearer ${token.value}`

  try {
    const response = await fetch(`${baseApi}/bac/common/notice/stream`, {
      method: 'GET',
      headers: {
        Authorization: authHeader,
        Accept: 'text/event-stream',
      },
      signal: abortController.signal,
    })

    if (response.status === 401) {
      stopSse()
      handleUnauthorized('登录状态已失效，请重新登录')
      return
    }

    const contentType = response.headers.get('content-type') || ''
    if (contentType.includes('application/json')) {
      const payload = await response.json().catch(() => null)
      if (payload && String(payload.code) === '401') {
        stopSse()
        handleUnauthorized(payload.message || payload.msg || '登录状态已失效，请重新登录')
        return
      }
      throw new Error(`SSE unexpected json ${response.status}`)
    }

    if (!response.ok || !response.body)
      throw new Error(`SSE status ${response.status}`)

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      if (stopped)
        break
      const { done, value } = await reader.read()
      if (done || stopped)
        break
      buffer += decoder.decode(value, { stream: true })
      const lastBoundary = buffer.lastIndexOf('\n\n')
      if (lastBoundary !== -1) {
        const ready = buffer.slice(0, lastBoundary + 2)
        buffer = buffer.slice(lastBoundary + 2)
        parseSseChunk(ready, (eventName, data) => {
          if (eventName === 'session-kicked') {
            let reason = '您的账号已在其他地方登录，请重新登录！'
            try {
              const parsed = JSON.parse(data)
              if (parsed?.reason)
                reason = parsed.reason
            }
            catch {
              if (data?.trim())
                reason = data.trim()
            }
            stopSse()
            handleUnauthorized(reason)
            return
          }
          if (eventName === 'notice') {
            try {
              const incoming = JSON.parse(data) as SysNoticeVO
              unreadCount.value += 1
              notification?.info({
                message: getNoticeTypeLabel(incoming.noticeType, '系统通知'),
                description: incoming.title,
                duration: 4,
              })
              if (open.value)
                fetchMyNoticeList()
            }
            catch {
              fetchUnreadCount()
            }
          }
        })
        if (stopped)
          return
      }
    }
  }
  catch {
    // 非主动中断时延迟重连
  }

  if (!stopped && token.value) {
    reconnectTimer = setTimeout(() => {
      connectSseStream()
    }, 10000)
  }
}

function stopSse() {
  stopped = true
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  abortController?.abort()
  abortController = null
}

onMounted(() => {
  stopped = false
  fetchUnreadCount()
  connectSseStream()
})

onBeforeUnmount(() => {
  stopSse()
})
</script>

<template>
  <a-popover
    :open="open"
    trigger="click"
    placement="bottomRight"
    :overlay-style="{ width: '360px' }"
    @open-change="handleOpenChange"
  >
    <template #content>
      <div class="flex items-center justify-between mb-2">
        <span class="font-medium">站内通知</span>
        <a-button v-if="unreadCount > 0" type="link" size="small" @click="handleMarkAllRead">
          全部已读
        </a-button>
      </div>
      <a-spin :spinning="loading">
        <a-list
          v-if="notices.length"
          size="small"
          :data-source="notices"
          style="max-height: 320px; overflow-y: auto;"
        >
          <template #renderItem="{ item }">
            <a-list-item class="cursor-pointer hover:bg-black/5 rounded px-2" @click="handleReadItem(item)">
              <a-list-item-meta>
                <template #title>
                  <div class="flex items-center justify-between gap-2">
                    <span :class="{ 'font-semibold': !item.read, 'text-gray-400': item.read }">
                      {{ item.title }}
                    </span>
                    <DictTag
                      dict-type="sys_notice_type"
                      :value="item.noticeType"
                      :fallback-map="noticeTypeFallbackMap"
                      class="m-0"
                    />
                  </div>
                </template>
                <template #description>
                  <div class="text-xs text-gray-400 truncate">
                    {{ item.publishTime || item.updateTime }}
                  </div>
                </template>
              </a-list-item-meta>
            </a-list-item>
          </template>
        </a-list>
        <a-empty v-else description="暂无通知公告" :image-style="{ height: '48px' }" />
      </a-spin>
    </template>

    <span class="h-48px flex items-center px-12px cursor-pointer hover:bg-[var(--hover-color)]">
      <a-badge :count="unreadCount" :overflow-count="99" :offset="[2, -2]">
        <BellOutlined class="text-16px" />
      </a-badge>
    </span>
  </a-popover>
</template>
