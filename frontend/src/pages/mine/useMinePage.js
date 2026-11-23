import {
  computed,
  nextTick,
  onMounted,
  ref,
  watch,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { useTabPageLoading } from '@/composables/useTabPageLoading'
import {
  MINE_HOME_SHARE_DEFAULT,
  SHARE_CONFIG_KEYS,
} from '@/constants/share'
import { useUserStore } from '@/store'
import { fetchPets } from '@/service/pet'
import { formatCompactNumber } from '@/utils/format'

const ACCOUNT_ENTRIES = [
  {
    label: '我的帖子',
    description: '日常照片与记录',
    icon: 'card-record',
    path: '/packages/profile/pages/posts/index',
  },
  {
    label: '我的投票',
    description: '发起和参与的问题',
    icon: 'vote',
    path: '/packages/profile/pages/votes/index',
  },
  {
    label: '健康管理',
    description: '疫苗、驱虫与洗护等记录',
    icon: 'vaccine',
    path: '/packages/pet/pages/care/index',
    requiresPet: true,
  },
  {
    label: '消息',
    description: '互动与照顾提醒',
    icon: 'message',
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
  const { isPageLoading, finishPageLoading } = useTabPageLoading()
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
  let petsLoadPromise = null

  usePageShare({
    apiKey: SHARE_CONFIG_KEYS.MINE_HOME,
    defaultConfig: MINE_HOME_SHARE_DEFAULT,
  })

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
  const profileGenderIcon = computed(() => {
    if (!profile.value?.isGenderVisible) return ''
    const gender = Number(profile.value.gender)
    if (gender === 1) return 'human-male'
    if (gender === 2) return 'human-female'
    return ''
  })
  const profileGenderColor = computed(() =>
    Number(profile.value?.gender) === 1
      ? 'var(--pm-color-male)'
      : 'var(--pm-color-female)',
  )
  const profileGenderLabel = computed(() =>
    Number(profile.value?.gender) === 1 ? '男生' : '女生',
  )

  const stats = computed(() => {
    if (!isLoggedIn.value) {
      return [
        { label: '发布内容', value: '—' },
        { label: '累计获赞', value: '—' },
        { label: '获得喜爱', value: '—' },
        { label: '我的粉丝', value: '—' },
      ]
    }

    const profileStats = profile.value?.stats || {}
    const contentCount =
      (Number(profileStats.postCount) || 0)
      + (Number(profileStats.createdVoteCount) || 0)

    return [
      {
        label: '发布内容',
        value: formatCompactNumber(contentCount),
      },
      {
        label: '累计获赞',
        value: formatCompactNumber(profileStats.likeCount || 0),
      },
      {
        label: '获得喜爱',
        value: formatCompactNumber(profileStats.petLikeCount || 0),
      },
      {
        label: '我的粉丝',
        value: formatCompactNumber(profileStats.followerCount || 0),
      },
    ]
  })

  const canAddPet = computed(
    () => isLoggedIn.value && pets.value.length < 3,
  )

  async function loadPetsOnce() {
    if (!userStore.sessionReady) await userStore.bootstrapSession()
    if (!isLoggedIn.value) {
      pets.value = []
      hasLoadedPets.value = false
      return
    }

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

  function loadPets() {
    if (petsLoadPromise) return petsLoadPromise
    petsLoadPromise = loadPetsOnce().finally(() => {
      petsLoadPromise = null
    })
    return petsLoadPromise
  }

  function openLogin() {
    userStore.openLogin()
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

  async function openEntry(entry) {
    if (!entry.requiresPet) {
      uni.$router.navigateTo({ url: entry.path })
      return
    }
    if (!(await userStore.waitForAuthentication())) return

    let firstPet = pets.value.find(pet => pet.myRole === 'admin')
    if (!firstPet) {
      try {
        pets.value = await fetchPets()
        hasLoadedPets.value = true
        firstPet = pets.value.find(pet => pet.myRole === 'admin')
      } catch {
        uni.$showToast('宠物列表暂时没有加载出来')
        return
      }
    }
    if (!firstPet) {
      uni.$showToast(
        pets.value.length ? '当前没有可管理的宠物' : '请先添加宠物伙伴',
      )
      return
    }
    uni.$router.navigateTo({
      url: `${entry.path}?petId=${firstPet.id}`,
    })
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

  onMounted(async () => {
    await Promise.all([
      userStore.bootstrapSession(),
      loadPets(),
    ])
    await nextTick()
    await finishPageLoading()
  })

  onShow(() => {
    if (!userStore.sessionReady) return
    loadPets()
    if (isLoggedIn.value) userStore.refreshProfile()
  })

  return {
    profile,
    isLoggedIn,
    authStatus,
    isPageLoading,
    pets,
    isPetsLoading,
    petLoadError,
    hasLoadedPets,
    contentHeight,
    contentTopInset,
    displayName,
    profileGenderIcon,
    profileGenderColor,
    profileGenderLabel,
    stats,
    canAddPet,
    accountEntries: ACCOUNT_ENTRIES,
    loadPets,
    openLogin,
    openPet,
    openCreatePet,
    openProfileEdit,
    openEntry,
    openPublicProfile,
  }
}
