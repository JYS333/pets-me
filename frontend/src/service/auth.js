import { isMockEnabled } from '@/mock/config'
import { mockRegister } from '@/mock/modules/auth'
import { ensureAuthSession } from '@/utils/authSession'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function registerUser(payload) {
  if (isMockEnabled('auth.register')) {
    return mockRegister(payload)
  }

  return request({
    url: '/auth/register',
    method: 'POST',
    data: payload,
    auth: true,
    allowUnregistered: true,
  }).then(unwrapApiResponse)
}

export async function fetchCurrentUser() {
  const session = await ensureAuthSession({ forceUser: true })
  return session.user
}
