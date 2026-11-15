import { isMockEnabled } from '@/mock/config'
import {
  mockFetchMbtiResults,
  mockSaveMbtiResult,
} from '@/mock/modules/mbti'
import { mockFetchMbtiQuestions } from '@/mock/modules/mbtiQuestions'

function unavailable(feature) {
  return Promise.reject(
    new Error(`${feature}正式接口尚未接入`),
  )
}

export function fetchMbtiQuestions(species) {
  if (isMockEnabled('pet.mbti-questions')) {
    return mockFetchMbtiQuestions({ species })
  }
  return unavailable('MBTI 题库')
}

export function saveMbtiResult(payload) {
  if (isMockEnabled('pet.mbti-result-save')) {
    return mockSaveMbtiResult(payload)
  }
  return unavailable('MBTI 结果上传')
}

export function fetchMbtiResults(petId) {
  if (isMockEnabled('pet.mbti-results')) {
    return mockFetchMbtiResults(petId)
  }
  return unavailable('MBTI 历史结果')
}
