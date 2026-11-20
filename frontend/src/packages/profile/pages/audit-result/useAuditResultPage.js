import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { fetchPostReviewDetail } from '@/service/community'
import { fetchVoteReviewDetail } from '@/service/vote'
import { formatDate } from '@/utils/format'

const STATUS_TITLES = {
  draft: '草稿尚未提交',
  pending: '内容正在审核',
  rejected: '这次没有通过审核',
  published: '内容已经通过审核',
}

const STATUS_DESCRIPTIONS = {
  draft: '完善内容后即可提交审核。',
  pending: '审核通过后会在社区和公开主页展示。',
  rejected: '请根据驳回原因修改，再次提交后会重新进入审核。',
  published: '内容已在社区和公开主页公开展示。',
}

export function useAuditResultPage() {
  const { totalHeight } = useNavbar()
  const contentType = ref('')
  const contentId = ref('')
  const content = ref(null)
  const hasAccess = ref(false)
  const isLoading = ref(false)
  const errorMessage = ref('')
  let isRouteReady = false

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight.value}rpx)`,
  )
  const isPost = computed(() => contentType.value === 'post')
  const reviewStatus = computed(() => content.value?.reviewStatus || '')
  const reviewReason = computed(
    () => content.value?.reviewRejectionReason || '',
  )
  const reviewedAtLabel = computed(() =>
    formatDate(content.value?.reviewedAt),
  )
  const statusTitle = computed(
    () => STATUS_TITLES[reviewStatus.value] || '审核状态待确认',
  )
  const statusDescription = computed(
    () => STATUS_DESCRIPTIONS[reviewStatus.value] || '请稍后刷新查看最新状态。',
  )
  const contentTitle = computed(() =>
    isPost.value
      ? content.value?.content || '未填写帖子正文'
      : content.value?.vote?.question || '未填写投票问题',
  )
  const contentImages = computed(() =>
    isPost.value
      ? content.value?.images || []
      : content.value?.vote?.images || [],
  )
  const voteOptions = computed(() =>
    isPost.value ? [] : content.value?.vote?.options || [],
  )
  const canResubmit = computed(
    () => reviewStatus.value === 'rejected' && Boolean(content.value?.id),
  )
  const canOpenPublished = computed(
    () => reviewStatus.value === 'published',
  )

  async function loadReview({ silent = false } = {}) {
    if (!contentType.value || !contentId.value) {
      errorMessage.value = '缺少审核内容信息。'
      return
    }
    if (!silent) isLoading.value = true
    errorMessage.value = ''
    try {
      content.value = isPost.value
        ? await fetchPostReviewDetail(contentId.value)
        : await fetchVoteReviewDetail(contentId.value)
    } catch (error) {
      if (!silent || !content.value) {
        errorMessage.value =
          error?.message || '审核结果暂时没有加载出来。'
      }
    } finally {
      isLoading.value = false
    }
  }

  async function requestAccess() {
    if (!(await requireAuthentication())) return
    hasAccess.value = true
    await loadReview()
  }

  function editAndResubmit() {
    if (!canResubmit.value) return
    const path = isPost.value
      ? '/packages/compose/pages/post/index'
      : '/packages/compose/pages/vote/index'
    uni.$router.navigateTo({
      url: `${path}?resubmitId=${contentId.value}`,
    })
  }

  function openPublishedContent() {
    if (!canOpenPublished.value) return
    const path = isPost.value
      ? '/packages/community/pages/post-detail/index'
      : '/packages/community/pages/vote-detail/index'
    const queryName = isPost.value ? 'postId' : 'voteId'
    uni.$router.navigateTo({
      url: `${path}?${queryName}=${contentId.value}`,
    })
  }

  onLoad(options => {
    contentType.value = ['post', 'vote'].includes(options?.contentType)
      ? options.contentType
      : ''
    contentId.value = String(options?.contentId || '')
    isRouteReady = true
    requestAccess()
  })

  onShow(() => {
    if (isRouteReady && content.value) loadReview({ silent: true })
  })

  return {
    contentType,
    content,
    hasAccess,
    isLoading,
    errorMessage,
    contentHeight,
    isPost,
    reviewStatus,
    reviewReason,
    reviewedAtLabel,
    statusTitle,
    statusDescription,
    contentTitle,
    contentImages,
    voteOptions,
    canResubmit,
    canOpenPublished,
    loadReview,
    requestAccess,
    editAndResubmit,
    openPublishedContent,
  }
}
