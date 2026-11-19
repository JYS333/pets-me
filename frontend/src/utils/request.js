import Config from '@/config'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import storage from './storage'

const MAX_AUTH_RETRIES = 1
const pendingAuthRequests = []
let authQueueEventsInstalled = false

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
  if (data && typeof data === 'object') {
    if (data.message) return data.message
    if (data.msg) return data.msg
  }

  const messages = {
    400: '请求参数有误',
    401: '登录状态已失效',
    403: '暂无访问权限',
    404: '请求资源不存在',
    500: '服务暂时不可用',
  }

  return messages[statusCode] || '网络请求失败'
}

function settlePendingAuthRequests(success) {
  const requests = pendingAuthRequests.splice(0)

  requests.forEach(({ options, resolve, reject, response }) => {
    if (!success) {
      reject(
        new RequestError('需要登录后继续操作', {
          statusCode: 401,
          response,
          isAuthCancelled: true,
        }),
      )
      return
    }

    request({
      ...options,
      _authRetryCount: (options._authRetryCount || 0) + 1,
    })
      .then(resolve)
      .catch(reject)
  })
}

function installAuthQueueEvents() {
  if (authQueueEventsInstalled) return
  authQueueEventsInstalled = true

  uni.$on(APP_EVENTS.AUTH_LOGIN_SUCCESS, () => {
    settlePendingAuthRequests(true)
  })

  uni.$on(APP_EVENTS.AUTH_LOGIN_FAILED, () => {
    settlePendingAuthRequests(false)
  })

  uni.$on(APP_EVENTS.AUTH_LOGIN_CANCELLED, () => {
    settlePendingAuthRequests(false)
  })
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
    handleAuthError = true,
    _authRetryCount = 0,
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
          if (
            auth &&
            handleAuthError &&
            _authRetryCount < MAX_AUTH_RETRIES
          ) {
            installAuthQueueEvents()
            pendingAuthRequests.push({
              options,
              resolve,
              reject,
              response: responseData,
            })
            uni.$emit(APP_EVENTS.AUTH_EXPIRED)
            return
          }

          if (handleAuthError) {
            uni.$emit(APP_EVENTS.AUTH_EXPIRED)
          }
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

/**
 * 统一文件上传入口，响应体按 JSON 解析。
 */
export function uploadFile(options = {}) {
  const {
    url,
    filePath,
    name = 'file',
    formData = {},
    header = {},
    auth = true,
    loading = false,
    loadingText = '上传中',
  } = options

  const token = auth ? storage.get(STORAGE_KEYS.TOKEN, '') : ''
  const requestHeader = { ...header }
  if (token) requestHeader.Authorization = `Bearer ${token}`
  if (loading) uni.$showLoading(loadingText)

  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: buildUrl(url),
      filePath,
      name,
      formData,
      header: requestHeader,
      success(response) {
        let responseData = response.data
        try {
          responseData = JSON.parse(responseData)
        } catch {
          // 非 JSON 响应继续按原值返回，由 service 层判断。
        }

        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve(responseData)
          return
        }

        if (response.statusCode === 401) {
          uni.$emit(APP_EVENTS.AUTH_EXPIRED)
        }

        reject(
          new RequestError(
            resolveErrorMessage(response.statusCode, responseData),
            {
              statusCode: response.statusCode,
              response: responseData,
            },
          ),
        )
      },
      fail(error) {
        reject(
          new RequestError(error.errMsg || '文件上传失败', {
            cause: error,
          }),
        )
      },
      complete() {
        if (loading) uni.$hideLoading()
      },
    })
  })
}

export default request
