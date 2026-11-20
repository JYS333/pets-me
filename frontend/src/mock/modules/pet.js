import {
  MockError,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import {
  careRecords,
  currentOwner,
  pets,
  timeline,
} from './petData.js'
import { attachLatestMockMbtiResult } from './mbti.js'
import { findMockPetCategory } from './petCategories.js'
import {
  createWall,
  getMockRankingPet,
} from './petRanking.js'
import {
  assertTimelineOwner,
  createCareTimelineEvent,
} from './petTimeline.js'
import {
  assertMockPetAdmin,
  attachMockPetAccess,
  getMockAccessiblePets,
} from './petMembers.js'

let petSequence = 5

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function attachPetCategory(pet) {
  const category = findMockPetCategory(pet.categoryId)
  return {
    ...pet,
    category: category
      ? {
          id: category.id,
          name: category.name,
          firstLevel: category.firstLevel,
        }
      : null,
  }
}

export async function mockFetchPets() {
  await waitForMock()
  throwIfMockError('Mock 宠物列表加载失败')
  return clone(
    getMockAccessiblePets()
      .map(attachMockPetAccess)
      .map(attachLatestMockMbtiResult)
      .map(attachPetCategory),
  )
}

export async function mockFetchPetDetail(petId) {
  await waitForMock()
  throwIfMockError('Mock 宠物资料加载失败')
  const pet = pets.find(item => item.id === petId) || getMockRankingPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  return {
    ...clone(
      attachMockPetAccess(
        attachLatestMockMbtiResult(attachPetCategory(pet)),
      ),
    ),
    isNeuteredVisible: pet.isNeuteredVisible === true,
    wallPublic: pet.wallPublic !== false,
    wall: clone(pet.wall || createWall(pet)),
  }
}

export async function mockSavePet(payload) {
  await waitForMock()
  throwIfMockError('Mock 宠物保存失败')

  const category = findMockPetCategory(payload.categoryId)
  if (
    !category ||
    category.enabled === false ||
    category.firstLevel.enabled === false
  ) {
    throw new MockError('请选择有效的宠物分类')
  }

  if (payload.id) {
    assertMockPetAdmin(payload.id)
    const index = pets.findIndex(item => item.id === payload.id)
    if (index < 0) throw new MockError('宠物不存在')
    pets[index] = { ...pets[index], ...payload }
    return clone(pets[index])
  }

  const accessiblePets = getMockAccessiblePets()
  if (accessiblePets.length >= 3) {
    throw new MockError('最多只能添加 3 只宠物', { code: 'PET_LIMIT' })
  }

  petSequence += 1
  const pet = {
    id: `pet-${petSequence}`,
    ownerId: currentOwner.id,
    owner: currentOwner,
    avatarUrl: '',
    photos: [],
    ...payload,
  }
  pets.push(pet)
  return clone(pet)
}

export async function mockDeletePet(petId) {
  await waitForMock()
  throwIfMockError('Mock 宠物删除失败')

  const index = pets.findIndex(item => item.id === petId)
  if (index < 0) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  assertMockPetAdmin(petId)

  pets.splice(index, 1)
  return { id: petId }
}

export async function mockFetchCareRecords(petId) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录加载失败')
  assertMockPetAdmin(petId)
  return clone(careRecords.filter(item => item.petId === petId))
}

export async function mockAddCareRecord(petId, payload) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录保存失败')
  assertMockPetAdmin(petId)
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
  }
  careRecords.unshift(record)
  timeline.unshift(createCareTimelineEvent(record))
  return clone(record)
}

export async function mockUpdateCareRecord(petId, recordId, payload) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录更新失败')
  assertTimelineOwner(petId)
  if (!payload.title?.trim()) {
    throw new MockError('请填写记录名称')
  }

  const index = careRecords.findIndex(
    item => item.id === recordId && item.petId === petId,
  )
  if (index < 0) throw new MockError('这条照顾记录不存在')

  const next = {
    ...careRecords[index],
    type: payload.type || careRecords[index].type,
    title: payload.title.trim(),
    productName: payload.productName?.trim() || '',
    happenedAt: payload.happenedAt || '',
  }
  careRecords[index] = next

  const timelineRecord = timeline.find(
    item => item.petId === petId && item.sourceId === recordId,
  )
  if (timelineRecord) {
    Object.assign(timelineRecord, {
      title: next.title,
      body: next.productName
        ? `已完成这次照顾，使用：${next.productName}。`
        : '这次照顾已经完成，记录一下。',
      occurredAt: next.happenedAt
        ? `${next.happenedAt}T12:00:00+08:00`
        : timelineRecord.occurredAt,
      updatedAt: new Date().toISOString(),
      careType: next.type,
    })
  }
  return clone(next)
}

export async function mockDeleteCareRecord(petId, recordId) {
  await waitForMock()
  throwIfMockError('Mock 疫苗记录删除失败')
  assertTimelineOwner(petId)
  const index = careRecords.findIndex(
    item => item.id === recordId && item.petId === petId,
  )
  if (index < 0) throw new MockError('这条照顾记录不存在')

  careRecords.splice(index, 1)
  const timelineIndex = timeline.findIndex(
    item => item.petId === petId && item.sourceId === recordId,
  )
  if (timelineIndex >= 0) timeline.splice(timelineIndex, 1)
  return { id: recordId }
}
