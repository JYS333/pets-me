import assert from 'node:assert/strict'

const storage = new Map()

globalThis.uni = {
  getStorageSync: key => storage.get(key),
  setStorageSync: (key, value) => storage.set(key, value),
  removeStorageSync: key => storage.delete(key),
}
storage.set('pets-me:token', { value: 'mock-token' })

const helpers = await import('../src/mock/helpers.js')

helpers.setMockScenario(helpers.MOCK_SCENARIOS.DEFAULT)
const communityMock = await import('../src/mock/modules/community.js')
const contentReviewMock = await import('../src/mock/modules/contentReview.js')
const voteMock = await import('../src/mock/modules/vote.js')
const petMock = await import('../src/mock/modules/pet.js')
const petTimelineMock = await import('../src/mock/modules/petTimeline.js')
const petMembersMock = await import('../src/mock/modules/petMembers.js')
const petRankingMock = await import('../src/mock/modules/petRanking.js')
const profileMock = await import('../src/mock/modules/profile.js')
const policyMock = await import('../src/mock/modules/policy.js')
const categoryMock = await import('../src/mock/modules/petCategories.js')
const mbtiQuestionsMock = await import('../src/mock/modules/mbtiQuestions.js')
const mbtiMock = await import('../src/mock/modules/mbti.js')
const messageMock = await import('../src/mock/modules/message.js')
const userSettingsMock = await import('../src/mock/modules/userSettings.js')
const wallLayouts = await import('../src/components/business/pet-photo-wall/layouts.js')
const mbtiScoring = await import('../src/utils/mbtiScoring.js')
const mbtiConstants = await import('../src/constants/mbti.js')

const categoryTree = await categoryMock.mockFetchPetCategories()
assert.ok(categoryTree.some(category => category.id === 'cat'))
assert.ok(
  categoryTree.some(category => category.id === 'large-wildcat' && !category.enabled),
)
assert.equal(
  categoryTree
    .filter(category => category.enabled)
    .flatMap(category => category.children)
    .filter(category => category.enabled).length,
  102,
)
assert.equal(
  categoryTree
    .filter(category => !category.enabled)
    .flatMap(category => category.children)
    .length,
  7,
)
assert.equal(
  categoryTree.flatMap(category => category.children).length,
  110,
)
assert.deepEqual(
  categoryMock.findMockPetCategory('dog-2')?.aliases,
  ['泰迪'],
)
assert.deepEqual(
  categoryMock.findMockPetCategory('chinchilla-guinea-pig-2')?.aliases,
  ['豚鼠'],
)
assert.equal(
  categoryTree.find(category => category.id === 'reptile')
    ?.children.filter(category => !category.enabled).length,
  1,
)
assert.equal(
  categoryMock.findMockPetCategory('dog-2')?.firstLevel.id,
  'dog',
)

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

const postSearch = await communityMock.mockFetchFeed({
  query: '太阳',
  contentType: 'post',
})
assert.ok(postSearch.list.every(item => item.cardType !== 'vote'))

const voteSearch = await communityMock.mockFetchFeed({
  query: '猫窝',
  contentType: 'vote',
})
assert.ok(voteSearch.list.length > 0)
assert.ok(voteSearch.list.every(item => item.cardType === 'vote'))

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

const rejectedPost = await contentReviewMock.mockFetchPostReviewDetail(
  'rejected-post-1',
)
assert.equal(rejectedPost.reviewStatus, 'rejected')
assert.ok(rejectedPost.reviewRejectionReason)
const resubmittedPost = await contentReviewMock.mockResubmitPost(
  rejectedPost.id,
  {
    content: '修改后的帖子',
    images: [{ fileId: 'review-file-1', url: 'mock://review-post.jpg' }],
  },
)
assert.equal(resubmittedPost.id, rejectedPost.id)
assert.equal(resubmittedPost.reviewStatus, 'pending')

const rejectedVote = await contentReviewMock.mockFetchVoteReviewDetail(
  'rejected-vote-1',
)
assert.equal(rejectedVote.reviewStatus, 'rejected')
const resubmittedVote = await contentReviewMock.mockResubmitVote(
  rejectedVote.id,
  {
    question: '修改后的投票',
    options: ['选项一', '选项二'],
    images: [],
  },
)
assert.equal(resubmittedVote.id, rejectedVote.id)
assert.equal(resubmittedVote.reviewStatus, 'pending')
assert.deepEqual(
  resubmittedVote.vote.options.map(option => option.text),
  ['选项一', '选项二'],
)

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

await communityMock.mockDeletePost(createdPost.id)
await assert.rejects(() => communityMock.mockFetchPostDetail(createdPost.id))

