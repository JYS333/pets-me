<template>
  <view class="pm-empty" :class="{ 'pm-empty--compact': compact }">
    <view v-if="showIcon" class="pm-empty__icon">
      <slot name="icon">
        <view class="pm-empty__tag" aria-hidden="true">
          <pm-icon name="paw" :size="52" />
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
  showIcon: {
    type: Boolean,
    default: true,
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
      width: 120rpx;
      height: 120rpx;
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
    height: 120rpx;
    color: var(--pm-color-primary);
    background: var(--pm-color-surface-muted);
    border-radius: 50%;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 650;
  }

  &__description {
    max-width: 520rpx;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-caption);
    line-height: var(--pm-line-height-body);
  }

  &__action {
    margin-top: var(--pm-space-5);
  }
}
</style>
