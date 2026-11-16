import { computed, ref } from 'vue'
import { APP_EVENTS } from '@/constants'
import { deletePost } from '@/service/community'
import { deleteVote } from '@/service/vote'

/**
 * 管理本人帖子或投票的确认删除流程。
 * @param {Object} options
 * @param {() => boolean} [options.canDelete] 当前页面是否允许删除。
 * @param {(item: Object) => void|Promise<void>} [options.removePost] 删除帖子成功后的本地同步。
 * @param {(item: Object) => void|Promise<void>} [options.removeVote] 删除投票成功后的本地同步。
 */
export function useContentDeletion({
  canDelete = () => true,
  removePost,
  removeVote,
} = {}) {
  const deleteTarget = ref(null)
  const isDeleteModalVisible = ref(false)
  const isDeleting = ref(false)
  const deleteError = ref('')
  let lastLongPressAt = 0

  const deleteModalTitle = computed(() =>
    deleteTarget.value?.type === 'vote' ? '删除这条投票？' : '删除这条帖子？',
  )
  const deleteModalContent = computed(
    () => deleteError.value || '删除后无法恢复。',
  )

  function handlePostLongPress(post) {
    openDeleteConfirm('post', post)
  }

  function handleVoteLongPress(vote) {
    openDeleteConfirm('vote', vote)
  }

  function openDeleteConfirm(type, item) {
    if (!canDelete()) return
    lastLongPressAt = Date.now()
    deleteError.value = ''
    deleteTarget.value = { type, id: item.id, item }
    isDeleteModalVisible.value = true
  }

  function shouldIgnoreTap() {
    return Date.now() - lastLongPressAt < 600
  }

  function resetDeleteState() {
    if (isDeleting.value) return
    deleteError.value = ''
    deleteTarget.value = null
  }

  async function confirmDelete() {
    const target = deleteTarget.value
    if (!target || isDeleting.value || !canDelete()) return

    isDeleting.value = true
    deleteError.value = ''
    try {
      if (target.type === 'vote') {
        await deleteVote(target.id)
        await removeVote?.(target.item)
        uni.$showToast('投票已删除')
      } else {
        await deletePost(target.id)
        await removePost?.(target.item)
        uni.$showToast('帖子已删除')
      }
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      isDeleteModalVisible.value = false
      deleteTarget.value = null
    } catch (error) {
      deleteError.value = error?.message || '删除没有成功，请稍后再试。'
    } finally {
      isDeleting.value = false
    }
  }

  return {
    isDeleteModalVisible,
    isDeleting,
    deleteModalTitle,
    deleteModalContent,
    handlePostLongPress,
    handleVoteLongPress,
    shouldIgnoreTap,
    confirmDelete,
    resetDeleteState,
  }
}