await communityMock.mockDeleteVote(createdVote.id)
await assert.rejects(() => voteMock.mockFetchVoteDetail(createdVote.id))

const catRanking = await petRankingMock.mockFetchPetRanking({
  period: 'week',
  category: 'cat',
})
assert.ok(catRanking.items.every(item => item.categoryL1Id === 'cat'))
assert.ok(catRanking.myPets.length > 0)

const generatedPet = await petMock.mockFetchPetDetail(catRanking.items[0].petId)
assert.ok(generatedPet.wall.layoutId)
assert.ok(generatedPet.photos.length >= 4)
assert.equal(generatedPet.reminder, undefined)
assert.equal(generatedPet.wallPublic, true)
assert.equal(generatedPet.isNeuteredVisible, false)
const singlePhotoWall = wallLayouts.createDefaultWall([{ id: 'cover-photo' }])
assert.equal(singlePhotoWall.layoutId, '1-a')
assert.deepEqual(singlePhotoWall.photoIds, ['cover-photo'])

const careRecords = await petMock.mockFetchCareRecords('pet-1')
assert.ok(careRecords.length > 0)
assert.ok(careRecords.every(record => !('nextDueAt' in record)))
const addedCareRecord = await petMock.mockAddCareRecord('pet-1', {
  type: 'vaccine',
  title: '提醒清理检查',
  happenedAt: '2026-11-16',
  nextDueAt: '2027-11-16',
})
assert.equal('nextDueAt' in addedCareRecord, false)

const updatedCareRecord = await petMock.mockUpdateCareRecord(
  'pet-1',
  addedCareRecord.id,
  {
    type: 'deworm',
    title: '提醒清理复查',
    productName: '检查用品',
    happenedAt: '2026-11-17',
  },
)
assert.equal(updatedCareRecord.id, addedCareRecord.id)
assert.equal(updatedCareRecord.type, 'deworm')

const initialTimeline = await petTimelineMock.mockFetchTimeline('pet-1')
assert.equal(initialTimeline.visibility, 'private')
assert.ok(initialTimeline.events.length > 0)
assert.ok(
  initialTimeline.events.some(
    event =>
      event.sourceId === addedCareRecord.id &&
      event.origin === 'care' &&
      event.title === '提醒清理复查' &&
      event.careType === 'deworm',
  ),
)

const createdTimelineEvent = await petTimelineMock.mockCreateTimelineEvent('pet-1', {
  title: '时间线自动检查',
  body: '检查新增、编辑与删除。',
  occurredAt: '2026-11-16T10:30:00+08:00',
  photos: [],
})
const updatedTimelineEvent = await petTimelineMock.mockUpdateTimelineEvent(
  'pet-1',
  createdTimelineEvent.id,
  {
    ...createdTimelineEvent,
    title: '时间线自动检查已更新',
  },
)
assert.equal(updatedTimelineEvent.title, '时间线自动检查已更新')

const publicTimeline = await petTimelineMock.mockUpdateTimelineVisibility(
  'pet-1',
  'public',
)
assert.equal(publicTimeline.visibility, 'public')
await petTimelineMock.mockUpdateTimelineVisibility('pet-1', 'private')
storage.delete('pets-me:token')
const privateTimelineForGuest = await petTimelineMock.mockFetchTimeline('pet-1')
assert.equal(privateTimelineForGuest.events.length, 0)
storage.set('pets-me:token', { value: 'mock-token' })

await petTimelineMock.mockDeleteTimelineEvent('pet-1', createdTimelineEvent.id)
const timelineAfterDelete = await petTimelineMock.mockFetchTimeline('pet-1')
assert.equal(
  timelineAfterDelete.events.some(
    event => event.id === createdTimelineEvent.id,
  ),
  false,
)

const careTimelineEvent = initialTimeline.events.find(
  event => event.sourceId === addedCareRecord.id,
)
await assert.rejects(
  () => petTimelineMock.mockDeleteTimelineEvent('pet-1', careTimelineEvent.id),
  /对应记录页/,
)
await petMock.mockDeleteCareRecord('pet-1', addedCareRecord.id)
const timelineAfterCareDelete = await petTimelineMock.mockFetchTimeline('pet-1')
assert.equal(
  timelineAfterCareDelete.events.some(
    event => event.sourceId === addedCareRecord.id,
  ),
  false,
)

