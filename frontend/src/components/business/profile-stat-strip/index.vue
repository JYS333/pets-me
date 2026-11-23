<template>
  <view class="profile-stat-strip" :aria-label="label">
    <view
      v-for="item in items"
      :key="item.label"
      class="profile-stat-strip__item"
    >
      <text class="profile-stat-strip__value">{{ item.value }}</text>
      <text class="profile-stat-strip__label">{{ item.label }}</text>
    </view>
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
.profile-stat-strip {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin-top: var(--pm-space-5);
  padding: var(--pm-space-3) 0;
  border-radius: 24rpx;
  background: var(--pm-color-surface-muted);

  &__item {
    display: flex;
    min-width: 0;
    align-items: center;
    flex-direction: column;
    gap: 4rpx;
  }

  &__value {
    color: var(--pm-color-text);
    font-family: Georgia, 'Songti SC', 'STSong', serif;
    font-size: var(--pm-font-size-title);
    line-height: 40rpx;
  }

  &__label {
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }
}
</style>
