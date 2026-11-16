<template>
  <view
    v-if="visible"
    class="pm-inline-loading"
    :style="{ minHeight: `${minHeight}rpx` }"
    aria-role="status"
    :aria-label="text"
  >
    <view class="pm-inline-loading__steps" aria-hidden="true">
      <pm-icon
        v-for="index in 3"
        :key="index"
        class="pm-inline-loading__paw"
        name="paw"
        :size="24"
        color="var(--pm-color-primary)"
      />
    </view>
    <text class="pm-inline-loading__text">{{ text }}</text>
  </view>
</template>

<script setup>
defineProps({
  visible: {
    type: Boolean,
    default: true,
  },
  text: {
    type: String,
    default: '正在赶来',
  },
  minHeight: {
    type: Number,
    default: 240,
  },
})
</script>

<style lang="scss" scoped>
.pm-inline-loading {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: var(--pm-space-3);
  padding: var(--pm-space-6) var(--pm-space-4);
  box-sizing: border-box;

  &__steps {
    display: flex;
    align-items: flex-end;
    gap: 12rpx;
    height: 42rpx;
  }

  &__paw {
    animation: pm-inline-paw-hop 760ms var(--pm-easing-out) infinite;

    &:nth-child(2) {
      animation-delay: 100ms;
    }

    &:nth-child(3) {
      animation-delay: 200ms;
    }
  }

  &__text {
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
    letter-spacing: 1rpx;
  }
}

@keyframes pm-inline-paw-hop {
  0%,
  100% {
    opacity: 0.38;
    transform: translateY(0) scale(0.9);
  }

  45% {
    opacity: 1;
    transform: translateY(-12rpx) scale(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .pm-inline-loading__paw {
    animation: none;
  }
}
</style>
