import { isMockEnabled } from '@/mock/config'
import {
  mockDeletePet,
  mockFetchPetDetail,
  mockFetchPets,
  mockSavePet,
} from '@/mock/modules/pet'
import {
  mockFetchPetPopularity as loadMockPetPopularity,
  mockFetchPetRanking as loadMockPetRanking,
  mockTogglePetLike as toggleMockPetLike,
} from '@/mock/modules/petRanking'
import request from '@/utils/request'
import {
  createPetCommand,
  normalizePetDetail,
  normalizePetSummary,
  normalizeWallCommand,
  toPhotoCommands,
  updatePetCommand,
} from './petPayload'
import { unwrapApiResponse } from './response'

async function resolvePetSortOrder() {
  const pets = await fetchPets()
  const used = new Set(pets.map(pet => Number(pet.sortOrder)))
  const available = [0, 1, 2].find(index => !used.has(index))
  if (available === undefined) {
    throw new Error('宠物列表顺序已满')
  }
  return available
}

export function fetchPets() {
  if (isMockEnabled('pet.list')) return mockFetchPets()
  return request({
    url: '/pets',
    method: 'GET',
    auth: true,
  })
    .then(unwrapApiResponse)
    .then(pets => (pets || []).map(normalizePetSummary))
}

export function fetchPetDetail(petId) {
  if (isMockEnabled('pet.detail')) return mockFetchPetDetail(petId)
  return request({
    url: `/pets/${petId}`,
    method: 'GET',
    auth: 'optional',
  })
    .then(unwrapApiResponse)
    .then(normalizePetDetail)
}

export async function savePet(payload) {
  if (isMockEnabled('pet.save')) return mockSavePet(payload)
  const command = payload.id
    ? updatePetCommand(payload)
    : createPetCommand(payload, await resolvePetSortOrder())

  return request({
    url: payload.id ? `/pets/${payload.id}` : '/pets',
    method: payload.id ? 'PATCH' : 'POST',
    data: command,
  })
    .then(unwrapApiResponse)
    .then(normalizePetDetail)
}

export function deletePet(petId) {
  if (isMockEnabled('pet.delete')) return mockDeletePet(petId)
  return request({
    url: `/pets/${petId}`,
    method: 'DELETE',
  }).then(unwrapApiResponse)
}

export async function savePetWall(petId, { photos = [], wall }) {
  const updatedPet = await request({
    url: `/pets/${petId}`,
    method: 'PATCH',
    data: {
      photos: toPhotoCommands(photos),
    },
  })
    .then(unwrapApiResponse)
    .then(normalizePetDetail)

  const wallCommand = normalizeWallCommand(wall, updatedPet.photos)

  await request({
    url: `/pets/${petId}/wall`,
    method: 'PUT',
    data: wallCommand,
  }).then(unwrapApiResponse)

  return fetchPetDetail(petId)
}

export function fetchPetRanking(params) {
  if (isMockEnabled('pet.ranking')) return loadMockPetRanking(params)
  return request({
    url: '/rankings/pets',
    method: 'GET',
    data: params,
    auth: 'optional',
    handleAuthError: false,
  })
    .then(unwrapApiResponse)
    .then(payload => ({
      ...payload,
      period: payload.periodType,
      category: payload.categoryL1Id || 'all',
      myPets: [],
    }))
}

export function fetchPetPopularity(petId) {
  if (isMockEnabled('pet.popularity')) return loadMockPetPopularity(petId)
  return request({
    url: `/pets/${petId}/popularity`,
    method: 'GET',
    auth: 'optional',
    handleAuthError: false,
  })
    .then(unwrapApiResponse)
    .then(payload => ({
      like: {
        isLiked: payload.isLiked,
        weeklyCount: payload.weeklyLikeCount,
        totalCount: payload.likeCount,
        weekStart: payload.weekStart,
        weekEnd: payload.weekEnd || '',
        updatedAt: payload.updatedAt || payload.weekEnd || '',
      },
      weeklyRank: {
        isRanked: Number(payload.weeklyRank) > 0,
        rank: Number(payload.weeklyRank) || 0,
        likeCount: payload.weeklyLikeCount,
        categoryL1Id: '',
        categoryName: '',
        periodStart: payload.weekStart,
        periodEnd: '',
        publishedAt: '',
      },
    }))
}

export function togglePetLike(petId, liked) {
  if (isMockEnabled('pet.like')) return toggleMockPetLike(petId, liked)
  return request({
    url: `/pets/${petId}/like`,
    method: 'PUT',
    data: { liked: Boolean(liked) },
  }).then(unwrapApiResponse)
}

export {
  addCareRecord,
  bindPetMember,
  createTimelineEvent,
  deleteCareRecord,
  deleteTimelineEvent,
  fetchCareRecords,
  fetchPetMembers,
  fetchTimeline,
  fetchTimelineSpacetimeGroup,
  leavePetCoCare,
  removePetMember,
  updateCareRecord,
  updateTimelineEvent,
  updateTimelineVisibility,
} from './petGrowth'
