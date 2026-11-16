import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad, onShow } from '@dcloudio/uni-app'
import {
  createDefaultWall,
  getPetWallLayout,
} from '@/components/business/pet-photo-wall/layouts'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { APP_EVENTS } from '@/constants'
import {
  deletePet,
  fetchPetDetail,
  fetchPetPopularity,
  togglePetLike,
} from '@/service/pet'
import { useUserStore } from '@/store'
import {
  calculateAgeText,
  calculateCompanionDays,
} from '@/utils/format'
import { createSharePath } from '@/utils/share'
import { usePetMbtiEntry } from './usePetMbtiEntry'
import { createPetDetailEntries } from './petDetailEntries'

export function usePetDetail() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const popularity = ref(null)
  const isLoading = ref(true)
  const isPopularityLoading = ref(true)
  const isLikeSubmitting = ref(false)
  const isDeleteModalVisible = ref(false)
  const isDeleting = ref(false)
  const deleteError = ref('')
  const errorMessage = ref('')
  const popularityError = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const isOwner = computed(
    () =>
      Boolean(pet.value?.ownerId) &&
      pet.value.ownerId === profile.value?.id,
  )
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
  const wall = computed(
    () => pet.value?.wall || createDefaultWall(pet.value?.photos || []),
  )
  const wallLayout = computed(() => getPetWallLayout(wall.value.layoutId))
  const weeklyRank = computed(() => popularity.value?.weeklyRank)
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
  const hasWeeklyRank = computed(
    () => weeklyRank.value?.isRanked === true && Number(weeklyRank.value?.rank) > 0,
  )
  const isLiked = computed(() => Boolean(popularity.value?.like?.isLiked))
  const entries = computed(() => createPetDetailEntries(petId.value))

  usePageShare(() => ({
    title: `${pet.value?.name || '我的宠物'}的 Pets Me 个宠空间`,
    path: createSharePath(
      '/packages/pet/pages/detail/index',
      { petId: petId.value },
    ),
    imageUrl: pet.value?.avatarUrl || '',
  }))

  async function loadPopularity({ silent = false } = {}) {
    const shouldShowLoading = !silent || !popularity.value
    if (shouldShowLoading) isPopularityLoading.value = true
    popularityError.value = ''
    try {
      popularity.value = await fetchPetPopularity(petId.value)
    } catch {
      if (shouldShowLoading) popularity.value = null
      if (shouldShowLoading) popularityError.value = '获赞统计暂时没有加载出来。'
    } finally {
      isPopularityLoading.value = false
    }
  }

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

  async function handleLike() {
    if (isLikeSubmitting.value || !popularity.value?.like) return
    if (!(await requireAuthentication())) return

    const previous = popularity.value.like.isLiked
    popularity.value.like.isLiked = !previous
    isLikeSubmitting.value = true
    try {
      const result = await togglePetLike(petId.value, !previous)
      popularity.value.like.isLiked = Boolean(result.isLiked)
      uni.$showToast(result.isLiked ? '已经喜欢它了' : '已取消点赞')
    } catch (error) {
      popularity.value.like.isLiked = previous
      uni.$showToast(error?.message || '点赞失败，请稍后重试')
    } finally {
      isLikeSubmitting.value = false
    }
  }

  function previewPhoto({ photo, index }) {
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
      weeklyRank.value.categoryL1Id,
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
    uni.showShareMenu?.({
      withShareTicket: true, menus: ['shareAppMessage', 'shareTimeline'],
    })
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
    ownerName,
    categoryLabel,
    rankingCategoryLabel,
    genderLabel,
    genderIcon,
    genderColor,
    ageText,
    companionDays,
    wall,
    wallLayout,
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
