<template>
  <app-shell>
    <view class="profile-posts pm-page">
      <pm-navbar title="我的帖子" />

      <scroll-view
        class="profile-posts__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="profile-posts__content pm-container pm-animate-fade-in">
          <text class="pm-eyebrow">MY LITTLE MOMENTS</text>
          <text class="profile-posts__title">我记录的小日常</text>
          <text class="profile-posts__subtitle">
            照片留得住，日子就不会悄悄溜走。
          </text>

          <view v-if="!hasAccess" class="profile-posts__state">
            <pm-empty
              title="登录后，接着记录"
              description="登录后查看你的发布记录，当前位置会为你保留。"
            >
              <pm-button @click="requestAccess">登录后查看</pm-button>
            </pm-empty>
          </view>

          <view v-else-if="isLoading" class="profile-posts__loading">
            <pm-skeleton width="100%" height="216" :radius="24" />
            <pm-skeleton width="100%" height="216" :radius="24" />
          </view>

          <view v-else-if="errorMessage" class="profile-posts__state">
            <pm-empty title="帖子加载失败" :description="errorMessage">
              <pm-button @click="loadPosts">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!posts.length"
            title="还没有留下日常"
            description="它的每个小瞬间，都值得拥有一张照片。"
          >
            <pm-button @click="createPost">发布第一条动态</pm-button>
          </pm-empty>

          <view v-else class="profile-posts__list">
            <view
              v-for="post in posts"
              :key="post.id"
              class="my-post"
              aria-role="button"
              :aria-label="`查看帖子：${post.content}`"
              hover-class="my-post--pressed"
              @tap="openPost(post)"
            >
              <view class="my-post__image">
                <pm-image
                  :src="post.coverUrl"
                  width="100%"
                  height="100%"
                  :radius="20"
                  mode="aspectFill"
                  :image-label="post.content"
                  :retryable="true"
                />
              </view>
              <view class="my-post__copy">
                <pm-tag
                  :label="statusLabel(post.reviewStatus)"
                  :tone="statusTone(post.reviewStatus)"
                  size="small"
                />
                <text class="my-post__content">{{ post.content }}</text>
                <text class="my-post__meta">
                  {{ formatDate(post.createdAt, 'MM月DD日 HH:mm') }}
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchMyPosts } from '@/service/community'
import { formatDate } from '@/utils/format'

const { isLoggedIn } = storeToRefs(useUserStore())
const { totalHeight } = useNavbar()
const hasAccess = ref(false)
const isLoading = ref(false)
const hasLoaded = ref(false)
const posts = ref([])
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const statusLabels = {
  reviewing: '审核中',
  published: '已发布',
  rejected: '未通过',
  removed: '已下架',
}

function statusLabel(status) {
  return statusLabels[status] || '已发布'
}

function statusTone(status) {
  if (status === 'published') return 'success'
  if (status === 'reviewing') return 'primary'
  return 'danger'
}

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  await loadPosts()
}

async function loadPosts() {
  if (!hasAccess.value) return
  isLoading.value = true
  errorMessage.value = ''
  try {
    posts.value = await fetchMyPosts()
    hasLoaded.value = true
  } catch {
    errorMessage.value = '帖子暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

function openPost(post) {
  uni.$router.navigateTo({
    url: `/packages/community/pages/post-detail/index?postId=${post.id}`,
  })
}

function createPost() {
  uni.$router.navigateTo({
    url: '/packages/compose/pages/post/index',
  })
}

watch(
  isLoggedIn,
  async loggedIn => {
    hasAccess.value = loggedIn
    if (loggedIn && !hasLoaded.value) await loadPosts()
    if (!loggedIn) {
      posts.value = []
      hasLoaded.value = false
    }
  },
  { immediate: true },
)

onShow(() => {
  if (isLoggedIn.value && hasLoaded.value) loadPosts()
})
</script>

<style lang="scss" scoped>
.profile-posts {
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
    font-size: 46rpx;
    font-weight: 720;
  }

  &__subtitle {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading,
  &__list {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
    margin-top: var(--pm-space-6);
  }
}

.my-post {
  display: flex;
  align-items: flex-start;
  gap: var(--pm-space-3);
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.55;
  }

  &__image {
    width: 180rpx;
    height: 216rpx;
    overflow: hidden;
    flex: 0 0 auto;
    background: var(--pm-color-surface-muted);
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: var(--pm-space-2);
  }

  &__content {
    display: -webkit-box;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: 27rpx;
    font-weight: 600;
    line-height: 1.6;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
  }

  &__meta {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }
}
</style>
