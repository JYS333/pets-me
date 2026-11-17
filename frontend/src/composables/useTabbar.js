import {
  onBackPress,
  onHide,
  onReady,
  onShow,
} from '@dcloudio/uni-app'

function activateTabBar() {
  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  const tabBar = currentPage?.getTabBar?.()
  if (!currentPage?.route) return
  tabBar?.syncCurrentRoute?.(currentPage.route)
}

/**
 * 同步社区当前内容类型，使发布入口沿用帖子或投票的语义色与默认模式。
 * @param {'post'|'vote'} mode 社区内容类型
 */
export function setTabBarContentMode(mode) {
  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  currentPage?.getTabBar?.()?.setContentMode?.(mode)
}

/**
 * 保持自定义 TabBar 的选中态与当前 Tab 页面一致。
 */
export function useTabbar() {
  onReady(activateTabBar)
  onShow(activateTabBar)
  onBackPress(() => {
    const pages = getCurrentPages()
    const currentPage = pages[pages.length - 1]
    return Boolean(currentPage?.getTabBar?.()?.requestCloseComposePanel?.())
  })
  onHide(() => {
    const pages = getCurrentPages()
    const currentPage = pages[pages.length - 1]
    currentPage?.getTabBar?.()?.forceCloseComposePanel?.()
  })
}

export default useTabbar
