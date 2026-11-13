import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { useUserStore } from '@/store'
import { fetchPetDetail, savePet } from '@/service/pet'
import { uploadImage } from '@/service/media'

export function usePetWall() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const actionError = ref('')
  const isManaging = ref(false)
  const isPhotoMenuVisible = ref(false)
  const isDeleteVisible = ref(false)
  const isAdding = ref(false)
  const isUploading = ref(false)
  const isSaving = ref(false)
  const pendingImages = ref([])
  const selectedPhoto = ref(null)

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}px)`,
  )
  const pageTitle = computed(
    () => `${pet.value?.name || '宠物'}的照片墙`,
  )
  const isOwner = computed(
    () =>
      Boolean(pet.value?.ownerId) &&
      pet.value.ownerId === profile.value?.id,
  )
  const photos = computed(() => pet.value?.photos || [])
  const coverPhotoId = computed(
    () =>
      photos.value.find(photo => photo.url === pet.value?.avatarUrl)?.id ||
      '',
  )
  const photoActions = computed(() => [
    { label: '查看照片', value: 'preview' },
    {
      label: '设为空间封面',
      value: 'cover',
      description: '原照片仍会保留在照片墙',
    },
    {
      label: '从照片墙移除',
      value: 'remove',
      description: '不会删除设备里的原图',
      danger: true,
    },
  ])

  async function loadWall() {
    if (!petId.value) return
    isLoading.value = true
    errorMessage.value = ''
    try {
      pet.value = await fetchPetDetail(petId.value)
    } catch {
      errorMessage.value = '照片墙暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function toggleManage() {
    isManaging.value = !isManaging.value
    actionError.value = ''
  }

  function startAdding() {
    if (!isOwner.value) return
    isAdding.value = true
    isManaging.value = false
    actionError.value = ''
  }

  function cancelAdding() {
    if (isUploading.value) return
    isAdding.value = false
    pendingImages.value = []
    actionError.value = ''
  }

  function previewPhoto({ photo }) {
    uni.previewImage({
      current: photo.url,
      urls: photos.value.map(item => item.url),
    })
  }

  function openPhotoActions({ photo }) {
    if (!isOwner.value) return
    selectedPhoto.value = photo
    isPhotoMenuVisible.value = true
  }

  async function updatePet(patch) {
    if (isSaving.value) return false
    isSaving.value = true
    actionError.value = ''
    try {
      pet.value = await savePet({
        id: petId.value,
        ...patch,
      })
      uni.$showToast(patch.avatarUrl ? '空间封面已更新' : '照片墙已更新')
      return true
    } catch {
      actionError.value = '更新没有成功，照片墙内容仍然保留。请再试一次。'
      return false
    } finally {
      isSaving.value = false
    }
  }

  async function handlePhotoAction(action) {
    if (!selectedPhoto.value) return
    if (action.value === 'preview') {
      previewPhoto({ photo: selectedPhoto.value })
      return
    }
    if (action.value === 'remove') {
      isDeleteVisible.value = true
      return
    }
    if (action.value === 'cover') {
      await updatePet({ avatarUrl: selectedPhoto.value.url })
    }
  }

  async function removeSelectedPhoto() {
    if (!selectedPhoto.value || isSaving.value) return
    const nextPhotos = photos.value.filter(
      photo => photo.id !== selectedPhoto.value.id,
    )
    const isUpdated = await updatePet({ photos: nextPhotos })
    if (isUpdated) {
      isDeleteVisible.value = false
      selectedPhoto.value = null
    }
  }

  async function uploadPhotos() {
    if (!pendingImages.value.length || isUploading.value) return
    isUploading.value = true
    actionError.value = ''

    try {
      const uploaded = []
      for (const image of pendingImages.value) {
        const result = await uploadImage(image)
        uploaded.push({
          id: result.fileId || `photo-${Date.now()}-${uploaded.length}`,
          url: result.url,
          width: result.width,
          height: result.height,
        })
      }

      const patch = { photos: [...uploaded, ...photos.value] }
      if (!pet.value.avatarUrl && uploaded[0]) {
        patch.avatarUrl = uploaded[0].url
      }
      isUploading.value = false
      const isUpdated = await updatePet(patch)
      if (isUpdated) {
        pendingImages.value = []
        isAdding.value = false
      }
    } catch {
      actionError.value = '照片上传没有完成，已选照片仍然保留。请再试一次。'
    } finally {
      isUploading.value = false
    }
  }

  onLoad(options => {
    petId.value = options.petId || ''
    loadWall()
  })

  return {
    pet,
    isLoading,
    errorMessage,
    actionError,
    isManaging,
    isPhotoMenuVisible,
    isDeleteVisible,
    isAdding,
    isUploading,
    isSaving,
    pendingImages,
    selectedPhoto,
    contentHeight,
    pageTitle,
    isOwner,
    photos,
    coverPhotoId,
    photoActions,
    loadWall,
    toggleManage,
    startAdding,
    cancelAdding,
    previewPhoto,
    openPhotoActions,
    handlePhotoAction,
    removeSelectedPhoto,
    uploadPhotos,
  }
}
