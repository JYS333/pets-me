import { computed } from 'vue'
import {
  getSafeAreaBottomRpx,
  getWindowInfo,
  pxToRpx,
} from '@/utils/viewport'

/**
 * 结合状态栏与微信胶囊按钮计算自定义导航栏尺寸。
 */
export function useNavbar() {
  const windowInfo = getWindowInfo()
  const statusBarHeightPx = windowInfo.statusBarHeight || 20
  const statusBarHeight = pxToRpx(statusBarHeightPx)

  let capsule = null
  try {
    capsule = uni.getMenuButtonBoundingClientRect()
  } catch {
    capsule = null
  }

  const navigationHeightPx = capsule?.height
    ? (capsule.top - statusBarHeightPx) * 2 + capsule.height
    : 44
  const navigationHeight = pxToRpx(navigationHeightPx)
  const rightInsetPx =
    capsule?.left && windowInfo.windowWidth
      ? Math.max(12, windowInfo.windowWidth - capsule.left + 8)
      : 12
  const rightInset = pxToRpx(rightInsetPx)

  const totalHeight = statusBarHeight + navigationHeight

  return {
    statusBarHeight,
    navigationHeight,
    rightInset,
    totalHeight,
    safeAreaBottom: computed(getSafeAreaBottomRpx),
  }
}
