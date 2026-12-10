import { ref } from 'vue'
import { fetchTimelineSpacetimeGroup } from '@/service/pet'

/**
 * 管理错位时空整组弹窗的读取生命周期。
 * 请求序号用于忽略快速切换分组时返回的旧响应。
 * @param {import('vue').Ref<string>} petId 当前宠物 ID
 * @returns {object} 整组弹窗状态与操作
 */
export function useTimelineSpacetime(petId) {
  const isVisible = ref(false)
  const groupId = ref('')
  const group = ref(null)
  const isLoading = ref(false)
  const errorMessage = ref('')
  let requestSequence = 0

  async function load() {
    if (!petId.value || !groupId.value) return
    const requestId = ++requestSequence
    isLoading.value = true
    errorMessage.value = ''

    try {
      const data = await fetchTimelineSpacetimeGroup(
        petId.value,
        groupId.value,
      )
      if (requestId !== requestSequence) return
      group.value = data
    } catch (error) {
      if (requestId !== requestSequence) return
      group.value = null
      errorMessage.value =
        error?.message || '这组错位时空暂时没有加载出来。'
    } finally {
      if (requestId === requestSequence) isLoading.value = false
    }
  }

  function open(event) {
    if (!event?.spacetimeGroupId) return
    groupId.value = event.spacetimeGroupId
    group.value = null
    errorMessage.value = ''
    isVisible.value = true
    load()
  }

  function setVisible(visible) {
    isVisible.value = visible
    if (!visible) {
      requestSequence += 1
      isLoading.value = false
    }
  }

  return {
    isVisible,
    group,
    isLoading,
    errorMessage,
    open,
    load,
    setVisible,
  }
}
