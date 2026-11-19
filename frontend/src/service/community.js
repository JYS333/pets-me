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
  })
}

export function deletePost(postId) {
  if (isMockEnabled('community.delete-post')) {
    return mockDeletePost(postId)
  }

  throw new Error('删除帖子接口待接入')
}

export function dismissVote(voteId) {
  if (isMockEnabled('community.dismiss-vote')) return mockDismissVote(voteId)

  return request({
    url: `/community/votes/${voteId}/dismiss`,
    method: 'POST',
  })
}

export function fetchMyPosts() {
  if (isMockEnabled('community.my-posts')) return mockFetchMyPosts()

  return request({
    url: '/community/posts/mine',
    method: 'GET',
  })
}

export function createPost(payload) {
  if (isMockEnabled('community.create-post')) return mockCreatePost(payload)

  return request({
    url: '/community/posts',
    method: 'POST',
    data: payload,
  })
}
