import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { createDefaultWall } from '@/components/business/pet-photo-wall/layouts'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { APP_EVENTS } from '@/constants'
import {
  deletePet,
  fetchPetDetail,
} from '@/service/pet'
import { usePetAccess } from '@/composables/usePetAccess'
import {
  calculateAgeText,
  calculateCompanionDays,
} from '@/utils/format'
import { createSharePath } from '@/utils/share'
import { usePetMbtiEntry } from './usePetMbtiEntry'
import { createPetDetailEntries } from './petDetailEntries'
import { usePetPopularity } from './usePetPopularity'

export function usePetDetail() {
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const isLoading = ref(true)
  const isDeleteModalVisible = ref(false)
  const isDeleting = ref(false)
  const deleteError = ref('')
  const errorMessage = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const {
    isAdmin, isCarer,
  } = usePetAccess(pet)
  const {
    popularity,
    isPopularityLoading,
    isLikeSubmitting,
    popularityError,
    weeklyRank,
    hasWeeklyRank,
    isLiked,
    loadPopularity,
    handleLike,
  } = usePetPopularity(petId)
  const isOwner = isAdmin
  const ownerName = computed(
    () =>
      pet.value?.owner?.nickname ||
      (isOwner.value ? '我' : '宠物主人'),
  )
  const genderLabel = computed(
    () =>
      ({
        male: '男孩',
        female: '女孩',
      })[pet.value?.gender] || '未知',
  )
  const genderIcon = computed(() => {
    if (pet.value?.gender === 'male') return 'pets-male'
    if (pet.value?.gender === 'female') return 'pets-female'
    return ''
  })
  const genderColor = computed(() => {
    if (pet.value?.gender === 'male') return 'var(--pm-color-male)'
    if (pet.value?.gender === 'female') return 'var(--pm-color-female)'
    return 'var(--pm-color-text-muted)'
  })
  const deleteModalContent = computed(
    () =>
      deleteError.value ||
      '删除后，这只宠物的档案、照片墙和照顾记录将不再保留。',
  )
  const ageText = computed(
    () => calculateAgeText(pet.value?.birthday) || '年龄待补充',
  )
  const companionDays = computed(
    () => calculateCompanionDays(pet.value?.homeDate),
  )
  const publicNeuteredLabel = computed(() => {
    if (
      pet.value?.isNeuteredVisible !== true ||
      typeof pet.value?.neutered !== 'boolean'
    ) {
      return ''
    }
    return pet.value.neutered ? '已绝育' : '未绝育'
  })
  const factsText = computed(() =>
    [categoryLabel.value, ageText.value, publicNeuteredLabel.value]
      .filter(Boolean)
      .join(' · '),
  )
  const wall = computed(
    () => {
      const photos = pet.value?.photos || []
      if (photos.length <= 1) return createDefaultWall(photos)
      return pet.value?.wall || createDefaultWall(photos)
    },
  )
  const canViewWall = computed(
    () => isCarer.value || pet.value?.wallPublic !== false,
  )
  const {
    categoryLabel,
    rankingCategoryLabel,
    mbtiProfile,
    isMbtiSupported,
    openMbtiTest,
    openMbtiResult,
  } = usePetMbtiEntry({
    pet,
    petId,
    isOwner,
  })
  const entries = computed(() =>
    createPetDetailEntries(petId.value, {
      isAdmin: isAdmin.value,
      isCarer: isCarer.value,
    }),
  )

  usePageShare({
    isEnabled: () => Boolean(pet.value?.id && petId.value),
    getConfig: () => ({
      title: pet.value?.name
        ? `${pet.value.name}的 Pets Me 个宠空间`
        : '',
      imageUrl: pet.value?.avatarUrl || '',
      link: createSharePath(
        '/packages/pet/pages/detail/index',
        { petId: petId.value },
      ),
    }),
  })

  async function loadPet({ silent = false } = {}) {
    if (!petId.value) return
    const shouldShowLoading = !silent || !pet.value
    if (shouldShowLoading) isLoading.value = true
    errorMessage.value = ''
    try {
      pet.value = await fetchPetDetail(petId.value)
      await loadPopularity({ silent })
    } catch {
      if (!pet.value) errorMessage.value = '个宠空间暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function previewPhoto({ photo, index }) {
    if (!canViewWall.value) return
    const photos = pet.value?.photos || []
    const currentPhoto =
      photo ||
      photos.find(item => item.id === wall.value.singlePhotoId) ||
      photos[index]
    if (!currentPhoto?.url) return
    uni.previewImage({
      current: currentPhoto.url,
      urls: photos.map(item => item.url),
    })
  }

  function openWall() {
    if (!isOwner.value) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/wall/index?petId=${petId.value}`,
    })
  }

  function openRanking() {
    if (!hasWeeklyRank.value) return
    const category = encodeURIComponent(
      weeklyRank.value.categoryL1Id ||
      pet.value?.category?.firstLevel?.id ||
      'all',
    )
    uni.$router.navigateTo({
      url: `/packages/community/pages/ranking/index?period=week&category=${category}`,
    })
  }

  function openEntry(path) {
    uni.$router.navigateTo({ url: path })
  }

  function openShareCard() {
    uni.$router.navigateTo({
      url: `/packages/pet/pages/card/index?petId=${petId.value}`,
    })
  }

  function openEdit() {
    if (!isOwner.value) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/edit/index?petId=${petId.value}`,
    })
  }

  function openDeleteConfirm() {
    if (!isOwner.value) return
    deleteError.value = ''
    isDeleteModalVisible.value = true
  }

  function leaveDeletedPet() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }
    uni.$router.switchTab({ url: '/pages/mine/index' })
  }

  async function confirmDelete() {
    if (isDeleting.value || !isOwner.value) return
    if (!(await requireAuthentication())) return

    isDeleting.value = true
    deleteError.value = ''
    try {
      await deletePet(petId.value)
      isDeleteModalVisible.value = false
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('个宠空间已删除')
      setTimeout(leaveDeletedPet, 300)
    } catch (error) {
      deleteError.value =
        error?.message || '删除没有成功，请稍后再试。'
    } finally {
      isDeleting.value = false
    }
  }
  onLoad(options => {
    petId.value = options.petId || ''
    loadPet()
  })

  onShow(() => {
    if (pet.value) loadPet({ silent: true })
  })

  return {
    pet,
    popularity,
    isLoading,
    isPopularityLoading,
    isLikeSubmitting,
    errorMessage,
    popularityError,
    contentHeight,
    isOwner,
    isCarer,
    ownerName,
    categoryLabel,
    rankingCategoryLabel,
    genderLabel,
    genderIcon,
    genderColor,
    ageText,
    companionDays,
    publicNeuteredLabel,
    factsText,
    wall,
    canViewWall,
    weeklyRank,
    mbtiProfile,
    isMbtiSupported,
    hasWeeklyRank,
    isLiked,
    isDeleteModalVisible,
    isDeleting,
    deleteModalContent,
    entries,
    loadPet,
    loadPopularity,
    handleLike,
    previewPhoto,
    openWall,
    openRanking,
    openMbtiTest,
    openMbtiResult,
    openEntry,
    openShareCard,
    openEdit,
    openDeleteConfirm,
    confirmDelete,
  }
}
