<template>
  <view
    v-if="visible"
    class="pm-loading"
    :class="{
      'pm-loading--fullscreen': fullscreen,
      'pm-loading--inline': !fullscreen,
    }"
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
    background: rgba(251, 247, 242, 0.82);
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
    gap: 12rpx;
  }

  &__spinner {
    border: 4rpx solid rgba(232, 111, 74, 0.2);
    border-top-color: var(--pm-color-primary);
    border-radius: 50%;
    animation: pm-spin 700ms linear infinite;
  }

  &__text {
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
  }
}
</style>
