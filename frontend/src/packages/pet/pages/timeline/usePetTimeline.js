import { computed, nextTick, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { usePetAccess } from '@/composables/usePetAccess'
import { APP_EVENTS } from '@/constants'
import {
  deleteTimelineEvent,
  fetchPetDetail,
  fetchTimeline,
  updateTimelineVisibility,
} from '@/service/pet'
import {
  groupTimelineEvents,
  sortTimelineEvents,
} from './timelineModel'
import { useTimelineEditor } from './useTimelineEditor'
import { useTimelineSpacetime } from './useTimelineSpacetime'

const CARE_RECORD_PAGE = '/packages/pet/pages/care/index'

export function usePetTimeline() {
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const events = ref([])
  const visibility = ref('private')
  const isLoading = ref(true)
  const errorMessage = ref('')
  const isVisibilitySaving = ref(false)
  const detailEvent = ref(null)
  const isDetailVisible = ref(false)
  const deleteTarget = ref(null)
  const isDeleteModalVisible = ref(false)
  const isDeleting = ref(false)
  const deleteError = ref('')
  const focusedEventId = ref('')
  const hasLoaded = ref(false)
  const {
    isVisible: isSpacetimeVisible,
    group: spacetimeGroup,
    isLoading: isSpacetimeLoading,
    errorMessage: spacetimeError,
    open: openSpacetimeGroup,
    load: loadSpacetimeGroup,
    setVisible: setSpacetimeVisible,
  } = useTimelineSpacetime(petId)

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const {
    isAdmin: isOwner,
    isMember,
    isCarer,
    canManageTimelineEvent,
  } = usePetAccess(pet)
  const isPrivateForVisitor = computed(
    () => Boolean(pet.value) && !isCarer.value && visibility.value === 'private',
  )
  const sortedEvents = computed(() =>
    sortTimelineEvents(events.value),
  )
  const groups = computed(() => groupTimelineEvents(sortedEvents.value))
  const deleteModalContent = computed(
    () =>
      deleteError.value ||
      '删除后，这段文字和照片将无法恢复。',
  )
  const canManageDetailEvent = computed(() =>
    canManageTimelineEvent(detailEvent.value),
  )

  function getScrollTarget(eventId) {
    return `timeline-event-${eventId}`
  }

  function focusEvent(eventId) {
    focusedEventId.value = ''
    nextTick(() => {
      focusedEventId.value = getScrollTarget(eventId)
      setTimeout(() => {
        focusedEventId.value = ''
      }, 900)
    })
  }

  const {
    editorEvent,
    spacetimeSourceEvent,
    isEditorVisible,
    isSaving,
    saveError,
    openEditor,
    openSpacetimeEditor,
    setEditorVisible,
    saveEvent,
  } = useTimelineEditor({
    petId,
    events,
    isCarer,
    canManageTimelineEvent,
    loadData,
    focusEvent,
    beforeOpenSpacetimeEditor() {
      isDetailVisible.value = false
    },
    onSaved({ isUpdating, isAddingSpacetime }) {
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(
        isUpdating
          ? '这段日常已更新'
          : isAddingSpacetime
            ? '已加入错位时空'
            : '这段日常已经记下',
      )
    },
  })

  async function loadData(options = {}) {
    if (!petId.value) return
    const { silent = false } = options
    if (!silent) isLoading.value = true
    errorMessage.value = ''

    try {
      const [petDetail, timeline] = await Promise.all([
        fetchPetDetail(petId.value),
        fetchTimeline(petId.value),
      ])
      pet.value = petDetail
      events.value = timeline?.events || []
      visibility.value = timeline?.visibility || 'private'
      hasLoaded.value = true
    } catch {
      if (!hasLoaded.value) events.value = []
      errorMessage.value = '这条时间线暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function openDetail(event) {
    detailEvent.value = event
    isDetailVisible.value = true
  }

  async function editDetailEvent() {
    const target = detailEvent.value
    isDetailVisible.value = false
    await openEditor(target)
  }

  function manageSourceEvent() {
    isDetailVisible.value = false
    uni.$router.navigateTo({
      url: `${CARE_RECORD_PAGE}?petId=${petId.value}`,
    })
  }

  function removeDetailEvent() {
    const target = detailEvent.value
    isDetailVisible.value = false
    if (target?.origin === 'care') {
      manageSourceEvent()
      return
    }
    deleteTarget.value = target
    deleteError.value = ''
    isDeleteModalVisible.value = true
  }

  async function confirmDelete() {
    if (isDeleting.value || !deleteTarget.value) return
    isDeleting.value = true
    deleteError.value = ''

    try {
      await deleteTimelineEvent(petId.value, deleteTarget.value.id)
      events.value = events.value.filter(
        item => item.id !== deleteTarget.value.id,
      )
      isDeleteModalVisible.value = false
      deleteTarget.value = null
      await loadData({ silent: true })
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('这段日常已删除')
    } catch (error) {
      deleteError.value =
        error?.message || '删除没有成功，请稍后再试。'
    } finally {
      isDeleting.value = false
    }
  }

  async function toggleVisibility() {
    if (isVisibilitySaving.value || !isOwner.value) return
    if (!(await requireAuthentication())) return

    const nextVisibility =
      visibility.value === 'public' ? 'private' : 'public'
    isVisibilitySaving.value = true
    try {
      await updateTimelineVisibility(petId.value, nextVisibility)
      visibility.value = nextVisibility
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(
        nextVisibility === 'public'
          ? '已设置其他用户可见。'
          : '已关闭其他用户可见',
      )
    } catch {
      uni.$showToast('可见性设置没有保存，请重试')
    } finally {
      isVisibilitySaving.value = false
    }
  }

  onLoad(options => {
    petId.value = options.petId || ''
  })

  onShow(() => {
    if (!petId.value) {
      isLoading.value = false
      errorMessage.value = '缺少宠物信息，请返回后重新进入。'
      return
    }
    loadData({ silent: hasLoaded.value })
  })

  return {
    pet,
    events: sortedEvents,
    groups,
    isLoading,
    hasLoaded,
    errorMessage,
    visibility,
    isOwner,
    isMember,
    isCarer,
    isPrivateForVisitor,
    isVisibilitySaving,
    detailEvent,
    canManageDetailEvent,
    isDetailVisible,
    editorEvent,
    spacetimeSourceEvent,
    isEditorVisible,
    isSaving,
    saveError,
    isDeleteModalVisible,
    isDeleting,
    deleteModalContent,
    contentHeight,
    focusedEventId,
    loadData,
    openEditor,
    openSpacetimeEditor,
    setEditorVisible,
    saveEvent,
    openDetail,
    editDetailEvent,
    removeDetailEvent,
    manageSourceEvent,
    confirmDelete,
    toggleVisibility,
    isSpacetimeVisible,
    spacetimeGroup,
    isSpacetimeLoading,
    spacetimeError,
    openSpacetimeGroup,
    loadSpacetimeGroup,
    setSpacetimeVisible,
  }
}
