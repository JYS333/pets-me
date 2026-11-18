import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { useUserStore } from '@/store'
import { calculateAgeText } from '@/utils/format'
import {
  fetchPetMembers,
  leavePetCoCare,
  removePetMember,
} from '@/service/pet'

export function useCoCarePage() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const overview = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const hasLoaded = ref(false)
  const memberMenuVisible = ref(false)
  const activeMember = ref(null)
  const removeModalVisible = ref(false)
  const leaveModalVisible = ref(false)
  const isSubmitting = ref(false)
  const actionError = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const isAdmin = computed(() => overview.value?.myRole === 'admin')
  const isMember = computed(() => overview.value?.myRole === 'member')
  const currentUserId = computed(() => profile.value?.id || '')
  const members = computed(() => overview.value?.members || [])
  const petAge = computed(
    () => calculateAgeText(overview.value?.pet?.birthday) || '年龄待补充',
  )
  const petGenderLabel = computed(() => {
    if (overview.value?.pet?.gender === 'male') return '男孩'
    if (overview.value?.pet?.gender === 'female') return '女孩'
    return '性别待补充'
  })
  const petGenderIcon = computed(() => {
    if (overview.value?.pet?.gender === 'male') return 'pets-male'
    if (overview.value?.pet?.gender === 'female') return 'pets-female'
    return ''
  })
  const petGenderColor = computed(() => {
    if (overview.value?.pet?.gender === 'male') {
      return 'var(--pm-color-male)'
    }
    if (overview.value?.pet?.gender === 'female') {
      return 'var(--pm-color-female)'
    }
    return 'var(--pm-color-text-muted)'
  })
  const isFull = computed(
    () =>
      Boolean(overview.value) &&
      members.value.length >= overview.value.memberLimit,
  )
  const canInvite = computed(() => isAdmin.value && !isFull.value)
  const memberMenuActions = computed(() => [
    {
      label: '查看公开主页',
      value: 'profile',
      icon: 'profile',
    },
    {
      label: '移除副养护人',
      value: 'remove',
      icon: 'delete',
      danger: true,
    },
  ])
  const removeModalContent = computed(() =>
    actionError.value ||
    `移除后，${activeMember.value?.nickname || '对方'}将失去这只宠物的养护权限。历史记录和署名仍保留。`,
  )
  const leaveModalContent = computed(() =>
    actionError.value ||
    '退出后将失去这只宠物的养护权限。已经写下的记录和署名仍会保留。',
  )

  async function loadOverview({ silent = false } = {}) {
    if (!petId.value) return
    if (!silent) isLoading.value = true
    errorMessage.value = ''
    try {
      overview.value = await fetchPetMembers(petId.value)
      hasLoaded.value = true
    } catch (error) {
      if (!hasLoaded.value) overview.value = null
      errorMessage.value =
        error?.message || '共同养护信息暂时没有加载出来'
    } finally {
      isLoading.value = false
    }
  }

  function openProfile(person) {
    if (!person?.id) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${person.id}`,
    })
  }

  function openMemberMenu(member) {
    if (!isAdmin.value) return
    activeMember.value = member
    actionError.value = ''
    memberMenuVisible.value = true
  }

  function selectMemberMenu(action) {
    if (action.value === 'profile') {
      openProfile(activeMember.value)
      return
    }
    if (action.value === 'remove') {
      actionError.value = ''
      removeModalVisible.value = true
    }
  }

  async function confirmRemove() {
    if (isSubmitting.value || !activeMember.value) return
    isSubmitting.value = true
    actionError.value = ''
    try {
      overview.value = await removePetMember(
        petId.value,
        activeMember.value.id,
      )
      removeModalVisible.value = false
      activeMember.value = null
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('副养护人已移除')
    } catch (error) {
      actionError.value = error?.message || '移除没有完成，请重试'
    } finally {
      isSubmitting.value = false
    }
  }

  function openLeave() {
    if (!isMember.value) return
    actionError.value = ''
    leaveModalVisible.value = true
  }

  async function confirmLeave() {
    if (isSubmitting.value) return
    isSubmitting.value = true
    actionError.value = ''
    try {
      await leavePetCoCare(petId.value)
      leaveModalVisible.value = false
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('已退出共同养护')
      setTimeout(() => {
        const pages = getCurrentPages()
        if (pages.length > 1) {
          uni.$router.navigateBack()
        } else {
          uni.$router.switchTab({ url: '/pages/mine/index' })
        }
      }, 250)
    } catch (error) {
      actionError.value = error?.message || '退出没有完成，请重试'
    } finally {
      isSubmitting.value = false
    }
  }

  onLoad(options => {
    petId.value = options.petId || ''
  })

  onShow(() => {
    if (!petId.value) {
      errorMessage.value = '缺少宠物信息，请返回后重试'
      isLoading.value = false
      return
    }
    loadOverview({ silent: hasLoaded.value })
  })

  return {
    petId,
    overview,
    isLoading,
    errorMessage,
    contentHeight,
    isAdmin,
    isMember,
    currentUserId,
    members,
    petAge,
    petGenderLabel,
    petGenderIcon,
    petGenderColor,
    isFull,
    canInvite,
    memberMenuVisible,
    activeMember,
    memberMenuActions,
    removeModalVisible,
    leaveModalVisible,
    isSubmitting,
    removeModalContent,
    leaveModalContent,
    loadOverview,
    openProfile,
    openMemberMenu,
    selectMemberMenu,
    confirmRemove,
    openLeave,
    confirmLeave,
  }
}
