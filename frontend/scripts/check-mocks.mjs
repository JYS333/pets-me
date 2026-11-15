import assert from 'node:assert/strict'

const storage = new Map()

globalThis.uni = {
  getStorageSync: key => storage.get(key),
  setStorageSync: (key, value) => storage.set(key, value),
  removeStorageSync: key => storage.delete(key),
}
storage.set('pets-me:token', { value: 'mock-token' })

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
const petMock = await import('../src/mock/modules/pet.js')
const petRankingMock = await import('../src/mock/modules/petRanking.js')

const feed = await communityMock.mockFetchFeed({
  page: 1,
  pageSize: 10,
})
assert.ok(feed.list.length > 0)
assert.ok(
  feed.list.some(
    item => item.cardType !== 'vote' && item.images?.length > 1,
  ),
)
assert.ok(
  feed.list.some(
    item => item.cardType === 'vote' && item.vote.images.length === 0,
  ),
)

const createdPost = await communityMock.mockCreatePost({
  content: '自动检查发布',
  images: [
    {
      tempFilePath: 'wxfile://mock-pet-photo.jpg',
      width: 900,
      height: 1200,
    },
  ],
})
assert.ok(createdPost.id)
assert.equal(createdPost.images.length, 1)

const createdVote = await voteMock.mockCreateVote({
  question: '自动检查投票',
  options: ['选项 A', '选项 B'],
  durationHours: 24,
  images: [
    { url: 'mock://vote-image-1.jpg' },
    { url: 'mock://vote-image-2.jpg' },
    { url: 'mock://vote-image-3.jpg' },
    { url: 'mock://vote-image-4.jpg' },
  ],
})
const voteDetail = await voteMock.mockFetchVoteDetail(createdVote.id)
assert.equal(voteDetail.vote.options.length, 2)
assert.equal(voteDetail.vote.images.length, 3)

const imagelessVote = await voteMock.mockCreateVote({
  question: '自动检查无图投票',
  options: ['选项 A', '选项 B'],
  durationHours: 24,
})
const imagelessVoteDetail = await voteMock.mockFetchVoteDetail(imagelessVote.id)
assert.deepEqual(imagelessVoteDetail.vote.images, [])

const submittedVote = await voteMock.mockSubmitVote({
  voteId: createdVote.id,
  optionId: voteDetail.vote.options[0].id,
  reason: '',
})
assert.equal(submittedVote.vote.hasVoted, true)

const cancelledVote = await voteMock.mockCancelVote({
  voteId: createdVote.id,
  optionId: voteDetail.vote.options[0].id,
})
assert.equal(cancelledVote.vote.hasVoted, false)
assert.equal(cancelledVote.vote.selectedOptionId, '')
assert.equal(
  cancelledVote.vote.totalVotes,
  submittedVote.vote.totalVotes - 1,
)

const catRanking = await petRankingMock.mockFetchPetRanking({
  period: 'week',
  species: 'cat',
})
assert.ok(catRanking.items.every(item => item.species === 'cat'))
assert.ok(catRanking.myPets.length > 0)

const generatedPet = await petMock.mockFetchPetDetail(catRanking.items[0].petId)
assert.ok(generatedPet.wall.layoutId)
assert.ok(generatedPet.photos.length >= 4)

const popularityBefore = await petRankingMock.mockFetchPetPopularity('pet-2')
const likedPet = await petRankingMock.mockTogglePetLike('pet-2', true)
const popularityAfter = await petRankingMock.mockFetchPetPopularity('pet-2')
assert.equal(likedPet.isLiked, true)
assert.equal(popularityAfter.like.isLiked, true)
assert.equal(
  popularityAfter.like.weeklyCount,
  popularityBefore.like.weeklyCount,
)

console.log('auth, community, vote and pet ranking mock flows OK')
