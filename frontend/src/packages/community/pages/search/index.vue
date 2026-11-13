<template>
  <app-shell>
    <view class="search-page pm-page">
      <pm-navbar title="搜索" />

      <view class="search-page__main" :style="{ height: viewportHeight }">
        <view class="search-page__input pm-container">
          <pm-search-bar
            v-model="query"
            placeholder="搜索宠物、用户或话题"
            @search="handleSearch"
          />
        </view>

        <view class="search-page__results">
          <view v-if="isLoading" class="search-page__loading">
            <pm-skeleton width="100%" height="420" :radius="28" />
            <pm-skeleton width="100%" height="420" :radius="28" />
          </view>

          <view v-else-if="errorMessage" class="search-page__state">
            <pm-empty title="搜索失败" :description="errorMessage">
              <pm-button @click="loadResults({ reset: true })">
                重新搜索
              </pm-button>
            </pm-empty>
          </view>

          <view v-else-if="!hasSearched" class="search-page__state">
            <pm-empty
              title="找找感兴趣的宠物日常"
              description="输入昵称、内容关键词或话题后开始搜索。"
            />
          </view>

          <view v-else-if="!results.length" class="search-page__state">
            <pm-empty
              title="没有找到相关内容"
              description="换一个关键词再试试。"
            />
          </view>

          <virtual-feed
            v-else
            :items="results"
            height="100%"
            @load-more="loadMore"
          >
            <template #item="{ item }">
              <feed-vote-card
                v-if="item.cardType === 'vote'"
                :item="item"
                @open="openDetail"
                @author="openAuthor"
              />
              <feed-post-card
                v-else
                :item="item"
                @open="openDetail"
                @like="handleLike"
                @author="openAuthor"
              />
            </template>
            <template #footer>
              <pm-load-more :status="loadStatus" @retry="loadMore" />
            </template>
          </virtual-feed>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import FeedPostCard from '@/components/business/feed-post-card/index.vue'
import FeedVoteCard from '@/components/business/feed-vote-card/index.vue'
import VirtualFeed from '@/components/business/virtual-feed/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchFeed, togglePostLike } from '@/service/community'

const PAGE_SIZE = 10
const { totalHeight } = useNavbar()
const query = ref('')
const activeQuery = ref('')
const results = ref([])
const currentPage = ref(1)
const hasMore = ref(false)
const hasSearched = ref(false)
const isLoading = ref(false)
const isLoadingMore = ref(false)
const errorMessage = ref('')
const loadMoreError = ref('')
let requestSequence = 0

const viewportHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const loadStatus = computed(() => {
  if (isLoadingMore.value) return 'loading'
  if (loadMoreError.value) return 'error'
  if (!hasMore.value) return 'no-more'
  return 'idle'
})

useSharedEvents()

function useSharedEvents() {
  function handleFeedChanged() {
    if (activeQuery.value) loadResults({ reset: true })
  }

  uni.$on(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  onBeforeUnmount(() => uni.$off(APP_EVENTS.FEED_CHANGED, handleFeedChanged))
}

async function loadResults({ reset = false } = {}) {
  if (!activeQuery.value) return
  if (!reset && (isLoadingMore.value || !hasMore.value)) return

  const sequence = ++requestSequence
  if (reset) {
    currentPage.value = 1
    results.value = []
    hasMore.value = true
    errorMessage.value = ''
    isLoading.value = true
  } else {
    isLoadingMore.value = true
    loadMoreError.value = ''
  }

  try {
    const response = await fetchFeed({
      query: activeQuery.value,
      page: currentPage.value,
      pageSize: PAGE_SIZE,
      sort: 'latest',
    })
    if (sequence !== requestSequence) return

    results.value = reset
      ? response.list
      : [...results.value, ...response.list]
    hasMore.value = response.hasMore
    currentPage.value += 1
  } catch (error) {
    if (reset) {
      errorMessage.value = error?.message || '请稍后重试'
    } else {
      loadMoreError.value = error?.message || '加载失败'
    }
  } finally {
    if (sequence === requestSequence) {
      isLoading.value = false
      isLoadingMore.value = false
    }
  }
}

function handleSearch(value) {
  const normalizedQuery = String(value || '').trim()
  if (!normalizedQuery) {
    query.value = ''
    activeQuery.value = ''
    results.value = []
    hasSearched.value = false
    return
  }

  activeQuery.value = normalizedQuery
  hasSearched.value = true
  loadResults({ reset: true })
}

function loadMore() {
  loadResults()
}

function openDetail(item) {
  const path =
    item.cardType === 'vote'
      ? '/packages/community/pages/vote-detail/index'
      : '/packages/community/pages/post-detail/index'
  const queryString =
    item.cardType === 'vote'
      ? `voteId=${item.id}`
      : `postId=${item.id}`
  uni.$router.navigateTo({ url: `${path}?${queryString}` })
}

function openAuthor(item) {
  if (!item.author?.id) return
  uni.$router.navigateTo({
    url: `/packages/profile/pages/user/index?userId=${item.author.id}`,
  })
}

async function handleLike({ item, liked }) {
  if (!(await requireAuthentication())) return

  const previousLiked = item.isLiked
  const previousCount = item.likeCount
  item.isLiked = liked
  item.likeCount = Math.max(0, item.likeCount + (liked ? 1 : -1))

  try {
    const result = await togglePostLike(item.id, liked)
    item.isLiked = result.isLiked
    item.likeCount = result.likeCount
  } catch (error) {
    item.isLiked = previousLiked
    item.likeCount = previousCount
    uni.$showToast(error?.message || '点赞失败')
  }
}
</script>

<style lang="scss" scoped>
.search-page {
  height: 100vh;
  overflow: hidden;

  &__main {
    display: flex;
    min-height: 0;
    flex-direction: column;
  }

  &__input {
    flex: 0 0 auto;
    padding-top: var(--pm-space-3);
    padding-bottom: var(--pm-space-4);
  }

  &__results {
    min-height: 0;
    flex: 1;
    padding: 0 var(--pm-page-gutter);
  }

  &__loading {
    display: flex;
    gap: var(--pm-space-4);
    height: 100%;
  }

  &__state {
    min-height: 520rpx;
  }
}
</style>
