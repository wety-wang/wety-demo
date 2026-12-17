<script setup lang="ts">
import type { RouteLocationNormalizedLoaded } from 'vue-router'
import { ParentCompConsumer } from '@/layouts/basic-layout/parent-comp-consumer'

defineOptions({
  name: 'CustomRouteView',
})

const appStore = useAppStore()
const { layoutSetting } = storeToRefs(appStore)
const multiTabStore = useMultiTab()
const { cacheList } = storeToRefs(multiTabStore)
const { getComp } = useCompConsumer()

function getRouteKey(route: RouteLocationNormalizedLoaded) {
  return `${route.fullPath}::${multiTabStore.getRouteRefreshKey(route.fullPath)}`
}
</script>

<template>
  <ParentCompConsumer>
    <RouterView>
      <template #default="{ Component, route }">
        <Transition appear :name="layoutSetting.animationName" mode="out-in">
          <KeepAlive v-if="layoutSetting.keepAlive" :include="[...cacheList]">
            <component :is="getComp(Component, route)" :key="getRouteKey(route)" />
          </KeepAlive>
          <component :is="Component" v-else :key="getRouteKey(route)" />
        </Transition>
      </template>
    </RouterView>
  </ParentCompConsumer>
</template>
