import { STORAGE_KEYS } from '../../constants/index.js'
import storage from '../../utils/storage.js'
import { throwIfMockError, waitForMock } from '../helpers.js'

const DEFAULT_CURRENT_USER = {
  id: 'mock-user-001',
  userNo: 'petsme0001',
  nickname: 'pets-me新用户',
  avatarUrl: '',
  bio: '',
  gender: 0,
  isGenderVisible: false,
  birthday: '',
  city: '',
  phoneBound: false,
  phoneMasked: '',
  registrationStatus: 'unregistered',
  accountStatus: 'active',
  createdAt: '2026-11-16T10:30:00+08:00',
  updatedAt: '2026-11-16T10:30:00+08:00',
  stats: {
    postCount: 0,
    likeCount: 0,
    createdVoteCount: 0,
    participatedVoteCount: 0,
    petLikeCount: 0,
    followerCount: 12,
    followingCount: 0,
  },
}

function normalizeGender(value) {
  return [0, 1, 2].includes(Number(value)) ? Number(value) : 0
}

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export function getMockCurrentUser() {
  const persistedProfile = storage.get(STORAGE_KEYS.USER_PROFILE, null)
  if (!persistedProfile?.id) return clone(DEFAULT_CURRENT_USER)

  return clone({
    ...DEFAULT_CURRENT_USER,
    ...persistedProfile,
    stats: {
      ...DEFAULT_CURRENT_USER.stats,
      ...persistedProfile.stats,
    },
  })
}

export async function mockSaveCurrentUser(payload = {}) {
  await waitForMock()
  throwIfMockError('Mock 用户资料保存失败')

  const currentUser = getMockCurrentUser()
  const gender = normalizeGender(payload.gender)
  const nextUser = {
    ...currentUser,
    nickname: String(payload.nickname || '').trim().slice(0, 20),
    gender,
    isGenderVisible:
      gender === 0 ? false : Boolean(payload.isGenderVisible),
    birthday: payload.birthday || '',
    bio: String(payload.bio || '').trim().slice(0, 60),
    city: String(payload.city || '').trim().slice(0, 32),
  }

  storage.set(STORAGE_KEYS.USER_PROFILE, nextUser)
  return clone(nextUser)
}
