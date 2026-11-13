import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue'
import { onBackPress } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import {
  APP_EVENTS,
  DEFAULT_HOME_PAGE,
} from '@/constants'
import { createVote } from '@/service/vote'
import {
  clearVoteDraft,
  loadVoteDraft,
  saveVoteDraft,
} from './voteDraft'
import {
  createDraftOption,
  validateVoteForm,
  validateVoteOption,
  validateVoteQuestion,
} from './voteValidation'
import { useVotePetSelector } from './useVotePetSelector'

const DEFAULT_DURATION_HOURS = 24

export function useComposeVote() {
  const question = ref('')
  const options = ref([
    createDraftOption(1),
    createDraftOption(2),
  ])
  const durationHours = ref(DEFAULT_DURATION_HOURS)
  const isLeaveModalVisible = ref(false)
  const isSubmitting = ref(false)
  const questionError = ref('')
  const optionErrors = ref({})
  const submitError = ref('')
  const {
    selectedPet,
    isPetPickerVisible,
    petLoadError,
    petActions,
    loadPets,
    selectPet,
    showPetPicker,
  } = useVotePetSelector()
  const { totalHeight } = useNavbar()
  let draftTimer = null
  let optionSequence = 2
  let pendingPetId = ''
  let hasConfirmedLeave = false
  let hasCompletedSubmission = false

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}px)`,
  )

  const durationOptions = [
    { value: 24, label: '24 小时' },
    { value: 48, label: '48 小时' },
    { value: 72, label: '72 小时' },
  ]

  const hasUnsavedChanges = computed(
    () =>
      Boolean(
        question.value.trim() ||
        options.value.some(option => option.text.trim()) ||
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
    if (submitError.value) submitError.value = ''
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
    const [removedOption] = options.value.splice(index, 1)
    if (removedOption && optionErrors.value[removedOption.id]) {
      const nextErrors = { ...optionErrors.value }
      delete nextErrors[removedOption.id]
      optionErrors.value = nextErrors
    }
  }

  function validateQuestionField() {
    questionError.value = validateVoteQuestion(question.value)
  }

  function setOptionError(optionId, message) {
    const nextErrors = { ...optionErrors.value }
    if (message) {
      nextErrors[optionId] = message
    } else {
      delete nextErrors[optionId]
    }
    optionErrors.value = nextErrors
  }

  function validateOptionField(option) {
    setOptionError(
      option.id,
      validateVoteOption(option, options.value),
    )
  }

  function validateForm() {
    const result = validateVoteForm(question.value, options.value)
    questionError.value = result.questionError
    optionErrors.value = result.optionErrors
    if (!result.isValid) {
      submitError.value = '请先补全问题，并填写两个不重复的选项。'
    }
    return result.isValid
  }

  function openPetPicker() {
    if (isSubmitting.value) return
    showPetPicker()
  }

  function leavePage() {
    hasConfirmedLeave = true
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
    if (isSubmitting.value || !validateForm()) return
    if (!(await requireAuthentication())) return

    isSubmitting.value = true
    submitError.value = ''

    try {
      await createVote({
        question: question.value.trim(),
        options: options.value.map(option => option.text.trim()),
        durationHours: durationHours.value,
        petId: selectedPet.value?.id || '',
        petSpecies: selectedPet.value?.species || 'other',
      })
      hasCompletedSubmission = true
      clearVoteDraft()
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      uni.$showToast('投票已发起，等大家来分享经验')
      setTimeout(() => {
        uni.$router.switchTab({ url: '/pages/community/index' })
      }, 300)
    } catch {
      submitError.value = '发布没有成功，问题和选项已经保留。请再试一次。'
    } finally {
      isSubmitting.value = false
    }
  }

  watch(
    [question, options, durationHours, () => selectedPet.value?.id],
    () => {
      if (questionError.value && question.value.trim()) {
        questionError.value = ''
      }
      if (Object.keys(optionErrors.value).length) {
        options.value.forEach(validateOptionField)
      }
      scheduleDraftSave()
    },
    { deep: true },
  )

  onBackPress(() => {
    if (hasConfirmedLeave) return false
    if (isSubmitting.value) {
      uni.$showToast('正在发起，请稍等一下')
      return true
    }
    if (!hasUnsavedChanges.value) return false

    isLeaveModalVisible.value = true
    return true
  })

  onMounted(async () => {
    restoreDraft()
    await loadPets(pendingPetId)
  })

  onBeforeUnmount(saveDraft)

  return {
    question,
    options,
    durationHours,
    durationOptions,
    selectedPet,
    isPetPickerVisible,
    isLeaveModalVisible,
    isSubmitting,
    questionError,
    optionErrors,
    submitError,
    petLoadError,
    petActions,
    contentHeight,
    addOption,
    removeOption,
    validateQuestionField,
    validateOptionField,
    selectPet,
    openPetPicker,
    handleBack,
    confirmLeave,
    submit,
  }
}
