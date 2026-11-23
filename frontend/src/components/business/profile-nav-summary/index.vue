<template>
  <view class="profile-nav-summary" :aria-label="label">
    <template v-for="(item, index) in items" :key="item.label">
      <text v-if="index" class="profile-nav-summary__separator">·</text>
      <text class="profile-nav-summary__value">{{ item.value }}</text>
      <text class="profile-nav-summary__label">{{ item.label }}</text>
    </template>
  </view>
</template>

<script setup>
defineProps({
  items: {
    type: Array,
    required: true,
  },
  label: {
    type: String,
    required: true,
  },
})
</script>

<style lang="scss" scoped>
.profile-nav-summary {
  display: flex;
  align-items: center;
  color: var(--pm-color-text-muted);
  font-size: 20rpx;
  line-height: 36rpx;
  white-space: nowrap;

  &__value {
    color: var(--pm-color-text);
    font-weight: 650;
  }

  &__label {
    margin-left: 2rpx;
  }

  &__separator {
    margin: 0 8rpx;
  }
}
</style>
