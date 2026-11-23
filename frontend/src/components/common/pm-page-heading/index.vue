<template>
  <view
    class="pm-page-heading"
    :class="`pm-page-heading--${tone}`"
    :style="embedded ? undefined : { paddingTop: `${statusBarHeight + 40}rpx` }"
  >
    <text
      v-if="eyebrow"
      class="pm-page-heading__eyebrow"
      :style="embedded ? undefined : { paddingRight: `${rightInset}rpx` }"
    >
      {{ eyebrow }}
    </text>
    <view class="pm-page-heading__title">
      <text class="pm-page-heading__title-main">{{ title }}</text>
      <text
        v-if="accent"
        class="pm-page-heading__accent pm-font-lingxin"
      >
        {{ accent }}
      </text>
    </view>
  </view>
</template>

<script setup>
import { useNavbar } from '@/composables/useNavbar'

defineProps({
  eyebrow: {
    type: String,
    default: '',
  },
  title: {
    type: String,
    required: true,
  },
  accent: {
    type: String,
    default: '',
  },
  embedded: {
    type: Boolean,
    default: false,
  },
  tone: {
    type: String,
    default: 'primary',
  },
})

const { statusBarHeight, rightInset } = useNavbar()
</script>

<style lang="scss" scoped>
.pm-page-heading {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  width: 100%;

  &__eyebrow {
    margin-bottom: 24rpx;
    color: var(--pm-color-secondary-strong);
    font-size: var(--pm-font-size-eyebrow);
    font-weight: 650;
    letter-spacing: 4rpx;
    line-height: 1.35;
    text-transform: uppercase;
    white-space: nowrap;
  }

  &__title {
    display: flex;
    align-items: flex-end;
    color: var(--pm-color-text);
    font-size: 52rpx;
    font-weight: 700;
    letter-spacing: -2rpx;
    line-height: 1;
  }

  &__title-main {
    padding-bottom: 2rpx;
    line-height: 0.9;
  }

  &__accent {
    color: var(--pm-color-primary);
    font-size: 58rpx;
    line-height: 1;
  }

  &--secondary &__accent {
    color: var(--pm-color-secondary-strong);
  }
}
</style>
