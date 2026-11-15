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
    { label: '服务', value: 'service' },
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

  async function loadMessages() {
    if (!hasAccess.value) return
    isLoading.value = true
    errorMessage.value = ''
    try {
      messages.value = await fetchMessages()
      hasLoaded.value = true
    } catch {
      errorMessage.value = '消息暂时没有加载出来。'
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
    if (type === 'interaction') return 'thumbs-up'
    if (type === 'service') return 'vaccine'
    return 'bell'
  }

  function openMessage(message) {
    if (message.type === 'interaction') {
      uni.$router.navigateTo({
        url: '/packages/community/pages/post-detail/index?postId=post-1',
      })
      return
    }
    if (message.type === 'service') {
      uni.$router.navigateTo({
        url: '/packages/pet/pages/care/index?petId=pet-1',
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
    if (isLoggedIn.value && hasLoaded.value) loadMessages()
  })

  return {
    tabs,
    activeType,
    hasAccess,
    isLoading,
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
