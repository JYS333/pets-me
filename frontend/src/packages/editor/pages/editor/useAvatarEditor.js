import {
  computed,
  getCurrentInstance,
  nextTick,
  reactive,
  ref,
  watch,
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchEditorManifest, saveAvatarConfig } from '@/service/editor'
import storage from '@/utils/storage'

export function useAvatarEditor() {
  const steps = ['选择基底', '花色', '细节', '确认']
  const { totalHeight } = useNavbar()
  const instance = getCurrentInstance()
  const petId = ref('')
  const manifest = ref(null)
  const currentStep = ref(0)
  const isLoading = ref(true)
  const isSaving = ref(false)
  const errorMessage = ref('')
  const canvasContext = ref(null)
  const loadedImages = new Map()
  const config = reactive({
    baseId: 'dog-corgi',
    coatColor: '#E8A25A',
    patternId: 'none',
    patternColor: '#7A4A21',
    eyeColor: '#5B8C5A',
    pawColor: '#F2E3D0',
    tail: 'short',
  })

  const scrollHeight = computed(
    () =>
      `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
  )
  const selectedBase = computed(
    () => manifest.value?.bases.find(base => base.id === config.baseId),
  )
  const selectedCoatName = computed(
    () =>
      manifest.value?.coatColors.find(color => color.value === config.coatColor)
        ?.name || '',
  )
  const selectedPatternName = computed(
    () =>
      manifest.value?.patterns.find(pattern => pattern.id === config.patternId)
        ?.name || '',
  )
  const selectedEyeName = computed(
    () =>
      manifest.value?.eyeColors.find(color => color.value === config.eyeColor)
        ?.name || '',
  )
  const selectedPawName = computed(
    () =>
      manifest.value?.pawColors.find(color => color.value === config.pawColor)
        ?.name || '',
  )

  function getDraftKey() {
    return `avatar-draft-${petId.value}`
  }

  function restoreDraft() {
    const draft = storage.get(getDraftKey(), null)
    if (draft) Object.assign(config, draft)
  }

  function selectBase(base) {
    config.baseId = base.id
    config.tail = base.id === 'dog-corgi' ? config.tail || 'short' : ''
  }

  function nextStep() {
    currentStep.value = Math.min(currentStep.value + 1, steps.length - 1)
  }

  function previousStep() {
    currentStep.value = Math.max(currentStep.value - 1, 0)
  }

  async function drawPreview() {
    if (!selectedBase.value) return
    await nextTick()
    const result = await new Promise(resolve => {
      uni.createSelectorQuery()
      .in(instance)
        .select('#avatar-editor-canvas')
        .fields({ node: true, size: true })
        .exec(resolve)
    })
    const canvasInfo = result?.[0]
    if (!canvasInfo?.node) return

    const canvas = canvasInfo.node
    const width = canvasInfo.width
    const height = canvasInfo.height
    const ratio = uni.getSystemInfoSync().pixelRatio || 1
    canvas.width = width * ratio
    canvas.height = height * ratio
    const context = canvas.getContext('2d')
    context.scale(ratio, ratio)
    context.clearRect(0, 0, width, height)

    const source = selectedBase.value.imageUrl
    let image = loadedImages.get(source)
    if (!image) {
      image = canvas.createImage()
      await new Promise((resolve, reject) => {
        image.onload = resolve
        image.onerror = reject
        image.src = source
      }).catch(() => null)
      loadedImages.set(source, image)
    }

    if (image?.width) {
      const scale = Math.min(width / image.width, height / image.height)
      const drawWidth = image.width * scale
      const drawHeight = image.height * scale
      context.drawImage(
        image,
        (width - drawWidth) / 2,
        (height - drawHeight) / 2,
        drawWidth,
        drawHeight,
      )
    }
    canvasContext.value = context
  }

  async function loadManifest() {
    isLoading.value = true
    errorMessage.value = ''
    try {
      manifest.value = await fetchEditorManifest()
      restoreDraft()
      await drawPreview()
    } catch (error) {
      errorMessage.value = error?.message || '请稍后重试'
    } finally {
      isLoading.value = false
      await nextTick()
      drawPreview()
    }
  }

  async function save() {
    if (isSaving.value) return
    if (!(await requireAuthentication())) return

    isSaving.value = true
    try {
      await saveAvatarConfig(petId.value, { ...config })
      storage.remove(getDraftKey())
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('形象已保存')
      setTimeout(() => uni.$router.navigateBack(), 300)
    } catch (error) {
      uni.$showToast(error?.message || '保存失败')
    } finally {
      isSaving.value = false
    }
  }

  watch(
    () => ({ ...config }),
    value => {
      if (!petId.value) return
      storage.set(getDraftKey(), value)
    },
    { deep: true },
  )

  watch(
    () => config.baseId,
    () => drawPreview(),
  )

  onLoad(options => {
    petId.value = options.petId || ''
    loadManifest()
  })

  return {
    manifest,
    currentStep,
    isLoading,
    isSaving,
    errorMessage,
    config,
    scrollHeight,
    selectedBase,
    selectedCoatName,
    selectedPatternName,
    selectedEyeName,
    selectedPawName,
    steps,
    selectBase,
    nextStep,
    previousStep,
    loadManifest,
    save,
  }
}
