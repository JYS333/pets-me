import {
  computed,
  ref,
  watch,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { useUserStore } from '@/store'
import { fetchPets } from '@/service/pet'
import { calculateAgeText, formatCompactNumber } from '@/utils/format'

const ACCOUNT_ENTRIES = [
  {
    label: '我的帖子',
    description: '日常照片与记录',
    icon: 'posts',
    path: '/packages/profile/pages/posts/index',
  },
  {
    label: '我的投票',
    description: '发起和参与的问题',
    icon: 'vote',
    path: '/packages/profile/pages/votes/index',
  },
  {
    label: '消息',
    description: '互动与照顾提醒',
    icon: 'bell',
    path: '/packages/message/pages/index/index',
  },
  {
    label: '设置',
    description: '账号与应用设置',
    icon: 'setting',
    path: '/packages/profile/pages/settings/index',
  },
]

export function useMinePage() {
  const userStore = useUserStore()
  const {
    authStatus,
    isLoggedIn,
    profile,
  } = storeToRefs(userStore)
  const { totalHeight } = useNavbar()
  const pets = ref([])
  const isPetsLoading = ref(false)
  const petLoadError = ref('')
  const hasLoadedPets = ref(false)

  const contentHeight = computed(() => '100vh')
  const contentTopInset = computed(() => `${totalHeight - 16}rpx`)

  const displayName = computed(() => {
    if (isLoggedIn.value) {
      return profile.value?.nickname || '新用户'
    }
    return authStatus.value === 'unknown'
      ? '正在认识你'
      : '你好，宠物主人'
  })

  const stats = computed(() => {
    if (!isLoggedIn.value) {
      return [
        { label: '动态', value: '—' },
        { label: '获赞', value: '—' },
        { label: '投票', value: '—' },
      ]
    }

    return [
      {
        label: '动态',
        value: formatCompactNumber(profile.value?.stats?.postCount || 0),
      },
      {
        label: '获赞',
        value: formatCompactNumber(profile.value?.stats?.likeCount || 0),
      },
      {
        label: '投票',
        value: formatCompactNumber(profile.value?.stats?.createdVoteCount || 0),
      },
    ]
  })

  const canAddPet = computed(
    () => isLoggedIn.value && pets.value.length < 3,
  )

  async function loadPets() {
    if (!isLoggedIn.value || isPetsLoading.value) return
    isPetsLoading.value = true
    petLoadError.value = ''

    try {
      pets.value = await fetchPets()
      hasLoadedPets.value = true
    } catch {
      petLoadError.value = '宠物列表暂时没有加载出来。'
    } finally {
      isPetsLoading.value = false
    }
  }

  function openLogin() {
    userStore.openLogin()
  }

  function petGenderLabel(gender) {
    if (gender === 'male') return '男孩'
    if (gender === 'female') return '女孩'
    return '未知'
  }

  function petGenderIcon(gender) {
    if (gender === 'male') return 'pets-male'
    if (gender === 'female') return 'pets-female'
    return 'paw'
  }

  function petGenderColor(gender) {
    if (gender === 'male') return 'var(--pm-color-male)'
    if (gender === 'female') return 'var(--pm-color-female)'
    return 'var(--pm-color-text-muted)'
  }

  function petAge(pet) {
    return calculateAgeText(pet.birthday)
  }

  function openPet(pet) {
    uni.$router.navigateTo({
      url: `/packages/pet/pages/detail/index?petId=${pet.id}`,
    })
  }

  async function openCreatePet() {
    if (!(await userStore.waitForAuthentication())) return
    uni.$router.navigateTo({
      url: '/packages/pet/pages/edit/index',
    })
  }

  function openProfileEdit() {
    uni.$router.navigateTo({
      url: '/packages/profile/pages/edit/index',
    })
  }

  function openEntry(path) {
    uni.$router.navigateTo({ url: path })
  }

  function openPublicProfile() {
    if (!profile.value?.id) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${profile.value.id}`,
    })
  }

  watch(isLoggedIn, loggedIn => {
    if (!loggedIn) {
      pets.value = []
      hasLoadedPets.value = false
      petLoadError.value = ''
      return
    }
    loadPets()
  })

  onShow(loadPets)

  return {
    profile,
    isLoggedIn,
    authStatus,
    pets,
    isPetsLoading,
    petLoadError,
    hasLoadedPets,
    contentHeight,
    contentTopInset,
    displayName,
    stats,
    canAddPet,
    accountEntries: ACCOUNT_ENTRIES,
    loadPets,
    openLogin,
    petAge,
    petGenderIcon,
    petGenderColor,
    petGenderLabel,
    openPet,
    openCreatePet,
    openProfileEdit,
    openEntry,
    openPublicProfile,
  }
}
