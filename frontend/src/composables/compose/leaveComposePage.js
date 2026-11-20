import { DEFAULT_HOME_PAGE } from '@/constants'

/**
 * 离开独立发布页；创作层通过 onClose 接管关闭动画。
 * @param {Function|null} onClose 创作层关闭回调
 */
export function leaveComposePage(onClose) {
  if (onClose) {
    onClose()
    return
  }

  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.$router.navigateBack()
    return
  }

  uni.$router.reLaunch({ url: DEFAULT_HOME_PAGE })
}
