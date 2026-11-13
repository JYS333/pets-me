import { computed } from 'vue'

function getWindowInfo() {
  if (uni.getWindowInfo) return uni.getWindowInfo()
  return uni.getSystemInfoSync()
}

/**
 * 结合状态栏与微信胶囊按钮计算自定义导航栏尺寸。
 */
export function useNavbar() {
  const windowInfo = getWindowInfo()
  const statusBarHeight = windowInfo.statusBarHeight || 20

  let capsule = null
  try {
    capsule = uni.getMenuButtonBoundingClientRect()
  } catch {
    capsule = null
  }

  const navigationHeight = capsule?.height
    ? (capsule.top - statusBarHeight) * 2 + capsule.height
    : 44
  const rightInset =
    capsule?.left && windowInfo.windowWidth
      ? Math.max(12, windowInfo.windowWidth - capsule.left + 8)
      : 12

  const totalHeight = statusBarHeight + navigationHeight

  return {
    statusBarHeight,
    navigationHeight,
    rightInset,
    totalHeight,
    safeAreaBottom: computed(() => {
      const safeArea = windowInfo.safeArea
      return safeArea ? windowInfo.screenHeight - safeArea.bottom : 0
    }),
  }
}
