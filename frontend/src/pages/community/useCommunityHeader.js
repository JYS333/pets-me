import {
  nextTick,
  onBeforeUnmount,
  ref,
  watch,
} from 'vue'

const COLLAPSE_THRESHOLD = 96
const EXPAND_THRESHOLD = 24
const SCROLL_READY_DELAY = 50

/**
 * 管理社区页头折叠阈值和初始化滚动锁。
 * @param {import('vue').Ref<boolean>} pageLoading Tab 首屏 Loading 状态。
 */
export function useCommunityHeader(pageLoading) {
  const isHeaderCompact = ref(false)
  let scrollReady = false
  let readyTimer = null

  async function prepareHeader() {
    clearTimeout(readyTimer)
    scrollReady = false
    isHeaderCompact.value = false
    await nextTick()

    readyTimer = setTimeout(() => {
      scrollReady = true
      readyTimer = null
    }, SCROLL_READY_DELAY)
  }

  function syncHeader(scrollTop) {
    if (!scrollReady) return
    const offset = Number(scrollTop) || 0
    if (isHeaderCompact.value && offset <= EXPAND_THRESHOLD) {
      isHeaderCompact.value = false
      return
    }
    if (!isHeaderCompact.value && offset > COLLAPSE_THRESHOLD) {
      isHeaderCompact.value = true
    }
  }

  watch(
    pageLoading,
    loading => {
      if (!loading) prepareHeader()
    },
    { immediate: true },
  )

  onBeforeUnmount(() => {
    clearTimeout(readyTimer)
  })

  return {
    isHeaderCompact,
    syncHeader,
  }
}
