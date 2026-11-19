import { ensureAuthSession } from '@/utils/authSession'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function registerUser(payload) {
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
