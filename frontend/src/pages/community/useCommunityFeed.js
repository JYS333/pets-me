import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { useTabbar } from '@/composables/useTabbar'
import { APP_EVENTS } from '@/constants'
import { fetchFeed, togglePostLike } from '@/service/community'

const PAGE_SIZE = 10
export const categoryItems = [
  { label: '全部', value: 'all' },
  { label: '猫猫', value: 'cat' },
  { label: '狗狗', value: 'dog' },
  { label: '其他', value: 'other' },
]
export const sortOptions = [
  { label: '推荐', value: 'recommended' },
  { label: '最新', value: 'latest' },
  { label: '最热', value: 'hot' },
]
export const filterGroups = [
  {
    key: 'sort',
    label: '排序方式',
    options: sortOptions,
  },
]

export function useCommunityFeed() {
  const { totalHeight } = useNavbar()
  const virtualFeed = ref(null)
  const selectedCategory = ref('all')
  const selectedSort = ref('recommended')
  const isFilterVisible = ref(false)
  const feedItems = ref([])
  const currentPage = ref(1)
  const hasMore = ref(true)
  const isInitialLoading = ref(true)
  const isRefreshing = ref(false)
  const isLoadingMore = ref(false)
  const initialError = ref('')
  const loadMoreError = ref('')
  let requestSequence = 0

  const viewportHeight = computed(
    () =>
      `calc(100vh - ${totalHeight}px - 156rpx - env(safe-area-inset-bottom))`,
  )
  const loadStatus = computed(() => {
    if (isLoadingMore.value) return 'loading'
    if (loadMoreError.value) return 'error'
    if (!hasMore.value) return 'no-more'
    return 'idle'
  })
  const selectedSortLabel = computed(
    () =>
      selectedSort.value === 'recommended'
        ? '筛选'
        : sortOptions.find(option => option.value === selectedSort.value)
            ?.label || '筛选',
  )
  const filterValue = computed(() => ({ sort: selectedSort.value }))

  useTabbar()

  async function loadFeed({ reset = false } = {}) {
    if (!reset && (isLoadingMore.value || !hasMore.value)) return

    const sequence = ++requestSequence
    if (reset) {
      currentPage.value = 1
      hasMore.value = true
      initialError.value = ''
      loadMoreError.value = ''
      if (!isRefreshing.value) isInitialLoading.value = true
    } else {
      isLoadingMore.value = true
      loadMoreError.value = ''
    }

    try {
      const result = await fetchFeed({
        page: currentPage.value,
        pageSize: PAGE_SIZE,
        category: selectedCategory.value,
        sort: selectedSort.value,
      })
      if (sequence !== requestSequence) return

      feedItems.value = reset
        ? result.list
        : [...feedItems.value, ...result.list]
      hasMore.value = result.hasMore
      currentPage.value += 1
    } catch (error) {
      if (reset) {
        initialError.value = error?.message || '请稍后重试'
      } else {
        loadMoreError.value = error?.message || '加载失败'
      }
    } finally {
      if (sequence === requestSequence) {
        isInitialLoading.value = false
        isLoadingMore.value = false
      }
    }
  }

  function loadMore() {
    loadFeed()
  }

  async function refreshFeed() {
    isRefreshing.value = true
    await loadFeed({ reset: true })
    isRefreshing.value = false
  }

  async function resetFeed() {
    await loadFeed({ reset: true })
    await nextTick()
    virtualFeed.value?.scrollToTop?.()
  }

  function applyFilters(values) {
    if (values.sort && selectedSort.value !== values.sort) {
      selectedSort.value = values.sort
    }
  }

  function openSearch() {
    uni.$router.navigateTo({
      url: '/packages/community/pages/search/index',
    })
  }

  function openDetail(item) {
    const path =
      item.cardType === 'vote'
        ? '/packages/community/pages/vote-detail/index'
        : '/packages/community/pages/post-detail/index'
    const query =
      item.cardType === 'vote'
        ? `voteId=${item.id}`
        : `postId=${item.id}`
    uni.$router.navigateTo({ url: `${path}?${query}` })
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

  function handleFeedChanged() {
    loadFeed({ reset: true })
  }

  watch([selectedCategory, selectedSort], resetFeed)

  onMounted(() => {
    loadFeed({ reset: true })
    uni.$on(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  })

  onBeforeUnmount(() => {
    uni.$off(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  })

  return {
    categoryItems,
    filterGroups,
    virtualFeed,
    selectedCategory,
    selectedSort,
    isFilterVisible,
    feedItems,
    isInitialLoading,
    isRefreshing,
    initialError,
    viewportHeight,
    loadStatus,
    selectedSortLabel,
    filterValue,
    loadFeed,
    loadMore,
    refreshFeed,
    applyFilters,
    openSearch,
    openDetail,
    handleLike,
  }
}
