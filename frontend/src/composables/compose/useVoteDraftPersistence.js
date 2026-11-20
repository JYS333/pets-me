import { onBeforeUnmount, watch } from 'vue'
import {
  clearVoteDraft,
  loadVoteDraft,
  normalizeVoteDraft,
  saveVoteDraft,
} from './voteDraft'

/**
 * 统一管理投票草稿恢复、自动保存和提交后的清理。
 * @param {Object} state 投票编辑器状态
 * @returns {Object} 草稿操作
 */
export function useVoteDraftPersistence(state) {
  let draftTimer = null
  let hasCompletedSubmission = false

  function restoreDraft() {
    const draft = normalizeVoteDraft(loadVoteDraft())
    if (!draft) return null

    state.question.value = draft.question
    state.durationHours.value = draft.durationHours
    if (draft.options) state.options.value = draft.options
    return draft
  }

  function saveDraft() {
    if (draftTimer) {
      clearTimeout(draftTimer)
      draftTimer = null
    }
    if (state.isResubmitting.value) return

    if (hasCompletedSubmission || !state.hasUnsavedChanges.value) {
      clearVoteDraft()
      return
    }

    saveVoteDraft({
      question: state.question.value,
      options: state.options.value.map(option => option.text),
      durationHours: state.durationHours.value,
      petId: state.selectedPet.value?.id || '',
    })
  }

  function scheduleDraftSave() {
    if (draftTimer) clearTimeout(draftTimer)
    draftTimer = setTimeout(saveDraft, 400)
  }

  function markSubmitted() {
    hasCompletedSubmission = true
    clearVoteDraft()
  }

  function startDraftPersistence() {
    watch(
      [
        state.question,
        state.options,
        state.durationHours,
        () => state.selectedPet.value?.id,
      ],
      scheduleDraftSave,
      { deep: true },
    )
    onBeforeUnmount(saveDraft)
  }

  return {
    restoreDraft,
    saveDraft,
    markSubmitted,
    startDraftPersistence,
  }
}
