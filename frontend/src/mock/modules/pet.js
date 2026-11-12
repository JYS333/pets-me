import {
  MockError,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

let petSequence = 2

const pets = [
  {
    id: 'pet-1',
    name: '豆包',
    species: 'dog',
    breed: '柯基',
    gender: 'male',
    birthday: '2023-05-16',
    homeDate: '2023-07-02',
    neutered: true,
    personality: ['粘人', '爱散步'],
    avatarUrl: '/static/images/mock-corgi.png',
    reminder: {
      nextCareDate: new Date(Date.now() + 4 * 86400000).toISOString(),
      status: 'soon',
      label: '4 天后疫苗到期',
    },
  },
  {
    id: 'pet-2',
    name: '栗子',
    species: 'cat',
    breed: '中华田园猫',
    gender: 'female',
    birthday: '2022-10-08',
    homeDate: '2023-01-04',
    neutered: true,
    personality: ['安静', '爱晒太阳'],
    avatarUrl: '/static/images/mock-cat-window.png',
    reminder: {
      nextCareDate: null,
      status: 'normal',
      label: '暂无到期提醒',
    },
  },
]

const careRecords = [
  {
    id: 'care-1',
    petId: 'pet-1',
    type: 'vaccine',
    title: '狂犬疫苗',
    productName: '年度加强针',
    happenedAt: '2026-10-18',
    nextDueAt: new Date(Date.now() + 4 * 86400000).toISOString(),
  },
  {
    id: 'care-2',
    petId: 'pet-1',
    type: 'deworm',
    title: '体内驱虫',
    productName: '常规驱虫药',
    happenedAt: '2026-10-02',
    nextDueAt: '2027-01-02',
  },
]

const timeline = [
  {
    id: 'timeline-1',
    petId: 'pet-1',
    happenedAt: '2026-10-18T09:30:00+08:00',
    content: '打完疫苗还是很勇敢，回家奖励了小零食。',
    imageUrl: '/static/images/mock-corgi.png',
  },
  {
    id: 'timeline-2',
    petId: 'pet-1',
    happenedAt: '2026-09-12T17:20:00+08:00',
    content: '第一次学会把球叼回来。',
    imageUrl: '/static/images/mock-dog-park.png',
  },
]

const milestones = [
  {
    id: 'milestone-1',
    petId: 'pet-1',
    type: 'home',
    happenedAt: '2023-07-02',
    title: '来到家里',
    description: '从此有了自己的小窝。',
    imageUrl: '',
  },
  {
    id: 'milestone-2',
    petId: 'pet-1',
    type: 'growth',
    happenedAt: '2024-05-16',
    title: '一岁生日',
    description: '第一次认真准备了生日蛋糕。',
    imageUrl: '/static/images/mock-corgi.png',
  },
]

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export async function mockFetchPets() {
  await waitForMock()
  throwIfMockError('Mock 宠物列表加载失败')
  return clone(pets)
}

export async function mockFetchPetDetail(petId) {
  await waitForMock()
  throwIfMockError('Mock 宠物资料加载失败')
  const pet = pets.find(item => item.id === petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  return clone(pet)
}

export async function mockSavePet(payload) {
  await waitForMock()
  throwIfMockError('Mock 宠物保存失败')

  if (payload.id) {
    const index = pets.findIndex(item => item.id === payload.id)
    if (index < 0) throw new MockError('宠物不存在')
    pets[index] = { ...pets[index], ...payload }
    return clone(pets[index])
  }

  if (pets.length >= 3) {
    throw new MockError('最多只能添加 3 只宠物', { code: 'PET_LIMIT' })
  }

  petSequence += 1
  const pet = {
    id: `pet-${petSequence}`,
    avatarUrl: '/static/images/default-avatar.png',
    reminder: {
      nextCareDate: null,
      status: 'normal',
      label: '暂无到期提醒',
    },
    ...payload,
  }
  pets.push(pet)
  return clone(pet)
}

export async function mockFetchCareRecords(petId) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录加载失败')
  return clone(careRecords.filter(item => item.petId === petId))
}

export async function mockAddCareRecord(petId, payload) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录保存失败')
  if (!payload.title?.trim()) {
    throw new MockError('请填写记录名称')
  }

  const record = {
    id: `care-${Date.now()}`,
    petId,
    type: payload.type || 'vaccine',
    title: payload.title.trim(),
    productName: payload.productName?.trim() || '',
    happenedAt: payload.happenedAt || '',
    nextDueAt: payload.nextDueAt || '',
  }
  careRecords.unshift(record)
  return clone(record)
}

export async function mockFetchTimeline(petId) {
  await waitForMock()
  throwIfMockError('Mock 时间轴加载失败')
  return clone(timeline.filter(item => item.petId === petId))
}

export async function mockFetchMilestones(petId) {
  await waitForMock()
  throwIfMockError('Mock 大事年表加载失败')
  return clone(milestones.filter(item => item.petId === petId))
}

export function mockUpdatePetAvatar(petId, avatarUrl) {
  const pet = pets.find(item => item.id === petId)
  if (pet) pet.avatarUrl = avatarUrl
}
