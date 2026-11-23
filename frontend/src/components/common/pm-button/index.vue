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
    @getphonenumber="handleGetPhoneNumber"
  >
    <pm-loading
      v-if="loading"
      class="pm-button__loading"
      :size="resolvedIconSize"
      :text="''"
    />
    <pm-icon
      v-else-if="icon"
      class="pm-button__icon"
      :name="icon"
      :size="resolvedIconSize"
      :rotate="iconRotate"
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
  icon: {
    type: String,
    default: '',
  },
  iconSize: {
    type: [Number, String],
    default: 0,
  },
  iconRotate: {
    type: [Number, String],
    default: 0,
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

const emit = defineEmits(['click', 'getphonenumber'])

const resolvedAriaLabel = computed(
  () => props.ariaLabel || props.label || undefined,
)
const resolvedIconSize = computed(() => {
  if (props.iconSize) return props.iconSize
  if (!props.icon) return 28
  return props.size === 'small' || props.size === 'compact' ? 26 : 30
})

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

function handleGetPhoneNumber(event) {
  if (props.disabled || props.loading) return
  emit('getphonenumber', event)
}
</script>

<style lang="scss" scoped>
.pm-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--pm-space-3);
  height: var(--pm-control-height);
  padding: 0 40rpx;
  color: var(--pm-button-color, var(--pm-color-text));
  font-size: 28rpx;
  font-weight: 650;
  line-height: 1;
  background: transparent;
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

  &--primary {
    color: var(--pm-button-color, var(--pm-color-on-primary));
    background: var(--pm-button-background, var(--pm-color-primary));
  }

  &--secondary {
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
    box-shadow: none;
  }

  &--outline {
    color: var(--pm-color-primary-strong);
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

  &__loading,
  &__icon {
    flex: 0 0 auto;
  }
}
</style>
