<template>
  <view :style="{ height: `${totalHeight}px` }">
    <view
      class="pm-navbar"
      :class="{ 'pm-navbar--transparent': transparent }"
      :style="{ paddingTop: `${statusBarHeight}px` }"
    >
      <view
        class="pm-navbar__content"
        :style="{ height: `${navigationHeight}px` }"
      >
        <view class="pm-navbar__side">
          <slot name="left">
            <view
              v-if="showBack"
              class="pm-navbar__back"
              aria-role="button"
              aria-label="返回"
              @tap="handleBack"
            >
              ‹
            </view>
          </slot>
        </view>
        <view class="pm-navbar__title-wrap">
          <slot name="title">
            <text class="pm-navbar__title">{{ title }}</text>
          </slot>
        </view>
        <view class="pm-navbar__side pm-navbar__side--right">
          <slot name="right" />
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { DEFAULT_HOME_PAGE } from '@/constants'
import { useNavbar } from '@/composables/useNavbar'

const props = defineProps({
  title: {
    type: String,
    default: '',
  },
  showBack: {
    type: Boolean,
    default: true,
  },
  fallbackUrl: {
    type: String,
    default: DEFAULT_HOME_PAGE,
  },
  transparent: {
    type: Boolean,
    default: false,
  },
})

const { statusBarHeight, navigationHeight, totalHeight } = useNavbar()

function handleBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.$router.navigateBack()
    return
  }

  uni.$router.reLaunch({ url: props.fallbackUrl })
}
</script>

<style lang="scss" scoped>
.pm-navbar {
  position: fixed;
  top: 0;
  right: 0;
  left: 0;
  z-index: 100;
  color: var(--pm-color-text);
  background: rgba(251, 247, 242, 0.92);
  backdrop-filter: blur(18px);

  &--transparent {
    background: transparent;
    backdrop-filter: none;
  }

  &__content {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 24rpx;
  }

  &__side {
    display: flex;
    align-items: center;
    width: 112rpx;

    &--right {
      justify-content: flex-end;
    }
  }

  &__back {
    display: flex;
    align-items: center;
    justify-content: center;
    width: var(--pm-control-height);
    height: var(--pm-control-height);
    padding-bottom: 6rpx;
    color: var(--pm-color-text);
    font-size: 50rpx;
    font-weight: 300;
    background: var(--pm-color-surface);
    border: 2rpx solid var(--pm-color-border);
    border-radius: 50%;
    box-shadow: 0 8rpx 22rpx rgba(80, 57, 38, 0.06);
  }

  &__title-wrap {
    position: absolute;
    left: 50%;
    max-width: 380rpx;
    padding: 10rpx var(--pm-space-5);
    background: rgba(255, 253, 249, 0.82);
    border: 2rpx solid rgba(238, 229, 220, 0.8);
    border-radius: var(--pm-radius-pill);
    box-shadow: 0 8rpx 22rpx rgba(80, 57, 38, 0.05);
    transform: translateX(-50%);
  }

  &__title {
    display: block;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.25;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
