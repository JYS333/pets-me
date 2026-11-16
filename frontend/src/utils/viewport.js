/**
 * 获取当前窗口信息，兼容新旧基础库。
 * @returns {UniApp.GetWindowInfoResult}
 */
export function getWindowInfo() {
  return uni.getWindowInfo
    ? uni.getWindowInfo()
    : uni.getSystemInfoSync()
}

/**
 * 将系统 API 返回的 px 值转换为 rpx。
 * @param {number} value px 数值
 * @returns {number} rpx 数值
 */
export function pxToRpx(value) {
  const windowWidth = Number(getWindowInfo().windowWidth) || 375
  return (Number(value) * 750) / windowWidth
}

/**
 * 将设计稿 rpx 值转换为运行时 px，仅用于必须使用 px 的 API。
 * @param {number} value rpx 数值
 * @returns {number} px 数值
 */
export function rpxToPx(value) {
  const windowWidth = Number(getWindowInfo().windowWidth) || 375
  return (Number(value) * windowWidth) / 750
}

/**
 * 获取 rpx 单位的底部安全区高度。
 * @returns {number} 安全区高度
 */
export function getSafeAreaBottomRpx() {
  const windowInfo = getWindowInfo()
  if (!windowInfo.safeArea) return 0

  return pxToRpx(
    Math.max(0, windowInfo.screenHeight - windowInfo.safeArea.bottom),
  )
}
