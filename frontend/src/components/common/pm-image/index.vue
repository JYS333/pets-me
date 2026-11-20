<template>
  <view
    class="pm-image"
    :class="{ 'pm-image--transparent': transparent }"
    :style="wrapperStyle"
  >
    <pm-skeleton
      v-if="loading && showSkeleton"
      width="100%"
      height="100%"
      :radius="radius"
    />

    <image
      v-if="src && !failed"
      class="pm-image__media"
      :src="src"
      :mode="mode"
      :lazy-load="lazyLoad"
      :show-menu-by-longpress="showMenuByLongpress"
      :aria-label="imageLabel"
      @load="handleLoad"
      @error="handleError"
    />

    <view v-if="failed" class="pm-image__error">
      <slot name="error">
        <pm-icon name="photo" :size="42" />
        <text class="pm-image__error-text">{{ errorText }}</text>
      </slot>
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  src: {
    type: String,
    default: '',
  },
  width: {
    type: [String, Number],
    default: '100%',
  },
  height: {
    type: [String, Number],
    default: '100%',
  },
  radius: {
    type: [String, Number],
    default: 20,
  },
  mode: {
    type: String,
    default: 'aspectFill',
  },
  lazyLoad: {
    type: Boolean,
    default: false,
  },
  showMenuByLongpress: {
    type: Boolean,
    default: false,
  },
  showSkeleton: {
    type: Boolean,
    default: true,
  },
  transparent: {
    type: Boolean,
    default: false,
  },
  errorText: {
    type: String,
    default: '加载失败',
  },
  imageLabel: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['load', 'error'])
const loading = ref(true)
const failed = ref(false)

const toSize = value => (typeof value === 'number' ? `${value}rpx` : value)

const wrapperStyle = computed(() => ({
  width: toSize(props.width),
  height: toSize(props.height),
  borderRadius: toSize(props.radius),
}))

function handleLoad(event) {
  loading.value = false
  failed.value = false
  emit('load', event)
}

function handleError(error) {
  loading.value = false
  failed.value = true
  emit('error', error)
}

watch(
  () => props.src,
  src => {
    loading.value = Boolean(src)
    failed.value = !src
  },
  { immediate: true },
)
</script>

<style lang="scss" scoped>
.pm-image {
  position: relative;
  overflow: hidden;
  background: var(--pm-color-surface-muted);

  &--transparent {
    background: transparent;
  }

  &__media {
    width: 100%;
    height: 100%;
  }

  &__error {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    gap: 10rpx;
    color: var(--pm-color-text-muted);
    background: var(--pm-color-surface-muted);
  }

  &__error-text {
    font-size: 22rpx;
  }

}
</style>
