<template>
  <app-shell>
    <view class="compose-page pm-page">
      <pm-navbar title="发布动态" />

      <scroll-view class="compose-page__scroll" scroll-y :style="{ height: scrollHeight }">
        <view class="compose-page__content pm-container">
          <pm-input
            v-model="content"
            placeholder="记录这一刻的宠物日常"
            textarea
            :maxlength="1000"
            :hint="`${content.length}/1000`"
          />

          <view class="compose-page__section">
            <view class="compose-page__section-heading">
              <text>照片</text>
              <text>最多 9 张</text>
            </view>
            <image-picker v-model="images" :max="9" />
          </view>

          <view class="compose-page__section">
            <view class="compose-page__section-heading">
              <text>关联宠物</text>
              <text>可选</text>
            </view>
            <view class="compose-page__select" @tap="openPetPicker">
              <text>{{ selectedPet?.name || '选择一只宠物' }}</text>
              <text>{{ selectedPet ? `${selectedPet.breed}` : '不关联' }}</text>
            </view>
          </view>
        </view>
      </scroll-view>

      <view class="compose-page__bottom pm-safe-bottom">
        <pm-button
          block
          :loading="isSubmitting"
          :disabled="!images.length"
          @click="submit"
        >
          发布动态
        </pm-button>
      </view>

      <pm-action-sheet
        v-model="isPetPickerVisible"
        title="关联宠物"
        :actions="petActions"
        @select="selectPet"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import ImagePicker from '@/components/business/image-picker/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { createPost } from '@/service/community'
import { uploadImage } from '@/service/media'
import { fetchPets } from '@/service/pet'
import { APP_EVENTS } from '@/constants'

const { totalHeight } = useNavbar()
const content = ref('')
const images = ref([])
const pets = ref([])
const selectedPet = ref(null)
const isPetPickerVisible = ref(false)
const isSubmitting = ref(false)

const scrollHeight = computed(
  () =>
    `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
)

const petActions = computed(() => [
  ...pets.value.map(pet => ({
    label: pet.name,
    value: pet.id,
    description: pet.breed,
  })),
  {
    label: '不关联宠物',
    value: 'none',
  },
])

function openPetPicker() {
  isPetPickerVisible.value = true
}

function selectPet(action) {
  selectedPet.value =
    action.value === 'none'
      ? null
      : pets.value.find(pet => pet.id === action.value) || null
}

async function submit() {
  if (isSubmitting.value) return
  if (!images.value.length) {
    uni.$showToast('请至少选择一张图片')
    return
  }
  if (content.value.length > 1000) {
    uni.$showToast('文字不能超过 1000 字')
    return
  }
  if (!(await requireAuthentication())) return

  isSubmitting.value = true
  try {
    const uploadedImages = await Promise.all(images.value.map(uploadImage))
    await createPost({
      content: content.value.trim(),
      images: uploadedImages,
      petId: selectedPet.value?.id || '',
      petSpecies: selectedPet.value?.species || 'other',
    })
    uni.$emit(APP_EVENTS.FEED_CHANGED)
    uni.$showToast('发布成功')
    setTimeout(() => {
      uni.$router.switchTab({ url: '/pages/community/index' })
    }, 300)
  } catch (error) {
    uni.$showToast(error?.message || '发布失败')
  } finally {
    isSubmitting.value = false
  }
}

onMounted(async () => {
  try {
    pets.value = await fetchPets()
  } catch {
    pets.value = []
  }
})
</script>

<style lang="scss" scoped>
.compose-page {
  height: 100vh;
  overflow: hidden;

  &__content {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-6);
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__section-heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 26rpx;
    font-weight: 650;

    text:last-child {
      color: var(--pm-color-text-muted);
      font-size: 21rpx;
      font-weight: 500;
    }
  }

  &__select {
    display: flex;
    min-height: var(--pm-control-height);
    align-items: center;
    justify-content: space-between;
    padding: 0 var(--pm-space-5);
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    background: var(--pm-color-surface);
    border-radius: var(--pm-radius-md);

    text:last-child {
      color: var(--pm-color-text-muted);
      font-size: 22rpx;
    }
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
</style>
