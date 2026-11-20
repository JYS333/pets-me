import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { storeToRefs } from 'pinia'
import { useContentDeletion } from '@/composables/useContentDeletion'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { useUserStore } from '@/store'
import { fetchPublicProfile } from '@/service/profile'
import { bindPetMember, fetchPetMembers } from '@/service/pet'
import { APP_EVENTS } from '@/constants'
import { createSharePath } from '@/utils/share'

export function usePublicProfilePage() {
  const userStore = useUserStore()
  const { profile: currentUser } = storeToRefs(userStore)
  const { totalHeight } = useNavbar()
  const userId = ref('')
  const person = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const activeContentType = ref('posts')
  const coCarePetId = ref('')
  const coCareOverview = ref(null)
  const coCareError = ref('')
  const isBindModalVisible = ref(false)
  const isBinding = ref(false)

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const navbarTitle = computed(() =>
    person.value?.nickname ? `${person.value.nickname}的主页` : '个人主页',
  )
  const isSelf = computed(
    () => Boolean(person.value) && currentUser.value?.id === person.value.id,
  )
  const canBindCoCare = computed(() => {
    const overview = coCareOverview.value
    if (!overview || !person.value || overview.myRole !== 'admin') {
      return false
    }
    return (
      person.value.id !== currentUser.value?.id &&
      !overview.members.some(member => member.id === person.value.id) &&
      overview.members.length < overview.memberLimit
    )
  })
  const bindButtonLabel = computed(() => {
    const overview = coCareOverview.value
    if (coCareError.value) return '共同养护信息不可用'
    if (!overview || !person.value) return '共同养护信息加载中'
    if (overview.myRole !== 'admin') return '仅主养护人可邀请副养护人'
    if (person.value.id === currentUser.value?.id) return '这是你的账号'
    if (overview.members.some(member => member.id === person.value.id)) {
      return `已是${overview.pet.name}的副养护人`
    }
    if (overview.members.length >= overview.memberLimit) {
      return '副养护人名额已满'
    }
    return `邀请为${overview.pet.name}的副养护人`
  })
  const bindModalContent = computed(() =>
    coCareError.value ||
    '确认后将立即加入共同养护，可查看这只宠物的全部时间线。双方的帖子、投票和个人资料仍保持独立。',
  )
  const postCount = computed(
    () =>
      Number(
        person.value?.stats?.postCount ??
          person.value?.posts?.length,
      ) || 0,
  )
  const partnerCount = computed(
    () => Number(person.value?.stats?.followerCount) || 0,
  )
  const genderIcon = computed(() => {
    if (
      !person.value?.isGenderVisible ||
      ![1, 2].includes(Number(person.value?.gender))
    ) {
      return ''
    }
    return Number(person.value.gender) === 1
      ? 'human-male'
      : 'human-female'
  })
  const genderColor = computed(() =>
    Number(person.value?.gender) === 1
      ? 'var(--pm-color-male)'
      : 'var(--pm-color-primary)',
  )
  const genderLabel = computed(() =>
    Number(person.value?.gender) === 1 ? '男生' : '女生',
  )
  const contentTabs = computed(() => [
    {
      label: '帖子',
      value: 'posts',
      count: person.value?.posts.length || 0,
      tone: 'primary',
    },
    {
      label: '投票',
      value: 'votes',
      count: person.value?.votes.length || 0,
      tone: 'secondary',
    },
  ])
  const {
    isDeleteModalVisible,
    isDeleting,
    deleteModalTitle,
    deleteModalContent,
    handlePostLongPress,
    handleVoteLongPress,
    shouldIgnoreTap,
    confirmDelete,
    resetDeleteState,
  } = useContentDeletion({
    canDelete: () => isSelf.value,
    removePost(postItem) {
      const index =
        person.value?.posts?.findIndex(item => item.id === postItem.id) ?? -1
      if (index >= 0) person.value.posts.splice(index, 1)
      if (person.value?.stats && person.value.stats.postCount > 0) {
        person.value.stats.postCount -= 1
      }
    },
    removeVote(voteItem) {
      const index =
        person.value?.votes?.findIndex(item => item.id === voteItem.id) ?? -1
      if (index >= 0) person.value.votes.splice(index, 1)
    },
  })

  const { isShareEnabled } = usePageShare({
    isEnabled: () => Boolean(person.value?.id && userId.value),
    getConfig: () => ({
      title: person.value?.nickname
        ? `${person.value.nickname}的 Pets Me 主页`
        : '',
      imageUrl: person.value?.avatarUrl || '',
      link: createSharePath(
        '/packages/profile/pages/user/index',
        { userId: userId.value },
      ),
    }),
  })

  async function loadProfile({ silent = false } = {}) {
    if (!userId.value) {
      errorMessage.value = '缺少用户信息。'
      isLoading.value = false
      return
    }

    const shouldShowLoading = !silent || !person.value
    if (shouldShowLoading) isLoading.value = true
    errorMessage.value = ''
    try {
      person.value = await fetchPublicProfile(userId.value)
    } catch {
      if (shouldShowLoading) {
        errorMessage.value = '用户主页暂时没有加载出来。'
      }
    } finally {
      if (shouldShowLoading) isLoading.value = false
    }
  }

  async function loadCoCareContext({ silent = false } = {}) {
    if (!coCarePetId.value) return
    if (!silent) coCareError.value = ''
    try {
      coCareOverview.value = await fetchPetMembers(coCarePetId.value)
    } catch (error) {
      coCareOverview.value = null
      coCareError.value = error?.message || '共同养护信息加载失败'
    }
  }

  function openBindConfirm() {
    if (!canBindCoCare.value || isBinding.value) return
    coCareError.value = ''
    isBindModalVisible.value = true
  }

  async function confirmBind() {
    if (!canBindCoCare.value || isBinding.value) return
    if (!(await userStore.waitForAuthentication())) return
    isBinding.value = true
    coCareError.value = ''
    try {
      coCareOverview.value = await bindPetMember(
        coCarePetId.value,
        person.value.id,
      )
      isBindModalVisible.value = false
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(`${person.value.nickname}已加入共同养护`)
      const pages = getCurrentPages()
      setTimeout(() => {
        if (pages.length > 2) {
          uni.$router.navigateBack({ delta: 2 })
          return
        }
        uni.$router.redirectTo({
          url: `/packages/pet/pages/co-care/index?petId=${coCarePetId.value}`,
        })
      }, 250)
    } catch (error) {
      coCareError.value = error?.message || '绑定没有完成，请重试'
    } finally {
      isBinding.value = false
    }
  }

  function openPet(pet) {
    uni.$router.navigateTo({
      url: `/packages/pet/pages/detail/index?petId=${pet.id}`,
    })
  }

  function openProfileEdit() {
    if (!isSelf.value) return
    uni.$router.navigateTo({
      url: '/packages/profile/pages/edit/index',
    })
  }

  function openPost(postItem) {
    if (shouldIgnoreTap()) return
    uni.$router.navigateTo({
      url: `/packages/community/pages/post-detail/index?postId=${postItem.id}`,
    })
  }

  function openVote(voteItem) {
    if (shouldIgnoreTap()) return
    uni.$router.navigateTo({
      url: `/packages/community/pages/vote-detail/index?voteId=${voteItem.id}`,
    })
  }

  onLoad(options => {
    userId.value = options.userId || currentUser.value?.id || ''
    coCarePetId.value = options.coCarePetId || ''
    loadProfile()
    loadCoCareContext()
  })

  onShow(() => {
    if (person.value) {
      loadProfile({ silent: true })
      loadCoCareContext({ silent: true })
    }
  })

  return {
    person,
    isSelf,
    isShareEnabled,
    isLoading,
    errorMessage,
    activeContentType,
    coCarePetId,
    coCareOverview,
    coCareError,
    isBindModalVisible,
    isBinding,
    canBindCoCare,
    bindButtonLabel,
    bindModalContent,
    isDeleteModalVisible,
    isDeleting,
    deleteModalTitle,
    deleteModalContent,
    contentHeight,
    navbarTitle,
    postCount,
    partnerCount,
    genderIcon,
    genderColor,
    genderLabel,
    contentTabs,
    loadProfile,
    loadCoCareContext,
    openBindConfirm,
    confirmBind,
    openProfileEdit,
    openPet,
    openPost,
    openVote,
    handlePostLongPress,
    handleVoteLongPress,
    confirmDelete,
    resetDeleteState,
  }
}
