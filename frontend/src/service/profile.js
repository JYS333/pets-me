import { isMockEnabled } from '@/mock/config'
import {
  mockFetchPublicProfile,
  mockUpdateCurrentProfile,
} from '@/mock/modules/profile'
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

export function updateCurrentProfile(profile) {
  if (isMockEnabled('profile.update')) {
    return mockUpdateCurrentProfile(profile)
  }

  return request({
    url: '/users/me',
    method: 'PATCH',
    data: profile,
    auth: true,
  })
}
