import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { storeToRefs } from 'pinia'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { useUserStore } from '@/store'
import { fetchPublicProfile } from '@/service/profile'
import { getPetSpeciesLabel } from '@/constants/pet'
import {
  formatCompactNumber,
  formatDate,
} from '@/utils/format'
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

  async function loadProfile() {
    if (!userId.value) {
      errorMessage.value = '缺少用户信息。'
      isLoading.value = false
      return
    }

    isLoading.value = true
    errorMessage.value = ''
    try {
      person.value = await fetchPublicProfile(userId.value)
    } catch {
      errorMessage.value = '用户主页暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function speciesLabel(species) {
    return getPetSpeciesLabel(species)
  }

  function openPet(pet) {
    uni.$router.navigateTo({
      url: `/packages/pet/pages/detail/index?petId=${pet.id}`,
    })
  }

  function openPost(postItem) {
    uni.$router.navigateTo({
      url: `/packages/community/pages/post-detail/index?postId=${postItem.id}`,
    })
  }

  function openVote(voteItem) {
    uni.$router.navigateTo({
      url: `/packages/community/pages/vote-detail/index?voteId=${voteItem.id}`,
    })
  }

  function openMyContent() {
    uni.$router.navigateTo({
      url: '/packages/profile/pages/posts/index',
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
  })

  return {
    person,
    isLoading,
    errorMessage,
    activeContentType,
    contentHeight,
    navbarTitle,
    isSelf,
    contentTabs,
    loadProfile,
    speciesLabel,
    openPet,
    openPost,
    openVote,
    openMyContent,
    formatCompactNumber,
    formatDate,
  }
}
