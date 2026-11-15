import { MOCK_IMAGE_URLS } from '../imageAssets.js'
import {
  MockError,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { currentOwner, pets } from './petProfiles.js'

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

const SPECIES_PETS = Object.freeze({
  cat: [
    ['年糕', '中华田园猫'],
    ['桃桃', '布偶猫'],
    ['小橘', '中华田园猫'],
    ['团子', '英国短毛猫'],
    ['糯米', '中华田园猫'],
  ],
  dog: [
    ['奶盖', '金毛寻回犬'],
    ['阿福', '柯基'],
    ['馒头', '柴犬'],
    ['乐乐', '拉布拉多'],
    ['小麦', '贵宾犬'],
  ],
  bird: [
    ['青豆', '小型鹦鹉'],
    ['啾啾', '文鸟'],
    ['小枝', '玄凤鹦鹉'],
    ['团团', '虎皮鹦鹉'],
    ['小羽', '文鸟'],
  ],
  fish: [
    ['泡泡', '金鱼'],
    ['蓝蓝', '斗鱼'],
    ['小金', '金鱼'],
    ['游游', '灯科鱼'],
    ['小满', '斗鱼'],
  ],
  rabbit: [
    ['米粒', '垂耳兔'],
    ['棉花', '侏儒兔'],
    ['小白', '垂耳兔'],
    ['糯糯', '荷兰兔'],
    ['小耳', '混血兔'],
  ],
  hamster: [
    ['布丁', '金丝熊'],
    ['花生', '三线仓鼠'],
    ['瓜子', '金丝熊'],
    ['小丸', '布丁仓鼠'],
    ['奶糖', '银狐仓鼠'],
  ],
  turtle: [
    ['慢慢', '陆龟'],
    ['小石', '巴西龟'],
    ['圆圆', '陆龟'],
    ['苔苔', '草龟'],
    ['阿稳', '陆龟'],
  ],
  lizard: [
    ['小斑', '豹纹守宫'],
    ['青苔', '睫角守宫'],
    ['点点', '豹纹守宫'],
    ['阿叶', '石龙子'],
    ['小龙', '鬃狮蜥'],
  ],
  'guinea-pig': [
    ['三花', '豚鼠'],
    ['燕麦', '长毛豚鼠'],
    ['团团', '豚鼠'],
    ['阿草', '短毛豚鼠'],
    ['米糕', '长毛豚鼠'],
  ],
})

const WEEK_SCORES = [1286, 1034, 927, 806, 702]
const MONTH_SCORES = [5908, 4620, 3810, 3606, 3012]
const likedPetIds = new Set()

function createRankingPets() {
  const generated = []

  Object.entries(SPECIES_PETS).forEach(([species, entries], speciesIndex) => {
    entries.forEach(([name, breed], index) => {
      generated.push({
        id: `${species}-ranking-${index + 1}`,
        ownerId: `ranking-owner-${speciesIndex}-${index}`,
        owner: {
          id: `ranking-owner-${speciesIndex}-${index}`,
          nickname: ['小满', '小林', '阿洛', '阿青', '木木'][index],
          avatarUrl: MOCK_IMAGE_URLS.petPhoto,
        },
        name,
        species,
        breed,
        gender: index % 2 ? 'female' : 'male',
        birthday: `202${Math.min(4, index + 1)}-0${(index % 8) + 1}-16`,
        homeDate: `202${Math.min(5, index + 2)}-0${(index % 8) + 2}-02`,
        personality: index % 2 ? ['安静', '好奇'] : ['亲人', '活泼'],
        intro: '把平凡的小日子，过成一起喜欢的样子。',
        mbti: index === 0 ? 'INFP' : '',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
        photos: Array.from({ length: 4 }, (_, photoIndex) => ({
          id: `${species}-ranking-photo-${index + 1}-${photoIndex + 1}`,
          url: MOCK_IMAGE_URLS.petPhoto,
          width: 900,
          height: 1200,
        })),
        week: WEEK_SCORES[index] - speciesIndex * 23,
        month: MONTH_SCORES[index] - speciesIndex * 61,
        totalLikes: 8200 - speciesIndex * 87 - index * 340,
        thisWeekLikes: Math.max(62, 318 - speciesIndex * 12 - index * 21),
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
  return {
    layoutId: preferred.length >= 4 ? '4-a' : '3-a',
    mode: 'multi',
    photoIds: preferred.map(photo => photo.id),
    singlePhotoId: photos[0]?.id || '',
    gap: 3,
  }
}

function rankItems(period, species) {
  const source = petPool.filter(
    pet => species === 'all' || pet.species === species,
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
      breed: pet.breed,
      species: pet.species,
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
  species = 'all',
} = {}) {
  await waitForMock()
  throwIfMockError('Mock 人气榜加载失败')
  if (!PERIOD_SNAPSHOTS[period]) {
    throw new MockError('榜单周期不存在', { code: 'INVALID_PERIOD' })
  }

  const items = rankItems(period, species)
  return {
    period,
    species,
    ...PERIOD_SNAPSHOTS[period],
    items,
    myPets: hasCurrentSession()
      ? items.filter(item => item.ownerId === currentOwner.id)
      : [],
  }
}

export async function mockFetchPetPopularity(petId) {
  await waitForMock()
  throwIfMockError('Mock 获赞统计加载失败')
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })

  const weeklyItems = rankItems('week', pet.species)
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
          species: pet.species,
          ...PERIOD_SNAPSHOTS.week,
        }
      : {
          isRanked: false,
          rank: 0,
          likeCount: 0,
          species: pet.species,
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
