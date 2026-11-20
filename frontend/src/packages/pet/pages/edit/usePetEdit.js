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
  fetchPetCategories,
  findSecondLevelCategory,
} from '@/service/petCategory'
import {
  genderActions,
  personalityOptions,
} from './petFormOptions'
import {
  buildDefaultPetWall,
  buildPetPhotoPayload,
  resolveCoverImage,
  uploadImages,
} from './petEditMedia'
import { usePetEditNavigation } from './usePetEditNavigation'
import { usePetCategoryField } from './usePetCategoryField'

export function usePetEdit() {
  const petId = ref('')
  const pet = ref(null)
  const step = ref(0)
  const isLoading = ref(false)
  const isSubmitting = ref(false)
  const errorMessage = ref('')
  const coverError = ref('')
  const nameError = ref('')
  const tagError = ref('')
  const saveError = ref('')
  const isGenderVisible = ref(false)
  const coverImages = ref([])
  const initialPhotos = ref([])
  const initialFormSnapshot = ref('')
  const { totalHeight } = useNavbar()
  const form = reactive({
    name: '',
    categoryId: '',
    gender: 'male',
    birthday: '',
    homeDate: '',
    neutered: false,
    isNeuteredVisible: false,
    wallPublic: true,
    personality: [],
    intro: '',
  })
  const {
    categoryTree,
    isCategoryVisible,
    categoryError,
    categoryLabel,
    setCategoryTree,
    selectCategory,
    validateCategory,
  } = usePetCategoryField(form)
  initialFormSnapshot.value = currentFormSnapshot()
  const isEdit = computed(() => Boolean(petId.value))
  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const pageTitle = computed(() =>
    isEdit.value ? '编辑宠物档案' : '新增小宠',
  )
  const genderLabel = computed(
    () =>
      genderActions.find(item => item.value === form.gender)?.label ||
      '未知',
  )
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
  function currentFormSnapshot() {
    return JSON.stringify({
      ...form,
      personality: [...form.personality].sort(),
    })
  }
  function selectGender(action) {
    form.gender = action.value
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
    const hasValidCategory = validateCategory()
    tagError.value = form.personality.length
      ? ''
      : '至少选择一个关于它的标签。'
    return !nameError.value && hasValidCategory && !tagError.value
  }

  function nextStep() {
    if (!validatePhotoStep()) return
    step.value = 1
  }

  function previousStep() {
    step.value = 0
  }

  async function loadPage() {
    isLoading.value = true
    errorMessage.value = ''
    try {
      const [categories, petDetail] = await Promise.all([
        fetchPetCategories({ force: true }),
        petId.value ? fetchPetDetail(petId.value) : Promise.resolve(null),
      ])
      setCategoryTree(categories)
      if (!petDetail) return
      pet.value = petDetail
      Object.assign(form, {
        name: pet.value.name || '',
        categoryId: findSecondLevelCategory(
          categoryTree.value,
          pet.value.categoryId,
        )
          ? pet.value.categoryId
          : '',
        gender: pet.value.gender || 'unknown',
        birthday: pet.value.birthday || '',
        homeDate: pet.value.homeDate || '',
        neutered: Boolean(pet.value.neutered),
        isNeuteredVisible: pet.value.isNeuteredVisible === true,
        wallPublic: pet.value.wallPublic !== false,
        personality: [...(pet.value.personality || [])],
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
      errorMessage.value = petId.value
        ? '宠物档案或分类暂时没有加载出来。'
        : '宠物分类暂时没有加载出来。'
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
    uni.hideKeyboard?.()
    isSubmitting.value = true
    saveError.value = ''
    try {
      const cover = await resolveCoverImage(
        coverImages.value[0],
        pet.value?.photos || [],
      )
      const uploadedPhotos = await uploadImages(initialPhotos.value)
      const existingPhotos = pet.value?.photos || []
      const photoPayload = buildPetPhotoPayload({
        cover,
        existingPhotos,
        uploadedPhotos,
      })
      const defaultWall = petId.value
        ? undefined
        : buildDefaultPetWall(photoPayload.photos)
      await savePet({
        id: petId.value || undefined,
        name: form.name.trim(),
        categoryId: form.categoryId,
        gender: form.gender,
        birthday: form.birthday,
        homeDate: form.homeDate,
        neutered: form.neutered,
        isNeuteredVisible: form.isNeuteredVisible,
        wallPublic: form.wallPublic,
        personality: [...form.personality],
        intro: form.intro.trim(),
        avatarFileId: photoPayload.avatarFileId,
        avatarUrl: cover?.url || pet.value?.avatarUrl || '',
        photos: photoPayload.photos,
        wall: defaultWall,
      })

      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(isEdit.value ? '档案已保存' : '小宠已新增')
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
    }
    loadPage()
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
    categoryError,
    tagError,
    saveError,
    coverImages,
    initialPhotos,
    categoryTree,
    genderActions,
    personalityOptions,
    categoryLabel,
    genderLabel,
    isCategoryVisible,
    isGenderVisible,
    isLeaveModalVisible,
    footerMode,
    loadPage,
    selectCategory,
    selectGender,
    togglePersonality,
    nextStep,
    previousStep,
    submit,
    handleBack,
    confirmLeave,
  }
}
