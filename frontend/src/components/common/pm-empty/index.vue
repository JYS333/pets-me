<template>
  <view class="pm-empty">
    <view class="pm-empty__icon">
      <slot name="icon">
        <view class="pm-empty__mark" />
      </slot>
    </view>
    <text v-if="title" class="pm-empty__title">{{ title }}</text>
    <text v-if="description" class="pm-empty__description">{{ description }}</text>
    <view v-if="$slots.default" class="pm-empty__action">
      <slot />
    </view>
  </view>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: '暂时没有内容',
  },
  description: {
    type: String,
    default: '',
  },
})
</script>

<style lang="scss" scoped>
.pm-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  min-height: 360rpx;
  padding: 48rpx 32rpx;
  text-align: center;

  &__icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 132rpx;
    height: 132rpx;
    margin-bottom: 28rpx;
    color: var(--pm-color-primary);
    background: rgba(232, 111, 74, 0.1);
    border-radius: 44rpx;
    transform: rotate(-6deg);
  }

  &__mark {
    width: 40rpx;
    height: 40rpx;
    border: 5rpx solid currentColor;
    border-radius: 50%;

    &::after {
      content: '';
      display: block;
      width: 12rpx;
      height: 12rpx;
      margin: 9rpx 0 0 9rpx;
      background: currentColor;
      border-radius: 50%;
    }
  }

  &__title {
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 600;
  }

  &__description {
    max-width: 520rpx;
    margin-top: 12rpx;
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
    line-height: 1.7;
  }

  &__action {
    margin-top: 28rpx;
  }
}
</style>
