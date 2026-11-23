<template>
  <view
    class="settings-row"
    aria-role="button"
    :aria-label="label || title"
    hover-class="settings-row--pressed"
    @tap="emit('select')"
  >
    <view class="settings-row__icon" aria-hidden="true">
      <pm-icon :name="icon" :size="30" />
    </view>
    <view class="settings-row__copy">
      <text class="settings-row__title">{{ title }}</text>
      <text v-if="description" class="settings-row__description">
        {{ description }}
      </text>
    </view>
    <slot name="suffix" />
    <pm-icon
      name="arrow-left"
      :size="24"
      :rotate="180"
      color="var(--pm-color-text-muted)"
    />
  </view>
</template>

<script setup>
defineProps({
  icon: {
    type: String,
    required: true,
  },
  title: {
    type: String,
    required: true,
  },
  description: {
    type: String,
    default: '',
  },
  label: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['select'])
</script>

<style lang="scss" scoped>
.settings-row {
  display: flex;
  min-height: 120rpx;
  align-items: center;
  gap: var(--pm-space-3);
  padding: var(--pm-space-3) 0;
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.55;
  }

  &__icon {
    display: flex;
    width: 64rpx;
    height: 64rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
    border-radius: 20rpx;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4rpx;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
  }

  &__description {
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.55;
  }
}
</style>
