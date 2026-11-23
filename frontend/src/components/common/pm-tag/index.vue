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
  gap: var(--pm-space-1);
  min-height: 44rpx;
  padding: 4rpx 16rpx;
  color: var(--pm-color-text-secondary);
  font-size: var(--pm-font-size-caption);
  font-weight: 600;
  line-height: 1.4;
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-tag);

  &--small {
    min-height: 36rpx;
    padding: 4rpx 12rpx;
    font-size: 22rpx;
  }

  &--large {
    min-height: 52rpx;
    padding: 8rpx 20rpx;
    font-size: var(--pm-font-size-caption);
  }

  &--primary,
  &--highlight {
    color: var(--pm-color-highlight-strong);
    background: var(--pm-color-highlight-soft);
  }

  &--sage {
    color: var(--pm-color-highlight-strong);
    background: var(--pm-color-highlight-soft);
  }

  &--success {
    color: var(--pm-color-success);
    background: var(--pm-color-success-soft);
  }

  &--danger {
    color: var(--pm-color-danger);
    background: var(--pm-color-danger-soft);
  }

  &--solid {
    color: var(--pm-color-on-highlight-solid);
    background: var(--pm-color-highlight-solid);
  }

  &--solid.pm-tag--highlight,
  &--solid.pm-tag--sage {
    color: var(--pm-color-on-highlight-solid);
    background: var(--pm-color-highlight-solid);
  }

  &--solid.pm-tag--success {
    color: #ffffff;
    background: var(--pm-color-success);
  }

  &--solid.pm-tag--danger {
    background: var(--pm-color-danger);
  }

  &--outline {
    color: var(--pm-color-text-secondary);
    background: var(--pm-color-surface);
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
