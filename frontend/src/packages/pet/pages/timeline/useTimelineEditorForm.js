import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import {
  createTimelineForm,
  getTimelineSourceIcon,
  splitTimelineContent,
  timelineTitle,
} from './timelineModel'

/**
 * 管理时间线新增、编辑与错位时空补录的表单状态。
 * @param {object} props 编辑器属性
 * @param {(event: string, payload?: object) => void} emit 组件事件
 * @returns {object} 表单状态和操作
 */
export function useTimelineEditorForm(props, emit) {
  const form = reactive(createTimelineForm())
  const contentError = ref('')
  const isLeaveModalVisible = ref(false)
  const initialSnapshot = ref('')
  const visibilityLabels = [
    '私密·仅共同养护人可见',
    '公开·全部可见',
  ]

  const isEditing = computed(() => Boolean(props.event?.id))
  const isEditingCare = computed(() => props.event?.origin === 'care')
  const isAddingSpacetime = computed(
    () => !isEditing.value && Boolean(props.spacetimeSource?.id),
  )
  const spacetimeSourceTitle = computed(() =>
    timelineTitle(props.spacetimeSource),
  )
  const sourceIcon = computed(() => getTimelineSourceIcon(props.event))
  const popupTitle = computed(() => {
    if (isEditingCare.value) return '修改照顾日常'
    if (isAddingSpacetime.value) return '新增错位时空图'
    return isEditing.value ? '修改这段日常' : '写一笔'
  })
  const submitLabel = computed(() => {
    if (isEditing.value) return '保存修改'
    return isAddingSpacetime.value ? '加入错位时空' : '记进时间线'
  })
  const visibilityIndex = computed(() =>
    form.visibility === 'public' ? 1 : 0,
  )

  function selectVisibility(event) {
    form.visibility = Number(event.detail.value) === 1 ? 'public' : 'private'
  }

  function resetForm() {
    Object.assign(form, createTimelineForm(props.event))
    contentError.value = ''
    initialSnapshot.value = JSON.stringify(form)
  }

  function validateContent() {
    contentError.value =
      form.content.trim() || form.photos.length
        ? ''
        : '写点什么，或者至少留一张照片。'
    return !contentError.value
  }

  function useCurrentTime() {
    const now = dayjs()
    form.date = now.format('YYYY-MM-DD')
    form.time = now.format('HH:mm')
  }

  function submit() {
    if (props.isSaving || !validateContent()) return
    const content = splitTimelineContent(form.content)
    emit('submit', {
      title: content.title,
      body: content.body,
      date: form.date,
      time: form.time,
      photos: form.photos.map(photo => ({ ...photo })),
      visibility: form.visibility,
    })
  }

  function requestClose(visible) {
    if (props.isSaving) return
    const hasChanged = JSON.stringify(form) !== initialSnapshot.value
    if (visible || !initialSnapshot.value || !hasChanged) {
      emit('update:modelValue', visible)
      return
    }
    isLeaveModalVisible.value = true
  }

  function discardChanges() {
    isLeaveModalVisible.value = false
    emit('update:modelValue', false)
  }

  watch(
    () => [
      props.modelValue,
      props.event,
      props.spacetimeSource,
    ],
    ([visible, event, spacetimeSource], previous) => {
      const previousVisible = previous?.[0]
      const previousEvent = previous?.[1]
      const previousSpacetimeSource = previous?.[2]
      if (
        visible &&
        (
          !previousVisible ||
          event !== previousEvent ||
          spacetimeSource !== previousSpacetimeSource
        )
      ) {
        resetForm()
      }
      if (!visible) isLeaveModalVisible.value = false
    },
  )

  watch(
    () => [form.content, form.photos.length],
    () => {
      if (form.content.trim() || form.photos.length) contentError.value = ''
    },
  )

  return {
    form,
    contentError,
    isLeaveModalVisible,
    visibilityLabels,
    isEditing,
    isEditingCare,
    isAddingSpacetime,
    spacetimeSourceTitle,
    sourceIcon,
    popupTitle,
    submitLabel,
    visibilityIndex,
    selectVisibility,
    validateContent,
    useCurrentTime,
    submit,
    requestClose,
    discardChanges,
  }
}
