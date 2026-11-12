<template>
  <view
    v-if="status !== 'idle'"
    class="pm-load-more"
    :class="`pm-load-more--${status}`"
    aria-role="status"
    :aria-label="displayText"
  >
    <template v-if="status === 'loading'">
      <pm-loading :size="28" :text="''" />
      <text class="pm-load-more__text">{{ displayText }}</text>
    </template>

    <template v-else-if="status === 'error'">
      <text class="pm-load-more__text">{{ displayText }}</text>
      <view
        class="pm-load-more__retry"
        aria-role="button"
        aria-label="重新加载"
        @tap="emit('retry')"
      >
        重新加载
      </view>
    </template>

    <template v-else>
      <view class="pm-load-more__line" aria-hidden="true" />
      <text class="pm-load-more__text">{{ displayText }}</text>
      <view class="pm-load-more__line" aria-hidden="true" />
    </template>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: 'idle',
  },
  text: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['retry'])

const defaultText = {
  loading: '正在加载',
  error: '加载失败',
  'no-more': '已经到底了',
}

const displayText = computed(
  () => props.text || defaultText[props.status] || '',
)
</script>

<style lang="scss" scoped>
.pm-load-more {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--pm-space-3);
  min-height: 104rpx;
  padding: var(--pm-space-3) var(--pm-page-gutter);
  color: var(--pm-color-text-muted);
  font-size: var(--pm-font-size-caption);

  &--error {
    color: var(--pm-color-danger);
  }

  &__text {
    line-height: 1.45;
  }

  &__retry {
    display: flex;
    align-items: center;
    justify-content: center;
    min-width: 136rpx;
    min-height: var(--pm-control-height);
    padding: 0 var(--pm-space-4);
    color: var(--pm-color-primary-strong);
    font-weight: 600;
    background: var(--pm-color-primary-soft);
    border-radius: var(--pm-radius-pill);
  }

  &__line {
    width: 64rpx;
    height: 2rpx;
    background: var(--pm-color-border);
  }
}
</style>
