<template>
  <app-shell>
    <view class="post-detail pm-page">
      <pm-navbar>
        <template #title>
          <view
            v-if="post"
            class="post-detail__nav"
          >
            <view
              class="post-detail__nav-author"
              aria-role="button"
              :aria-label="`查看${post.author?.nickname}的个人主页`"
              @tap.stop="openAuthorProfile"
            >
              <pm-avatar
                :src="post.author?.avatarUrl"
                :name="post.author?.nickname"
                :size="52"
                :show-skeleton="false"
              />
              <text class="post-detail__nav-author-name pm-fs-26 pm-lh-36">
                {{ post.author?.nickname }}
              </text>
            </view>
            <view
              v-if="authorFollowReady"
              class="post-detail__nav-follow"
              @tap.stop
            >
              <user-follow-action
                :person="post.author"
                :is-self="isAuthorSelf"
              />
            </view>
          </view>
        </template>
      </pm-navbar>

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
            <pm-button icon="retry" @click="loadPost">重新加载</pm-button>
          </pm-empty>
        </view>

        <template v-else-if="post">
          <view
            class="post-detail__hero"
          >
            <swiper
              class="post-detail__swiper"
              :current="currentImageIndex"
              aria-label="动态图片，可左右滑动"
              @change="handleImageChange"
            >
              <swiper-item
                v-for="(image, index) in postImages"
                :key="image.url"
              >
                <view
                  class="post-detail__slide"
                  aria-role="button"
                  :aria-label="`预览动态图片 ${index + 1}`"
                  @tap="previewImage(index)"
                >
                  <pm-image
                    :src="image.url"
                    width="100%"
                    height="100%"
                    :radius="0"
                    mode="aspectFill"
                    :image-label="`${post.content}，第 ${index + 1} 张`"
                  />
                </view>
              </swiper-item>
            </swiper>
            <view
              v-if="postImages.length > 1"
              class="post-detail__image-count"
              :aria-label="`第 ${currentImageIndex + 1} 张，共 ${postImages.length} 张`"
            >
              {{ currentImageIndex + 1 }}/{{ postImages.length }}
            </view>
          </view>

          <view class="post-detail__content">
            <text class="post-detail__title pm-type-title">{{ post.content }}</text>
            <text v-if="post.body" class="post-detail__body pm-type-body-relaxed">{{ post.body }}</text>

            <view v-if="post.tags?.length" class="post-detail__tags">
              <pm-tag
                v-for="tag in post.tags"
                :key="tag"
                :label="tag"
                tone="sage"
                variant="soft"
              />
            </view>

            <linked-pet-card
              v-for="linkedPet in linkedPets"
              :key="linkedPet.id"
              :pet="linkedPet"
              @open="openLinkedPet"
            />

            <text class="post-detail__time">
              {{ formatDate(post.createdAt, 'MM月DD日 HH:mm') }}
            </text>

            <view v-if="likeError" class="post-detail__notice">
              <pm-icon name="alert-circle" :size="30" />
              <text>{{ likeError }}</text>
            </view>
          </view>

          <pm-footer>
            <view class="post-detail__like-action">
              <pm-button
                block
                icon="thumbs-up"
                :loading="isLikePending"
                :style="likeButtonStyle"
                @click="handleLike"
              >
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
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import UserFollowAction from '@/components/business/user-follow-action/index.vue'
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
import LinkedPetCard from './components/LinkedPetCard.vue'
import { usePostImageGallery } from './usePostImageGallery'
import { usePostAuthorFollow } from './usePostAuthorFollow'

const post = ref(null)
const postId = ref('')
const isLoading = ref(true)
const isLikePending = ref(false)
const errorMessage = ref('')
const likeError = ref('')
const { totalHeight } = useNavbar()
const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)
const {
  currentImageIndex,
  postImages,
  resetImageIndex,
  handleImageChange,
  previewImage,
} = usePostImageGallery(post)

const likeButtonStyle = computed(() => ({
  opacity: 1,
  '--pm-button-color': 'var(--pm-color-primary-strong)',
  '--pm-button-background': post.value?.isLiked
    ? 'var(--pm-color-primary-selected)'
    : 'var(--pm-color-primary-soft)',
}))
const linkedPets = computed(() => {
  if (post.value?.linkedPets?.length) return post.value.linkedPets
  return post.value?.linkedPet ? [post.value.linkedPet] : []
})
const {
  authorFollowReady,
  isAuthorSelf,
  loadAuthorFollowState,
} = usePostAuthorFollow(post)

usePageShare({
  isEnabled: () => Boolean(post.value?.id && postId.value),
  getConfig: () => ({
    title: post.value?.content,
    imageUrl: postImages.value[0]?.url,
    link: createSharePath(
      '/packages/community/pages/post-detail/index',
      { postId: postId.value },
    ),
  }),
})

async function loadPost() {
  if (!postId.value) return
  isLoading.value = true
  errorMessage.value = ''
  try {
    post.value = await fetchPostDetail(postId.value)
    resetImageIndex()
    await loadAuthorFollowState(post.value.author)
  } catch (error) {
    errorMessage.value = error?.message || '请稍后重试'
  } finally {
    isLoading.value = false
  }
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

function openLinkedPet(linkedPet) {
  if (!linkedPet?.id) return
  uni.$router.navigateTo({
    url: `/packages/pet/pages/detail/index?petId=${linkedPet.id}`,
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

</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
