import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { storeToRefs } from 'pinia'
import { useContentDeletion } from '@/composables/useContentDeletion'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { useUserStore } from '@/store'
import { fetchPublicProfile } from '@/service/profile'
import { createSharePath } from '@/utils/share'

export function usePublicProfilePage() {
  const { profile: currentUser } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const userId = ref('')
  const person = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const activeContentType = ref('posts')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const navbarTitle = computed(() =>
    person.value?.nickname ? `${person.value.nickname}的主页` : '个人主页',
  )
  const isSelf = computed(
    () => Boolean(person.value) && currentUser.value?.id === person.value.id,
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

  usePageShare(() => ({
    title: person.value?.nickname
      ? `${person.value.nickname}的 Pets Me 主页`
      : 'Pets Me 宠物主人主页',
    path: createSharePath(
      '/packages/profile/pages/user/index',
      { userId: userId.value },
    ),
    imageUrl: person.value?.avatarUrl || '',
  }))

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
    loadProfile()
  })

  onShow(() => {
    uni.showShareMenu?.({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline'],
    })
    if (person.value) loadProfile({ silent: true })
  })

  return {
    person,
    isSelf,
    isLoading,
    errorMessage,
    activeContentType,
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
