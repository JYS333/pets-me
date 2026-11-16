<template>
  <view class="app-shell">
    <slot />
    <pm-compose-panel />
    <auth-login-sheet
      :model-value="loginVisible"
      :loading="loginLoading"
      :error="loginError"
      @update:model-value="handleLoginVisibility"
      @login="userStore.login"
    />
  </view>
</template>

<script setup>
import { storeToRefs } from 'pinia'
import AuthLoginSheet from '@/components/business/auth-login-sheet/index.vue'
import { useUserStore } from '@/store'

const userStore = useUserStore()
const { loginError, loginLoading, loginVisible } = storeToRefs(userStore)

function handleLoginVisibility(visible) {
  if (visible) {
    userStore.openLogin()
    return
  }

  userStore.closeLogin()
}
</script>

<style lang="scss" scoped>
.app-shell {
  min-height: 100vh;
}
</style>
