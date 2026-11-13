<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :title="title"
    :closeable="false"
    :close-on-mask="closeOnMask"
    :safe-area="true"
    aria-label="操作选项"
    @update:model-value="handleVisibilityChange"
  >
    <view class="pm-action-sheet">
      <view class="pm-action-sheet__list">
        <view
          v-for="action in actions"
          :key="action.value"
          class="pm-action-sheet__item"
          :class="{
            'pm-action-sheet__item--danger': action.danger,
            'pm-action-sheet__item--disabled': action.disabled,
          }"
          aria-role="button"
          :aria-disabled="Boolean(action.disabled)"
          @tap="selectAction(action)"
        >
          <view class="pm-action-sheet__copy">
            <text class="pm-action-sheet__label">{{ action.label }}</text>
            <text v-if="action.description" class="pm-action-sheet__description">
              {{ action.description }}
            </text>
          </view>
        </view>
      </view>

      <pm-button
        class="pm-action-sheet__cancel"
        variant="ghost"
        block
        @click="cancel"
      >
        {{ cancelText }}
      </pm-button>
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
    default: '',
  },
  actions: {
    type: Array,
    default: () => [],
  },
  cancelText: {
    type: String,
    default: '取消',
  },
  closeOnMask: {
    type: Boolean,
    default: true,
  },
})

const emit = defineEmits(['update:modelValue', 'select', 'cancel'])

function handleVisibilityChange(visible) {
  emit('update:modelValue', visible)
}

function selectAction(action) {
  if (action.disabled) return
  emit('update:modelValue', false)
  emit('select', action)
}

function cancel() {
  emit('update:modelValue', false)
  emit('cancel')
}
</script>

<style lang="scss" scoped>
.pm-action-sheet {
  padding-top: var(--pm-space-2);

  &__list {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-1);
  }

  &__item {
    display: flex;
    align-items: center;
    min-height: 104rpx;
    padding: var(--pm-space-3) var(--pm-space-4);
    color: var(--pm-color-text);
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);
    text-align: center;

    & + & {
      border-top: 0;
    }

    &--danger {
      color: var(--pm-color-danger);
    }

    &--disabled {
      opacity: 0.42;
    }
  }

  &__copy {
    display: flex;
    align-items: center;
    flex: 1;
    flex-direction: column;
    gap: 6rpx;
  }

  &__label {
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.35;
  }

  &__description {
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.45;
  }

  &__cancel {
    margin-top: var(--pm-space-4);
  }
}
</style>
