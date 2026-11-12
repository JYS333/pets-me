<template>
  <view
    v-if="modelValue"
    class="pm-popup"
    :style="{ zIndex }"
    aria-role="dialog"
    aria-modal="true"
    :aria-label="ariaLabel || title || '弹窗'"
  >
    <view
      class="pm-popup__mask"
      @touchmove.stop.prevent
      @tap="handleMaskTap"
    />
    <view
      class="pm-popup__panel"
      :class="[`pm-popup__panel--${mode}`, { 'pm-popup__panel--safe-bottom': safeArea }]"
      :style="panelStyle"
      @touchmove.stop
    >
      <view v-if="mode === 'bottom'" class="pm-popup__handle" aria-hidden="true" />
      <view
        v-if="closeable"
        class="pm-popup__close"
        aria-role="button"
        aria-label="关闭"
        @tap="close"
      >
        ×
      </view>
      <view v-if="title" class="pm-popup__heading">
        <text class="pm-popup__title">{{ title }}</text>
      </view>
      <slot />
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  mode: {
    type: String,
    default: 'bottom',
  },
  title: {
    type: String,
    default: '',
  },
  ariaLabel: {
    type: String,
    default: '',
  },
  closeable: {
    type: Boolean,
    default: true,
  },
  closeOnMask: {
    type: Boolean,
    default: true,
  },
  safeArea: {
    type: Boolean,
    default: true,
  },
  maxHeight: {
    type: String,
    default: '80vh',
  },
  zIndex: {
    type: Number,
    default: 900,
  },
})

const emit = defineEmits(['update:modelValue', 'close'])

const panelStyle = computed(() => ({
  maxHeight: props.maxHeight,
}))

function close() {
  emit('update:modelValue', false)
  emit('close')
}

function handleMaskTap() {
  if (props.closeOnMask) close()
}
</script>

<style lang="scss" scoped>
.pm-popup {
  position: fixed;
  inset: 0;

  &__mask {
    position: absolute;
    inset: 0;
    background: var(--pm-mask);
    animation: pm-fade-in 180ms ease-out both;
  }

  &__panel {
    position: absolute;
    overflow: auto;
    background: var(--pm-color-surface);
    box-shadow: var(--pm-shadow-float);

    &--bottom {
      right: 0;
      bottom: 0;
      left: 0;
      width: 100%;
      padding: 44rpx var(--pm-space-6) var(--pm-space-6);
      border-radius: var(--pm-radius-sheet);
      animation: pm-slide-up 220ms ease-out both;
    }

    &--center {
      top: 50%;
      left: 50%;
      width: 620rpx;
      padding: var(--pm-space-7) 36rpx 36rpx;
      border-radius: var(--pm-radius-card);
      transform: translate(-50%, -50%);
      animation: pm-popup-center-in 220ms ease-out both;
    }

    &--safe-bottom {
      padding-bottom: calc(32rpx + env(safe-area-inset-bottom));
    }
  }

  &__handle {
    position: absolute;
    top: 14rpx;
    left: 50%;
    width: 68rpx;
    height: 8rpx;
    background: var(--pm-color-border);
    border-radius: var(--pm-radius-pill);
    transform: translateX(-50%);
  }

  &__close {
    position: absolute;
    top: 4rpx;
    right: 4rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 88rpx;
    height: 88rpx;
    color: var(--pm-color-text-secondary);
    font-size: 38rpx;
    line-height: 1;
    background: var(--pm-color-surface-muted);
    border-radius: 50%;
  }

  &__heading {
    padding: 0 88rpx 12rpx 0;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 650;
    line-height: var(--pm-line-height-tight);
  }
}
</style>
