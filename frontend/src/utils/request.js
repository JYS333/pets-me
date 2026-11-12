import Config from '@/config'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import storage from './storage'

export class RequestError extends Error {
  constructor(message, details = {}) {
    super(message)
    this.name = 'RequestError'
    Object.assign(this, details)
  }
}

function buildUrl(path = '') {
  if (/^https?:\/\//i.test(path)) return path

  const baseUrl = Config.apiBaseUrl.replace(/\/$/, '')
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  return `${baseUrl}${normalizedPath}`
}

function resolveErrorMessage(statusCode, data) {
  if (data && typeof data === 'object' && data.message) return data.message

  const messages = {
    400: '请求参数有误',
    401: '登录状态已失效',
    403: '暂无访问权限',
    404: '请求资源不存在',
    500: '服务暂时不可用',
  }

  return messages[statusCode] || '网络请求失败'
}

/**
 * 基于 uni.request 的 Promise 请求入口。
 * 该层只处理传输、鉴权和 HTTP 错误，业务响应码由领域服务解释。
 * @param {object} options 请求参数
 * @returns {Promise<*>} 默认返回 response.data
 */
export function request(options = {}) {
  const {
    url,
    method = 'GET',
    data,
    header = {},
    timeout = Config.requestTimeout,
    loading = false,
    loadingText = '加载中',
    auth = true,
  } = options

  const token = auth ? storage.get(STORAGE_KEYS.TOKEN, '') : ''
  const requestHeader = {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    ...header,
  }

  if (token) requestHeader.Authorization = `Bearer ${token}`
  if (loading) uni.$showLoading(loadingText)

  return new Promise((resolve, reject) => {
    uni.request({
      url: buildUrl(url),
      method,
      data,
      header: requestHeader,
      timeout,
      success(response) {
        const { statusCode, data: responseData } = response

        if (statusCode >= 200 && statusCode < 300) {
          resolve(responseData)
          return
        }

        if (statusCode === 401) {
          storage.remove(STORAGE_KEYS.TOKEN)
          storage.remove(STORAGE_KEYS.USER_PROFILE)
          uni.$emit(APP_EVENTS.AUTH_EXPIRED)
        }

        reject(
          new RequestError(resolveErrorMessage(statusCode, responseData), {
            statusCode,
            response: responseData,
          }),
        )
      },
      fail(error) {
        reject(new RequestError(error.errMsg || '网络连接失败', { cause: error }))
      },
      complete() {
        if (loading) uni.$hideLoading()
      },
    })
  })
}

export default request
