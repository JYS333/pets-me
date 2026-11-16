<template>
  <view
    class="pm-footer__spacer"
    :class="`pm-footer__spacer--${variant}`"
    aria-hidden="true"
  />
  <view class="pm-footer" :class="`pm-footer--${variant}`">
    <view class="pm-footer__content">
      <slot />
    </view>
  </view>
</template>

<script setup>
defineProps({
  variant: {
    type: String,
    default: 'page',
  },
})
</script>

<style lang="scss" scoped>
.pm-footer {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 80;
  height: 188rpx;
  padding: 24rpx 32rpx 68rpx;
  background: transparent;
  box-shadow: none;
  pointer-events: none;

  &__content {
    display: flex;
    height: 96rpx;
    align-items: center;
    gap: var(--pm-space-2);
    pointer-events: auto;
  }

  &__spacer {
    height: 188rpx;
  }

  &--floating {
    bottom: calc(16rpx + env(safe-area-inset-bottom));
    left: 50%;
    width: 568rpx;
    height: 88rpx;
    padding: 0;
    background: transparent;
    box-shadow: none;
    transform: translateX(-50%);
  }

  &--floating &__content {
    height: 88rpx;
    gap: var(--pm-space-2);
    padding-right: 8rpx;
    box-sizing: border-box;
  }

  &__spacer--floating {
    height: calc(124rpx + env(safe-area-inset-bottom));
  }
}
</style>
