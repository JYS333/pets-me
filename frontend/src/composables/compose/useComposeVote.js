// 发布分包和社区全屏创作层共用这套草稿、校验与提交状态。
import {
  computed,
  onMounted,
  ref,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  createVote,
  resubmitVote,
} from '@/service/vote'
import { uploadImage } from '@/service/media'
import { useUserStore } from '@/store'
import { publishPendingVoteFeedItem } from './publishedFeedItem'
import {
  createDraftOption,
  getFirstVoteValidationMessage,
} from './voteValidation'
import { useVotePetSelector } from './useVotePetSelector'
import { leaveComposePage } from './leaveComposePage'
import {
  loadVoteReviewDraft,
  prepareVoteSubmission,
} from './reviewResubmission'
import { useVoteDraftPersistence } from './useVoteDraftPersistence'
const DEFAULT_DURATION_HOURS = 24
export function useComposeVote(config = {}) {
  const {
    initializeOnMount = true,
    onClose = null,
    onSubmitted = null,
  } = config
  const userStore = useUserStore()
  const question = ref('')
  const options = ref([createDraftOption(1), createDraftOption(2)])
  const images = ref([])
  const durationHours = ref(DEFAULT_DURATION_HOURS)
  const isLeaveModalVisible = ref(false)
  const resubmitId = ref('')
  const isSubmitting = ref(false)
  const isUploading = ref(false)
  const uploadPosition = ref(0)
  const {
    selectedPet,
    isPetPickerVisible,
    petLoadError,
    petActions,
    loadPets,
    selectPet,
    showPetPicker,
  } = useVotePetSelector()
  let optionSequence = 2
  let pendingPetId = ''
  let hasConfirmedLeave = false
  let hasInitialized = false

  const durationOptions = [
    { value: 24, label: '24 小时' },
    { value: 48, label: '48 小时' },
    { value: 72, label: '72 小时' },
  ]

  const submitButtonText = computed(() => {
    if (isUploading.value) {
      return `正在上传 ${uploadPosition.value}/${images.value.length}`
    }
    if (isSubmitting.value) {
      return resubmitId.value ? '正在重新提交' : '正在发起'
    }
    return resubmitId.value ? '重新提交' : '发起投票'
  })
  const isResubmitting = computed(() => Boolean(resubmitId.value))

  const hasUnsavedChanges = computed(
    () =>
      Boolean(
        question.value.trim() ||
        options.value.some(option => option.text.trim()) ||
        images.value.length ||
        selectedPet.value ||
        durationHours.value !== DEFAULT_DURATION_HOURS,
      ),
  )

  const {
    restoreDraft,
    saveDraft,
    markSubmitted,
    startDraftPersistence,
  } = useVoteDraftPersistence({
    question,
    options,
    images,
    durationHours,
    selectedPet,
    isResubmitting,
    hasUnsavedChanges,
  })

  function addOption() {
    if (options.value.length >= 4) return
    optionSequence += 1
    options.value.push(createDraftOption(optionSequence))
  }

  function removeOption(index) {
    if (options.value.length <= 2) return
    options.value.splice(index, 1)
  }

  function openPetPicker() {
    if (isSubmitting.value) return
    showPetPicker()
  }

  function leavePage() {
    hasConfirmedLeave = true
    leaveComposePage(onClose)
  }

  function handleBack() {
    if (isSubmitting.value) {
      uni.$showToast('正在发起，请稍等一下')
      return
    }

    if (!hasUnsavedChanges.value) {
      saveDraft()
      leavePage()
      return
    }

    isLeaveModalVisible.value = true
  }

  function confirmLeave() {
    saveDraft()
    isLeaveModalVisible.value = false
    leavePage()
  }

  async function submit() {
    if (isSubmitting.value) return
    const validationMessage = getFirstVoteValidationMessage(
      question.value,
      options.value,
    )
    if (validationMessage) {
      uni.$showToast(validationMessage)
      return
    }
    if (!(await requireAuthentication())) return
    if (images.value.length > 3) {
      uni.$showToast('投票最多添加 3 张图片')
      return
    }

    isSubmitting.value = true

    try {
      const editorImages = images.value
      isUploading.value = Boolean(images.value.length)
      const votePayload = await prepareVoteSubmission({
        question: question.value,
        options: options.value,
        images: images.value,
        durationHours: durationHours.value,
        selectedPet: selectedPet.value,
      }, uploadImage, position => {
        uploadPosition.value = position
      })
      isUploading.value = false
      const savedVote = resubmitId.value
        ? await resubmitVote(resubmitId.value, votePayload)
        : await createVote(votePayload)

      markSubmitted()
      question.value = ''
      options.value = [createDraftOption(1), createDraftOption(2)]
      images.value = []

      if (resubmitId.value) {
        uni.$showToast('已重新提交，审核通过后可在社区中展示。')
        setTimeout(() => {
          if (onSubmitted) {
            onSubmitted({ resubmitted: true })
            return
          }
          uni.$router.navigateBack()
        }, 300)
        return
      }

      publishPendingVoteFeedItem({
        id: savedVote?.id,
        question: votePayload.question,
        options: votePayload.options,
        uploadedImages: votePayload.images,
        localImages: editorImages,
        durationHours: votePayload.durationHours,
        petCategoryL1Id: votePayload.petCategoryL1Id,
        author: userStore.profile,
      })
      uni.$showToast('发布成功，审核通过后可在社区中展示。')
      setTimeout(() => {
        if (onSubmitted) {
          onSubmitted()
          return
        }
        uni.$router.switchTab({ url: '/pages/community/index' })
      }, 300)
    } catch {
      uni.$showToast('发布没有成功，问题和选项已经保留')
    } finally {
      isUploading.value = false
      isSubmitting.value = false
    }
  }

  startDraftPersistence()

  async function initialize(routeOptions = {}) {
    if (hasInitialized) return
    hasInitialized = true
    try {
      const requestedResubmitId = String(routeOptions.resubmitId || '')
      if (requestedResubmitId) {
        const draft = await loadVoteReviewDraft(requestedResubmitId)
        resubmitId.value = requestedResubmitId
        question.value = draft.question
        options.value = draft.options
        optionSequence = options.value.length
        images.value = draft.images
        durationHours.value = draft.durationHours
        pendingPetId = draft.petId
      } else {
        const draft = restoreDraft()
        if (draft?.options) optionSequence = options.value.length
        pendingPetId = draft?.petId || ''
      }
      await loadPets(pendingPetId)
    } catch (error) {
      hasInitialized = false
      uni.$showToast(error?.message || '投票暂时没有加载出来')
      setTimeout(() => uni.$router.navigateBack(), 300)
    }
  }

  if (initializeOnMount) onMounted(initialize)

  return {
    question,
    options,
    images,
    durationHours,
    durationOptions,
    selectedPet,
    isPetPickerVisible,
    isLeaveModalVisible,
    isSubmitting,
    isResubmitting,
    submitButtonText,
    hasUnsavedChanges,
    petLoadError,
    petActions,
    addOption,
    removeOption,
    selectPet,
    openPetPicker,
    handleBack,
    confirmLeave,
    saveDraft,
    initialize,
    submit,
  }
}
