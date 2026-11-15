import { MOCK_IMAGE_URLS } from '../imageAssets.js'

export const careRecords = [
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

export const timeline = [
  {
    id: 'timeline-1',
    petId: 'pet-1',
    happenedAt: '2026-10-18T09:30:00+08:00',
    content: '打完疫苗还是很勇敢，回家奖励了小零食。',
    imageUrl: MOCK_IMAGE_URLS.petPhoto,
  },
  {
    id: 'timeline-2',
    petId: 'pet-1',
    happenedAt: '2026-09-12T17:20:00+08:00',
    content: '第一次学会把球叼回来。',
    imageUrl: MOCK_IMAGE_URLS.petPhoto,
  },
]

export const milestones = [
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
    imageUrl: MOCK_IMAGE_URLS.petPhoto,
  },
]
