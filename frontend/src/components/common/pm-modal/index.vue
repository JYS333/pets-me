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
          :disabled="cancelDisabled"
          @click="handleCancel"
        >
          {{ cancelText }}
        </pm-button>
        <pm-button
          block
          :variant="danger ? 'danger' : 'primary'"
          :loading="loading"
          :disabled="confirmDisabled"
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
  danger: {
    type: Boolean,
    default: false,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  confirmDisabled: {
    type: Boolean,
    default: false,
  },
  cancelDisabled: {
    type: Boolean,
    default: false,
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
    font-size: var(--pm-font-size-title);
    font-weight: 650;
    text-align: center;
  }

  &__content {
    display: block;
    margin-top: var(--pm-space-5);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body);
    line-height: var(--pm-line-height-body);
    text-align: center;
  }

  &__actions {
    display: flex;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-6);
  }
}
</style>
