import {
  MOCK_SCENARIOS,
  MockError,
  getMockScenario,
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { getMockCurrentUser } from './currentUser.js'
import { STORAGE_KEYS } from '../../constants/index.js'
import storage from '../../utils/storage.js'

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

export async function mockRegister(payload = {}) {
  await waitForMock()
  throwIfMockError('Mock 注册失败')

  const currentUser = getMockCurrentUser()
  const gender = [0, 1, 2].includes(Number(payload.gender))
    ? Number(payload.gender)
    : 0
  const user = {
    ...currentUser,
    nickname: String(payload.nickname || '').trim().slice(0, 20),
    gender,
    isGenderVisible: gender !== 0,
    city: String(payload.city || '').trim().slice(0, 32),
    phoneBound: true,
    phoneMasked: '138****0000',
    registrationStatus: 'registered',
    accountStatus: 'active',
    registeredAt: new Date().toISOString(),
  }

  storage.set(STORAGE_KEYS.USER_PROFILE, user)
  return user
}
