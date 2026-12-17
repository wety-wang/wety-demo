<script setup lang="ts">
const route = useRoute()
const router = useRouter()

onMounted(() => {
  nextTick(() => {
    const params = route.params
    const path = params?.path ? decodeURIComponent(params.path as string) : ''
    router.replace(path || '/')
  })
})
</script>

<template>
  <div>
    <h1>Redirecting...</h1>
  </div>
</template>
