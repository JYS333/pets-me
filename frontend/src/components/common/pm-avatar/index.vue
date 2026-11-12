<template>
  <view
    class="pm-avatar"
    :class="[
      `pm-avatar--${shape}`,
      { 'pm-avatar--bordered': bordered },
    ]"
    :style="avatarStyle"
  >
    <pm-image
      :src="resolvedSrc"
      width="100%"
      height="100%"
      :radius="0"
      mode="aspectFill"
      :show-skeleton="showSkeleton"
      :image-label="imageLabel || name || '用户头像'"
      :retryable="false"
    >
      <template #error>
        <text class="pm-avatar__fallback" :style="fallbackStyle">
          {{ initial }}
        </text>
      </template>
    </pm-image>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  src: {
    type: String,
    default: '',
  },
  fallbackSrc: {
    type: String,
    default: '/static/images/default-avatar.png',
  },
  name: {
    type: String,
    default: '',
  },
  size: {
    type: Number,
    default: 88,
  },
  shape: {
    type: String,
    default: 'circle',
  },
  bordered: {
    type: Boolean,
    default: false,
  },
  showSkeleton: {
    type: Boolean,
    default: true,
  },
  imageLabel: {
    type: String,
    default: '',
  },
})

const initial = computed(() => props.name.trim().slice(0, 1) || '宠')
const resolvedSrc = computed(() => props.src || props.fallbackSrc)
const avatarStyle = computed(() => ({
  width: `${props.size}rpx`,
  height: `${props.size}rpx`,
}))
const fallbackStyle = computed(() => ({
  fontSize: `${Math.max(20, Math.round(props.size * 0.36))}rpx`,
}))
</script>

<style lang="scss" scoped>
.pm-avatar {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: var(--pm-color-primary-strong);
  background: var(--pm-color-primary-soft);

  &--circle {
    border-radius: 50%;
  }

  &--rounded {
    border-radius: var(--pm-radius-md);
  }

  &--bordered {
    border: 4rpx solid var(--pm-color-surface);
    box-shadow: 0 0 0 2rpx var(--pm-color-border);
  }

  &__fallback {
    color: inherit;
    font-size: 32rpx;
    font-weight: 650;
  }
}
</style>
