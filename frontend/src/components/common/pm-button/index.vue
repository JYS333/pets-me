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
  pill: {
    type: Boolean,
    default: false,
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
    'pm-button--pill': props.pill,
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
  gap: var(--pm-space-2);
  height: var(--pm-control-height);
  padding: 0 40rpx;
  color: var(--pm-button-color, #fff);
  font-size: 28rpx;
  font-weight: 650;
  line-height: 1;
  background: var(--pm-button-background, var(--pm-color-primary));
  box-shadow: var(--pm-button-shadow, none);
  transition:
    opacity var(--pm-duration-fast) ease,
    transform var(--pm-duration-fast) ease,
    background-color var(--pm-duration-fast) ease;

  &--round {
    border-radius: var(--pm-radius-button);
  }

  &--pill {
    border-radius: var(--pm-radius-pill);
  }

  &--block {
    width: 100%;
  }

  &--small {
    height: var(--pm-control-height);
    padding: 0 24rpx;
    font-size: var(--pm-font-size-caption);
  }

  &--compact {
    height: 88rpx;
    padding: 0 32rpx;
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
    background: var(--pm-color-primary-soft);
    box-shadow: none;
  }

  &--ghost {
    color: var(--pm-color-text);
    background: var(--pm-color-surface-muted);
    box-shadow: none;
  }

  &--bare {
    color: var(--pm-color-text);
    background: transparent;
    box-shadow: none;
  }

  &--danger {
    color: #fff;
    background: var(--pm-color-danger);
    box-shadow: none;
  }

  &--icon-only {
    width: 88rpx;
    height: 88rpx;
    padding: 0;
  }

  &--icon-only.pm-button--round {
    border-radius: 50%;
  }

  &--pressed {
    opacity: 0.9;
    transform: scale(0.985);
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
