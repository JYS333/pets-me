import { isMockEnabled } from '@/mock/config'
import { mockFetchPublicProfile } from '@/mock/modules/profile'
import request from '@/utils/request'

export function fetchPublicProfile(userId) {
  if (isMockEnabled('profile.public')) {
    return mockFetchPublicProfile(userId)
  }

  return request({
    url: `/users/${userId}/profile`,
    method: 'GET',
    auth: false,
  })
}
