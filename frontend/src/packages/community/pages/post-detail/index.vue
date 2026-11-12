<template>
  <app-shell>
    <view class="post-detail pm-page">
      <pm-navbar title="动态" />

      <view v-if="isLoading" class="post-detail__loading pm-container">
        <pm-skeleton width="100%" height="480" :radius="28" />
        <pm-skeleton width="72%" height="42" :radius="12" />
        <pm-skeleton width="100%" height="160" :radius="20" />
      </view>

      <view v-else-if="errorMessage" class="post-detail__state pm-container">
        <pm-empty title="动态加载失败" :description="errorMessage">
          <pm-button @click="loadPost">重新加载</pm-button>
        </pm-empty>
      </view>

      <template v-else-if="post">
        <scroll-view
          class="post-detail__scroll"
          scroll-y
          :style="{ height: contentHeight }"
        >
          <view class="post-detail__content">
            <pm-image
              :src="post.coverUrl"
              width="100%"
              height="100%"
              :radius="0"
              mode="aspectFill"
              :image-label="post.content"
            />
          </view>

          <view class="post-detail__body pm-container">
            <view class="post-detail__author">
              <pm-avatar
                :src="post.author?.avatarUrl"
                :name="post.author?.nickname"
                :size="80"
              />
              <view class="post-detail__author-copy">
                <text class="post-detail__author-name">
                  {{ post.author?.nickname }}
                </text>
                <text class="post-detail__time">
                  {{ formatDate(post.createdAt, 'MM月DD日 HH:mm') }}
                </text>
              </view>
              <pm-tag
                :label="speciesLabel"
                tone="sage"
                size="small"
              />
            </view>

            <text class="post-detail__text">{{ post.content }}</text>
          </view>
        </scroll-view>

        <view class="post-detail__actions pm-safe-bottom">
          <pm-button
            variant="ghost"
            :class="{ 'post-detail__liked': post.isLiked }"
            @click="handleLike"
          >
            {{ post.isLiked ? '已点赞' : '点赞' }}
            {{ formatCompactNumber(post.likeCount) }}
          </pm-button>
          <pm-button open-type="share">
            分享
          </pm-button>
        </view>
      </template>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { APP_EVENTS } from '@/constants'
import { fetchPostDetail, togglePostLike } from '@/service/community'
import {
  createSharePath,
} from '@/utils/share'
import {
  formatCompactNumber,
  formatDate,
} from '@/utils/format'

const post = ref(null)
const postId = ref('')
const isLoading = ref(true)
const errorMessage = ref('')
const { totalHeight } = useNavbar()

const contentHeight = computed(
  () =>
    `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
)

const speciesLabel = computed(
  () =>
    ({
      cat: '猫猫',
      dog: '狗狗',
    })[post.value?.species] || '其他',
)

usePageShare(() => ({
  title: post.value?.content || 'Pets Me 宠物动态',
  path: createSharePath(
    '/packages/community/pages/post-detail/index',
    { postId: postId.value },
  ),
  imageUrl: post.value?.coverUrl || '',
}))

async function loadPost() {
  if (!postId.value) return
  isLoading.value = true
  errorMessage.value = ''

  try {
    post.value = await fetchPostDetail(postId.value)
  } catch (error) {
    errorMessage.value = error?.message || '请稍后重试'
  } finally {
    isLoading.value = false
  }
}

async function handleLike() {
  if (!(await requireAuthentication()) || !post.value) return

  const previousLiked = post.value.isLiked
  const previousCount = post.value.likeCount
  const nextLiked = !previousLiked
  post.value.isLiked = nextLiked
  post.value.likeCount = Math.max(
    0,
    previousCount + (nextLiked ? 1 : -1),
  )

  try {
    const result = await togglePostLike(postId.value, nextLiked)
    post.value.isLiked = result.isLiked
    post.value.likeCount = result.likeCount
    uni.$emit(APP_EVENTS.FEED_CHANGED)
  } catch (error) {
    post.value.isLiked = previousLiked
    post.value.likeCount = previousCount
    uni.$showToast(error?.message || '点赞失败')
  }
}

onLoad(options => {
  postId.value = options.postId || ''
  loadPost()
})

onShow(() => {
  uni.showShareMenu?.({
    withShareTicket: true,
    menus: ['shareAppMessage', 'shareTimeline'],
  })
})
</script>

<style lang="scss" scoped>
.post-detail {
  min-height: 100vh;
  overflow: hidden;

  &__content {
    width: 100%;
    height: 560rpx;
    background: var(--pm-color-surface-muted);
  }

  &__body {
    padding-top: var(--pm-space-6);
    padding-bottom: var(--pm-space-8);
  }

  &__author {
    display: flex;
    align-items: center;
    gap: var(--pm-space-3);
  }

  &__author-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 6rpx;
  }

  &__author-name {
    color: var(--pm-color-text);
    font-size: 28rpx;
    font-weight: 650;
  }

  &__time {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__text {
    display: block;
    margin-top: var(--pm-space-6);
    color: var(--pm-color-text);
    font-size: 30rpx;
    line-height: 1.8;
  }

  &__actions {
    position: fixed;
    right: 0;
    bottom: 0;
    left: 0;
    z-index: 20;
    display: flex;
    gap: var(--pm-space-3);
    padding: var(--pm-space-3) var(--pm-page-gutter);
    background: rgba(255, 253, 249, 0.94);
    border-top: 2rpx solid var(--pm-color-border);
    backdrop-filter: blur(16px);
  }

  &__liked {
    color: var(--pm-color-primary);
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
    padding-top: var(--pm-space-5);
  }

  &__state {
    padding-top: 140rpx;
  }
}
</style>
