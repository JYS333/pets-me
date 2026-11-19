import { isMockEnabled } from '@/mock/config'
import {
  mockAddCareRecord,
  mockDeleteCareRecord,
  mockFetchCareRecords,
  mockUpdateCareRecord,
  mockDeletePet,
  mockFetchPetDetail,
  mockFetchPets,
  mockSavePet,
} from '@/mock/modules/pet'
import {
  mockCreateTimelineEvent,
  mockDeleteTimelineEvent,
  mockFetchTimeline,
  mockUpdateTimelineEvent,
  mockUpdateTimelineVisibility,
} from '@/mock/modules/petTimeline'
import {
  mockBindPetMember,
  mockFetchPetMembers,
  mockLeavePetCoCare,
  mockRemovePetMember,
} from '@/mock/modules/petMembers'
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

function normalizeTimeline(response, petId) {
  const payload = unwrapApiResponse(response)
  if (Array.isArray(payload)) {
    return {
      petId,
      visibility: 'private',
      events: payload.map(item => {
        const photos = item.photos || (item.imageUrl ? [item.imageUrl] : [])
        return {
          ...item,
          title:
            item.title ||
            item.content ||
            (photos.length ? '一张照片' : '一段日常'),
          body: item.body || '',
          occurredAt: item.occurredAt || item.happenedAt,
          createdAt: item.createdAt || item.happenedAt,
          updatedAt: item.updatedAt || item.happenedAt,
          photos,
          origin: item.origin || 'manual',
          careType: item.careType || '',
          sourceId: item.sourceId || '',
        }
      }),
    }
  }

  return {
    petId: payload?.petId || petId,
    visibility: payload?.visibility || 'private',
    events: payload?.events || [],
  }
}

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

export function updateCareRecord(petId, recordId, payload) {
  if (isMockEnabled('pet.care-update')) {
    return mockUpdateCareRecord(petId, recordId, payload)
  }
  throw new Error('编辑照顾记录接口待接入')
}

export function deleteCareRecord(petId, recordId) {
  if (isMockEnabled('pet.care-delete')) {
    return mockDeleteCareRecord(petId, recordId)
  }
  throw new Error('删除照顾记录接口待接入')
}

export function fetchTimeline(petId) {
  if (isMockEnabled('pet.timeline')) {
    return mockFetchTimeline(petId).then(response =>
      normalizeTimeline(response, petId),
    )
  }
  return request({
    url: `/pets/${petId}/timeline`,
    method: 'GET',
  }).then(response => normalizeTimeline(response, petId))
}

export function createTimelineEvent(petId, payload) {
  if (isMockEnabled('pet.timeline-save')) {
    return mockCreateTimelineEvent(petId, payload)
  }
  throw new Error('新增时间线记录接口待接入')
}

export function updateTimelineEvent(petId, eventId, payload) {
  if (isMockEnabled('pet.timeline-update')) {
    return mockUpdateTimelineEvent(petId, eventId, payload)
  }
  throw new Error('修改时间线记录接口待接入')
}

export function deleteTimelineEvent(petId, eventId) {
  if (isMockEnabled('pet.timeline-delete')) {
    return mockDeleteTimelineEvent(petId, eventId)
  }
  throw new Error('删除时间线记录接口待接入')
}

export function updateTimelineVisibility(petId, visibility) {
  if (isMockEnabled('pet.timeline-visibility')) {
    return mockUpdateTimelineVisibility(petId, visibility)
  }
  throw new Error('时间线可见性接口待接入')
}

export function fetchPetMembers(petId) {
  if (isMockEnabled('pet.members')) {
    return mockFetchPetMembers(petId)
  }

  throw new Error('共同养护成员接口待接入')
}

export function bindPetMember(petId, userId) {
  if (isMockEnabled('pet.member-bind')) {
    return mockBindPetMember(petId, userId)
  }

  throw new Error('绑定养护成员接口待接入')
}

export function removePetMember(petId, userId) {
  if (isMockEnabled('pet.member-remove')) {
    return mockRemovePetMember(petId, userId)
  }

  throw new Error('移除养护成员接口待接入')
}

export function leavePetCoCare(petId) {
  if (isMockEnabled('pet.member-leave')) {
    return mockLeavePetCoCare(petId)
  }

  throw new Error('退出共同养护接口待接入')
}
