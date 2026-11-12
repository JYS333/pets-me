<template>
  <view
    v-if="visible"
    class="pm-loading"
    :class="{
      'pm-loading--fullscreen': fullscreen,
      'pm-loading--inline': !fullscreen,
    }"
    aria-role="status"
    :aria-label="text || '加载中'"
  >
    <view class="pm-loading__content">
      <view class="pm-loading__spinner" :style="{ width: spinnerSize, height: spinnerSize }" />
      <text v-if="text" class="pm-loading__text">{{ text }}</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: true,
  },
  text: {
    type: String,
    default: '',
  },
  fullscreen: {
    type: Boolean,
    default: false,
  },
  size: {
    type: Number,
    default: 36,
  },
})

const spinnerSize = computed(() => `${props.size}rpx`)
</script>

<style lang="scss" scoped>
.pm-loading {
  &--fullscreen {
    position: fixed;
    inset: 0;
    z-index: 999;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(251, 247, 242, 0.9);
    backdrop-filter: blur(8px);
  }

  &--inline {
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }

  &__content {
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    gap: var(--pm-space-3);
    padding: 0;

    .pm-loading--fullscreen & {
      min-width: 180rpx;
      min-height: 180rpx;
      padding: var(--pm-space-6);
      background: rgba(255, 253, 249, 0.94);
      border: 2rpx solid rgba(238, 229, 220, 0.9);
      border-radius: var(--pm-radius-card);
      box-shadow: var(--pm-shadow-card);
    }
  }

  &__spinner {
    position: relative;
    border: 4rpx solid var(--pm-color-primary-soft);
    border-top-color: var(--pm-color-primary);
    border-radius: 50%;
    animation: pm-spin 700ms linear infinite;

    &::after {
      content: '';
      position: absolute;
      top: -6rpx;
      left: 50%;
      width: 10rpx;
      height: 10rpx;
      background: var(--pm-color-primary);
      border-radius: 50%;
      transform: translateX(-50%);
    }
  }

  &__text {
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
  }
}
</style>
