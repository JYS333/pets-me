<template>
  <app-shell>
    <view class="milestone-page pm-page">
      <pm-navbar title="大事年表" />

      <scroll-view
        class="milestone-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="milestone-page__content pm-container pm-animate-fade-in">
          <text class="pm-eyebrow">MOMENTS THAT MATTER</text>
          <text class="milestone-page__title">我们的大事小记</text>

          <view v-if="isLoading" class="milestone-page__loading">
            <pm-skeleton width="100%" height="220" :radius="24" />
            <pm-skeleton width="100%" height="220" :radius="24" />
          </view>

          <view v-else-if="errorMessage" class="milestone-page__state">
            <pm-empty title="大事年表加载失败" :description="errorMessage">
              <pm-button @click="loadData">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!milestones.length"
            title="重要的日子，慢慢收集"
            description="先补充生日和到家日，为它留下故事的起点。"
          />

          <view v-else class="milestone-list">
            <view
              v-for="item in milestones"
              :key="item.id"
              class="milestone-item"
            >
              <view class="milestone-item__rail" aria-hidden="true">
                <view class="milestone-item__dot"></view>
                <view class="milestone-item__line"></view>
              </view>
              <view class="milestone-item__content">
                <text class="milestone-item__date">
                  {{ formatDate(item.happenedAt, 'YYYY年MM月DD日') }}
                </text>
                <text class="milestone-item__title">{{ item.title }}</text>
                <text class="milestone-item__description">
                  {{ item.description }}
                </text>
                <pm-image
                  v-if="item.imageUrl"
                  class="milestone-item__image"
                  :src="item.imageUrl"
                  width="100%"
                  height="360rpx"
                  :radius="24"
                  :image-label="item.title"
                  :retryable="true"
                />
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { fetchMilestones } from '@/service/pet'
import { formatDate } from '@/utils/format'

const { totalHeight } = useNavbar()
const petId = ref('')
const milestones = ref([])
const isLoading = ref(true)
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

async function loadData() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    milestones.value = await fetchMilestones(petId.value)
  } catch {
    errorMessage.value = '大事年表暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

onLoad(options => {
  petId.value = options.petId || ''
  loadData()
})
</script>

<style lang="scss" scoped>
.milestone-page {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__title {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 48rpx;
    font-weight: 720;
  }

  &__loading,
  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
  }
}

.milestone-list {
  margin-top: var(--pm-space-6);
}

.milestone-item {
  display: flex;
  gap: var(--pm-space-3);

  &__rail {
    position: relative;
    width: 24rpx;
    flex: 0 0 auto;
  }

  &__dot {
    position: relative;
    z-index: 1;
    width: 16rpx;
    height: 16rpx;
    margin-top: 10rpx;
    background: var(--pm-color-secondary);
    border: 8rpx solid var(--pm-color-background);
    border-radius: 50%;
    box-sizing: content-box;
  }

  &__line {
    position: absolute;
    top: 42rpx;
    bottom: 0;
    left: 14rpx;
    width: 2rpx;
    background: var(--pm-color-border);
  }

  &:last-child &__line {
    display: none;
  }

  &__content {
    display: flex;
    min-width: 0;
    flex: 1;
    padding-bottom: var(--pm-space-6);
    flex-direction: column;
  }

  &__date {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__title {
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text);
    font-size: 32rpx;
    font-weight: 700;
    line-height: 1.5;
  }

  &__description {
    margin-top: var(--pm-space-1);
    color: var(--pm-color-text-secondary);
    font-size: 25rpx;
    line-height: 1.75;
  }

  &__image {
    display: block;
    margin-top: var(--pm-space-3);
  }
}
</style>
