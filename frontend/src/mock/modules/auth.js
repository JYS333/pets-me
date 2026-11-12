import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

const mockUser = Object.freeze({
  id: 'mock-user-001',
  nickname: 'pets-me新用户',
  avatarUrl: '/static/images/default-avatar.png',
  bio: '',
  stats: {
    postCount: 0,
    likeCount: 0,
    createdVoteCount: 0,
  },
})

export async function mockLogin() {
  await waitForMock()
  throwIfMockError('Mock 登录失败')

  return {
    token: `mock-token-${Date.now()}`,
    user: { ...mockUser },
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
    user: { ...mockUser },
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

  return { ...mockUser }
}
