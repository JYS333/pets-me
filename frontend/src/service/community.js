import { isMockEnabled } from '@/mock/config'
import {
  mockCreatePost,
  mockDeletePost,
  mockDismissVote,
  mockFetchFeed,
  mockFetchMyPosts,
  mockFetchPostDetail,
  mockTogglePostLike,
} from '@/mock/modules/community'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchFeed(params) {
  if (isMockEnabled('community.feed')) return mockFetchFeed(params)

  return request({
    url: '/community/feed',
    method: 'GET',
    data: params,
    auth: 'optional',
  }).then(unwrapApiResponse)
}

export function fetchPostDetail(postId) {
  if (isMockEnabled('community.detail')) return mockFetchPostDetail(postId)

  return request({
    url: `/community/posts/${postId}`,
    method: 'GET',
    auth: 'optional',
  }).then(unwrapApiResponse)
}

export function togglePostLike(postId, isLiked) {
  if (isMockEnabled('community.like')) {
    return mockTogglePostLike(postId, isLiked)
  }

  return request({
    url: `/community/posts/${postId}/like`,
    method: isLiked ? 'POST' : 'DELETE',
  }).then(unwrapApiResponse)
}

export function deletePost(postId) {
  if (isMockEnabled('community.delete-post')) {
    return mockDeletePost(postId)
  }

  return request({
    url: `/community/posts/${postId}`,
    method: 'DELETE',
  }).then(unwrapApiResponse)
}

export function dismissVote(voteId) {
  if (isMockEnabled('community.dismiss-vote')) return mockDismissVote(voteId)

  return request({
    url: `/community/votes/${voteId}/dismiss`,
    method: 'POST',
  }).then(unwrapApiResponse)
}

export function fetchMyPosts() {
  if (isMockEnabled('community.my-posts')) return mockFetchMyPosts()

  return request({
    url: '/community/posts/mine',
    method: 'GET',
  })
    .then(unwrapApiResponse)
    .then(page => page.list || [])
}

export function createPost(payload) {
  if (isMockEnabled('community.create-post')) return mockCreatePost(payload)

  return request({
    url: '/community/posts',
    method: 'POST',
    data: {
      content: payload.content,
      images: (payload.images || []).map(image => ({
        fileId: image.fileId,
      })),
      tags: payload.tags || [],
      categoryL1Id: payload.petCategoryL1Id || '',
      petId: payload.petId || '',
    },
  }).then(unwrapApiResponse)
}

export function reportContent(payload) {
  return request({
    url: '/community/reports',
    method: 'POST',
    data: payload,
  }).then(unwrapApiResponse)
}
