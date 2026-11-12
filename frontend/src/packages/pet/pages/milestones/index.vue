<template>
  <app-shell>
    <view class="milestone-page pm-page">
      <pm-navbar title="大事年表" />

      <view class="milestone-page__content pm-container">
        <view v-if="isLoading" class="milestone-page__loading">
          <pm-skeleton width="100%" height="160" :radius="24" />
          <pm-skeleton width="100%" height="160" :radius="24" />
        </view>

        <pm-empty
          v-else-if="!milestones.length"
          title="还没有大事记"
          description="到家、生日和成长瞬间都会留在这一年表里。"
        />

        <view v-else class="milestone-list">
          <view
            v-for="item in milestones"
            :key="item.id"
            class="milestone-item"
          >
            <view class="milestone-item__timeline">
              <view class="milestone-item__dot" />
              <view class="milestone-item__line" />
            </view>
            <view class="milestone-item__card">
              <text class="milestone-item__date">
                {{ formatDate(item.happenedAt, 'YYYY.MM.DD') }}
              </text>
              <text class="milestone-item__title">{{ item.title }}</text>
              <text class="milestone-item__description">{{ item.description }}</text>
              <pm-image
                v-if="item.imageUrl"
                :src="item.imageUrl"
                width="100%"
                height="300rpx"
                :radius="20"
                :image-label="item.title"
              />
            </view>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { fetchMilestones } from '@/service/pet'
import { formatDate } from '@/utils/format'

const petId = ref('')
const milestones = ref([])
const isLoading = ref(true)

async function loadData() {
  try {
    milestones.value = await fetchMilestones(petId.value)
  } catch (error) {
    uni.$showToast(error?.message || '大事年表加载失败')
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
  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
  }
}

.milestone-list {
  display: flex;
  flex-direction: column;
}

.milestone-item {
  display: flex;
  gap: var(--pm-space-3);

  &__timeline {
    position: relative;
    width: 28rpx;
    flex: 0 0 auto;
  }

  &__dot {
    position: relative;
    z-index: 1;
    width: 18rpx;
    height: 18rpx;
    margin-top: 9rpx;
    background: var(--pm-color-primary);
    border: 5rpx solid var(--pm-color-primary-soft);
    border-radius: 50%;
    box-sizing: content-box;
  }

  &__line {
    position: absolute;
    top: 36rpx;
    bottom: -12rpx;
    left: 13rpx;
    width: 2rpx;
    background: var(--pm-color-border);
  }

  &:last-child &__line {
    display: none;
  }

  &__card {
    display: flex;
    min-width: 0;
    flex: 1;
    margin-bottom: var(--pm-space-4);
    padding: var(--pm-space-5);
    flex-direction: column;
    gap: var(--pm-space-2);
    background: var(--pm-color-surface);
    border: 2rpx solid var(--pm-color-border);
    border-radius: var(--pm-radius-card);
  }

  &__date {
    color: var(--pm-color-primary-strong);
    font-size: 21rpx;
    font-weight: 650;
  }

  &__title {
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 700;
  }

  &__description {
    color: var(--pm-color-text-secondary);
    font-size: 25rpx;
    line-height: 1.7;
  }
}
</style>
