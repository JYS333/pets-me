import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useTabbar } from '@/composables/useTabbar'
import { APP_EVENTS } from '@/constants'
import { togglePostLike } from '@/service/community'
import {
  createCommunityStream,
  getCommunityStreamStatus,
  loadCommunityStream,
} from './communityFeedStream'

export const communityTabs = [
  { label: '帖子', value: 'post' },
  { label: '投票', value: 'vote' },
]

export const filterGroups = [
  {
    key: 'category',
    label: '宠物分类',
    options: [
      { label: '全部', value: 'all' },
      { label: '猫猫', value: 'cat' },
      { label: '狗狗', value: 'dog' },
      { label: '其他', value: 'other' },
    ],
  },
  {
    key: 'sort',
    label: '排序方式',
    options: [
      { label: '推荐', value: 'recommended' },
      { label: '最新', value: 'latest' },
      { label: '最热', value: 'hot' },
    ],
  },
]

const publishActions = [
  {
    label: '发晒图',
    value: 'post',
    description: '分享宠物的日常照片',
  },
  {
    label: '发起投票',
    value: 'vote',
    description: '让大家帮忙拿个主意',
  },
]

export function useCommunityFeed() {
  const activeContentType = ref('post')
  const isFilterVisible = ref(false)
  const isPublishMenuVisible = ref(false)
  const isHeaderCompact = ref(false)
  const postViewport = ref(null)
  const voteViewport = ref(null)
  const postStream = createCommunityStream('post')
  const voteStream = createCommunityStream('vote')
  const touchStart = reactive({ x: 0, y: 0 })

  const activeStream = computed(() =>
    activeContentType.value === 'post' ? postStream : voteStream,
  )
  const activeFilterValue = computed(() => ({
    category: activeStream.value.category,
    sort: activeStream.value.sort,
  }))
  const filterCount = computed(() => {
    const stream = activeStream.value
    return Number(stream.category !== 'all') + Number(stream.sort !== 'recommended')
  })
  const postLoadStatus = computed(() => getCommunityStreamStatus(postStream))
  const voteLoadStatus = computed(() => getCommunityStreamStatus(voteStream))
  const voteLayoutItems = computed(() =>
    voteStream.items.map(item => {
      const optionCount = Math.min(item.vote?.options?.length || 2, 3)
      return {
        ...item,
        layoutHeight: 470 + Math.max(0, optionCount - 2) * 80,
      }
    }),
  )
  const activeEmptyTitle = computed(() =>
    activeContentType.value === 'vote' ? '还没有投票' : '还没有社区内容',
  )
  const activeEmptyText = computed(() =>
    activeContentType.value === 'vote'
      ? '还没有投票，发起一个问题听听大家的建议。'
      : '换个分类看看，或者发布第一篇宠物日常。',
  )

  useTabbar()

  function getViewport(type) {
    return type === 'post' ? postViewport.value : voteViewport.value
  }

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
    activeContentType.value = type
    isHeaderCompact.value = Boolean(
      (type === 'post' ? postStream : voteStream).scrollTop > 64,
    )
    await ensureStreamLoaded(type)
  }

  function handleFeedScroll(type, event) {
    if (activeContentType.value !== type) return
    const stream = type === 'post' ? postStream : voteStream
    stream.scrollTop = Number(event.detail.scrollTop) || 0
    isHeaderCompact.value = stream.scrollTop > 64
  }

  function handleTouchStart(event) {
    const touch = event.touches?.[0]
    if (!touch) return
    touchStart.x = touch.clientX
    touchStart.y = touch.clientY
  }

  function handleTouchEnd(event) {
    const touch = event.changedTouches?.[0]
    if (!touch) return
    const deltaX = touch.clientX - touchStart.x
    const deltaY = touch.clientY - touchStart.y
    if (Math.abs(deltaX) < 56 || Math.abs(deltaX) < Math.abs(deltaY) * 1.25) return

    if (deltaX < 0 && activeContentType.value === 'post') {
      selectContentType('vote')
    } else if (deltaX > 0 && activeContentType.value === 'vote') {
      selectContentType('post')
    }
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
      uni.$showToast(error?.message || '点赞失败，已恢复原状态')
    }
  }

  async function handlePublishAction(action) {
    if (!(await requireAuthentication())) return
    const path =
      action.value === 'vote'
        ? '/packages/compose/pages/vote/index'
        : '/packages/compose/pages/post/index'
    uni.$router.navigateTo({ url: path })
  }

  function handleFeedChanged() {
    if (postStream.hasLoaded) loadStream('post', { reset: true })
    if (voteStream.hasLoaded) loadStream('vote', { reset: true })
  }

  onMounted(() => {
    loadStream('post', { reset: true })
    uni.$on(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  })

  onBeforeUnmount(() => {
    uni.$off(APP_EVENTS.FEED_CHANGED, handleFeedChanged)
  })

  return {
    communityTabs,
    filterGroups,
    publishActions,
    postViewport,
    voteViewport,
    postStream,
    voteStream,
    voteLayoutItems,
    activeContentType,
    activeStream,
    activeFilterValue,
    activeEmptyTitle,
    activeEmptyText,
    filterCount,
    postLoadStatus,
    voteLoadStatus,
    isFilterVisible,
    isPublishMenuVisible,
    isHeaderCompact,
    selectContentType,
    handleFeedScroll,
    handleTouchStart,
    handleTouchEnd,
    applyFilters,
    retryActiveStream,
    loadMore,
    refreshActiveStream,
    openSearch,
    openDetail,
    openAuthor,
    handleLike,
    handlePublishAction,
  }
}
