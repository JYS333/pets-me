<template>
  <view
    v-if="visible"
    class="pm-page-loading"
    aria-role="status"
    aria-label="页面加载中"
  >
    <view class="pm-page-loading__content">
      <pm-brand :size="52" />
      <view class="pm-page-loading__steps" aria-hidden="true">
        <pm-icon
          v-for="index in 3"
          :key="index"
          class="pm-page-loading__paw"
          name="paw"
          :size="24"
          color="var(--pm-color-primary)"
        />
      </view>
    </view>
  </view>
</template>

<script setup>
defineProps({
  visible: {
    type: Boolean,
    default: true,
  },
})
</script>

<style lang="scss" scoped>
.pm-page-loading {
  /* 底部留给始终可见且可切换页面的自定义 TabBar。 */
  position: fixed;
  top: 0;
  right: 0;
  bottom: calc(var(--pm-tabbar-height) + env(safe-area-inset-bottom));
  left: 0;
  z-index: var(--pm-z-loading);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--pm-color-background);
  animation: pm-page-loading-in var(--pm-duration-base) ease-out both;

  &__content {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--pm-space-3);
    padding: var(--pm-space-5);
  }

  &__steps {
    position: relative;
    width: 72rpx;
    height: 68rpx;
  }

  &__paw {
    position: absolute;
    opacity: 0.32;
    animation: pm-page-paw-blink 1800ms ease-in-out infinite;
    will-change: opacity, transform;

    &:nth-child(1) {
      top: 0;
      left: 0;
    }

    &:nth-child(2) {
      top: 22rpx;
      right: 0;
      animation-delay: 300ms;
    }

    &:nth-child(3) {
      bottom: 0;
      left: 10rpx;
      animation-delay: 600ms;
    }
  }
}

@keyframes pm-page-loading-in {
  from {
    opacity: 0;
  }

  to {
    opacity: 1;
  }
}

@keyframes pm-page-paw-blink {
  0%,
  100% {
    opacity: 0.32;
    transform: scale(0.94);
  }

  38% {
    opacity: 1;
    transform: scale(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .pm-page-loading,
  .pm-page-loading__paw {
    animation: none;
  }
}
</style>
