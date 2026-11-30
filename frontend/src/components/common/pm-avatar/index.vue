<template>
  <view
    class="pm-avatar"
    :class="[
      `pm-avatar--${shape}`,
      { 'pm-avatar--bordered': bordered },
    ]"
    :style="avatarStyle"
  >
    <pm-image
      v-if="resolvedSrc"
      class="pm-avatar__image"
      :src="resolvedSrc"
      width="100%"
      height="100%"
      :radius="imageRadius"
      mode="aspectFill"
      :show-skeleton="showSkeleton"
      :image-label="avatarLabel"
    >
      <template #error>
        <view class="pm-avatar__fallback">
          <pm-icon
            name="paw"
            :size="pawSize"
            :aria-label="avatarLabel"
          />
        </view>
      </template>
    </pm-image>
    <view v-else class="pm-avatar__fallback">
      <pm-icon
        name="paw"
        :size="pawSize"
        :aria-label="avatarLabel"
      />
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const LEGACY_DEFAULT_AVATAR_URL = '/static/images/default-avatar.png'

const props = defineProps({
  src: {
    type: String,
    default: '',
  },
  fallbackSrc: {
    type: String,
    default: '',
  },
  name: {
    type: String,
    default: '',
  },
  size: {
    type: Number,
    default: 88,
  },
  shape: {
    type: String,
    default: 'circle',
  },
  bordered: {
    type: Boolean,
    default: false,
  },
  showSkeleton: {
    type: Boolean,
    default: true,
  },
  imageLabel: {
    type: String,
    default: '',
  },
})

const resolvedSrc = computed(() => {
  const src = props.src || props.fallbackSrc
  const isLegacyDefault =
    src === LEGACY_DEFAULT_AVATAR_URL
    || /\/default-avatar\.(?:png|jpe?g|webp)(?:[?#].*)?$/i.test(src)
  return isLegacyDefault ? '' : src
})
const avatarLabel = computed(
  () =>
    props.imageLabel ||
    (props.name ? `${props.name}的头像` : '默认头像'),
)
const pawSize = computed(() =>
  Math.max(24, Math.round(props.size * 0.46)),
)
const imageRadius = computed(() =>
  props.shape === 'circle' ? '50%' : 'var(--pm-radius-md)',
)
const avatarStyle = computed(() => ({
  width: `${props.size}rpx`,
  height: `${props.size}rpx`,
}))
</script>

<style lang="scss" scoped>
.pm-avatar {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: var(--pm-color-primary-strong);
  background: transparent;

  &--circle {
    border-radius: 50%;
  }

  &--rounded {
    border-radius: var(--pm-radius-md);
  }

  &--bordered {
    box-shadow: 0 0 0 4rpx var(--pm-color-surface);
  }

  &__fallback {
    display: flex;
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    color: inherit;
    background: var(--pm-color-primary-soft);
    border-radius: inherit;
  }

  &__image {
    display: block;
    width: 100%;
    height: 100%;
  }
}
</style>
