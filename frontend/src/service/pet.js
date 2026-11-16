import { isMockEnabled } from '@/mock/config'
import {
  mockAddCareRecord,
  mockFetchCareRecords,
  mockFetchMilestones,
  mockDeletePet,
  mockFetchPetDetail,
  mockFetchPets,
  mockFetchTimeline,
  mockSavePet,
} from '@/mock/modules/pet'
import {
  mockFetchPetPopularity as loadMockPetPopularity,
  mockFetchPetRanking as loadMockPetRanking,
  mockTogglePetLike as toggleMockPetLike,
} from '@/mock/modules/petRanking'
import request from '@/utils/request'

export function fetchPets() {
  if (isMockEnabled('pet.list')) return mockFetchPets()
  return request({ url: '/pets', method: 'GET', auth: false })
}

export function fetchPetDetail(petId) {
  if (isMockEnabled('pet.detail')) return mockFetchPetDetail(petId)
  return request({ url: `/pets/${petId}`, method: 'GET', auth: false })
}

export function savePet(payload) {
  if (isMockEnabled('pet.save')) return mockSavePet(payload)
  return request({
    url: payload.id ? `/pets/${payload.id}` : '/pets',
    method: payload.id ? 'PUT' : 'POST',
    data: payload,
  })
}

export function deletePet(petId) {
  if (isMockEnabled('pet.delete')) return mockDeletePet(petId)
  return request({
    url: `/pets/${petId}`,
    method: 'DELETE',
  })
}

export function fetchPetRanking(params) {
  if (isMockEnabled('pet.ranking')) return loadMockPetRanking(params)
  return request({
    url: '/rankings/pets',
    method: 'GET',
    data: params,
    handleAuthError: false,
  })
}

export function fetchPetPopularity(petId) {
  if (isMockEnabled('pet.popularity')) return loadMockPetPopularity(petId)
  return request({
    url: `/pets/${petId}/popularity`,
    method: 'GET',
    handleAuthError: false,
  })
}

export function togglePetLike(petId, liked) {
  if (isMockEnabled('pet.like')) return toggleMockPetLike(petId, liked)
  return request({
    url: `/pets/${petId}/like`,
    method: 'PUT',
    data: { liked: Boolean(liked) },
  })
}

export function fetchCareRecords(petId) {
  if (isMockEnabled('pet.care')) return mockFetchCareRecords(petId)
  return request({ url: `/pets/${petId}/care-records`, method: 'GET' })
}

export function addCareRecord(petId, payload) {
  if (isMockEnabled('pet.care-save')) {
    return mockAddCareRecord(petId, payload)
  }

  return request({
    url: `/pets/${petId}/care-records`,
    method: 'POST',
    data: payload,
  })
}

export function fetchTimeline(petId) {
  if (isMockEnabled('pet.timeline')) return mockFetchTimeline(petId)
  return request({ url: `/pets/${petId}/timeline`, method: 'GET' })
}

export function fetchMilestones(petId) {
  if (isMockEnabled('pet.milestones')) return mockFetchMilestones(petId)
  return request({ url: `/pets/${petId}/milestones`, method: 'GET' })
}
