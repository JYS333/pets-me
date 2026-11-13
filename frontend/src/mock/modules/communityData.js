export const defaultAvatar = '/static/images/default-avatar.png'

export const images = [
  {
    coverUrl: '/static/images/mock-cat-sun.jpg',
    imageWidth: 418,
    imageHeight: 627,
  },
  {
    coverUrl: '/static/images/mock-dog-golden-square.jpg',
    imageWidth: 418,
    imageHeight: 418,
  },
  {
    coverUrl: '/static/images/mock-rabbit-wide.jpg',
    imageWidth: 418,
    imageHeight: 300,
  },
  {
    coverUrl: '/static/images/mock-cat-window-photo.jpg',
    imageWidth: 418,
    imageHeight: 627,
  },
  {
    coverUrl: '/static/images/mock-corgi-wide.jpg',
    imageWidth: 418,
    imageHeight: 300,
  },
  {
    coverUrl: '/static/images/mock-parrot-square.jpg',
    imageWidth: 418,
    imageHeight: 418,
  },
]

export const authors = [
  {
    id: 'user-1',
    nickname: '豆包今天很乖',
    avatarUrl: '/static/images/mock-cat-sun.jpg',
  },
  {
    id: 'user-2',
    nickname: '橘子汽水',
    avatarUrl: '/static/images/mock-rabbit-wide.jpg',
  },
  {
    id: 'user-3',
    nickname: '遛狗员小林',
    avatarUrl: '/static/images/mock-dog-golden-square.jpg',
  },
]

const now = Date.now()
const minutesAgo = minutes => new Date(now - minutes * 60000).toISOString()
const postSeed = [
  ['corgi-wide', '今天的工作：躺好，等太阳来。', 'dog', 128, 0],
  ['dog-golden-square', '下楼五分钟，快乐一整天。', 'dog', 86, 2],
  ['rabbit-wide', '安静的小朋友，也有自己的小脾气。', 'other', 42, 1],
  ['cat-window-photo', '窗边是它最喜欢的座位。', 'cat', 203, 0],
  ['corgi-wide', '路还是那条路，每次都像第一次。', 'dog', 97, 2],
  ['parrot-square', '早上好，今天也被它叫醒了。', 'other', 65, 1],
  ['cat-sun', '今天的工作：躺好，等太阳来。', 'cat', 118, 0],
  ['cat-sun', '它把每一个普通下午，都过得很认真。', 'cat', 74, 1],
]

export const imagePosts = postSeed.map(
  ([imageKey, content, species, likeCount, authorIndex], index) => {
    const image = images.find(item => item.coverUrl.includes(imageKey))
    const linkedPets = [
      {
        id: 'pet-1',
        name: '豆包',
        breed: '柯基',
        avatarUrl: '/static/images/mock-corgi-photo.jpg',
      },
      {
        id: 'pet-2',
        name: '栗子',
        breed: '中华田园猫',
        avatarUrl: '/static/images/mock-cat-window-photo.jpg',
      },
    ]
    return {
      id: `post-${index + 1}`,
      cardType: 'image',
      content,
      ...image,
      species,
      author: authors[authorIndex],
      likeCount,
      isLiked: false,
      body: [
        '把毯子铺好，它就知道今天的好位置在哪里。',
        '最近发现，陪它发呆也是一件很正经的事。太阳慢慢走，它慢慢睡，我也跟着慢下来。',
      ].join('\n\n'),
      tags: [
        species === 'cat' ? '#猫猫日常' : '#宠物日常',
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

export const votePosts = voteSeed.map(vote => ({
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
  imagePosts[3],
  votePosts[1],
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
