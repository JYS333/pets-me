<template>
  <view
    class="pm-switch"
    :class="{
      'pm-switch--checked': modelValue,
      'pm-switch--disabled': disabled,
    }"
    aria-role="switch"
    :aria-label="ariaLabel || undefined"
    :aria-checked="modelValue"
    :aria-disabled="disabled"
    @tap="toggle"
  >
    <view class="pm-switch__track">
      <view class="pm-switch__thumb" />
    </view>
  </view>
</template>

<script setup>
const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  ariaLabel: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'change'])

function toggle() {
  if (props.disabled) return
  const nextValue = !props.modelValue
  emit('update:modelValue', nextValue)
  emit('change', nextValue)
}
</script>

<style lang="scss" scoped>
.pm-switch {
  display: flex;
  width: var(--pm-control-height);
  height: var(--pm-control-height);
  align-items: center;
  justify-content: center;

  &__track {
    position: relative;
    width: 76rpx;
    height: 44rpx;
    background: var(--pm-color-border);
    border-radius: var(--pm-radius-pill);
    transition: background var(--pm-duration-fast) ease;
  }

  &__thumb {
    position: absolute;
    top: 6rpx;
    left: 6rpx;
    width: 32rpx;
    height: 32rpx;
    background: var(--pm-color-surface);
    border-radius: 50%;
    box-shadow: 0 4rpx 12rpx rgba(80, 57, 38, 0.16);
    transition: transform var(--pm-duration-fast) ease;
  }

  &--checked &__track {
    background: var(--pm-color-highlight-solid);
  }

  &--checked &__thumb {
    transform: translateX(32rpx);
  }

  &--disabled {
    opacity: 0.46;
  }
}
</style>
