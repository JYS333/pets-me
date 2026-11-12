import assert from 'node:assert/strict'

const storage = new Map()

globalThis.uni = {
  getStorageSync: key => storage.get(key),
  setStorageSync: (key, value) => storage.set(key, value),
  removeStorageSync: key => storage.delete(key),
}

const authMock = await import('../src/mock/modules/auth.js')
const helpers = await import('../src/mock/helpers.js')

const session = await authMock.mockLogin()
assert.ok(session.token)
assert.equal(session.user.nickname, 'pets-me新用户')

helpers.setMockScenario(helpers.MOCK_SCENARIOS.UNAUTHORIZED)
let unauthorizedError = null
try {
  await authMock.mockVerifySession('expired-token')
} catch (error) {
  unauthorizedError = error
}

assert.equal(unauthorizedError?.statusCode, 401)

helpers.setMockScenario(helpers.MOCK_SCENARIOS.DEFAULT)
const communityMock = await import('../src/mock/modules/community.js')
const voteMock = await import('../src/mock/modules/vote.js')

const feed = await communityMock.mockFetchFeed({
  page: 1,
  pageSize: 10,
})
assert.ok(feed.list.length > 0)

const createdPost = await communityMock.mockCreatePost({
  content: '自动检查发布',
  images: [
    {
      tempFilePath: '/static/images/mock-corgi.png',
      width: 900,
      height: 1200,
    },
  ],
})
assert.ok(createdPost.id)

const createdVote = await voteMock.mockCreateVote({
  question: '自动检查投票',
  options: ['选项 A', '选项 B'],
  durationHours: 24,
})
const voteDetail = await voteMock.mockFetchVoteDetail(createdVote.id)
assert.equal(voteDetail.vote.options.length, 2)

const submittedVote = await voteMock.mockSubmitVote({
  voteId: createdVote.id,
  optionId: voteDetail.vote.options[0].id,
  reason: '这是一条自动检查理由',
})
assert.equal(submittedVote.vote.hasVoted, true)

console.log('auth, community and vote mock flows OK')
