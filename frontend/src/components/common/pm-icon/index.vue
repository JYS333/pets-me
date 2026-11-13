<template>
  <view
    class="pm-icon"
    :class="{ 'pm-icon--missing': !maskUrl }"
    :style="iconStyle"
    :aria-role="ariaLabel ? 'img' : undefined"
    :aria-label="ariaLabel || undefined"
    :aria-hidden="ariaLabel ? undefined : 'true'"
  />
</template>

<script setup>
import { computed } from 'vue'
import { getIconMaskUrl } from './icons'

const props = defineProps({
  name: {
    type: String,
    required: true,
  },
  size: {
    type: [Number, String],
    default: 40,
  },
  color: {
    type: String,
    default: 'currentColor',
  },
  rotate: {
    type: [Number, String],
    default: 0,
  },
  ariaLabel: {
    type: String,
    default: '',
  },
})

const maskUrl = computed(() => getIconMaskUrl(props.name))
const resolvedSize = computed(() =>
  typeof props.size === 'number' ? `${props.size}rpx` : props.size,
)
const resolvedRotation = computed(() => {
  if (typeof props.rotate === 'number') return `${props.rotate}deg`
  if (/^-?\d+(?:\.\d+)?$/.test(props.rotate)) return `${props.rotate}deg`
  return props.rotate
})

const iconStyle = computed(() => {
  const maskImage = maskUrl.value ? `url("${maskUrl.value}")` : 'none'

  return {
    width: resolvedSize.value,
    height: resolvedSize.value,
    backgroundColor: props.color,
    '-webkit-mask-image': maskImage,
    'mask-image': maskImage,
    '-webkit-mask-position': 'center',
    'mask-position': 'center',
    '-webkit-mask-repeat': 'no-repeat',
    'mask-repeat': 'no-repeat',
    '-webkit-mask-size': 'contain',
    'mask-size': 'contain',
    transform: `rotate(${resolvedRotation.value})`,
  }
})
</script>

<style lang="scss" scoped>
.pm-icon {
  display: inline-block;
  flex: 0 0 auto;
  vertical-align: middle;

  &--missing {
    background: transparent;
  }
}
</style>
