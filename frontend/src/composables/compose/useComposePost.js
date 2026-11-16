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
  APP_EVENTS,
  DEFAULT_HOME_PAGE,
} from '@/constants'
import { createPost } from '@/service/community'
import { uploadImage } from '@/service/media'
import { fetchPets } from '@/service/pet'
import storage from '@/utils/storage'

const DRAFT_STORAGE_KEY = 'compose-post-draft'
const DRAFT_TTL = 7 * 24 * 60 * 60 * 1000

export function useComposePost(config = {}) {
  const {
    initializeOnMount = true,
    onClose = null,
    onSubmitted = null,
  } = config
  const content = ref('')
  const images = ref([])
  const pets = ref([])
  const selectedPet = ref(null)
  const isPetPickerVisible = ref(false)
  const isLeaveModalVisible = ref(false)
  const submissionStage = ref('idle')
  const uploadPosition = ref(0)
  const petLoadError = ref('')
  let draftTimer = null
  let pendingPetId = ''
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
        selectedPet.value,
      ),
  )

  const publishButtonText = computed(() => {
    if (submissionStage.value === 'uploading') {
      return `正在上传 ${uploadPosition.value}/${images.value.length}`
    }
    if (submissionStage.value === 'publishing') return '正在发布'
    return '发布'
  })

  const petActions = computed(() => [
    ...pets.value.map(pet => ({
      label: pet.name,
      value: pet.id,
      description: pet.category?.name || '分类待补充',
    })),
    {
      label: '不关联宠物',
      value: 'none',
      description: '这条动态只记录自己的日常',
    },
  ])

  function restoreDraft() {
    const draft = storage.get(DRAFT_STORAGE_KEY, null)
    if (!draft) return

    content.value = draft.content || ''
    pendingPetId = draft.petId || ''
  }

  function saveDraft() {
    if (draftTimer) {
      clearTimeout(draftTimer)
      draftTimer = null
    }

    if (!content.value.trim() && !selectedPet.value) {
      storage.remove(DRAFT_STORAGE_KEY)
      return
    }

    storage.set(
      DRAFT_STORAGE_KEY,
      {
        content: content.value,
        petId: selectedPet.value?.id || '',
      },
      DRAFT_TTL,
    )
  }

  function scheduleDraftSave() {
    if (draftTimer) clearTimeout(draftTimer)
    draftTimer = setTimeout(saveDraft, 400)
  }

  function selectPet(action) {
    selectedPet.value =
      action.value === 'none'
        ? null
        : pets.value.find(pet => pet.id === action.value) || null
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
      await createPost({
        content: content.value.trim(),
        images: uploadedImages,
        petId: selectedPet.value?.id || '',
        petCategoryL1Id:
          selectedPet.value?.category?.firstLevel?.id || '',
      })

      storage.remove(DRAFT_STORAGE_KEY)
      content.value = ''
      images.value = []
      selectedPet.value = null
      uni.$emit(APP_EVENTS.FEED_CHANGED)
      uni.$showToast('发布成功，这个瞬间已经留下了')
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
    [content, images, () => selectedPet.value?.id],
    scheduleDraftSave,
  )

  async function initialize() {
    if (hasInitialized) return
    hasInitialized = true
    restoreDraft()
    try {
      pets.value = await fetchPets()
      if (pendingPetId) {
        selectedPet.value =
          pets.value.find(pet => pet.id === pendingPetId) || null
      }
    } catch {
      petLoadError.value = '宠物列表暂时没有加载出来，不影响发布动态。'
    }
  }

  if (initializeOnMount) onMounted(initialize)

  onBeforeUnmount(saveDraft)

  return {
    content,
    images,
    selectedPet,
    isPetPickerVisible,
    isLeaveModalVisible,
    isSubmitting,
    hasUnsavedChanges,
    publishButtonText,
    petLoadError,
    petActions,
    handleBack,
    confirmLeave,
    saveDraft,
    initialize,
    openPetPicker,
    submit,
  }
}
