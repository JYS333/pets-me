<template>
  <app-shell>
    <view class="profile-posts pm-page">
      <pm-navbar title="我的帖子">
        <template #right>
          <profile-nav-summary
            v-if="hasAccess"
            :items="postNavStats"
            :label="postNavLabel"
          />
        </template>
      </pm-navbar>

      <scroll-view
        class="profile-posts__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="profile-posts__content pm-container pm-animate-fade-in">
          <pm-page-heading
            embedded
            eyebrow="MY LITTLE MOMENTS"
            title="我记录的，"
            accent="小日常。"
          />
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

          <view
            v-else-if="!hasLoaded && isLoading"
            class="profile-posts__loading"
          >
            <pm-skeleton width="100%" height="216" :radius="24" />
            <pm-skeleton width="100%" height="216" :radius="24" />
          </view>

          <view
            v-else-if="!hasLoaded && errorMessage"
            class="profile-posts__state"
          >
            <pm-empty title="帖子加载失败" :description="errorMessage">
              <pm-button icon="retry" @click="loadPosts()">
                重新加载
              </pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="hasLoaded && !posts.length"
            title="还没有留下日常"
            description="它的每个小瞬间，都值得拥有一张照片。"
          >
            <pm-button icon="publish" @click="createPost">
              发布第一条动态
            </pm-button>
          </pm-empty>

          <view v-else-if="hasLoaded" class="profile-posts__grid">
            <profile-post-grid
              :items="posts"
              show-review-status
              @open="openPost"
              @longpress="handlePostLongPress"
            />
          </view>
        </view>
      </scroll-view>

      <pm-modal
        v-model="isDeleteModalVisible"
        :title="deleteModalTitle"
        :content="deleteModalContent"
        confirm-text="确认删除"
        cancel-text="取消"
        danger
        :loading="isDeleting"
        :cancel-disabled="isDeleting"
        @confirm="confirmDelete"
        @cancel="resetDeleteState"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import ProfileNavSummary from '@/components/business/profile-nav-summary/index.vue'
import ProfilePostGrid from '@/components/business/profile-post-grid/index.vue'
import { useContentDeletion } from '@/composables/useContentDeletion'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchMyPosts } from '@/service/community'
import { formatCompactNumber } from '@/utils/format'

const userStore = useUserStore()
const { isLoggedIn, profile } = storeToRefs(userStore)
const { totalHeight } = useNavbar()
const hasAccess = ref(false)
const isLoading = ref(false)
const hasLoaded = ref(false)
const posts = ref([])
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)
const postCount = computed(
  () => Number(profile.value?.stats?.postCount) || 0,
)
const postLikeCount = computed(
  () => Number(profile.value?.stats?.likeCount) || 0,
)
const postNavStats = computed(() => [
  { label: '发布', value: formatCompactNumber(postCount.value) },
  { label: '获赞', value: formatCompactNumber(postLikeCount.value) },
])
const postNavLabel = computed(
  () => `发布帖子 ${postCount.value}，累计获赞 ${postLikeCount.value}`,
)

const {
  isDeleteModalVisible,
  isDeleting,
  deleteModalTitle,
  deleteModalContent,
  handlePostLongPress,
  shouldIgnoreTap,
  confirmDelete,
  resetDeleteState,
} = useContentDeletion({
  canDelete: () => hasAccess.value,
  async removePost(post) {
    const index = posts.value.findIndex(item => item.id === post.id)
    if (index >= 0) posts.value.splice(index, 1)
    await userStore.refreshProfile()
  },
})

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  await loadPosts()
}

async function loadPosts(options = {}) {
  if (!hasAccess.value) return
  const { silent = false } = options
  const shouldShowLoading = !silent || !hasLoaded.value
  if (shouldShowLoading) isLoading.value = true
  errorMessage.value = ''
  try {
    posts.value = await fetchMyPosts()
    hasLoaded.value = true
  } catch {
    if (!hasLoaded.value) {
      errorMessage.value = '帖子暂时没有加载出来。'
    }
  } finally {
    isLoading.value = false
  }
}

function openPost(post) {
  if (shouldIgnoreTap()) return
  if (['pending', 'rejected'].includes(post.reviewStatus)) {
    uni.$router.navigateTo({
      url: `/packages/profile/pages/audit-result/index?contentType=post&contentId=${post.id}`,
    })
    return
  }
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

onShow(async () => {
  if (!isLoggedIn.value) return
  await userStore.refreshProfile()
  if (hasLoaded.value) loadPosts({ silent: true })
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

  &__subtitle {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--pm-space-4);
    margin-top: var(--pm-space-6);
  }

  &__grid {
    margin-top: var(--pm-space-6);
  }
}
</style>
