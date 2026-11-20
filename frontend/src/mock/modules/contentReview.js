import { imagePosts, votePosts } from './communityData.js'
import { MockError, throwIfMockError, waitForMock } from '../helpers.js'

const reviewReason = '正文包含不适合公开展示的表达，请修改后重新提交。'

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function normalizeImages(images = []) {
  return images.map((image, index) => ({
    ...image,
    id: image.id || `review-image-${index + 1}`,
    fileId: image.fileId || `review-file-${index + 1}`,
  }))
}

const rejectedPosts = new Map([
  [
    'rejected-post-1',
    {
      ...imagePosts[0],
      id: 'rejected-post-1',
      content: '这只内容正在等待我修改。',
      images: normalizeImages(imagePosts[0].images),
      reviewStatus: 'rejected',
      reviewRejectionReason: reviewReason,
      reviewedAt: new Date(Date.now() - 3600000).toISOString(),
    },
  ],
])

const rejectedVotes = new Map([
  [
    'rejected-vote-1',
    {
      ...votePosts[0],
      id: 'rejected-vote-1',
      reviewStatus: 'rejected',
      reviewRejectionReason: reviewReason,
      reviewedAt: new Date(Date.now() - 3600000).toISOString(),
      vote: {
        ...votePosts[0].vote,
        id: 'rejected-vote-1',
        images: normalizeImages(votePosts[0].vote.images),
      },
    },
  ],
])

export async function mockFetchPostReviewDetail(postId) {
  await waitForMock()
  throwIfMockError('Mock 帖子审核详情加载失败')
  const post = rejectedPosts.get(postId)
  if (!post) {
    throw new MockError('帖子不存在或无权查看', {
      code: 'POST_NOT_FOUND',
    })
  }
  return clone(post)
}

export async function mockResubmitPost(postId, payload) {
  await waitForMock()
  throwIfMockError('Mock 帖子重新提交失败')
  const post = rejectedPosts.get(postId)
  if (!post) {
    throw new MockError('帖子不存在或无权查看', {
      code: 'POST_NOT_FOUND',
    })
  }
  Object.assign(post, {
    content: payload.content,
    images: normalizeImages(payload.images),
    coverUrl: payload.images?.[0]?.url || '',
    reviewStatus: 'pending',
    reviewRejectionReason: '',
    reviewedAt: '',
  })
  return clone(post)
}

export async function mockFetchVoteReviewDetail(voteId) {
  await waitForMock()
  throwIfMockError('Mock 投票审核详情加载失败')
  const votePost = rejectedVotes.get(voteId)
  if (!votePost) {
    throw new MockError('投票不存在或无权查看', {
      code: 'VOTE_NOT_FOUND',
    })
  }
  return clone(votePost)
}

export async function mockResubmitVote(voteId, payload) {
  await waitForMock()
  throwIfMockError('Mock 投票重新提交失败')
  const votePost = rejectedVotes.get(voteId)
  if (!votePost) {
    throw new MockError('投票不存在或无权查看', {
      code: 'VOTE_NOT_FOUND',
    })
  }
  votePost.vote.question = payload.question
  votePost.vote.options = payload.options.map((option, index) => ({
    ...(votePost.vote.options[index] || {}),
    id: votePost.vote.options[index]?.id || `review-option-${index + 1}`,
    text: typeof option === 'string' ? option : option.text,
    voteCount: votePost.vote.options[index]?.voteCount || 0,
  }))
  votePost.vote.images = normalizeImages(payload.images)
  votePost.reviewStatus = 'pending'
  votePost.reviewRejectionReason = ''
  votePost.reviewedAt = ''
  return clone(votePost)
}
