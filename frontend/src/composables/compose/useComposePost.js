// 发布分包和社区全屏创作层共用这套草稿、上传与提交状态。
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { DEFAULT_HOME_PAGE } from '@/constants'
import { createPost } from '@/service/community'
import { uploadImage } from '@/service/media'
import { fetchPets } from '@/service/pet'
import { useUserStore } from '@/store'
import storage from '@/utils/storage'
import { publishPendingPostFeedItem } from './publishedFeedItem'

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
    if (submissionStage.value === 'publishing') return '正在发布'
    return '发布'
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
    if (!images.value.length) {
      uni.$showToast('请至少添加一张照片')
      return
    }
    if (content.value.length > 1000) {
      uni.$showToast('正文不能超过 1000 字')
      return
    }
    if (!(await requireAuthentication())) return

    uploadPosition.value = 0
    submissionStage.value = 'uploading'

    try {
      const uploadedImages = []
      for (let index = 0; index < images.value.length; index += 1) {
        uploadPosition.value = index + 1
        uploadedImages.push(await uploadImage(images.value[index]))
      }

      submissionStage.value = 'publishing'
      const petIds = selectedPetIds.value
      const petCategoryL1Ids = [
        ...new Set(
          selectedPets.value
            .map(pet => pet.category?.firstLevel?.id || '')
            .filter(Boolean),
        ),
      ]
      const createdPost = await createPost({
        content: content.value.trim(),
        images: uploadedImages,
        petIds,
        petCategoryL1Ids,
        // 兼容当前单宠字段，新接口以数组字段为准。
        petId: petIds[0] || '',
        petCategoryL1Id: petCategoryL1Ids[0] || '',
      })

      publishPendingPostFeedItem({
        id: createdPost?.id,
        content: content.value.trim(),
        uploadedImages,
        localImages: images.value,
        selectedPets: selectedPets.value,
        petCategoryL1Ids,
        author: userStore.profile,
      })
      storage.remove(DRAFT_STORAGE_KEY)
      content.value = ''
      images.value = []
      selectedPets.value = []
      uni.$showToast('发布成功，审核通过后可在社区中展示。')
      setTimeout(() => {
        if (onSubmitted) {
          onSubmitted()
          return
        }
        uni.$router.switchTab({ url: '/pages/community/index' })
      }, 300)
    } catch {
      uni.$showToast(
        submissionStage.value === 'uploading'
          ? '照片上传失败，请再试一次'
          : '发布失败，内容已经保留',
      )
    } finally {
      submissionStage.value = 'idle'
    }
  }

  watch(
    [content, images, () => selectedPetIds.value.join(',')],
    scheduleDraftSave,
  )

  async function initialize() {
    if (hasInitialized) return
    hasInitialized = true
    restoreDraft()
    try {
      pets.value = await fetchPets()
      const pendingIdSet = new Set(pendingPetIds)
      selectedPets.value = pets.value.filter(pet => pendingIdSet.has(pet.id))
    } catch {
      petLoadError.value = '宠物列表暂时没有加载出来，不影响发布动态。'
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
