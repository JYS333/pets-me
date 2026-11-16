<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :title="title"
    :safe-area="true"
    aria-label="操作选项"
    @update:model-value="handleVisibilityChange"
  >
    <view class="pm-action-sheet">
      <view class="pm-action-sheet__list">
        <button
          v-for="action in actions"
          :key="action.value"
          class="pm-action-sheet__item"
          :class="{
            'pm-action-sheet__item--danger': action.danger,
            'pm-action-sheet__item--disabled': action.disabled,
            'pm-action-sheet__item--primary': action.tone === 'primary',
            'pm-action-sheet__item--muted': action.tone === 'muted',
          }"
          aria-role="button"
          :aria-disabled="Boolean(action.disabled)"
          :open-type="action.openType || undefined"
          hover-class="pm-action-sheet__item--pressed"
          hover-stay-time="80"
          @tap="selectAction(action)"
        >
          <view class="pm-action-sheet__content">
            <pm-icon
              v-if="action.icon"
              class="pm-action-sheet__icon"
              :name="action.icon"
              :size="30"
              :rotate="action.rotate || 0"
            />
            <view class="pm-action-sheet__copy">
              <text class="pm-action-sheet__label">{{ action.label }}</text>
              <text v-if="action.description" class="pm-action-sheet__description">
                {{ action.description }}
              </text>
            </view>
          </view>
        </button>
      </view>

    </view>
    <template #footer>
      <pm-button
        class="pm-action-sheet__cancel"
        variant="ghost"
        block
        @click="cancel"
      >
        {{ cancelText }}
      </pm-button>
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
    width: 100%;
    align-items: center;
    min-height: 104rpx;
    padding: var(--pm-space-3) var(--pm-space-4);
    color: var(--pm-color-text);
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-pill);
    text-align: center;
    transition:
      opacity var(--pm-duration-fast) ease,
      background-color var(--pm-duration-fast) ease;

    & + & {
      border-top: 0;
    }

    &--danger {
      color: var(--pm-color-danger);
    }

    &--primary {
      color: var(--pm-color-primary-strong);
      background: var(--pm-color-primary-soft);
    }

    &--muted {
      color: var(--pm-color-text-muted);
      background: var(--pm-color-background);
    }

    &--pressed {
      opacity: 0.7;
    }

    &--disabled {
      opacity: 0.42;
    }
  }

  &__content {
    display: flex;
    width: 100%;
    align-items: center;
    justify-content: center;
    gap: var(--pm-space-3);
  }

  &__icon {
    flex: 0 0 auto;
  }

  &__copy {
    display: flex;
    min-width: 0;
    align-items: flex-start;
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

}
</style>