const popularityBefore = await petRankingMock.mockFetchPetPopularity('pet-2')
assert.ok(popularityBefore.like.updatedAt)
const likedPet = await petRankingMock.mockTogglePetLike('pet-2', true)
const popularityAfter = await petRankingMock.mockFetchPetPopularity('pet-2')
assert.equal(likedPet.isLiked, true)
assert.equal(popularityAfter.like.isLiked, true)
assert.equal(
  popularityAfter.like.weeklyCount,
  popularityBefore.like.weeklyCount,
)

const updatedProfile = await profileMock.mockUpdateCurrentProfile({
  nickname: '资料检查用户',
  gender: 1,
  isGenderVisible: true,
  birthday: '',
  bio: '自动检查个性签名',
})
assert.equal(updatedProfile.gender, 1)
assert.equal(updatedProfile.isGenderVisible, true)

const publicProfile = await profileMock.mockFetchPublicProfile(
  updatedProfile.id,
)
assert.equal(publicProfile.nickname, '资料检查用户')
assert.equal(publicProfile.stats.followerCount, 12)
assert.equal(publicProfile.bio, '自动检查个性签名')

const policies = await policyMock.mockFetchPolicies()
assert.ok(policies.some(policy => policy.keyword === 'privacy'))
const privacyPolicy = await policyMock.mockFetchPolicyDetail('privacy')
assert.equal(privacyPolicy.keyword, 'privacy')
assert.ok(privacyPolicy.content)
await assert.rejects(
  () => policyMock.mockFetchPolicyDetail('unknown-policy'),
  error => error.code === 'POLICY_NOT_FOUND',
)

const userSearchByNickname = await profileMock.mockSearchUsers({
  query: '橘子',
})
assert.equal(userSearchByNickname.list[0]?.id, 'user-2')
const userSearchByNumber = await profileMock.mockSearchUsers({
  query: 'petsme1002',
})
assert.equal(userSearchByNumber.list[0]?.userNo, 'petsme1002')

const accessiblePets = await petMock.mockFetchPets()
assert.ok(
  accessiblePets.some(
    pet => pet.id === 'pet-3' && pet.myRole === 'member',
  ),
)
const ownerCoCare = await petMembersMock.mockFetchPetMembers('pet-1')
assert.equal(ownerCoCare.myRole, 'admin')
assert.equal(ownerCoCare.members.length, 0)
const boundCoCare = await petMembersMock.mockBindPetMember('pet-1', 'user-2')
assert.equal(boundCoCare.members[0].id, 'user-2')
await assert.rejects(
  () => petMembersMock.mockBindPetMember('pet-1', 'user-2'),
  /已经是/,
)
await assert.rejects(
  () => petMembersMock.mockBindPetMember('pet-1', 'mock-user-001'),
  /自己/,
)
await assert.rejects(
  () => petMembersMock.mockBindPetMember('pet-1', 'user-3'),
  /已有副养护人/,
)

const memberTimeline = await petTimelineMock.mockCreateTimelineEvent('pet-3', {
  title: '副养护人记录检查',
  body: '成员可以查看全部时间线并管理自己的记录。',
  occurredAt: '2026-11-17T09:00:00+08:00',
  visibility: 'private',
})
assert.equal(memberTimeline.createdById, 'mock-user-001')
const memberTimelineUpdated = await petTimelineMock.mockUpdateTimelineEvent(
  'pet-3',
  memberTimeline.id,
  {
    ...memberTimeline,
    title: '副养护人记录检查已更新',
    visibility: 'public',
  },
)
assert.equal(memberTimelineUpdated.visibility, 'public')
await petMembersMock.mockLeavePetCoCare('pet-3')
const accessibleAfterLeave = await petMock.mockFetchPets()
assert.equal(
  accessibleAfterLeave.some(pet => pet.id === 'pet-3'),
  false,
)

await assert.rejects(
  () => petMock.mockDeletePet('pet-5'),
  /没有权限/,
)

const disposablePet = await petMock.mockSavePet({
  name: '待删除宠物',
  categoryId: 'dog-4',
  gender: 'male',
})
await petMock.mockDeletePet(disposablePet.id)
await assert.rejects(() => petMock.mockFetchPetDetail(disposablePet.id))

const dogQuestions = await mbtiQuestionsMock.mockFetchMbtiQuestions({
  species: 'dog',
})
assert.equal(dogQuestions.length, 36)
const catQuestions = await mbtiQuestionsMock.mockFetchMbtiQuestions({
  species: 'cat',
})
assert.equal(catQuestions.length, 36)

// 每维固定 8 道基础题 + 1 道决胜题，对应 4 维随机抽 4 题、2:2 平局决胜的计分规则。
for (const dimension of ['E', 'A', 'B', 'N']) {
  const pool = dogQuestions.filter(question => question.dimension === dimension)
  assert.equal(pool.filter(question => !question.isTiebreaker).length, 8)
  assert.equal(pool.filter(question => question.isTiebreaker).length, 1)
  assert.ok(
    pool.every(question => question.options.length === 2),
    '每道题固定两个选项',
  )
}

