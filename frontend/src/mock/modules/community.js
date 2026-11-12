import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
const defaultAvatar = '/static/images/default-avatar.png'
const images = [
  {
    coverUrl: '/static/images/mock-corgi.png',
    imageWidth: 900,
    imageHeight: 1200,
  },
  {
    coverUrl: '/static/images/mock-cat-window.png',
    imageWidth: 900,
    imageHeight: 1200,
  },
  {
    coverUrl: '/static/images/mock-dog-park.png',
    imageWidth: 900,
    imageHeight: 1200,
  },
  {
    coverUrl: '/static/images/mock-cat-plant.png',
    imageWidth: 900,
    imageHeight: 1200,
  },
]

const authors = [
  { id: 'user-1', nickname: '豆包今天很乖', avatarUrl: defaultAvatar },
  { id: 'user-2', nickname: '橘子汽水', avatarUrl: defaultAvatar },
  { id: 'user-3', nickname: '遛狗员小林', avatarUrl: defaultAvatar },
]
const now = Date.now()
const minutesAgo = minutes => new Date(now - minutes * 60000).toISOString()

const postSeed = [
  ['corgi', '今天第一次学会在电梯里安静坐好，奖励一根小零食。', 'cat', 12, 1],
  ['cat-window', '午后晒太阳的固定位置，谁来了都不肯让。', 'cat', 31, 4],
  ['dog-park', '周末公园散步，遇到了一只同样喜欢捡球的朋友。', 'dog', 18, 1],
  ['cat-plant', '新买的绿植被它当成了秘密基地。', 'cat', 26, 0],
  ['corgi', '洗完澡之后毛发蓬松得像一颗小面包。', 'dog', 43, 1],
  ['dog-park', '天气刚好，适合在草地上多待一会儿。', 'dog', 9, 2],
  ['cat-window', '它好像知道今天会下雨，一直守在窗边。', 'cat', 57, 2],
  ['cat-plant', '每次拍照都要凑过来检查一下镜头。', 'cat', 14, 0],
]

const imagePosts = postSeed.map(([imageKey, content, species, likeCount, authorIndex], index) => {
  const image = images.find(item => item.coverUrl.includes(imageKey))
  return {
    id: `post-${index + 1}`,
    cardType: 'image',
    content,
    ...image,
    species,
    author: authors[authorIndex],
    likeCount,
    isLiked: false,
    createdAt: minutesAgo((index + 1) * 37),
    reviewStatus: 'published',
  }
})

const voteSeed = [
  {
    id: 'vote-1',
    question: '周末应该带它去公园还是在家休息？',
    options: [
      { id: 'option-1', text: '去公园撒欢', voteCount: 18 },
      { id: 'option-2', text: '在家安心休息', voteCount: 11 },
    ],
    reasonCount: 6,
    author: authors[0],
    species: 'dog',
    createdAt: minutesAgo(20),
    endsAt: new Date(now + 24 * 3600000).toISOString(),
  },
  {
    id: 'vote-2',
    question: '新猫窝放在客厅还是卧室更合适？',
    options: [
      { id: 'option-3', text: '客厅靠窗', voteCount: 7 },
      { id: 'option-4', text: '卧室床边', voteCount: 9 },
      { id: 'option-5', text: '两个都放', voteCount: 4 },
    ],
    reasonCount: 3,
    author: authors[1],
    species: 'cat',
    createdAt: minutesAgo(52),
    endsAt: new Date(now + 48 * 3600000).toISOString(),
  },
  {
    id: 'vote-3',
    question: '第一次剪指甲，应该自己来还是去店里？',
    options: [
      { id: 'option-6', text: '自己慢慢来', voteCount: 5 },
      { id: 'option-7', text: '找专业店员', voteCount: 16 },
    ],
    reasonCount: 4,
    author: authors[2],
    species: 'dog',
    createdAt: minutesAgo(84),
    endsAt: new Date(now + 72 * 3600000).toISOString(),
  },
]

const votePosts = voteSeed.map(vote => ({
  id: vote.id,
  cardType: 'vote',
  span: 2,
  species: vote.species,
  author: vote.author,
  createdAt: vote.createdAt,
  reviewStatus: 'published',
  vote: {
    ...vote,
    hasVoted: false,
    selectedOptionId: '',
    totalVotes: vote.options.reduce((total, option) => total + option.voteCount, 0),
  },
}))

const feedItems = [
  imagePosts[0],
  imagePosts[1],
  votePosts[0],
  imagePosts[2],
  imagePosts[3],
  votePosts[1],
  imagePosts[4],
  imagePosts[5],
  imagePosts[6],
  votePosts[2],
  imagePosts[7],
]

const voteReasons = voteSeed.flatMap(vote =>
  Array.from({ length: vote.reasonCount }, (_, index) => ({
    id: `${vote.id}-reason-${index + 1}`,
    voteId: vote.id,
    optionId: vote.options[index % vote.options.length].id,
    optionText: vote.options[index % vote.options.length].text,
    reason: [
      '看它今天的状态，精神好就多出去走走。',
      '我更倾向稳定一点的安排，不容易累。',
      '两个都试试，看它自己更喜欢哪个。',
    ][index % 3],
    user: authors[index % authors.length],
    createdAt: minutesAgo(index * 11 + 2),
  })),
)

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function filterByCategory(items, category) {
  return category && category !== 'all'
    ? items.filter(item => item.species === category)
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
    category = 'all',
    sort = 'recommended',
    query = '',
  } = params
  let list = filterByCategory(feedItems, category)
  list = filterByQuery(list, query)
  list = list.filter(item => {
    if (item.hiddenByMe) return false
    if (item.cardType === 'vote' && item.vote?.hasVoted) return false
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
  return clone(post)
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

export async function mockDismissVote(voteId) {
  await waitForMock()
  throwIfMockError('Mock 操作失败')
  const post = votePosts.find(item => item.id === voteId)
  if (post) post.hiddenByMe = true
  return { success: true }
}

export async function mockFetchMyPosts() {
  await waitForMock()
  throwIfMockError('Mock 我的帖子加载失败')
  return clone(imagePosts.slice(0, 3))
}

export async function mockCreatePost(payload) {
  await waitForMock()
  throwIfMockError('Mock 发布失败')
  const image = payload.images?.[0] || images[0]
  const post = {
    id: `post-${Date.now()}`,
    cardType: 'image',
    span: 1,
    content: payload.content?.trim() || '分享了一张新的宠物照片',
    coverUrl: image.url || image.tempFilePath || images[0].coverUrl,
    imageWidth: image.width || image.imageWidth || 900,
    imageHeight: image.height || image.imageHeight || 1200,
    species: payload.petSpecies || 'other',
    petId: payload.petId || '',
    author: {
      id: 'mock-user-001',
      nickname: 'pets-me新用户',
      avatarUrl: defaultAvatar,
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
