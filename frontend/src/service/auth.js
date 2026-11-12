import { isMockEnabled } from '@/mock/config'
import {
  mockFetchProfile,
  mockLogin,
  mockVerifySession,
} from '@/mock/modules/auth'
import request from '@/utils/request'

export function loginWithWeChat(code) {
  if (isMockEnabled('auth.login')) {
    return mockLogin({ code })
  }

  return request({
    url: '/auth/login',
    method: 'POST',
    data: { code },
    auth: false,
  })
}

export function verifySession(token) {
  if (isMockEnabled('auth.verify')) {
    return mockVerifySession(token)
  }

  return request({
    url: '/auth/session',
    method: 'GET',
    auth: true,
    handleAuthError: false,
  })
}

export function fetchCurrentUser() {
  if (isMockEnabled('auth.profile')) {
    return mockFetchProfile()
  }

  return request({
    url: '/users/me',
    method: 'GET',
    auth: true,
  })
}
