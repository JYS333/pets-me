import { isMockEnabled } from '@/mock/config'
import {
  mockCancelVote,
  mockCreateVote,
  mockDeleteVote,
  mockFetchMyVotes,
  mockFetchParticipatedVotes,
  mockFetchVoteDetail,
  mockFetchVoteReasons,
  mockSubmitVote,
} from '@/mock/modules/vote'
import {
  mockFetchVoteReviewDetail,
  mockResubmitVote,
} from '@/mock/modules/contentReview'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchVoteDetail(voteId) {
  if (isMockEnabled('vote.detail')) return mockFetchVoteDetail(voteId)

  return request({
    url: `/community/votes/${voteId}`,
    method: 'GET',
    auth: 'optional',
  }).then(unwrapApiResponse)
}

export function fetchVoteReviewDetail(voteId) {
  if (isMockEnabled('vote.review-detail')) {
    return mockFetchVoteReviewDetail(voteId)
  }

  return fetchVoteDetail(voteId)
}

export function submitVote(payload) {
  if (isMockEnabled('vote.submit')) return mockSubmitVote(payload)

  return request({
    url: `/community/votes/${payload.voteId}/participate`,
    method: 'POST',
    data: {
      optionId: payload.optionId,
      reason: payload.reason,
    },
  })
    .then(unwrapApiResponse)
    .then(() => fetchVoteDetail(payload.voteId))
}

export function cancelVote(payload) {
  if (isMockEnabled('vote.submit')) return mockCancelVote(payload)

  return request({
    url: `/community/votes/${payload.voteId}/participate`,
    method: 'DELETE',
  })
    .then(unwrapApiResponse)
    .then(() => fetchVoteDetail(payload.voteId))
}

export function deleteVote(voteId) {
  if (isMockEnabled('vote.delete-vote')) {
    return mockDeleteVote(voteId)
  }

  return request({
    url: `/community/votes/${voteId}`,
    method: 'DELETE',
  }).then(unwrapApiResponse)
}

export function fetchVoteReasons(params) {
  if (isMockEnabled('vote.reasons')) return mockFetchVoteReasons(params)

  return request({
    url: `/community/votes/${params.voteId}/reasons`,
    method: 'GET',
    data: params,
  }).then(unwrapApiResponse)
}

export function fetchMyVotes() {
  if (isMockEnabled('vote.my-votes')) return mockFetchMyVotes()

  return request({
    url: '/community/votes/mine',
    method: 'GET',
  })
    .then(unwrapApiResponse)
    .then(page => page.list || [])
}

export function fetchParticipatedVotes() {
  if (isMockEnabled('vote.participated-votes')) return mockFetchParticipatedVotes()

  return request({
    url: '/community/votes/participated',
    method: 'GET',
  })
    .then(unwrapApiResponse)
    .then(page => page.list || [])
}

export function createVote(payload) {
  if (isMockEnabled('vote.create-vote')) return mockCreateVote(payload)

  return request({
    url: '/community/votes',
    method: 'POST',
    data: buildVotePayload(payload),
  }).then(unwrapApiResponse)
}

export function resubmitVote(voteId, payload) {
  if (isMockEnabled('vote.resubmit-vote')) {
    return mockResubmitVote(voteId, payload)
  }

  return request({
    url: `/community/votes/${voteId}/resubmit`,
    method: 'PUT',
    data: buildVotePayload(payload),
  }).then(unwrapApiResponse)
}

function buildVotePayload(payload) {
  return {
    question: payload.question,
    options: (payload.options || []).map(option => (
      typeof option === 'string'
        ? { text: option }
        : {
            text: option.text,
            imageFileId: option.image?.fileId || '',
          }
    )),
    images: (payload.images || []).map(image => ({
      fileId: image.fileId,
    })),
    durationHours: payload.durationHours,
    categoryL1Id: payload.petCategoryL1Id || '',
    petId: payload.petId || '',
  }
}
