import {
  computed,
  onBeforeUnmount,
  ref,
  watch,
} from 'vue'
import { APP_EVENTS } from '@/constants'
import { bindPetMember } from '@/service/pet'
import { searchUsers } from '@/service/profile'

const SEARCH_DELAY = 300

export function useCoCareUserPicker({
  petId,
  overview,
  currentUserId,
  onBound,
}) {
  const pickerVisible = ref(false)
  const query = ref('')
  const users = ref([])
  const selectedUserId = ref('')
  const isSearching = ref(false)
  const isBinding = ref(false)
  const errorMessage = ref('')
  let searchTimer = null
  let searchSequence = 0

  const memberIds = computed(
    () => new Set((overview.value?.members || []).map(member => member.id)),
  )
  const selectedUser = computed(
    () => users.value.find(user => user.id === selectedUserId.value) || null,
  )
  const canSubmit = computed(
    () =>
      Boolean(selectedUser.value) &&
      isSelectable(selectedUser.value) &&
      !isBinding.value,
  )

  function isSelectable(user) {
    return (
      Boolean(user?.id) &&
      user.id !== currentUserId.value &&
      !memberIds.value.has(user.id)
    )
  }

  function userStatus(user) {
    if (user.id === currentUserId.value) return '当前'
    if (memberIds.value.has(user.id)) return '已是副养护人'
    return ''
  }

  function resetPicker({ close = false } = {}) {
    searchSequence += 1
    clearTimeout(searchTimer)
    query.value = ''
    users.value = []
    selectedUserId.value = ''
    isSearching.value = false
    isBinding.value = false
    errorMessage.value = ''
    if (close) pickerVisible.value = false
  }

  function openPicker() {
    resetPicker()
    pickerVisible.value = true
  }

  function closePicker() {
    if (isBinding.value) return
    resetPicker({ close: true })
  }

  async function runSearch(keyword) {
    const normalizedQuery = String(keyword || '').trim()
    if (!normalizedQuery) {
      users.value = []
      selectedUserId.value = ''
      errorMessage.value = ''
      isSearching.value = false
      return
    }

    const sequence = ++searchSequence
    isSearching.value = true
    errorMessage.value = ''
    selectedUserId.value = ''
    try {
      const response = await searchUsers({
        query: normalizedQuery,
        page: 1,
        pageSize: 20,
      })
      if (sequence !== searchSequence) return
      users.value = response.list
    } catch (error) {
      if (sequence !== searchSequence) return
      users.value = []
      errorMessage.value = error?.message || '用户搜索失败，请重试'
    } finally {
      if (sequence === searchSequence) isSearching.value = false
    }
  }

  function retrySearch() {
    runSearch(query.value)
  }

  function submitSearch() {
    clearTimeout(searchTimer)
    runSearch(query.value)
  }

  function selectUser(user) {
    if (isBinding.value || !isSelectable(user)) return
    selectedUserId.value =
      selectedUserId.value === user.id ? '' : user.id
  }

  function openProfile(user) {
    if (!user?.id) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${user.id}`,
    })
  }

  async function confirmSelection() {
    if (!canSubmit.value) return
    const user = selectedUser.value
    isBinding.value = true
    errorMessage.value = ''
    try {
      const updatedOverview = await bindPetMember(petId.value, user.id)
      onBound(updatedOverview)
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(`已邀请${user.nickname}为副养护人`)
      resetPicker({ close: true })
    } catch (error) {
      errorMessage.value = error?.message || '邀请没有完成，请重试'
    } finally {
      isBinding.value = false
    }
  }

  watch(query, keyword => {
    clearTimeout(searchTimer)
    selectedUserId.value = ''
    if (!String(keyword || '').trim()) {
      runSearch('')
      return
    }
    searchTimer = setTimeout(() => runSearch(keyword), SEARCH_DELAY)
  })

  onBeforeUnmount(() => {
    clearTimeout(searchTimer)
    searchSequence += 1
  })

  return {
    pickerVisible,
    query,
    users,
    selectedUserId,
    selectedUser,
    isSearching,
    isBinding,
    errorMessage,
    canSubmit,
    isSelectable,
    userStatus,
    openPicker,
    closePicker,
    retrySearch,
    submitSearch,
    selectUser,
    openProfile,
    confirmSelection,
  }
}
