<template>
  <view class="pm-brand" :style="{ fontSize: `${size}rpx` }" aria-label="Pets Me">
    <text>Pets Me</text>
    <text class="pm-brand__dot">.</text>
  </view>
</template>

<script setup>
defineProps({
  size: {
    type: Number,
    default: 42,
  },
})
</script>

<style lang="scss" scoped>
.pm-brand {
  display: inline-flex;
  align-items: baseline;
  color: var(--pm-color-text);
  font-family: 'Songti SC', 'STSong', Georgia, serif;
  font-weight: 700;
  letter-spacing: -1rpx;
  line-height: 1;
  white-space: nowrap;

  &__dot {
    color: var(--pm-color-primary);
  }
}
</style>
