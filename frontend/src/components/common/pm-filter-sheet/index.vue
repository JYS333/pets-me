<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    title="筛选"
    :safe-area="true"
    aria-label="筛选"
    @update:model-value="handleVisibilityChange"
  >
    <view class="pm-filter-sheet">
      <view
        v-for="group in groups"
        :key="group.key"
        class="pm-filter-sheet__group"
      >
        <text class="pm-filter-sheet__title">{{ group.label }}</text>
        <view class="pm-filter-sheet__options">
          <view
            v-for="option in group.options"
            :key="option.value"
            class="pm-filter-sheet__option"
            :class="{
              'pm-filter-sheet__option--active': draft[group.key] === option.value,
            }"
            aria-role="radio"
            :aria-checked="draft[group.key] === option.value"
            hover-class="pm-filter-sheet__option--pressed"
            hover-stay-time="80"
            @tap="selectOption(group.key, option.value)"
          >
            {{ option.label }}
          </view>
        </view>
      </view>

    </view>
    <template #footer>
      <view class="pm-filter-sheet__actions">
        <view class="pm-filter-sheet__reset">
          <pm-button
            variant="ghost"
            block
            icon="eraser"
            @click="reset"
          >
            重置
          </pm-button>
        </view>
        <view class="pm-filter-sheet__confirm">
          <pm-button block icon="checked" @click="confirm">
            查看结果
          </pm-button>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { reactive, watch } from 'vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  groups: {
    type: Array,
    default: () => [],
  },
  value: {
    type: Object,
    default: () => ({}),
  },
})

const emit = defineEmits(['update:modelValue', 'confirm'])
const draft = reactive({})

function syncDraft() {
  Object.keys(draft).forEach(key => delete draft[key])

  props.groups.forEach(group => {
    const selectedValue = props.value[group.key]
    draft[group.key] =
      selectedValue ??
      group.options?.[0]?.value ??
      ''
  })
}

function handleVisibilityChange(visible) {
  emit('update:modelValue', visible)
}

function selectOption(groupKey, value) {
  draft[groupKey] = value
}

function reset() {
  props.groups.forEach(group => {
    draft[group.key] = group.options?.[0]?.value ?? ''
  })
  confirm()
}

function confirm() {
  emit('confirm', { ...draft })
  emit('update:modelValue', false)
}

watch(
  () => [props.modelValue, props.value, props.groups],
  () => {
    if (props.modelValue) syncDraft()
  },
  { deep: true, immediate: true },
)
</script>

<style lang="scss" scoped>
.pm-filter-sheet {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-6);

  &__group {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-2);
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-heading);
    font-weight: 650;
  }

  &__options {
    display: flex;
    flex-wrap: wrap;
    gap: var(--pm-space-2);
  }

  &__option {
    display: flex;
    min-width: 136rpx;
    min-height: 88rpx;
    align-items: center;
    justify-content: center;
    padding: 0 var(--pm-space-4);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body);
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-pill);
    transition:
      color var(--pm-duration-fast) ease,
      background-color var(--pm-duration-fast) ease,
      opacity var(--pm-duration-fast) ease;

    &--active {
      color: var(--pm-color-secondary-strong);
      background: var(--pm-color-secondary-soft);
      font-weight: 650;
    }

    &--pressed {
      opacity: 0.72;
    }
  }

  &__actions {
    display: grid;
    grid-template-columns: 220rpx minmax(0, 1fr);
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-2);
  }
}
</style>
