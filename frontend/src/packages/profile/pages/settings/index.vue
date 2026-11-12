<template>
  <app-shell>
    <view class="settings-page pm-page">
      <pm-navbar title="设置" />

      <view class="settings-page__content pm-container">
        <view class="settings-card">
          <view class="settings-row">
            <text>账号</text>
            <text>{{ displayName }}</text>
          </view>
          <view class="settings-row">
            <text>登录状态</text>
            <pm-tag
              :label="isLoggedIn ? '已登录' : '游客'"
              :tone="isLoggedIn ? 'success' : 'neutral'"
              size="small"
            />
          </view>
        </view>

        <view class="settings-card">
          <view class="settings-row settings-row--action" @tap="clearCache">
            <text>清除缓存</text>
            <text>›</text>
          </view>
          <view
            v-if="isLoggedIn"
            class="settings-row settings-row--danger"
            @tap="logout"
          >
            <text>退出登录</text>
            <text>›</text>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import AppShell from '@/components/business/app-shell/index.vue'
import { STORAGE_KEYS } from '@/constants'
import { useUserStore } from '@/store'
import storage from '@/utils/storage'

const userStore = useUserStore()
const { isLoggedIn, profile } = storeToRefs(userStore)
const displayName = computed(
  () => profile.value?.nickname || 'pets-me新用户',
)

function clearCache() {
  storage.clearExcept([
    STORAGE_KEYS.TOKEN,
    STORAGE_KEYS.USER_PROFILE,
  ])
  uni.$showToast('缓存已清除')
}

function logout() {
  uni.$showModal({
    title: '退出登录',
    content: '退出后需要重新登录才能继续发布和互动。',
    success: result => {
      if (!result.confirm) return
      userStore.logout()
      uni.$router.switchTab({ url: '/pages/mine/index' })
    },
  })
}
</script>

<style lang="scss" scoped>
.settings-page {
  &__content {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
    padding-top: var(--pm-space-5);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }
}

.settings-card {
  overflow: hidden;
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);
}

.settings-row {
  display: flex;
  min-height: var(--pm-control-height);
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--pm-space-5);
  color: var(--pm-color-text);
  font-size: var(--pm-font-size-body);

  & + & {
    border-top: 2rpx solid var(--pm-color-border);
  }

  text:last-child {
    color: var(--pm-color-text-muted);
    font-size: 23rpx;
  }

  &--action {
    cursor: pointer;
  }

  &--danger {
    color: var(--pm-color-danger);
  }
}
</style>
