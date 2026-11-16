import { onBeforeUnmount, ref } from 'vue'

/**
 * 控制 Tab 页面首次进入时的短时初始化遮罩。
 * @param {number} minDuration 最短展示时长，避免快速初始化闪烁。
 */
export function useTabPageLoading(minDuration = 600) {
  const isPageLoading = ref(true)
  const startedAt = Date.now()
  let timer = null
  let isFinishing = false

  function finishPageLoading() {
    if (!isPageLoading.value || isFinishing) return
    isFinishing = true
    const remaining = Math.max(0, minDuration - (Date.now() - startedAt))
    timer = setTimeout(() => {
      isPageLoading.value = false
      timer = null
    }, remaining)
  }

  onBeforeUnmount(() => {
    if (timer) clearTimeout(timer)
  })

  return {
    isPageLoading,
    finishPageLoading,
  }
}
