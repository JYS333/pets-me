<template>
  <view
    class="pm-search-bar"
    :class="{
      'pm-search-bar--focused': isFocused,
      'pm-search-bar--disabled': disabled,
    }"
  >
    <view
      v-if="scopeLabel"
      class="pm-search-bar__scope"
      aria-role="button"
      :aria-label="scopeAriaLabel || `切换搜索类型，当前搜索${scopeLabel}`"
      :aria-disabled="disabled"
      hover-class="pm-search-bar__scope--pressed"
      @tap="selectScope"
    >
      <text>{{ scopeLabel }}</text>
      <pm-icon name="transfer" :size="22" />
    </view>

    <view class="pm-search-bar__input-wrap">
      <pm-icon class="pm-search-bar__search-icon" name="search" :size="28" />
      <input
        class="pm-search-bar__input"
        :value="String(modelValue ?? '')"
        :placeholder="placeholder"
        :disabled="disabled"
        :maxlength="maxlength"
        confirm-type="search"
        :cursor-spacing="20"
        :aria-label="ariaLabel || placeholder"
        @input="handleInput"
        @focus="handleFocus"
        @blur="handleBlur"
        @confirm="submit"
      />
      <view
        v-if="modelValue && !disabled"
        class="pm-search-bar__clear"
        aria-role="button"
        aria-label="清空搜索"
        @tap="handleClear"
      >
        <pm-icon name="close-fill" :size="28" />
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'

const props = defineProps({
  modelValue: {
    type: String,
    default: '',
  },
  placeholder: {
    type: String,
    default: '搜索宠物、用户或话题',
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  maxlength: {
    type: Number,
    default: 40,
  },
  ariaLabel: {
    type: String,
    default: '',
  },
  scopeLabel: {
    type: String,
    default: '',
  },
  scopeAriaLabel: {
    type: String,
    default: '',
  },
})

const emit = defineEmits([
  'update:modelValue',
  'search',
  'clear',
  'scope-click',
])
const isFocused = ref(false)

function handleInput(event) {
  emit('update:modelValue', event.detail.value)
}

function handleFocus() {
  isFocused.value = true
}

function handleBlur() {
  isFocused.value = false
}

function submit(event) {
  emit('search', String(event.detail.value || '').trim())
}

function handleClear() {
  emit('update:modelValue', '')
  emit('clear')
}

function selectScope() {
  if (props.disabled) return
  emit('scope-click')
}
</script>

<style lang="scss" scoped>
.pm-search-bar {
  display: flex;
  width: 100%;
  min-height: 72rpx;
  align-items: center;
  overflow: hidden;
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-pill);
  transition: box-shadow var(--pm-duration-fast) ease;

  &--focused {
    box-shadow: 0 0 0 4rpx var(--pm-color-focus);
  }

  &--disabled {
    opacity: 0.56;
  }

  &__scope {
    display: flex;
    height: 72rpx;
    min-width: 120rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    gap: 4rpx;
    padding: 0 var(--pm-space-3);
    color: var(--pm-color-secondary-strong);
    font-size: 23rpx;
    font-weight: 650;
    background: var(--pm-color-surface);

    &--pressed {
      opacity: 0.58;
    }
  }

  &__input-wrap {
    display: flex;
    min-width: 0;
    height: 72rpx;
    align-items: center;
    flex: 1;
    gap: var(--pm-space-2);
    padding: 0 var(--pm-space-3);
  }

  &__search-icon {
    flex: 0 0 auto;
    color: var(--pm-color-text-muted);
  }

  &__input {
    min-width: 0;
    height: 72rpx;
    flex: 1;
    color: var(--pm-color-text);
    font-size: 24rpx;
    line-height: 72rpx;
  }

  &__clear {
    display: flex;
    width: 56rpx;
    height: 56rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-text-muted);
  }
}
</style>
