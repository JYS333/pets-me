<template>
  <view
    class="vote-image-deck"
    :style="deckStyle"
    aria-label="投票图片，可左滑切换，点击预览"
    @touchstart.stop="handleTouchStart"
    @touchend.stop="handleTouchEnd"
    @touchcancel.stop="releaseHorizontalGesture"
  >
    <view
      v-for="(image, index) in visibleImages"
      :key="image.url || image.tempFilePath || index"
      class="vote-image-deck__card"
      :class="getCardClass(index)"
      :style="getCardStyle(index)"
    >
      <pm-image
        :src="image.url || image.tempFilePath"
        width="100%"
        height="100%"
        :radius="20"
        :image-label="`投票图片 ${index + 1}`"
        :retryable="true"
      />
      <view
        class="vote-image-deck__preview-hit"
        aria-role="button"
        :aria-label="`预览投票图片 ${index + 1}`"
        @tap.stop="previewImage(index)"
      />
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { getImageInfo } from '@/utils/media'

const props = defineProps({
  images: {
    type: Array,
    default: () => [],
  },
  height: {
    type: Number,
    default: 260,
  },
})
const emit = defineEmits(['gesture-start', 'gesture-end'])

const activeIndex = ref(0)
let touchStartX = 0
let touchStartY = 0
let suppressNextPreview = false
let ownsHorizontalGesture = false

const visibleImages = computed(() =>
  props.images.filter(image => image?.url || image?.tempFilePath),
)
const deckStyle = computed(() => ({
  height: `${props.height}rpx`,
}))

function getCardStyle(index) {
  const count = visibleImages.value.length
  const rank = getCardRank(index)
  const doubleOffsets = [0, 94]
  const offsetX = count === 2
    ? doubleOffsets[rank] ?? doubleOffsets[1]
    : [0, 64, 112][rank] ?? 112
  const scale = [1, 0.9, 0.8][rank] ?? 0.8
  // 单张、双张和三张卡组统一收口到 274rpx 右边界。
  const width = count === 1 ? 274 : count === 2 ? 190 : 180

  return {
    width: `${width}rpx`,
    height: `${props.height}rpx`,
    zIndex: count - rank,
    transform: `translate3d(${offsetX}rpx, 0, 0) scale(${scale})`,
  }
}

function getCardClass(index) {
  const rank = getCardRank(index)
  return {
    'vote-image-deck__card--single': visibleImages.value.length === 1,
    'vote-image-deck__card--primary': rank === 0 && visibleImages.value.length > 1,
    'vote-image-deck__card--stacked': rank > 0,
  }
}

function getCardRank(index) {
  const count = visibleImages.value.length
  return count ? (index - activeIndex.value + count) % count : 0
}

function handleTouchStart(event) {
  suppressNextPreview = false
  const touch = event.touches?.[0]
  if (!touch) return
  touchStartX = touch.clientX
  touchStartY = touch.clientY
  ownsHorizontalGesture = visibleImages.value.length > 1
  if (ownsHorizontalGesture) emit('gesture-start')
}

function handleTouchEnd(event) {
  const touch = event.changedTouches?.[0]
  const count = visibleImages.value.length
  if (!touch || count < 2) {
    releaseHorizontalGesture()
    return
  }

  const deltaX = touch.clientX - touchStartX
  const deltaY = touch.clientY - touchStartY
  if (deltaX > -36 || Math.abs(deltaX) < Math.abs(deltaY)) {
    releaseHorizontalGesture()
    return
  }

  suppressNextPreview = true
  activeIndex.value = (activeIndex.value + 1) % count
  releaseHorizontalGesture()
}

function releaseHorizontalGesture() {
  if (!ownsHorizontalGesture) return
  ownsHorizontalGesture = false
  emit('gesture-end')
}

async function previewImage(index) {
  if (suppressNextPreview) {
    suppressNextPreview = false
    return
  }

  const sourceUrls = visibleImages.value.map(
    image => image.url || image.tempFilePath,
  )
  const urls = await Promise.all(sourceUrls.map(resolvePreviewUrl))
  const current = urls[index]
  if (!current) return

  try {
    await new Promise((resolve, reject) => {
      uni.previewImage({
        current,
        urls,
        success: resolve,
        fail: reject,
      })
    })
  } catch {
    uni.$showToast('图片预览失败，请稍后重试')
  }
}

async function resolvePreviewUrl(url) {
  if (/^(https?:|wxfile:|file:)/.test(url)) return url

  try {
    const imageInfo = await getImageInfo(url)
    return imageInfo.path || url
  } catch {
    return url
  }
}

watch(
  () => visibleImages.value.length,
  count => {
    if (activeIndex.value >= count) activeIndex.value = 0
  },
)
</script>

<style lang="scss" scoped>
.vote-image-deck {
  position: relative;
  width: 280rpx;
  flex: 0 0 280rpx;

  &__card {
    position: absolute;
    top: 0;
    left: 0;
    overflow: hidden;
    background: var(--pm-color-surface-muted);
    border-radius: 20rpx;
    transform-origin: center center;
    transition:
      box-shadow var(--pm-duration-base) ease,
      transform var(--pm-duration-base) var(--pm-easing-out);

    &--primary {
      box-shadow: var(--pm-shadow-card);
    }

    &--stacked {
      box-shadow: var(--pm-shadow-float);
    }

    &--single {
      box-shadow: none;
    }
  }

  &__preview-hit {
    position: absolute;
    inset: 0;
    z-index: 1;
  }
}
</style>
