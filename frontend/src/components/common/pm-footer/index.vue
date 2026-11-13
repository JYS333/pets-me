<template>
  <view class="pm-footer__spacer" aria-hidden="true" />
  <view class="pm-footer">
    <view class="pm-footer__content">
      <slot />
    </view>
  </view>
</template>

<style lang="scss" scoped>
.pm-footer {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 80;
  height: 180rpx;
  padding: 16rpx 32rpx 68rpx;
  background: var(--pm-color-surface);
  box-shadow: 0 -8rpx 32rpx rgba(48, 46, 40, 0.04);

  &__content {
    display: flex;
    height: 96rpx;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__spacer {
    height: 180rpx;
  }
}
</style>
