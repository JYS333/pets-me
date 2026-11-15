import { computed, onBeforeUnmount, watch } from 'vue'
import {
  COMPOSE_PANEL_STATE,
  COMPOSE_PANEL_SUBMIT,
  emitComposePanelEvent,
  offComposePanelEvent,
  onComposePanelEvent,
} from '@/utils/composePanelEventBus'

/**
 * 同步创作层状态，并接收 TabBar 原位动作条触发的提交。
 */
export function useComposeTabBarBridge({
  composeMode,
  currentPageRoute,
  mounted,
  isActive,
  isPostSubmitting,
  isVoteSubmitting,
  isAnySubmitting,
  postButtonText,
  voteButtonText,
  submitPost,
  submitVote,
}) {
  const composeActionText = computed(() => {
    if (composeMode.value === 'vote') {
      return voteButtonText.value
    }
    return postButtonText.value
  })

  function emitPanelState(open) {
    emitComposePanelEvent(COMPOSE_PANEL_STATE, {
      route: currentPageRoute.value,
      open,
      mode: composeMode.value,
      actionText: composeActionText.value,
      isSubmitting: isAnySubmitting.value,
    })
  }

  function handleSubmitRequest(payload) {
    if (payload?.route && payload.route !== currentPageRoute.value) return
    if (composeMode.value === 'vote') {
      submitVote()
      return
    }
    submitPost()
  }

  watch([isAnySubmitting, voteButtonText], ([submitting]) => {
    if (mounted.value && isActive.value) {
      emitPanelState(true)
      return
    }
    if (!submitting) emitPanelState(false)
  })

  onComposePanelEvent(COMPOSE_PANEL_SUBMIT, handleSubmitRequest)

  onBeforeUnmount(() => {
    offComposePanelEvent(COMPOSE_PANEL_SUBMIT, handleSubmitRequest)
    emitPanelState(false)
  })

  return {
    composeActionText,
    emitPanelState,
  }
}
