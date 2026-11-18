import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

import {
  feedItems,
  imagePosts,
  images,
  votePosts,
  voteReasons,
} from './communityData.js'
import { pets } from './petData.js'
import { findMockPetCategory } from './petCategories.js'
import { attachLatestMockMbtiResult } from './mbti.js'

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function filterByCategory(items, category) {
  return category && category !== 'all'
    ? items.filter(item =>
        (item.categoryL1Ids || [item.categoryL1Id]).includes(category),
      )
    : items
}

function filterByQuery(items, query) {
  if (!query) return items
  return items.filter(item =>
    (item.content || item.vote?.question || '').includes(query),
  )
}

export async function mockFetchFeed(params = {}) {
  await waitForMock()
  throwIfMockError('Mock 社区内容加载失败')

  if (getMockScenario() === MOCK_SCENARIOS.EMPTY) {
    return { list: [], page: 1, pageSize: 10, total: 0, hasMore: false }
  }

  const {
    page = 1,
    pageSize = 10,
    contentType = 'all',
    category = 'all',
    sort = 'recommended',
    query = '',
  } = params
  let list = filterByCategory(feedItems, category)
  if (contentType === 'post') {
    list = list.filter(item => item.cardType !== 'vote')
  } else if (contentType === 'vote') {
    list = list.filter(item => item.cardType === 'vote')
  }
  list = filterByQuery(list, query)
  list = list.filter(item => {
    if (item.hiddenByMe) return false
    return true
  })

  if (sort === 'latest') {
    list = [...list].sort(
      (left, right) => new Date(right.createdAt) - new Date(left.createdAt),
    )
  }

  if (sort === 'hot') {
    list = [...list].sort((left, right) => {
      const leftCount = left.likeCount ?? left.vote?.totalVotes ?? 0
      const rightCount = right.likeCount ?? right.vote?.totalVotes ?? 0
      return rightCount - leftCount
    })
  }

  const normalizedPage = Number(page) || 1
  const normalizedSize = Number(pageSize) || 10
  const start = (normalizedPage - 1) * normalizedSize
  const pageList = list.slice(start, start + normalizedSize)

  return {
    list: clone(pageList),
    page: normalizedPage,
    pageSize: normalizedSize,
    total: list.length,
    hasMore: start + normalizedSize < list.length,
  }
}

export async function mockFetchPostDetail(postId) {
  await waitForMock()
  throwIfMockError('Mock 帖子加载失败')
  const post = feedItems.find(item => item.id === postId && item.cardType === 'image')
  if (!post) throw new MockError('帖子不存在', { code: 'POST_NOT_FOUND' })
  const detail = clone(post)
  const linkedPets = (
    detail.linkedPets?.length
      ? detail.linkedPets
      : detail.linkedPet
        ? [detail.linkedPet]
        : []
  ).map(attachLatestMockMbtiResult)
  return {
    ...detail,
    linkedPets,
    linkedPet: linkedPets[0] || null,
  }
}

export async function mockTogglePostLike(postId, isLiked) {
  await waitForMock()
  throwIfMockError('Mock 点赞失败')
  const post = imagePosts.find(item => item.id === postId)
  if (!post) throw new MockError('帖子不存在', { code: 'POST_NOT_FOUND' })

  if (post.isLiked !== isLiked) {
    post.isLiked = isLiked
    post.likeCount = Math.max(0, post.likeCount + (isLiked ? 1 : -1))
  }

  return { isLiked: post.isLiked, likeCount: post.likeCount }
}

export async function mockDeletePost(postId) {
  await waitForMock()
  throwIfMockError('Mock 删除帖子失败')

  const index = imagePosts.findIndex(item => item.id === postId)
  if (index < 0) throw new MockError('帖子不存在', { code: 'POST_NOT_FOUND' })

  imagePosts.splice(index, 1)
  const feedIndex = feedItems.findIndex(item => item.id === postId)
  if (feedIndex >= 0) feedItems.splice(feedIndex, 1)
  return { id: postId }
}

