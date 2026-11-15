import { MOCK_IMAGE_URLS } from '../imageAssets.js'
import { petGalleries } from './communityGalleries.js'

// 同一张 Mock 图通过不同展示尺寸模拟信息流的照片比例。
export const images = [
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 627,
  },
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 418,
  },
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 300,
  },
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 627,
  },
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 300,
  },
  {
    coverUrl: MOCK_IMAGE_URLS.petPhoto,
    imageWidth: 418,
    imageHeight: 418,
  },
]

export const authors = [
  {
    id: 'user-1',
    nickname: '豆包今天很乖',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
  },
  {
    id: 'user-2',
    nickname: '橘子汽水',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
  },
  {
    id: 'user-3',
    nickname: '遛狗员小林',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
  },
]

const now = Date.now()
const minutesAgo = minutes => new Date(now - minutes * 60000).toISOString()
const postSeed = [
  [4, '今天的工作：躺好，等太阳来。', 'dog', 128, 0],
  [1, '下楼五分钟，快乐一整天。', 'dog', 86, 2],
  [2, '安静的小朋友，也有自己的小脾气。', 'exotic', 42, 1],
  [3, '窗边是它最喜欢的座位。', 'cat', 203, 0],
  [4, '路还是那条路，每次都像第一次。', 'dog', 97, 2],
  [5, '早上好，今天也被它叫醒了。', 'exotic', 65, 1],
  [0, '今天的工作：躺好，等太阳来。', 'cat', 118, 0],
  [0, '它把每一个普通下午，都过得很认真。', 'cat', 74, 1],
]

export const imagePosts = postSeed.map(
  ([imageIndex, content, categoryL1Id, likeCount, authorIndex], index) => {
    const image = images[imageIndex]
    const galleryKey =
      categoryL1Id === 'cat' || categoryL1Id === 'dog'
        ? categoryL1Id
        : 'other'
    const gallery = [image, ...petGalleries[galleryKey]].slice(0, 3)
    const linkedPets = [
      {
        id: 'pet-1',
        name: '豆包',
        categoryId: 'dog-4',
        category: {
          id: 'dog-4',
          name: '柯基犬',
          firstLevel: { id: 'dog', name: '狗狗' },
        },
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
      {
        id: 'pet-2',
        name: '栗子',
        categoryId: 'cat-1',
        category: {
          id: 'cat-1',
          name: '狸花猫',
          firstLevel: { id: 'cat', name: '猫咪' },
        },
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
    ]
    return {
      id: `post-${index + 1}`,
      cardType: 'image',
      content,
      ...image,
      images: gallery.map(item => ({
        url: item.coverUrl,
        width: item.imageWidth,
        height: item.imageHeight,
      })),
      categoryL1Id,
      author: authors[authorIndex],
      likeCount,
      isLiked: false,
      body: [
        '把毯子铺好，它就知道今天的好位置在哪里。',
        '最近发现，陪它发呆也是一件很正经的事。太阳慢慢走，它慢慢睡，我也跟着慢下来。',
      ].join('\n\n'),
      tags: [
        categoryL1Id === 'cat' ? '#猫猫日常' : '#宠物日常',
        '#陪伴的意义',
      ],
      linkedPet: linkedPets[index % linkedPets.length],
      createdAt: minutesAgo((index + 1) * 37),
      reviewStatus: 'published',
    }
  },
)

const voteSeed = [
  {
    id: 'vote-1',
    question: '周末应该带它去公园还是在家休息？',
    options: [
      { id: 'option-1', text: '去公园撒欢', voteCount: 18 },
      { id: 'option-2', text: '在家安心休息', voteCount: 11 },
    ],
    reasonCount: 6,
    images: images.slice(0, 2).map(image => ({
      url: image.coverUrl,
      width: image.imageWidth,
      height: image.imageHeight,
    })),
    author: authors[0],
    categoryL1Id: 'dog',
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
    images: images.slice(3, 6).map(image => ({
      url: image.coverUrl,
      width: image.imageWidth,
      height: image.imageHeight,
    })),
    author: authors[1],
    categoryL1Id: 'cat',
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
    images: images.slice(4, 6).map(image => ({
      url: image.coverUrl,
      width: image.imageWidth,
      height: image.imageHeight,
    })),
    author: authors[2],
    categoryL1Id: 'dog',
    createdAt: minutesAgo(84),
    endsAt: new Date(now + 72 * 3600000).toISOString(),
  },
  {
    id: 'vote-4',
    question: '下一次短途旅行，最想带它去哪里？',
    options: [
      { id: 'option-8', text: '近郊草地', voteCount: 12 },
      { id: 'option-9', text: '宠物友好的民宿', voteCount: 9 },
      { id: 'option-10', text: '城市公园', voteCount: 4 },
      { id: 'option-11', text: '就在家附近散步', voteCount: 7 },
    ],
    reasonCount: 2,
    images: [
      {
        url: MOCK_IMAGE_URLS.petPhoto,
        width: 418,
        height: 418,
      },
    ],
    author: authors[0],
    categoryL1Id: 'exotic',
    createdAt: minutesAgo(96),
    endsAt: new Date(now + 72 * 3600000).toISOString(),
  },
  {
    id: 'vote-5',
    question: '下雨天遛狗，你会怎么安排？',
    options: [
      { id: 'option-12', text: '穿雨衣照常出门', voteCount: 8 },
      { id: 'option-13', text: '在家玩嗅闻游戏', voteCount: 13 },
      { id: 'option-14', text: '看雨势再决定', voteCount: 6 },
    ],
    reasonCount: 2,
    images: [],
    author: authors[1],
    categoryL1Id: 'dog',
    createdAt: minutesAgo(132),
    endsAt: new Date(now + 24 * 3600000).toISOString(),
  },
]

export const votePosts = voteSeed.map(vote => ({
  id: vote.id,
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
    totalVotes: vote.options.reduce(
      (total, option) => total + option.voteCount,
      0,
    ),
  },
}))

export const feedItems = [
  imagePosts[0],
  imagePosts[1],
  votePosts[0],
  imagePosts[2],
  votePosts[3],
  imagePosts[3],
  votePosts[1],
  votePosts[4],
  imagePosts[4],
  imagePosts[5],
  imagePosts[6],
  votePosts[2],
  imagePosts[7],
]

export const voteReasons = voteSeed.flatMap(vote =>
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
