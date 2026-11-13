import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { useUserStore } from '@/store'
import { fetchPetDetail } from '@/service/pet'
import { calculateAgeText } from '@/utils/format'
import { createSharePath } from '@/utils/share'

export function usePetDetail() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}px)`,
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
  const speciesLabel = computed(
    () =>
      ({
        cat: '猫猫',
        dog: '狗狗',
        rabbit: '兔兔',
        bird: '鸟类',
        other: '其他',
      })[pet.value?.species] || '其他',
  )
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
  const wallPhotos = computed(() => {
    if (pet.value?.photos?.length) return pet.value.photos
    if (!pet.value?.avatarUrl) return []
    return [
      {
        id: 'cover-photo',
        url: pet.value.avatarUrl,
        width: 900,
        height: 1200,
      },
    ]
  })
  const coverPhotoId = computed(
    () =>
      wallPhotos.value.find(
        photo => photo.url === pet.value?.avatarUrl,
      )?.id || wallPhotos.value[0]?.id || '',
  )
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

  async function loadPet() {
    if (!petId.value) return
    isLoading.value = true
    errorMessage.value = ''
    try {
      pet.value = await fetchPetDetail(petId.value)
    } catch {
      errorMessage.value = '个宠空间暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function previewPhoto({ photo }) {
    uni.previewImage({
      current: photo.url,
      urls: wallPhotos.value.map(item => item.url),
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
    uni.$router.navigateTo({
      url: `/packages/pet/pages/wall/index?petId=${petId.value}`,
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
    isLoading,
    errorMessage,
    contentHeight,
    isOwner,
    ownerName,
    speciesLabel,
    genderLabel,
    ageText,
    wallPhotos,
    coverPhotoId,
    entries,
    loadPet,
    previewPhoto,
    openOwnerProfile,
    openWall,
    openEntry,
    openShareCard,
  }
}
