import {
  mockDeleteVote as deleteMockVote,
  mockGetVoteRecord,
  mockGetVoteReasons,
  mockInsertVotePost,
} from './community.js'
import { votePosts } from './communityData.js'
import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

const ownedVoteIds = []
const publishedVoteIds = ['vote-1', 'vote-2']
const seededParticipatedVoteIds = ['vote-3', 'vote-5']

seededParticipatedVoteIds.forEach(voteId => {
  const post = mockGetVoteRecord(voteId)
  if (!post) return
  post.vote.hasVoted = true
  post.vote.selectedOptionId =
    post.vote.options[1]?.id || post.vote.options[0]?.id || ''
})

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export function mockDeleteVote(voteId) {
  return deleteMockVote(voteId)
}

export async function mockFetchVoteDetail(voteId) {
  await waitForMock()
  throwIfMockError('Mock 投票加载失败')
  const post = mockGetVoteRecord(voteId)
  if (!post) throw new MockError('投票不存在', { code: 'VOTE_NOT_FOUND' })

  return {
    ...clone(post),
    reasons: clone(mockGetVoteReasons(voteId).slice(0, 3)),
  }
}

export async function mockSubmitVote(payload) {
  await waitForMock()
  throwIfMockError('Mock 投票提交失败')
  const post = mockGetVoteRecord(payload.voteId)
  if (!post) throw new MockError('投票不存在', { code: 'VOTE_NOT_FOUND' })
  if (post.vote.hasVoted) {
    throw new MockError('已经参与过这个投票', { code: 'VOTE_ALREADY_SUBMITTED' })
  }

  const option = post.vote.options.find(item => item.id === payload.optionId)
  if (!option) throw new MockError('请选择投票选项', { code: 'INVALID_OPTION' })

  option.voteCount += 1
  post.vote.totalVotes += 1
  post.vote.hasVoted = true
  post.vote.selectedOptionId = option.id

  return clone(post)
}

export async function mockCancelVote(payload) {
  await waitForMock()
  throwIfMockError('Mock 取消投票失败')
  const post = mockGetVoteRecord(payload.voteId)
  if (!post) throw new MockError('投票不存在', { code: 'VOTE_NOT_FOUND' })
  if (
    !post.vote.hasVoted ||
    post.vote.selectedOptionId !== payload.optionId
  ) {
    throw new MockError('当前没有可取消的投票', { code: 'VOTE_NOT_SELECTED' })
  }

  const option = post.vote.options.find(item => item.id === payload.optionId)
  if (!option) throw new MockError('投票选项不存在', { code: 'INVALID_OPTION' })

  option.voteCount = Math.max(0, option.voteCount - 1)
  post.vote.totalVotes = Math.max(0, post.vote.totalVotes - 1)
  post.vote.hasVoted = false
  post.vote.selectedOptionId = ''

  return clone(post)
}

export async function mockFetchVoteReasons(params = {}) {
  await waitForMock()
  throwIfMockError('Mock 投票理由加载失败')
  if (getMockScenario() === MOCK_SCENARIOS.EMPTY) {
    return { list: [], page: 1, hasMore: false }
  }

  const page = Number(params.page) || 1
  const pageSize = Number(params.pageSize) || 10
  const list = mockGetVoteReasons(params.voteId)
  const start = (page - 1) * pageSize

  return {
    list: clone(list.slice(start, start + pageSize)),
    page,
    hasMore: start + pageSize < list.length,
  }
}

export async function mockFetchMyVotes() {
  await waitForMock()
  throwIfMockError('Mock 我的投票加载失败')
  const records = [...publishedVoteIds, ...ownedVoteIds]
    .map(mockGetVoteRecord)
    .filter(Boolean)

  return clone(
    records.sort(
      (left, right) =>
        new Date(right.createdAt).getTime() -
        new Date(left.createdAt).getTime(),
    ),
  )
}

export async function mockFetchParticipatedVotes() {
  await waitForMock()
  throwIfMockError('Mock 参与投票加载失败')
  if (getMockScenario() === MOCK_SCENARIOS.EMPTY) return []

  return clone(
    [...votePosts]
      .filter(post => post.vote?.hasVoted)
      .sort(
        (left, right) =>
          new Date(right.createdAt).getTime() -
          new Date(left.createdAt).getTime(),
      ),
  )
}

export async function mockCreateVote(payload) {
  await waitForMock()
  throwIfMockError('Mock 发起投票失败')

  const durationHours = Number(payload.durationHours) || 24
  const id = `vote-${Date.now()}`
  const vote = {
    id,
    question: payload.question?.trim() || '',
    options: payload.options.map((text, index) => ({
      id: `option-${id}-${index + 1}`,
      text,
      voteCount: 0,
    })),
    reasonCount: 0,
    images: clone(payload.images || []).slice(0, 3),
    author: {
      id: 'mock-user-001',
      nickname: 'pets-me新用户',
      avatarUrl: '',
    },
    categoryL1Id: payload.petCategoryL1Id || '',
    petId: payload.petId || '',
    createdAt: new Date().toISOString(),
    endsAt: new Date(
      Date.now() + durationHours * 3600000,
    ).toISOString(),
  }

  const post = {
    id,
    cardType: 'vote',
    span: 2,
    categoryL1Id: vote.categoryL1Id,
    author: vote.author,
    createdAt: vote.createdAt,
    reviewStatus: 'published',
    vote: {
      ...vote,
      hasVoted: false,
      selectedOptionId: '',
      totalVotes: 0,
    },
  }

  mockInsertVotePost(post)
  ownedVoteIds.push(id)
  return clone(post)
}
