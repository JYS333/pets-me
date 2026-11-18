import { STORAGE_KEYS } from '../../constants/index.js'
import storage from '../../utils/storage.js'
import { MockError, throwIfMockError, waitForMock } from '../helpers.js'
import { getMockCurrentUser } from './currentUser.js'
import { pets } from './petProfiles.js'
import { getMockPublicUserSummary } from './profile.js'

export const MOCK_PET_MEMBER_LIMIT = 1

const bindings = [
  {
    petId: 'pet-3',
    userId: 'mock-user-001',
    joinedAt: '2026-11-12T09:30:00+08:00',
  },
]

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function hasMockSession() {
  return Boolean(storage.get(STORAGE_KEYS.TOKEN, ''))
}

function currentUserId() {
  return hasMockSession() ? getMockCurrentUser().id : ''
}

function findPet(petId) {
  return pets.find(item => item.id === petId) || null
}

function memberBindings(petId) {
  return bindings.filter(item => item.petId === petId)
}

export function getMockPetViewerRole(petOrId) {
  const pet =
    typeof petOrId === 'string' ? findPet(petOrId) : petOrId
  const userId = currentUserId()
  if (!pet || !userId) return 'visitor'
  if (pet.ownerId === userId) return 'admin'
  return memberBindings(pet.id).some(item => item.userId === userId)
    ? 'member'
    : 'visitor'
}

export function attachMockPetAccess(pet) {
  if (!pet) return pet
  const role = getMockPetViewerRole(pet)
  return {
    ...pet,
    myRole: role,
    ...(role === 'visitor'
      ? {}
      : {
          memberLimit: MOCK_PET_MEMBER_LIMIT,
          memberCount: memberBindings(pet.id).length,
        }),
  }
}

export function getMockAccessiblePets(userId = currentUserId()) {
  if (!userId) return []
  const memberPetIds = new Set(
    bindings
      .filter(item => item.userId === userId)
      .map(item => item.petId),
  )
  return pets.filter(
    pet => pet.ownerId === userId || memberPetIds.has(pet.id),
  )
}

export function assertMockPetAdmin(petId) {
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  if (!hasMockSession() || getMockPetViewerRole(pet) !== 'admin') {
    throw new MockError('没有权限管理这只宠物', { code: 'FORBIDDEN' })
  }
  return pet
}

export function assertMockPetCarer(petId) {
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  const role = getMockPetViewerRole(pet)
  if (role !== 'admin' && role !== 'member') {
    throw new MockError('没有权限查看共同养护', { code: 'FORBIDDEN' })
  }
  return pet
}

function buildOverview(pet) {
  const admin = getMockPublicUserSummary(pet.ownerId) || {
    id: pet.ownerId,
    userNo: '',
    nickname: pet.owner?.nickname || '主养护人',
    avatarUrl: pet.owner?.avatarUrl || '',
    bio: '',
  }
  return {
    pet: {
      id: pet.id,
      name: pet.name,
      avatarUrl: pet.avatarUrl || '',
      ownerId: pet.ownerId,
      gender: pet.gender || 'unknown',
      birthday: pet.birthday || '',
    },
    myRole: getMockPetViewerRole(pet),
    memberLimit: MOCK_PET_MEMBER_LIMIT,
    admin,
    members: memberBindings(pet.id)
      .map(binding => {
        const user = getMockPublicUserSummary(binding.userId)
        return user ? { ...user, joinedAt: binding.joinedAt } : null
      })
      .filter(Boolean),
  }
}

export async function mockFetchPetMembers(petId) {
  await waitForMock()
  throwIfMockError('Mock 共同养护信息加载失败')
  const pet = assertMockPetCarer(petId)
  return clone(buildOverview(pet))
}

export async function mockBindPetMember(petId, userId) {
  await waitForMock()
  throwIfMockError('Mock 邀请副养护人失败')
  const pet = assertMockPetAdmin(petId)
  const target = getMockPublicUserSummary(userId)
  const operator = getMockCurrentUser()

  if (!target) {
    throw new MockError('用户不存在，请重新查询', {
      code: 'USER_NOT_FOUND',
    })
  }
  if (target.id === operator.id) {
    throw new MockError('不能把自己邀请为副养护人')
  }
  if (memberBindings(petId).some(item => item.userId === target.id)) {
    throw new MockError('这位用户已经是当前宠物的副养护人')
  }
  if (memberBindings(petId).length >= MOCK_PET_MEMBER_LIMIT) {
    throw new MockError('当前宠物已有副养护人')
  }
  if (getMockAccessiblePets(target.id).length >= 3) {
    throw new MockError('对方已有 3 只宠物，暂时不能接受共养')
  }

  bindings.push({
    petId,
    userId: target.id,
    joinedAt: new Date().toISOString(),
  })
  return clone(buildOverview(pet))
}

export async function mockRemovePetMember(petId, userId) {
  await waitForMock()
  throwIfMockError('Mock 移除副养护人失败')
  const pet = assertMockPetAdmin(petId)
  const index = bindings.findIndex(
    item => item.petId === petId && item.userId === userId,
  )
  if (index < 0) throw new MockError('这位用户不是当前宠物的副养护人')
  bindings.splice(index, 1)
  return clone(buildOverview(pet))
}

export async function mockLeavePetCoCare(petId) {
  await waitForMock()
  throwIfMockError('Mock 退出共同养护失败')
  const pet = assertMockPetCarer(petId)
  const userId = currentUserId()
  if (getMockPetViewerRole(pet) !== 'member') {
    throw new MockError('主养护人不能退出共同养护')
  }
  const index = bindings.findIndex(
    item => item.petId === petId && item.userId === userId,
  )
  if (index < 0) throw new MockError('当前共养关系不存在')
  bindings.splice(index, 1)
  return { petId }
}
