import {
  computed,
  onBeforeUnmount,
  ref,
} from 'vue'
import { storeToRefs } from 'pinia'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchFeed, togglePostLike } from '@/service/community'
import { searchUsers } from '@/service/profile'
import { useUserStore } from '@/store'

const PAGE_SIZE = 10
const SEARCH_TYPES = ['post', 'vote', 'user']

export function useSearchPage() {
  const { profile } = storeToRefs(useUserStore())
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
  const currentUserId = computed(() => profile.value?.id || '')
  let requestSequence = 0

  const viewportHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const searchTypeLabel = computed(() => ({
    post: '日常',
    vote: '投票',
    user: '用户',
  })[searchType.value])
  const searchPlaceholder = computed(() => ({
    post: '搜索宠物日常或话题',
    vote: '搜索投票问题或话题',
    user: '搜索用户昵称或用户号',
  })[searchType.value])
  const emptyTitle = computed(() => ({
    post: '找找感兴趣的宠物日常',
    vote: '找找感兴趣的宠物投票',
    user: '找找一起照顾它的人',
  })[searchType.value])
  const emptyDescription = computed(() =>
    searchType.value === 'user'
      ? '输入昵称或用户号后开始搜索。'
      : '输入内容关键词或话题后开始搜索。',
  )
  const resultMeta = computed(() => {
    if (!results.value.length) return ''
    if (searchType.value === 'user') {
      return `找到 ${results.value.length} 位用户`
    }
    return `相关${searchTypeLabel.value} ${results.value.length} 条`
  })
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
      const response =
        searchType.value === 'user'
          ? await searchUsers({
              query: activeQuery.value,
              page: currentPage.value,
              pageSize: PAGE_SIZE,
            })
          : await fetchFeed({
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
    const currentIndex = SEARCH_TYPES.indexOf(searchType.value)
    searchType.value =
      SEARCH_TYPES[(currentIndex + 1) % SEARCH_TYPES.length]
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

  function openUser(user) {
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${user.id}`,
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
    searchType,
    results,
    hasSearched,
    isLoading,
    errorMessage,
    currentUserId,
    viewportHeight,
    searchTypeLabel,
    searchPlaceholder,
    emptyTitle,
    emptyDescription,
    resultMeta,
    loadStatus,
    loadResults,
    handleSearch,
    toggleSearchType,
    resetSearch,
    loadMore,
    goBack,
    openDetail,
    openAuthor,
    openUser,
    handleLike,
  }
}
