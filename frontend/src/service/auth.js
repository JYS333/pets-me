import { isMockEnabled } from '@/mock/config'
import {
  mockFetchProfile,
  mockLogin,
  mockVerifySession,
} from '@/mock/modules/auth'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

function requestCurrentUser(token = '') {
  const options = {
    url: '/users/me',
    method: 'GET',
    auth: !token,
    handleAuthError: false,
  }

  if (token) {
    options.header = {
      Authorization: `Bearer ${token}`,
    }
  }

  return request(options).then(unwrapApiResponse)
}

export async function loginWithWeChat(code) {
  if (isMockEnabled('auth.login')) {
    return mockLogin({ code })
  }

  const session = await request({
    url: '/auth/wechat/login',
    method: 'POST',
    data: { code },
    auth: false,
    handleAuthError: false,
  }).then(unwrapApiResponse)

  if (!session?.token) {
    throw new Error('登录响应缺少 Token')
  }

  return {
    ...session,
    user: session.user || await requestCurrentUser(session.token),
  }
}

export async function verifySession(token) {
  if (isMockEnabled('auth.verify')) {
    return mockVerifySession(token)
  }

  const session = await request({
    url: '/auth/session',
    method: 'GET',
    auth: true,
    handleAuthError: false,
  }).then(unwrapApiResponse)

  return {
    ...session,
    token: session.token || token,
    user: session.user || await requestCurrentUser(token),
  }
}

export function fetchCurrentUser(token = '') {
  if (isMockEnabled('auth.profile')) {
    return mockFetchProfile()
  }

  return requestCurrentUser(token)
}

export function authorizeWechatPhone(code) {
  return request({
    url: '/auth/wechat/phone',
    method: 'POST',
    data: { code },
    auth: true,
  }).then(unwrapApiResponse)
}

export function authorizeWechatPhoneManually(phone) {
  return request({
    url: '/auth/wechat/phone/manual',
    method: 'POST',
    data: { phone },
    auth: true,
  }).then(unwrapApiResponse)
}
