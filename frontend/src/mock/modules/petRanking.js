import { MOCK_IMAGE_URLS } from '../imageAssets.js'
import {
  MockError,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { currentOwner, pets } from './petProfiles.js'
import { findMockPetCategory } from './petCategories.js'

const PERIOD_SNAPSHOTS = Object.freeze({
  week: {
    periodStart: '2026-11-02',
    periodEnd: '2026-11-08',
    publishedAt: '2026-11-09T03:00:00+08:00',
  },
  month: {
    periodStart: '2026-10-01',
    periodEnd: '2026-10-31',
    publishedAt: '2026-11-01T03:00:00+08:00',
  },
})

const CATEGORY_PETS = Object.freeze({
  cat: [
    ['年糕', 'cat-1'],
    ['桃桃', 'cat-13'],
    ['小橘', 'cat-2'],
    ['团子', 'cat-11'],
    ['糯米', 'cat-1'],
  ],
  dog: [
    ['奶盖', 'dog-5'],
    ['阿福', 'dog-4'],
    ['馒头', 'dog-15'],
    ['乐乐', 'dog-6'],
    ['小麦', 'dog-2'],
  ],
  bird: [
    ['青豆', 'bird-1'],
    ['啾啾', 'bird-4'],
    ['小枝', 'bird-2'],
    ['团团', 'bird-1'],
    ['小羽', 'bird-4'],
  ],
  aquatic: [
    ['泡泡', 'aquatic-1'],
    ['蓝蓝', 'aquatic-3'],
    ['小金', 'aquatic-1'],
    ['游游', 'aquatic-5'],
    ['小满', 'aquatic-3'],
  ],
  rabbit: [
    ['米粒', 'rabbit-1'],
    ['棉花', 'rabbit-2'],
    ['小白', 'rabbit-1'],
    ['糯糯', 'rabbit-6'],
    ['小耳', 'rabbit-6'],
  ],
  rodent: [
    ['布丁', 'rodent-1'],
    ['花生', 'rodent-2'],
    ['瓜子', 'rodent-1'],
    ['小丸', 'rodent-6'],
    ['奶糖', 'rodent-6'],
  ],
  reptile: [
    ['小斑', 'reptile-1'],
    ['青苔', 'reptile-2'],
    ['点点', 'reptile-1'],
    ['阿叶', 'reptile-13'],
    ['小龙', 'reptile-3'],
  ],
  'chinchilla-guinea-pig': [
    ['三花', 'chinchilla-guinea-pig-2'],
    ['燕麦', 'chinchilla-guinea-pig-2'],
    ['团团', 'chinchilla-guinea-pig-2'],
    ['毛球', 'chinchilla-guinea-pig-1'],
    ['灰灰', 'chinchilla-guinea-pig-1'],
  ],
  exotic: [
    ['团子', 'exotic-1'],
    ['阿刺', 'exotic-3'],
    ['雪球', 'exotic-2'],
    ['小袋', 'exotic-1'],
    ['绒绒', 'exotic-4'],
  ],
})

const WEEK_SCORES = [1286, 1034, 927, 806, 702]
const MONTH_SCORES = [5908, 4620, 3810, 3606, 3012]
const likedPetIds = new Set()

function createRankingPets() {
  const generated = []

  Object.entries(CATEGORY_PETS).forEach(([categoryL1Id, entries], categoryIndex) => {
    entries.forEach(([name, categoryId], index) => {
      const category = findMockPetCategory(categoryId)
      generated.push({
        id: `${categoryL1Id}-ranking-${index + 1}`,
        ownerId: `ranking-owner-${categoryIndex}-${index}`,
        owner: {
          id: `ranking-owner-${categoryIndex}-${index}`,
          nickname: ['小满', '小林', '阿洛', '阿青', '木木'][index],
          avatarUrl: MOCK_IMAGE_URLS.petPhoto,
        },
        name,
        categoryId,
        categoryL1Id,
        categoryName: category?.name || '其他',
        gender: index % 2 ? 'female' : 'male',
        birthday: `202${Math.min(4, index + 1)}-0${(index % 8) + 1}-16`,
        homeDate: `202${Math.min(5, index + 2)}-0${(index % 8) + 2}-02`,
        personality: index % 2 ? ['安静', '好奇'] : ['亲人', '活泼'],
        intro: '把平凡的小日子，过成一起喜欢的样子。',
        mbti: null,
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
        photos: Array.from({ length: 4 }, (_, photoIndex) => ({
          id: `${categoryL1Id}-ranking-photo-${index + 1}-${photoIndex + 1}`,
          url: MOCK_IMAGE_URLS.petPhoto,
          width: 900,
          height: 1200,
        })),
        week: WEEK_SCORES[index] - categoryIndex * 23,
        month: MONTH_SCORES[index] - categoryIndex * 61,
        totalLikes: 8200 - categoryIndex * 87 - index * 340,
        thisWeekLikes: Math.max(62, 318 - categoryIndex * 12 - index * 21),
      })
    })
  })

  return generated
}

const OWNED_PET_METRICS = Object.freeze({
  'pet-1': { week: 778, month: 3428, totalLikes: 6120, thisWeekLikes: 206 },
  'pet-2': { week: 842, month: 3716, totalLikes: 7358, thisWeekLikes: 248 },
  'pet-3': { week: 914, month: 4024, totalLikes: 7920, thisWeekLikes: 271 },
  'pet-4': { week: 736, month: 3260, totalLikes: 5412, thisWeekLikes: 184 },
  'pet-5': { week: 665, month: 2886, totalLikes: 4380, thisWeekLikes: 152 },
})

const rankingPets = createRankingPets()
const petPool = [
  ...pets.map(pet => ({
    ...pet,
    categoryL1Id: findMockPetCategory(pet.categoryId)?.firstLevel?.id || '',
    categoryName: findMockPetCategory(pet.categoryId)?.name || '其他',
    ...(OWNED_PET_METRICS[pet.id] || {}),
  })),
  ...rankingPets,
]

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function createWall(pet) {
  const photos = pet.photos || []
  const preferred = photos.slice(0, 4)
  const layoutId = preferred.length === 1
    ? '1-a'
    : preferred.length >= 4
      ? '4-a'
      : '3-a'
  return {
    layoutId,
    mode: 'multi',
    photoIds: preferred.map(photo => photo.id),
    singlePhotoId: photos[0]?.id || '',
    gap: 3,
  }
}

function rankItems(period, category) {
  const source = petPool.filter(
    pet => category === 'all' || pet.categoryL1Id === category,
  )
  const sorted = [...source].sort((left, right) => right[period] - left[period])
  let currentRank = 0
  let previousScore = null

  return sorted.map((pet, index) => {
    if (pet[period] !== previousScore) currentRank = index + 1
    previousScore = pet[period]
    return {
      rank: currentRank,
      petId: pet.id,
      ownerId: pet.ownerId,
      name: pet.name,
      categoryId: pet.categoryId,
      categoryName: pet.categoryName,
      categoryL1Id: pet.categoryL1Id,
      photoUrl: pet.avatarUrl,
      likeCount: pet[period],
    }
  })
}

function findPet(petId) {
  const pet = petPool.find(item => item.id === petId)
  return pet ? clone(pet) : null
}

function hasCurrentSession() {
  const tokenRecord = uni.getStorageSync('pets-me:token')
  return Boolean(tokenRecord?.value)
}

export async function mockFetchPetRanking({
  period = 'week',
  category = 'all',
} = {}) {
  await waitForMock()
  throwIfMockError('Mock 人气榜加载失败')
  if (!PERIOD_SNAPSHOTS[period]) {
    throw new MockError('榜单周期不存在', { code: 'INVALID_PERIOD' })
  }

  const items = rankItems(period, category)
  return {
    period,
    category,
    ...PERIOD_SNAPSHOTS[period],
    items,
    myPets: hasCurrentSession()
      ? items.filter(item => item.ownerId === currentOwner.id)
      : [],
  }
}

export async function mockFetchPetPopularity(petId) {
  await waitForMock()
  throwIfMockError('Mock 喜爱统计加载失败')
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })

  const weeklyItems = rankItems('week', pet.categoryL1Id)
  const weeklyRank = weeklyItems.find(item => item.petId === petId)
  return {
    like: {
      isLiked: likedPetIds.has(petId),
      weeklyCount: pet.thisWeekLikes,
      totalCount: pet.totalLikes,
      weekStart: '2026-11-09',
      weekEnd: '2026-11-15',
      updatedAt: '2026-11-15T03:00:00+08:00',
    },
    weeklyRank: weeklyRank
      ? {
          isRanked: true,
          rank: weeklyRank.rank,
          likeCount: weeklyRank.likeCount,
          categoryL1Id: pet.categoryL1Id,
          categoryName: pet.categoryName,
          ...PERIOD_SNAPSHOTS.week,
        }
      : {
          isRanked: false,
          rank: 0,
          likeCount: 0,
          categoryL1Id: pet.categoryL1Id,
          categoryName: pet.categoryName,
          ...PERIOD_SNAPSHOTS.week,
        },
  }
}

export async function mockTogglePetLike(petId, liked) {
  await waitForMock()
  throwIfMockError('Mock 点赞失败')
  if (!findPet(petId)) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })

  if (liked) likedPetIds.add(petId)
  else likedPetIds.delete(petId)

  return {
    isLiked: likedPetIds.has(petId),
    changedAt: new Date().toISOString(),
  }
}

export function getMockRankingPet(petId) {
  return findPet(petId)
}

export { createWall }
