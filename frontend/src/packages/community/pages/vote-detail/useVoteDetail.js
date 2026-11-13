import {
  computed,
  onBeforeUnmount,
  ref,
  watch,
} from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { APP_EVENTS } from '@/constants'
import {
  dismissVote,
} from '@/service/community'
import {
  fetchVoteDetail,
  fetchVoteReasons,
  submitVote,
} from '@/service/vote'
import { formatDate } from '@/utils/format'
import { createSharePath } from '@/utils/share'

export function useVoteDetail() {
  const voteId = ref('')
  const vote = ref(null)
  const reasons = ref([])
  const selectedOptionId = ref('')
  const reason = ref('')
  const reasonError = ref('')
  const isLoading = ref(true)
  const isSubmitting = ref(false)
  const submitError = ref('')
  const errorMessage = ref('')
  const isMoreVisible = ref(false)
  const currentTime = ref(Date.now())
  const reasonPage = ref(1)
  const reasonHasMore = ref(true)
  const isReasonsLoading = ref(false)
  const reasonsError = ref('')
  let clockTimer = null
  const { totalHeight } = useNavbar()

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}px)`,
  )

  const moreActions = [
    {
      label: '不感兴趣',
      value: 'dismiss',
      description: '从推荐流中移除这个投票',
    },
  ]

  const isExpired = computed(
    () =>
      Boolean(vote.value?.vote?.endsAt) &&
      new Date(vote.value.vote.endsAt).getTime() <= currentTime.value,
  )

  const showResults = computed(
    () => isExpired.value || Boolean(vote.value?.vote?.hasVoted),
  )

  const reasonCount = computed(
    () => vote.value?.vote?.reasonCount || reasons.value.length,
  )

  const deadlineText = computed(() => {
    if (isExpired.value) return '投票已截止'
    if (!vote.value?.vote?.endsAt) return ''

    const remaining = Math.max(
      0,
      new Date(vote.value.vote.endsAt).getTime() - currentTime.value,
    )
    const hours = Math.floor(remaining / 3600000)
    const minutes = Math.floor((remaining % 3600000) / 60000)
    return hours > 0 ? `${hours} 小时 ${minutes} 分后截止` : `${minutes} 分钟后截止`
  })

  const createdAtText = computed(
    () => formatDate(vote.value?.createdAt, 'MM月DD日'),
  )

  const reasonLoadStatus = computed(() => {
    if (isReasonsLoading.value) return 'loading'
    if (reasonsError.value) return 'error'
    if (!reasonHasMore.value) return 'no-more'
    return 'idle'
  })

  usePageShare(() => ({
    title: vote.value?.vote?.question || '来 Pets Me 帮我投一票',
    path: createSharePath(
      '/packages/community/pages/vote-detail/index',
      { voteId: voteId.value },
    ),
    imageUrl: '',
  }))

  watch(reason, value => {
    if (reasonError.value && value.trim()) reasonError.value = ''
    if (submitError.value) submitError.value = ''
  })

  async function loadVote() {
    if (!voteId.value) return
    isLoading.value = true
    errorMessage.value = ''
    submitError.value = ''

    try {
      vote.value = await fetchVoteDetail(voteId.value)
      selectedOptionId.value = vote.value?.vote?.selectedOptionId || ''
      if (showResults.value) await loadReasons({ reset: true })
    } catch (error) {
      errorMessage.value = error?.message || '请稍后重试'
    } finally {
      isLoading.value = false
    }
  }

  function selectOption(option) {
    if (showResults.value) return
    selectedOptionId.value = option.id
    reasonError.value = ''
    submitError.value = ''
  }

  function getOptionPercent(option) {
    const total = vote.value?.vote?.totalVotes || 0
    if (!total) return 0
    return Math.round(((option.voteCount || 0) / total) * 100)
  }

  async function submit() {
    if (isSubmitting.value) return

    if (!selectedOptionId.value) {
      uni.$showToast('请选择一个选项')
      return
    }
    if (!reason.value.trim()) {
      reasonError.value = '请填写投票理由'
      return
    }
    if (!(await requireAuthentication())) return

    isSubmitting.value = true
    reasonError.value = ''
    submitError.value = ''

    try {
      vote.value = await submitVote({
        voteId: voteId.value,
        optionId: selectedOptionId.value,
        reason: reason.value.trim(),
      })
      uni.$showToast('投票已提交')
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      await loadReasons({ reset: true })
    } catch (error) {
      submitError.value =
        error?.message || '提交未成功，你的选择与理由仍在。请再试一次。'
    } finally {
      isSubmitting.value = false
    }
  }

  async function loadReasons({ reset = false } = {}) {
    if (!reset && (isReasonsLoading.value || !reasonHasMore.value)) return
    if (reset) {
      reasonPage.value = 1
      reasons.value = []
      reasonHasMore.value = true
      reasonsError.value = ''
    }

    isReasonsLoading.value = true
    try {
      const result = await fetchVoteReasons({
        voteId: voteId.value,
        page: reasonPage.value,
        pageSize: 10,
      })
      reasons.value = reset
        ? result.list
        : [...reasons.value, ...result.list]
      reasonHasMore.value = result.hasMore
      reasonPage.value += 1
    } catch (error) {
      reasonsError.value = error?.message || '理由加载失败'
    } finally {
      isReasonsLoading.value = false
    }
  }

  function loadMoreReasons() {
    loadReasons()
  }

  async function handleMoreAction(action) {
    if (action.value !== 'dismiss') return

    try {
      await dismissVote(voteId.value)
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      uni.$showToast('将减少此类推荐')
      setTimeout(() => uni.$router.navigateBack(), 300)
    } catch (error) {
      uni.$showToast(error?.message || '操作失败')
    }
  }

  function openAuthorProfile() {
    const authorId = vote.value?.author?.id
    if (!authorId) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${authorId}`,
    })
  }

  onLoad(options => {
    voteId.value = options.voteId || ''
    loadVote()
    clockTimer = setInterval(() => {
      currentTime.value = Date.now()
    }, 30000)
  })

  onShow(() => {
    uni.showShareMenu?.({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline'],
    })
  })

  onBeforeUnmount(() => {
    clearInterval(clockTimer)
  })

  return {
    contentHeight,
    vote,
    reasons,
    selectedOptionId,
    reason,
    reasonError,
    submitError,
    isLoading,
    isSubmitting,
    errorMessage,
    isMoreVisible,
    moreActions,
    isExpired,
    showResults,
    reasonCount,
    deadlineText,
    createdAtText,
    reasonLoadStatus,
    loadVote,
    selectOption,
    getOptionPercent,
    submit,
    loadMoreReasons,
    handleMoreAction,
    openAuthorProfile,
  }
}
