import { computed, reactive, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onBackPress, onLoad } from '@dcloudio/uni-app'
import {
  createDefaultWall, getLayoutsByCount, getPetWallLayout,
  PET_WALL_COUNTS, PET_WALL_GAP,
} from '@/components/business/pet-photo-wall/layouts'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchPetDetail, savePetWall } from '@/service/pet'
import { useUserStore } from '@/store'
import { usePetWallPhotos } from './usePetWallPhotos'
function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

const wallSignature = (wall, pendingCount) =>
  JSON.stringify({ ...wall, pendingCount })

export function usePetWall() {
  const userStore = useUserStore()
  const { profile } = storeToRefs(userStore)
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const permissionDenied = ref(false)
  const isSaving = ref(false)
  const isLeaveModalVisible = ref(false)
  const actionError = ref('')
  const originalSignature = ref('')
  const draft = reactive({
    layoutId: '4-a',
    mode: 'multi',
    photoIds: [],
    singlePhotoId: '',
    gap: PET_WALL_GAP,
  })

  const contentHeight = computed(() => `calc(100vh - ${totalHeight}rpx)`)
  const pageTitle = computed(() => `${pet.value?.name || '宠物'}的照片墙`)
  const isOwner = computed(
    () =>
      Boolean(pet.value?.ownerId) &&
      pet.value.ownerId === profile.value?.id,
  )
  const wallLayout = computed(() => getPetWallLayout(draft.layoutId))
  const {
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
  } = usePetWallPhotos({
    pet,
    draft,
    wallLayout,
    markDirty: () => markDirty(),
  })
  const layoutOptions = computed(() => getLayoutsByCount(wallLayout.value.count))
  const countOptions = computed(() =>
    (draft.mode === 'single' ? [4, 9] : PET_WALL_COUNTS).map(count => ({
      label: `${count} 图`,
      value: count,
    })),
  )
  const currentSignature = computed(() =>
    wallSignature(draft, pendingImages.value.length),
  )
  const hasUnsavedChanges = computed(
    () => currentSignature.value !== originalSignature.value,
  )
  const missingPhotoCount = computed(() => {
    if (draft.mode === 'single') return draft.singlePhotoId ? 0 : 1
    return draft.photoIds.filter(Boolean).length === wallLayout.value.count ? 0 : 1
  })
  const previewWall = computed(() => ({
    layoutId: draft.layoutId,
    mode: draft.mode,
    photoIds: draft.photoIds,
    singlePhotoId: draft.singlePhotoId,
    gap: draft.gap,
  }))

  function applyWall(wall) {
    const layout = getPetWallLayout(wall.layoutId)
    const photoIds = Array.from({ length: layout.count }, (_, index) =>
      wall.photoIds?.[index] || '',
    )
    Object.assign(draft, {
      layoutId: layout.id,
      mode: wall.mode === 'single' ? 'single' : 'multi',
      photoIds,
      singlePhotoId: wall.singlePhotoId || photoIds.find(Boolean) || '',
      gap: PET_WALL_GAP,
    })
    if (draft.mode === 'single' && ![4, 9].includes(layout.count)) {
      draft.mode = 'multi'
    }
    originalSignature.value = wallSignature(draft, 0)
  }

  async function loadWall() {
    if (!petId.value) return
    isLoading.value = true
    errorMessage.value = ''
    permissionDenied.value = false
    try {
      if (userStore.authStatus === 'unknown') {
        await userStore.bootstrapSession()
      }
      pet.value = await fetchPetDetail(petId.value)
      if (pet.value.ownerId !== profile.value?.id) {
        permissionDenied.value = true
        return
      }
      const photos = pet.value.photos || []
      const initialWall =
        photos.length <= 1
          ? createDefaultWall(photos)
          : pet.value.wall || createDefaultWall(photos)
      applyWall(initialWall)
    } catch {
      errorMessage.value = '照片墙暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function markDirty() {
    actionError.value = ''
  }

  function setCount(count) {
    const nextLayout = getLayoutsByCount(count)[0]
    if (!nextLayout || nextLayout.count === wallLayout.value.count) return
    const selectedIds = draft.photoIds.filter(Boolean).slice(0, count)
    while (selectedIds.length < count) selectedIds.push('')
    draft.layoutId = nextLayout.id
    draft.photoIds = selectedIds
    markDirty()
  }

  function setLayout(layoutId) {
    const layout = getPetWallLayout(layoutId)
    if (layout.count !== wallLayout.value.count) return
    draft.layoutId = layout.id
    markDirty()
  }

  function setMode(mode) {
    if (mode === draft.mode) return
    if (mode === 'single' && ![4, 9].includes(wallLayout.value.count)) {
      const nextLayout = getLayoutsByCount(4)[0]
      const selectedIds = draft.photoIds.filter(Boolean).slice(0, 4)
      while (selectedIds.length < 4) selectedIds.push('')
      draft.layoutId = nextLayout.id
      draft.photoIds = selectedIds
    }
    draft.mode = mode
    if (mode === 'single' && !draft.singlePhotoId) {
      draft.singlePhotoId = draft.photoIds.find(Boolean) || ''
    }
    markDirty()
  }

  async function saveWall() {
    if (isSaving.value || missingPhotoCount.value) {
      if (missingPhotoCount.value) uni.$showToast('请先补全照片墙')
      return
    }
    isSaving.value = true
    actionError.value = ''
    try {
      const uploadedByTempPath = await uploadPendingImages()
      const uploadedPhotos = [...uploadedByTempPath.values()]
      const photos = [...(pet.value.photos || []), ...uploadedPhotos]
      const wall = {
        layoutId: draft.layoutId,
        mode: draft.mode,
        photoIds:
          draft.mode === 'single'
            ? [mapDraftPhotoId(draft.singlePhotoId, uploadedByTempPath)]
            : draft.photoIds.map(id => mapDraftPhotoId(id, uploadedByTempPath)),
        singlePhotoId: mapDraftPhotoId(draft.singlePhotoId, uploadedByTempPath),
        gap: PET_WALL_GAP,
      }
      pet.value = await savePetWall(petId.value, { photos, wall })
      pendingImages.value = []
      applyWall(pet.value.wall || wall)
      uni.$showToast('照片墙已保存')
      uni.$emit(APP_EVENTS.PET_CHANGED)
      leavePage(true)
    } catch {
      actionError.value = '保存没有完成，当前照片、布局和模式仍然保留。请再试一次。'
    } finally {
      isSaving.value = false
    }
  }

  let hasConfirmedLeave = false
  function leavePage(force = false) {
    if (!force && hasUnsavedChanges.value) {
      isLeaveModalVisible.value = true
      return
    }
    hasConfirmedLeave = true
    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }
    uni.$router.switchTab({ url: '/pages/mine/index' })
  }

  function confirmLeave() {
    isLeaveModalVisible.value = false
    leavePage(true)
  }

  function handleBack() {
    if (isSaving.value) {
      uni.$showToast('正在保存，请稍等一下')
      return
    }
    leavePage()
  }

  watch(pendingImages, () => markDirty(), { deep: true })
  onBackPress(() => {
    if (hasConfirmedLeave) return false
    if (isSaving.value) {
      uni.$showToast('正在保存，请稍等一下')
      return true
    }
    if (!hasUnsavedChanges.value) return false
    isLeaveModalVisible.value = true
    return true
  })

  onLoad(options => {
    petId.value = options.petId || ''
    loadWall()
  })

  return {
    pet, draft, isLoading, errorMessage, permissionDenied, isSaving,
    isLeaveModalVisible, isPhotoPickerVisible, actionError, contentHeight,
    pageTitle, isOwner, pendingImages, allPhotos, wallLayout, layoutOptions,
    countOptions, pickerSelection, pickerLimit,
    hasUnsavedChanges, missingPhotoCount, previewWall, loadWall, setCount,
    setLayout, setMode, openPhotoPicker,
    togglePickerPhoto, getPickerPosition, confirmPickerSelection, previewPhoto,
    saveWall, handleBack, confirmLeave,
  }
}
