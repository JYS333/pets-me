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
  fetchVoteDetail,
  fetchVoteReasons,
  submitVote,
} from '@/service/vote'
import { formatDate } from '@/utils/format'
import { getImageInfo } from '@/utils/media'
import { createSharePath } from '@/utils/share'

const NAVBAR_CONTENT_OFFSET = 48

export function useVoteDetail() {
  const voteId = ref('')
  const vote = ref(null)
  const reasons = ref([])
  const selectedOptionId = ref('')
  const reason = ref('')
  const isLoading = ref(true)
  const isSubmitting = ref(false)
  const submitError = ref('')
  const errorMessage = ref('')
  const currentTime = ref(Date.now())
  const reasonPage = ref(1)
  const reasonHasMore = ref(true)
  const isReasonsLoading = ref(false)
  const reasonsError = ref('')
  let clockTimer = null
  const { totalHeight } = useNavbar()

  const contentHeight = computed(
    () => `calc(100vh - ${Math.max(0, totalHeight - NAVBAR_CONTENT_OFFSET)}rpx)`,
  )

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
  const voteImages = computed(() =>
    (vote.value?.vote?.images || [])
      .map(normalizeVoteImage)
      .filter(image => image.url),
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
    () => `${formatDate(vote.value?.createdAt, 'MM月DD日')}发布`,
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
    submitError.value = ''
  }

  function getOptionPercent(option) {
    const total = vote.value?.vote?.totalVotes || 0
    if (!total) return 0
    return Math.round(((option.voteCount || 0) / total) * 100)
  }

  async function previewVoteImage(index) {
    const sourceUrls = voteImages.value.map(image => image.url)
    if (!sourceUrls.length) return

    const urls = await Promise.all(sourceUrls.map(resolvePreviewUrl))
    const current = urls[index] || urls[0]

    try {
      await new Promise((resolve, reject) => {
        uni.previewImage({
          current,
          urls,
          success: resolve,
          fail: reject,
        })
      })
    } catch {
      uni.$showToast('图片预览失败，请稍后重试')
    }
  }

  async function submit() {
    if (isSubmitting.value) return

    if (!selectedOptionId.value) {
      uni.$showToast('请选择一个选项')
      return
    }
    if (!(await requireAuthentication())) return

    isSubmitting.value = true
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
    submitError,
    isLoading,
    isSubmitting,
    errorMessage,
    isExpired,
    showResults,
    reasonCount,
    voteImages,
    deadlineText,
    createdAtText,
    reasonLoadStatus,
    loadVote,
    selectOption,
    getOptionPercent,
    previewVoteImage,
    submit,
    loadMoreReasons,
    openAuthorProfile,
  }
}

function normalizeVoteImage(image) {
  if (typeof image === 'string') return { url: image }
  return {
    url: image?.url || image?.tempFilePath || '',
    width: image?.width || 0,
    height: image?.height || 0,
  }
}

async function resolvePreviewUrl(url) {
  if (/^(https?:|wxfile:|file:)/.test(url)) return url

  try {
    const imageInfo = await getImageInfo(url)
    return imageInfo.path || url
  } catch {
    return url
  }
}
