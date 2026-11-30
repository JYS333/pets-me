// 发布分包和社区全屏创作层共用这套草稿、上传与提交状态。
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  createPost,
  fetchPostReviewDetail,
  resubmitPost,
} from '@/service/community'
import { uploadImage } from '@/service/media'
import { fetchPets } from '@/service/pet'
import { useUserStore } from '@/store'
import storage from '@/utils/storage'
import { leaveComposePage } from './leaveComposePage'
import { getFirstPostValidationMessage } from './postValidation'
import { publishPendingPostFeedItem } from './publishedFeedItem'
import {
  buildPostSubmissionPayload,
  canResubmitReview,
  mapReviewImagesToEditorImages,
  uploadOrReuseImages,
} from './reviewResubmission'

const DRAFT_STORAGE_KEY = 'compose-post-draft'
const DRAFT_TTL = 7 * 24 * 60 * 60 * 1000

export function useComposePost(config = {}) {
  const {
    initializeOnMount = true,
    onClose = null,
    onSubmitted = null,
  } = config
  const userStore = useUserStore()
  const content = ref('')
  const images = ref([])
  const pets = ref([])
  const selectedPets = ref([])
  const isPetPickerVisible = ref(false)
  const isLeaveModalVisible = ref(false)
  const resubmitId = ref('')
  const submissionStage = ref('idle')
  const uploadPosition = ref(0)
  const petLoadError = ref('')
  let draftTimer = null
  let pendingPetIds = []
  let hasConfirmedLeave = false
  let hasInitialized = false

  const isSubmitting = computed(
    () => submissionStage.value !== 'idle',
  )
  const isResubmitting = computed(() => Boolean(resubmitId.value))

  const hasUnsavedChanges = computed(
    () =>
      Boolean(
        content.value.trim() ||
        images.value.length ||
        selectedPets.value.length,
      ),
  )

  const publishButtonText = computed(() => {
    if (submissionStage.value === 'uploading') {
      return `正在上传 ${uploadPosition.value}/${images.value.length}`
    }
    if (submissionStage.value === 'publishing') {
      return isResubmitting.value ? '正在重新提交' : '正在发布'
    }
    return isResubmitting.value ? '重新提交' : '发布'
  })

  const selectedPetIds = computed(
    () => selectedPets.value.map(pet => pet.id),
  )
  function restoreDraft() {
    const draft = storage.get(DRAFT_STORAGE_KEY, null)
    if (!draft) return
    content.value = draft.content || ''
    pendingPetIds = Array.isArray(draft.petIds)
      ? draft.petIds
      : draft.petId
        ? [draft.petId]
        : []
  }

  function saveDraft() {
    if (draftTimer) {
      clearTimeout(draftTimer)
      draftTimer = null
    }
    if (resubmitId.value) return

    if (!content.value.trim() && !selectedPets.value.length) {
      storage.remove(DRAFT_STORAGE_KEY)
      return
    }

    storage.set(
      DRAFT_STORAGE_KEY,
      {
        content: content.value,
        petIds: selectedPetIds.value,
        petId: selectedPets.value[0]?.id || '',
      },
      DRAFT_TTL,
    )
  }

  function scheduleDraftSave() {
    if (draftTimer) clearTimeout(draftTimer)
    draftTimer = setTimeout(saveDraft, 400)
  }

  function confirmPetSelection(petIds) {
    const selectedIdSet = new Set(
      Array.isArray(petIds) ? petIds : [],
    )
    selectedPets.value = pets.value.filter(pet => selectedIdSet.has(pet.id))
    isPetPickerVisible.value = false
  }

  function openPetPicker() {
    if (isSubmitting.value) return
    isPetPickerVisible.value = true
  }

  function leavePage() {
    hasConfirmedLeave = true
    leaveComposePage(onClose)
  }

  function handleBack() {
    if (isSubmitting.value) {
      uni.$showToast('正在发布，请稍等一下')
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
    const validationMessage = getFirstPostValidationMessage(content.value, images.value)
    if (validationMessage) {
      uni.$showToast(validationMessage)
      return
    }
    if (!(await requireAuthentication())) return

    uploadPosition.value = 0
    submissionStage.value = 'uploading'
    try {
      const editorImages = images.value
      const uploadedImages = await uploadOrReuseImages(
        images.value,
        uploadImage,
        position => {
          uploadPosition.value = position
        },
      )
      submissionStage.value = 'publishing'
      const postPayload = buildPostSubmissionPayload({
        content: content.value,
        images: uploadedImages,
        selectedPets: selectedPets.value,
      })
      const savedPost = resubmitId.value
        ? await resubmitPost(resubmitId.value, postPayload)
        : await createPost(postPayload)
      const feedSelectedPets = [...selectedPets.value]

      storage.remove(DRAFT_STORAGE_KEY)
      content.value = ''
      images.value = []
      selectedPets.value = []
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

      publishPendingPostFeedItem({
        id: savedPost?.id,
        content: postPayload.content,
        uploadedImages,
        localImages: editorImages,
        selectedPets: feedSelectedPets,
        petCategoryL1Ids: postPayload.petCategoryL1Ids,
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
      const action = isResubmitting.value ? '重新提交' : '发布'
      uni.$showToast(
        submissionStage.value === 'uploading'
          ? '照片上传失败，请再试一次'
          : `${action}失败，内容已经保留`,
      )
    } finally {
      submissionStage.value = 'idle'
    }
  }
  watch(
    [content, images, () => selectedPetIds.value.join(',')],
    scheduleDraftSave,
  )

  async function initialize(options = {}) {
    if (hasInitialized) return
    hasInitialized = true
    try {
      const requestedResubmitId = String(options.resubmitId || '')
      if (requestedResubmitId) {
        const post = await fetchPostReviewDetail(requestedResubmitId)
        if (!canResubmitReview(post.reviewStatus)) {
          throw new Error('只有已驳回的帖子可以重新提交')
        }
        resubmitId.value = requestedResubmitId
        content.value = post.content || ''
        images.value = mapReviewImagesToEditorImages(post.images)
        pendingPetIds = post.petIds?.length
          ? post.petIds
          : post.petId
            ? [post.petId]
            : []
      } else {
        restoreDraft()
      }
      try {
        pets.value = await fetchPets()
        const selectedIdSet = new Set(pendingPetIds)
        selectedPets.value = pets.value.filter(pet => selectedIdSet.has(pet.id))
      } catch {
        petLoadError.value = resubmitId.value
          ? '宠物列表暂时没有加载出来，不影响重新提交。'
          : '宠物列表暂时没有加载出来，不影响发布动态。'
      }
    } catch (error) {
      hasInitialized = false
      uni.$showToast(error?.message || '内容暂时没有加载出来')
      setTimeout(() => uni.$router.navigateBack(), 300)
    }
  }

  if (initializeOnMount) onMounted(initialize)
  onBeforeUnmount(saveDraft)

  return {
    content,
    images,
    pets,
    selectedPets,
    selectedPetIds,
    isPetPickerVisible,
    isLeaveModalVisible,
    isSubmitting,
    isResubmitting,
    hasUnsavedChanges,
    publishButtonText,
    petLoadError,
    handleBack,
    confirmLeave,
    saveDraft,
    initialize,
    openPetPicker,
    confirmPetSelection,
    submit,
  }
}
