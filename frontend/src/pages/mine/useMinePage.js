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
    description: '每一张照片，都是日常',
    icon: 'posts',
    path: '/packages/profile/pages/posts/index',
  },
  {
    label: '我的投票',
    description: '发起的问题与参与的选择',
    icon: 'vote',
    path: '/packages/profile/pages/votes/index',
  },
  {
    label: '消息',
    description: '互动和照顾提醒，都在这里',
    icon: 'bell',
    path: '/packages/message/pages/index/index',
  },
  {
    label: '设置',
    description: '账号、缓存与登录状态',
    icon: 'menu',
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

  const contentHeight = computed(
    () =>
      `calc(100vh - ${totalHeight}px - var(--pm-tabbar-height) - env(safe-area-inset-bottom))`,
  )

  const displayName = computed(() => {
    if (isLoggedIn.value) {
      return profile.value?.nickname || 'pets-me新用户'
    }
    return authStatus.value === 'unknown'
      ? '正在认识你'
      : '你好，宠物主人'
  })

  const profileDescription = computed(() => {
    if (authStatus.value === 'unknown') {
      return '正在确认登录状态，请稍等一下。'
    }
    if (isLoggedIn.value) {
      return '和它们一起，把日子过得柔软一点。'
    }
    return '登录后添加宠物，开始属于你们的成长记录。'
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

  function genderLabel(gender) {
    if (gender === 'male') return '男孩'
    if (gender === 'female') return '女孩'
    return '未知'
  }

  function speciesLabel(species) {
    return (
      {
        cat: '猫猫',
        dog: '狗狗',
        rabbit: '兔兔',
        bird: '鸟类',
        other: '其他',
      }[species] || '其他'
    )
  }

  function petMeta(pet) {
    return [
      speciesLabel(pet.species),
      calculateAgeText(pet.birthday),
      genderLabel(pet.gender),
    ]
      .filter(Boolean)
      .join(' · ')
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
    displayName,
    profileDescription,
    stats,
    canAddPet,
    accountEntries: ACCOUNT_ENTRIES,
    loadPets,
    openLogin,
    petMeta,
    openPet,
    openCreatePet,
    openEntry,
    openPublicProfile,
  }
}
