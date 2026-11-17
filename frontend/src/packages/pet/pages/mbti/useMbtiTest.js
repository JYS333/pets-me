import {
  computed,
  ref,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchPetDetail } from '@/service/pet'
import { isMbtiSupportedCategory } from '@/service/petCategory'
import {
  fetchMbtiQuestions,
  saveMbtiResult,
} from '@/service/petMbti'
import {
  calculateMbtiResult,
  createMbtiTrial,
  getRequiredMbtiTieBreakers,
} from '@/utils/mbtiScoring'

export function useMbtiTest() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const stage = ref('loading')
  const errorMessage = ref('')
  const submitError = ref('')
  const trial = ref(null)
  const questions = ref([])
  const currentIndex = ref(0)
  const answersByQuestionId = ref({})
  const calculatedResult = ref(null)
  const isAdvancing = ref(false)
  const isLeaveModalVisible = ref(false)

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const currentQuestion = computed(
    () => questions.value[currentIndex.value] || null,
  )
  const currentAnswer = computed(() => {
    const questionId = currentQuestion.value?.id
    return questionId
      ? answersByQuestionId.value[questionId] || null
      : null
  })
  const answerList = computed(() => (
    Object.values(answersByQuestionId.value)
  ))
  const progress = computed(() => {
    if (stage.value !== 'question' || !questions.value.length) return 0
    return Math.round(
      (currentIndex.value / questions.value.length) * 100,
    )
  })
  const isTieBreaker = computed(
    () => Boolean(currentQuestion.value?.isTiebreaker),
  )
  const questionNumber = computed(() => currentIndex.value + 1)
  const questionTotal = computed(() => questions.value.length)
  const isSaving = computed(() => stage.value === 'saving')
  const canLeaveDirectly = computed(() =>
    ['loading', 'intro', 'error'].includes(stage.value),
  )

  async function loadPage() {
    stage.value = 'loading'
    errorMessage.value = ''
    try {
      const result = await fetchPetDetail(petId.value)
      if (result.ownerId !== profile.value?.id) {
        throw new Error('只能为自己的宠物测试')
      }
      if (!isMbtiSupportedCategory(result.category)) {
        throw new Error('当前宠物分类暂不支持 MBTI 测试')
      }
      pet.value = result
      stage.value = 'intro'
    } catch (error) {
      errorMessage.value = error?.message || '宠物信息暂时没有加载出来。'
      stage.value = 'error'
    }
  }

  async function startTest() {
    if (stage.value === 'saving') return
    if (!(await requireAuthentication())) return
    stage.value = 'loading'
    errorMessage.value = ''
    try {
      const questionBank = await fetchMbtiQuestions(
        pet.value.category.firstLevel.code ||
          pet.value.category.firstLevel.id,
      )
      trial.value = createMbtiTrial(questionBank)
      questions.value = [...trial.value.baseQuestions]
      answersByQuestionId.value = {}
      currentIndex.value = 0
      calculatedResult.value = null
      stage.value = 'question'
    } catch (error) {
      errorMessage.value = error?.message || '题库暂时没有加载出来。'
      stage.value = 'error'
    }
  }

  function answerQuestion(option) {
    if (
      isAdvancing.value ||
      stage.value !== 'question' ||
      !currentQuestion.value
    ) {
      return
    }

    const question = currentQuestion.value
    const answer = {
      questionId: question.id,
      dimension: question.dimension,
      question: question.question,
      pole: option.pole,
      text: option.text,
      optionId: option.optionId,
      isTiebreaker: question.isTiebreaker,
    }
    answersByQuestionId.value = {
      ...answersByQuestionId.value,
      [question.id]: answer,
    }
    syncQuestionSequence()
    isAdvancing.value = true
    setTimeout(() => {
      advanceAfterAnswer()
      isAdvancing.value = false
    }, 120)
  }

  function syncQuestionSequence() {
    const tieBreakers = getRequiredMbtiTieBreakers(
      trial.value,
      answerList.value,
    )
    questions.value = [...trial.value.baseQuestions, ...tieBreakers]
  }

  function goNext() {
    if (!currentAnswer.value || isAdvancing.value) return
    advanceAfterAnswer()
  }

  function advanceAfterAnswer() {
    if (currentIndex.value < questions.value.length - 1) {
      currentIndex.value += 1
      return
    }
    finishTest()
  }

  function goPrevious() {
    if (isAdvancing.value || currentIndex.value <= 0) return
    currentIndex.value -= 1
  }

  async function finishTest() {
    calculatedResult.value = calculateMbtiResult(
      trial.value,
      answerList.value,
    )
    if (!calculatedResult.value) {
      submitError.value = '答题结果不完整，请重新测试。'
      stage.value = 'question'
      return
    }
    await uploadResult()
  }

  async function uploadResult() {
    stage.value = 'saving'
    submitError.value = ''
    try {
      await saveMbtiResult({
        petId: petId.value,
        result: calculatedResult.value,
      })
      setTimeout(() => {
        uni.$router.redirectTo({
          url: `/packages/pet/pages/mbti-result/index?petId=${petId.value}`,
        })
      }, 250)
    } catch (error) {
      submitError.value =
        error?.message || '结果上传失败，请再试一次。'
      stage.value = 'save-error'
    }
  }

  function retrySave() {
    if (stage.value !== 'save-error') return
    uploadResult()
  }

  function handleBack() {
    if (isSaving.value) {
      uni.$showToast('正在上传结果，请稍等一下')
      return
    }
    if (canLeaveDirectly.value) {
      uni.$router.navigateBack()
      return
    }
    isLeaveModalVisible.value = true
  }

  function confirmLeave() {
    isLeaveModalVisible.value = false
    uni.$router.navigateBack()
  }

  onLoad(options => {
    petId.value = options.petId || ''
    if (!petId.value) {
      errorMessage.value = '缺少宠物信息。'
      stage.value = 'error'
      return
    }
    loadPage()
  })

  return {
    pet,
    stage,
    errorMessage,
    submitError,
    currentQuestion,
    currentAnswer,
    progress,
    isTieBreaker,
    questionNumber,
    questionTotal,
    contentHeight,
    isSaving,
    isAdvancing,
    isLeaveModalVisible,
    loadPage,
    startTest,
    answerQuestion,
    goNext,
    goPrevious,
    retrySave,
    handleBack,
    confirmLeave,
  }
}
