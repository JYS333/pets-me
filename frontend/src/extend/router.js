import { DEFAULT_HOME_PAGE } from '@/constants'

function normalizeUrl(url = '') {
  if (!url || url.startsWith('/')) return url
  return `/${url}`
}

class Router {
  _navigate(type, options = {}) {
    const url = normalizeUrl(options.url)

    return new Promise((resolve, reject) => {
      uni[type]({
        ...options,
        url,
        success: resolve,
        fail: reject,
      })
    })
  }

  navigateTo(options) {
    return this._navigate('navigateTo', options)
  }

  redirectTo(options) {
    return this._navigate('redirectTo', options)
  }

  reLaunch(options) {
    return this._navigate('reLaunch', options)
  }

  switchTab(options) {
    return this._navigate('switchTab', options)
  }

  navigateBack(options = {}) {
    return new Promise((resolve, reject) => {
      uni.navigateBack({
        ...options,
        success: resolve,
        fail: reject,
      })
    })
  }

  returnHome() {
    return this.reLaunch({ url: DEFAULT_HOME_PAGE })
  }
}

export function installRouter() {
  if (uni.$router) return
  uni.$router = new Router()
}
