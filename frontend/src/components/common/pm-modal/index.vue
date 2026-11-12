<template>
  <pm-popup
    :model-value="modelValue"
    mode="center"
    :z-index="zIndex"
    :closeable="false"
    :close-on-mask="closeOnMask"
    :safe-area="false"
    @update:model-value="handleVisibilityChange"
  >
    <view class="pm-modal">
      <text v-if="title" class="pm-modal__title">{{ title }}</text>
      <text v-if="content" class="pm-modal__content">{{ content }}</text>
      <slot />
      <view class="pm-modal__actions">
        <pm-button
          v-if="showCancel"
          variant="ghost"
          block
          @click="handleCancel"
        >
          {{ cancelText }}
        </pm-button>
        <pm-button
          block
          @click="handleConfirm"
        >
          {{ confirmText }}
        </pm-button>
      </view>
    </view>
  </pm-popup>
</template>

<script setup>
const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  title: {
    type: String,
    default: '提示',
  },
  content: {
    type: String,
    default: '',
  },
  confirmText: {
    type: String,
    default: '确定',
  },
  cancelText: {
    type: String,
    default: '取消',
  },
  showCancel: {
    type: Boolean,
    default: true,
  },
  closeOnMask: {
    type: Boolean,
    default: false,
  },
  zIndex: {
    type: Number,
    default: 950,
  },
})

const emit = defineEmits(['update:modelValue', 'confirm', 'cancel'])

function handleVisibilityChange(visible) {
  emit('update:modelValue', visible)
}

function handleCancel() {
  emit('update:modelValue', false)
  emit('cancel')
}

function handleConfirm() {
  emit('confirm')
}
</script>

<style lang="scss" scoped>
.pm-modal {
  &__title {
    display: block;
    color: var(--pm-color-text);
    font-size: 34rpx;
    font-weight: 650;
    text-align: center;
  }

  &__content {
    display: block;
    margin-top: 24rpx;
    color: var(--pm-color-text-secondary);
    font-size: 27rpx;
    line-height: 1.7;
    text-align: center;
  }

  &__actions {
    display: flex;
    gap: 20rpx;
    margin-top: 40rpx;
  }
}
</style>