export async function mockDismissVote(voteId) {
  await waitForMock()
  throwIfMockError('Mock 操作失败')
  const post = votePosts.find(item => item.id === voteId)
  if (post) post.hiddenByMe = true
  return { success: true }
}

export async function mockDeleteVote(voteId) {
  await waitForMock()
  throwIfMockError('Mock 删除投票失败')

  const index = votePosts.findIndex(item => item.id === voteId)
  if (index < 0) throw new MockError('投票不存在', { code: 'VOTE_NOT_FOUND' })

  votePosts.splice(index, 1)
  const feedIndex = feedItems.findIndex(item => item.id === voteId)
  if (feedIndex >= 0) feedItems.splice(feedIndex, 1)
  for (let i = voteReasons.length - 1; i >= 0; i -= 1) {
    if (voteReasons[i].voteId === voteId) voteReasons.splice(i, 1)
  }
  return { id: voteId }
}

export async function mockFetchMyPosts() {
  await waitForMock()
  throwIfMockError('Mock 我的帖子加载失败')
  return clone(imagePosts.slice(0, 3))
}

export async function mockCreatePost(payload) {
  await waitForMock()
  throwIfMockError('Mock 发布失败')
  const uploadedImages = payload.images || []
  const postImages = uploadedImages.length
    ? uploadedImages.map(image => ({
        url: image.url || image.tempFilePath,
        width: image.width || 0,
        height: image.height || 0,
      }))
    : [{
        url: images[0].coverUrl,
        width: images[0].imageWidth,
        height: images[0].imageHeight,
      }]
  const image = postImages[0]
  const petIds = Array.isArray(payload.petIds) && payload.petIds.length
    ? payload.petIds
    : payload.petId
      ? [payload.petId]
      : []
  const linkedPets = petIds
    .map(petId => {
      const pet = pets.find(item => item.id === petId)
      if (!pet) return null
      const category = findMockPetCategory(pet.categoryId)
      return {
        id: pet.id,
        name: pet.name,
        categoryId: pet.categoryId,
        gender: pet.gender,
        avatarUrl: pet.avatarUrl,
        category: category
          ? {
              id: category.id,
              name: category.name,
              firstLevel: category.firstLevel,
            }
          : null,
      }
    })
    .filter(Boolean)
  const petCategoryL1Ids = Array.isArray(payload.petCategoryL1Ids)
    ? payload.petCategoryL1Ids
    : payload.petCategoryL1Id
      ? [payload.petCategoryL1Id]
      : []
  const post = {
    id: `post-${Date.now()}`,
    cardType: 'image',
    span: 1,
    content: payload.content?.trim() || '分享了一张新的宠物照片',
    coverUrl: image.url,
    imageWidth: image.width || 900,
    imageHeight: image.height || 1200,
    images: postImages,
    categoryL1Id: petCategoryL1Ids[0] || '',
    categoryL1Ids: petCategoryL1Ids,
    petId: petIds[0] || '',
    petIds,
    petCategoryL1Ids,
    linkedPet: linkedPets[0] || null,
    linkedPets,
    author: {
      id: 'mock-user-001',
      nickname: 'pets-me新用户',
      avatarUrl: '',
    },
    likeCount: 0,
    isLiked: false,
    createdAt: new Date().toISOString(),
    reviewStatus: 'published',
  }
  feedItems.unshift(post)
  imagePosts.unshift(post)
  return clone(post)
}

export function mockGetVoteRecord(voteId) {
  return votePosts.find(item => item.id === voteId) || null
}
export function mockGetVoteReasons(voteId) {
  return voteReasons.filter(reason => reason.voteId === voteId)
}

export function mockInsertVotePost(post) {
  votePosts.unshift(post)
  feedItems.unshift(post)
}
