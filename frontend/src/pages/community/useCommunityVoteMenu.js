import { ref } from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { usePageShare } from '@/composables/usePageShare'
import { APP_EVENTS } from '@/constants'
import { dismissVote } from '@/service/community'
import { cancelVote, submitVote } from '@/service/vote'
import { createSharePath } from '@/utils/share'

/**
 * 管理投票卡更多菜单、分享参数和推荐流移除动作。
 */
export function useCommunityVoteMenu() {
  const isVoteMenuVisible = ref(false)
  const selectedVoteItem = ref(null)
  const votingItemId = ref('')
  const voteMenuActions = [
    {
      label: '分享',
      value: 'share',
      icon: 'share',
      tone: 'primary',
      openType: 'share',
    },
    {
      label: '不感兴趣',
      value: 'dismiss',
      icon: 'thumbs-down',
      tone: 'muted',
    },
  ]

  usePageShare(() => {
    const voteItem = selectedVoteItem.value
    return {
      title: voteItem?.vote?.question || '来看看 Pets Me 的宠物日常',
      path: voteItem
        ? createSharePath(
            '/packages/community/pages/vote-detail/index',
            { voteId: voteItem.id },
          )
        : '/pages/community/index',
      imageUrl: '',
    }
  })

  function openVoteMenu(item) {
    if (item.isLocalPublished) {
      uni.$showToast('审核通过后可操作')
      return
    }

    selectedVoteItem.value = item
    isVoteMenuVisible.value = true
  }

  async function handleVoteMenuAction(action) {
    if (action.value !== 'dismiss' || !selectedVoteItem.value) return

    try {
      await dismissVote(selectedVoteItem.value.id)
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      uni.$showToast('将减少此类推荐')
    } catch (error) {
      uni.$showToast(error?.message || '操作失败')
    }
  }

  async function handleInlineVote({ item, optionId, cancel = false }) {
    if (item.isLocalPublished) {
      uni.$showToast('审核通过后可参与投票')
      return
    }
    if (votingItemId.value) return
    if (!(await requireAuthentication())) return

    const previousVote = JSON.parse(JSON.stringify(item.vote))
    votingItemId.value = item.id
    updateVoteOptimistically(item.vote, optionId, cancel)
    try {
      const updatedPost = cancel
        ? await cancelVote({
            voteId: item.id,
            optionId,
          })
        : await submitVote({
            voteId: item.id,
            optionId,
            reason: '',
          })
      if (updatedPost?.vote) Object.assign(item.vote, updatedPost.vote)
      if (!cancel) uni.$showToast('投票已提交')
    } catch (error) {
      Object.assign(item.vote, previousVote)
      uni.$showToast(
        error?.message ||
          (cancel ? '取消没有成功，请再试一次' : '提交没有成功，请再试一次'),
      )
    } finally {
      votingItemId.value = ''
    }
  }

  function updateVoteOptimistically(vote, optionId, cancel) {
    const option = vote.options?.find(item => item.id === optionId)
    if (!option) return

    const countDelta = cancel ? -1 : 1
    option.voteCount = Math.max(
      0,
      (Number(option.voteCount) || 0) + countDelta,
    )
    vote.totalVotes = Math.max(
      0,
      (Number(vote.totalVotes) || 0) + countDelta,
    )
    vote.hasVoted = !cancel
    vote.selectedOptionId = cancel ? '' : optionId
  }

  return {
    isVoteMenuVisible,
    votingItemId,
    voteMenuActions,
    openVoteMenu,
    handleVoteMenuAction,
    handleInlineVote,
  }
}
