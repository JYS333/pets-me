<template>
  <app-shell>
    <view class="timeline-page pm-page">
      <pm-navbar title="时间轴" />

      <view class="timeline-page__content pm-container">
        <view v-if="isLoading" class="timeline-page__loading">
          <pm-skeleton width="100%" height="360" :radius="28" />
          <pm-skeleton width="100%" height="360" :radius="28" />
        </view>

        <pm-empty
          v-else-if="!groups.length"
          title="还没有成长记录"
          description="记录下来的日常，会慢慢变成一条时间轴。"
        />

        <view v-else class="timeline-groups">
          <view
            v-for="group in groups"
            :key="group.month"
            class="timeline-group"
          >
            <text class="timeline-group__month">{{ group.month }}</text>
            <view
              v-for="item in group.items"
              :key="item.id"
              class="timeline-item"
            >
              <pm-image
                v-if="item.imageUrl"
                :src="item.imageUrl"
                width="100%"
                height="360rpx"
                :radius="24"
                :image-label="item.content"
              />
              <text class="timeline-item__date">
                {{ formatDate(item.happenedAt, 'MM月DD日') }}
              </text>
              <text class="timeline-item__content">{{ item.content }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { fetchTimeline } from '@/service/pet'
import { formatDate } from '@/utils/format'

const petId = ref('')
const records = ref([])
const isLoading = ref(true)

const groups = computed(() => {
  const map = new Map()
  records.value.forEach(item => {
    const month = formatDate(item.happenedAt, 'YYYY年MM月')
    if (!map.has(month)) map.set(month, [])
    map.get(month).push(item)
  })
  return [...map.entries()].map(([month, items]) => ({ month, items }))
})

async function loadData() {
  try {
    records.value = await fetchTimeline(petId.value)
  } catch (error) {
    uni.$showToast(error?.message || '时间轴加载失败')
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
.timeline-page {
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

.timeline-groups {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-7);
}

.timeline-group {
  &__month {
    display: block;
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
    font-weight: 650;
    letter-spacing: 1rpx;
  }
}

.timeline-item {
  display: flex;
  margin-top: var(--pm-space-3);
  padding: var(--pm-space-4);
  flex-direction: column;
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &__date {
    margin-top: var(--pm-space-3);
    color: var(--pm-color-primary-strong);
    font-size: 21rpx;
    font-weight: 600;
  }

  &__content {
    margin-top: 6rpx;
    color: var(--pm-color-text);
    font-size: 27rpx;
    line-height: 1.7;
  }
}
</style>
