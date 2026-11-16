<template>
  <view
    class="pm-field"
    :class="{
      'pm-field--focused': isFocused,
      'pm-field--error': Boolean(error),
      'pm-field--disabled': disabled,
      'pm-field--plain': variant === 'plain',
    }"
  >
    <view v-if="label" class="pm-field__label-row">
      <text class="pm-field__label">{{ label }}</text>
      <text v-if="required" class="pm-required-label">REQUIRED</text>
    </view>

    <view class="pm-field__control" :style="controlStyle">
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
        <pm-icon name="close-fill" :size="32" />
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
  variant: {
    type: String,
    default: 'filled',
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
  controlRadius: {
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
const controlStyle = computed(() => (
  props.controlRadius ? { borderRadius: props.controlRadius } : {}
))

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
@import './index.scss';
</style>
