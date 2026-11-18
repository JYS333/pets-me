import { MockError, throwIfMockError, waitForMock } from '../helpers.js'
import { STORAGE_KEYS } from '../../constants/index.js'
import storage from '../../utils/storage.js'
import {
  careRecords,
  pets,
  timeline,
  timelineVisibility,
} from './petData.js'
import { getMockRankingPet } from './petRanking.js'
import { getMockCurrentUser } from './currentUser.js'
import { getMockPublicUserSummary } from './profile.js'
import { getMockPetViewerRole } from './petMembers.js'

let timelineSequence = timeline.length

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function findPet(petId) {
  return pets.find(item => item.id === petId) || getMockRankingPet(petId)
}

function hasMockSession() {
  return Boolean(storage.get(STORAGE_KEYS.TOKEN, ''))
}

export function assertTimelineOwner(petId) {
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  if (
    !hasMockSession() ||
    getMockPetViewerRole(pet) !== 'admin'
  ) {
    throw new MockError('没有权限管理这条时间线', { code: 'FORBIDDEN' })
  }
  return pet
}

function assertTimelineCarer(petId) {
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })
  const role = getMockPetViewerRole(pet)
  if (!['admin', 'member'].includes(role)) {
    throw new MockError('没有权限管理这条时间线', { code: 'FORBIDDEN' })
  }
  return { pet, role }
}

function assertCanManageEvent(petId, event) {
  const { role } = assertTimelineCarer(petId)
  const userId = getMockCurrentUser().id
  if (role !== 'admin' && event.createdById !== userId) {
    throw new MockError('只能管理自己撰写的记录', { code: 'FORBIDDEN' })
  }
  return role
}

function attachAuthors(event) {
  return {
    ...event,
    createdBy: getMockPublicUserSummary(event.createdById),
    updatedBy: getMockPublicUserSummary(event.updatedById),
  }
}

export function createCareTimelineEvent(record) {
  timelineSequence += 1
  const occurredDate =
    record.happenedAt || new Date().toISOString().slice(0, 10)
  const now = new Date().toISOString()
  const userId = getMockCurrentUser().id
  return {
    id: `timeline-care-${timelineSequence}`,
    petId: record.petId,
    title: record.title,
    body: record.productName
      ? `已完成这次照顾，使用：${record.productName}。`
      : '这次照顾已经完成，记录一下。',
    photos: [],
    occurredAt: `${occurredDate}T12:00:00+08:00`,
    createdAt: now,
    updatedAt: now,
    createdById: userId,
    updatedById: userId,
    visibility: 'private',
    origin: 'care',
    careType: record.type,
    sourceId: record.id,
  }
}

export async function mockFetchTimeline(petId) {
  await waitForMock()
  throwIfMockError('Mock 时间线加载失败')
  const pet = findPet(petId)
  if (!pet) throw new MockError('宠物不存在', { code: 'PET_NOT_FOUND' })

  const visibility = timelineVisibility[petId] || 'private'
  const role = getMockPetViewerRole(pet)
  const isCarer = ['admin', 'member'].includes(role)
  return clone({
    petId,
    visibility,
    events: (isCarer || visibility === 'public')
      ? timeline
          .filter(item => item.petId === petId)
          .filter(item => isCarer || item.visibility === 'public')
          .sort(
            (left, right) =>
              new Date(right.occurredAt).getTime() -
              new Date(left.occurredAt).getTime(),
          )
          .map(item => {
            if (isCarer) return attachAuthors(item)
            const { createdById, updatedById, ...publicEvent } = item
            return publicEvent
          })
      : [],
  })
}

export async function mockCreateTimelineEvent(petId, payload) {
  await waitForMock()
  throwIfMockError('Mock 时间线保存失败')
  assertTimelineCarer(petId)
  if (!payload.occurredAt) throw new MockError('请选择发生时间')
  const photos = clone(payload.photos || []).slice(0, 3)
  if (!payload.title?.trim() && !payload.body?.trim() && !photos.length) {
    throw new MockError('写点什么，或者至少留一张照片')
  }

  timelineSequence += 1
  const now = new Date().toISOString()
  const userId = getMockCurrentUser().id
  const event = {
    id: `timeline-${timelineSequence}`,
    petId,
    title: payload.title?.trim() || '',
    body: payload.body?.trim() || '',
    photos,
    occurredAt: payload.occurredAt,
    createdAt: now,
    updatedAt: now,
    createdById: userId,
    updatedById: userId,
    visibility: payload.visibility === 'public' ? 'public' : 'private',
    origin: 'manual',
    careType: '',
    sourceId: '',
  }
  timeline.unshift(event)
  return clone(attachAuthors(event))
}

export async function mockUpdateTimelineEvent(petId, eventId, payload) {
  await waitForMock()
  throwIfMockError('Mock 时间线更新失败')
  const index = timeline.findIndex(
    item => item.id === eventId && item.petId === petId,
  )
  if (index < 0) {
    throw new MockError('这段日常不存在', { code: 'TIMELINE_NOT_FOUND' })
  }

  const current = timeline[index]
  assertCanManageEvent(petId, current)
  const photos = clone(payload.photos || []).slice(0, 3)
  if (!payload.title?.trim() && !payload.body?.trim() && !photos.length) {
    throw new MockError('写点什么，或者至少留一张照片')
  }
  timeline[index] = {
    ...current,
    title: payload.title?.trim() || '',
    body: payload.body?.trim() || '',
    photos,
    occurredAt: payload.occurredAt || current.occurredAt,
    visibility: ['public', 'private'].includes(payload.visibility)
      ? payload.visibility
      : current.visibility,
    updatedAt: new Date().toISOString(),
    updatedById: getMockCurrentUser().id,
  }
  const next = timeline[index]

  if (next.origin === 'care' && next.sourceId) {
    const careRecord = careRecords.find(item => item.id === next.sourceId)
    if (careRecord) {
      if (next.title) careRecord.title = next.title
      careRecord.happenedAt = next.occurredAt.slice(0, 10)
    }
  }
  return clone(attachAuthors(next))
}

export async function mockDeleteTimelineEvent(petId, eventId) {
  await waitForMock()
  throwIfMockError('Mock 时间线删除失败')
  const index = timeline.findIndex(
    item => item.id === eventId && item.petId === petId,
  )
  if (index < 0) {
    throw new MockError('这段日常不存在', { code: 'TIMELINE_NOT_FOUND' })
  }
  assertCanManageEvent(petId, timeline[index])
  if (timeline[index].origin === 'care') {
    throw new MockError('自动记录请到对应记录页管理')
  }
  timeline.splice(index, 1)
  return { id: eventId }
}

export async function mockUpdateTimelineVisibility(petId, visibility) {
  await waitForMock()
  throwIfMockError('Mock 时间线可见性更新失败')
  assertTimelineOwner(petId)
  if (!['private', 'public'].includes(visibility)) {
    throw new MockError('可见性设置无效')
  }
  timelineVisibility[petId] = visibility
  return { petId, visibility }
}
