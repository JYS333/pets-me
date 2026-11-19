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
}

export function cancelVote(payload) {
  if (isMockEnabled('vote.submit')) return mockCancelVote(payload)

  throw new Error('取消投票接口待接入')
}

export function deleteVote(voteId) {
  if (isMockEnabled('vote.delete-vote')) {
    return mockDeleteVote(voteId)
  }

  throw new Error('删除投票接口待接入')
}

export function fetchVoteReasons(params) {
  if (isMockEnabled('vote.reasons')) return mockFetchVoteReasons(params)

  return request({
    url: `/community/votes/${params.voteId}/reasons`,
    method: 'GET',
    data: params,
  })
}

export function fetchMyVotes() {
  if (isMockEnabled('vote.my-votes')) return mockFetchMyVotes()

  return request({
    url: '/community/votes/mine',
    method: 'GET',
  })
}

export function fetchParticipatedVotes() {
  if (isMockEnabled('vote.participated-votes')) {
    return mockFetchParticipatedVotes()
  }

  throw new Error('参与投票接口待接入')
}

export function createVote(payload) {
  if (isMockEnabled('vote.create-vote')) return mockCreateVote(payload)

  return request({
    url: '/community/votes',
    method: 'POST',
    data: {
      ...payload,
      images: payload.images || [],
    },
  })
}
