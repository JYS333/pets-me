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
    background: var(--pm-color-overlay-background);
    backdrop-filter: blur(16rpx);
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
      min-width: 200rpx;
      min-height: 200rpx;
      padding: var(--pm-space-6);
      background: var(--pm-color-surface);
      border-radius: var(--pm-radius-card);
      box-shadow: var(--pm-shadow-float);
    }
  }

  &__spinner {
    border: 4rpx solid var(--pm-color-secondary-soft);
    border-top-color: var(--pm-color-primary);
    border-radius: 50%;
    animation: pm-spin 720ms linear infinite;
  }

  &__text {
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-caption);
  }
}
</style>
