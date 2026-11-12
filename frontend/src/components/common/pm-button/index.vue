<template>
  <button
    class="pm-button"
    :class="buttonClasses"
    :disabled="disabled || loading"
    :open-type="openType"
    :aria-label="resolvedAriaLabel"
    :aria-disabled="disabled || loading"
    hover-class="pm-button--pressed"
    @tap="handleTap"
  >
    <pm-loading
      v-if="loading"
      class="pm-button__loading"
      :size="28"
      :text="''"
    />
    <slot>{{ label }}</slot>
  </button>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  label: {
    type: String,
    default: '',
  },
  variant: {
    type: String,
    default: 'primary',
  },
  size: {
    type: String,
    default: 'medium',
  },
  block: {
    type: Boolean,
    default: false,
  },
  round: {
    type: Boolean,
    default: true,
  },
  iconOnly: {
    type: Boolean,
    default: false,
  },
  ariaLabel: {
    type: String,
    default: '',
  },
  loading: {
    type: Boolean,
    default: false,
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  openType: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['click'])

const resolvedAriaLabel = computed(
  () => props.ariaLabel || props.label || undefined,
)

const buttonClasses = computed(() => [
  `pm-button--${props.variant}`,
  `pm-button--${props.size}`,
  {
    'pm-button--block': props.block,
    'pm-button--round': props.round,
    'pm-button--icon-only': props.iconOnly,
    'pm-button--disabled': props.disabled || props.loading,
  },
])

function handleTap(event) {
  if (props.disabled || props.loading) return
  emit('click', event)
}
</script>

<style lang="scss" scoped>
.pm-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  height: var(--pm-control-height);
  padding: 0 36rpx;
  color: #fff;
  font-size: 28rpx;
  font-weight: 600;
  background: var(--pm-color-primary);
  box-shadow: var(--pm-shadow-button);
  transition:
    opacity 160ms ease,
    transform 160ms ease,
    box-shadow 160ms ease;

  &--round {
    border-radius: var(--pm-radius-pill);
  }

  &--block {
    width: 100%;
  }

  &--small {
    height: var(--pm-control-height);
    padding: 0 24rpx;
    font-size: 24rpx;
  }

  &--large {
    height: 96rpx;
    font-size: 30rpx;
  }

  &--secondary {
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
    box-shadow: none;
  }

  &--outline {
    color: var(--pm-color-primary);
    background: var(--pm-color-surface);
    border: 2rpx solid var(--pm-color-primary-soft);
    box-shadow: none;
  }

  &--ghost {
    color: var(--pm-color-text);
    background: var(--pm-color-surface-muted);
    box-shadow: none;
  }

  &--danger {
    color: #fff;
    background: var(--pm-color-danger);
    box-shadow: 0 12rpx 28rpx rgba(216, 80, 66, 0.18);
  }

  &--icon-only {
    width: var(--pm-control-height);
    padding: 0;
  }

  &--pressed {
    opacity: 0.88;
    transform: scale(0.98);
    box-shadow: none;
  }

  &--disabled {
    opacity: 0.46;
    box-shadow: none;
  }

  &__loading {
    width: 28rpx;
    height: 28rpx;
  }
}
</style>
