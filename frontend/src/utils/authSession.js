import Config from '@/config'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import { isMockEnabled } from '@/mock/config'
import {
  mockFetchProfile,
  mockLogin,
} from '@/mock/modules/auth'
import { RequestError } from './errors'
import storage from './storage'

const TOKEN_EXPIRY_SAFETY_MS = 30 * 1000
let authSessionPromise = null

function buildUrl(path) {
  const baseUrl = Config.apiBaseUrl.replace(/\/$/, '')
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  return `${baseUrl}${normalizedPath}`
}

function requestWechatLoginCode() {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success: result => resolve(result.code),
      fail: reject,
    })
  })
}

function sendAuthRequest(options) {
  return new Promise((resolve, reject) => {
    uni.request({
      url: buildUrl(options.url),
      method: options.method || 'GET',
      data: options.data,
      header: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
        ...options.header,
      },
      timeout: Config.requestTimeout,
      success(response) {
        const { statusCode, data } = response
        if (statusCode >= 200 && statusCode < 300) {
          resolve(data)
          return
        }

        reject(
          new RequestError(
            data?.message || data?.msg || '认证服务暂时不可用',
            {
              statusCode,
              businessCode: data?.code,
              response: data,
            },
          ),
        )
      },
      fail(error) {
        reject(new RequestError(error.errMsg || '网络连接失败', {
          cause: error,
        }))
      },
    })
  })
}

function unwrapAuthResponse(response) {
  if (!response || typeof response !== 'object') {
    throw new RequestError('认证服务响应格式错误')
  }

  if (response.code === 0 || response.code === 200) {
    return response.data
  }

  throw new RequestError(response.msg || '认证请求失败', {
    businessCode: response.code,
    response,
  })
}

function toTimestamp(value) {
  const timestamp = new Date(value).getTime()
  return Number.isFinite(timestamp) ? timestamp : 0
}

function isTokenFresh(token, expiresAt) {
  return Boolean(token)
    && Boolean(expiresAt)
    && expiresAt - TOKEN_EXPIRY_SAFETY_MS > Date.now()
}

function readStoredSession() {
  return {
    token: storage.get(STORAGE_KEYS.TOKEN, ''),
    expiresAt: Number(storage.get(STORAGE_KEYS.TOKEN_EXPIRES_AT, 0)) || 0,
    user: storage.get(STORAGE_KEYS.USER_PROFILE, null),
  }
}

function persistToken(token, expiresAt) {
  storage.set(STORAGE_KEYS.TOKEN, token)
  storage.set(STORAGE_KEYS.TOKEN_EXPIRES_AT, expiresAt)
}

function persistUser(user) {
  storage.set(STORAGE_KEYS.USER_PROFILE, user)
}

function normalizeTokenResponse(payload) {
  const expiresAt = payload.expiresAt
    ? toTimestamp(payload.expiresAt)
    : Date.now() + Number(payload.expiresIn || 0) * 1000

  if (!payload.token || !expiresAt) {
    throw new RequestError('Token 响应缺少有效凭证或到期时间')
  }

  return {
    token: payload.token,
    expiresAt,
  }
}

async function acquireToken() {
  if (isMockEnabled('auth.token') || isMockEnabled('auth.login')) {
    const mockSession = await mockLogin()
    return {
      token: mockSession.token,
      expiresAt: Date.now() + 60 * 60 * 1000,
      mockUser: mockSession.user,
    }
  }

  const code = await requestWechatLoginCode()
  const response = await sendAuthRequest({
    url: '/auth/token',
    method: 'POST',
    data: { code },
  })
  const payload = unwrapAuthResponse(response)
  return normalizeTokenResponse(payload)
}

async function fetchCurrentUser(token) {
  if (isMockEnabled('auth.profile')) {
    return mockFetchProfile()
  }

  const response = await sendAuthRequest({
    url: '/users/me',
    header: {
      Authorization: `Bearer ${token}`,
    },
  })
  return unwrapAuthResponse(response)
}

async function createAuthSession({ forceToken = false, forceUser = false } = {}) {
  const stored = readStoredSession()
  let token = stored.token
  let expiresAt = stored.expiresAt
  let user = forceUser ? null : stored.user
  let mockUser = null

  if (forceToken || !isTokenFresh(token, expiresAt)) {
    const tokenSession = await acquireToken()
    token = tokenSession.token
    expiresAt = tokenSession.expiresAt
    mockUser = tokenSession.mockUser || null
    user = null
    persistToken(token, expiresAt)
  }

  if (!user) {
    user = mockUser || await fetchCurrentUser(token)
    persistUser(user)
  }

  const session = { token, expiresAt, user }
  uni.$emit(APP_EVENTS.AUTH_SESSION_UPDATED, session)
  return session
}

/**
 * 确保当前会话包含可用 Token 和用户资料。
 * 并发调用共享同一个 Promise，避免重复获取 Token。
 * @param {object} options 会话刷新参数
 * @returns {Promise<object>} 统一认证会话
 */
export function ensureAuthSession(options = {}) {
  if (authSessionPromise) return authSessionPromise

  authSessionPromise = createAuthSession(options)
    .catch(error => {
      clearAuthSession()
      throw error
    })
    .finally(() => {
      authSessionPromise = null
    })

  return authSessionPromise
}

export function refreshAuthSession() {
  clearAuthSession()
  return ensureAuthSession({
    forceToken: true,
    forceUser: true,
  })
}

export function getStoredAuthSession() {
  return readStoredSession()
}

export function hasStoredToken() {
  return Boolean(readStoredSession().token)
}

export function clearAuthSession() {
  storage.remove(STORAGE_KEYS.TOKEN)
  storage.remove(STORAGE_KEYS.TOKEN_EXPIRES_AT)
  storage.remove(STORAGE_KEYS.USER_PROFILE)
}
