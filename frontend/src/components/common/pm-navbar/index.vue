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
    width: 120rpx;

    &--right {
      justify-content: flex-end;
    }
  }

  &__back {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 88rpx;
    height: 88rpx;
    padding-bottom: 6rpx;
    color: var(--pm-color-text);
    font-size: 54rpx;
    font-weight: 300;
  }

  &__title-wrap {
    position: absolute;
    left: 50%;
    max-width: 380rpx;
    transform: translateX(-50%);
  }

  &__title {
    display: block;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
