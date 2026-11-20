// 发布分包和社区全屏创作层共用这套草稿、校验与提交状态。
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { DEFAULT_HOME_PAGE } from '@/constants'
import { createVote } from '@/service/vote'
import { uploadImage } from '@/service/media'
import { useUserStore } from '@/store'
import {
  clearVoteDraft,
  loadVoteDraft,
  saveVoteDraft,
} from './voteDraft'
import { publishPendingVoteFeedItem } from './publishedFeedItem'
import {
  createDraftOption,
  getFirstVoteValidationMessage,
} from './voteValidation'
import { useVotePetSelector } from './useVotePetSelector'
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
  let draftTimer = null
  let optionSequence = 2
  let pendingPetId = ''
  let hasConfirmedLeave = false
  let hasCompletedSubmission = false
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
    return isSubmitting.value ? '正在发起' : '发起投票'
  })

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

  function restoreDraft() {
    const draft = loadVoteDraft()
    if (!draft) return

    question.value = draft.question || ''
    durationHours.value =
      Number(draft.durationHours) || DEFAULT_DURATION_HOURS
    pendingPetId = draft.petId || ''

    if (Array.isArray(draft.options) && draft.options.length >= 2) {
      options.value = draft.options.slice(0, 4).map((text, index) => ({
        id: `option-draft-${index + 1}`,
        text: String(text || ''),
      }))
      optionSequence = options.value.length
    }
  }

  function saveDraft() {
    if (draftTimer) {
      clearTimeout(draftTimer)
      draftTimer = null
    }

    if (hasCompletedSubmission || !hasUnsavedChanges.value) {
      clearVoteDraft()
      return
    }

    saveVoteDraft({
      question: question.value,
      options: options.value.map(option => option.text),
      durationHours: durationHours.value,
      petId: selectedPet.value?.id || '',
    })
  }

  function scheduleDraftSave() {
    if (draftTimer) clearTimeout(draftTimer)
    draftTimer = setTimeout(saveDraft, 400)
  }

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
    if (onClose) {
      onClose()
      return
    }

    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }

    uni.$router.reLaunch({ url: DEFAULT_HOME_PAGE })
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
      const uploadedImages = []
      if (images.value.length) {
        isUploading.value = true
        for (let index = 0; index < images.value.length; index += 1) {
          uploadPosition.value = index + 1
          uploadedImages.push(await uploadImage(images.value[index]))
        }
      }

      isUploading.value = false
      const createdVote = await createVote({
        question: question.value.trim(),
        options: options.value.map(option => option.text.trim()),
        images: uploadedImages,
        durationHours: durationHours.value,
        petId: selectedPet.value?.id || '',
        petCategoryL1Id:
          selectedPet.value?.category?.firstLevel?.id || '',
      })

      publishPendingVoteFeedItem({
        id: createdVote?.id,
        question: question.value.trim(),
        options: options.value.map(option => option.text.trim()),
        uploadedImages,
        localImages: images.value,
        durationHours: durationHours.value,
        petCategoryL1Id:
          selectedPet.value?.category?.firstLevel?.id || '',
        author: userStore.profile,
      })
      hasCompletedSubmission = true
      images.value = []
      clearVoteDraft()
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

  watch(
    [question, options, durationHours, () => selectedPet.value?.id],
    () => {
      scheduleDraftSave()
    },
    { deep: true },
  )

  async function initialize() {
    if (hasInitialized) return
    hasInitialized = true
    restoreDraft()
    await loadPets(pendingPetId)
  }

  if (initializeOnMount) onMounted(initialize)

  onBeforeUnmount(saveDraft)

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
