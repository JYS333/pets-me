// 创作层状态与发帖、投票表单统一由公共 TabBar Panel 管理。
import {
  computed,
  nextTick,
  onBeforeUnmount,
  ref,
  watch,
} from 'vue'
import { useComposePost } from '@/composables/compose/useComposePost'
import { useComposeVote } from '@/composables/compose/useComposeVote'
import { getSafeAreaBottomRpx, getWindowInfo, pxToRpx } from '@/utils/viewport'
import {
  COMPOSE_PANEL_FORCE_CLOSE,
  offComposePanelEvent,
  onComposePanelEvent,
} from '@/utils/composePanelEventBus'
import {
  COMPOSE_MODE_OPTIONS,
  getComposeHeading,
  normalizeComposeMode,
} from './composeModeConfig'
import { useComposeTabBarBridge } from './useComposeTabBarBridge'

/**
 * 管理全屏创作层的展开状态、发帖/投票表单和 TabBar 通信。
 */
export function useComposePanel({
  isVisible,
  setVisible,
  getInitialMode,
}) {
  const mounted = ref(false)
  const isActive = ref(false)
  const isContentVisible = ref(false)
  const isLeaveModalVisible = ref(false)
  const composeMode = ref('post')
  const currentPageRoute = ref('')
  let contentTimer = null
  let leaveTimer = null
  let initialTimer = null
  const postComposer = useComposePost({
    initializeOnMount: false,
    onSubmitted: closeAfterSubmit,
  })
  const voteComposer = useComposeVote({
    initializeOnMount: false,
    onSubmitted: closeAfterSubmit,
  })
  const {
    content: postContent,
    images: postImages,
    pets: postPets,
    selectedPets: postSelectedPets,
    selectedPetIds: postSelectedPetIds,
    isPetPickerVisible: isPostPetPickerVisible,
    isSubmitting: isPostSubmitting,
    publishButtonText: postButtonText,
    petLoadError: postPetLoadError,
    hasUnsavedChanges: hasPostUnsavedChanges,
    saveDraft: savePostDraft,
    initialize: initializePostComposer,
    openPetPicker: openPostPetPicker,
    confirmPetSelection: confirmPostPetSelection,
    submit: submitPost,
  } = postComposer
  const {
    question: voteQuestion,
    options: voteOptions,
    images: voteImages,
    durationHours: voteDurationHours,
    durationOptions: voteDurationOptions,
    selectedPet: voteSelectedPet,
    isPetPickerVisible: isVotePetPickerVisible,
    isSubmitting: isVoteSubmitting,
    submitButtonText: voteSubmitButtonText,
    petLoadError: votePetLoadError,
    petActions: votePetActions,
    hasUnsavedChanges: hasVoteUnsavedChanges,
    addOption: addVoteOption,
    removeOption: removeVoteOption,
    openPetPicker: openVotePetPicker,
    selectPet: selectVotePet,
    saveDraft: saveVoteDraft,
    initialize: initializeVoteComposer,
    submit: submitVote,
  } = voteComposer
  const isAnySubmitting = computed(() => isPostSubmitting.value || isVoteSubmitting.value)
  const modeTabItems = computed(() =>
    COMPOSE_MODE_OPTIONS.map(item => ({
      ...item,
      disabled: isAnySubmitting.value,
    })),
  )
  const composeHeading = computed(() =>
    getComposeHeading(composeMode.value),
  )
  const {
    composeActionText,
    emitPanelState,
  } = useComposeTabBarBridge({
    composeMode,
    currentPageRoute,
    mounted,
    isActive,
    isPostSubmitting,
    isVoteSubmitting,
    isAnySubmitting,
    postButtonText,
    voteButtonText: voteSubmitButtonText,
    submitPost,
    submitVote,
  })

  const orbStyle = computed(() => {
    const windowInfo = getWindowInfo()
    const windowWidth = 750
    const windowHeight = pxToRpx(Number(windowInfo.windowHeight) || 667)
    const safeAreaBottom = getSafeAreaBottomRpx()
    const radius = Math.ceil(
      Math.sqrt(windowWidth ** 2 + windowHeight ** 2) + 160,
    )
    // 与 TabBar 发布动作位的中心保持一致，收起时视觉上回到按钮。
    const originX = windowWidth - 143
    const originY = windowHeight - safeAreaBottom - 60

    return {
      width: `${radius * 2}rpx`,
      height: `${radius * 2}rpx`,
      left: `${originX - radius}rpx`,
      top: `${originY - radius}rpx`,
    }
  })

  function clearTimers() {
    clearTimeout(contentTimer)
    clearTimeout(leaveTimer)
    clearTimeout(initialTimer)
  }

  function startOpen() {
    clearTimers()
    const pages = getCurrentPages()
    currentPageRoute.value = pages[pages.length - 1]?.route || ''
    composeMode.value = normalizeComposeMode(getInitialMode?.())
    mounted.value = true
    isActive.value = false
    isContentVisible.value = false
    if (composeMode.value === 'vote') {
      initializeVoteComposer()
    } else {
      initializePostComposer()
    }
    emitPanelState(true)

    nextTick(() => {
      initialTimer = setTimeout(() => {
        isActive.value = true
      }, 20)
      contentTimer = setTimeout(() => {
        isContentVisible.value = true
      }, 180)
    })
  }

  function finishClose() {
    clearTimers()
    mounted.value = false
    isActive.value = false
    isContentVisible.value = false
    isLeaveModalVisible.value = false
    emitPanelState(false)
  }

  function startClose() {
    if (!mounted.value || !isActive.value) {
      finishClose()
      return
    }
    clearTimers()
    isLeaveModalVisible.value = false
    isContentVisible.value = false
    isActive.value = false
    emitPanelState(false)
    leaveTimer = setTimeout(finishClose, 320)
  }

  function closeWithoutPrompt() {
    savePostDraft()
    saveVoteDraft()
    setVisible(false)
  }

  function requestClose() {
    if (!mounted.value || !isActive.value) return
    if (isAnySubmitting.value) {
      uni.$showToast('正在发布，请稍等一下')
      return
    }

    const hasCurrentUnsavedChanges =
      composeMode.value === 'vote'
        ? hasVoteUnsavedChanges.value
        : hasPostUnsavedChanges.value

    if (hasCurrentUnsavedChanges) {
      isLeaveModalVisible.value = true
      return
    }

    closeWithoutPrompt()
  }

  function confirmClose() {
    closeWithoutPrompt()
  }

  function closeAfterSubmit() {
    isLeaveModalVisible.value = false
    setVisible(false)
  }

  function selectMode(mode) {
    if (isAnySubmitting.value || composeMode.value === mode) return
    if (mode === 'vote') {
      initializeVoteComposer()
    } else {
      initializePostComposer()
    }
    composeMode.value = mode
    emitPanelState(true)
  }

  function handleForceClose(payload) {
    if (payload?.route && payload.route !== currentPageRoute.value) return
    savePostDraft()
    saveVoteDraft()
    setVisible(false)
    finishClose()
  }

  watch(isVisible, visible => {
    if (visible) {
      startOpen()
      return
    }

    if (mounted.value) startClose()
  })

  onComposePanelEvent(COMPOSE_PANEL_FORCE_CLOSE, handleForceClose)

  onBeforeUnmount(() => {
    clearTimers()
    offComposePanelEvent(COMPOSE_PANEL_FORCE_CLOSE, handleForceClose)
    emitPanelState(false)
  })

  return {
    mounted,
    isActive,
    isContentVisible,
    isLeaveModalVisible,
    composeMode,
    modeTabItems,
    composeHeading,
    composeActionText,
    orbStyle,
    postContent,
    postImages,
    postPets,
    postSelectedPets,
    postSelectedPetIds,
    isPostPetPickerVisible,
    isPostSubmitting,
    postButtonText,
    postPetLoadError,
    openPostPetPicker,
    confirmPostPetSelection,
    submitPost,
    voteQuestion,
    voteOptions,
    voteImages,
    voteDurationHours,
    voteDurationOptions,
    voteSelectedPet,
    isVotePetPickerVisible,
    isVoteSubmitting,
    votePetLoadError,
    votePetActions,
    addVoteOption,
    removeVoteOption,
    openVotePetPicker,
    selectVotePet,
    submitVote,
    isAnySubmitting,
    requestClose,
    confirmClose,
    selectMode,
  }
}
