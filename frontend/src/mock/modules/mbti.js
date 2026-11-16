import {
  MockError,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { currentOwner, pets } from './petProfiles.js'
import { findMockPetCategory } from './petCategories.js'

const MBTI_RESULTS_STORAGE_KEY = 'pets-me:mock-mbti-results'
const storedRecords = uni.getStorageSync(MBTI_RESULTS_STORAGE_KEY)
const mbtiResultRecords = Array.isArray(storedRecords)
  ? storedRecords
  : []

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function persistRecords() {
  uni.setStorageSync(MBTI_RESULTS_STORAGE_KEY, clone(mbtiResultRecords))
}

function createPetMbtiSummary(record) {
  return {
    bitKey: record.result.bitKey,
    typeCode: record.result.typeCode,
    typeName: record.result.typeName,
    testedAt: record.createdAt,
  }
}

export function getLatestMockMbtiResult(petId) {
  return mbtiResultRecords.find(record => record.petId === petId) || null
}

export function attachLatestMockMbtiResult(pet) {
  if (!pet) return pet
  const latest = getLatestMockMbtiResult(pet.id)
  return {
    ...pet,
    mbti: latest ? createPetMbtiSummary(latest) : pet.mbti || null,
  }
}

export async function mockSaveMbtiResult({ petId, result }) {
  await waitForMock()
  throwIfMockError('Mock MBTI 结果上传失败')

  const pet = pets.find(item => item.id === petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  if (pet.ownerId !== currentOwner.id) {
    throw new MockError('只能为自己的宠物测试', { code: 'FORBIDDEN' })
  }

  const category = findMockPetCategory(pet.categoryId)
  if (
    !['cat', 'dog'].includes(
      category?.firstLevel?.code || category?.firstLevel?.id,
    )
  ) {
    throw new MockError('当前宠物分类暂不支持 MBTI 测试')
  }
  if (!result?.typeCode || !result?.bitKey) {
    throw new MockError('测试结果不完整')
  }

  const record = {
    id: `mbti-result-${Date.now()}`,
    userId: currentOwner.id,
    petId,
    categoryId: pet.categoryId,
    result: clone(result),
    createdAt: new Date().toISOString(),
  }
  mbtiResultRecords.unshift(record)
  persistRecords()
  pet.mbti = createPetMbtiSummary(record)
  return clone(record)
}

export async function mockFetchMbtiResults(petId) {
  await waitForMock()
  throwIfMockError('Mock MBTI 历史加载失败')
  return clone(
    mbtiResultRecords.filter(record => record.petId === petId),
  )
}
