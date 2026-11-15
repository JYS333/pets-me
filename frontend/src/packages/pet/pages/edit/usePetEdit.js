import {
  computed,
  reactive,
  ref,
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchPetDetail, savePet } from '@/service/pet'
import {
  genderActions,
  mbtiActions,
  personalityOptions,
  speciesActions,
} from './petFormOptions'
import {
  resolveCoverImage,
  uploadImages,
} from './petEditMedia'
import { usePetEditNavigation } from './usePetEditNavigation'

export function usePetEdit() {
  const petId = ref('')
  const pet = ref(null)
  const step = ref(0)
  const isLoading = ref(false)
  const isSubmitting = ref(false)
  const errorMessage = ref('')
  const coverError = ref('')
  const nameError = ref('')
  const breedError = ref('')
  const tagError = ref('')
  const saveError = ref('')
  const isSpeciesVisible = ref(false)
  const isGenderVisible = ref(false)
  const isMbtiVisible = ref(false)
  const coverImages = ref([])
  const initialPhotos = ref([])
  const initialFormSnapshot = ref('')
  const { totalHeight } = useNavbar()

  const form = reactive({
    name: '',
    species: 'dog',
    breed: '',
    gender: 'male',
    birthday: '',
    homeDate: '',
    neutered: false,
    personality: [],
    mbti: '',
    intro: '',
  })
  initialFormSnapshot.value = currentFormSnapshot()

  const isEdit = computed(() => Boolean(petId.value))
  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const pageTitle = computed(() =>
    isEdit.value ? '编辑宠物档案' : '创建个宠空间',
  )
  const speciesLabel = computed(
    () =>
      speciesActions.find(item => item.value === form.species)?.label ||
      '请选择',
  )
  const genderLabel = computed(
    () =>
      genderActions.find(item => item.value === form.gender)?.label ||
      '未知',
  )
  const mbtiLabel = computed(() => form.mbti || '暂不设置')
  const hasUnsavedChanges = computed(() => {
    const coverChanged =
      (coverImages.value[0]?.tempFilePath || '') !==
      (pet.value?.avatarUrl || '')
    return Boolean(
      coverChanged ||
      initialPhotos.value.length ||
      currentFormSnapshot() !== initialFormSnapshot.value,
    )
  })
  const footerMode = computed(() => {
    if (!isEdit.value && step.value === 0) return 'next'
    if (!isEdit.value) return 'create'
    return 'save'
  })
  const {
    isLeaveModalVisible,
    leavePage,
    handleBack,
    confirmLeave,
  } = usePetEditNavigation({
    isEdit,
    step,
    isSubmitting,
    hasUnsavedChanges,
  })

  function selectSpecies(action) {
    form.species = action.value
  }

  function currentFormSnapshot() {
    return JSON.stringify({
      ...form,
      personality: [...form.personality].sort(),
    })
  }

  function selectGender(action) {
    form.gender = action.value
  }

  function selectMbti(action) {
    form.mbti = action.value === 'none' ? '' : action.value
  }

  function togglePersonality(tag) {
    const index = form.personality.indexOf(tag)
    if (index >= 0) {
      form.personality.splice(index, 1)
    } else if (form.personality.length < 5) {
      form.personality.push(tag)
    } else {
      uni.$showToast('最多选择 5 个标签')
    }
    if (form.personality.length) tagError.value = ''
  }

  function validatePhotoStep() {
    coverError.value = coverImages.value.length
      ? ''
      : '先选择一张它的照片作为封面。'
    return !coverError.value
  }

  function validateProfileStep() {
    nameError.value = form.name.trim() ? '' : '先填写它的名字。'
    breedError.value = form.breed.trim() ? '' : '填写品种；不确定也可以写“混血”。'
    tagError.value = form.personality.length
      ? ''
      : '至少选择一个关于它的标签。'
    return !nameError.value && !breedError.value && !tagError.value
  }

  function nextStep() {
    if (!validatePhotoStep()) return
    step.value = 1
  }

  function previousStep() {
    step.value = 0
  }

  async function loadPet() {
    if (!petId.value) return
    isLoading.value = true
    errorMessage.value = ''
    try {
      pet.value = await fetchPetDetail(petId.value)
      Object.assign(form, {
        name: pet.value.name || '',
        species: pet.value.species || 'dog',
        breed: pet.value.breed || '',
        gender: pet.value.gender || 'unknown',
        birthday: pet.value.birthday || '',
        homeDate: pet.value.homeDate || '',
        neutered: Boolean(pet.value.neutered),
        personality: [...(pet.value.personality || [])],
        mbti: pet.value.mbti || '',
        intro: pet.value.intro || '',
      })
      if (pet.value.avatarUrl) {
        coverImages.value = [
          {
            tempFilePath: pet.value.avatarUrl,
            width: 0,
            height: 0,
            isExisting: true,
          },
        ]
      }
      initialFormSnapshot.value = currentFormSnapshot()
    } catch {
      errorMessage.value = '宠物档案暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  async function submit() {
    if (isSubmitting.value) return
    if (!validateProfileStep()) return
    if (!validatePhotoStep()) {
      step.value = 0
      return
    }
    if (!(await requireAuthentication())) return

    isSubmitting.value = true
    saveError.value = ''

    try {
      const cover = await resolveCoverImage(
        coverImages.value[0],
        pet.value?.photos || [],
      )
      const uploadedPhotos = await uploadImages(initialPhotos.value)
      const existingPhotos = pet.value?.photos || []
      const photoByUrl = new Map(
        [...existingPhotos, ...uploadedPhotos].map(photo => [
          photo.url,
          photo,
        ]),
      )
      if (cover?.url && !photoByUrl.has(cover.url)) {
        photoByUrl.set(cover.url, cover)
      }

      await savePet({
        id: petId.value || undefined,
        name: form.name.trim(),
        species: form.species,
        breed: form.breed.trim(),
        gender: form.gender,
        birthday: form.birthday,
        homeDate: form.homeDate,
        neutered: form.neutered,
        personality: [...form.personality],
        mbti: form.mbti,
        intro: form.intro.trim(),
        avatarUrl: cover?.url || pet.value?.avatarUrl || '',
        photos: [...photoByUrl.values()],
      })

      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(isEdit.value ? '档案已保存' : '个宠空间已创建')
      setTimeout(() => {
        leavePage()
      }, 300)
    } catch {
      saveError.value = '保存没有成功，照片和填写内容仍然保留。请再试一次。'
    } finally {
      isSubmitting.value = false
    }
  }

  onLoad(options => {
    petId.value = options.petId || ''
    if (isEdit.value) {
      step.value = 1
      loadPet()
    }
  })

  return {
    pet,
    step,
    form,
    isEdit,
    isLoading,
    isSubmitting,
    pageTitle,
    contentHeight,
    errorMessage,
    coverError,
    nameError,
    breedError,
    tagError,
    saveError,
    coverImages,
    initialPhotos,
    speciesActions,
    genderActions,
    mbtiActions,
    personalityOptions,
    speciesLabel,
    genderLabel,
    mbtiLabel,
    isSpeciesVisible,
    isGenderVisible,
    isMbtiVisible,
    isLeaveModalVisible,
    footerMode,
    loadPet,
    selectSpecies,
    selectGender,
    selectMbti,
    togglePersonality,
    nextStep,
    previousStep,
    submit,
    handleBack,
    confirmLeave,
  }
}
