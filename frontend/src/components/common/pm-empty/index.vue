<template>
  <view class="pm-empty" :class="{ 'pm-empty--compact': compact }">
    <view class="pm-empty__icon">
      <slot name="icon">
        <view class="pm-empty__tag" aria-hidden="true">
          <view class="pm-empty__paw">
            <view class="pm-empty__toe pm-empty__toe--1" />
            <view class="pm-empty__toe pm-empty__toe--2" />
            <view class="pm-empty__toe pm-empty__toe--3" />
            <view class="pm-empty__toe pm-empty__toe--4" />
            <view class="pm-empty__pad" />
          </view>
        </view>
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
  compact: {
    type: Boolean,
    default: false,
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
  padding: var(--pm-space-7) var(--pm-space-6);
  text-align: center;

  &--compact {
    min-height: 240rpx;
    padding: var(--pm-space-6) var(--pm-space-5);

    .pm-empty__icon {
      width: 104rpx;
      height: 104rpx;
      margin-bottom: var(--pm-space-4);
    }
  }

  &__icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 144rpx;
    height: 120rpx;
    margin-bottom: var(--pm-space-5);
  }

  &__tag {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 120rpx;
    height: 96rpx;
    color: var(--pm-color-primary);
    background: var(--pm-color-primary-soft);
    border: 2rpx solid rgba(232, 111, 74, 0.16);
    border-radius: 30rpx 30rpx 30rpx 10rpx;
    box-shadow: 0 12rpx 26rpx rgba(80, 57, 38, 0.07);
    transform: rotate(-5deg);
  }

  &__paw {
    position: relative;
    width: 60rpx;
    height: 52rpx;
  }

  &__toe {
    position: absolute;
    width: 15rpx;
    height: 18rpx;
    background: currentColor;
    border-radius: 50%;

    &--1 {
      top: 4rpx;
      left: 4rpx;
      transform: rotate(-18deg);
    }

    &--2 {
      top: 0;
      left: 23rpx;
    }

    &--3 {
      top: 4rpx;
      right: 4rpx;
      transform: rotate(18deg);
    }

    &--4 {
      top: 22rpx;
      right: 0;
      transform: rotate(32deg);
    }
  }

  &__pad {
    position: absolute;
    bottom: 0;
    left: 10rpx;
    width: 40rpx;
    height: 30rpx;
    background: currentColor;
    border-radius: 45% 45% 52% 52%;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 600;
  }

  &__description {
    max-width: 520rpx;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
    line-height: var(--pm-line-height-body);
  }

  &__action {
    margin-top: var(--pm-space-5);
  }
}
</style>
