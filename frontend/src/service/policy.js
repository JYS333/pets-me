import { isMockEnabled } from '@/mock/config'
import {
  mockFetchPolicies,
  mockFetchPolicyDetail,
} from '@/mock/modules/policy'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchPolicies() {
  if (isMockEnabled('policy.list')) return mockFetchPolicies()

  return request({
    url: '/policies',
    method: 'GET',
    auth: false,
  }).then(unwrapApiResponse)
}

export function fetchPolicyDetail(keyword) {
  if (isMockEnabled('policy.detail')) return mockFetchPolicyDetail(keyword)

  return request({
    url: `/policies/${encodeURIComponent(keyword)}`,
    method: 'GET',
    auth: false,
  }).then(unwrapApiResponse)
}
