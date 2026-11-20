import { onBeforeUnmount, ref } from 'vue'

/**
 * 控制 Tab 页面首次进入时的短时初始化遮罩。
 * @param {number} minDuration 最短展示时长，避免快速初始化闪烁。
 */
export function useTabPageLoading(minDuration = 600) {
  const isPageLoading = ref(true)
  const startedAt = Date.now()
  let timer = null
  let finishPromise = null
  let resolveFinish = null

  function finishPageLoading() {
    if (!isPageLoading.value) return Promise.resolve()
    if (finishPromise) return finishPromise

    finishPromise = new Promise(resolve => {
      resolveFinish = resolve
    })
    const remaining = Math.max(0, minDuration - (Date.now() - startedAt))
    timer = setTimeout(() => {
      isPageLoading.value = false
      timer = null
      resolveFinish?.()
      resolveFinish = null
    }, remaining)
    return finishPromise
  }

  onBeforeUnmount(() => {
    if (timer) clearTimeout(timer)
    resolveFinish?.()
    resolveFinish = null
  })

  return {
    isPageLoading,
    finishPageLoading,
  }
}
