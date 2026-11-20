import {
  computed,
  ref,
  watch,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import {
  fetchMessages,
  markMessagesRead,
} from '@/service/message'

export function useMessagesPage() {
  const tabs = [
    { label: '全部', value: 'all' },
    { label: '互动', value: 'interaction' },
    { label: '系统', value: 'system' },
  ]
  const { isLoggedIn } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const activeType = ref('all')
  const messages = ref([])
  const hasAccess = ref(false)
  const isLoading = ref(false)
  const hasLoaded = ref(false)
  const isMarkingRead = ref(false)
  const errorMessage = ref('')
  const actionError = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const filteredMessages = computed(() =>
    activeType.value === 'all'
      ? messages.value
      : messages.value.filter(message => message.type === activeType.value),
  )
  const hasUnread = computed(
    () => filteredMessages.value.some(message => !message.isRead),
  )

  async function requestAccess() {
    if (!(await requireAuthentication())) return
    hasAccess.value = true
    await loadMessages()
  }

  async function loadMessages(options = {}) {
    if (!hasAccess.value) return
    const { silent = false } = options
    const shouldShowLoading = !silent || !hasLoaded.value
    if (shouldShowLoading) isLoading.value = true
    errorMessage.value = ''
    try {
      messages.value = (await fetchMessages()).filter(
        message => message.type !== 'service',
      )
      hasLoaded.value = true
    } catch {
      if (!hasLoaded.value) {
        errorMessage.value = '消息暂时没有加载出来。'
      }
    } finally {
      isLoading.value = false
    }
  }

  async function markAllRead() {
    if (!hasUnread.value || isMarkingRead.value) return
    isMarkingRead.value = true
    actionError.value = ''
    try {
      const type = activeType.value
      await markMessagesRead(type)
      messages.value = messages.value.map(message => {
        if (type === 'all' || message.type === type) {
          return { ...message, isRead: true }
        }
        return message
      })
      uni.$showToast('已全部标为已读')
    } catch {
      actionError.value = '操作没有成功，未读状态仍然保留。'
    } finally {
      isMarkingRead.value = false
    }
  }

  function messageIcon(type) {
    if (type === 'interaction') return 'heart'
    return 'notification'
  }

  function openMessage(message) {
    if (
      ['post_review', 'vote_review'].includes(message.targetType) &&
      message.targetId
    ) {
      const contentType = message.targetType === 'post_review' ? 'post' : 'vote'
      uni.$router.navigateTo({
        url: `/packages/profile/pages/audit-result/index?contentType=${contentType}&contentId=${message.targetId}`,
      })
      return
    }
    if (message.targetType === 'post' && message.targetId) {
      uni.$router.navigateTo({
        url: `/packages/community/pages/post-detail/index?postId=${message.targetId}`,
      })
      return
    }
    if (message.targetType === 'vote' && message.targetId) {
      uni.$router.navigateTo({
        url: `/packages/community/pages/vote-detail/index?voteId=${message.targetId}`,
      })
      return
    }
    if (message.targetType === 'pet' && message.targetId) {
      uni.$router.navigateTo({
        url: `/packages/pet/pages/detail/index?petId=${message.targetId}`,
      })
      return
    }
    if (message.targetType === 'user' && message.targetId) {
      uni.$router.navigateTo({
        url: `/packages/profile/pages/user/index?userId=${message.targetId}`,
      })
      return
    }
    uni.$showToast(message.body)
  }

  watch(
    isLoggedIn,
    async loggedIn => {
      hasAccess.value = loggedIn
      if (loggedIn && !hasLoaded.value) await loadMessages()
      if (!loggedIn) {
        messages.value = []
        hasLoaded.value = false
      }
    },
    { immediate: true },
  )

  onShow(() => {
    if (isLoggedIn.value && hasLoaded.value) {
      loadMessages({ silent: true })
    }
  })

  return {
    tabs,
    activeType,
    hasAccess,
    isLoading,
    hasLoaded,
    isMarkingRead,
    errorMessage,
    actionError,
    filteredMessages,
    hasUnread,
    contentHeight,
    requestAccess,
    loadMessages,
    markAllRead,
    messageIcon,
    openMessage,
  }
}
