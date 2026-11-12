import { onReady, onShow } from '@dcloudio/uni-app'

function activateTabBar() {
  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  const tabBar = currentPage?.getTabBar?.()
  tabBar?.active?.()
}

/**
 * 保持自定义 TabBar 的选中态与当前 Tab 页面一致。
 */
export function useTabbar() {
  onReady(activateTabBar)
  onShow(activateTabBar)
}

export default useTabbar
