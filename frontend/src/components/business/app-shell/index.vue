<template>
  <view class="app-shell" :style="themeStyle">
    <slot />
    <pm-compose-panel />
    <auth-login-sheet
      :model-value="loginVisible"
      :loading="loginLoading"
      @update:model-value="handleLoginVisibility"
      @login="userStore.login"
    />
    <auth-phone-sheet
      :model-value="registrationVisible"
      :loading="registrationLoading"
      @update:model-value="handleRegistrationVisibility"
      @register-submit="userStore.register"
    />
  </view>
</template>

<script setup>
import { storeToRefs } from 'pinia'
import AuthLoginSheet from '@/components/business/auth-login-sheet/index.vue'
import AuthPhoneSheet from '@/components/business/auth-phone-sheet/index.vue'
import { useThemeStore, useUserStore } from '@/store'

const userStore = useUserStore()
const themeStore = useThemeStore()
const {
  loginLoading,
  loginVisible,
  registrationLoading,
  registrationVisible,
} = storeToRefs(userStore)
const { cssVariables: themeStyle } = storeToRefs(themeStore)

function handleLoginVisibility(visible) {
  if (visible) {
    userStore.openLogin()
    return
  }

  userStore.closeLogin()
}

function handleRegistrationVisibility(visible) {
  if (visible) {
    userStore.openRegistration()
    return
  }

  userStore.closeRegistration()
}
</script>

<style lang="scss" scoped>
.app-shell {
  min-height: 100vh;
  color: var(--pm-color-text);
  background: var(--pm-color-background);
}
</style>
