import {
  POLICY_DOCUMENTS,
  findPolicyByKeyword,
} from '../../constants/policies.js'
import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

const POLICY_UPDATED_AT = '2026-11-23T00:00:00+08:00'

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export async function mockFetchPolicies() {
  await waitForMock()
  throwIfMockError('Mock 协议列表加载失败')
  if (getMockScenario() === MOCK_SCENARIOS.EMPTY) return []

  return clone(
    POLICY_DOCUMENTS.map((policy, index) => ({
      keyword: policy.type,
      title: policy.title,
      sortOrder: index,
      updatedAt: POLICY_UPDATED_AT,
    })),
  )
}

export async function mockFetchPolicyDetail(keyword) {
  await waitForMock()
  throwIfMockError('Mock 协议详情加载失败')

  const policy = findPolicyByKeyword(keyword)
  if (!policy || getMockScenario() === MOCK_SCENARIOS.EMPTY) {
    throw new MockError('协议暂未收录', {
      code: 'POLICY_NOT_FOUND',
      statusCode: 404,
    })
  }

  return clone({
    keyword: policy.type,
    title: policy.title,
    content: policy.content,
    updatedAt: POLICY_UPDATED_AT,
  })
}
