<template>
  <app-shell>
    <view class="card-page pm-page">
      <pm-navbar title="分享名片" />

      <scroll-view
        class="card-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="card-page__state pm-container">
          <pm-skeleton width="630rpx" height="900" :radius="32" />
          <pm-loading text="正在制作名片" />
        </view>

        <view
          v-else-if="errorMessage"
          class="card-page__state pm-container"
        >
          <pm-empty title="名片生成失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadCard">重新生成</pm-button>
          </pm-empty>
        </view>

        <view
          v-else
          class="card-page__content pm-container pm-animate-fade-in"
        >
          <pm-page-heading
            embedded
            eyebrow="HELLO, THIS IS ME"
            title="把可爱，郑重介绍给世界"
          />

          <view class="share-card-preview">
            <view class="share-card-preview__image">
              <pm-image
                :src="pet?.avatarUrl"
                width="100%"
                height="100%"
                :radius="0"
                :image-label="pet?.name || '宠物照片'"
                :retryable="true"
              />
            </view>
            <view class="share-card-preview__copy">
              <text class="pm-eyebrow">MY LITTLE COMPANION</text>
              <text class="share-card-preview__name">{{ pet?.name }}</text>
              <text class="share-card-preview__meta">
                {{ pet?.category?.name || '分类待补充' }} · {{ pet?.birthday
                  ? ageLabel
                  : '年龄待补充' }}
              </text>
              <view class="share-card-preview__signature">
                <text class="pm-font-serif">Pets Me.</text>
                <text>小日子，大陪伴。</text>
              </view>
            </view>
          </view>

          <canvas
            id="pet-share-card"
            type="2d"
            class="share-card-canvas card-page__canvas-export"
          />

          <view
            v-if="saveMessage"
            class="card-page__notice"
            :class="`card-page__notice--${saveMessage.tone}`"
            role="status"
          >
            <pm-icon
              :name="saveMessage.tone === 'danger' ? 'alert-circle' : 'checked'"
              :size="28"
            />
            <text>{{ saveMessage.text }}</text>
          </view>

          <text class="card-page__hint">
            当前使用品牌占位码，正式小程序码接入后可直接替换底部区域。
          </text>
        </view>

        <pm-footer v-if="!isLoading && !errorMessage">
          <view class="card-page__footer-action">
            <pm-button
              block
              icon="download"
              :loading="isSaving"
              @click="saveCard"
            >
              保存到相册
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>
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
const saveMessage = ref(null)
const ageLabel = computed(
  () => calculateAgeText(pet.value?.birthday) || '年龄待补充',
)

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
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

  context.fillStyle = '#F7F5EF'
  context.fillRect(0, 0, width, height)
  context.fillStyle = '#F4E2D9'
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

  context.fillStyle = '#302E28'
  context.font = `700 ${Math.round(width * 0.09)}px "PingFang SC" sans-serif`
  context.fillText(pet.value.name, width * 0.1, height * 0.69)

  context.fillStyle = '#5F5B52'
  context.font = `400 ${Math.round(width * 0.038)}px "PingFang SC" sans-serif`
  context.fillText(
    `${pet.value.category?.name || '分类待补充'} · ${calculateAgeText(pet.value.birthday)}`,
    width * 0.1,
    height * 0.75,
  )
  context.fillStyle = '#BD4D37'
  context.font = `500 ${Math.round(width * 0.034)}px "PingFang SC" sans-serif`
  context.fillText('在 Pets Me 记录每一次陪伴', width * 0.1, height * 0.84)

  context.strokeStyle = '#52664E'
  context.lineWidth = 2
  context.strokeRect(width * 0.74, height * 0.82, width * 0.16, width * 0.16)
  context.beginPath()
  context.arc(width * 0.82, height * 0.885, width * 0.03, 0, Math.PI * 2)
  context.fillStyle = '#52664E'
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
    saveMessage.value = {
      tone: 'success',
      text: '名片已保存，可以分享给在意它的人了。',
    }
    uni.$showToast('名片已保存')
  } catch (error) {
    const isPermissionError = String(error?.errMsg || '').includes('auth')
    saveMessage.value = {
      tone: 'danger',
      text: isPermissionError
        ? '相册权限还未开启，请在小程序设置中允许保存后再试。'
        : '名片已经生成，但保存没有成功。请再试一次。',
    }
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
@import './index.scss';
</style>
