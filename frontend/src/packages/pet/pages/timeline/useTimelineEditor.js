import { ref } from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  createTimelineEvent,
  updateTimelineEvent,
} from '@/service/pet'
import { createOccurredAt } from './timelineModel'
import { uploadTimelinePhotos } from './timelineMedia'

/**
 * 管理时间线新增、编辑和错位时空补录流程。
 * @param {object} options 页面状态和回调
 * @returns {object} 编辑器状态与操作
 */
export function useTimelineEditor({
  petId,
  events,
  isCarer,
  canManageTimelineEvent,
  loadData,
  focusEvent,
  beforeOpenSpacetimeEditor,
  onSaved,
}) {
  const editorEvent = ref(null)
  const spacetimeSourceEvent = ref(null)
  const isEditorVisible = ref(false)
  const isSaving = ref(false)
  const saveError = ref('')

  async function openEditor(event = null) {
    if (event ? !canManageTimelineEvent(event) : !isCarer.value) return
    if (!(await requireAuthentication())) return
    editorEvent.value = event
    spacetimeSourceEvent.value = null
    saveError.value = ''
    isEditorVisible.value = true
  }

  async function openSpacetimeEditor(event) {
    if (
      !event ||
      event.origin !== 'manual' ||
      !canManageTimelineEvent(event)
    ) {
      return
    }
    if (!(await requireAuthentication())) return
    beforeOpenSpacetimeEditor?.()
    editorEvent.value = null
    spacetimeSourceEvent.value = event
    saveError.value = ''
    isEditorVisible.value = true
  }

  function setEditorVisible(visible) {
    isEditorVisible.value = visible
    if (!visible) spacetimeSourceEvent.value = null
  }

  async function saveEvent(payload) {
    if (isSaving.value) return
    isSaving.value = true
    saveError.value = ''

    try {
      const photos = await uploadTimelinePhotos(payload.photos)
      const isUpdating = Boolean(editorEvent.value?.id)
      const isAddingSpacetime =
        !isUpdating && Boolean(spacetimeSourceEvent.value?.id)
      const data = {
        // 当前后端仍要求标题非空，纯图记录沿用展示层的兜底标题。
        title: payload.title.trim() || (photos.length ? '一张照片' : ''),
        body: payload.body.trim(),
        occurredAt: createOccurredAt(payload.date, payload.time),
        photos,
        origin: editorEvent.value?.origin || 'manual',
        careType: editorEvent.value?.careType || '',
        sourceId: editorEvent.value?.sourceId || '',
        visibility: payload.visibility || 'private',
      }
      if (isAddingSpacetime) {
        data.spacetimeSourceId = spacetimeSourceEvent.value.id
      }
      const saved = isUpdating
        ? await updateTimelineEvent(petId.value, editorEvent.value.id, data)
        : await createTimelineEvent(petId.value, data)

      events.value = isUpdating
        ? events.value.map(item => (item.id === saved.id ? saved : item))
        : [...events.value, saved]
      isEditorVisible.value = false
      editorEvent.value = null
      spacetimeSourceEvent.value = null
      if (isAddingSpacetime) {
        await loadData({ silent: true })
      }
      onSaved({ saved, isUpdating, isAddingSpacetime })
      focusEvent(saved.id)
    } catch (error) {
      saveError.value =
        error?.message || '保存没有成功，填写内容仍然保留。'
    } finally {
      isSaving.value = false
    }
  }

  return {
    editorEvent,
    spacetimeSourceEvent,
    isEditorVisible,
    isSaving,
    saveError,
    openEditor,
    openSpacetimeEditor,
    setEditorVisible,
    saveEvent,
  }
}
