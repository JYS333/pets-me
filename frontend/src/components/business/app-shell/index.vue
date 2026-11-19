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
    <auth-phone-sheet
      :model-value="phoneAuthVisible"
      :loading="phoneAuthLoading"
      :error="phoneAuthError"
      @update:model-value="handlePhoneVisibility"
      @manual-submit="userStore.authorizePhoneManually"
      @clear-error="userStore.setPhoneAuthError('')"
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
  loginError,
  loginLoading,
  loginVisible,
  phoneAuthError,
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
