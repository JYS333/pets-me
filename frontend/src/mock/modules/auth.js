import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { getMockCurrentUser } from './currentUser.js'

export async function mockLogin() {
  await waitForMock()
  throwIfMockError('Mock 登录失败')

  return {
    token: `mock-token-${Date.now()}`,
    user: getMockCurrentUser(),
  }
}

export async function mockVerifySession(token) {
  await waitForMock()
  throwIfMockError('Mock 会话校验失败')

  if (!token || getMockScenario() === MOCK_SCENARIOS.UNAUTHORIZED) {
    throw new MockError('登录状态已失效', {
      statusCode: 401,
      code: 'AUTH_EXPIRED',
    })
  }

  return {
    token,
    user: getMockCurrentUser(),
  }
}

export async function mockFetchProfile() {
  await waitForMock()
  throwIfMockError('Mock 用户资料加载失败')

  if (getMockScenario() === MOCK_SCENARIOS.UNAUTHORIZED) {
    throw new MockError('登录状态已失效', {
      statusCode: 401,
      code: 'AUTH_EXPIRED',
    })
  }

  return getMockCurrentUser()
}
