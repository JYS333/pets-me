<template>
  <app-shell>
    <view class="settings-page pm-page">
      <pm-navbar title="设置" />

      <scroll-view
        class="settings-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="settings-page__content pm-container pm-animate-fade-in">
          <text class="settings-page__label">账号</text>

          <view class="settings-account">
            <pm-avatar
              :src="profile?.avatarUrl"
              :name="displayName"
              :size="88"
            />
            <view class="settings-account__copy">
              <text class="settings-account__name">{{ displayName }}</text>
              <text class="settings-account__description">
                {{ isLoggedIn
                  ? '已登录 · 你的记录都在这里'
                  : '登录后同步你的宠物和记录' }}
              </text>
            </view>
            <pm-button
              v-if="!isLoggedIn"
              size="small"
              variant="secondary"
              @click="openLogin"
            >
              登录
            </pm-button>
            <pm-tag
              v-else
              label="已登录"
              tone="success"
              size="small"
            />
          </view>

          <text class="settings-page__label settings-page__label--section">
            通用
          </text>

          <view class="settings-list">
            <view
              class="settings-row"
              aria-role="button"
              aria-label="清除缓存"
              hover-class="settings-row--pressed"
              @tap="clearCache"
            >
              <view class="settings-row__icon" aria-hidden="true">
                <pm-icon name="eraser" :size="30" />
              </view>
              <view class="settings-row__copy">
                <text class="settings-row__title">清除缓存</text>
                <text class="settings-row__description">
                  清理草稿与临时数据，不影响登录状态
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <view
              v-if="isLoggedIn"
              class="settings-row settings-row--danger"
              aria-role="button"
              aria-label="退出登录"
              hover-class="settings-row--pressed"
              @tap="isLogoutVisible = true"
            >
              <view class="settings-row__icon" aria-hidden="true">
                <pm-icon name="log-out" :size="30" />
              </view>
              <view class="settings-row__copy">
                <text class="settings-row__title">退出登录</text>
                <text class="settings-row__description">
                  退出后需要重新登录才能继续发布和互动
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>
          </view>

          <text class="settings-page__note">照顾好它，也照顾好自己。</text>
        </view>
      </scroll-view>

      <pm-modal
        v-model="isLogoutVisible"
        title="退出登录？"
        content="退出后需要重新登录才能继续发布和互动。"
        confirm-text="退出登录"
        cancel-text="取消"
        danger
        @confirm="logout"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { STORAGE_KEYS } from '@/constants'
import { useUserStore } from '@/store'
import storage from '@/utils/storage'

const userStore = useUserStore()
const { isLoggedIn, profile } = storeToRefs(userStore)
const { totalHeight } = useNavbar()
const isLogoutVisible = ref(false)

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)
const displayName = computed(
  () => profile.value?.nickname || 'pets-me新用户',
)

function openLogin() {
  userStore.openLogin()
}

function clearCache() {
  storage.clearExcept([
    STORAGE_KEYS.TOKEN,
    STORAGE_KEYS.USER_PROFILE,
  ])
  uni.$showToast('缓存已清除')
}

function logout() {
  userStore.logout()
  isLogoutVisible.value = false
  uni.$router.switchTab({ url: '/pages/mine/index' })
}
</script>

<style lang="scss" scoped>
.settings-page {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__label {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    letter-spacing: 1rpx;

    &--section {
      display: block;
      margin-top: var(--pm-space-7);
    }
  }

  &__note {
    display: block;
    margin-top: var(--pm-space-8);
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    text-align: center;
  }
}

.settings-account {
  display: flex;
  min-height: 128rpx;
  align-items: center;
  gap: var(--pm-space-3);
  margin-top: var(--pm-space-3);

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4rpx;
  }

  &__name {
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 680;
  }

  &__description {
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
    line-height: 1.55;
  }
}

.settings-list {
  margin-top: var(--pm-space-2);
}

.settings-row {
  display: flex;
  min-height: 120rpx;
  align-items: center;
  gap: var(--pm-space-3);
  padding: var(--pm-space-3) 0;
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.55;
  }

  &__icon {
    display: flex;
    width: 64rpx;
    height: 64rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-secondary);
    background: var(--pm-color-secondary-soft);
    border-radius: 20rpx;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4rpx;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: 27rpx;
    font-weight: 650;
  }

  &__description {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    line-height: 1.55;
  }

  &--danger &__icon {
    color: var(--pm-color-danger);
    background: var(--pm-color-danger-soft);
  }

  &--danger &__title {
    color: var(--pm-color-danger);
  }
}
</style>
