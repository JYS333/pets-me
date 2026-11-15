<template>
  <pm-popup
    :model-value="modelValue"
    mode="center"
    :z-index="zIndex"
    :closeable="false"
    :close-on-mask="closeOnMask"
    :safe-area="false"
    :title="title"
    @update:model-value="handleVisibilityChange"
  >
    <text v-if="content" class="pm-modal__content">{{ content }}</text>
    <slot />
    <template v-if="showFooter || $slots.footer" #footer>
      <view class="pm-modal__footer">
        <slot name="footer">
          <view
            class="pm-modal__actions"
            :class="{ 'pm-modal__actions--single': !showCancel }"
          >
            <view v-if="showCancel" class="pm-modal__action">
              <pm-button
                variant="ghost"
                block
                :disabled="cancelDisabled"
                @click="handleCancel"
              >
                {{ cancelText }}
              </pm-button>
            </view>
            <view class="pm-modal__action">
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
        </slot>
      </view>
    </template>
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
  showFooter: {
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
    default: 1000000,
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
  &__content {
    display: block;
    margin-top: var(--pm-space-4);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body);
    line-height: var(--pm-line-height-body);
    text-align: left;
  }

  &__actions {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--pm-space-3);

    &--single {
      grid-template-columns: 1fr;
    }
  }

  &__action {
    min-width: 0;
  }
}
</style>
