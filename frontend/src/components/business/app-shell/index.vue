<template>
  <view class="app-shell">
    <slot />
    <pm-compose-panel />
    <auth-login-sheet
      :model-value="loginVisible"
      :loading="loginLoading"
      @update:model-value="handleLoginVisibility"
      @login="userStore.login"
    />
    <auth-phone-sheet
      :model-value="phoneAuthVisible"
      :loading="phoneAuthLoading"
      @update:model-value="handlePhoneVisibility"
      @manual-submit="userStore.authorizePhoneManually"
    />
  </view>
</template>

<script setup>
import { storeToRefs } from 'pinia'
import AuthLoginSheet from '@/components/business/auth-login-sheet/index.vue'
import AuthPhoneSheet from '@/components/business/auth-phone-sheet/index.vue'
import { useUserStore } from '@/store'

const userStore = useUserStore()
const {
  loginLoading,
  loginVisible,
  phoneAuthLoading,
  phoneAuthVisible,
} = storeToRefs(userStore)

function handleLoginVisibility(visible) {
  if (visible) {
    userStore.openLogin()
    return
  }

  userStore.closeLogin()
}

function handlePhoneVisibility(visible) {
  if (visible) {
    userStore.openPhoneVerification()
    return
  }

  userStore.closePhoneVerification()
}
</script>

<style lang="scss" scoped>
.app-shell {
  min-height: 100vh;
}
</style>
