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

/**
 * 统一关注接口状态字段，并兼容后端当前返回的 following。
 * @param {object} payload 关注接口返回数据
 * @param {boolean} requestedFollowing 请求期望的关注状态
 * @returns {{isFollowing: boolean, followerCount: number|null}}
 */
function normalizeFollowState(payload = {}, requestedFollowing = false) {
  const state =
    payload && typeof payload === 'object' ? payload : {}
  const hasContractField = Object.prototype.hasOwnProperty.call(
    state,
    'isFollowing',
  )
  const followed = hasContractField
    ? state.isFollowing
    : state.following
  const followerCount = Number(state.followerCount)

  return {
    isFollowing:
      followed === undefined
        ? Boolean(requestedFollowing)
        : Boolean(followed),
    followerCount:
      Number.isFinite(followerCount) && followerCount >= 0
        ? followerCount
        : null,
  }
}

export function setUserFollowing(userId, isFollowing) {
  return request({
    url: `/users/${userId}/follow`,
    method: isFollowing ? 'POST' : 'DELETE',
  })
    .then(unwrapApiResponse)
    .then(payload => normalizeFollowState(payload, isFollowing))
}

function normalizeFollowingItem(item = {}) {
  const user = item.user || item
  return {
    id: user.id || user.userId || '',
    userNo: user.userNo || user.publicUserNo || '',
    nickname: user.nickname || '新用户',
    avatarUrl: user.avatarUrl || '',
    bio: user.bio || '',
    isFollowing: item.isFollowing ?? item.following ?? true,
    followedAt: item.followedAt || '',
  }
}

export function fetchFollowingUsers(userId, { page = 1, pageSize = 20 } = {}) {
  return request({
    url: `/users/${userId}/following`,
    method: 'GET',
    data: { page, pageSize },
    auth: 'optional',
  })
    .then(unwrapApiResponse)
    .then(payload => {
      const source = payload || {}
      const list = (source.list || []).map(normalizeFollowingItem)
      const total = Number(source.total) || 0
      return {
        ...source,
        list,
        page: Number(source.page) || page,
        pageSize: Number(source.pageSize) || pageSize,
        total,
        hasMore:
          source.hasMore === undefined
            ? page * pageSize < total
            : Boolean(source.hasMore),
      }
    })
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
