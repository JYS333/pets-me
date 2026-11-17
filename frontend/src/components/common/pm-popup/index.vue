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
        v-if="showCloseIcon"
        class="pm-popup__close"
        aria-role="button"
        aria-label="关闭"
        @tap="close"
      >
        <pm-icon name="close" :size="30" />
      </view>
      <view class="pm-popup__body">
        <view v-if="title" class="pm-popup__heading">
          <text class="pm-popup__title pm-font-lingxin">{{ title }}</text>
        </view>
        <slot />
      </view>
      <view v-if="$slots.footer" class="pm-popup__footer">
        <slot name="footer" />
      </view>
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
  panelHeight: {
    type: String,
    default: '',
  },
  zIndex: {
    type: Number,
    default: 999999,
  },
})

const emit = defineEmits(['update:modelValue', 'close'])

const panelStyle = computed(() => ({
  ...(props.panelHeight ? { height: props.panelHeight } : {}),
  maxHeight: props.maxHeight,
}))
const showCloseIcon = computed(
  () => props.mode !== 'bottom' && props.closeable,
)

function close() {
  emit('update:modelValue', false)
  emit('close')
}

function handleMaskTap() {
  if (props.mode === 'bottom' || props.closeOnMask) close()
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
    animation: pm-fade-in var(--pm-duration-base) ease-out both;
  }

  &__panel {
    position: absolute;
    display: flex;
    min-height: 0;
    overflow: hidden;
    flex-direction: column;
    background: var(--pm-color-surface);
    box-shadow: var(--pm-shadow-float);

    &--bottom {
      right: 0;
      bottom: 0;
      left: 0;
      width: 100%;
      padding: 0;
      border-radius: var(--pm-radius-sheet);
      animation: pm-slide-up var(--pm-duration-slow) ease-out both;
    }

    &--center {
      top: 50%;
      left: 50%;
      width: 620rpx;
      padding: 0;
      border-radius: var(--pm-radius-card);
      transform: translate(-50%, -50%);
      animation: pm-popup-center-in var(--pm-duration-base) ease-out both;
    }

  }

  &__body {
    display: flex;
    min-height: 0;
    padding: 48rpx 32rpx 0;
    flex: 1;
    flex-direction: column;
    overflow: auto;
    box-sizing: border-box;
  }

  &__footer {
    width: 100%;
    padding: 24rpx 32rpx 68rpx;
    flex: 0 0 auto;
    box-sizing: border-box;
  }

  &__panel--center &__footer {
    padding-bottom: 48rpx;
  }

  &__handle {
    position: absolute;
    top: 14rpx;
    left: 50%;
    width: 68rpx;
    height: 8rpx;
    background: var(--pm-color-text-muted);
    border-radius: var(--pm-radius-pill);
    transform: translateX(-50%);
  }

  &__close {
    position: absolute;
    top: 12rpx;
    right: 20rpx;
    z-index: 2;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 96rpx;
    height: 96rpx;
    color: var(--pm-color-text-secondary);
    background: transparent;
    border-radius: 50%;
  }

  &__heading {
    flex: 0 0 auto;
    margin-bottom: 32rpx;
    padding-right: 88rpx;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 700;
    line-height: 40rpx;
    text-align: left;
  }
}
</style>
