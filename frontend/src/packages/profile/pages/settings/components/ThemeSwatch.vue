<template>
  <view
    class="theme-swatch"
    :style="swatchStyle"
    aria-hidden="true"
  >
    <view
      class="theme-swatch__half theme-swatch__half--left"
      :style="{ backgroundColor: colors[0] }"
    />
    <view
      class="theme-swatch__half theme-swatch__half--right"
      :style="{ backgroundColor: colors[1] }"
    />
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  colors: {
    type: Array,
    required: true,
  },
  size: {
    type: Number,
    default: 80,
  },
})

const swatchStyle = computed(() => ({
  width: `${props.size}rpx`,
  height: `${props.size}rpx`,
}))
</script>

<style lang="scss" scoped>
.theme-swatch {
  position: relative;
  flex: 0 0 auto;
  overflow: hidden;
  background: var(--pm-color-surface-muted);
  border-radius: 50%;

  &__half {
    position: absolute;
    inset: 0;
  }

  &__half--left {
    clip-path: polygon(0 0, 100% 0, 0 100%);
  }

  &__half--right {
    clip-path: polygon(100% 0, 100% 100%, 0 100%);
  }
}
</style>
