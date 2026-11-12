<template>
  <app-shell>
    <view class="card-page pm-page">
      <pm-navbar title="分享名片" />

      <view v-if="isLoading" class="card-page__state pm-container">
        <pm-loading text="正在制作名片" />
      </view>

      <view v-else-if="errorMessage" class="card-page__state pm-container">
        <pm-empty title="名片生成失败" :description="errorMessage">
          <pm-button @click="loadCard">重新生成</pm-button>
        </pm-empty>
      </view>

      <scroll-view v-else class="card-page__scroll" scroll-y :style="{ height: contentHeight }">
        <view class="card-page__content pm-container">
          <canvas
            id="pet-share-card"
            type="2d"
            class="share-card-canvas"
          />
          <text class="card-page__hint">
            当前使用品牌占位码，正式小程序码接入后可直接替换底部区域。
          </text>
        </view>
      </scroll-view>

      <view v-if="!isLoading && !errorMessage" class="card-page__bottom pm-safe-bottom">
        <pm-button block :loading="isSaving" @click="saveCard">
          保存到相册
        </pm-button>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import {
  computed,
  getCurrentInstance,
  nextTick,
  ref,
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { fetchPetDetail } from '@/service/pet'
import { calculateAgeText } from '@/utils/format'

const { totalHeight } = useNavbar()
const instance = getCurrentInstance()
const petId = ref('')
const pet = ref(null)
const isLoading = ref(true)
const isSaving = ref(false)
const errorMessage = ref('')
const canvasNode = ref(null)

const contentHeight = computed(
  () =>
    `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
)

async function loadCard() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    pet.value = await fetchPetDetail(petId.value)
  } catch (error) {
    errorMessage.value = error?.message || '请稍后重试'
  } finally {
    isLoading.value = false
  }

  if (pet.value) {
    await nextTick()
    await drawCard()
  }
}

async function drawCard() {
  const result = await new Promise(resolve => {
    uni.createSelectorQuery()
      .in(instance)
      .select('#pet-share-card')
      .fields({ node: true, size: true })
      .exec(resolve)
  })
  const info = result?.[0]
  if (!info?.node) return

  const canvas = info.node
  const ratio = uni.getSystemInfoSync().pixelRatio || 1
  canvas.width = info.width * ratio
  canvas.height = info.height * ratio
  const context = canvas.getContext('2d')
  context.scale(ratio, ratio)
  const width = info.width
  const height = info.height

  context.fillStyle = '#FBF7F2'
  context.fillRect(0, 0, width, height)
  context.fillStyle = '#F9E3DA'
  context.beginPath()
  context.arc(width * 0.82, height * 0.16, width * 0.18, 0, Math.PI * 2)
  context.fill()

  const image = canvas.createImage()
  await new Promise((resolve, reject) => {
    image.onload = resolve
    image.onerror = reject
    image.src = pet.value.avatarUrl
  }).catch(() => null)

  const imageSize = width * 0.72
  if (image?.width) {
    context.drawImage(
      image,
      width * 0.14,
      height * 0.08,
      imageSize,
      imageSize * 1.18,
    )
  }

  context.fillStyle = '#2E2925'
  context.font = `700 ${Math.round(width * 0.09)}px "PingFang SC" sans-serif`
  context.fillText(pet.value.name, width * 0.1, height * 0.69)

  context.fillStyle = '#776F67'
  context.font = `400 ${Math.round(width * 0.038)}px "PingFang SC" sans-serif`
  context.fillText(
    `${pet.value.breed} · ${calculateAgeText(pet.value.birthday)}`,
    width * 0.1,
    height * 0.75,
  )
  context.fillStyle = '#CF5837'
  context.font = `500 ${Math.round(width * 0.034)}px "PingFang SC" sans-serif`
  context.fillText('在 Pets Me 记录每一次陪伴', width * 0.1, height * 0.84)

  context.strokeStyle = '#E86F4A'
  context.lineWidth = 2
  context.strokeRect(width * 0.74, height * 0.82, width * 0.16, width * 0.16)
  context.beginPath()
  context.arc(width * 0.82, height * 0.885, width * 0.03, 0, Math.PI * 2)
  context.fillStyle = '#E86F4A'
  context.fill()

  canvasNode.value = canvas
}

async function saveCard() {
  if (isSaving.value || !canvasNode.value) return
  isSaving.value = true

  try {
    const result = await new Promise((resolve, reject) => {
      wx.canvasToTempFilePath({
        canvas: canvasNode.value,
        fileType: 'png',
        success: resolve,
        fail: reject,
      })
    })
    await new Promise((resolve, reject) => {
      uni.saveImageToPhotosAlbum({
        filePath: result.tempFilePath,
        success: resolve,
        fail: reject,
      })
    })
    uni.$showToast('名片已保存')
  } catch (error) {
    uni.$showToast(
      String(error?.errMsg || '').includes('auth')
        ? '请在设置中允许保存到相册'
        : '保存失败',
    )
  } finally {
    isSaving.value = false
  }
}

onLoad(options => {
  petId.value = options.petId || ''
  loadCard()
})
</script>

<style lang="scss" scoped>
.card-page {
  height: 100vh;
  overflow: hidden;

  &__scroll {
    width: 100%;
  }

  &__content {
    display: flex;
    align-items: center;
    flex-direction: column;
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__state {
    padding-top: 160rpx;
  }

  &__hint {
    margin-top: var(--pm-space-4);
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    line-height: 1.55;
    text-align: center;
  }

  &__bottom {
    position: fixed;
    right: 0;
    bottom: 0;
    left: 0;
    z-index: 20;
    padding: var(--pm-space-3) var(--pm-page-gutter);
    background: rgba(255, 253, 249, 0.95);
    border-top: 2rpx solid var(--pm-color-border);
    backdrop-filter: blur(16px);
  }
}

.share-card-canvas {
  width: 630rpx;
  height: 900rpx;
  overflow: hidden;
  border-radius: var(--pm-radius-card);
  box-shadow: var(--pm-shadow-float);
}
</style>
