<template>
  <app-shell>
    <view class="timeline-page pm-page">
      <pm-navbar title="时间轴" />

      <scroll-view
        class="timeline-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="timeline-page__content pm-container pm-animate-fade-in">
          <text class="pm-eyebrow">LITTLE BY LITTLE</text>
          <text class="timeline-page__title">一起长大的日子</text>

          <view v-if="isLoading" class="timeline-page__loading">
            <pm-skeleton width="100%" height="420" :radius="28" />
            <pm-skeleton width="100%" height="420" :radius="28" />
          </view>

          <view v-else-if="errorMessage" class="timeline-page__state">
            <pm-empty title="时间轴加载失败" :description="errorMessage">
              <pm-button @click="loadData">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!groups.length"
            title="故事从陪伴开始"
            description="关联这只宠物发布动态，它的成长就会慢慢出现在这里。"
          />

          <view v-else class="timeline-groups">
            <view
              v-for="group in groups"
              :key="group.key"
              class="timeline-group"
            >
              <view class="timeline-group__heading">
                <text class="timeline-group__month">{{ group.month }}</text>
                <text class="timeline-group__year">{{ group.year }}</text>
              </view>

              <view
                v-for="item in group.items"
                :key="item.id"
                class="timeline-item"
              >
                <view class="timeline-item__dot" aria-hidden="true"></view>
                <text class="timeline-item__date">
                  {{ formatDate(item.happenedAt, 'MM月DD日') }}
                </text>
                <text class="timeline-item__content">{{ item.content }}</text>
                <pm-image
                  v-if="item.imageUrl"
                  class="timeline-item__image"
                  :src="item.imageUrl"
                  width="100%"
                  height="432rpx"
                  :radius="24"
                  :image-label="item.content"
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
import { fetchTimeline } from '@/service/pet'
import { formatDate } from '@/utils/format'

const { totalHeight } = useNavbar()
const petId = ref('')
const records = ref([])
const isLoading = ref(true)
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const groups = computed(() => {
  const map = new Map()
  ;[...records.value]
    .sort(
      (left, right) =>
        new Date(right.happenedAt).getTime() -
        new Date(left.happenedAt).getTime(),
    )
    .forEach(item => {
      const key = formatDate(item.happenedAt, 'YYYY-MM')
      if (!map.has(key)) map.set(key, [])
      map.get(key).push(item)
    })

  return [...map.entries()].map(([key, items]) => ({
    key,
    month: formatDate(items[0].happenedAt, 'MM'),
    year: formatDate(items[0].happenedAt, 'YYYY 年'),
    items,
  }))
})

async function loadData() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    records.value = await fetchTimeline(petId.value)
  } catch {
    errorMessage.value = '时间轴暂时没有加载出来。'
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

.timeline-groups {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-6);
  margin-top: var(--pm-space-6);
}

.timeline-group {
  &__heading {
    display: flex;
    align-items: baseline;
    gap: var(--pm-space-2);
    margin-bottom: var(--pm-space-3);
  }

  &__month {
    color: var(--pm-color-text);
    font-family: Georgia, 'Songti SC', 'STSong', serif;
    font-size: 46rpx;
  }

  &__year {
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }
}

.timeline-item {
  position: relative;
  margin-left: 8rpx;
  padding: 0 0 var(--pm-space-6) var(--pm-space-5);
  border-left: 2rpx solid var(--pm-color-border);

  &:last-child {
    padding-bottom: 0;
    border-left-color: transparent;
  }

  &__dot {
    position: absolute;
    top: 10rpx;
    left: -10rpx;
    width: 18rpx;
    height: 18rpx;
    background: var(--pm-color-secondary);
    border: 8rpx solid var(--pm-color-background);
    border-radius: 50%;
    box-sizing: content-box;
  }

  &__date {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__content {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text);
    font-size: 27rpx;
    line-height: 1.8;
    white-space: pre-line;
  }

  &__image {
    display: block;
    margin-top: var(--pm-space-3);
  }
}
</style>
