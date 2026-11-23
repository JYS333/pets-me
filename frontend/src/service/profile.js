import { isMockEnabled } from '@/mock/config'
import {
  mockFetchPublicProfile,
  mockSearchUsers,
  mockUpdateCurrentProfile,
} from '@/mock/modules/profile'
import { getMockCurrentUser } from '@/mock/modules/currentUser'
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

export function fetchCurrentProfile() {
  if (isMockEnabled('profile.current')) {
    return Promise.resolve(getMockCurrentUser())
  }

  return request({
    url: '/users/me',
    method: 'GET',
    auth: true,
  }).then(unwrapApiResponse)
}

export function searchUsers(params) {
  if (isMockEnabled('profile.search-users')) {
    return mockSearchUsers(params)
  }

  return request({
    url: '/users/search',
    method: 'GET',
    data: {
      keyword: params.query,
      page: params.page,
      pageSize: params.pageSize,
      petId: params.petId,
    },
    auth: 'optional',
  })
    .then(unwrapApiResponse)
    .then(page => ({
      ...page,
      list: (page?.list || []).map(user => ({
        ...user,
        id: user.userId,
      })),
    }))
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
  }).then(unwrapApiResponse)
}
