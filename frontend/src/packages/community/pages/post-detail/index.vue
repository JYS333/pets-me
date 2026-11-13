<template>
  <app-shell>
    <view class="post-detail pm-page">
      <pm-navbar title="动态" />

      <scroll-view
        class="post-detail__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="post-detail__loading pm-container">
          <pm-skeleton width="100%" height="860" :radius="0" />
          <pm-skeleton width="58%" height="42" :radius="16" />
          <pm-skeleton width="100%" height="180" :radius="24" />
        </view>

        <view v-else-if="errorMessage" class="post-detail__state pm-container">
          <pm-empty title="动态加载失败" :description="errorMessage">
            <pm-button @click="loadPost">重新加载</pm-button>
          </pm-empty>
        </view>

        <template v-else-if="post">
          <view
            class="post-detail__hero"
            role="button"
            aria-label="预览动态图片"
            @tap="previewImage"
          >
            <pm-image
              :src="post.coverUrl"
              width="100%"
              height="100%"
              :radius="0"
              mode="aspectFill"
              :image-label="post.content"
              :retryable="true"
            />
          </view>

          <view class="post-detail__content">
            <view
              class="post-detail__author"
              aria-role="button"
              :aria-label="`查看${post.author?.nickname}的个人主页`"
              @tap="openAuthorProfile"
            >
              <pm-avatar
                :src="post.author?.avatarUrl"
                :name="post.author?.nickname"
                :size="68"
              />
              <view class="post-detail__author-copy">
                <text class="post-detail__author-name">
                  {{ post.author?.nickname }}
                </text>
                <text class="post-detail__time">
                  {{ formatDate(post.createdAt, 'MM月DD日 HH:mm') }}
                </text>
              </view>
              <pm-tag :label="speciesLabel" tone="sage" />
              <pm-icon
                name="arrow-left"
                :size="22"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <text class="post-detail__title">{{ post.content }}</text>
            <text v-if="post.body" class="post-detail__body">{{ post.body }}</text>

            <view v-if="post.tags?.length" class="post-detail__tags">
              <pm-tag
                v-for="tag in post.tags"
                :key="tag"
                :label="tag"
                tone="sage"
                variant="soft"
              />
            </view>

            <view
              v-if="post.linkedPet"
              class="post-detail__pet"
              role="button"
              :aria-label="`进入${post.linkedPet.name}的个宠空间`"
              @tap="openLinkedPet"
            >
              <pm-image
                :src="post.linkedPet.avatarUrl"
                width="96rpx"
                height="96rpx"
                :radius="20"
                :image-label="post.linkedPet.name"
              />
              <view class="post-detail__pet-copy">
                <text class="post-detail__pet-context">这条日常里的小伙伴</text>
                <text class="post-detail__pet-name">
                  {{ post.linkedPet.name }}
                </text>
                <text class="post-detail__pet-meta">
                  {{ post.linkedPet.breed }}
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-secondary)"
              />
            </view>

            <text class="post-detail__note">生活没有什么大事，陪伴就是。</text>

            <view v-if="likeError" class="post-detail__notice">
              <pm-icon name="alert-circle" :size="30" />
              <text>{{ likeError }}</text>
            </view>
          </view>

          <pm-footer>
            <view class="post-detail__like-action">
              <pm-button
                block
                variant="secondary"
                :loading="isLikePending"
                :style="{ color: post.isLiked ? 'var(--pm-color-primary-strong)' : '' }"
                @click="handleLike"
              >
                <pm-icon name="thumbs-up" :size="30" />
                <text>
                  {{ post.isLiked ? '已点赞' : '点赞' }}
                  {{ formatCompactNumber(post.likeCount) }}
                </text>
              </pm-button>
            </view>
            <pm-button
              icon-only
              variant="ghost"
              open-type="share"
              aria-label="分享动态"
            >
              <pm-icon name="share" :size="34" />
            </pm-button>
          </pm-footer>
        </template>
      </scroll-view>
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
  formatCompactNumber,
  formatDate,
} from '@/utils/format'
import { createSharePath } from '@/utils/share'

const post = ref(null)
const postId = ref('')
const isLoading = ref(true)
const isLikePending = ref(false)
const errorMessage = ref('')
const likeError = ref('')
const { totalHeight } = useNavbar()
const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const speciesLabel = computed(
  () =>
    ({
      cat: '猫猫',
      dog: '狗狗',
      other: '其他',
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

function previewImage() {
  if (!post.value?.coverUrl) return
  uni.previewImage({
    current: post.value.coverUrl,
    urls: [post.value.coverUrl],
  })
}

async function handleLike() {
  if (isLikePending.value || !(await requireAuthentication()) || !post.value) {
    return
  }

  const previousLiked = post.value.isLiked
  const previousCount = post.value.likeCount
  const nextLiked = !previousLiked
  likeError.value = ''
  isLikePending.value = true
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
    likeError.value =
      error?.message || '点赞没有成功，原状态已恢复。请再试一次。'
  } finally {
    isLikePending.value = false
  }
}

function openLinkedPet() {
  if (!post.value?.linkedPet?.id) return
  uni.$router.navigateTo({
    url: `/packages/pet/pages/detail/index?petId=${post.value.linkedPet.id}`,
  })
}

function openAuthorProfile() {
  if (!post.value?.author?.id) return
  uni.$router.navigateTo({
    url: `/packages/profile/pages/user/index?userId=${post.value.author.id}`,
  })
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
@import './index.scss';
</style>
