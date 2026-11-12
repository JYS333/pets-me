<template>
  <pm-input
    class="pm-search-bar"
    :model-value="modelValue"
    :placeholder="placeholder"
    :disabled="disabled"
    :maxlength="maxlength"
    confirm-type="search"
    :clearable="true"
    :aria-label="ariaLabel || placeholder"
    @update:model-value="handleUpdate"
    @confirm="submit"
    @clear="handleClear"
  >
    <template #prefix>
      <view class="pm-search-bar__icon" aria-hidden="true">
        <view class="pm-search-bar__lens" />
        <view class="pm-search-bar__handle" />
      </view>
    </template>
  </pm-input>
</template>

<script setup>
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
})

const emit = defineEmits(['update:modelValue', 'search', 'clear'])

function handleUpdate(value) {
  emit('update:modelValue', value)
}

function submit(value) {
  emit('search', String(value || '').trim())
}

function handleClear() {
  emit('clear')
}
</script>

<style lang="scss" scoped>
.pm-search-bar {
  &__icon {
    position: relative;
    width: 30rpx;
    height: 30rpx;
    color: var(--pm-color-text-muted);
  }

  &__lens {
    width: 20rpx;
    height: 20rpx;
    border: 3rpx solid currentColor;
    border-radius: 50%;
  }

  &__handle {
    position: absolute;
    right: 1rpx;
    bottom: 2rpx;
    width: 13rpx;
    height: 3rpx;
    background: currentColor;
    border-radius: var(--pm-radius-pill);
    transform: rotate(45deg);
  }
}
</style>
