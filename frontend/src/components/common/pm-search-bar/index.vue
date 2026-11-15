<template>
  <pm-input
    class="pm-search-bar"
    :model-value="modelValue"
    :placeholder="placeholder"
    :disabled="disabled"
    :maxlength="maxlength"
    control-radius="var(--pm-radius-pill)"
    confirm-type="search"
    :clearable="true"
    :aria-label="ariaLabel || placeholder"
    @update:model-value="handleUpdate"
    @confirm="submit"
    @clear="handleClear"
  >
    <template #prefix>
      <pm-icon
        class="pm-search-bar__icon"
        name="search"
        :size="30"
      />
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
    color: var(--pm-color-text-muted);
  }
}
</style>
