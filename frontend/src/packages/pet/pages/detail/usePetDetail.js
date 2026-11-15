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
import { getPetSpeciesLabel } from '@/constants/pet'
import {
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

export function usePetDetail() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const popularity = ref(null)
  const isLoading = ref(true)
  const isPopularityLoading = ref(true)
  const isLikeSubmitting = ref(false)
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
  const speciesLabel = computed(() => getPetSpeciesLabel(pet.value?.species))
  const genderLabel = computed(
    () =>
      ({
        male: '男孩',
        female: '女孩',
      })[pet.value?.gender] || '未知',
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
  const hasWeeklyRank = computed(() => Boolean(weeklyRank.value?.isRanked))
  const isLiked = computed(() => Boolean(popularity.value?.like?.isLiked))
  const entries = computed(() => [
    {
      label: '完整档案',
      icon: 'edit',
      description: '编辑品种、性格和趣味标签',
      path: `/packages/pet/pages/edit/index?petId=${petId.value}`,
    },
    {
      label: '疫苗驱虫',
      icon: 'vaccine',
      description: '查看健康记录与到期提醒',
      path: `/packages/pet/pages/care/index?petId=${petId.value}`,
    },
    {
      label: '成长时间轴',
      icon: 'posts',
      description: '按时间回看已记录的日常',
      path: `/packages/pet/pages/timeline/index?petId=${petId.value}`,
    },
    {
      label: '大事年表',
      icon: 'calendar',
      description: '留下值得记住的重要时刻',
      path: `/packages/pet/pages/milestones/index?petId=${petId.value}`,
    },
  ])

  usePageShare(() => ({
    title: `${pet.value?.name || '我的宠物'}的 Pets Me 个宠空间`,
    path: createSharePath(
      '/packages/pet/pages/detail/index',
      { petId: petId.value },
    ),
    imageUrl: pet.value?.avatarUrl || '',
  }))

  async function loadPopularity() {
    isPopularityLoading.value = true
    popularityError.value = ''
    try {
      popularity.value = await fetchPetPopularity(petId.value)
    } catch {
      popularity.value = null
      popularityError.value = '获赞统计暂时没有加载出来。'
    } finally {
      isPopularityLoading.value = false
    }
  }

  async function loadPet() {
    if (!petId.value) return
    isLoading.value = true
    errorMessage.value = ''
    try {
      pet.value = await fetchPetDetail(petId.value)
      await loadPopularity()
    } catch {
      errorMessage.value = '个宠空间暂时没有加载出来。'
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

  function openOwnerProfile() {
    const ownerId = pet.value?.owner?.id
    if (!ownerId) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${ownerId}`,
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
    const species = encodeURIComponent(weeklyRank.value.species)
    uni.$router.navigateTo({
      url: `/packages/community/pages/ranking/index?period=week&species=${species}`,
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

  onLoad(options => {
    petId.value = options.petId || ''
    loadPet()
  })

  onShow(() => {
    if (pet.value) loadPet()
    uni.showShareMenu?.({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline'],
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
    speciesLabel,
    genderLabel,
    ageText,
    companionDays,
    wall,
    wallLayout,
    weeklyRank,
    hasWeeklyRank,
    isLiked,
    entries,
    loadPet,
    loadPopularity,
    handleLike,
    previewPhoto,
    openOwnerProfile,
    openWall,
    openRanking,
    openEntry,
    openShareCard,
  }
}
