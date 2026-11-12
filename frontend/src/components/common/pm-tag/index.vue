<template>
  <view
    class="pm-tag"
    :class="[
      `pm-tag--${tone}`,
      `pm-tag--${variant}`,
      `pm-tag--${size}`,
    ]"
  >
    <slot name="prefix">
      <view v-if="dot" class="pm-tag__dot" aria-hidden="true" />
    </slot>
    <text v-if="label" class="pm-tag__label">{{ label }}</text>
    <slot />
  </view>
</template>

<script setup>
defineProps({
  label: {
    type: String,
    default: '',
  },
  tone: {
    type: String,
    default: 'neutral',
  },
  variant: {
    type: String,
    default: 'soft',
  },
  size: {
    type: String,
    default: 'medium',
  },
  dot: {
    type: Boolean,
    default: false,
  },
})
</script>

<style lang="scss" scoped>
.pm-tag {
  display: inline-flex;
  align-items: center;
  align-self: flex-start;
  gap: 8rpx;
  min-height: 48rpx;
  padding: 6rpx 16rpx;
  color: var(--pm-color-text-secondary);
  font-size: var(--pm-font-size-caption);
  font-weight: 600;
  line-height: 1.25;
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-pill);

  &--small {
    min-height: 40rpx;
    padding: 4rpx 12rpx;
    font-size: 20rpx;
  }

  &--large {
    min-height: 56rpx;
    padding: 8rpx 20rpx;
    font-size: 24rpx;
  }

  &--primary {
    color: var(--pm-color-primary-strong);
    background: var(--pm-color-primary-soft);
  }

  &--sage,
  &--success {
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
  }

  &--danger {
    color: var(--pm-color-danger);
    background: var(--pm-color-danger-soft);
  }

  &--solid {
    color: #fff;
    background: var(--pm-color-primary);
  }

  &--solid.pm-tag--sage,
  &--solid.pm-tag--success {
    background: var(--pm-color-secondary-strong);
  }

  &--solid.pm-tag--danger {
    background: var(--pm-color-danger);
  }

  &--outline {
    color: var(--pm-color-text-secondary);
    background: transparent;
    border: 2rpx solid var(--pm-color-border);
  }

  &__dot {
    width: 10rpx;
    height: 10rpx;
    background: currentColor;
    border-radius: 50%;
  }

  &__label {
    line-height: inherit;
  }
}
</style>
