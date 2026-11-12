let nativeExtensionsInstalled = false

/**
 * 创建可并发使用的全局 Loading 控制器。
 * 多个请求同时展示 Loading 时，只有最后一个请求结束后才关闭。
 */
function createLoadingController() {
  let activeCount = 0
  let timeoutId = null

  function show(title = '加载中') {
    activeCount += 1

    if (activeCount === 1) {
      uni.showLoading({ title, mask: true })
      timeoutId = setTimeout(() => {
        activeCount = 0
        clearTimeout(timeoutId)
        timeoutId = null
        uni.hideLoading()
      }, 30000)
    }
  }

  function hide(delay = 100) {
    if (activeCount === 0) return

    activeCount -= 1
    if (activeCount > 0) return

    setTimeout(() => {
      if (activeCount > 0) return
      clearTimeout(timeoutId)
      timeoutId = null
      uni.hideLoading()
    }, delay)
  }

  return { show, hide }
}

export function installNativeExtensions() {
  if (nativeExtensionsInstalled) return
  nativeExtensionsInstalled = true

  const loadingController = createLoadingController()

  uni.$showToast = (title, duration = 2000) => {
    uni.showToast({ title, icon: 'none', duration, mask: true })
  }

  uni.$showModal = options => {
    const {
      title = '提示',
      content = '',
      showCancel = true,
      cancelText = '取消',
      confirmText = '确定',
      success,
    } = options

    uni.showModal({
      title,
      content,
      showCancel,
      cancelText,
      confirmText,
      success,
    })
  }

  uni.$showLoading = loadingController.show
  uni.$hideLoading = loadingController.hide

  /**
   * 查询节点尺寸，统一返回 Promise，避免页面重复封装选择器。
   */
  uni.$queryDomRect = (selector, context = null) => {
    const query = context
      ? uni.createSelectorQuery().in(context)
      : uni.createSelectorQuery()

    return new Promise(resolve => {
      query.select(selector).boundingClientRect(resolve).exec()
    })
  }
}
