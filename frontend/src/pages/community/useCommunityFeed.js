import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
} from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  setTabBarContentMode,
  useTabbar,
} from '@/composables/useTabbar'
import { useTabPageLoading } from '@/composables/useTabPageLoading'
import { APP_EVENTS } from '@/constants'
import { togglePostLike } from '@/service/community'
import { useUserStore } from '@/store'
import {
  fetchPetCategories,
} from '@/service/petCategory'
import {
  createCommunityFilterGroups,
  getCommunityFilterLabel,
  hasCommunityFilter,
} from './communityFilters'
import {
  createCommunityStream,
  getCommunityStreamStatus,
  loadCommunityStream,
} from './communityFeedStream'
import { createCommunityNavigation } from './communityNavigation'
import { useCommunityHeader } from './useCommunityHeader'
import { usePublishedFeedInsertion } from './usePublishedFeedInsertion'
import { useCommunityShare } from './useCommunityShare'
import { useCommunityVoteMenu } from './useCommunityVoteMenu'

export const communityTabs = [
  { label: '帖子', value: 'post', tone: 'primary' },
  { label: '投票', value: 'vote', tone: 'secondary' },
]

export function useCommunityFeed() {
  const { isPageLoading, finishPageLoading } = useTabPageLoading()
  const userStore = useUserStore()
  const { isHeaderCompact, syncHeader } = useCommunityHeader(isPageLoading)
  const activeContentType = ref('post')
  const activeContentIndex = ref(0)
  const isSwiperTouchDisabled = ref(false)
  const isFilterVisible = ref(false)
  const postViewport = ref(null)
  const voteViewport = ref(null)
  const postStream = createCommunityStream('post')
  const voteStream = createCommunityStream('vote')
  const categoryTree = ref([])
  const {
    openSearch,
    openRanking,
    openVoteHistory,
    openDetail,
    openAuthor,
  } = createCommunityNavigation()

  const activeStream = computed(() =>
    activeContentType.value === 'post' ? postStream : voteStream,
  )
  const filterGroups = computed(() =>
    createCommunityFilterGroups(categoryTree.value),
  )
  const activeFilterValue = computed(() => ({
    category: activeStream.value.category,
    sort: activeStream.value.sort,
  }))
  const hasActiveFilter = computed(() =>
    hasCommunityFilter(activeStream.value),
  )
  const filterButtonLabel = computed(() =>
    getCommunityFilterLabel(filterGroups.value, activeFilterValue.value),
  )
  const postLoadStatus = computed(() => getCommunityStreamStatus(postStream))
  const voteLoadStatus = computed(() => getCommunityStreamStatus(voteStream))
  const voteLayoutItems = computed(() =>
    voteStream.items.map(item => {
      const optionCount = Math.min(item.vote?.options?.length || 2, 4)
      const optionHeight = optionCount * 88 + Math.max(0, optionCount - 1) * 8
      return {
        ...item,
        layoutHeight: 260 + optionHeight,
      }
    }),
  )
  const activeEmptyTitle = computed(() =>
    activeContentType.value === 'vote' ? '还没有投票' : '还没有社区内容',
  )
  const activeEmptyText = computed(() => activeContentType.value === 'vote'
    ? '还没有投票，发起一个问题听听大家的建议。'
    : '换个分类看看，或者发布第一篇宠物日常。')

  useTabbar()
  const {
    isVoteMenuVisible,
    selectedVoteItem,
    votingItemId,
    voteMenuActions,
    openVoteMenu,
    handleVoteMenuAction,
    handleInlineVote,
  } = useCommunityVoteMenu()

  const { isShareEnabled } = useCommunityShare(selectedVoteItem)
  const availableVoteMenuActions = computed(() =>
    voteMenuActions.filter(action =>
      action.value !== 'share' || isShareEnabled.value,
    ),
  )

  function getViewport(type) {
    return type === 'post' ? postViewport.value : voteViewport.value
  }

  usePublishedFeedInsertion({
    postStream,
    voteStream,
    activeContentType,
    loadStream,
    getViewport,
  })

  async function loadStream(type, { reset = false } = {}) {
    const stream = type === 'post' ? postStream : voteStream
    await loadCommunityStream(stream, { reset })
  }

  async function ensureStreamLoaded(type) {
    const stream = type === 'post' ? postStream : voteStream
    if (!stream.hasLoaded && !stream.initialError) {
      await loadStream(type, { reset: true })
    }
  }

  async function selectContentType(type) {
    if (type === activeContentType.value) return
    activeContentIndex.value = type === 'vote' ? 1 : 0
    await activateContentType(type)
  }

  async function activateContentType(type) {
    activeContentType.value = type
    activeContentIndex.value = type === 'vote' ? 1 : 0
    setTabBarContentMode(type)
    syncHeader((type === 'post' ? postStream : voteStream).scrollTop)
    await ensureStreamLoaded(type)
  }

  async function handleSwiperChange(event) {
    const type = Number(event.detail.current) === 1 ? 'vote' : 'post'
    if (type === activeContentType.value) return
    await activateContentType(type)
  }

  function handleImageGestureStart() {
    isSwiperTouchDisabled.value = true
  }

  function handleImageGestureEnd() {
    isSwiperTouchDisabled.value = false
  }

  function handleFeedScroll(type, event) {
    if (activeContentType.value !== type) return
    const stream = type === 'post' ? postStream : voteStream
    stream.scrollTop = Number(event.detail.scrollTop) || 0
    syncHeader(stream.scrollTop)
  }

  async function applyFilters(values) {
    const stream = activeStream.value
    stream.category = values.category || 'all'
    stream.sort = values.sort || 'recommended'
    await loadStream(activeContentType.value, { reset: true })
    await nextTick()
    getViewport(activeContentType.value)?.scrollToTop?.()
  }

  async function retryActiveStream() {
    await loadStream(activeContentType.value, { reset: true })
  }

  async function loadMore() {
    await loadStream(activeContentType.value)
  }

  async function refreshActiveStream() {
    const stream = activeStream.value
    stream.isRefreshing = true
    await loadStream(activeContentType.value, { reset: true })
    stream.isRefreshing = false
  }

  async function handleLike({ item, liked }) {
    if (item.isLocalPublished) {
      uni.$showToast('审核通过后可点赞')
      return
    }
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
      uni.$showToast(error?.message || '点赞失败，已恢复原状态')
    }
  }

  function handleFeedChanged() {
    if (postStream.hasLoaded) loadStream('post', { reset: true })
    if (voteStream.hasLoaded) loadStream('vote', { reset: true })
  }

  async function loadCategoryOptions() {
    try {
      categoryTree.value = await fetchPetCategories()
    } catch {
      categoryTree.value = []
    }
  }

  onMounted(async () => {
    setTabBarContentMode(activeContentType.value)
    uni.$on(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
    await userStore.bootstrapSession()
    await nextTick()
    await finishPageLoading()
    await nextTick()
    loadStream('post', { reset: true })
    loadCategoryOptions()
  })

  onShow(() => {
    setTabBarContentMode(activeContentType.value)
  })

  onBeforeUnmount(() => {
    uni.$off(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  })

  return {
    communityTabs,
    filterGroups,
    postViewport,
    voteViewport,
    postStream,
    voteStream,
    voteLayoutItems,
    activeContentType,
    activeContentIndex,
    isSwiperTouchDisabled,
    isPageLoading,
    activeStream,
    activeFilterValue,
    activeEmptyTitle,
    activeEmptyText,
    isHeaderCompact,
    hasActiveFilter,
    filterButtonLabel,
    postLoadStatus,
    voteLoadStatus,
    isFilterVisible,
    isVoteMenuVisible,
    voteMenuActions: availableVoteMenuActions,
    votingItemId,
    selectContentType,
    handleSwiperChange,
    handleImageGestureStart,
    handleImageGestureEnd,
    handleFeedScroll,
    applyFilters,
    retryActiveStream,
    loadMore,
    refreshActiveStream,
    openSearch,
    openRanking,
    openVoteHistory,
    openDetail,
    openAuthor,
    openVoteMenu,
    handleVoteMenuAction,
    handleLike,
    handleInlineVote,
  }
}
