<template>
  <view
    class="pm-skeleton"
    :class="{ 'pm-skeleton--animated': animated }"
    :style="skeletonStyle"
  />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  width: {
    type: [String, Number],
    default: '100%',
  },
  height: {
    type: [String, Number],
    default: 32,
  },
  radius: {
    type: [String, Number],
    default: 16,
  },
  animated: {
    type: Boolean,
    default: true,
  },
})

const toSize = value => (typeof value === 'number' ? `${value}rpx` : value)

const skeletonStyle = computed(() => ({
  width: toSize(props.width),
  height: toSize(props.height),
  borderRadius: toSize(props.radius),
}))
</script>

<style lang="scss" scoped>
.pm-skeleton {
  background: linear-gradient(
    100deg,
    var(--pm-color-skeleton-base) 25%,
    var(--pm-color-skeleton-highlight) 37%,
    var(--pm-color-skeleton-base) 63%
  );
  background-size: 400% 100%;

  &--animated {
    animation: pm-skeleton 1.7s ease-in-out infinite;
  }
}
</style>
