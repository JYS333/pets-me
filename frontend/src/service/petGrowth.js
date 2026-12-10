import { isMockEnabled } from '@/mock/config'
import {
  mockAddCareRecord,
  mockDeleteCareRecord,
  mockFetchCareRecords,
  mockUpdateCareRecord,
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
import request from '@/utils/request'
import { normalizePetDetail } from './petPayload'
import { unwrapApiResponse } from './response'

function normalizeTimelinePayload(payload, petId) {
  const data = unwrapApiResponse(payload)
  return {
    petId: data?.petId || petId,
    visibility: data?.timelinePublic ? 'public' : 'private',
    events: data?.events || [],
  }
}

function toTimelinePhotoCommands(photos = []) {
  return photos
    .map(photo => ({
      fileId: typeof photo === 'string' ? photo : photo.fileId,
    }))
    .filter(photo => photo.fileId)
}

function normalizeCoCare(payload, pet) {
  return {
    ...payload,
    myRole: payload?.viewerRole || 'visitor',
    pet,
    members: (payload?.members || []).map(member => ({
      ...member,
      id: member.userId,
    })),
  }
}

async function loadOptionalPetDetail(petId) {
  return request({
    url: `/pets/${petId}`,
    method: 'GET',
    auth: 'optional',
  })
    .then(unwrapApiResponse)
    .then(normalizePetDetail)
}

export function fetchCareRecords(petId) {
  if (isMockEnabled('pet.care')) return mockFetchCareRecords(petId)
  return request({
    url: `/pets/${petId}/care-records`,
    method: 'GET',
  }).then(unwrapApiResponse)
}

export function addCareRecord(petId, payload) {
  if (isMockEnabled('pet.care-save')) {
    return mockAddCareRecord(petId, payload)
  }
  return request({
    url: `/pets/${petId}/care-records`,
    method: 'POST',
    data: payload,
  }).then(unwrapApiResponse)
}

export function updateCareRecord(petId, recordId, payload) {
  if (isMockEnabled('pet.care-update')) {
    return mockUpdateCareRecord(petId, recordId, payload)
  }
  return request({
    url: `/pets/${petId}/care-records/${recordId}`,
    method: 'PUT',
    data: payload,
  }).then(unwrapApiResponse)
}

export function deleteCareRecord(petId, recordId) {
  if (isMockEnabled('pet.care-delete')) {
    return mockDeleteCareRecord(petId, recordId)
  }
  return request({
    url: `/pets/${petId}/care-records/${recordId}`,
    method: 'DELETE',
  }).then(unwrapApiResponse)
}

export function fetchTimeline(petId) {
  if (isMockEnabled('pet.timeline')) {
    return mockFetchTimeline(petId).then(payload =>
      normalizeTimelinePayload(payload, petId),
    )
  }
  return request({
    url: `/pets/${petId}/timeline`,
    method: 'GET',
    auth: 'optional',
  }).then(payload => normalizeTimelinePayload(payload, petId))
}

export function fetchTimelineSpacetimeGroup(petId, groupId) {
  return request({
    url: `/pets/${petId}/timeline/spacetime-groups/${groupId}`,
    method: 'GET',
    auth: 'optional',
  }).then(unwrapApiResponse)
}

export function createTimelineEvent(petId, payload) {
  if (isMockEnabled('pet.timeline-save')) {
    return mockCreateTimelineEvent(petId, payload)
  }
  return request({
    url: `/pets/${petId}/timeline/nodes`,
    method: 'POST',
    data: {
      ...payload,
      photos: toTimelinePhotoCommands(payload.photos),
    },
  }).then(unwrapApiResponse)
}

export function updateTimelineEvent(petId, eventId, payload) {
  if (isMockEnabled('pet.timeline-update')) {
    return mockUpdateTimelineEvent(petId, eventId, payload)
  }
  return request({
    url: `/pets/${petId}/timeline/nodes/${eventId}`,
    method: 'PATCH',
    data: {
      ...payload,
      photos: toTimelinePhotoCommands(payload.photos),
    },
  }).then(unwrapApiResponse)
}

export function deleteTimelineEvent(petId, eventId) {
  if (isMockEnabled('pet.timeline-delete')) {
    return mockDeleteTimelineEvent(petId, eventId)
  }
  return request({
    url: `/pets/${petId}/timeline/nodes/${eventId}`,
    method: 'DELETE',
  }).then(unwrapApiResponse)
}

export function updateTimelineVisibility(petId, visibility) {
  if (isMockEnabled('pet.timeline-visibility')) {
    return mockUpdateTimelineVisibility(petId, visibility)
  }
  return request({
    url: `/pets/${petId}/timeline/settings`,
    method: 'PATCH',
    data: {
      timelinePublic: visibility === 'public',
    },
  }).then(unwrapApiResponse)
}

export async function fetchPetMembers(petId) {
  if (isMockEnabled('pet.members')) {
    return mockFetchPetMembers(petId)
  }
  const [overview, pet] = await Promise.all([
    request({
      url: `/pets/${petId}/co-care`,
      method: 'GET',
    }).then(unwrapApiResponse),
    loadOptionalPetDetail(petId),
  ])
  return normalizeCoCare(overview, pet)
}

export async function bindPetMember(petId, userId) {
  if (isMockEnabled('pet.member-bind')) {
    return mockBindPetMember(petId, userId)
  }
  await request({
    url: `/pets/${petId}/members`,
    method: 'POST',
    data: { userId },
  }).then(unwrapApiResponse)
  return fetchPetMembers(petId)
}

export async function removePetMember(petId, userId) {
  if (isMockEnabled('pet.member-remove')) {
    return mockRemovePetMember(petId, userId)
  }
  await request({
    url: `/pets/${petId}/members/${userId}`,
    method: 'DELETE',
  })
  return fetchPetMembers(petId)
}

export function leavePetCoCare(petId) {
  if (isMockEnabled('pet.member-leave')) {
    return mockLeavePetCoCare(petId)
  }
  return request({
    url: `/pets/${petId}/co-care/leave`,
    method: 'POST',
  })
}
