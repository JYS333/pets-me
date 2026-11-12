<template>
  <view
    class="pm-field"
    :class="{
      'pm-field--focused': isFocused,
      'pm-field--error': Boolean(error),
      'pm-field--disabled': disabled,
    }"
  >
    <view v-if="label" class="pm-field__label-row">
      <text class="pm-field__label">{{ label }}</text>
      <text v-if="required" class="pm-field__required">必填</text>
    </view>

    <view class="pm-field__control">
      <view v-if="$slots.prefix" class="pm-field__prefix">
        <slot name="prefix" />
      </view>

      <textarea
        v-if="textarea"
        class="pm-field__input pm-field__textarea"
        :value="String(modelValue ?? '')"
        :placeholder="placeholder"
        :maxlength="maxlength"
        :auto-height="autoHeight"
        :disabled="disabled"
        :readonly="readonly"
        :cursor-spacing="20"
        :show-confirm-bar="false"
        :aria-label="ariaLabel || label || placeholder"
        @input="handleInput"
        @focus="handleFocus"
        @blur="handleBlur"
        @confirm="handleConfirm"
      />
      <input
        v-else
        class="pm-field__input"
        :value="String(modelValue ?? '')"
        :type="type"
        :password="password"
        :placeholder="placeholder"
        :maxlength="maxlength"
        :disabled="disabled"
        :readonly="readonly"
        :confirm-type="confirmType"
        :cursor-spacing="20"
        :aria-label="ariaLabel || label || placeholder"
        @input="handleInput"
        @focus="handleFocus"
        @blur="handleBlur"
        @confirm="handleConfirm"
      />

      <view
        v-if="clearable && currentValue && !disabled && !readonly"
        class="pm-field__clear"
        aria-role="button"
        aria-label="清空输入"
        @tap="clear"
      >
        ×
      </view>

      <view v-if="$slots.suffix" class="pm-field__suffix">
        <slot name="suffix" />
      </view>
    </view>

    <text v-if="error" class="pm-field__message pm-field__message--error">
      {{ error }}
    </text>
    <text v-else-if="hint" class="pm-field__message">{{ hint }}</text>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  modelValue: {
    type: [String, Number],
    default: '',
  },
  label: {
    type: String,
    default: '',
  },
  placeholder: {
    type: String,
    default: '',
  },
  type: {
    type: String,
    default: 'text',
  },
  password: {
    type: Boolean,
    default: false,
  },
  textarea: {
    type: Boolean,
    default: false,
  },
  autoHeight: {
    type: Boolean,
    default: true,
  },
  maxlength: {
    type: Number,
    default: 140,
  },
  confirmType: {
    type: String,
    default: 'done',
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  readonly: {
    type: Boolean,
    default: false,
  },
  clearable: {
    type: Boolean,
    default: false,
  },
  required: {
    type: Boolean,
    default: false,
  },
  error: {
    type: String,
    default: '',
  },
  hint: {
    type: String,
    default: '',
  },
  ariaLabel: {
    type: String,
    default: '',
  },
})

const emit = defineEmits([
  'update:modelValue',
  'focus',
  'blur',
  'confirm',
  'clear',
])

const isFocused = ref(false)
const currentValue = computed(() => String(props.modelValue ?? ''))

function handleInput(event) {
  emit('update:modelValue', event.detail.value)
}

function handleFocus(event) {
  isFocused.value = true
  emit('focus', event)
}

function handleBlur(event) {
  isFocused.value = false
  emit('blur', event)
}

function handleConfirm(event) {
  emit('confirm', event.detail.value)
}

function clear() {
  emit('update:modelValue', '')
  emit('clear')
}
</script>

<style lang="scss" scoped>
.pm-field {
  width: 100%;

  &__label-row {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
    margin-bottom: var(--pm-space-3);
    padding-left: 4rpx;
  }

  &__label {
    color: var(--pm-color-text);
    font-size: 26rpx;
    font-weight: 600;
  }

  &__required {
    color: var(--pm-color-primary);
    font-size: 20rpx;
  }

  &__control {
    display: flex;
    align-items: center;
    min-height: var(--pm-control-height);
    padding: 0 var(--pm-space-5);
    background: var(--pm-color-surface);
    border: 2rpx solid transparent;
    border-radius: var(--pm-radius-md);
    transition:
      border-color var(--pm-duration-fast) ease,
      background var(--pm-duration-fast) ease;
  }

  &__input {
    flex: 1;
    min-width: 0;
    min-height: 48rpx;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    line-height: 1.5;
  }

  &__textarea {
    min-height: 176rpx;
    padding: var(--pm-space-5) 0;
  }

  &__prefix,
  &__suffix {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
  }

  &__prefix {
    margin-right: var(--pm-space-3);
  }

  &__suffix {
    margin-left: var(--pm-space-3);
  }

  &__clear {
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: var(--pm-control-height);
    height: var(--pm-control-height);
    margin-right: calc(var(--pm-space-5) * -1);
    color: var(--pm-color-text-muted);
    font-size: 36rpx;
    line-height: 1;
  }

  &__message {
    display: block;
    margin-top: var(--pm-space-2);
    padding-left: 4rpx;
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.55;

    &--error {
      color: var(--pm-color-danger);
    }
  }

  &--focused &__control {
    border-color: var(--pm-color-focus);
    background: var(--pm-color-surface);
  }

  &--error &__control {
    background: var(--pm-color-danger-soft);
  }

  &--disabled {
    opacity: 0.56;
  }
}
</style>
