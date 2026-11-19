import { isMockEnabled } from '@/mock/config'
import {
  mockFetchMbtiResults,
  mockSaveMbtiResult,
} from '@/mock/modules/mbti'
import { mockFetchMbtiQuestions } from '@/mock/modules/mbtiQuestions'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchMbtiQuestions(species) {
  if (isMockEnabled('pet.mbti-questions')) {
    return mockFetchMbtiQuestions({ species })
  }
  return request({
    url: '/mbti/questions',
    method: 'GET',
    data: { species },
  }).then(unwrapApiResponse)
}

export function saveMbtiResult(payload) {
  if (isMockEnabled('pet.mbti-result-save')) {
    return mockSaveMbtiResult(payload)
  }
  return request({
    url: `/pets/${payload.petId}/mbti-results`,
    method: 'POST',
    data: {
      result: payload.result,
    },
  }).then(unwrapApiResponse)
}

export function fetchMbtiResults(petId) {
  if (isMockEnabled('pet.mbti-results')) {
    return mockFetchMbtiResults(petId)
  }
  return request({
    url: `/pets/${petId}/mbti-results`,
    method: 'GET',
  }).then(unwrapApiResponse)
}
