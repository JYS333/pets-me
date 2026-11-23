import {
  computed,
  reactive,
  ref,
  watch,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useContentDeletion } from '@/composables/useContentDeletion'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { useUserStore } from '@/store'
import {
  fetchMyVotes,
  fetchParticipatedVotes,
} from '@/service/vote'
import { formatCompactNumber } from '@/utils/format'

export const voteHistoryTabs = [
  { label: '我发布的', value: 'published' },
  { label: '我参与的', value: 'participated' },
]

const VOTE_LOADERS = {
  published: fetchMyVotes,
  participated: fetchParticipatedVotes,
}

function createTabState() {
  return {
    items: [],
    isLoading: false,
    hasLoaded: false,
    errorMessage: '',
  }
}

export function useVoteHistory() {
  const userStore = useUserStore()
  const { isLoggedIn, profile } = storeToRefs(userStore)
  const { totalHeight } = useNavbar()
  const hasAccess = ref(false)
  const activeTab = ref('published')
  let isRouteReady = false
  const tabStates = reactive({
    published: createTabState(),
    participated: createTabState(),
  })

  const activeState = computed(() => tabStates[activeTab.value])
  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight.value}rpx)`,
  )
  const votes = computed(() => activeState.value.items)
  const isLoading = computed(() => activeState.value.isLoading)
  const hasLoaded = computed(() => activeState.value.hasLoaded)
  const errorMessage = computed(() => activeState.value.errorMessage)
  const createdVoteCount = computed(
    () => Number(profile.value?.stats?.createdVoteCount) || 0,
  )
  const participatedVoteCount = computed(
    () => Number(profile.value?.stats?.participatedVoteCount) || 0,
  )
  const voteNavStats = computed(() => [
    {
      label: '发布',
      value: formatCompactNumber(createdVoteCount.value),
    },
    {
      label: '参与',
      value: formatCompactNumber(participatedVoteCount.value),
    },
  ])
  const voteNavLabel = computed(
    () => `发起投票 ${createdVoteCount.value}，参与投票 ${participatedVoteCount.value}`,
  )
  const emptyTitle = computed(() =>
    activeTab.value === 'published' ? '还没有发起投票' : '还没有参与记录',
  )
  const emptyDescription = computed(() =>
    activeTab.value === 'published'
      ? '发起一个想听大家意见的问题吧。'
      : '去社区参与一个正在讨论的问题吧。',
  )

  const {
    isDeleteModalVisible,
    isDeleting,
    deleteModalTitle,
    deleteModalContent,
    handleVoteLongPress,
    shouldIgnoreTap,
    confirmDelete,
    resetDeleteState,
  } = useContentDeletion({
    canDelete: () =>
      hasAccess.value && activeTab.value === 'published',
    async removeVote(vote) {
      const items = tabStates.published.items
      const index = items.findIndex(item => item.id === vote.id)
      if (index >= 0) items.splice(index, 1)
      await userStore.refreshProfile()
    },
  })

  async function loadVotes({
    tab = activeTab.value,
    silent = false,
  } = {}) {
    if (!hasAccess.value) return

    const state = tabStates[tab]
    if (state.isLoading) return

    if (!silent || !state.hasLoaded) state.isLoading = true
    state.errorMessage = ''
    try {
      state.items = await VOTE_LOADERS[tab]()
      state.hasLoaded = true
    } catch (error) {
      if (!state.hasLoaded) {
        state.errorMessage =
          error?.message || '投票暂时没有加载出来。'
      }
    } finally {
      state.isLoading = false
    }
  }

  async function requestAccess() {
    if (!(await requireAuthentication())) return
    hasAccess.value = true
    await userStore.refreshProfile()
    await loadVotes()
  }

  function selectTab(tab) {
    activeTab.value = tab
  }

  function openVote(voteItem) {
    if (shouldIgnoreTap()) return
    if (
      activeTab.value === 'published' &&
      ['pending', 'rejected'].includes(voteItem.reviewStatus)
    ) {
      uni.$router.navigateTo({
        url: `/packages/profile/pages/audit-result/index?contentType=vote&contentId=${voteItem.id}`,
      })
      return
    }
    uni.$router.navigateTo({
      url: `/packages/community/pages/vote-detail/index?voteId=${voteItem.id}`,
    })
  }

  function handleTabLongPress(voteItem) {
    if (activeTab.value !== 'published') return
    handleVoteLongPress(voteItem)
  }

  function createVote() {
    uni.$router.navigateTo({
      url: '/packages/compose/pages/vote/index',
    })
  }

  function resetTabStates() {
    Object.values(tabStates).forEach(state => {
      state.items = []
      state.isLoading = false
      state.hasLoaded = false
      state.errorMessage = ''
    })
  }

  watch(activeTab, tab => {
    if (
      isRouteReady &&
      hasAccess.value &&
      !tabStates[tab].hasLoaded
    ) {
      loadVotes({ tab })
    }
  })

  watch(
    isLoggedIn,
    loggedIn => {
      hasAccess.value = loggedIn
      if (loggedIn && isRouteReady && !activeState.value.hasLoaded) {
        loadVotes()
      } else if (!loggedIn) {
        resetTabStates()
      }
    },
    { immediate: true },
  )

  onLoad(options => {
    activeTab.value =
      options?.tab === 'participated' ? 'participated' : 'published'
    isRouteReady = true
    if (isLoggedIn.value && !activeState.value.hasLoaded) {
      loadVotes()
    }
  })

  onShow(async () => {
    if (!isLoggedIn.value) return
    await userStore.refreshProfile()
    if (activeState.value.hasLoaded) loadVotes({ silent: true })
  })

  return {
    voteHistoryTabs,
    hasAccess,
    activeTab,
    contentHeight,
    votes,
    isLoading,
    hasLoaded,
    errorMessage,
    voteNavStats,
    voteNavLabel,
    emptyTitle,
    emptyDescription,
    isDeleteModalVisible,
    isDeleting,
    deleteModalTitle,
    deleteModalContent,
    requestAccess,
    selectTab,
    loadVotes,
    openVote,
    handleTabLongPress,
    createVote,
    confirmDelete,
    resetDeleteState,
  }
}
