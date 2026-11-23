<template>
  <scroll-view
    class="pm-tabs"
    scroll-x
    :show-scrollbar="false"
    :scroll-into-view="activeScrollId"
    scroll-with-animation
    enable-flex
  >
    <view class="pm-tabs__track">
      <view
        v-for="(item, index) in normalizedItems"
        :id="getTabId(index)"
        :key="item.value"
        class="pm-tabs__item"
        :class="{
          'pm-tabs__item--active': item.value === modelValue,
          'pm-tabs__item--disabled': item.disabled,
          'pm-tabs__item--tone-secondary': item.tone === 'secondary',
        }"
        aria-role="tab"
        :aria-selected="item.value === modelValue"
        :aria-disabled="item.disabled"
        @tap="select(item)"
      >
        <text class="pm-tabs__label">{{ item.label }}</text>
        <text v-if="item.count !== null" class="pm-tabs__count">
          {{ item.count }}
        </text>
      </view>
    </view>
  </scroll-view>
</template>

<script setup>
import { computed, getCurrentInstance } from 'vue'

const props = defineProps({
  modelValue: {
    type: [String, Number],
    default: '',
  },
  items: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['update:modelValue', 'change'])
const instance = getCurrentInstance()

const normalizedItems = computed(() =>
  props.items.map(item => {
    if (typeof item === 'string' || typeof item === 'number') {
      return {
        label: String(item),
        value: item,
        count: null,
        disabled: false,
      }
    }

    return {
      label: item.label ?? String(item.value ?? ''),
      value: item.value ?? item.label,
      count: item.count ?? null,
      disabled: Boolean(item.disabled),
      tone: item.tone === 'secondary' ? 'secondary' : 'primary',
    }
  }),
)

const activeScrollId = computed(() => {
  const index = normalizedItems.value.findIndex(
    item => item.value === props.modelValue,
  )
  return index >= 0 ? getTabId(index) : ''
})

function getTabId(index) {
  return `pm-tab-${instance.uid}-${index}`
}

function select(item) {
  if (item.disabled || item.value === props.modelValue) return
  emit('update:modelValue', item.value)
  emit('change', item)
}
</script>

<style lang="scss" scoped>
.pm-tabs {
  width: 100%;
  white-space: nowrap;

  &__track {
    display: inline-flex;
    gap: 44rpx;
    min-width: 100%;
  }

  &__item {
    position: relative;
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    gap: 8rpx;
    min-height: var(--pm-control-height);
    padding: 0;
    color: var(--pm-color-text-muted);
    font-size: 28rpx;
    font-weight: 500;
    transition:
      color var(--pm-duration-fast) ease;

    &--active {
      color: var(--pm-color-text);
      font-weight: 650;

      &::after {
        content: '';
        position: absolute;
        bottom: 12rpx;
        left: 50%;
        width: 48rpx;
        height: 6rpx;
        margin-left: -24rpx;
        background: var(--pm-color-highlight-strong);
        border-radius: var(--pm-radius-pill);
        animation: pm-tab-indicator-in 180ms var(--pm-easing-out) both;
      }
    }

    &--active.pm-tabs__item--tone-secondary {
      &::after {
        background: var(--pm-color-highlight-strong);
      }
    }

    &--disabled {
      opacity: 0.42;
    }
  }

  &__label {
    line-height: 1;
  }

  &__count {
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
    line-height: 1;
  }
}

@keyframes pm-tab-indicator-in {
  from {
    opacity: 0;
    transform: translateX(32rpx) scaleX(0.42);
  }

  to {
    opacity: 1;
    transform: translateX(0) scaleX(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .pm-tabs__item--active::after {
    animation: none;
  }
}
</style>
