import { computed, ref } from 'vue'
import { uploadImage } from '@/service/media'

export function usePetWallPhotos({
  pet,
  draft,
  wallLayout,
  markDirty,
}) {
  const isPhotoPickerVisible = ref(false)
  const pickerSelection = ref([])
  const pendingImages = ref([])

  const pendingPhotos = computed(() =>
    pendingImages.value.map((image, index) => ({
      id: `pending-${index}-${image.tempFilePath}`,
      url: image.tempFilePath,
      width: image.width,
      height: image.height,
      tempFilePath: image.tempFilePath,
    })),
  )
  const allPhotos = computed(() => [
    ...(pet.value?.photos || []),
    ...pendingPhotos.value,
  ])
  const photoMap = computed(
    () => new Map(allPhotos.value.map(photo => [photo.id, photo])),
  )
  const pickerLimit = computed(() =>
    draft.mode === 'single' ? 1 : wallLayout.value.count,
  )

  function openPhotoPicker() {
    pickerSelection.value =
      draft.mode === 'single'
        ? [draft.singlePhotoId].filter(Boolean)
        : draft.photoIds.filter(Boolean)
    isPhotoPickerVisible.value = true
  }

  function togglePickerPhoto(photoId) {
    const current = pickerSelection.value
    if (current.includes(photoId)) {
      pickerSelection.value = current.filter(id => id !== photoId)
      return
    }
    if (current.length >= pickerLimit.value) {
      uni.$showToast(`已选够 ${pickerLimit.value} 张，请先取消一张`)
      return
    }
    pickerSelection.value = [...current, photoId]
  }

  function getPickerPosition(photoId) {
    const index = pickerSelection.value.indexOf(photoId)
    return index >= 0 ? index + 1 : ''
  }

  function confirmPickerSelection() {
    if (pickerSelection.value.length !== pickerLimit.value) {
      uni.$showToast(`请选择 ${pickerLimit.value} 张照片`)
      return
    }
    if (draft.mode === 'single') {
      draft.singlePhotoId = pickerSelection.value[0]
    } else {
      draft.photoIds = [...pickerSelection.value]
    }
    isPhotoPickerVisible.value = false
    markDirty()
  }

  function previewPhoto({ photo }) {
    if (!photo?.url) return
    uni.previewImage({
      current: photo.url,
      urls: allPhotos.value.map(item => item.url),
    })
  }

  async function uploadPendingImages() {
    const uploadedByTempPath = new Map()
    for (const image of pendingImages.value) {
      const result = await uploadImage(image)
      uploadedByTempPath.set(image.tempFilePath, {
        id: result.fileId || `photo-${Date.now()}-${uploadedByTempPath.size}`,
        url: result.url,
        width: result.width,
        height: result.height,
      })
    }
    return uploadedByTempPath
  }

  function mapDraftPhotoId(photoId, uploadedByTempPath) {
    const pending = photoMap.value.get(photoId)
    if (!pending?.tempFilePath) return photoId
    return uploadedByTempPath.get(pending.tempFilePath)?.id || ''
  }

  return {
    isPhotoPickerVisible,
    pickerSelection,
    pendingImages,
    allPhotos,
    pickerLimit,
    openPhotoPicker,
    togglePickerPhoto,
    getPickerPosition,
    confirmPickerSelection,
    previewPhoto,
    uploadPendingImages,
    mapDraftPhotoId,
  }
}