// 16 型与 bitKey 一一对应，文案以 宠物MBTI-16型结果.md 为唯一事实源。
const mbtiTypeEntries = Object.entries(mbtiConstants.MBTI_RESULT_TYPES)
assert.equal(mbtiTypeEntries.length, 16)
assert.equal(
  new Set(mbtiTypeEntries.map(([, type]) => type.word)).size,
  16,
)
assert.deepEqual(Object.keys(mbtiConstants.MBTI_RESULT_TYPES).sort(), [
  '0000', '0001', '0010', '0011',
  '0100', '0101', '0110', '0111',
  '1000', '1001', '1010', '1011',
  '1100', '1101', '1110', '1111',
])
assert.equal(mbtiConstants.getMbtiResultType('1110').word, 'GOGO')
assert.equal(mbtiConstants.getMbtiResultType('1111').name, '脱缰风火轮')
assert.equal(mbtiConstants.getMbtiResultType('1100').word, 'SHADOW')
assert.equal(mbtiConstants.getMbtiResultType('0000').word, 'REST')
assert.equal(mbtiConstants.getMbtiResultType('0001').name, '睡不醒选手')
assert.ok(
  mbtiTypeEntries.every(
    ([bitKey, type]) => /^[01]{4}$/.test(bitKey)
      && type.word
      && type.name
      && type.portrait
      && type.advice
      && Array.isArray(type.tags)
      && type.tags.length > 0,
  ),
)

const trial = mbtiScoring.createMbtiTrial(dogQuestions, () => 0.5)
const answers = []
const dimensionCounts = {
  E: 0,
  A: 0,
  B: 0,
  N: 0,
}
trial.baseQuestions.forEach(question => {
  const pole = dimensionCounts[question.dimension] < 2 ? 'high' : 'low'
  const option = question.options.find(item => item.pole === pole)
  dimensionCounts[question.dimension] += 1
  answers.push({
    questionId: question.id,
    dimension: question.dimension,
    question: question.question,
    pole: option.pole,
    text: option.text,
    isTiebreaker: false,
  })
})

let tieBreaker = mbtiScoring.getNextMbtiTieBreaker(trial, answers)
while (tieBreaker) {
  const option = tieBreaker.options.find(item => item.pole === 'high')
  answers.push({
    questionId: tieBreaker.id,
    dimension: tieBreaker.dimension,
    question: tieBreaker.question,
    pole: option.pole,
    text: option.text,
    isTiebreaker: true,
  })
  tieBreaker = mbtiScoring.getNextMbtiTieBreaker(trial, answers)
}

const mbtiResult = mbtiScoring.calculateMbtiResult(trial, answers)
assert.ok(mbtiResult.typeCode)
assert.equal(mbtiResult.tieBreaks.length, 4)
assert.ok(
  Object.values(mbtiResult.percentages).every(
    percentage => percentage.high === 50 && percentage.low === 50,
  ),
)

const savedMbtiResult = await mbtiMock.mockSaveMbtiResult({
  petId: 'pet-1',
  result: mbtiResult,
})
assert.ok(savedMbtiResult.id)
const mbtiHistory = await mbtiMock.mockFetchMbtiResults('pet-1')
assert.equal(mbtiHistory.length, 1)
const petWithMbti = await petMock.mockFetchPetDetail('pet-1')
assert.equal(petWithMbti.mbti.typeCode, mbtiResult.typeCode)

const messages = await messageMock.mockFetchMessages()
assert.ok(messages.length > 0)
assert.ok(messages.every(message => message.type !== 'service'))

const initialUserSettings = await userSettingsMock.mockFetchUserSettings()
assert.equal(initialUserSettings.themeKey, null)
const savedUserSettings = await userSettingsMock.mockUpdateUserSettings({
  themeKey: 'theme-03',
})
assert.equal(savedUserSettings.themeKey, 'theme-03')
assert.ok(savedUserSettings.updatedAt)
await assert.rejects(
  () => userSettingsMock.mockUpdateUserSettings({ themeKey: 'unknown' }),
  error => error?.code === 'INVALID_THEME_PRESET',
)
await assert.rejects(
  () => userSettingsMock.mockUpdateUserSettings({ themeKey: 'theme-04' }),
  error => error?.code === 'INVALID_THEME_PRESET',
)

console.log('profile, community, vote, pet category, MBTI and settings mock flows OK')
