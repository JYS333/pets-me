import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchFollowingUsers } from '@/service/profile'

const PAGE_SIZE = 20

export function useFollowingPage() {
  const { isLoggedIn, profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const users = ref([])
  const hasAccess = ref(false)
  const isLoading = ref(false)
  const isLoadingMore = ref(false)
  const hasLoaded = ref(false)
  const hasMore = ref(false)
  const currentPage = ref(0)
  const total = ref(0)
  const errorMessage = ref('')
  const loadMoreError = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const loadStatus = computed(() => {
    if (isLoadingMore.value) return 'loading'
    if (loadMoreError.value) return 'error'
    if (!hasMore.value && users.value.length) return 'no-more'
    return 'idle'
  })

  function resetList() {
    users.value = []
    total.value = 0
    currentPage.value = 0
    hasMore.value = false
    hasLoaded.value = false
    errorMessage.value = ''
    loadMoreError.value = ''
  }

  async function loadFollowing({ reset = false, silent = false } = {}) {
    if (!hasAccess.value || !profile.value?.id) return
    if (!reset && (isLoadingMore.value || !hasMore.value)) return

    const page = reset ? 1 : currentPage.value + 1
    const shouldShowLoading = reset && (!silent || !hasLoaded.value)
    if (shouldShowLoading) isLoading.value = true
    if (!reset) isLoadingMore.value = true
    if (reset) errorMessage.value = ''
    loadMoreError.value = ''

    try {
      const result = await fetchFollowingUsers(profile.value.id, {
        page,
        pageSize: PAGE_SIZE,
      })
      users.value = reset
        ? result.list
        : [...users.value, ...result.list]
      total.value = result.total
      currentPage.value = result.page
      hasMore.value = result.hasMore
      hasLoaded.value = true
    } catch (error) {
      if (reset) {
        if (!hasLoaded.value || !silent) {
          errorMessage.value = error?.message || '关注列表暂时没有加载出来。'
        }
      } else {
        loadMoreError.value = error?.message || '加载失败'
      }
    } finally {
      isLoading.value = false
      isLoadingMore.value = false
    }
  }

  async function requestAccess() {
    if (!(await requireAuthentication())) return
    hasAccess.value = true
    await loadFollowing({ reset: true })
  }

  function loadMore() {
    void loadFollowing()
  }

  function retryLoadMore() {
    void loadFollowing()
  }

  function openUser(user) {
    if (!user.id) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${user.id}`,
    })
  }

  watch(
    isLoggedIn,
    async loggedIn => {
      hasAccess.value = loggedIn
      if (loggedIn && !hasLoaded.value) {
        await loadFollowing({ reset: true })
      }
      if (!loggedIn) resetList()
    },
    { immediate: true },
  )

  onShow(() => {
    if (!hasAccess.value || !hasLoaded.value) return
    void loadFollowing({ reset: true, silent: true })
  })

  return {
    users,
    hasAccess,
    isLoading,
    hasLoaded,
    total,
    errorMessage,
    loadStatus,
    contentHeight,
    requestAccess,
    loadFollowing,
    loadMore,
    retryLoadMore,
    openUser,
  }
}
