import {
  imagePosts,
  votePosts,
} from './communityData.js'
import { MOCK_IMAGE_URLS } from '../imageAssets.js'
import { pets } from './petProfiles.js'
import { findMockPetCategory } from './petCategories.js'
import { MockError, throwIfMockError, waitForMock } from '../helpers.js'
import {
  getMockCurrentUser,
  mockSaveCurrentUser,
} from './currentUser.js'

const profiles = {
  'mock-user-001': {
    id: 'mock-user-001',
    userNo: 'petsme0001',
    nickname: 'pets-me新用户',
    avatarUrl: '',
    bio: '和它们一起，把普通日子慢慢过成值得记住的故事。',
    stats: {
      followerCount: 12,
      followingCount: 0,
    },
    pets: [
      {
        id: 'pet-3',
        name: '奶盖',
        categoryId: 'dog-5',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
      {
        id: 'pet-2',
        name: '栗子',
        categoryId: 'cat-1',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
    ],
  },
  'user-1': {
    id: 'user-1',
    userNo: 'petsme1001',
    nickname: '豆包今天很乖',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
    bio: '喜欢晒太阳，也喜欢把每个小瞬间认真留下来。',
    gender: 1,
    isGenderVisible: true,
    stats: {
      followerCount: 128,
      followingCount: 0,
    },
    pets: [
      {
        id: 'pet-1',
        name: '豆包',
        categoryId: 'dog-4',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
    ],
  },
  'user-2': {
    id: 'user-2',
    userNo: 'petsme1002',
    nickname: '橘子汽水',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
    bio: '记录安静的小朋友，以及它偶尔出现的小脾气。',
    gender: 2,
    isGenderVisible: true,
    stats: {
      followerCount: 86,
      followingCount: 0,
    },
    pets: [
      {
        id: 'pet-4',
        name: '橘子',
        categoryId: 'cat-2',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
    ],
  },
  'user-3': {
    id: 'user-3',
    userNo: 'petsme1003',
    nickname: '遛狗员小林',
    avatarUrl: MOCK_IMAGE_URLS.petPhoto,
    bio: '每天出门走一走，路线不同，陪伴一样。',
    gender: 0,
    isGenderVisible: false,
    stats: {
      followerCount: 54,
      followingCount: 0,
    },
    pets: [
      {
        id: 'pet-5',
        name: '青豆',
        categoryId: 'bird-1',
        avatarUrl: MOCK_IMAGE_URLS.petPhoto,
      },
    ],
  },
}

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function getCurrentProfile() {
  const currentUser = getMockCurrentUser()
  return {
    ...profiles[currentUser.id],
    ...currentUser,
    posts: [],
    votes: [],
  }
}

function allProfiles() {
  return [
    getCurrentProfile(),
    ...Object.values(profiles).filter(
      profile => profile.id !== getMockCurrentUser().id,
    ),
  ]
}

export function getMockPublicUserSummary(userId) {
  const profile = allProfiles().find(item => item.id === userId)
  if (!profile) return null
  return clone({
    id: profile.id,
    userNo: profile.userNo || '',
    nickname: profile.nickname || '新用户',
    avatarUrl: profile.avatarUrl || '',
    bio: profile.bio || '',
  })
}

export async function mockSearchUsers({
  query = '',
  page = 1,
  pageSize = 10,
} = {}) {
  await waitForMock()
  throwIfMockError('Mock 用户搜索失败')

  const keyword = String(query || '').trim().toLocaleLowerCase()
  if (!keyword) {
    throw new MockError('请输入昵称或用户号')
  }

  const normalizedPage = Math.max(1, Number(page) || 1)
  const normalizedSize = Math.max(1, Number(pageSize) || 10)
  const matched = allProfiles().filter(profile => {
    const nickname = String(profile.nickname || '').toLocaleLowerCase()
    const userNo = String(profile.userNo || '').toLocaleLowerCase()
    return nickname.includes(keyword) || userNo.includes(keyword)
  })
  const start = (normalizedPage - 1) * normalizedSize

  return clone({
    list: matched.slice(start, start + normalizedSize).map(profile => ({
      id: profile.id,
      userNo: profile.userNo || '',
      nickname: profile.nickname || '新用户',
      avatarUrl: profile.avatarUrl || '',
      bio: profile.bio || '',
    })),
    page: normalizedPage,
    pageSize: normalizedSize,
    total: matched.length,
    hasMore: start + normalizedSize < matched.length,
  })
}

export async function mockFetchPublicProfile(userId) {
  await waitForMock()
  throwIfMockError('Mock 用户主页加载失败')

  const profile = profiles[userId]
  if (!profile) {
    throw new MockError('用户主页不存在', { code: 'PROFILE_NOT_FOUND' })
  }

  const currentUser = getMockCurrentUser()
  const currentProfile =
    userId === currentUser.id
      ? {
          ...profile,
          nickname: currentUser.nickname,
          avatarUrl: currentUser.avatarUrl,
          bio: currentUser.bio,
          gender: currentUser.gender,
          isGenderVisible: currentUser.isGenderVisible,
          birthday: currentUser.birthday,
        }
      : profile
  const posts = imagePosts
    .filter(item => item.author?.id === userId)
    .slice(0, 8)
  const votes = votePosts
    .filter(item => item.author?.id === userId)
    .slice(0, 8)
  const publicPets = pets
    .filter(pet => pet.ownerId === userId)
    .map(pet => {
      const category = findMockPetCategory(pet.categoryId)
      return {
        id: pet.id,
        name: pet.name,
        categoryId: pet.categoryId,
        category: category
          ? {
              id: category.id,
              name: category.name,
              firstLevel: category.firstLevel,
            }
          : null,
        avatarUrl: pet.avatarUrl,
      }
    })

  const userPosts =
    userId === currentUser.id ? imagePosts.slice(0, 3) : posts
  const userVotes =
    userId === currentUser.id ? votePosts.slice(0, 2) : votes

  return clone({
    ...currentProfile,
    pets: publicPets.length ? publicPets : currentProfile.pets,
    posts: userPosts,
    votes: userVotes,
    stats: {
      ...currentProfile.stats,
      postCount: userPosts.length,
      createdVoteCount: userVotes.length,
      participatedVoteCount: 0,
      petLikeCount: 0,
      followerCount: currentProfile.stats?.followerCount || 0,
    },
  })
}

export function mockUpdateCurrentProfile(payload) {
  return mockSaveCurrentUser(payload)
}
