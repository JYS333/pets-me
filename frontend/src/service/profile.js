import { isMockEnabled } from '@/mock/config'
import {
  mockFetchPublicProfile,
  mockSearchUsers,
  mockUpdateCurrentProfile,
} from '@/mock/modules/profile'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchPublicProfile(userId) {
  if (isMockEnabled('profile.public')) {
    return mockFetchPublicProfile(userId)
  }

  return request({
    url: `/users/${userId}/profile`,
    method: 'GET',
    auth: 'optional',
  }).then(unwrapApiResponse)
}

export function searchUsers(params) {
  if (isMockEnabled('profile.search-users')) {
    return mockSearchUsers(params)
  }

  throw new Error('用户搜索接口待接入')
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
