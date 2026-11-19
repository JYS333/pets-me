import Config from '@/config'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import {
  ensureAuthSession,
  hasStoredToken,
  refreshAuthSession,
} from './authSession'
import { RequestError } from './errors'
import storage from './storage'

const MAX_AUTH_RETRIES = 1

export { RequestError }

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

/**
 * 基于 uni.request 的 Promise 请求入口。
 * 该层只处理传输、鉴权和 HTTP 错误，业务响应码由领域服务解释。
 * @param {object} options 请求参数
 * @returns {Promise<*>} 默认返回 response.data
 */
export async function request(options = {}) {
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
    skipAuthGuard = false,
    allowUnregistered = false,
    _authRetryCount = 0,
  } = options

  const isAuthenticatedRequest = auth === true
  const isOptionalAuthRequest = auth === 'optional'

  if (
    !skipAuthGuard
    && (isAuthenticatedRequest || (isOptionalAuthRequest && hasStoredToken()))
  ) {
    let session
    try {
      session = await ensureAuthSession()
    } catch (error) {
      if (handleAuthError) uni.$emit(APP_EVENTS.AUTH_EXPIRED)
      throw error
    }

    if (
      isAuthenticatedRequest
      && !allowUnregistered
      && session.user?.registrationStatus === 'unregistered'
    ) {
      throw new RequestError('请先完成手机号注册', {
        statusCode: 403,
        code: 'REGISTRATION_REQUIRED',
      })
    }
  }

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

        if (
          statusCode === 401
          && auth
          && handleAuthError
          && !skipAuthGuard
          && _authRetryCount < MAX_AUTH_RETRIES
        ) {
          refreshAuthSession()
            .then(() => request({
              ...options,
              _authRetryCount: _authRetryCount + 1,
            }))
            .then(resolve)
            .catch(retryError => {
              uni.$emit(APP_EVENTS.AUTH_EXPIRED)
              reject(retryError)
            })
          return
        }

        if (statusCode === 401 && handleAuthError) {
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

/**
 * 统一文件上传入口，响应体按 JSON 解析。
 */
export async function uploadFile(options = {}) {
  const {
    url,
    filePath,
    name = 'file',
    formData = {},
    header = {},
    auth = true,
    handleAuthError = true,
    loading = false,
    loadingText = '上传中',
    allowUnregistered = false,
    _authRetryCount = 0,
  } = options

  if (auth) {
    let session
    try {
      session = await ensureAuthSession()
    } catch (error) {
      if (handleAuthError) uni.$emit(APP_EVENTS.AUTH_EXPIRED)
      throw error
    }

    if (!allowUnregistered && session.user?.registrationStatus === 'unregistered') {
      throw new RequestError('请先完成手机号注册', {
        statusCode: 403,
        code: 'REGISTRATION_REQUIRED',
      })
    }
  }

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

        if (
          response.statusCode === 401
          && auth
          && handleAuthError
          && _authRetryCount < MAX_AUTH_RETRIES
        ) {
          refreshAuthSession()
            .then(() => uploadFile({
              ...options,
              _authRetryCount: _authRetryCount + 1,
            }))
            .then(resolve)
            .catch(retryError => {
              uni.$emit(APP_EVENTS.AUTH_EXPIRED)
              reject(retryError)
            })
          return
        }

        if (response.statusCode === 401 && handleAuthError) {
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
