import {
  computed,
  onBeforeUnmount,
  ref,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchFeed, togglePostLike } from '@/service/community'

const PAGE_SIZE = 10

export function useSearchPage() {
  const { totalHeight } = useNavbar()
  const query = ref('')
  const searchType = ref('post')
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
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const searchTypeLabel = computed(() =>
    searchType.value === 'vote' ? '投票' : '日常',
  )
  const searchPlaceholder = computed(() =>
    searchType.value === 'vote'
      ? '搜索投票问题或话题'
      : '搜索宠物、用户或话题',
  )
  const emptyTitle = computed(() =>
    searchType.value === 'vote'
      ? '找找感兴趣的宠物投票'
      : '找找感兴趣的宠物日常',
  )
  const emptyDescription = computed(() =>
    searchType.value === 'vote'
      ? '输入问题关键词或话题后开始搜索。'
      : '输入昵称、内容关键词或话题后开始搜索。',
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
        contentType: searchType.value,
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
      resetSearch()
      return
    }

    activeQuery.value = normalizedQuery
    hasSearched.value = true
    loadResults({ reset: true })
  }

  function toggleSearchType() {
    searchType.value = searchType.value === 'vote' ? 'post' : 'vote'
    if (activeQuery.value) loadResults({ reset: true })
  }

  function resetSearch() {
    requestSequence += 1
    query.value = ''
    activeQuery.value = ''
    results.value = []
    hasSearched.value = false
    currentPage.value = 1
    hasMore.value = false
    isLoading.value = false
    isLoadingMore.value = false
    errorMessage.value = ''
    loadMoreError.value = ''
  }

  function loadMore() {
    loadResults()
  }

  function goBack() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }
    uni.$router.reLaunch({ url: '/pages/community/index' })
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

  return {
    query,
    results,
    hasSearched,
    isLoading,
    errorMessage,
    viewportHeight,
    searchTypeLabel,
    searchPlaceholder,
    emptyTitle,
    emptyDescription,
    loadStatus,
    loadResults,
    handleSearch,
    toggleSearchType,
    resetSearch,
    loadMore,
    goBack,
    openDetail,
    openAuthor,
    handleLike,
  }
}
