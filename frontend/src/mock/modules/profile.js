import {
  imagePosts,
  votePosts,
} from './communityData.js'
import { pets } from './petProfiles.js'
import { MockError, throwIfMockError, waitForMock } from '../helpers.js'

const profiles = {
  'mock-user-001': {
    id: 'mock-user-001',
    nickname: 'pets-me新用户',
    avatarUrl: '/static/images/default-avatar.png',
    bio: '和它们一起，把普通日子慢慢过成值得记住的故事。',
    pets: [
      {
        id: 'pet-3',
        name: '奶盖',
        species: 'dog',
        breed: '金毛寻回犬',
        avatarUrl: '/static/images/mock-dog-golden-square.jpg',
      },
      {
        id: 'pet-2',
        name: '栗子',
        species: 'cat',
        breed: '中华田园猫',
        avatarUrl: '/static/images/mock-cat-window-photo.jpg',
      },
    ],
  },
  'user-1': {
    id: 'user-1',
    nickname: '豆包今天很乖',
    avatarUrl: '/static/images/mock-cat-sun.jpg',
    bio: '喜欢晒太阳，也喜欢把每个小瞬间认真留下来。',
    pets: [
      {
        id: 'pet-1',
        name: '豆包',
        species: 'dog',
        breed: '柯基',
        avatarUrl: '/static/images/mock-corgi-photo.jpg',
      },
    ],
  },
  'user-2': {
    id: 'user-2',
    nickname: '橘子汽水',
    avatarUrl: '/static/images/mock-rabbit-wide.jpg',
    bio: '记录安静的小朋友，以及它偶尔出现的小脾气。',
    pets: [
      {
        id: 'pet-4',
        name: '橘子',
        species: 'cat',
        breed: '中华田园猫',
        avatarUrl: '/static/images/mock-cat-window-photo.jpg',
      },
    ],
  },
  'user-3': {
    id: 'user-3',
    nickname: '遛狗员小林',
    avatarUrl: '/static/images/mock-dog-golden-square.jpg',
    bio: '每天出门走一走，路线不同，陪伴一样。',
    pets: [
      {
        id: 'pet-5',
        name: '青豆',
        species: 'bird',
        breed: '小型鹦鹉',
        avatarUrl: '/static/images/mock-parrot-square.jpg',
      },
    ],
  },
}

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export async function mockFetchPublicProfile(userId) {
  await waitForMock()
  throwIfMockError('Mock 用户主页加载失败')

  const profile = profiles[userId]
  if (!profile) {
    throw new MockError('用户主页不存在', { code: 'PROFILE_NOT_FOUND' })
  }

  const posts = imagePosts
    .filter(item => item.author?.id === userId)
    .slice(0, 8)
  const votes = votePosts
    .filter(item => item.author?.id === userId)
    .slice(0, 8)
  const publicPets = pets
    .filter(pet => pet.ownerId === userId)
    .map(pet => ({
      id: pet.id,
      name: pet.name,
      species: pet.species,
      breed: pet.breed,
      avatarUrl: pet.avatarUrl,
    }))

  return clone({
    ...profile,
    pets: publicPets.length ? publicPets : profile.pets,
    posts:
      userId === 'mock-user-001'
        ? imagePosts.slice(0, 3)
        : posts,
    votes:
      userId === 'mock-user-001'
        ? votePosts.slice(0, 2)
        : votes,
  })
}
